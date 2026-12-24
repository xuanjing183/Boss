package com.example.jobscout;

import java.util.*;
import java.util.regex.*;

/** Pure screening logic. Missing evidence is never treated as a pass. */
public final class Screening {
    public enum Decision { PASS, REJECT, UNKNOWN }
    public static final class Config {
        public int minSalary = 200, maxDays = 5, maxMonths = 6, bonusThreshold = 4;
        public boolean directionEnabled = true, cardExclusionsEnabled = true, detailExclusionsEnabled = false, bonusEnabled = true;
        public List<String> directions = new ArrayList<>(), cardExclusions = new ArrayList<>(), detailExclusions = new ArrayList<>(), hrStatuses = new ArrayList<>();
        public List<Keyword> keywords = new ArrayList<>();
    }
    public static final class Keyword {
        public final int weight; public final List<String> words;
        public Keyword(int weight, String... words) { this.weight = weight; this.words = Arrays.asList(words); }
    }
    public static final class Result {
        public final Decision decision; public final String reason;
        Result(Decision d, String r) { decision = d; reason = r; }
    }
    private static Result result(Decision d, String r) { return new Result(d, r); }
    public static Result combine(Result card, Result detail, boolean uniqueMatch) {
        if (!uniqueMatch || card == null || detail == null) return result(Decision.UNKNOWN, "卡片与详情无法唯一匹配");
        if (card.decision == Decision.REJECT) return card;
        if (detail.decision == Decision.REJECT) return detail;
        if (card.decision == Decision.UNKNOWN || detail.decision == Decision.UNKNOWN) return result(Decision.UNKNOWN, "必要信息不足");
        return result(Decision.PASS, "卡片和详情条件均通过");
    }
    private static String hit(String text, List<String> words) {
        String s = text.toLowerCase(Locale.ROOT);
        for (String word : words) if (word != null && !word.trim().isEmpty() && s.contains(word.trim().toLowerCase(Locale.ROOT))) return word;
        return null;
    }
    private static Integer number(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text == null ? "" : text);
        if (!m.find()) return null;
        try { return Integer.parseInt(m.group(1)); } catch (NumberFormatException e) { return null; }
    }
    public static Result card(Config c, String text, String salary) {
        if (text == null || text.trim().isEmpty()) return result(Decision.UNKNOWN, "卡片信息缺失");
        if (c.directionEnabled && !c.directions.isEmpty() && hit(text, c.directions) == null) return result(Decision.REJECT, "方向不符");
        if (c.cardExclusionsEnabled) { String h = hit(text, c.cardExclusions); if (h != null) return result(Decision.REJECT, "卡片排除词: " + h); }
        Integer months = number(text, "(\\d+)\\s*个月"), days = number(text, "(\\d+)\\s*天\\s*[／/每]");
        Matcher m = Pattern.compile("(\\d+)\\s*[-~—]\\s*(\\d+)\\s*元\\s*[/／]\\s*天").matcher(salary == null ? "" : salary);
        Integer daily = null;
        if (m.find()) try { daily = (int)(((long)Integer.parseInt(m.group(1)) + Integer.parseInt(m.group(2))) / 2); } catch (NumberFormatException ignored) { }
        if (months != null && months > c.maxMonths) return result(Decision.REJECT, "实习时长超过上限");
        if (days != null && days > c.maxDays) return result(Decision.REJECT, "出勤超过上限");
        if (daily != null && daily < c.minSalary) return result(Decision.REJECT, "日薪低于下限");
        if (months == null || days == null || daily == null) return result(Decision.UNKNOWN, "时长、出勤或日薪缺失");
        return result(Decision.PASS, "卡片条件通过");
    }
    public static Result cardHr(Config c, String status) {
        if (c.hrStatuses.isEmpty()) return result(Decision.PASS, "未限制HR状态");
        if (status == null || status.trim().isEmpty()) return result(Decision.REJECT, "卡片HR状态缺失");
        String matched = hit(status, c.hrStatuses);
        return matched == null ? result(Decision.REJECT, "卡片HR状态不符: " + status) : result(Decision.PASS, "卡片HR状态匹配: " + matched);
    }
    public static Result detail(Config c, String jd) {
        if ((c.detailExclusionsEnabled || (c.bonusEnabled && c.bonusThreshold > 0 && !c.keywords.isEmpty())) && (jd == null || jd.trim().isEmpty())) return result(Decision.UNKNOWN, "职位详情缺失");
        if (c.detailExclusionsEnabled) { String h = hit(jd == null ? "" : jd, c.detailExclusions); if (h != null) return result(Decision.REJECT, "详情排除词: " + h); }
        if (c.bonusEnabled && c.bonusThreshold > 0 && !c.keywords.isEmpty()) {
            int score = 0; String lower = jd.toLowerCase(Locale.ROOT);
            for (Keyword k : c.keywords) for (String word : k.words) {
                if (word == null || word.trim().isEmpty()) continue;
                String w = word.trim().toLowerCase(Locale.ROOT);
                boolean ascii = w.chars().allMatch(ch -> ch < 128);
                boolean found = ascii ? Pattern.compile("(^|[^a-z0-9_])" + Pattern.quote(w) + "($|[^a-z0-9_])").matcher(lower).find() : lower.contains(w);
                if (found) { score += k.weight; break; }
            }
            if (score < c.bonusThreshold) return result(Decision.REJECT, "关键词得分 " + score + " < " + c.bonusThreshold);
        }
        return result(Decision.PASS, "详情条件通过");
    }
}
