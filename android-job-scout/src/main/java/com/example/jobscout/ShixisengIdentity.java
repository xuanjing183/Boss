package com.example.jobscout;

/** Detects contradictions; agreement is not evidence of a globally unique identity. */
public final class ShixisengIdentity {
    public enum Result { CONFLICT, INSUFFICIENT, CONSISTENT_UNVERIFIED }
    public enum Decision { PAUSE }
    public static Result compare(ShixisengParser.Job card, ShixisengParser.Job detail) {
        if(card == null || detail == null) return Result.INSUFFICIENT;
        if(conflict(card.title,detail.title) || conflict(card.company,detail.company) || conflict(card.salary,detail.salary)) return Result.CONFLICT;
        if(!usable(card.title) || !usable(detail.title) || !usable(card.company) || !usable(detail.company)) return Result.INSUFFICIENT;
        return Result.CONSISTENT_UNVERIFIED;
    }
    private static boolean usable(String s) { return s!=null && !s.trim().isEmpty() && !s.contains("…") && !s.contains("..."); }
    private static boolean conflict(String a,String b) { return usable(a) && usable(b) && !a.trim().equals(b.trim()); }
    /** No observed combination is yet sufficient to authorize an action. */
    public static boolean actionAllowed(Result result) { return false; }
    public static Decision decision(Result result, FavoriteColor.State state) { return Decision.PAUSE; }
    private ShixisengIdentity() { }
}
