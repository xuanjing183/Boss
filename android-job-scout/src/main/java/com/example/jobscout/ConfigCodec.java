package com.example.jobscout;
import java.util.*;

/** Text form: one term per line; weighted groups use weight|term|alias. */
public final class ConfigCodec {
    public static String words(List<String> values) { return String.join("\n", values); }
    public static List<String> parseWords(String text) {
        if (text == null || text.length() > 30000) throw new IllegalArgumentException("词表过长");
        List<String> out = new ArrayList<>();
        for (String line : text.split("\\R")) { String word = line.trim(); if (!word.isEmpty()) { if (word.length() > 120) throw new IllegalArgumentException("词条过长"); out.add(word); } }
        if (out.size() > 500) throw new IllegalArgumentException("词条不能超过 500 个");
        return out;
    }
    public static String keywords(List<Screening.Keyword> values) {
        List<String> lines = new ArrayList<>(); for (Screening.Keyword k : values) lines.add(k.weight + "|" + String.join("|", k.words)); return String.join("\n", lines);
    }
    public static List<Screening.Keyword> parseKeywords(String text) {
        List<Screening.Keyword> out = new ArrayList<>();
        for (String line : parseWords(text)) {
            String[] parts = line.split("\\|", -1); if (parts.length < 2) throw new IllegalArgumentException("加分词格式应为 分值|关键词|别名");
            int weight; try { weight = Integer.parseInt(parts[0].trim()); } catch (NumberFormatException e) { throw new IllegalArgumentException("加分词分值必须为整数"); }
            if (weight < 1 || weight > 100) throw new IllegalArgumentException("加分词分值必须为 1–100");
            List<String> terms = new ArrayList<>(); for (int i = 1; i < parts.length; i++) { String term = parts[i].trim(); if (term.isEmpty()) throw new IllegalArgumentException("加分词不能有空词"); terms.add(term); }
            out.add(new Screening.Keyword(weight, terms.toArray(new String[0])));
        }
        return out;
    }
}
