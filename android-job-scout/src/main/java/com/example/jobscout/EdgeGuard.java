package com.example.jobscout;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
public final class EdgeGuard {
    private static String norm(String s) { return s == null ? "" : Normalizer.normalize(s, Normalizer.Form.NFKC).replaceAll("\\s+", "").toLowerCase(Locale.ROOT); }
    public static final class Anchor {
        private final String title, company, salary;
        public Anchor(String title, String company, String salary) { this.title=norm(title); this.company=norm(company); this.salary=norm(salary); }
        public boolean valid() { return !title.isEmpty(); }
        public boolean matches(Anchor other) { return valid() && other != null && title.equals(other.title) && (company.isEmpty() || company.equals(other.company)) && (salary.isEmpty() || salary.equals(other.salary)); }
    }
    public static boolean uniquelyCovered(Anchor anchor, List<Anchor> items) {
        if(anchor==null || !anchor.valid()) return false;
        int count=0; for(Anchor item:items) if(anchor.matches(item)) count++;
        return count==1;
    }
}
