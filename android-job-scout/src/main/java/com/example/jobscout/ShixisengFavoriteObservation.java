package com.example.jobscout;

/** Diagnostic only: one observed device, version, orientation, theme and exact crop size. */
public final class ShixisengFavoriteObservation {
    public enum Appearance { OUTLINE, RED_HEART, UNKNOWN }
    /** Crop must be the entire verified 79x116 heart node from a 2400x3392 screenshot. */
    public static Appearance classify(int[] pixels, int width, int height) {
        if (pixels == null || width != 79 || height != 116 || pixels.length != width*height) return Appearance.UNKNOWN;
        int[][] red=new int[3][3], dark=new int[3][3], white=new int[3][3], total=new int[3][3];
        for(int y=0;y<height;y++) for(int x=0;x<width;x++) {
            int p=pixels[y*width+x]; if ((p>>>24)!=255) return Appearance.UNKNOWN;
            int r=(p>>>16)&255,g=(p>>>8)&255,b=p&255;
            int col=Math.min(2, ((x+1)*3-1)/width), row=Math.min(2, ((y+1)*3-1)/height);
            total[row][col]++;
            if(r>200 && g>55 && g<160 && b>50 && b<155 && r>g+70) red[row][col]++;
            if(r<90 && g<90 && b<90) dark[row][col]++;
            if(r>235 && g>235 && b>235) white[row][col]++;
        }
        double[][] rr=ratios(red,total), dd=ratios(dark,total), ww=ratios(white,total);
        for(int i=0;i<3;i++) if(ww[0][i]<.98) return Appearance.UNKNOWN;
        if(ww[2][0]<.98 || ww[2][2]<.98 || ww[2][1]<.88) return Appearance.UNKNOWN;
        boolean outline=between(dd[1][0],.07,.16) && between(dd[1][1],.10,.20) && between(dd[1][2],.07,.16)
            && between(dd[2][1],.02,.07) && rr[1][0]<.005 && rr[1][1]<.005 && rr[1][2]<.005
            && ww[1][0]>.75 && ww[1][1]>.68 && ww[1][2]>.75;
        boolean filled=between(rr[1][0],.18,.30) && between(rr[1][1],.77,.90) && between(rr[1][2],.20,.32)
            && between(rr[2][1],.03,.08) && dd[1][0]<.005 && dd[1][1]<.005 && dd[1][2]<.005;
        return outline == filled ? Appearance.UNKNOWN : outline ? Appearance.OUTLINE : Appearance.RED_HEART;
    }
    private static boolean between(double n,double a,double b) { return n>=a && n<=b; }
    private static double[][] ratios(int[][] counts,int[][] total) {
        double[][] out=new double[3][3]; for(int y=0;y<3;y++) for(int x=0;x<3;x++) out[y][x]=(double)counts[y][x]/total[y][x]; return out;
    }
    /** Appearance is not yet an action-authorizing state. */
    public static FavoriteColor.State safeState(Appearance appearance) { return FavoriteColor.State.UNKNOWN; }
    private ShixisengFavoriteObservation() { }
}
