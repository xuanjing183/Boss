package com.example.jobscout;

/** Bounded foreground and page acquisition; a stale sample never changes timers. */
public final class PageReadiness {
    public enum Decision { IGNORE, WAIT, READY, FOREGROUND_TIMEOUT, PAGE_TIMEOUT, ACQUISITION_TIMEOUT }
    private int token = Integer.MIN_VALUE;
    private long foregroundSince = -1, pageSince = -1, acquisitionSince = -1;
    public Decision sample(int captured, int current, boolean running, boolean foreground, boolean supported, long now) {
        if (!running || captured != current) return Decision.IGNORE;
        if (token != current) { token=current; foregroundSince=-1; pageSince=-1; acquisitionSince=-1; }
        if (acquisitionSince<0 || now<acquisitionSince) acquisitionSince=now;
        if (now-acquisitionSince>=20000) return Decision.ACQUISITION_TIMEOUT;
        if (!foreground) {
            pageSince=-1;
            if (foregroundSince<0 || now<foregroundSince) foregroundSince=now;
            return now-foregroundSince>=8000 ? Decision.FOREGROUND_TIMEOUT : Decision.WAIT;
        }
        foregroundSince=-1;
        if (supported) { pageSince=-1; acquisitionSince=-1; return Decision.READY; }
        if (pageSince<0 || now<pageSince) pageSince=now;
        return now-pageSince>=12000 ? Decision.PAGE_TIMEOUT : Decision.WAIT;
    }
}
