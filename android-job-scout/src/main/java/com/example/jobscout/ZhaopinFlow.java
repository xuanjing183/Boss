package com.example.jobscout;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.*;
import com.example.jobscout.ZhaopinPage.Candidate;
import com.example.jobscout.ZhaopinPage.Detail;
import com.example.jobscout.ZhaopinRun.Action;
import com.example.jobscout.ZhaopinFavoriteObservation.Appearance;

/** One instance per run. All state transitions and callbacks execute on the service main thread. */
final class ZhaopinFlow {
    private enum Step { LIST, DETAIL, STAR, BACK }
    private static final String PKG=ZhaopinPage.PACKAGE;
    private final ScoutService service;
    private final SharedPreferences prefs;
    final int token;
    private final Screening.Config config;
    private final String profile;
    private final int revision;
    private final Set<String> deferred=new HashSet<>();
    private Step step=Step.LIST;
    private long next, deadline;
    private boolean busy, entered, clicked, closed;
    private String previous="", page="", version="";
    private int stagnant, window, selected, collapsed;
    private Appearance first;
    private ZhaopinRun run;
    private ZhaopinIdentity.InitialDetail initial;
    private List<Candidate> cards;
    private Candidate job;

    ZhaopinFlow(ScoutService service,SharedPreferences prefs,int token) {
        this.service=service; this.prefs=prefs; this.token=token;
        config=ConfigStore.load(prefs); profile=ConfigFingerprint.key(config);
        revision=prefs.getInt("cfgVersion",0);
        try { version=service.getPackageManager().getPackageInfo(PKG,0).versionName; }
        catch(android.content.pm.PackageManager.NameNotFoundException ignored) { }
        transition(Step.LIST,600);
    }
    private static long now() { return SystemClock.elapsedRealtime(); }
    private void transition(Step to,int delay) {
        step=to; next=now()+delay; deadline=now()+20000;
    }
    private boolean active() {
        return !closed && token==prefs.getInt("runToken",0) && "RUNNING".equals(prefs.getString("runState",""))
                && Platform.ZHAOPIN.id.equals(prefs.getString("selectedPlatform",""));
    }
    private boolean valid() {
        if(!active()) return false;
        if(!prefs.getBoolean("autoFavorite",false) || !prefs.getBoolean("continuous",false)
                || revision!=prefs.getInt("cfgVersion",0) || !profile.equals(ConfigFingerprint.key(ConfigStore.load(prefs)))) {
            pause("筛选配置已变更"); return false;
        }
        if(now()>deadline) {
            pause(step==Step.LIST ? "请先进入实习推荐列表，再继续" :
                    step==Step.STAR ? "收藏状态确认超时" : "职位详情加载或展开超时");
            return false;
        }
        if(prefs.getInt("favoriteCount",0)>=prefs.getInt("targetCount",40)) {
            prefs.edit().putString("runState","STOPPED").putString("stateReason","已达到目标收藏数").commit();
            return false;
        }
        return true;
    }
    private void pause(String reason) {
        if(!active()) return;
        prefs.edit().putString("runState","PAUSED").putString("stateReason","智联："+reason+
                (clicked ? "，已点击一次，请核对结果" : "")).commit();
    }
    void disconnect() { pause("服务已断开"); closed=true; }
    private static Rect bounds(AccessibilityNodeInfo n) {
        Rect r=new Rect(); n.getBoundsInScreen(r); return r;
    }
    private static AccessibilityNodeInfo one(AccessibilityNodeInfo root,String id) {
        AccessibilityNodeInfo result=null;
        for(AccessibilityNodeInfo n:root.findAccessibilityNodeInfosByViewId(PKG+":id/"+id)) {
            if(!n.isVisibleToUser()) continue;
            if(result!=null) return null;
            result=n;
        }
        return result;
    }
    private AccessibilityNodeInfo current() {
        AccessibilityNodeInfo root=service.getRootInActiveWindow();
        return root!=null && PKG.equals(String.valueOf(root.getPackageName())) && root.getWindowId()==window ? root : null;
    }
    void sample(AccessibilityNodeInfo root) {
        try {
            if(!valid()) return;
            if(root==null) { if(entered) pause("离开智联页面"); return; }
            if(busy || now()<next) return;
            next=now()+450;
            if(!"8.16.1".equals(version) || bounds(root).width()!=2400 || bounds(root).height()!=3392) {
                pause("请使用已验证的智联 8.16.1 和 2400×3392 竖屏"); return;
            }
            if(step==Step.LIST) { scan(root); return; }
            Detail d=ZhaopinAdapter.read(PKG,VisibleTree.read(root,PKG)).detail;
            boolean mismatch;
            if(step==Step.DETAIL && initial!=null) {
                ZhaopinIdentity.InitialDetail.Verdict verdict=initial.sample(cards,selected,d,now());
                if(verdict==ZhaopinIdentity.InitialDetail.Verdict.WAIT) return;
                mismatch=verdict==ZhaopinIdentity.InitialDetail.Verdict.CONFLICT;
                initial=null;
                window=root.getWindowId();
                previous=d.description;
            } else {
                if(d==null) return;
                mismatch=!run.accepts(d);
            }
            if(mismatch) {
                pause("卡片与详情不匹配或重复。卡片 "+job.title+" / "+job.company+" / "+job.salary
                        +"，详情 "+d.title+" / "+d.company+" / "+d.client+" / "+d.salary);
                return;
            }
            if(current()==null) { pause("窗口变化"); return; }
            if(step==Step.BACK) {
                if(!valid() || !service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)) { pause("返回失败"); return; }
                transition(Step.LIST,1300);
            } else if(step==Step.STAR) capture(root,false);
            else prepare(root,d);
        } catch(RuntimeException e) { pause("读取失败 "+e.getClass().getSimpleName()); }
    }
    private String key(Candidate c) {
        try {
            String raw=profile+"\n"+c.title+"\n"+c.company+"\n"+c.salary;
            byte[] bytes=java.security.MessageDigest.getInstance("SHA-256").digest(raw.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder hex=new StringBuilder();
            for(byte b:bytes) hex.append(String.format(Locale.ROOT,"%02x",b&255));
            return Platform.ZHAOPIN.seenKey(hex.toString());
        } catch(java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    private void record(String status,String reason,boolean added) {
        String id=key(job);
        Set<String> seen=new HashSet<>(prefs.getStringSet("seenKeys",Collections.emptySet()));
        if("待确认".equals(status)) deferred.add(id); else seen.add(id);
        String history=HistoryStore.append(prefs,Platform.ZHAOPIN,job.title,job.company,job.salary,status,reason);
        if(!prefs.edit().putStringSet("seenKeys",seen).putString("history",history)
                .putString("lastResult","智联招聘 · "+job.title+" · "+job.company+"\n"+status+" "+reason)
                .putInt("favoriteCount",prefs.getInt("favoriteCount",0)+(added?1:0)).commit()) pause("记录写入失败");
    }
    private static Candidate card(AccessibilityNodeInfo node) {
        ZhaopinPage.Node tree=VisibleTree.read(node,PKG);
        if(tree==null) return null;
        List<Candidate> result=ZhaopinPage.candidates(new ZhaopinPage.Node("","",false,Collections.singletonList(tree)));
        return result.size()==1 ? result.get(0) : null;
    }
    private void scan(AccessibilityNodeInfo root) {
        AccessibilityNodeInfo list=one(root,"rv_home_ship");
        if(list==null || !root.findAccessibilityNodeInfosByViewId(PKG+":id/img_favorite").isEmpty()) return;
        Rect area=bounds(list);
        List<AccessibilityNodeInfo> nodes=new ArrayList<>();
        cards=new ArrayList<>();
        StringBuilder signature=new StringBuilder();
        for(int i=0;i<list.getChildCount();i++) {
            AccessibilityNodeInfo node=list.getChild(i);
            if(node==null || !node.isVisibleToUser() || !node.isClickable()) continue;
            Candidate c=card(node);
            if(c!=null) { nodes.add(node); cards.add(c); signature.append(key(c)).append(bounds(node).top); }
        }
        if(cards.isEmpty()) return;
        if(!entered) {
            entered=true;
            prefs.edit().putString("stateReason","智联推荐列表筛选中").commit();
        }
        window=root.getWindowId();
        for(int i=0;i<cards.size();i++) {
            AccessibilityNodeInfo node=nodes.get(i);
            Rect r=bounds(node);
            if(!area.contains(r) || r.height()<350 || r.bottom>=area.bottom || one(node,"tv_com_desc")==null) continue;
            job=cards.get(i);
            Set<String> seen=prefs.getStringSet("seenKeys",Collections.emptySet());
            if(seen.size()>=5000) { pause("去重记录已满"); return; }
            if(seen.contains(key(job)) || deferred.contains(key(job))) continue;
            selected=i; run=new ZhaopinRun();
            Action action=run.begin(token,true,true,cards,i,config);
            if(action!=Action.OPEN) {
                record(action==Action.REJECT?"不通过":"待确认","卡片："+ZhaopinScreening.card(config,job).reason,false);
                if(!valid()) return;
                continue;
            }
            Candidate fresh=node.refresh()?card(node):null;
            if(fresh==null || !node.isVisibleToUser() || !bounds(node).equals(r) || !fresh.cardText.equals(job.cardText) || !key(fresh).equals(key(job))
                    || !valid() || current()==null || !node.isEnabled() || !node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                pause("卡片变化或打开失败"); return;
            }
            initial=new ZhaopinIdentity.InitialDetail();
            previous=""; collapsed=0; first=null; clicked=false;
            transition(Step.DETAIL,1300); return;
        }
        if(page.equals(signature.toString())) stagnant++; else stagnant=0;
        page=signature.toString();
        if(stagnant>=2) { pause("列表到底或未移动"); return; }
        if(!valid() || current()==null || area.height()<1300 || !gesture(area.centerX(),area.bottom-200,area.top+area.height()/2,550)) {
            pause("列表滑动失败"); return;
        }
        prefs.edit().putInt("scrollCount",prefs.getInt("scrollCount",0)+1).commit();
        transition(Step.LIST,1400);
    }
    private boolean gesture(int x,int y,int end,int duration) {
        Path path=new Path(); path.moveTo(x,y); if(end!=y) path.lineTo(x,end);
        GestureDescription.StrokeDescription stroke=new GestureDescription.StrokeDescription(path,0,duration);
        return service.dispatchGesture(new GestureDescription.Builder().addStroke(stroke).build(),null,null);
    }
    private void prepare(AccessibilityNodeInfo root,Detail d) {
        if(d.description.isEmpty()) return;
        if(!previous.equals(d.description)) { previous=d.description; return; }
        if(collapsed>0 && (d.description.endsWith("展开") || d.description.length()<=collapsed)) return;
        d=d.stableText(previous);
        Action action=run.detail(token,true,true,d,d.description.endsWith("展开")?1:0);
        if(action==Action.EXPAND) { capture(root,true); return; }
        if(action==Action.DEFER) {
            record("待确认","代招公司未核实，未收藏。"+ZhaopinScreening.detail(config,d).reason,false);
            transition(Step.BACK,650);
        } else if(action==Action.REJECT) {
            record("不通过",(collapsed>0?"详情（已展开）：":"详情：")+ZhaopinScreening.detail(config,d).reason,false);
            transition(Step.BACK,650);
        } else if(action==Action.CHECK_FAVORITE) transition(Step.STAR,450);
        else pause("详情内容不完整");
    }
    // Some TextViews appear in the tree but are absent from findAccessibilityNodeInfosByViewId.
    private static void descriptions(AccessibilityNodeInfo node,List<AccessibilityNodeInfo> matches,int depth) {
        if(node==null || !node.isVisibleToUser()) return;
        if(depth>100) throw new IllegalStateException();
        if((PKG+":id/tv_postion_des").equals(node.getViewIdResourceName())) matches.add(node);
        for(int i=0;i<node.getChildCount();i++) descriptions(node.getChild(i),matches,depth+1);
    }
    private static AccessibilityNodeInfo control(AccessibilityNodeInfo root,boolean expand) {
        if(!expand) return one(root,"img_favorite");
        List<AccessibilityNodeInfo> matches=new ArrayList<>();
        descriptions(root,matches,0);
        return matches.size()==1 ? matches.get(0) : null;
    }
    private void capture(AccessibilityNodeInfo root,boolean expand) {
        String id=expand?"tv_postion_des":"img_favorite";
        AccessibilityNodeInfo target=control(root,expand);
        if(target==null) { pause("无法定位 "+id); return; }
        Rect rect=bounds(target);
        if(expand ? rect.top<326 || rect.bottom>3150 || rect.height()<45 :
                !rect.equals(new Rect(2209,184,2272,247))) { pause("控件位置变化"); return; }
        busy=true;
        service.takeScreenshot(0,service.getMainExecutor(),new AccessibilityService.TakeScreenshotCallback() {
            @Override public void onFailure(int error) { busy=false; pause("截图失败 "+error); }
            @Override public void onSuccess(AccessibilityService.ScreenshotResult result) {
                Bitmap hw=null, bitmap=null;
                try {
                    if(!valid()) return;
                    hw=Bitmap.wrapHardwareBuffer(result.getHardwareBuffer(),result.getColorSpace());
                    if(hw==null || hw.getWidth()!=2400 || hw.getHeight()!=3392) { pause("截图尺寸异常"); return; }
                    bitmap=hw.copy(Bitmap.Config.ARGB_8888,false);
                    AccessibilityNodeInfo live=current();
                    AccessibilityNodeInfo control=live==null?null:control(live,expand);
                    Detail d=ZhaopinAdapter.read(PKG,VisibleTree.read(live,PKG)).detail;
                    if(control==null || !control.isEnabled() || !bounds(control).equals(rect)
                            || !run.accepts(d) || !previous.equals(d.description)
                            || !valid() || current()==null) { pause("截图后职位或控件已变"); return; }
                    if(expand) {
                        int x=expandX(bitmap,rect);
                        if(x<0 || !gesture(x,rect.bottom-24,rect.bottom-24,75)) { pause("未能定位正文展开链接"); return; }
                        collapsed=previous.length(); next=now()+950;
                    } else observe(bitmap,rect,control,d.stableText(previous));
                } catch(RuntimeException e) { pause("截图核对失败 "+e.getClass().getSimpleName()); }
                finally {
                    if(bitmap!=null) bitmap.recycle();
                    if(hw!=null) hw.recycle();
                    result.getHardwareBuffer().close(); busy=false;
                }
            }
        });
    }
    /** Blue inline link at the end of the collapsed description, well above the action bar. */
    private static int expandX(Bitmap bitmap,Rect r) {
        int min=r.right,max=-1,count=0;
        int[] line=new int[r.width()*44];
        bitmap.getPixels(line,0,r.width(),r.left,r.bottom-44,r.width(),44);
        for(int i=0;i<line.length;i++) {
            int color=line[i];
            if((color&255)>220 && ((color>>16)&255)<130 && ((color>>8)&255)<165) {
                int x=r.left+i%r.width(); min=Math.min(min,x); max=Math.max(max,x); count++;
            }
        }
        return count>=100 && max-min>=45 && max-min<=95 ? (min+max)/2 : -1;
    }
    private void observe(Bitmap bitmap,Rect r,AccessibilityNodeInfo star,Detail d) {
        int[] pixels=new int[63*63]; bitmap.getPixels(pixels,0,63,r.left,r.top,63,63);
        Appearance a=ZhaopinFavoriteObservation.observe(63,63,pixels);
        if(a==Appearance.UNKNOWN) { pause("星标状态不明"); return; }
        next=now()+700;
        if(first==null) { first=a; return; }
        FavoriteColor.State state=ZhaopinFavoriteObservation.calibrated(version,bitmap.getWidth(),bitmap.getHeight(),first,a);
        first=null;
        Action action=run.observe(token,true,true,d,state);
        if(action==Action.CLICK_ONCE) {
            if(clicked || !valid() || current()==null || !star.refresh() || !star.isVisibleToUser()
                    || !star.isClickable() || !star.isEnabled() || !r.equals(bounds(star))
                    || !(PKG+":id/img_favorite").equals(star.getViewIdResourceName())) { pause("星标控件变化"); return; }
            clicked=true;
            if(!star.performAction(AccessibilityNodeInfo.ACTION_CLICK)) pause("收藏操作未确认");
            next=now()+1600;
        } else if(action==Action.SAVED || action==Action.ALREADY_SAVED) {
            boolean added=action==Action.SAVED;
            record(added?"已收藏":"原已收藏",added?"卡片与详情通过，空心变实心":"星标已点亮，未点击",added);
            clicked=false;
            if(valid()) transition(Step.BACK,650);
        } else if(action!=Action.WAIT) pause("星标状态变化");
    }
}
