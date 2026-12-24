package com.example.jobscout;

import android.view.accessibility.AccessibilityNodeInfo;
import java.util.ArrayList;
import java.util.List;

/** Makes a bounded, visible-only snapshot of the active window; no actions. */
final class VisibleTree {
    private static final int LIMIT=5000, DEPTH=100;
    private int remaining=LIMIT;
    private boolean invalid;
    private ZhaopinPage.Node convert(AccessibilityNodeInfo n, int depth, String pkg) {
        if(n==null || !n.isVisibleToUser()) return null;
        if(depth>DEPTH || --remaining<0 || n.getPackageName()==null || !pkg.contentEquals(n.getPackageName())) { invalid=true; return null; }
        List<ZhaopinPage.Node> children=new ArrayList<>();
        for(int i=0;i<n.getChildCount();i++) { ZhaopinPage.Node c=convert(n.getChild(i),depth+1,pkg); if(c!=null) children.add(c); }
        CharSequence text=n.getText();
        return new ZhaopinPage.Node(n.getViewIdResourceName(),text==null ? "" : text.toString(),n.isClickable(),children);
    }
    static ZhaopinPage.Node read(AccessibilityNodeInfo root, String pkg) {
        try { VisibleTree reader=new VisibleTree(); ZhaopinPage.Node result=reader.convert(root,0,pkg); return reader.invalid ? null : result; }
        catch(RuntimeException e) { return null; }
    }
}
