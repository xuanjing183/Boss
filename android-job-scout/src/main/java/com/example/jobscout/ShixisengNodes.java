package com.example.jobscout;

import android.graphics.Rect;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import static com.example.jobscout.ShixisengParser.*;

/** Only the measured portrait layout. Never ascend to a clickable ancestor. */
final class ShixisengNodes {
    static final String PKG=Platform.SHIXISENG.packageName;
    private static final String PREFIX=PKG+":id/";
    static Rect bounds(AccessibilityNodeInfo n) {
        Rect r=new Rect();
        n.getBoundsInScreen(r);
        return r;
    }
    static boolean valid(AccessibilityNodeInfo n) {
        return n!=null && PKG.equals(String.valueOf(n.getPackageName())) && n.isVisibleToUser()
            && n.isEnabled() && !bounds(n).isEmpty();
    }
    private static AccessibilityNodeInfo one(AccessibilityNodeInfo root,String id) {
        if (!valid(root)) return null;
        List<AccessibilityNodeInfo> found=root.findAccessibilityNodeInfosByViewId(PREFIX+id);
        AccessibilityNodeInfo visible=null;
        for(AccessibilityNodeInfo node:found) if(valid(node)) {
            if (visible!=null) return null;
            visible=node;
        }
        return visible;
    }
    private static boolean visible(AccessibilityNodeInfo root,String id) {
        for (AccessibilityNodeInfo node:root.findAccessibilityNodeInfosByViewId(PREFIX+id))
            if (valid(node)) return true;
        return false;
    }
    private static String text(AccessibilityNodeInfo n) {
        return n==null || n.getText()==null ? "" : n.getText().toString().trim();
    }
    private static Snapshot snapshot(AccessibilityNodeInfo root,String... ids) {
        List<Field> fields=new ArrayList<>();
        for (String id:ids) {
            AccessibilityNodeInfo node=one(root,id);
            if (node==null || !bounds(root).contains(bounds(node))) return null;
            fields.add(new Field(PREFIX+id,text(node),true));
        }
        return new Snapshot(PKG,fields);
    }
    static final class Choice {
        Job job;
        AccessibilityNodeInfo node;
        String key, report="";
        Rect area;
        List<Job> rejected=new ArrayList<>();
    }
    static Choice choose(AccessibilityNodeInfo root,Screening.Config cfg,java.util.Set<String> skipped) {
        AccessibilityNodeInfo list=one(root,"rv_list");
        if (list==null || list.getChildCount()==0 || !"推荐".equals(text(one(root,"recommend_job")))
                || visible(root,"tv_position")) return null;
        Choice out=new Choice();
        out.area=bounds(list);
        JSONArray page=new JSONArray().put(root.getWindowId()).put(bounds(list).toString());
        for (int i=0;i<list.getChildCount();i++) {
            AccessibilityNodeInfo n=list.getChild(i);
            if (!valid(n)) continue;
            Job j=card(snapshot(n,"tv_job_name","tv_company","tv_salary","actv_desc","actv_work_address"));
            if (j==null) continue;
            page.put(bounds(n).toString()).put(j.title).put(j.company).put(j.salary).put(j.requirements).put(j.location);
            Screening.Result result=ShixisengReview.screen(cfg,j);
            out.report+=j.title+" "+j.salary+" · "+result.reason+"\n";
            if (!skipped.contains(ShixisengReview.id(cfg,j)) && n.isClickable()
                    && "android.view.ViewGroup".equals(String.valueOf(n.getClassName()))
                    && bounds(n).height()==378 && bounds(n).left==42 && bounds(n).right==2358
                    && bounds(list).contains(bounds(n))) {
                if (result.decision!=Screening.Decision.PASS) { out.rejected.add(j); continue; }
                if (out.job!=null) continue;
                out.job=j;
                out.node=n;
            }
        }
        if (out.job!=null) {
            int matches=0;
            for (AccessibilityNodeInfo title:list.findAccessibilityNodeInfosByViewId(PREFIX+"tv_job_name"))
                if (valid(title) && out.job.title.equals(text(title))) matches++;
            if (matches!=1) return null;
        }
        out.key=page.toString();
        return out;
    }

    static boolean back(AccessibilityNodeInfo root) {
        AccessibilityNodeInfo button=one(root,"title_bar_item_left_back");
        return button!=null && button.isClickable() && bounds(button).equals(new Rect(29,105,108,221))
            && button.performAction(AccessibilityNodeInfo.ACTION_CLICK);
    }
    final AccessibilityNodeInfo heart;
    final String key,body;
    final Rect description;
    final boolean endVisible;

    static boolean followsBody(AccessibilityNodeInfo root,AccessibilityNodeInfo jd) {
        AccessibilityNodeInfo next=one(root,"tv_light_spot_title");
        if (next==null) next=one(root,"tv_delivery_title");
        return next!=null && ("职位亮点".equals(text(next)) || "投递要求".equals(text(next)))
                && bounds(jd).bottom<bounds(next).top;
    }
    static boolean top(AccessibilityNodeInfo root) {
        AccessibilityNodeInfo title=one(root,"tv_position");
        return title!=null && bounds(title).top>=250 && bounds(title).top<=270;
    }
    static AccessibilityNodeInfo bodyNode(AccessibilityNodeInfo root) {
        return one(root,"tv_position_detail");
    }
    static boolean sameBody(AccessibilityNodeInfo jd,String body) {
        return jd!=null && text(jd).equals(body);
    }
    final Screening.Result result;
    private ShixisengNodes(AccessibilityNodeInfo heart,String key,Screening.Result result,String body,Rect description,boolean endVisible) {
        this.endVisible=endVisible;
        this.body=body; this.description=description;
        this.heart=heart;
        this.key=key;
        this.result=result;
    }
    static ShixisengNodes read(AccessibilityNodeInfo root,Job card,Screening.Config cfg) {
        AccessibilityNodeInfo bar=one(root,"title_bar"), req=one(root,"fbl_require");
        if (bar==null || req==null || req.getChildCount()!=5 || bar.getChildCount()!=4
                || visible(root,"tv_job_name")
                || !bounds(bar).equals(new Rect(0,105,2400,221))) return null;
        AccessibilityNodeInfo heart=bar.getChild(1);
        if (!valid(heart) || !heart.isClickable() || heart.getChildCount()!=0
                || !"android.widget.ImageButton".equals(String.valueOf(heart.getClassName()))
                || !bounds(heart).equals(new Rect(2089,105,2168,221))
                || !"举报".equals(text(bar.getChild(3))) || !text(heart).isEmpty()
                || heart.getContentDescription()!=null && heart.getContentDescription().length()>0) return null;
        String[] fields=new String[5];
        for (int i=0;i<5;i++) {
            AccessibilityNodeInfo child=req.getChild(i);
            if (!valid(child) || text(child).isEmpty()) return null;
            fields[i]=text(child);
        }
        AccessibilityNodeInfo jd=bodyNode(root);
        if (jd==null || jd.isClickable()) return null;
        Job job=detail(snapshot(root,"tv_position","tv_company","tv_salary","i_position_desc_container","tv_position_detail"));
        if (job==null) return null;
        String key=new JSONArray().put(root.getWindowId()).put(job.title).put(job.company)
                .put(job.salary).put(new JSONArray(java.util.Arrays.asList(fields))).put(job.description)
                .toString();
        return new ShixisengNodes(heart,key,ShixisengReview.review(cfg,card,job,fields),job.description,bounds(jd),followsBody(root,jd));
    }
}
