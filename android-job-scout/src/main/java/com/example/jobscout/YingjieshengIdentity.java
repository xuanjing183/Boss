package com.example.jobscout;

import java.text.Normalizer;
import java.util.Locale;

/** Match only within the list captured before opening this detail. */
public final class YingjieshengIdentity {
    public enum Result { MATCH, CONFLICT, UNKNOWN }
    private YingjieshengIdentity() { }
    private static String norm(String value) {
        return value == null ? "" : Normalizer.normalize(value, Normalizer.Form.NFKC)
                .replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
    }
    private static boolean conflict(String a, String b) {
        String x=norm(a), y=norm(b); return !x.isEmpty() && !y.isEmpty() && !x.equals(y);
    }
    public static Result compare(YingjieshengPage.Candidate card, YingjieshengPage.Candidate detail) {
        if (card == null || detail == null || card.kind != YingjieshengPage.Kind.LIST_CARD
                || detail.kind != YingjieshengPage.Kind.DETAIL) return Result.UNKNOWN;
        if (conflict(card.title,detail.title) || conflict(card.salary,detail.salary)
                || conflict(card.recruiter,detail.recruiter)) return Result.CONFLICT;
        if (!card.hasIdentityFields() || !detail.hasIdentityFields()) return Result.UNKNOWN;
        String shortName=norm(card.company), fullName=norm(detail.company);
        if (shortName.equals(fullName) || (shortName.length()>=4 && (fullName.equals(shortName+"有限公司") || fullName.equals(shortName+"股份有限公司"))))
            return Result.MATCH;
        return Result.UNKNOWN;
    }
    static String difference(YingjieshengPage.Candidate card,YingjieshengPage.Candidate d) {
        if(!d.hasIdentityFields()) return "详情字段暂缺";
        if(conflict(card.title,d.title)) return "标题";
        if(conflict(card.salary,d.salary)) return "薪资";
        if(conflict(card.recruiter,d.recruiter)) return "招聘者";
        return compare(card,d)==Result.MATCH ? "同屏重复或详情发生变化" : "公司";
    }
    public static int uniqueMatch(java.util.List<YingjieshengPage.Candidate> cards, YingjieshengPage.Candidate detail) {
        int match=-1;
        if (cards==null || detail==null) return -1;
        for (int i=0;i<cards.size();i++) {
            YingjieshengPage.Candidate card=cards.get(i);
            Result r=compare(card,detail);
            if (r==Result.CONFLICT) continue;
            if (r==Result.UNKNOWN) {
                if (card!=null && card.hasIdentityFields() && detail.hasIdentityFields()
                        && !norm(detail.company).startsWith(norm(card.company))) continue;
                return -1;
            }
            if (match!=-1) return -1;
            match=i;
        }
        return match;
    }
    /** Strict same-detail continuity only; not a platform ID or cross-page proof. */
    static boolean sameDetail(YingjieshengPage.Candidate a, YingjieshengPage.Candidate b) {
        return a != null && b != null && a.kind == YingjieshengPage.Kind.DETAIL
                && b.kind == YingjieshengPage.Kind.DETAIL && a.hasIdentityFields() && b.hasIdentityFields()
                && norm(a.title).equals(norm(b.title)) && norm(a.salary).equals(norm(b.salary))
                && norm(a.company).equals(norm(b.company)) && norm(a.recruiter).equals(norm(b.recruiter));
    }
}
