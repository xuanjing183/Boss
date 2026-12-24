package com.example.jobscout;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Converts only observed daily salary forms; unknown forms remain unknown. */
public final class ShixisengSalary {
    private static final Pattern DAILY=Pattern.compile("^\\s*(\\d{1,5})(?:\\s*[-–—~]\\s*(\\d{1,5}))?\\s*(?:元)?\\s*[/／]\\s*天\\s*$");
    public static String forScreening(String raw) {
        if(raw==null) return "";
        Matcher m=DAILY.matcher(raw);
        if(!m.matches()) return "";
        int low=Integer.parseInt(m.group(1));
        int high=m.group(2)==null ? low : Integer.parseInt(m.group(2));
        if(low<=0 || high<low || high>10000) return "";
        return low+"-"+high+"元/天";
    }
    private ShixisengSalary() {}
}
