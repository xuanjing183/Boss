package com.example.jobscout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Read-only extraction from a caller-provided accessibility tree. No actions or identity authorization. */
public final class ZhaopinPage {
    public static final String PACKAGE = "com.zhaopin.social";
    public enum Favorite { UNKNOWN }
    public static final class Node {
        public final String id, text;
        public final boolean clickable;
        public final List<Node> children;
        public Node(String id, String text, boolean clickable, List<Node> children) {
            this.id = id == null ? "" : id; this.text = text == null ? "" : text;
            this.clickable = clickable;
            this.children = children == null ? Collections.<Node>emptyList() : new ArrayList<>(children);
        }
    }
    public static final class Candidate {
        public final String title, company, salary, status, cardText;
        private Candidate(String title, String company, String salary, String status, String cardText) {
            this.title = title; this.company = company; this.salary = salary; this.status = status; this.cardText = cardText;
        }
        public boolean hasIdentityFields() { return !title.isEmpty() && !company.isEmpty() && !salary.isEmpty(); }
    }
    public static final class Detail {
        public final String title, company, client, salary, recruiter, status, description;
        public final boolean descriptionComplete;
        public final Favorite favorite = Favorite.UNKNOWN;
        private Detail(Detail d) {
            title=d.title; company=d.company; client=d.client; salary=d.salary; recruiter=d.recruiter;
            status=d.status; description=d.description; descriptionComplete=true;
        }
        /** Android exposes the entire TextView string even when its bottom is off-screen. */
        Detail stableText(String previous) {
            return description.equals(previous) && fullText(description) ? new Detail(this) : this;
        }
        private Detail(Node root) {
            String[] pair = detailIdentityPair(root);
            title = pair[0]; salary = pair[1];
            client = clientName(root);
            company = unique(root, "tv_publisher_detail_info"); recruiter = unique(root, "tv_publisher_name");
            status = unique(root, "tv_online_state"); description = unique(root, "tv_postion_des");
            descriptionComplete = completeDescription(root, description);
        }
    }
    // Only the agency block above the description can name a client.
    private static String clientName(Node root) {
        List<Node> nodes=new ArrayList<>(); flatten(root,nodes);
        boolean publisher=false, section=false;
        String name="";
        for(Node node:nodes) {
            if(full("tv_postion_des").equals(node.id)) break;
            if(full("tv_publisher_detail_info").equals(node.id)) publisher=true;
            if(full("tv_des_title").equals(node.id)) return name;
            if(full("iv_company_name_hr").equals(node.id) && "客户公司".equals(node.text.trim())) {
                if(!publisher || section) return "";
                section=true;
            } else if(section && full("tv_company_name").equals(node.id)) {
                if(!name.isEmpty()) return "";
                name=node.text.trim();
            }
        }
        return "";
    }
    private static String full(String id) { return PACKAGE + ":id/" + id; }
    private static void collect(Node node, String id, List<Node> out) {
        if (node == null) return;
        if (full(id).equals(node.id)) out.add(node);
        for (Node child : node.children) collect(child, id, out);
    }
    private static String unique(Node root, String id) {
        List<Node> nodes = new ArrayList<>(); collect(root, id, nodes);
        return nodes.size() == 1 ? nodes.get(0).text.trim() : "";
    }
    /** Exactly one observed title/salary layout; duplicate, mixed or conflicting layouts are unknown. */
    private static String[] detailIdentityPair(Node root) {
        List<Node> initialTitle = new ArrayList<>(), initialSalary = new ArrayList<>();
        List<Node> pinnedTitle = new ArrayList<>(), pinnedSalary = new ArrayList<>();
        collect(root, "tv_position_name", initialTitle); collect(root, "tv_salary", initialSalary);
        collect(root, "position_detail_title", pinnedTitle); collect(root, "position_detail_salary", pinnedSalary);
        if (initialTitle.size() == 1 && initialSalary.size() == 1 && pinnedTitle.isEmpty() && pinnedSalary.isEmpty())
            return new String[] {initialTitle.get(0).text.trim(), initialSalary.get(0).text.trim()};
        if (pinnedTitle.size() == 1 && pinnedSalary.size() == 1 && initialTitle.isEmpty() && initialSalary.isEmpty())
            return new String[] {pinnedTitle.get(0).text.trim(), pinnedSalary.get(0).text.trim()};
        return new String[] {"", ""};
    }
    private static void flatten(Node node, List<Node> result) {
        if(node==null) return;
        result.add(node);
        for(Node child:node.children) flatten(child,result);
    }
    /** Exclude collapsed or truncated TextView content. */
    private static boolean fullText(String value) {
        String t=value.trim();
        return !t.isEmpty() && !t.endsWith("展开") && !t.endsWith("查看更多") && !t.endsWith("查看全部")
                && !t.endsWith("...") && !t.endsWith("…");
    }
    private static boolean completeDescription(Node root, String description) {
        if(!fullText(description)) return false;
        List<Node> nodes=new ArrayList<>(); flatten(root,nodes);
        int desc=-1, company=-1, descriptions=0, companies=0;
        for(int i=0;i<nodes.size();i++) {
            if(full("tv_postion_des").equals(nodes.get(i).id)) { desc=i; descriptions++; }
            if(full("tv_company_title").equals(nodes.get(i).id) && "公司信息".equals(nodes.get(i).text.trim())) { company=i; companies++; }
        }
        return descriptions==1 && companies==1 && company>desc;
    }
    private static void texts(Node n, StringBuilder b) {
        if (!n.text.trim().isEmpty()) b.append(n.text.trim()).append('\n');
        for (Node child : n.children) texts(child, b);
    }
    /** A nested clickable node containing job fields is an ambiguous card boundary. */
    static boolean hasNestedClickableJobFields(Node card, String pkg, String... fieldIds) {
        for (Node child : card.children) if (clickableJobFields(child, pkg, fieldIds)) return true;
        return false;
    }
    private static boolean clickableJobFields(Node n, String pkg, String[] fieldIds) {
        if (n.clickable) for (String id : fieldIds) {
            List<Node> found = new ArrayList<>(); collectFull(n, pkg + ":id/" + id, found);
            if (!found.isEmpty()) return true;
        }
        for (Node child : n.children) if (clickableJobFields(child, pkg, fieldIds)) return true;
        return false;
    }
    private static void collectFull(Node n, String id, List<Node> out) {
        if (id.equals(n.id)) out.add(n);
        for (Node child : n.children) collectFull(child, id, out);
    }
    /** Only direct clickable children of a verified list are treated as card scopes. */
    public static List<Candidate> candidates(Node list) {
        List<Candidate> result = new ArrayList<>();
        if (list == null) return result;
        for (Node card : list.children) {
            if (!card.clickable || hasNestedClickableJobFields(card, PACKAGE, "tv_job_name", "tv_company_name", "tv_salary")) continue;
            StringBuilder text = new StringBuilder(); texts(card, text);
            Candidate c = new Candidate(unique(card, "tv_job_name"), unique(card, "tv_company_name"),
                    unique(card, "tv_salary"), unique(card, "tv_online"), text.toString());
            if (c.hasIdentityFields()) result.add(c);
        }
        return result;
    }
    /** The caller must verify the package and detail page before passing its tree. */
    public static Detail detail(Node root) { return new Detail(root); }
    private ZhaopinPage() { }
}

