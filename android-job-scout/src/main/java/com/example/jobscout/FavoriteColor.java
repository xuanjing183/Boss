package com.example.jobscout;

/** Conservative classifier for the observed BOSS star; unknown is always safe. */
public final class FavoriteColor {
    public enum State { EMPTY, FILLED, UNKNOWN }
    public static State classify(int[] pixels) {
        if (pixels == null || pixels.length < 400) return State.UNKNOWN;
        int yellow = 0, dark = 0;
        for (int p : pixels) {
            int r = (p >>> 16) & 255, g = (p >>> 8) & 255, b = p & 255;
            if (r > 200 && g > 110 && g < 210 && b < 100) yellow++;
            if (r < 80 && g < 80 && b < 80) dark++;
        }
        double y = (double)yellow / pixels.length, d = (double)dark / pixels.length;
        if (y > .06 && d < .01) return State.FILLED;
        if (d > .025 && y < .002) return State.EMPTY;
        return State.UNKNOWN;
    }
}
