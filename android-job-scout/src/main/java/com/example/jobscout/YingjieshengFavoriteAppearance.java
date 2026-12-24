package com.example.jobscout;

import java.util.Base64;

/** Offline appearance observation for one captured 63x63 icon; never authorizes an action. */
public final class YingjieshengFavoriteAppearance {
    public enum Observation { OUTLINE_LIKE, ORANGE_FILLED_LIKE, UNKNOWN }
    // Binary foreground masks derived from the two locally observed icon crops, not personal data.
    private static final byte[] OUTLINE = Base64.getDecoder().decode("AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAgD8AAAAAAADwfwAAAAAAAPg/AAAAAAAA/j8AAAAAAIAPPgAAAAAAwAMeAAAAAADwAR8AAAAAAHwAHwAAAAAAPoAPAAAAAIAPgA8AAAAA4AOADwAAAADwAIAHAAAAAH4AwA8AAADwHwDAfwAAAP8HAMD/AQD4/wEAwP8PAP4/AACA/w+A/wEAAAD8D+APAAAAAOAP8AEAAAAAwAd4AAAAAADAAzwAAAAAAOABHgAAAAAA8AAPADgADgB4gA8AfIAHAD7ABwD+/wMAH8AHAP//AcAHwAcA/j8A8AHABwD8BwB8AOAHAAAAAD8A4AMAAACADwDgAwAAAOADAOADAAAA+AAA4AEAAAA8AADwAQAAAB8AAPAAAACABwAAeAAAAMADAAA8AAAA4AEAAB4AAADwAAAADwAAAHgAAIAHAAAAPAAAwAMAAAAeAADgAQAAAA8AAHAAAAAABwAAOAAAAIADAAAcAAAAwAEAAA4A/gDgAAAAD+D/A3gAAIAH/P8HPAAAwM///58fAADA/z/4/wcAAOD/A+D/AwAA4D8AgP8AAACAAwAADgAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=");
    private static final byte[] FILLED = Base64.getDecoder().decode("AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAgD8AAAAAAADgPwAAAAAAAPg/AAAAAAAA/j8AAAAAAAD/HwAAAAAAwP8fAAAAAADw/x8AAAAAAPz/HwAAAAAA/v8PAAAAAID//w8AAAAA4P//DwAAAADw//8HAAAAAP7//w8AAADg////PwAAAP//////AQD4//////8PAP7//////w+A////////D+D///////8P8P///////wf4////////A/z///////8B/v/f//f//wD//4P/4P9/gP//AQDw/z+A//8AAPj/D8D/fwAA/P8HwP9/AAD//wHA//8A4P9/AOD//wf//z8A4P//////DwDg//////8DAOD//////wAA4P////8/AADg/////w8AAPD/////BwAA+P////8DAAD8/////wEAAP7/////AAAA/////38AAID/////PwAAwP////8fAADg/////w8AAPD/////BwAA+P////8DAAD8/////wEAAP7/////AAAA/////38AAID/////PwAAwP///f8fAADA/z/4/wcAAOD/A+D/AwAAwD8AgH8AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=");
    private YingjieshengFavoriteAppearance() { }
    private static boolean expected(byte[] mask, int i) { return ((mask[i / 8] >>> (i % 8)) & 1) != 0; }
    /** Exact observed size only. Caller supplies a verified icon crop in row-major ARGB.
     * Output describes visual resemblance only, not favorite state or permission to click. */
    public static Observation observe(int width, int height, int[] pixels) {
        if (width != 63 || height != 63 || pixels == null || pixels.length != 63 * 63) return Observation.UNKNOWN;
        int outlineDiff=0, filledDiff=0, dark=0, orange=0;
        for (int i=0;i<pixels.length;i++) {
            int p=pixels[i]; if ((p >>> 24) != 255) return Observation.UNKNOWN;
            int r=(p >>> 16)&255, g=(p >>> 8)&255, b=p&255;
            boolean d=r<80 && g<80 && b<80, o=r>220 && g>80 && g<180 && b<80;
            if(d) dark++; if(o) orange++;
            if(d != expected(OUTLINE,i)) outlineDiff++;
            if(o != expected(FILLED,i)) filledDiff++;
        }
        // Strict match; no inference for changed size, theme, position, mixed or ambiguous pixels.
        if (outlineDiff <= 39 && orange <= 10 && filledDiff > 39) return Observation.OUTLINE_LIKE;
        if (filledDiff <= 39 && dark <= 10 && outlineDiff > 39) return Observation.ORANGE_FILLED_LIKE;
        return Observation.UNKNOWN;
    }
}
