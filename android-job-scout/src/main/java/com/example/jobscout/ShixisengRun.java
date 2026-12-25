package com.example.jobscout;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Path;
import android.accessibilityservice.GestureDescription;
import java.util.HashSet;
import java.util.Set;
import android.os.SystemClock;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;

import com.example.jobscout.FavoriteColor.State;
import static com.example.jobscout.ShixisengNodes.*;

/** One main-thread instance per run. Callbacks revalidate the active session and detail. */
final class ShixisengRun {
    private enum Phase { LIST, OPENING, FIRST, SECOND, VERIFY, BACK }
    private final ScoutService service;
    private final SharedPreferences p;
    private final Screening.Config cfg;
    final int token;
    private final int revision;
    private long deadline,next;
    private Phase phase=Phase.LIST;
    private boolean closed,waiting,clicked,entered;
    private String page,key,lastScroll,version="";
    private String prefix;
    private ShixisengNodes longDetail;
    private boolean returning,verifiedEnd;
    private int detailMoves;
    private int stagnant;
    private ShixisengParser.Job job;
    private ShixisengReview review;
    private final Set<String> seen;

    ShixisengRun(ScoutService s,SharedPreferences prefs) {
        service=s;
        p=prefs;
        token=p.getInt("runToken",0);
        revision=p.getInt("cfgVersion",0);
        cfg=ConfigStore.load(p);
        seen=new HashSet<>(p.getStringSet("seenKeys",java.util.Collections.emptySet()));
        try { version=s.getPackageManager().getPackageInfo(PKG,0).versionName; }
        catch(android.content.pm.PackageManager.NameNotFoundException ignored) {}
        transition(Phase.LIST,700);
    }
    private void transition(Phase to,int delay) {
        phase=to;
        next=SystemClock.elapsedRealtime()+delay;
        deadline=next+18000;
    }
    private boolean current() {
        return !closed && "RUNNING".equals(p.getString("runState","")) && token==p.getInt("runToken",0)
            && Platform.SHIXISENG.id.equals(p.getString("selectedPlatform",""));
    }
    private boolean ok() {
        if (!current()) return false;
        if (!"4.79.0".equals(version)) { pause("需要实习僧 4.79.0"); return false; }
        if (revision!=p.getInt("cfgVersion",0) || !p.getBoolean("autoFavorite",false)
                || !p.getBoolean("continuous",false)) { pause("设置变化"); return false; }
        if (SystemClock.elapsedRealtime()>=deadline) {
            pause(phase==Phase.LIST?"请先竖屏进入推荐列表":"详情或图标读取超时");
            return false;
        }
        if (p.getInt("favoriteCount",0)>=p.getInt("targetCount",40)) {
            p.edit().putString("runState","STOPPED").putString("stateReason","实习僧已达到目标收藏数").commit();
            return false;
        }
        return true;
    }
    void disconnect() { pause("服务已断开"); closed=true; }
    private void pause(String reason) {
        if (!current()) return;
        String message=reason+(clicked?"，已尝试点击一次，请核对收藏列表":"");
        SharedPreferences.Editor edit=p.edit().putString("runState","PAUSED").putString("stateReason","实习僧："+message);
        if (job!=null && phase!=Phase.LIST) edit.putString("lastResult",label(job)+"\n暂停 · "+message);
        edit.commit();
    }
    private String label(ShixisengParser.Job item) {
        return "实习僧 · "+item.title+" · "+item.company+" · "+item.salary;
    }
    private boolean record(ShixisengParser.Job item,String status,String reason,boolean added) {
        if (!current()) return false;
        if (!"待确认".equals(status)) seen.add(ShixisengReview.id(cfg,item));
        String history=HistoryStore.append(p,Platform.SHIXISENG,item.title,item.company,item.salary,status,reason);
        if (!p.edit().putString("history",history).putStringSet("seenKeys",new HashSet<>(seen))
                .putInt("favoriteCount",p.getInt("favoriteCount",0)+(added?1:0))
                .putString("lastResult","实习僧 · "+item.title+" · "+item.company+" · "+item.salary+"\n"+status+" "+reason).commit()) {
            pause("记录保存失败"); return false;
        }
        return true;
    }
    private AccessibilityNodeInfo root() {
        AccessibilityNodeInfo n=service.getRootInActiveWindow();
        return valid(n) ? n : null;
    }
    private void scroll(Choice c) {
        stagnant=c.key.equals(lastScroll)?stagnant+1:0;
        if (stagnant>=2 || c.area.height()<1300) { pause("列表到底或无法滚动"); return; }
        lastScroll=c.key;
        Path path=new Path();
        path.moveTo(c.area.centerX(),c.area.bottom-150);
        path.lineTo(c.area.centerX(),c.area.centerY());
        GestureDescription g=new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path,0,600)).build();
        if (!ok() || !service.dispatchGesture(g,null,null)) { pause("滚动失败"); return; }
        p.edit().putInt("scrollCount",p.getInt("scrollCount",0)+1).apply();
        transition(Phase.LIST,1500);
    }
    private void list(AccessibilityNodeInfo n) {
        if (seen.size()>=5000) { pause("去重记录已满"); return; }
        Choice c=choose(n,cfg,seen);
        if (c==null) { if (entered) pause("列表或岗位不唯一"); return; }
        if (!entered) p.edit().putString("stateReason","实习僧推荐列表筛选中").apply();
        entered=true;
        if (!c.key.equals(page)) { page=c.key; return; }
        page=null;
        for (ShixisengParser.Job rejected:c.rejected) {
            Screening.Result result=ShixisengReview.screen(cfg,rejected);
            if (!record(rejected,result.decision==Screening.Decision.REJECT?"不通过":"待确认","卡片："+result.reason,false)) return;
        }
        Choice fresh=choose(root(),cfg,seen);
        if (fresh==null || !fresh.key.equals(c.key)) { pause("列表变化"); return; }
        if (fresh.job==null) { scroll(fresh); return; }
        job=fresh.job;
        if (c.job==null || !ShixisengReview.id(cfg,job).equals(ShixisengReview.id(cfg,c.job))
                || !ok() || !fresh.node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) { pause("打开岗位失败"); return; }
        p.edit().putString("lastResult",label(job)+"\n正在核对详情").apply();
        key=null; prefix=null;
        longDetail=null; verifiedEnd=false; returning=false; detailMoves=0;
        transition(Phase.OPENING,1500);
    }
    // A clipped TextView still exposes its entire text. Verify the same text at
    // the following section, then return to the title before any heart action.
    private void verifyEnd(AccessibilityNodeInfo root,long now) {
        AccessibilityNodeInfo body=bodyNode(root);
        if (root.getWindowId()!=longDetail.heart.getWindowId() || !sameBody(body,longDetail.body)) {
            pause("滚动后职位正文或窗口变化"); return;
        }
        if (returning && top(root)) {
            ShixisengNodes again=read(root,job,cfg);
            if (again==null || !again.key.equals(longDetail.key)) { pause("返回顶部后岗位变化"); return; }
            verifiedEnd=true;
            longDetail=null;
            key=again.key;
            next=now+500;
            return;
        }
        if (!returning && followsBody(root,body)) returning=true;
        if (++detailMoves>10) { pause("未能核实长正文末尾或返回顶部"); return; }
        Path path=new Path();
        path.moveTo(1100,returning?600:2250);
        path.lineTo(1100,returning?2650:1350);
        next=now+1350;
        if (!ok() || !service.dispatchGesture(new GestureDescription.Builder().addStroke(
                new GestureDescription.StrokeDescription(path,0,650)).build(),null,null)) pause("详情滚动失败");
    }
    void tick() {
        try {
            if (!ok()) return;
            long now=SystemClock.elapsedRealtime();
            AccessibilityNodeInfo n=root();
            if (n==null) { if (entered) pause("离开实习僧"); return; }
            if (waiting || now<next) return;
            next=now+450;
            if (bounds(n).width()!=2400 || bounds(n).height()!=3392) { pause("请使用平板竖屏"); return; }
            if (phase==Phase.LIST) { list(n); return; }
            if (longDetail!=null) { verifyEnd(n,now); return; }
            ShixisengNodes d=read(n,job,cfg);
            if (d==null) {
                if (phase==Phase.OPENING && now<deadline-14000) return;
                pause("详情不完整或布局不支持"); return;
            }
            if (key!=null && !key.equals(d.key)) { pause("详情变化"); return; }
            if (phase==Phase.BACK) {
                if (!back(n)) { pause("返回列表失败"); return; }
                transition(Phase.LIST,1400); return;
            }
            if (phase==Phase.OPENING) {
                if (d.body.endsWith("...查看全部") && prefix==null) {
                    if (key==null) { key=d.key; return; }
                    expand(d,now); return;
                }
                if (prefix!=null && (!d.body.startsWith(prefix) || d.body.length()<=prefix.length() || d.body.endsWith("查看全部"))) {
                    pause("未确认展开完整正文"); return;
                }
                if (d.result.decision==Screening.Decision.UNKNOWN) { pause(d.result.reason); return; }
                if (key==null) { key=d.key; return; }
                if (!d.endVisible && !verifiedEnd) {
                    longDetail=d;
                    p.edit().putString("lastResult",label(job)+"\n正在核对长正文末尾").apply();
                    verifyEnd(n,now);
                    return;
                }
                if (d.result.decision==Screening.Decision.REJECT) {
                    if (record(job,"不通过","详情："+d.result.reason,false)) transition(Phase.BACK,500);
                    return;
                }
                review=new ShixisengReview(key);
                transition(Phase.FIRST,550); return;
            }
            capture(now);
        } catch (RuntimeException ex) { pause("页面检查失败 "+ex.getClass().getSimpleName()); }
    }
    private void expand(ShixisengNodes before,long now) {
        waiting=true;
        service.takeScreenshot(Display.DEFAULT_DISPLAY,service.getMainExecutor(),new AccessibilityService.TakeScreenshotCallback() {
            public void onFailure(int code) { pause("展开截图失败"); }
            public void onSuccess(AccessibilityService.ScreenshotResult shot) {
                Bitmap hw=null,b=null;
                try {
                    if (!ok()) return;
                    android.graphics.Rect rect=before.description;
                    hw=Bitmap.wrapHardwareBuffer(shot.getHardwareBuffer(),shot.getColorSpace());
                    if (hw==null || hw.getWidth()!=2400 || hw.getHeight()!=3392 || rect.bottom>3100 || rect.height()<60) {
                        pause("正文末行不可见"); return;
                    }
                    b=hw.copy(Bitmap.Config.ARGB_8888,false);
                    int[] row=new int[rect.width()*60];
                    b.getPixels(row,0,rect.width(),rect.left,rect.bottom-60,rect.width(),60);
                    int x=ShixisengReview.expandX(row,rect.width());
                    ShixisengNodes d=read(root(),job,cfg);
                    if (x<0 || d==null || !before.description.equals(d.description) || !before.key.equals(d.key) || !ok() || SystemClock.elapsedRealtime()-now>1500) {
                        pause("展开链接变化"); return;
                    }
                    Path path=new Path();
                    path.moveTo(rect.left+x,rect.bottom-25);
                    prefix=d.body.substring(0,d.body.length()-"...查看全部".length());
                    key=null;
                    next=SystemClock.elapsedRealtime()+1200;
                    waiting=false;
                    if (!service.dispatchGesture(new GestureDescription.Builder().addStroke(
                            new GestureDescription.StrokeDescription(path,0,75)).build(),null,null)) pause("展开失败");
                } catch(RuntimeException e) { pause("展开检查失败"); }
                finally {
                    if (b!=null) b.recycle();
                    if (hw!=null) hw.recycle();
                    shot.getHardwareBuffer().close();
                }
            }
        });
    }
    private void capture(long now) {
        waiting=true;
        service.takeScreenshot(Display.DEFAULT_DISPLAY,service.getMainExecutor(),new AccessibilityService.TakeScreenshotCallback() {
            public void onFailure(int error) { pause("截图失败 "+error); }
            public void onSuccess(AccessibilityService.ScreenshotResult shot) {
                try {
                    if (!ok()) return;
                    State state=sample(shot);
                    ShixisengNodes d=read(root(),job,cfg);
                    if (!ok() || SystemClock.elapsedRealtime()-now>1500 || d==null || (!d.endVisible && !verifiedEnd) || !key.equals(d.key)
                            || d.result.decision!=Screening.Decision.PASS || state==State.UNKNOWN) {
                        pause("岗位或图标无法确认"); return;
                    }
                    waiting=false;
                    if (phase==Phase.FIRST) {
                        if (state==State.FILLED) {
                            if (record(job,"原已收藏","红心，未点击",false)) transition(Phase.BACK,500);
                            return;
                        }
                        if (!review.offer(d.key,state)) { pause("图标未知"); return; }
                        transition(Phase.SECOND,900); return;
                    }
                    if (phase==Phase.SECOND && !review.confirm(d.key)) { pause("跨次读取不一致"); return; }
                    FavoriteTransaction.Action action=review.observe(d.key,state);
                    if (phase==Phase.SECOND && action==FavoriteTransaction.Action.CLICK_ONCE && ok()) {
                        transition(Phase.VERIFY,2000);
                        clicked=true;
                        if (!d.heart.performAction(AccessibilityNodeInfo.ACTION_CLICK)) pause("控件未接受点击");
                    } else if (phase==Phase.VERIFY && action==FavoriteTransaction.Action.SUCCESS) {
                        if (!record(job,"已收藏","卡片和详情通过，空心变红心",true)) return;
                        clicked=false;
                        if (ok()) transition(Phase.BACK,600);
                    } else pause("状态变化或未见红心");
                } catch (RuntimeException e) { pause("截图或复核异常"); }
                finally { shot.getHardwareBuffer().close(); }
            }
        });
    }
    private State sample(AccessibilityService.ScreenshotResult shot) {
        Bitmap hw=Bitmap.wrapHardwareBuffer(shot.getHardwareBuffer(),shot.getColorSpace());
        if (hw==null) return State.UNKNOWN;
        Bitmap b=null;
        try {
            if (hw.getWidth()!=2400 || hw.getHeight()!=3392) return State.UNKNOWN;
            b=hw.copy(Bitmap.Config.ARGB_8888,false);
            int[] pixels=new int[79*116];
            b.getPixels(pixels,0,79,2089,105,79,116);
            return ShixisengReview.heart(pixels);
        } finally {
            if (b!=null) b.recycle();
            hw.recycle();
        }
    }
}
