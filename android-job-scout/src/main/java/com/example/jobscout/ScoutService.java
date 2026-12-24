package com.example.jobscout;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.graphics.Path;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Display;
import java.util.List;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.Collections;

/** Routes selected-platform runs and their accessibility events. */
public class ScoutService extends AccessibilityService {
    private static final String BOSS = Platform.BOSS.packageName;
    private long lastRead;
    private enum DetailPrep { IDLE, SEEK_COMPANY, WAIT_EXPAND, RETURN_TOP, READY }
    private DetailPrep detailPrep=DetailPrep.IDLE;
    private Candidate preparedCandidate;
    private String preparedJd="", observedJd="";
    private long prepNext;
    private int prepSteps, collapsedLength;
    private int detailRunToken=-1;
    private final PageReadiness readiness = new PageReadiness();
    private boolean isCurrentBossRun(int token) {
        android.content.SharedPreferences p=getSharedPreferences("scout",MODE_PRIVATE);
        return RunEpoch.allows(token,p.getInt("runToken",0),p.getString("runState","STOPPED"),p.getString("selectedPlatform","boss"));
    }
    private void syncRunEpoch(android.content.SharedPreferences p) {
        int token=p.getInt("runToken",0);
        if(detailRunToken==token) return;
        detailRunToken=token; resetDetail(); candidates.clear(); pending=null;
        favoriteInFlight=false; favoriteCandidate=null; readingScreenshot=false; shotSequence++; handledFavorite="";
    }
    private boolean favoriteInFlight;
    private boolean readingScreenshot;
    private long shotSequence;
    private Candidate favoriteCandidate;
    private String handledFavorite = "";
    private enum Phase { SCAN, WAIT_DETAIL, WAIT_FAVORITE, RETURN, WAIT_LIST }
    private Phase phase = Phase.SCAN;
    private Candidate pending;
    private int activeRunToken = -1, unchangedPages;
    private long nextAction, deadline, detailOpenedAt;
    private String previousPage = "";
    private EdgeGuard.Anchor edgeAnchor, expectedAnchor;
    private boolean compositePage;
    private static final class Candidate { final JobIdentity id; final Screening.Result result; final int revision; final String profile,title,company,salary; Candidate(JobIdentity id, Screening.Result result, int revision, String profile,String title,String company,String salary) { this.id=id; this.result=result; this.revision=revision; this.profile=profile; this.title=title; this.company=company; this.salary=salary; } }
    private final List<Candidate> candidates = new ArrayList<>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean currentRun(int token, String platform) {
        android.content.SharedPreferences p=getSharedPreferences("scout",MODE_PRIVATE);
        return "RUNNING".equals(p.getString("runState","STOPPED")) && token==p.getInt("runToken",0)
                && platform.equals(p.getString("selectedPlatform","boss"));
    }
    private String bossVisibleText(AccessibilityNodeInfo root, String id) {
        String value=""; int count=0;
        for(AccessibilityNodeInfo n:root.findAccessibilityNodeInfosByViewId(BOSS+":id/"+id)) {
            if(!n.isVisibleToUser()) continue;
            count++; value=n.getText()==null ? "" : n.getText().toString().trim();
        }
        return count==1 ? value : "";
    }
    private boolean bossPage(AccessibilityNodeInfo root) {
        if(root==null) return false;
        if (!bossVisibleText(root,"tv_job_name").isEmpty() && !bossVisibleText(root,"tv_job_salary").isEmpty()) return true;
        if (detailPrep!=DetailPrep.IDLE && (!bossVisibleText(root,"tv_description").isEmpty() || !bossVisibleText(root,"tv_com_name").isEmpty())) return true;
        if(!recommended(root)) return false;
        AccessibilityNodeInfo list=visibleList(root); if(list==null) return false;
        for(AccessibilityNodeInfo title:list.findAccessibilityNodeInfosByViewId(BOSS+":id/tv_position_name")) {
            if(!title.isVisibleToUser() || title.getText()==null || cleanTitle(title.getText().toString()).isEmpty()) continue;
            AccessibilityNodeInfo card=title;
            while(card!=null && !isCard(card)) card=card.getParent();
            if(card!=null && card.isVisibleToUser() && !bossVisibleText(card,"tv_company_name").isEmpty()
                    && !bossVisibleText(card,"tv_salary_statue").isEmpty()) return true;
        }
        return false;
    }
    /** Called from both accessibility events and the periodic monitor on the main thread. */
    private ShixisengRun sxs;
    private ZhaopinFlow zhaopin;
    private YingjieshengFlow yingjiesheng;
    private void sampleCurrent(int token) {
        android.content.SharedPreferences p=getSharedPreferences("scout",MODE_PRIVATE);
        if (!"RUNNING".equals(p.getString("runState","STOPPED")) || token!=p.getInt("runToken",0)) return;
        syncRunEpoch(p);
        String id=p.getString("selectedPlatform","boss"); Platform selected=Platform.fromId(id);
        if(selected==null) { p.edit().putString("runState","PAUSED").putString("stateReason","未知平台").commit(); return; }
        AccessibilityNodeInfo root=getRootInActiveWindow();
        boolean foreground=root!=null && root.getPackageName()!=null && selected.packageName.contentEquals(root.getPackageName());
        if (selected==Platform.SHIXISENG && p.getBoolean("autoFavorite",false) && p.getBoolean("continuous",false)) {
            if (sxs==null || sxs.token!=token) sxs=new ShixisengRun(this,p);
            sxs.tick();
            return;
        }
        if (selected==Platform.YINGJIESHENG && p.getBoolean("autoFavorite",false) && p.getBoolean("continuous",false)) {
            if (yingjiesheng==null || yingjiesheng.token!=token) yingjiesheng=new YingjieshengFlow(this,p,token);
            yingjiesheng.sample(foreground ? root : null);
            return;
        }
        if (selected==Platform.ZHAOPIN && p.getBoolean("autoFavorite",false) && p.getBoolean("continuous",false)) {
            if (zhaopin==null || zhaopin.token!=token) zhaopin=new ZhaopinFlow(this,p,token);
            zhaopin.sample(foreground ? root : null);
            return;
        }
        ReadOnlyRouter.Result result=null; boolean supported=false;
        if(foreground) {
            if(selected==Platform.BOSS) supported=bossPage(root);
            else { result=ReadOnlyRouter.read(id,selected.packageName,VisibleTree.read(root,selected.packageName),ConfigStore.load(p)); supported=result.ready; }
        }
        if(!currentRun(token,id)) return;
        PageReadiness.Decision decision=readiness.sample(token,p.getInt("runToken",0),true,foreground,supported,SystemClock.elapsedRealtime());
        if(decision==PageReadiness.Decision.FOREGROUND_TIMEOUT || decision==PageReadiness.Decision.PAGE_TIMEOUT || decision==PageReadiness.Decision.ACQUISITION_TIMEOUT) {
            p.edit().putString("runState","PAUSED").putString("stateReason",decision==PageReadiness.Decision.FOREGROUND_TIMEOUT ? "等待所选平台前台超时" : decision==PageReadiness.Decision.PAGE_TIMEOUT ? "等待支持的职位页面超时" : "职位页面获取总时限已到").commit(); return;
        }
        if(decision!=PageReadiness.Decision.READY) return;
        if(selected!=Platform.BOSS) {
            p.edit().putString("lastResult",result.text).putString("runState","PAUSED").putString("stateReason",selected.adapterReady ? "预览完成，自动运行需同时开启自动收藏和连续筛选" : "只读检查已暂停，收藏不可用").commit(); return;
        }
        if (!p.getBoolean("seenBoss",false)) p.edit().putBoolean("seenBoss",true).putString("stateReason",p.getBoolean("continuous",false) ? "连续筛选运行中" : "岗位检查运行中").commit();
        long now=SystemClock.elapsedRealtime();
        if(p.getBoolean("continuous",false) && p.getBoolean("autoFavorite",false) && activeRunToken!=token) { tick(root,p,now); return; }
        if(now-lastRead>=1500) scan(root,p,now);
        if(currentRun(token,id) && p.getBoolean("continuous",false) && p.getBoolean("autoFavorite",false)) tick(root,p,now);
    }
    private final Runnable monitor = new Runnable() {
        @Override public void run() {
            android.content.SharedPreferences p=getSharedPreferences("scout",MODE_PRIVATE);
            sampleCurrent(p.getInt("runToken",0));
            handler.postDelayed(this,1000);
        }
    };
    @Override protected void onServiceConnected() {
        android.content.SharedPreferences p = getSharedPreferences("scout", MODE_PRIVATE);
        candidates.clear(); resetDetail(); detailRunToken=p.getInt("runToken",0); favoriteInFlight = false; favoriteCandidate=null; readingScreenshot = false; shotSequence++; handledFavorite = "";
        if ("RUNNING".equals(p.getString("runState", "STOPPED"))) p.edit().putString("runState", "PAUSED").putString("stateReason", "服务重新连接，请手动继续").putBoolean("seenBoss", false).commit();
        handler.removeCallbacks(monitor); handler.post(monitor);
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        android.content.SharedPreferences p = getSharedPreferences("scout", MODE_PRIVATE);
        if (!"RUNNING".equals(p.getString("runState", "STOPPED"))) return;
        syncRunEpoch(p);
        if (e == null || e.getPackageName() == null) return;
        Platform selected=Platform.fromId(p.getString("selectedPlatform","boss"));
        if (selected==null) { stopFavorite("未知平台"); return; }
        if (selected!=Platform.BOSS) { sampleCurrent(p.getInt("runToken",0)); return; }
        if (!BOSS.contentEquals(e.getPackageName())) {
            Platform incoming=Platform.fromPackage(e.getPackageName());
            AccessibilityNodeInfo activeRoot=getRootInActiveWindow();
            if (incoming!=null && !incoming.adapterReady && activeRoot!=null && activeRoot.getPackageName()!=null && incoming.packageName.contentEquals(activeRoot.getPackageName())) { stopFavorite("平台适配尚未启用："+incoming.label); return; }
            AccessibilityNodeInfo active=getRootInActiveWindow();
            boolean bossStillActive=active!=null && active.getPackageName()!=null && BOSS.contentEquals(active.getPackageName());
            if (!bossStillActive && p.getBoolean("seenBoss", false) && e.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) p.edit().putString("runState", "PAUSED").putString("stateReason", "已离开 BOSS 页面").commit();
            return;
        }
        if (p.getBoolean("continuous",false) && compositePage) {
            AccessibilityNodeInfo source=e.getSource();
            boolean tabClick=e.getEventType()==AccessibilityEvent.TYPE_VIEW_CLICKED && source!=null && !source.findAccessibilityNodeInfosByViewId(BOSS+":id/tv_tab_name").isEmpty();
            boolean pagerScroll=e.getEventType()==AccessibilityEvent.TYPE_VIEW_SCROLLED && source!=null && (BOSS+":id/viewpager").equals(source.getViewIdResourceName());
            if(tabClick || pagerScroll) { stopFavorite("综合推荐标签已切换，请核对页面后继续"); return; }
        }
        sampleCurrent(p.getInt("runToken",0));
    }
    private void scan(AccessibilityNodeInfo root, android.content.SharedPreferences p, long now) {
        if (p.getBoolean("continuous",false) && activeRunToken != p.getInt("runToken",0)) return;
        if (detailPrep!=DetailPrep.IDLE && detailPrep!=DetailPrep.READY) { prepareDetail(root,p,now); return; }
        String title = text(root,"tv_job_name"), salary = text(root,"tv_job_salary"), requirements = text(root,"tv_required_work_exp"), jd = text(root,"tv_description"), status = text(root,"boss_label_tv");
        if (title.isEmpty()) { if(!root.findAccessibilityNodeInfosByViewId(BOSS+":id/tv_position_name").isEmpty()) { resetDetail(); handledFavorite = ""; lastRead = now; readList(root,p,now); } return; }
        if (title.isEmpty() || jd.isEmpty()) return;
        lastRead = now;
        Screening.Config cfg = ConfigStore.load(p);
        Screening.Config basic = ConfigStore.load(p); basic.directionEnabled = false; basic.cardExclusionsEnabled = false;
        Screening.Result result = Screening.card(basic, title + " " + requirements, salary);
        String employer = text(root,"tv_boss_title"), recruiter = text(root,"tv_boss_name");
        Candidate match = null; int matches = 0;
        for (Candidate candidate : candidates) if (candidate.revision == p.getInt("cfgVersion",0) && candidate.id.matchesDetail(title,employer,salary,recruiter)) { match=candidate; matches++; }
        final Candidate selected = match; final boolean unique = matches == 1;
        if(unique && selected!=null && detailPrep==DetailPrep.IDLE) { preparedCandidate=selected; detailPrep=DetailPrep.SEEK_COMPANY; prepNext=0; prepSteps=0; deadline=now+60000; prepareDetail(root,p,now); return; }
        if(detailPrep!=DetailPrep.READY || preparedCandidate==null || !unique || !preparedCandidate.id.fingerprint().equals(selected.id.fingerprint()) || preparedCandidate.revision!=p.getInt("cfgVersion",0)) return;
        jd=preparedJd;
        Screening.Result detail = Screening.detail(cfg, jd);
        Screening.Result overall = Screening.combine(match == null ? null : match.result,detail,matches == 1);
        boolean continuous = p.getBoolean("continuous",false);
        if (continuous) {
            if (phase != Phase.WAIT_DETAIL || pending == null || now-detailOpenedAt < 2000) return;
            if (!unique || selected == null || !pending.id.fingerprint().equals(selected.id.fingerprint())) { if(now-detailOpenedAt>6000) stopFavorite("详情与选中岗位不匹配"); return; }
            if (overall.decision != Screening.Decision.PASS) { finishPending(overall.decision + "（" + overall.reason + "）",false); return; }
            phase=Phase.WAIT_FAVORITE; deadline=now+15000;
        }
        String report = title + "\n" + salary + " · " + requirements + "\n详情页HR信息（不参与筛选）：" + (status.isEmpty() ? "未读取到" : status) + "\n详情字数：" + jd.length() + "\n基础条件：" + result.decision + "（" + result.reason + "）\n详情条件：" + detail.decision + "（" + detail.reason + "）\n综合结果：" + overall.decision + "（" + overall.reason + "）";
        p.edit().putString("lastResult", report + "\n收藏状态：读取中").apply();
        List<AccessibilityNodeInfo> stars = root.findAccessibilityNodeInfosByViewId(BOSS + ":id/iv_favor");
        if (Build.VERSION.SDK_INT < 30 || stars == null || stars.size() != 1) { p.edit().putString("lastResult",report + "\n收藏状态：未知").apply(); if (p.getBoolean("autoFavorite",false) && overall.decision == Screening.Decision.PASS) stopFavorite("无法读取收藏状态"); return; }
        if (favoriteInFlight || readingScreenshot) return;
        Rect bounds = new Rect(); stars.get(0).getBoundsInScreen(bounds);
        readingScreenshot = true; final long sequence = ++shotSequence; final int callbackToken=p.getInt("runToken",0);
        handler.postDelayed(() -> { if (isCurrentBossRun(callbackToken) && readingScreenshot && sequence == shotSequence) { readingScreenshot = false; stopFavorite("收藏截图超时"); } },5000);
        try { takeScreenshot(Display.DEFAULT_DISPLAY, getMainExecutor(), new TakeScreenshotCallback() {
            @Override public void onSuccess(ScreenshotResult shot) {
                if (!isCurrentBossRun(callbackToken) || sequence != shotSequence || !readingScreenshot) { shot.getHardwareBuffer().close(); return; }
                readingScreenshot = false;
                FavoriteColor.State state = starState(shot,bounds);
                AccessibilityNodeInfo current = getRootInActiveWindow();
                if ("RUNNING".equals(p.getString("runState", "STOPPED")) && current != null && current.getPackageName() != null && BOSS.contentEquals(current.getPackageName()) && title.equals(text(current, "tv_job_name"))) {
                    p.edit().putString("lastResult", report + "\n收藏状态：" + state).apply();
                    if (p.getBoolean("autoFavorite",false) && overall.decision == Screening.Decision.PASS && unique && selected != null && (!p.getBoolean("continuous",false) || (pending != null && pending.id.fingerprint().equals(selected.id.fingerprint())))) beginFavorite(selected, state, report);
                }
            }
            @Override public void onFailure(int code) { if (!isCurrentBossRun(callbackToken) || sequence != shotSequence || !readingScreenshot) return; readingScreenshot=false; if ("RUNNING".equals(p.getString("runState", "STOPPED"))) { p.edit().putString("lastResult", report + "\n收藏状态：未知（截图失败 " + code + "）").apply(); if(p.getBoolean("autoFavorite",false)) stopFavorite("收藏截图失败 " + code); } }
        }); } catch (RuntimeException ex) { readingScreenshot=false; stopFavorite("收藏截图不可用"); }
    }
    private void resetDetail() { detailPrep=DetailPrep.IDLE; preparedCandidate=null; preparedJd=""; observedJd=""; prepSteps=0; prepNext=0; }
    private boolean visibleId(AccessibilityNodeInfo root,String id) { for(AccessibilityNodeInfo n:root.findAccessibilityNodeInfosByViewId(BOSS+":id/"+id)) if(n.isVisibleToUser()) return true; return false; }
    private AccessibilityNodeInfo detailScroller(AccessibilityNodeInfo root) {
        AccessibilityNodeInfo found=null; int count=0;
        for(AccessibilityNodeInfo n:root.findAccessibilityNodeInfosByViewId(BOSS+":id/rv_list")) {
            CharSequence cls=n.getClassName();
            if(!n.isVisibleToUser() || !n.isScrollable() || cls==null || !cls.toString().endsWith("RecyclerView")) continue;
            boolean detail=!n.findAccessibilityNodeInfosByViewId(BOSS+":id/tv_description").isEmpty()
                    || !n.findAccessibilityNodeInfosByViewId(BOSS+":id/tv_com_name").isEmpty()
                    || !n.findAccessibilityNodeInfosByViewId(BOSS+":id/tv_job_name").isEmpty();
            if(detail) { found=n; count++; }
        }
        return count==1 ? found : null;
    }
    private void prepareDetail(AccessibilityNodeInfo root,android.content.SharedPreferences p,long now) {
        if(!"RUNNING".equals(p.getString("runState","STOPPED")) || preparedCandidate==null || preparedCandidate.revision!=p.getInt("cfgVersion",0) || now<prepNext) return;
        String currentTitle=text(root,"tv_job_name");
        if(!currentTitle.isEmpty() && !cleanTitle(currentTitle).equals(preparedCandidate.title)) { stopFavorite("职位详情已切换"); resetDetail(); return; }
        if(++prepSteps>30) { stopFavorite("职位详情检查超时"); resetDetail(); return; }
        List<AccessibilityNodeInfo> descriptions=root.findAccessibilityNodeInfosByViewId(BOSS+":id/tv_description");
        AccessibilityNodeInfo description=descriptions.size()==1 ? descriptions.get(0) : null;
        String jd=description==null || description.getText()==null ? "" : description.getText().toString();
        if(detailPrep==DetailPrep.SEEK_COMPANY) {
            if(!jd.isEmpty()) observedJd=jd;
            int pos=jd.indexOf("查看更多");
            if(pos>=0 && description.getText() instanceof android.text.Spanned) {
                android.text.Spanned spanText=(android.text.Spanned)description.getText(); android.text.style.ClickableSpan found=null; int count=0;
                for(android.text.style.ClickableSpan span:spanText.getSpans(0,spanText.length(),android.text.style.ClickableSpan.class)) if(spanText.getSpanStart(span)<=pos && spanText.getSpanEnd(span)>=pos+4) { found=span; count++; }
                if(count>1) { stopFavorite("无法唯一定位查看更多链接"); resetDetail(); return; }
                if(count==1) { try { collapsedLength=jd.length(); found.onClick(null); detailPrep=DetailPrep.WAIT_EXPAND; prepNext=now+1500; return; }
                    catch(RuntimeException ex) { stopFavorite("展开职位详情失败"); resetDetail(); return; } }
            }
            AccessibilityNodeInfo companyNode=null; for(AccessibilityNodeInfo n:root.findAccessibilityNodeInfosByViewId(BOSS+":id/tv_com_name")) if(n.isVisibleToUser()) { if(companyNode!=null) { stopFavorite("公司信息不唯一"); resetDetail(); return; } companyNode=n; }
            Rect descriptionBounds=new Rect(), companyBounds=new Rect(); if(description!=null) description.getBoundsInScreen(descriptionBounds); if(companyNode!=null) companyNode.getBoundsInScreen(companyBounds);
            AccessibilityNodeInfo more=null; int moreCount=0;
            for(AccessibilityNodeInfo n:root.findAccessibilityNodeInfosByText("查看更多")) {
                if(!n.isVisibleToUser() || n.getText()==null || !"查看更多".equals(n.getText().toString().trim())) continue;
                Rect b=new Rect(); n.getBoundsInScreen(b); if(companyNode==null || description==null || b.top<descriptionBounds.top || b.bottom>companyBounds.top) continue;
                AccessibilityNodeInfo clickable=n; for(int i=0;i<3 && clickable!=null && !clickable.isClickable();i++) clickable=clickable.getParent();
                if(clickable==null || !clickable.isClickable() || !clickable.findAccessibilityNodeInfosByViewId(BOSS+":id/tv_com_name").isEmpty()) { stopFavorite("无法点击查看更多"); resetDetail(); return; }
                more=clickable; moreCount++;
            }
            if(moreCount>1) { stopFavorite("无法唯一定位查看更多链接"); resetDetail(); return; }
            if(moreCount==1) { collapsedLength=jd.length(); if(!more.performAction(AccessibilityNodeInfo.ACTION_CLICK)) { stopFavorite("展开职位详情失败"); resetDetail(); return; } detailPrep=DetailPrep.WAIT_EXPAND; prepNext=now+1500; return; }
            if(!visibleId(root,"tv_com_name")) { AccessibilityNodeInfo scroll=detailScroller(root); if(scroll==null || !scroll.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)) { stopFavorite("无法滚动至公司信息"); resetDetail(); return; } prepNext=now+1300; return; }
            if(observedJd.isEmpty()) { stopFavorite("职位描述为空"); resetDetail(); return; }
            preparedJd=observedJd; detailPrep=DetailPrep.RETURN_TOP; prepNext=now+500; return;
        }
        if(detailPrep==DetailPrep.WAIT_EXPAND) {
            if(jd.isEmpty() || jd.contains("查看更多") || jd.length()<=collapsedLength) { stopFavorite("职位详情展开未确认"); resetDetail(); return; }
            preparedJd=jd; detailPrep=DetailPrep.RETURN_TOP; prepNext=now+500; return;
        }
        if(detailPrep==DetailPrep.RETURN_TOP) {
            String title=text(root,"tv_job_name"), employer=text(root,"tv_boss_title"), salary=text(root,"tv_job_salary"), recruiter=text(root,"tv_boss_name");
            if(visibleId(root,"tv_job_name") && preparedCandidate.id.matchesDetail(title,employer,salary,recruiter)) { detailPrep=DetailPrep.READY; prepNext=0; lastRead=0; return; }
            AccessibilityNodeInfo scroll=detailScroller(root); if(scroll==null || !scroll.performAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)) { stopFavorite("无法返回职位详情顶部"); resetDetail(); return; } prepNext=now+1300;
        }
    }
    private void beginFavorite(Candidate candidate, FavoriteColor.State state, String report) {
        String key = candidate.id.fingerprint();
        if (favoriteInFlight || key.isEmpty() || key.equals(handledFavorite)) return;
        handledFavorite = key; favoriteCandidate=candidate;
        android.content.SharedPreferences p=getSharedPreferences("scout",MODE_PRIVATE);
        Set<String> seen=p.getStringSet("seenKeys",Collections.emptySet());
        if(seen.size()>=5000 && !seen.contains(seenKey(candidate))) { stopFavorite("去重记录已满，请清理后继续"); return; }
        if (state == FavoriteColor.State.FILLED) { if (getSharedPreferences("scout",MODE_PRIVATE).getBoolean("continuous",false)) finishPending("已收藏，未点击",false); else markSeen(candidate,"已收藏，未点击"); favoriteCandidate=null; return; }
        if (state != FavoriteColor.State.EMPTY) { stopFavorite("收藏状态无法识别"); return; }
        favoriteInFlight = true;
        final int callbackToken=p.getInt("runToken",0);
        handler.postDelayed(() -> { if(isCurrentBossRun(callbackToken)) favoriteCheck(candidate,report,null,callbackToken); }, 900);
    }
    private void stopFavorite(String reason) {
        favoriteInFlight = false; readingScreenshot = false; shotSequence++;
        android.content.SharedPreferences p = getSharedPreferences("scout",MODE_PRIVATE);
        if ("RUNNING".equals(p.getString("runState","STOPPED"))) {
            android.content.SharedPreferences.Editor edit=p.edit().putString("runState","PAUSED").putString("stateReason",reason);
            Candidate c=pending!=null ? pending : favoriteCandidate;
            if (c!=null) edit.putString("history",HistoryStore.append(p,c.title,c.company,c.salary,(reason.contains("失败") || reason.contains("超时")) ? "失败" : "待确认",reason));
            edit.commit();
        }
        favoriteCandidate=null;
    }
    private String starFailure="收藏检查失败";
    private AccessibilityNodeInfo safeStar(Candidate candidate) {
        android.content.SharedPreferences p = getSharedPreferences("scout",MODE_PRIVATE);
        if (!"boss".equals(p.getString("selectedPlatform","boss")) || detailRunToken!=p.getInt("runToken",0)) { starFailure="平台或任务已变化"; return null; }
        if (!"RUNNING".equals(p.getString("runState","STOPPED"))) { starFailure="任务已停止或暂停"; return null; }
        if (!p.getBoolean("autoFavorite",false)) { starFailure="自动收藏已关闭"; return null; }
        if (p.getInt("cfgVersion",0) != candidate.revision) { starFailure="筛选条件版本已变化"; return null; }
        if (candidate.result.decision != Screening.Decision.PASS) { starFailure="卡片条件未通过"; return null; }
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null || root.getPackageName() == null || !BOSS.contentEquals(root.getPackageName())) { starFailure="无法读取BOSS当前页面"; return null; }
        if (!candidate.id.matchesDetail(text(root,"tv_job_name"),text(root,"tv_boss_title"),text(root,"tv_job_salary"),text(root,"tv_boss_name"))) { starFailure="收藏前岗位身份不匹配"; return null; }
        if (detailPrep!=DetailPrep.READY || preparedCandidate==null || !preparedCandidate.id.fingerprint().equals(candidate.id.fingerprint())) { starFailure="收藏前详情准备状态丢失"; return null; }
        if (Screening.detail(ConfigStore.load(p),preparedJd).decision != Screening.Decision.PASS) { starFailure="收藏前详情条件未通过"; return null; }
        List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByViewId(BOSS + ":id/iv_favor");
        if(nodes==null || nodes.size()!=1) { starFailure="收藏按钮数量异常"; return null; }
        if(!nodes.get(0).isVisibleToUser()) { starFailure="收藏按钮不可见"; return null; }
        if(!nodes.get(0).isEnabled()) { starFailure="收藏按钮未启用"; return null; }
        if(!nodes.get(0).isClickable()) { starFailure="收藏按钮不可点击"; return null; }
        return nodes.get(0);
    }
    private void favoriteCheck(Candidate candidate, String report, FavoriteTransaction transaction, int callbackToken) {
        if (!isCurrentBossRun(callbackToken)) return;
        AccessibilityNodeInfo star = safeStar(candidate);
        if (star == null) { stopFavorite(starFailure); return; }
        Rect bounds = new Rect(); star.getBoundsInScreen(bounds);
        final long sequence = ++shotSequence;
        handler.postDelayed(() -> { if (isCurrentBossRun(callbackToken) && favoriteInFlight && sequence == shotSequence) stopFavorite("收藏截图超时"); },5000);
        try { takeScreenshot(Display.DEFAULT_DISPLAY, getMainExecutor(), new TakeScreenshotCallback() {
            @Override public void onFailure(int code) { if (isCurrentBossRun(callbackToken) && favoriteInFlight && sequence == shotSequence) stopFavorite("收藏截图失败 " + code); }
            @Override public void onSuccess(ScreenshotResult shot) {
                if (!isCurrentBossRun(callbackToken) || !favoriteInFlight || sequence != shotSequence) { shot.getHardwareBuffer().close(); return; }
                shotSequence++;
                FavoriteColor.State state = starState(shot,bounds);
                AccessibilityNodeInfo current = safeStar(candidate);
                if (current == null) { stopFavorite(starFailure); return; }
                Rect currentBounds = new Rect(); current.getBoundsInScreen(currentBounds);
                if (!bounds.equals(currentBounds)) { stopFavorite("收藏按钮位置已变化"); return; }
                FavoriteTransaction tx = transaction == null ? new FavoriteTransaction(candidate.id.fingerprint()) : transaction;
                FavoriteTransaction.Action action = tx.observe(candidate.id.fingerprint(),state);
                if (action == FavoriteTransaction.Action.SUCCESS) { favoriteInFlight=false; if (getSharedPreferences("scout",MODE_PRIVATE).getBoolean("continuous",false)) finishPending("收藏成功",true); else markSeen(candidate,"收藏成功"); favoriteCandidate=null; }
                else if (action == FavoriteTransaction.Action.ALREADY_FAVORITED) { favoriteInFlight=false; if (getSharedPreferences("scout",MODE_PRIVATE).getBoolean("continuous",false)) finishPending("已收藏，未点击",false); else markSeen(candidate,"已收藏，未点击"); favoriteCandidate=null; }
                else if (action == FavoriteTransaction.Action.CLICK_ONCE) {
                    if (!current.performAction(AccessibilityNodeInfo.ACTION_CLICK)) { stopFavorite("收藏按钮点击失败"); return; }
                    handler.postDelayed(() -> { if(isCurrentBossRun(callbackToken)) favoriteCheck(candidate,report,tx,callbackToken); },2000);
                } else { tx.timeout(); stopFavorite("收藏状态或结果未确认，请人工检查"); }
            }
        }); } catch (RuntimeException ex) { stopFavorite("收藏截图不可用"); }
    }
    private FavoriteColor.State starState(ScreenshotResult shot, Rect bounds) {
        FavoriteColor.State state=FavoriteColor.State.UNKNOWN; android.hardware.HardwareBuffer buffer=shot.getHardwareBuffer();
        try { Bitmap hardware=Bitmap.wrapHardwareBuffer(buffer,shot.getColorSpace());
            if (hardware != null) { Bitmap bitmap=hardware.copy(Bitmap.Config.ARGB_8888,false);
                if (bitmap != null && bounds.left>=0 && bounds.top>=0 && bounds.right<=bitmap.getWidth() && bounds.bottom<=bitmap.getHeight() && bounds.width()>=20 && bounds.height()>=20) { int[] pixels=new int[bounds.width()*bounds.height()]; bitmap.getPixels(pixels,0,bounds.width(),bounds.left,bounds.top,bounds.width(),bounds.height()); state=FavoriteColor.classify(pixels); }
                if(bitmap!=null) bitmap.recycle(); hardware.recycle(); }
        } catch (RuntimeException ignored) { } finally { buffer.close(); }
        return state;
    }
    private void readList(AccessibilityNodeInfo root, android.content.SharedPreferences p, long now) {
        if (!recommended(root)) { candidates.clear(); return; }
        List<AccessibilityNodeInfo> titles = root.findAccessibilityNodeInfosByViewId(BOSS + ":id/tv_position_name");
        if (titles == null || titles.isEmpty()) { candidates.clear(); return; }
        AccessibilityNodeInfo list=visibleList(root);
        if (list==null) { candidates.clear(); return; } Rect viewport=new Rect(); list.getBoundsInScreen(viewport);
        Screening.Config cfg = ConfigStore.load(p); String profile=ConfigFingerprint.key(cfg); StringBuilder report = new StringBuilder("岗位卡片初筛："); int count = 0; List<Candidate> current = new ArrayList<>(); edgeAnchor=null; int edgeTop=Integer.MIN_VALUE;
        for (AccessibilityNodeInfo node : titles) {
            AccessibilityNodeInfo card = node;
            while (card != null && !isCard(card)) card = card.getParent();
            if (card == null || !card.isVisibleToUser()) continue;
            Rect cardBounds=new Rect(); card.getBoundsInScreen(cardBounds);
            String title = node.getText() == null ? "" : cleanTitle(node.getText().toString());
            if(node.isVisibleToUser() && !title.isEmpty() && cardBounds.top>edgeTop) { edgeTop=cardBounds.top; edgeAnchor=new EdgeGuard.Anchor(title,text(card,"tv_company_name"),text(card,"tv_salary_statue")); }
            if (!node.isVisibleToUser() || cardBounds.top<=viewport.top || cardBounds.bottom>=viewport.bottom) continue;
            String company = text(card,"tv_company_name"), salary = text(card,"tv_salary_statue");
            String recruiter = text(card,"tv_employer").split("[·•]")[0].trim();
            StringBuilder contents = new StringBuilder(); appendText(card, contents);
            String cardStatus = text(card,"tv_active_status");
            Screening.Result hrResult = Screening.cardHr(cfg, cardStatus);
            Screening.Result result = hrResult.decision == Screening.Decision.PASS ? Screening.card(cfg, contents.toString(), salary) : hrResult;
            current.add(new Candidate(new JobIdentity(title,company,salary,recruiter), result, p.getInt("cfgVersion",0),profile,title,company,salary));
            report.append("\n\n").append(title).append(" · ").append(company).append(" · ").append(salary).append("\n卡片HR状态：").append(cardStatus.isEmpty() ? "无" : cardStatus).append("\n").append(result.decision).append("（").append(result.reason).append("）"); count++;
        }
        candidates.clear(); candidates.addAll(current);
        if (count > 0 && "RUNNING".equals(p.getString("runState","STOPPED"))) { lastRead = now; p.edit().putString("lastResult",report.toString()).apply(); }
    }
    private boolean recommended(AccessibilityNodeInfo root) {
        for (AccessibilityNodeInfo tab : root.findAccessibilityNodeInfosByViewId(BOSS + ":id/tv_tab_label")) if (tab.getText()!=null && "推荐".contentEquals(tab.getText()) && tab.isSelected()) return true;
        for (AccessibilityNodeInfo title : root.findAccessibilityNodeInfosByViewId(BOSS + ":id/tv_title")) if (title.getText()!=null && "综合推荐".contentEquals(title.getText()) && title.isVisibleToUser()) return true;
        return false;
    }
    private boolean isCard(AccessibilityNodeInfo node) { String id=node.getViewIdResourceName(); return (BOSS+":id/view_job_card").equals(id) || (BOSS+":id/boss_job_card_view").equals(id); }
    private String cleanTitle(String title) { return title.replaceFirst("^\\s*@%\\s*","").trim(); }
    private AccessibilityNodeInfo visibleList(AccessibilityNodeInfo root) {
        AccessibilityNodeInfo found=null; int count=0;
        compositePage=!root.findAccessibilityNodeInfosByViewId(BOSS+":id/tv_title").isEmpty() && !root.findAccessibilityNodeInfosByViewId(BOSS+":id/tv_tab_name").isEmpty();
        for(AccessibilityNodeInfo list:root.findAccessibilityNodeInfosByViewId(BOSS+(compositePage ? ":id/recycler_view" : ":id/rv_list"))) {
            if(!list.isVisibleToUser()) continue;
            boolean hasVisibleTitle=false;
            for(AccessibilityNodeInfo title:list.findAccessibilityNodeInfosByViewId(BOSS+":id/tv_position_name")) if(title.isVisibleToUser()) {hasVisibleTitle=true;break;}
            if(hasVisibleTitle) {found=list;count++;}
        }
        return count==1 ? found : null;
    }
    private String seenKey(Candidate candidate) {
        try { byte[] bytes=java.security.MessageDigest.getInstance("SHA-256").digest((candidate.profile + "|" + candidate.id.fingerprint()).getBytes(java.nio.charset.StandardCharsets.UTF_8)); StringBuilder s=new StringBuilder(); for(byte b:bytes) s.append(String.format(java.util.Locale.ROOT,"%02x",b & 255)); return Platform.BOSS.seenKey(s.toString()); }
        catch (java.security.NoSuchAlgorithmException ex) { return ""; }
    }
    private void markSeen(Candidate candidate,String reason) {
        android.content.SharedPreferences p=getSharedPreferences("scout",MODE_PRIVATE); String key=seenKey(candidate); if(key.isEmpty()) { stopFavorite("无法记录岗位"); return; }
        Set<String> values=new HashSet<>(p.getStringSet("seenKeys",Collections.emptySet())); values.add(key);
        if(values.size()>5000) { stopFavorite("去重记录已满，请清理后继续"); return; }
        String status=reason.startsWith("收藏成功") ? "已收藏" : reason.startsWith("已收藏") ? "原已收藏" : reason.startsWith("REJECT") ? "不通过" : "待确认";
        String history=HistoryStore.append(p,candidate.title,candidate.company,candidate.salary,status,reason);
        p.edit().putStringSet("seenKeys",values).putString("history",history).putString("lastResult",candidate.title+" · "+candidate.company+"\n"+reason).commit();
    }
    private void finishPending(String reason, boolean added) {
        if (pending == null || phase != Phase.WAIT_DETAIL && phase != Phase.WAIT_FAVORITE) { stopFavorite("筛选状态异常"); return; }
        android.content.SharedPreferences p=getSharedPreferences("scout",MODE_PRIVATE); markSeen(pending,reason);
        if (!"RUNNING".equals(p.getString("runState","STOPPED"))) return;
        if (added) p.edit().putInt("favoriteCount",p.getInt("favoriteCount",0)+1).commit();
        if (p.getInt("favoriteCount",0)>=p.getInt("targetCount",40)) { p.edit().putString("runState","STOPPED").putString("stateReason","已达到目标收藏数").commit(); pending=null; phase=Phase.SCAN; return; }
        phase=Phase.RETURN; nextAction=SystemClock.elapsedRealtime()+1500;
    }
    private AccessibilityNodeInfo clickableFor(AccessibilityNodeInfo root,Candidate target) {
        AccessibilityNodeInfo found=null; int matches=0;
        for (AccessibilityNodeInfo node:root.findAccessibilityNodeInfosByViewId(BOSS+":id/tv_position_name")) {
            AccessibilityNodeInfo card=node; while(card!=null && !isCard(card)) card=card.getParent();
            if(card==null || node.getText()==null || !node.isVisibleToUser()) continue;
            String recruiter=text(card,"tv_employer").split("[·•]")[0].trim();
            JobIdentity id=new JobIdentity(cleanTitle(node.getText().toString()),text(card,"tv_company_name"),text(card,"tv_salary_statue"),recruiter);
            if(!id.complete() || !id.fingerprint().equals(target.id.fingerprint())) continue;
            AccessibilityNodeInfo click=card; while(click!=null && !click.isClickable()) click=click.getParent();
            if(click==null || !click.isVisibleToUser() || click.findAccessibilityNodeInfosByViewId(BOSS+":id/tv_position_name").size()!=1) continue;
            found=click; matches++;
        }
        return matches==1 ? found : null;
    }
    private void tick(AccessibilityNodeInfo root, android.content.SharedPreferences p, long now) {
        int token=p.getInt("runToken",0);
        if(activeRunToken!=token) { activeRunToken=token; phase=Phase.SCAN; pending=null; resetDetail(); nextAction=now+2500; deadline=0; previousPage=""; edgeAnchor=null; expectedAnchor=null; unchangedPages=0; favoriteInFlight=false; readingScreenshot=false; shotSequence++; candidates.clear(); return; }
        if(now<nextAction || !"RUNNING".equals(p.getString("runState","STOPPED"))) return;
        String detailTitle=text(root,"tv_job_name"); boolean onList=recommended(root);
        if (phase==Phase.WAIT_DETAIL || phase==Phase.WAIT_FAVORITE) { if(now>deadline) stopFavorite(phase==Phase.WAIT_DETAIL ? (detailPrep==DetailPrep.IDLE ? "岗位详情身份未匹配或加载超时" : "岗位详情读取超时") : "收藏处理超时"); return; }
        if (phase==Phase.RETURN) {
            if(onList) { phase=Phase.SCAN; pending=null; nextAction=now+2500; return; }
            if(pending==null || detailTitle.isEmpty() || !pending.id.matchesDetail(detailTitle,text(root,"tv_boss_title"),text(root,"tv_job_salary"),text(root,"tv_boss_name"))) { stopFavorite("返回前岗位身份不一致"); return; }
            if(!performGlobalAction(GLOBAL_ACTION_BACK)) { stopFavorite("无法返回推荐列表"); return; }
            phase=Phase.WAIT_LIST; deadline=now+12000; nextAction=now+2000; return;
        }
        if(phase==Phase.WAIT_LIST) { if(onList) { phase=Phase.SCAN; pending=null; nextAction=now+2500; } else if(now>deadline) stopFavorite("返回推荐列表超时"); return; }
        if(!onList) { stopFavorite("请先打开 BOSS 推荐列表"); return; }
        readList(root,p,now);
        if(candidates.isEmpty()) { stopFavorite("没有可完整读取的推荐卡片"); return; }
        if(expectedAnchor!=null) { List<EdgeGuard.Anchor> complete=new ArrayList<>(); for(Candidate c:candidates) complete.add(new EdgeGuard.Anchor(c.title,c.company,c.salary)); if(!EdgeGuard.uniquelyCovered(expectedAnchor,complete)) { stopFavorite("滚动后边缘岗位无法确认，请检查列表"); return; } expectedAnchor=null; }
        List<String> keys=new ArrayList<>(); for(Candidate c:candidates) if(c.id.complete()) keys.add(c.id.fingerprint()); Collections.sort(keys);
        String signature=String.join("\n",keys);
        unchangedPages=RunGuards.unchanged(previousPage,signature,unchangedPages);
        if(unchangedPages>=2) { stopFavorite("列表滚动后没有新岗位"); return; }
        if(unchangedPages==0) previousPage="";
        Set<String> seen=p.getStringSet("seenKeys",Collections.emptySet());
        if(seen.size()>=5000) { stopFavorite("去重记录已满，请清理后继续"); return; }
        for(Candidate candidate:new ArrayList<>(candidates)) {
            if(!candidate.id.complete()) continue;
            String key=seenKey(candidate); if(key.isEmpty()) { stopFavorite("无法记录岗位"); return; }
            int duplicates=0; for(Candidate other:candidates) if(candidate.id.fingerprint().equals(other.id.fingerprint())) duplicates++;
            RunGuards.Choice choice=RunGuards.choose(seen.contains(key),duplicates,candidate.result.decision);
            if(choice==RunGuards.Choice.SKIP_SEEN) continue;
            if(choice==RunGuards.Choice.AMBIGUOUS) { markSeen(candidate,"岗位身份重复，待确认"); nextAction=now+500; return; }
            if(choice==RunGuards.Choice.SKIP_FILTER) { markSeen(candidate,candidate.result.decision + "（" + candidate.result.reason + "）"); nextAction=now+500; return; }
            AccessibilityNodeInfo click=clickableFor(root,candidate);
            if(click==null) { stopFavorite("无法唯一定位岗位卡片"); return; }
            pending=candidate; phase=Phase.WAIT_DETAIL; detailOpenedAt=now; deadline=now+15000; nextAction=now+2000;
            if(!click.performAction(AccessibilityNodeInfo.ACTION_CLICK)) stopFavorite("岗位卡片点击失败");
            return;
        }
        if(p.getInt("scrollCount",0)>=25) { stopFavorite("已达到滚动次数上限"); return; }
        AccessibilityNodeInfo list=visibleList(root);
        if(list==null) { stopFavorite("列表无法定位"); return; }
        if(edgeAnchor==null || !edgeAnchor.valid()) { stopFavorite("无法确认滚动边界"); return; }
        EdgeGuard.Anchor anchor=edgeAnchor; List<EdgeGuard.Anchor> visibleAnchors=new ArrayList<>();
        for(AccessibilityNodeInfo n:list.findAccessibilityNodeInfosByViewId(BOSS+":id/tv_position_name")) {
            if(!n.isVisibleToUser() || n.getText()==null) continue;
            AccessibilityNodeInfo card=n; while(card!=null && !isCard(card)) card=card.getParent();
            if(card!=null && card.isVisibleToUser()) visibleAnchors.add(new EdgeGuard.Anchor(cleanTitle(n.getText().toString()),text(card,"tv_company_name"),text(card,"tv_salary_statue")));
        }
        if(!EdgeGuard.uniquelyCovered(anchor,visibleAnchors)) { stopFavorite("边缘岗位身份不唯一"); return; }
        boolean scrolled=false;
        {
            Rect rect=new Rect(); list.getBoundsInScreen(rect);
            if(rect.width()<200 || rect.height()<400) { stopFavorite("列表范围异常"); return; }
            Path path=new Path(); path.moveTo(rect.centerX(),rect.top+rect.height()*0.75f); path.lineTo(rect.centerX(),rect.top+rect.height()*0.40f);
            GestureDescription gesture=new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path,0,650)).build();
            int gestureToken=activeRunToken;
            scrolled=dispatchGesture(gesture,new GestureResultCallback(){ @Override public void onCancelled(GestureDescription g) { if(gestureToken==activeRunToken && isCurrentBossRun(gestureToken)) stopFavorite("列表滚动被中断"); } },handler);
        }
        if(!scrolled) { stopFavorite("列表无法继续滚动"); return; }
        expectedAnchor=anchor; previousPage=signature; p.edit().putInt("scrollCount",p.getInt("scrollCount",0)+1).commit(); nextAction=now+5000;
    }
    private void appendText(AccessibilityNodeInfo node, StringBuilder out) {
        if (node.getText() != null) out.append(node.getText()).append(' ');
        for (int i=0; i<node.getChildCount(); i++) { AccessibilityNodeInfo child=node.getChild(i); if (child != null) appendText(child,out); }
    }
    private String text(AccessibilityNodeInfo root, String id) {
        List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByViewId(BOSS + ":id/" + id);
        if (nodes == null || nodes.size() != 1 || nodes.get(0).getText() == null) return "";
        return nodes.get(0).getText().toString();
    }
    @Override public void onInterrupt() { getSharedPreferences("scout", MODE_PRIVATE).edit().putString("runState", "PAUSED").putString("stateReason", "无障碍服务中断").commit(); }
    @Override public void onDestroy() { if(sxs!=null) sxs.disconnect(); if(yingjiesheng!=null) yingjiesheng.disconnect(); if(zhaopin!=null) zhaopin.disconnect(); handler.removeCallbacksAndMessages(null); super.onDestroy(); }
}
