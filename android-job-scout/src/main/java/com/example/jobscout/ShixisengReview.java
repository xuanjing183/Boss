package com.example.jobscout;

import java.security.MessageDigest;
import java.util.Arrays;
import com.example.jobscout.ShixisengParser.Job;
import com.example.jobscout.FavoriteColor.State;

/** A review is local to one opened detail. No cross-session identity is implied. */
public final class ShixisengReview {
    private static boolean complete(String s) {
        return s != null && !s.trim().isEmpty() && !s.contains("…") && !s.contains("...");
    }

    public static Screening.Result screen(Screening.Config config, Job card) {
        if (card == null || !complete(card.title) || !complete(card.company) || !complete(card.location)
                || !card.requirements.matches("[1-7]天/周 [1-9][0-9]?个月 [^\\s…\\.]+")
                || ShixisengSalary.forScreening(card.salary).isEmpty())
            return new Screening.Result(Screening.Decision.UNKNOWN, "卡片字段缺失或格式未知");
        // Check numerical limits on the structured field before including free text.
        Screening.Config limits = new Screening.Config();
        limits.minSalary=config.minSalary;
        limits.maxDays=config.maxDays;
        limits.maxMonths=config.maxMonths;
        String salary=ShixisengSalary.forScreening(card.salary);
        Screening.Result basic=Screening.card(limits,card.requirements,salary);
        if (basic.decision != Screening.Decision.PASS) return basic;
        return Screening.card(config,card.requirements+" "+card.title+" "+card.company+" "+card.location,salary);
    }

    public static Screening.Result review(Screening.Config config, Job card, Job detail, String[] requirements) {
        if (screen(config,card).decision != Screening.Decision.PASS
                || ShixisengIdentity.compare(card,detail)!=ShixisengIdentity.Result.CONSISTENT_UNVERIFIED
                || !detail.title.equals(card.title) || !detail.company.equals(card.company)
                || (!detail.salary.isEmpty() && !detail.salary.equals(card.salary))
                || requirements==null || requirements.length!=5 || !complete(requirements[0])
                || !card.location.split(" ")[0].equals(requirements[0])
                || !card.requirements.equals(String.join(" ",Arrays.copyOfRange(requirements,1,4)))
                || !complete(detail.description) || detail.description.contains("展开")
                || detail.description.endsWith("查看全部") || detail.description.contains("查看更多"))
            return new Screening.Result(Screening.Decision.UNKNOWN,"跨页字段冲突或描述不完整");
        return Screening.detail(config,detail.description);
    }

    public static int expandX(int[] pixels,int width) {
        if (width<=0 || pixels==null || pixels.length!=width*60) return -1;
        int left=width,right=-1,count=0;
        for(int i=0;i<pixels.length;i++) {
            int p=pixels[i],b=p&255,g=(p>>>8)&255,r=(p>>>16)&255;
            if(b>190 && b-r>100 && b-g>40) {
                left=Math.min(left,i%width);
                right=Math.max(right,i%width);
                count++;
            }
        }
        return count>=900 && right-left>=130 && right-left<=155 ? (left+right)/2 : -1;
    }

    /** Exact RGB of the complete observed portrait node, including its white background. */
    public static State heart(int[] pixels) {
        if (pixels==null || pixels.length!=79*116) return State.UNKNOWN;
        try {
            MessageDigest digest=MessageDigest.getInstance("SHA-256");
            for (int p:pixels) {
                if ((p>>>24)!=255) return State.UNKNOWN;
                digest.update((byte)(p>>>16));
                digest.update((byte)(p>>>8));
                digest.update((byte)p);
            }
            StringBuilder hex=new StringBuilder();
            for (byte b:digest.digest()) hex.append(Integer.toHexString(256+(b&255)).substring(1));
            if (hex.toString().equals("88998516c9917f5484a3325e8ff4ff83d3df12d421219f7065d73e339c0c0fdf")) return State.EMPTY;
            if (hex.toString().equals("f4e2bbf67df1a5d70f876acad488b83823f36f902faad1a7ad18cc92d7cbf0c3")) return State.FILLED;
        } catch (java.security.NoSuchAlgorithmException ignored) { }
        return State.UNKNOWN;
    }

    public static String id(Screening.Config cfg,Job job) {
        StringBuilder raw=new StringBuilder(ConfigFingerprint.key(cfg));
        for(String field:new String[]{job.title,job.company,job.salary,job.location,job.requirements})
            raw.append(field.length()).append(':').append(field);
        try {
            StringBuilder hex=new StringBuilder();
            for(byte b:MessageDigest.getInstance("SHA-256").digest(raw.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)))
                hex.append(Integer.toHexString(256+(b&255)).substring(1));
            return Platform.SHIXISENG.seenKey(hex.toString());
        } catch(java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    private final String detailKey;
    private final FavoriteTransaction transaction;
    private boolean offered, confirmed, clicked, closed;
    public ShixisengReview(String key) {
        detailKey=key;
        transaction=new FavoriteTransaction(key);
    }
    public boolean offer(String current, State state) {
        if (closed || offered || detailKey==null || detailKey.isEmpty()
                || !detailKey.equals(current) || state!=State.EMPTY) {
            closed=true;
            return false;
        }
        offered=true;
        return true;
    }
    public boolean confirm(String current) {
        if (closed || !offered || confirmed || !detailKey.equals(current)) {
            closed=true;
            return false;
        }
        confirmed=true;
        return true;
    }
    public FavoriteTransaction.Action observe(String current, State state) {
        if (closed || !confirmed || (!clicked && state!=State.EMPTY)) {
            closed=true;
            return FavoriteTransaction.Action.STOP;
        }
        FavoriteTransaction.Action action=transaction.observe(current,state);
        clicked=true;
        if (action!=FavoriteTransaction.Action.CLICK_ONCE) closed=true;
        return action;
    }
}
