package com.example.jobscout;

/** Pure one-shot detail expansion guard, with no Android actions or collection authorization. */
public final class YingjieshengDetailGuard {
    public enum Action { EXPAND_ONCE, REVIEW, PAUSE }
    private enum Phase { NEW, WAITING, TERMINAL }
    private Phase phase=Phase.NEW;
    private YingjieshengPage.Candidate original;
    private long runToken;

    /** Require the selected card to be the only matching candidate in the original list. */
    public Action begin(long token, boolean running, boolean foreground, boolean identityVerified,
                        int expandControls, YingjieshengPage.Candidate detail) {
        if (phase != Phase.NEW) return stop();
        if (!running || !foreground || !identityVerified || detail == null
                || detail.kind != YingjieshengPage.Kind.DETAIL || !detail.hasIdentityFields()
                || detail.description.isEmpty()) return stop();
        if (!detail.descriptionLooksCollapsed) { phase=Phase.TERMINAL; return Action.REVIEW; }
        if (expandControls != 1) return stop();
        original=detail; runToken=token; phase=Phase.WAITING; return Action.EXPAND_ONCE;
    }
    /** Call after one action, using a freshly read page and current run token. */
    public Action after(long token, boolean running, boolean foreground, boolean identityVerified,
                        boolean actionSucceeded, YingjieshengPage.Candidate detail) {
        if (phase != Phase.WAITING || token != runToken || !running || !foreground || !identityVerified
                || !actionSucceeded || !YingjieshengIdentity.sameDetail(original,detail)
                || detail.descriptionLooksCollapsed || detail.description.length() <= original.description.length()) return stop();
        if (!extendsDescription(original.description,detail.description)) return stop();
        // Growth and absence of a marker do not prove that the description is complete.
        phase=Phase.TERMINAL; return Action.REVIEW;
    }
    static boolean extendsDescription(String before,String after) {
        String label=YingjieshengPage.expandLabel(before);
        if(label.isEmpty() || after.length()<=before.length() || !YingjieshengPage.expandLabel(after).isEmpty()) return false;
        String prefix=before.substring(0,before.length()-label.length()).replaceFirst("[.…\\s\\u3000]+$","");
        return !prefix.isEmpty() && after.startsWith(prefix);
    }
    /** Horizontal center of the orange suffix within the last 100 pixels of the text view. */
    public static int linkCenter(int[] line,int width,int letters) {
        if(width<=0 || line==null || line.length!=width*100) return -1;
        int min=width,max=-1,count=0;
        for(int i=0;i<line.length;i++) {
            int color=line[i];
            if((color&255)<90 && ((color>>16)&255)>225 && ((color>>8)&255)<175) {
                int x=i%width; min=Math.min(min,x); max=Math.max(max,x); count++;
            }
        }
        boolean validWidth=letters==2 ? max-min>=60 && max-min<=90 : letters==4 && max-min>=125 && max-min<=180;
        return validWidth && count>=25*letters ? (min+max)/2 : -1;
    }
    public Action stop() { phase=Phase.TERMINAL; return Action.PAUSE; }
}
