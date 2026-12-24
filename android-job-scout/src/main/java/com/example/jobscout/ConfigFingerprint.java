package com.example.jobscout;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
public final class ConfigFingerprint {
    public static String key(Screening.Config c) {
        StringBuilder b=new StringBuilder();
        add(b,"card-hr-contains-v1");
        add(b,String.valueOf(c.minSalary)); add(b,String.valueOf(c.maxDays)); add(b,String.valueOf(c.maxMonths)); add(b,String.valueOf(c.bonusThreshold));
        add(b,String.valueOf(c.directionEnabled)); add(b,String.valueOf(c.cardExclusionsEnabled)); add(b,String.valueOf(c.detailExclusionsEnabled)); add(b,String.valueOf(c.bonusEnabled));
        add(b,ConfigCodec.words(c.directions)); add(b,ConfigCodec.words(c.cardExclusions)); add(b,ConfigCodec.words(c.detailExclusions)); add(b,ConfigCodec.words(c.hrStatuses)); add(b,ConfigCodec.keywords(c.keywords));
        try { byte[] bytes=MessageDigest.getInstance("SHA-256").digest(b.toString().getBytes(StandardCharsets.UTF_8)); StringBuilder hex=new StringBuilder(); for(byte x:bytes) hex.append(String.format(Locale.ROOT,"%02x",x & 255)); return hex.toString(); }
        catch(Exception e) { throw new IllegalStateException(e); }
    }
    private static void add(StringBuilder b,String s) { b.append(s.length()).append(':').append(s); }
}
