package com.example.jobscout;

import java.util.Base64;

/** Offline visual observation for one sampled device and exact node crop; not authorization. */
public final class ZhaopinFavoriteObservation {
    public enum Appearance { OUTLINE, YELLOW_FILLED, UNKNOWN }
    private static final byte[] FILLED = Base64.getDecoder().decode("AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAgAAAAAAAAADwAAAAAAAAAPwAAAAAAAAAfwAAAAAAAIB/AAAAAAAAwD8AAAAAAADgPwAAAAAAAPA/AAAAAAAA/z8AAAAAAID/HwAAAAAA4P8fAAAAAAD4/z8AAAAAAP7//wAAAAD+////BwAA4P////8fAAD4/////z8AgP//////PwCA//////8fAID//////wMAgP//////AQDA//////8AAMD/////PwAAwP////8PAADA/////wMAAMD/////AAAA4P///38AAADg////HwAAAOD///8HAAAA8P///wEAAAD4////AAAAAPz//38AAAAA/v//PwAAAAD///8fAAAAgP///w8AAADA////DwAAAOD///8HAAAA8P///wMAAAD4////AQAAAPz///8AAAAA/j/+fwAAAID/A/g/AAAAwH8A4B8AAADABwDADwAAAEAAAAADAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=");
    private static final byte[] OUTLINE = Base64.getDecoder().decode("AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAPgAAAAAAAAA/gAAAAAAAIDjAAAAAAAAwGAAAAAAAABwcAAAAAAAABxwAAAAAAAABjAAAAAAAIADOAAAAAAA4AA4AAAAAAAwABgAAAAAAB4APAAAAADwBwD8AQAAAP8AAPgHAADwDwAA4B8AADwAAAAAHgAABwAAAAAcAIABAAAAAAwAwAAAAAAABgBgAAAAAAADAGAAAAAAwAAAcAAAAABwAABwAAAAABwAAHAAAAAABwAAMAAAAIABAAA4AAAA4AAAADgAAAA4AAAAOAAAAA4AAAA4AACAAwAAABwAAMABAAAADgAA4AAAAAAHAABwAAAAgAEAADAAAADAAAAAGAAAAGAAAAAMAAAAMAAAAAYAAAAYAAAAAwAAAAwAAIABAAAABsAHwAAAAAAD+A9gAAAAgIEfPzAAAADA8QN+HAAAAMA/APgHAAAAwAMA4AEAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=");
    private static boolean bit(byte[] mask, int i) { return ((mask[i/8] >>> (i%8)) & 1)!=0; }
    public static Appearance observe(int width, int height, int[] pixels) {
        if(width!=63 || height!=63 || pixels==null || pixels.length!=63*63) return Appearance.UNKNOWN;
        int yellowDiff=0, darkDiff=0, yellow=0, dark=0;
        for(int i=0;i<pixels.length;i++) {
            int p=pixels[i]; if((p>>>24)!=255) return Appearance.UNKNOWN;
            int r=(p>>>16)&255,g=(p>>>8)&255,b=p&255;
            boolean y=r>200 && g>110 && b<120, d=r<80 && g<80 && b<80;
            if(y) yellow++; if(d) dark++;
            if(y!=bit(FILLED,i)) yellowDiff++;
            if(d!=bit(OUTLINE,i)) darkDiff++;
        }
        if(yellowDiff<=39 && dark<=10 && darkDiff>39) return Appearance.YELLOW_FILLED;
        if(darkDiff<=39 && yellow<=10 && yellowDiff>39) return Appearance.OUTLINE;
        return Appearance.UNKNOWN;
    }
    public static FavoriteColor.State calibrated(String version,int width,int height,Appearance first,Appearance second) {
        if(!"8.16.1".equals(version) || width!=2400 || height!=3392 || first!=second) return FavoriteColor.State.UNKNOWN;
        if(first==Appearance.OUTLINE) return FavoriteColor.State.EMPTY;
        if(first==Appearance.YELLOW_FILLED) return FavoriteColor.State.FILLED;
        return FavoriteColor.State.UNKNOWN;
    }
    /** One sample is not sufficient to authorize automated collection. */
    public static FavoriteColor.State safeState(Appearance appearance) { return FavoriteColor.State.UNKNOWN; }
    private ZhaopinFavoriteObservation() { }
}
