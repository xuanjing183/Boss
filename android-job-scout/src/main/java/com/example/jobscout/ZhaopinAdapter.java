package com.example.jobscout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Read-only, fail-closed page recognition for the sampled Zhaopin version. */
public final class ZhaopinAdapter {
    public enum Page { UNKNOWN, LIST, DETAIL }
    public static final class Snapshot {
        public final Page page;
        public final List<ZhaopinPage.Candidate> candidates;
        public final ZhaopinPage.Detail detail;
        private Snapshot(Page page, List<ZhaopinPage.Candidate> candidates, ZhaopinPage.Detail detail) {
            this.page = page; this.candidates = Collections.unmodifiableList(new ArrayList<>(candidates)); this.detail = detail;
        }
    }
    private static void find(ZhaopinPage.Node n, String id, List<ZhaopinPage.Node> result) {
        if (n == null) return;
        if ((ZhaopinPage.PACKAGE + ":id/" + id).equals(n.id)) result.add(n);
        for (ZhaopinPage.Node child : n.children) find(child, id, result);
    }
    private static List<ZhaopinPage.Node> find(ZhaopinPage.Node root, String id) {
        List<ZhaopinPage.Node> result = new ArrayList<>(); find(root, id, result); return result;
    }
    private static Snapshot unknown() { return new Snapshot(Page.UNKNOWN, Collections.<ZhaopinPage.Candidate>emptyList(), null); }
    /** Caller must provide the current foreground package and a tree containing visible nodes only. */
    public static Snapshot read(String foregroundPackage, ZhaopinPage.Node root) {
        if (!ZhaopinPage.PACKAGE.equals(foregroundPackage) || root == null) return unknown();
        List<ZhaopinPage.Node> lists = find(root, "rv_home_ship");
        List<ZhaopinPage.Node> titles = find(root, "position_detail_title");
        List<ZhaopinPage.Node> initialTitles = find(root, "tv_position_name");
        List<ZhaopinPage.Node> favorites = find(root, "img_favorite");
        if (lists.size() == 1 && titles.isEmpty() && initialTitles.isEmpty() && favorites.isEmpty()) {
            List<ZhaopinPage.Candidate> candidates = ZhaopinPage.candidates(lists.get(0));
            if (!candidates.isEmpty()) return new Snapshot(Page.LIST, candidates, null);
        }
        if (lists.isEmpty() && favorites.size() == 1
                && find(root, "similar_job_listview").size() == 1) {
            ZhaopinPage.Detail detail = ZhaopinPage.detail(root);
            if (!detail.title.isEmpty() && !detail.salary.isEmpty() && !detail.company.isEmpty())
                return new Snapshot(Page.DETAIL, Collections.<ZhaopinPage.Candidate>emptyList(), detail);
        }
        return unknown();
    }
    private ZhaopinAdapter() { }
}
