package com.example.jobscout;

import java.util.ArrayList;
import java.util.List;

/** Pure, read-only extraction from caller-scoped accessibility snapshots. */
public final class ShixisengParser {
    private static final String PREFIX = "com.shixiseng.activity:id/";
    public enum Page { LIST, DETAIL, UNKNOWN }
    public enum Certainty { UNKNOWN }
    public static final class Field {
        public final String id, text;
        public final boolean visible;
        public Field(String id, String text, boolean visible) {
            this.id=id == null ? "" : id; this.text=text == null ? "" : text; this.visible=visible;
        }
    }
    public static final class Snapshot {
        public final String packageName;
        private final List<Field> fields;
        public Snapshot(String packageName, List<Field> fields) {
            this.packageName=packageName == null ? "" : packageName;
            this.fields=fields == null ? new ArrayList<Field>() : new ArrayList<>(fields);
        }
        /** Returns empty for missing, empty or ambiguous visible nodes. */
        public String unique(String suffix) {
            String value=""; int count=0;
            for (Field f: fields) if (f != null && f.visible && (PREFIX+suffix).equals(f.id)) { count++; value=f.text.trim(); }
            return count == 1 ? value : "";
        }
        private int count(String suffix) {
            int count=0; for (Field f:fields) if(f!=null && f.visible && (PREFIX+suffix).equals(f.id)) count++;
            return count;
        }
    }
    public static final class Job {
        public final String title, company, salary, requirements, location, description;
        private Job(String title, String company, String salary, String requirements, String location, String description) {
            this.title=title; this.company=company; this.salary=salary; this.requirements=requirements; this.location=location; this.description=description;
        }
        /** Field agreement has not been shown to establish a unique job identity. */
        public Certainty identity() { return Certainty.UNKNOWN; }
        public FavoriteColor.State favorite() { return FavoriteColor.State.UNKNOWN; }
    }
    public static Page page(Snapshot root) {
        if (root == null || !Platform.SHIXISENG.packageName.equals(root.packageName)) return Page.UNKNOWN;
        boolean list=root.count("tv_job_name") > 0;
        boolean detail=root.count("tv_position") == 1 && root.count("i_position_desc_container") == 1;
        if (list == detail) return Page.UNKNOWN;
        return list ? Page.LIST : Page.DETAIL;
    }
    /** Caller must scope to one visible, complete card, never the entire list. */
    public static Job card(Snapshot card) {
        if (card == null || !Platform.SHIXISENG.packageName.equals(card.packageName)) return null;
        if (card.count("tv_job_name") != 1) return null;
        return new Job(card.unique("tv_job_name"),card.unique("tv_company"),card.unique("tv_salary"),card.unique("actv_desc"),card.unique("actv_work_address"),"");
    }
    /** Caller must scope to the active detail root; description may still be incomplete. */
    public static Job detail(Snapshot root) {
        if (page(root) != Page.DETAIL) return null;
        return new Job(root.unique("tv_position"),root.unique("tv_company"),root.unique("tv_salary"),"", "",root.unique("tv_position_detail"));
    }
    private ShixisengParser() { }
}
