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
import com.example.jobscout.YingjieshengPage.Candidate;
import com.example.jobscout.YingjieshengPage.Kind;
import com.example.jobscout.YingjieshengRun.Action;
import com.example.jobscout.YingjieshengFavoriteAppearance.Observation;

/** One instance per run. All state transitions and callbacks execute on the service main thread. */
final class YingjieshengFlow {
    private enum Step { LIST, DETAIL, STAR, BACK }
    private static final String PKG=YingjieshengPage.PACKAGE;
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
    private int stagnant, window, collapsed;
    private YingjieshengRun run;
    private List<Candidate> cards;
    private Candidate job;
    private String probing="", company="", companyText="";
    private boolean returning;
    private Candidate mismatch;
    private int moves;
    private static String label(AccessibilityNodeInfo root,String id) {
        AccessibilityNodeInfo node=one(root,id);
        return node==null || node.getText()==null ? "" : node.getText().toString().trim();
    }
    private void moveDetail(boolean up) {
        if(++moves>8 || current()==null || !valid() ||
                !gesture(1100,up?1180:2510,up?2720:1720,620)) pause("无法滚动核对公司");
        next=now()+1250;
    }
    // Bridge the header and offscreen company only within a single window and identical JD.
    private Candidate detail(AccessibilityNodeInfo root,boolean allowScroll) {
        Candidate d=read(root,Kind.DETAIL);
        if(d==null) return null;
        if(collapsed>0) {
            if(root.getWindowId()!=window || current()==null) { pause("展开后窗口变化"); return null; }
            d=run.afterExpansion(d,true);
            if(step==Step.DETAIL && !d.hasIdentityFields()) return null;
            return d;
        }
        if(!probing.isEmpty()) {
            if(current()==null || !probing.equals(d.description)
                    || !(job.title.equals(d.title) || (d.title.isEmpty() && job.title.equals(label(root,"tv_title"))))) {
                pause("滚动后职位或正文变化"); return null;
            }
            if(!returning) {
                if(d.company.isEmpty()) { moveDetail(false); return null; }
                company=d.company; companyText=probing; returning=true;
                moveDetail(true); return null;
            }
            if(d.title.isEmpty() || d.recruiter.isEmpty() || d.salary.isEmpty()) { moveDetail(true); return null; }
            probing=""; returning=false;
        }
        if(!d.company.isEmpty() || d.description.isEmpty()) return d;
        if(!company.isEmpty() && companyText.equals(d.description) && current()!=null)
            return d.withCompany(company);
        if(allowScroll && job.title.equals(d.title) && job.recruiter.equals(d.recruiter) && job.salary.equals(d.salary)
                && one(root,"rv")!=null && control(root,true)!=null) {
            window=root.getWindowId(); probing=d.description; moves=0; moveDetail(false);
            return null;
        }
        return d;
    }

