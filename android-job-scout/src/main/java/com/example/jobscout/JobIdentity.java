package com.example.jobscout;

import java.text.Normalizer;
import java.util.Locale;

/** A conservative cross-screen match, not a unique platform job ID. */
public final class JobIdentity {
    private final String title, company, salary, recruiter;
    public JobIdentity(String title, String company, String salary, String recruiter) {
        this.title = normalize(title); this.company = normalize(company);
        this.salary = normalize(salary); this.recruiter = normalize(recruiter);
    }
    private static String normalize(String s) {
        return s == null ? "" : Normalizer.normalize(s, Normalizer.Form.NFKC).replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
    }
    public boolean complete() { return !title.isEmpty() && !company.isEmpty() && !salary.isEmpty() && !recruiter.isEmpty(); }
    /** Detail employer is rendered as company + separator + recruiter role. */
    public boolean matchesDetail(String detailTitle, String employer, String detailSalary, String detailRecruiter) {
        if (!complete()) return false;
        String e = normalize(employer);
        int separator = e.indexOf('•');
        if (separator < 0) separator = e.indexOf('·');
        String detailCompany = separator < 0 ? "" : e.substring(0, separator);
        boolean companyMatches = company.equals(detailCompany);
        if (!companyMatches && detailCompany.endsWith("...")) {
            String prefix = detailCompany.substring(0, detailCompany.length()-3);
            companyMatches = prefix.length() >= 4 && company.startsWith(prefix) && company.length() > prefix.length();
        }
        return title.equals(normalize(detailTitle)) && companyMatches
                && salary.equals(normalize(detailSalary)) && recruiter.equals(normalize(detailRecruiter));
    }
    /** Locally scoped fingerprint used only for collision detection, not as a BOSS identifier. */
    public String fingerprint() { return complete() ? title + "\u001f" + company + "\u001f" + salary + "\u001f" + recruiter : ""; }
}
