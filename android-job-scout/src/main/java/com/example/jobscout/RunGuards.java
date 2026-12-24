package com.example.jobscout;
public final class RunGuards {
    public enum Choice { SKIP_SEEN, AMBIGUOUS, SKIP_FILTER, OPEN }
    public static Choice choose(boolean seen, int copies, Screening.Decision decision) {
        if(seen) return Choice.SKIP_SEEN;
        if(copies!=1) return Choice.AMBIGUOUS;
        return decision == Screening.Decision.PASS ? Choice.OPEN : Choice.SKIP_FILTER;
    }
    public static int unchanged(String previous, String current, int count) {
        return previous != null && !previous.isEmpty() && previous.equals(current) ? count+1 : 0;
    }
}