    YingjieshengFlow(ScoutService service,SharedPreferences prefs,int token) {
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
                && Platform.YINGJIESHENG.id.equals(prefs.getString("selectedPlatform",""));
    }
    private boolean valid() {
        if(!active()) return false;
        if(!prefs.getBoolean("autoFavorite",false) || !prefs.getBoolean("continuous",false)
                || revision!=prefs.getInt("cfgVersion",0) || !profile.equals(ConfigFingerprint.key(ConfigStore.load(prefs)))) {
            pause("筛选配置已变更"); return false;
        }
        if(now()>deadline) {
            pause(step==Step.LIST ? "请先进入首页职位列表，再继续" :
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
        prefs.edit().putString("runState","PAUSED").putString("stateReason","应届生："+reason+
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
            if(root==null) { if(entered) pause("离开应届生页面"); return; }
            if(busy || now()<next) return;
            next=now()+450;
            if(!"11.22.0".equals(version) || bounds(root).width()!=2400 || bounds(root).height()!=3392) {
                pause("请使用已验证的应届生 11.22.0 和 2400×3392 竖屏"); return;
            }
            if(step==Step.LIST) { scan(root); return; }
            Candidate d=detail(root,step==Step.DETAIL);
            if(d==null || d.title.isEmpty()) return;
            if(!d.hasIdentityFields() && step==Step.DETAIL) return;
            if(!run.matches(d)) {
                if(step==Step.DETAIL && collapsed==0 && !YingjieshengIdentity.sameDetail(mismatch,d)) {
                    mismatch=d; previous=""; return;
                }
                pause("卡片与详情不匹配（"+YingjieshengIdentity.difference(job,d)+"）"+job.title+" / "+d.title+" / "+d.company);
                return;
            }
            mismatch=null;
            if(step==Step.DETAIL && previous.isEmpty()) window=root.getWindowId();
            if(current()==null) { pause("窗口变化"); return; }
            if(step==Step.BACK) {
                if(!valid() || current()==null || !service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)) { pause("返回失败"); return; }
                transition(Step.LIST,1300);
            } else if(step==Step.STAR) capture(root,false);
            else prepare(root,d);
        } catch(RuntimeException e) { pause("读取失败 "+e.getClass().getSimpleName()); }
    }
    private String key(Candidate c) {
        try {
            String raw=profile+"\n"+c.title+"\n"+c.company+"\n"+c.salary+"\n"+c.recruiter;
            byte[] bytes=java.security.MessageDigest.getInstance("SHA-256").digest(raw.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder hex=new StringBuilder();
            for(byte b:bytes) hex.append(String.format(Locale.ROOT,"%02x",b&255));
            return Platform.YINGJIESHENG.seenKey(hex.toString());
        } catch(java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    private void record(String status,String reason,boolean added) {
        String id=key(job);
        Set<String> seen=new HashSet<>(prefs.getStringSet("seenKeys",Collections.emptySet()));
        if("待确认".equals(status)) deferred.add(id); else seen.add(id);
        String history=HistoryStore.append(prefs,Platform.YINGJIESHENG,job.title,job.company,job.salary,status,reason);
        if(!prefs.edit().putStringSet("seenKeys",seen).putString("history",history)
                .putString("lastResult","应届生求职 · "+job.title+" · "+job.company+"\n"+status+" "+reason)
                .putInt("favoriteCount",prefs.getInt("favoriteCount",0)+(added?1:0)).commit()) pause("记录写入失败");
    }
    private static Candidate read(AccessibilityNodeInfo node,Kind kind) {
        ZhaopinPage.Node tree=VisibleTree.read(node,PKG);
        if(tree==null) return null;
        Map<String,List<String>> fields=new LinkedHashMap<>();
        ReadOnlyRouter.values(tree,fields);
        if(kind==Kind.DETAIL && fields.containsKey("companyBrandName")) {
            List<String> companies=fields.get("companyBrandName");
            if(companies.size()!=1 || companies.get(0).trim().isEmpty()) return null;
        }
        return YingjieshengPage.read(PKG,kind,fields);
    }
    private static Candidate card(AccessibilityNodeInfo node) {
        if(one(node,"cell")==null || one(node,"tv_job_name")==null) return null;
        return read(node,Kind.LIST_CARD);
    }
    private void scan(AccessibilityNodeInfo root) {
        AccessibilityNodeInfo list=one(root,"recyclerView");
        if(list==null || one(root,"home_viewpager")==null || !root.findAccessibilityNodeInfosByViewId(PKG+":id/iv_favor").isEmpty()) return;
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
            prefs.edit().putString("stateReason","应届生推荐列表筛选中").commit();
        }
        window=root.getWindowId();
        for(int i=0;i<cards.size();i++) {
            AccessibilityNodeInfo node=nodes.get(i);
            Rect r=bounds(node);
            if(!area.contains(r) || r.bottom>=area.bottom) continue;
            job=cards.get(i);
            if(!job.hasIdentityFields()) {
                prefs.edit().putString("lastResult",job.title+" 卡片信息不足，待确认").apply();
                continue;
            }
            Set<String> seen=prefs.getStringSet("seenKeys",Collections.emptySet());
            if(seen.size()>=5000) { pause("去重记录已满"); return; }
            if(seen.contains(key(job)) || deferred.contains(key(job))) continue;
            run=new YingjieshengRun(cards,i,config,token);
            Action action=run.begin(job.cardText);
            if(action!=Action.OPEN) {
                record(action==Action.REJECT?"不通过":"待确认","卡片："+run.reason,false);
                if(!valid()) return;
                continue;
            }
            Candidate fresh=node.refresh()?card(node):null;
            if(fresh==null || !node.isVisibleToUser() || !bounds(node).equals(r) || !fresh.cardText.equals(job.cardText) || !key(fresh).equals(key(job))
                    || !valid() || current()==null || !node.isEnabled() || !node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                pause("卡片变化或打开失败"); return;
            }
            mismatch=null; probing=company=companyText=""; returning=false; previous=""; collapsed=0; clicked=false;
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
    private void prepare(AccessibilityNodeInfo root,Candidate d) {
        if(d.description.isEmpty()) return;
        if(!previous.equals(d.description)) { previous=d.description; return; }
        if(collapsed>0 && (d.descriptionLooksCollapsed || d.description.length()<=collapsed)) return;
        Action action=run.detail(token,d);
        if(action==Action.EXPAND) { capture(root,true); return; }
        if(action==Action.REJECT) {
            record("不通过",(collapsed>0?"详情（已展开）：":"详情：")+run.reason,false);
            transition(Step.BACK,650);
        } else if(action==Action.CHECK) transition(Step.STAR,450);
        else pause(run.reason);
    }
    // Some TextViews appear in the tree but are absent from findAccessibilityNodeInfosByViewId.
    private static void descriptions(AccessibilityNodeInfo node,List<AccessibilityNodeInfo> matches,int depth) {
        if(node==null || !node.isVisibleToUser()) return;
        if(depth>100) throw new IllegalStateException();
        if((PKG+":id/tv_job_dec").equals(node.getViewIdResourceName())) matches.add(node);
        for(int i=0;i<node.getChildCount();i++) descriptions(node.getChild(i),matches,depth+1);
    }
    private static AccessibilityNodeInfo control(AccessibilityNodeInfo root,boolean expand) {
        if(!expand) return one(root,"iv_favor");
        List<AccessibilityNodeInfo> matches=new ArrayList<>();
        descriptions(root,matches,0);
        return matches.size()==1 ? matches.get(0) : null;
    }
    private void capture(AccessibilityNodeInfo root,boolean expand) {
        String id=expand?"tv_job_dec":"iv_favor";
        AccessibilityNodeInfo target=control(root,expand);
        if(target==null) { pause("无法定位 "+id); return; }
        Rect rect=bounds(target);
        if(expand ? rect.top<221 || rect.bottom>3170 || rect.height()<100 :
                !rect.equals(new Rect(2115,132,2178,195))) { pause("控件位置变化"); return; }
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
                    Candidate d=live==null?null:detail(live,false);
                    if(control==null || !control.isEnabled() || !bounds(control).equals(rect)
                            || !run.matches(d) || !previous.equals(d.description)
                            || !valid() || current()==null) { pause("截图后职位或控件已变"); return; }
                    if(expand) {
                        if(!control.isClickable() || !d.descriptionLooksCollapsed) { pause("展开控件变化"); return; }
                        int x=expandX(bitmap,rect,YingjieshengPage.expandLabel(d.description).length());
                        if(x<0 || !gesture(x,rect.bottom-65,rect.bottom-65,75)) { pause("未能定位正文展开链接"); return; }
                        collapsed=previous.length(); next=now()+950;
                    } else observe(bitmap,rect,control,d);
                } catch(RuntimeException e) { pause("截图核对失败 "+e.getClass().getSimpleName()); }
                finally {
                    if(bitmap!=null) bitmap.recycle();
                    if(hw!=null) hw.recycle();
                    result.getHardwareBuffer().close(); busy=false;
                }
            }
        });
    }
    /** Orange inline link at the end of the collapsed description, well above the action bar. */
    private static int expandX(Bitmap bitmap,Rect r,int letters) {
        int[] line=new int[r.width()*100];
        bitmap.getPixels(line,0,r.width(),r.left,r.bottom-100,r.width(),100);
        int offset=YingjieshengDetailGuard.linkCenter(line,r.width(),letters);
        return offset<0 ? -1 : r.left+offset;
    }
    private void observe(Bitmap bitmap,Rect r,AccessibilityNodeInfo star,Candidate d) {
        int[] pixels=new int[63*63]; bitmap.getPixels(pixels,0,63,r.left,r.top,63,63);
        Observation a=YingjieshengFavoriteAppearance.observe(63,63,pixels);
        next=now()+700;
        Action action=run.observe(token,d,a);
        if(action==Action.CLICK) {
            if(clicked || !valid() || current()==null || !star.refresh() || !star.isVisibleToUser()
                    || !star.isClickable() || !star.isEnabled() || !r.equals(bounds(star))
                    || !(PKG+":id/iv_favor").equals(star.getViewIdResourceName())) { pause("星标控件变化"); return; }
            clicked=true;
            if(!star.performAction(AccessibilityNodeInfo.ACTION_CLICK)) pause("收藏操作未确认");
            next=now()+1600;
        } else if(action==Action.SAVED || action==Action.EXISTING) {
            boolean added=action==Action.SAVED;
            record(added?"已收藏":"原已收藏",added?"卡片与详情通过，空心变实心":"星标已点亮，未点击",added);
            clicked=false;
            if(valid()) transition(Step.BACK,650);
        } else if(action!=Action.CHECK) pause(run.reason);
    }
}
