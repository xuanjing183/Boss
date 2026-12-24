package com.example.jobscout;

/** Package routing and storage namespaces. Recognition does not enable an adapter. */
public final class Platform {
    public static final Platform BOSS = new Platform("boss", "BOSS直聘", "com.hpbr.bosszhipin", true);
    public static final Platform SHIXISENG = new Platform("shixiseng", "实习僧", "com.shixiseng.activity", true);
    public static final Platform ZHAOPIN = new Platform("zhaopin", "智联招聘", "com.zhaopin.social", true);
    public static final Platform YINGJIESHENG = new Platform("yingjiesheng", "应届生求职", "com.yjs.android", true);
    public final String id, label, packageName;
    public final boolean adapterReady;
    private Platform(String id, String label, String packageName, boolean adapterReady) {
        this.id=id; this.label=label; this.packageName=packageName; this.adapterReady=adapterReady;
    }
    public static Platform fromPackage(CharSequence name) {
        if (name == null) return null;
        for (Platform p : new Platform[]{BOSS, SHIXISENG, ZHAOPIN, YINGJIESHENG})
            if (p.packageName.contentEquals(name)) return p;
        return null;
    }
    public static Platform fromId(String id) {
        for (Platform p : new Platform[]{BOSS, SHIXISENG, ZHAOPIN, YINGJIESHENG})
            if (p.id.equals(id)) return p;
        return null;
    }
    /** Existing unprefixed hashes are reserved for BOSS; all other platforms must be prefixed. */
    public String seenKey(String digest) {
        if (digest == null || !digest.matches("[0-9a-f]{64}")) return "";
        return this == BOSS ? digest : id + ":" + digest;
    }
    public static String historyLabel(String id) {
        if (id == null || id.isEmpty()) return BOSS.label; // pre-platform history
        Platform p=fromId(id);
        return p == null ? "未知平台（" + id + "）" : p.label;
    }
}
