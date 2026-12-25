package com.example.jobscout;

import java.text.Normalizer;
import java.util.Locale;

/** Conservative card-to-detail field matching; not a globally unique platform identifier. */
public final class ZhaopinIdentity {
    public enum Result { MATCH, CONFLICT, UNKNOWN }
    private static String norm(String value) {
        return value==null ? "" : Normalizer.normalize(value,Normalizer.Form.NFKC).replaceAll("\\s+","").toLowerCase(Locale.ROOT);
    }
    private static String title(String text, ZhaopinPage.Detail d) {
        // The inline badge can arrive before the client section. Only remove an
        // object placeholder at the end, never inside the actual job title.
        text=text.trim();
        if(text.endsWith("\uFFFC")) text=text.substring(0,text.length()-1).trim();
        if(d.client.isEmpty()) return norm(text);
        // Only remove a trailing agency badge in the client layout, never arbitrary job-title substrings.
        return norm(text.replaceFirst("(?:\\s*代招|【代招】|\\[代招\\])\\s*$",""));
    }
    private static boolean sameJobFields(ZhaopinPage.Candidate c,ZhaopinPage.Detail d) {
        return c!=null && c.hasIdentityFields() && !title(d.title,d).isEmpty() && !norm(d.salary).isEmpty()
                && title(c.title,d).equals(title(d.title,d)) && norm(c.salary).equals(norm(d.salary));
    }
    public enum Access { FULL, READ_ONLY, MISMATCH }
    public static Access access(java.util.List<ZhaopinPage.Candidate> cards,int index,ZhaopinPage.Detail d) {
        if(cards==null || index<0 || index>=cards.size() || d==null) return Access.MISMATCH;
        if(uniqueMatch(cards,d)==index) return Access.FULL;
        if(d.client.isEmpty() || d.company.isEmpty() || !sameJobFields(cards.get(index),d)) return Access.MISMATCH;
        for(int i=0;i<cards.size();i++) if(i!=index && sameJobFields(cards.get(i),d)) return Access.MISMATCH;
        return Access.READ_ONLY;
    }
    private static boolean differs(String a,String b) {
        String x=norm(a),y=norm(b); return !x.isEmpty() && !y.isEmpty() && !x.equals(y);
    }
    public static Result compare(ZhaopinPage.Candidate card,ZhaopinPage.Detail detail) {
        if(card==null || detail==null) return Result.UNKNOWN;
        boolean clientMatch=detail.client.endsWith("有限公司") && !detail.client.startsWith("某")
                && norm(card.company).equals(norm(detail.client));
        if(differs(title(card.title,detail),title(detail.title,detail)) || (!clientMatch && differs(card.company,detail.company))
                || differs(card.salary,detail.salary)) return Result.CONFLICT;
        if (!card.hasIdentityFields() || title(card.title,detail).isEmpty() || title(detail.title,detail).isEmpty() || norm(detail.company).isEmpty() || norm(detail.salary).isEmpty()) return Result.UNKNOWN;
        return Result.MATCH;
    }
    /** Exactly one complete, matching card among all cards captured from the active list. */
    public static int uniqueMatch(java.util.List<ZhaopinPage.Candidate> cards, ZhaopinPage.Detail detail) {
        if(cards==null || detail==null) return -1;
        int found=-1;
        for(int i=0;i<cards.size();i++) if(compare(cards.get(i),detail)==Result.MATCH) {
            if(found!=-1) return -1;
            found=i;
        }
        return found;
    }
    /** Per opened card. Never used to relax checks after expansion or during a favorite. */
    public static final class InitialDetail {
        public enum Verdict { WAIT, READY, CONFLICT }
        private long firstConflict=-1;
        private ZhaopinPage.Detail prior;
        public Verdict sample(java.util.List<ZhaopinPage.Candidate> cards,int selected,ZhaopinPage.Detail d,long now) {
            if(d==null) { prior=null; return Verdict.WAIT; }
            if(access(cards,selected,d)==Access.MISMATCH) {
                prior=null;
                if(firstConflict<0) firstConflict=now;
                return now-firstConflict<2500 ? Verdict.WAIT : Verdict.CONFLICT;
            }
            boolean stable=prior!=null && prior.title.equals(d.title) && prior.company.equals(d.company)
                    && prior.client.equals(d.client) && prior.salary.equals(d.salary)
                    && !d.description.isEmpty() && prior.description.equals(d.description);
            prior=d;
            return stable ? Verdict.READY : Verdict.WAIT;
        }
    }
    private ZhaopinIdentity() { }
}
