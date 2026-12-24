package com.example.jobscout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Read-only interpretation of one scoped Yingjiesheng accessibility subtree. */
public final class YingjieshengPage {
    public static final String PACKAGE = "com.yjs.android";
    public enum Favorite { UNKNOWN }
    public enum Kind { LIST_CARD, DETAIL }

    public static final class Candidate {
        public final Kind kind;
        public final String cardText;
        public final String title, salary, company, recruiter, requirements, activity, description;
        public final List<String> tags;
        public final boolean descriptionLooksCollapsed;
        public final Favorite favorite = Favorite.UNKNOWN;
        private Candidate(Kind kind, String title, String salary, String company, String recruiter,
                          String requirements, String activity, String description, List<String> tags, String cardText) {
            this.cardText=cardText;
            this.kind = kind; this.title = title; this.salary = salary; this.company = company;
            this.recruiter = recruiter; this.requirements = requirements; this.activity = activity;
            this.description = description; this.tags = Collections.unmodifiableList(new ArrayList<>(tags));
            this.descriptionLooksCollapsed = !expandLabel(description).isEmpty();
        }
        Candidate withCompany(String verifiedCompany) {
            return new Candidate(kind,title,salary,verifiedCompany,recruiter,requirements,activity,description,tags,cardText);
        }
        /** Candidate fields only: never a stable ID or proof of a unique cross-page match. */
        public boolean hasIdentityFields() {
            return !title.isEmpty() && !salary.isEmpty() && !company.isEmpty() && !recruiter.isEmpty();
        }
    }
    private static String extras(Map<String,List<String>> values) {
        StringBuilder text=new StringBuilder();
        for(List<String> group:values.values()) if(group!=null)
            for(String item:group) if(item!=null && !item.isEmpty()) text.append(item).append(' ');
        return text.toString();
    }
    static String expandLabel(String text) {
        for (String label : new String[]{"查看全部","查看更多","展开全部","展开"})
            if (text.endsWith(label)) return label;
        return "";
    }
    private YingjieshengPage() { }
    private static String one(Map<String, List<String>> values, String id) {
        List<String> found = values.get(id);
        if (found == null || found.size() != 1 || found.get(0) == null) return "";
        return found.get(0).trim();
    }
    private static List<String> many(Map<String, List<String>> values, String id) {
        List<String> found = values.get(id);
        if (found == null) return Collections.emptyList();
        List<String> result = new ArrayList<>();
        for (String value : found) if (value != null && !value.trim().isEmpty()) result.add(value.trim());
        return result;
    }
    /** Input keys are resource entry names, values include every node including empty text.
     * Caller must scope input to exactly one card or one detail root and verify the package.
     * Missing or duplicate singleton nodes remain unknown (empty); no clicks are performed. */
    public static Candidate read(String packageName, Kind kind, Map<String, List<String>> values) {
        if (!PACKAGE.equals(packageName) || kind == null || values == null) return null;
        if (kind == Kind.LIST_CARD) return new Candidate(kind, one(values,"tv_job_name"),
                one(values,"tv_salary"), one(values,"tv_co_name_status"), one(values,"bottom_tv"),
                "", one(values,"ht_status_tv"), "", many(values,"tv_tag"), extras(values));
        return new Candidate(kind, one(values,"tv_name"), one(values,"tv_salary"),
                one(values,"companyBrandName"), one(values,"tv_hr"), one(values,"tv_info"),
                one(values,"tv_hr_activity_summary"), one(values,"tv_job_dec"), many(values,"tv_job_tag"),"");
    }
}

