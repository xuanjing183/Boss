package com.example.jobscout;
import android.content.SharedPreferences;

public final class ConfigStore {
    public static Screening.Config load(SharedPreferences p) {
        Screening.Config c = Defaults.create();
        c.minSalary=p.getInt("minSalary",200); c.maxDays=p.getInt("maxDays",5); c.maxMonths=p.getInt("maxMonths",6);
        c.bonusThreshold=p.getInt("bonusThreshold",4);
        c.directionEnabled=p.getBoolean("directionEnabled",true); c.cardExclusionsEnabled=p.getBoolean("cardExclusionsEnabled",true);
        c.detailExclusionsEnabled=p.getBoolean("detailExclusionsEnabled",false); c.bonusEnabled=p.getBoolean("bonusEnabled",true);
        c.hrStatuses=ConfigCodec.parseWords(p.getString("hrStatuses",ConfigCodec.words(c.hrStatuses)));
        c.directions=ConfigCodec.parseWords(p.getString("directions",ConfigCodec.words(c.directions)));
        c.cardExclusions=ConfigCodec.parseWords(p.getString("cardExclusions",ConfigCodec.words(c.cardExclusions)));
        c.detailExclusions=ConfigCodec.parseWords(p.getString("detailExclusions",ConfigCodec.words(c.detailExclusions)));
        c.keywords=ConfigCodec.parseKeywords(p.getString("keywords",ConfigCodec.keywords(c.keywords)));
        return c;
    }
}
