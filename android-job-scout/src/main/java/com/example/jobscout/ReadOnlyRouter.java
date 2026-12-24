package com.example.jobscout;

import java.util.*;

/** Pure read-only routing. Results are observations, never permission to act. */
public final class ReadOnlyRouter {
    public static final class Result {
        public final String text;
        public final boolean ready;
        Result(String text, boolean ready) { this.text = text; this.ready = ready; }
    }
    private static void fields(ZhaopinPage.Node n, List<ShixisengParser.Field> out) {
        if (n == null) return;
        out.add(new ShixisengParser.Field(n.id, n.text, true));
        for (ZhaopinPage.Node c : n.children) fields(c, out);
    }
    static void values(ZhaopinPage.Node n, Map<String,List<String>> out) {
        if (n == null) return;
        String prefix = YingjieshengPage.PACKAGE + ":id/";
        if (n.id.startsWith(prefix)) {
            String key=n.id.substring(prefix.length());
            if (!out.containsKey(key)) out.put(key, new ArrayList<String>());
            out.get(key).add(n.text);
        }
        for (ZhaopinPage.Node c : n.children) values(c, out);
    }
    private static int count(ZhaopinPage.Node n, String id) {
        if (n == null) return 0;
        int result=n.id.equals(id) ? 1 : 0;
        for (ZhaopinPage.Node c:n.children) result+=count(c,id);
        return result;
    }
    private static void find(ZhaopinPage.Node n, String id, List<ZhaopinPage.Node> out) {
        if (n == null) return;
        if (id.equals(n.id)) out.add(n);
        for (ZhaopinPage.Node c:n.children) find(c,id,out);
    }
    private static List<ZhaopinPage.Node> find(ZhaopinPage.Node n, String id) {
        List<ZhaopinPage.Node> out=new ArrayList<>(); find(n,id,out); return out;
    }
    private static int shixisengCards(ZhaopinPage.Node root) {
        List<ZhaopinPage.Node> lists=find(root,Platform.SHIXISENG.packageName+":id/rv_list");
        if(lists.size()!=1) return 0;
        int valid=0;
        for(ZhaopinPage.Node card:lists.get(0).children) {
            if(!card.clickable || ZhaopinPage.hasNestedClickableJobFields(card,Platform.SHIXISENG.packageName,"tv_job_name","tv_company","tv_salary")) continue;
            List<ShixisengParser.Field> fs=new ArrayList<>(); fields(card,fs);
            ShixisengParser.Job j=ShixisengParser.card(new ShixisengParser.Snapshot(Platform.SHIXISENG.packageName,fs));
            if(j!=null && !j.title.isEmpty() && !j.company.isEmpty() && !j.salary.isEmpty()) valid++;
        }
        return valid;
    }
    private static int yingjieshengCells(ZhaopinPage.Node node, String cellId) {
        if (cellId.equals(node.id)) {
            // Reject the whole outer scope, including any inner cell, when card boundaries nest.
            if (find(node,cellId).size()!=1 || ZhaopinPage.hasNestedClickableJobFields(node,
                    Platform.YINGJIESHENG.packageName,"tv_job_name","tv_salary","tv_co_name_status")) return 0;
            Map<String,List<String>> map=new HashMap<>(); values(node,map);
            YingjieshengPage.Candidate c=YingjieshengPage.read(Platform.YINGJIESHENG.packageName,YingjieshengPage.Kind.LIST_CARD,map);
            return c!=null && !c.title.isEmpty() && !c.salary.isEmpty() && !c.company.isEmpty() ? 1 : 0;
        }
        int valid=0;
        for (ZhaopinPage.Node child:node.children) valid+=yingjieshengCells(child,cellId);
        return valid;
    }
    private static int yingjieshengCards(ZhaopinPage.Node root) {
        String prefix=Platform.YINGJIESHENG.packageName+":id/";
        List<ZhaopinPage.Node> lists=find(root,prefix+"recyclerView");
        return lists.size()==1 ? yingjieshengCells(lists.get(0),prefix+"cell") : 0;
    }
    public static Result read(String selectedId, String foregroundPackage, ZhaopinPage.Node root) {
        return read(selectedId, foregroundPackage, root, null);
    }
    public static Result read(String selectedId, String foregroundPackage, ZhaopinPage.Node root, Screening.Config config) {
        Platform selected=Platform.fromId(selectedId), actual=Platform.fromPackage(foregroundPackage);
        if (selected==null || selected==Platform.BOSS || selected!=actual || root==null)
            return new Result("页面或平台无法确认；未执行操作", false);
        String summary="页面无法确认";
        if (selected==Platform.ZHAOPIN) {
            ZhaopinAdapter.Snapshot s=ZhaopinAdapter.read(foregroundPackage,root);
            if(s.page==ZhaopinAdapter.Page.LIST) {
                StringBuilder list=new StringBuilder("推荐列表：可读取候选 " + s.candidates.size() + " 条");
                if(config!=null) for(ZhaopinPage.Candidate card:s.candidates) {
                    Screening.Result r=ZhaopinScreening.card(config,card);
                    list.append("\n").append(card.title).append(" · ").append(card.company).append(" · ").append(card.salary)
                        .append("\n卡片初筛：").append(r.decision).append("（").append(r.reason).append("）");
                }
                summary=list.toString();
            }
            else if(s.page==ZhaopinAdapter.Page.DETAIL) summary="职位详情："+s.detail.title+" / "+s.detail.company+" / "+s.detail.salary;
        } else if (selected==Platform.SHIXISENG) {
            List<ShixisengParser.Field> fs=new ArrayList<>(); fields(root,fs);
            ShixisengParser.Snapshot snap=new ShixisengParser.Snapshot(foregroundPackage,fs);
            ShixisengParser.Page page=ShixisengParser.page(snap);
            if(page==ShixisengParser.Page.LIST) { int valid=shixisengCards(root); if(valid>0) summary="职位列表：可读取候选 " + valid + " 条"; }
            else if(page==ShixisengParser.Page.DETAIL) { ShixisengParser.Job job=ShixisengParser.detail(snap); if(job!=null && !job.title.isEmpty()) summary="职位详情："+job.title+" / "+job.company+" / "+job.salary; }
        } else if (selected==Platform.YINGJIESHENG) {
            int titles=count(root,foregroundPackage+":id/tv_name"), cards=count(root,foregroundPackage+":id/tv_job_name");
            if(titles==1 && cards==0 && count(root,foregroundPackage+":id/tv_job_dec")==1) {
                Map<String,List<String>> map=new HashMap<>(); values(root,map);
                YingjieshengPage.Candidate d=YingjieshengPage.read(foregroundPackage,YingjieshengPage.Kind.DETAIL,map);
                if(d!=null && !d.title.isEmpty()) summary="职位详情："+d.title+" / "+d.company+" / "+d.salary;
            } else if(titles==0 && cards>0) { int valid=yingjieshengCards(root); if(valid>0) summary="职位列表：可读取候选 " + valid + " 条"; }
        }
        return new Result(selected.label+" · 只读\n"+summary+"\n身份、描述完整性及收藏状态：待确认；未执行操作", !"页面无法确认".equals(summary));
    }
    private ReadOnlyRouter() { }
}
