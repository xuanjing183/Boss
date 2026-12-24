package com.example.jobscout;

/** One-shot guard. The caller must establish a stable identity and re-read state after clicking. */
public final class FavoriteTransaction {
    public enum Action { CLICK_ONCE, ALREADY_FAVORITED, WAIT, SUCCESS, STOP }
    private enum Phase { INITIAL, AWAITING_CONFIRMATION, DONE }
    private final String identity;
    private Phase phase = Phase.INITIAL;
    public FavoriteTransaction(String identity) { this.identity = identity == null ? "" : identity.trim(); }
    public Action observe(String currentIdentity, FavoriteColor.State state) {
        if (phase == Phase.DONE) return Action.STOP;
        if (identity.isEmpty() || !identity.equals(currentIdentity) || state == null || state == FavoriteColor.State.UNKNOWN) { phase = Phase.DONE; return Action.STOP; }
        if (phase == Phase.INITIAL) {
            if (state == FavoriteColor.State.FILLED) { phase = Phase.DONE; return Action.ALREADY_FAVORITED; }
            phase = Phase.AWAITING_CONFIRMATION; return Action.CLICK_ONCE;
        }
        if (state == FavoriteColor.State.FILLED) { phase = Phase.DONE; return Action.SUCCESS; }
        return Action.WAIT;
    }
    public Action timeout() { phase = Phase.DONE; return Action.STOP; }
}
