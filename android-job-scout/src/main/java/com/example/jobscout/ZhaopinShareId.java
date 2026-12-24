package com.example.jobscout;

import java.net.URI;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Extracts a candidate job number from an observed official share link; not identity proof. */
public final class ZhaopinShareId {
    private static final Pattern URL=Pattern.compile("https://m\\.zhaopin\\.com/jobs/(CC[0-9]+J[0-9]+)\\.html(?:\\?[^\\s]*)?");
    private ZhaopinShareId() { }
    public static String extract(String shareText) {
        if(shareText==null || shareText.length()>8192) return "";
        Matcher m=URL.matcher(shareText); String id=""; int count=0;
        while(m.find()) {
            int start=m.start();
            if(start>0 && !Character.isWhitespace(shareText.charAt(start-1)) && shareText.charAt(start-1)!='：' && shareText.charAt(start-1)!=':') return "";
            if(m.end()<shareText.length() && !Character.isWhitespace(shareText.charAt(m.end()))) return "";
            try {
                URI uri=new URI(m.group());
                if(!"https".equals(uri.getScheme()) || !"m.zhaopin.com".equals(uri.getHost()) || uri.getPort()!=-1 || uri.getUserInfo()!=null) return "";
            } catch(Exception e) { return ""; }
            id=m.group(1); count++;
        }
        return count==1 ? id : "";
    }
}
