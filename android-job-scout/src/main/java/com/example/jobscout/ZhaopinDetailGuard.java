package com.example.jobscout;

/** Guards one detail inspection. No action is authorized without independently verified identity. */
public final class ZhaopinDetailGuard {
    public enum Action { EXPAND_ONCE, REVIEW, PAUSE }
    private enum Phase { NEW, WAITING, DONE }
    private Phase phase=Phase.NEW;
    private String title, company, salary;
    private int token, originalLength;
    public Action begin(int runToken, boolean running, boolean foreground, boolean identityVerified,
                        ZhaopinPage.Detail detail, int expandControls, boolean companyBoundaryVisible) {
        if (phase!=Phase.NEW || !running || !foreground || !identityVerified || detail==null ||
                detail.title.isEmpty() || detail.company.isEmpty() || detail.salary.isEmpty() || detail.description.trim().isEmpty()) return stop();
        if (detail.description.contains("展开")) {
            if (expandControls!=1) return stop();
            title=detail.title; company=detail.company; salary=detail.salary; token=runToken;
            originalLength=detail.description.trim().length(); phase=Phase.WAITING; return Action.EXPAND_ONCE;
        }
        if (!companyBoundaryVisible || expandControls!=0) return stop();
        phase=Phase.DONE; return Action.REVIEW;
    }
    public Action after(int runToken, boolean running, boolean foreground, boolean identityVerified,
                        boolean actionSucceeded, ZhaopinPage.Detail detail, boolean companyBoundaryVisible) {
        if (phase!=Phase.WAITING || runToken!=token || !running || !foreground || !identityVerified || !actionSucceeded || detail==null ||
                !title.equals(detail.title) || !company.equals(detail.company) || !salary.equals(detail.salary) ||
                !companyBoundaryVisible || detail.description.contains("展开") || detail.description.trim().length()<=originalLength) return stop();
        phase=Phase.DONE; return Action.REVIEW;
    }
    public Action stop() { phase=Phase.DONE; return Action.PAUSE; }
}
