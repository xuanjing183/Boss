package com.example.jobscout;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Platform-specific, read-only screening inputs. Does not assert identity or authorize actions. */
public final class YingjieshengAdapter {
    private static final Pattern DAILY = Pattern.compile("^([0-9]+)元[/／]天$");
    private YingjieshengAdapter() { }

    /** Translate fixed daily pay and preserve explicit daily ranges. */
    public static String screeningSalary(String salary) {
        if (salary == null) return "";
        Matcher m = DAILY.matcher(salary.trim());
        if (!m.matches()) {
            String range=salary.trim();
            return range.matches("[1-9][0-9]{0,6}[-~—][1-9][0-9]{0,6}元[/／]天") ? range : "";
        }
        try {
            int n = Integer.parseInt(m.group(1));
            if (n <= 0) return "";
            return n + "-" + n + "元/天";
        } catch (NumberFormatException e) { return ""; }
    }

    /** Preserve the complete card text supplied by a scoped node traversal for exclusion checks. */
    public static Screening.Result screenCard(Screening.Config config, YingjieshengPage.Candidate card,
                                               String completeCardText) {
        if (config == null || card == null || card.kind != YingjieshengPage.Kind.LIST_CARD
                || completeCardText == null || completeCardText.trim().isEmpty())
            return new Screening.Result(Screening.Decision.UNKNOWN, "卡片信息或配置缺失");
        return Screening.card(config, completeCardText, screeningSalary(card.salary));
    }

    /** Activity vocabulary and description completeness have not been validated for this platform. */
    public static Screening.Result screenDetail(Screening.Config config, YingjieshengPage.Candidate detail,
                                                 boolean descriptionVerifiedComplete) {
        if (config == null || detail == null || detail.kind != YingjieshengPage.Kind.DETAIL
                || !descriptionVerifiedComplete || detail.descriptionLooksCollapsed || detail.description.isEmpty())
            return new Screening.Result(Screening.Decision.UNKNOWN, "详情完整性未确认");
        return Screening.detail(config, detail.description);
    }
    public static Screening.Result screenActivity(Screening.Config config, String raw) {
        if (config!=null && raw!=null && !raw.trim().isEmpty()) {
            String status=raw;
            if (raw.matches("今日(回复|人才搜索|查看简历|下载简历|维护职位)[1-9][0-9]*[+]?([次份个])"))
                status+=" 今日活跃";
            return Screening.cardHr(config,status);
        }
        if (config == null || !config.hrStatuses.isEmpty())
            return new Screening.Result(Screening.Decision.UNKNOWN, "未读取到招聘者活跃状态");
        return new Screening.Result(Screening.Decision.PASS, "未限制HR状态");
    }
}
