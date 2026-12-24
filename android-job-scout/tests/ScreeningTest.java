import com.example.jobscout.Screening;
import com.example.jobscout.Defaults;
import java.util.Arrays;

public class ScreeningTest {
    static void expect(Screening.Decision expected, Screening.Result actual) {
        if (expected != actual.decision) throw new AssertionError(expected + " != " + actual.decision + ": " + actual.reason);
    }
    public static void main(String[] args) {
        Screening.Config c = new Screening.Config();
        c.directions.add("开发"); c.hrStatuses.add("今日活跃");
        c.keywords.add(new Screening.Keyword(2, "Java", "SpringBoot"));
        c.keywords.add(new Screening.Keyword(2, "Agent", "智能体"));
        expect(Screening.Decision.PASS, Screening.card(c, "开发 5天/周 6个月", "180-220元/天"));
        expect(Screening.Decision.REJECT, Screening.card(c, "开发 5天/周 6个月", "180-219元/天"));
        expect(Screening.Decision.UNKNOWN, Screening.card(c, "开发 6个月", "200-250元/天"));
        expect(Screening.Decision.REJECT, Screening.card(c, "开发 7天/周 6个月", "200-250元/天"));
        expect(Screening.Decision.PASS, Screening.detail(c, "Java 和智能体"));
        expect(Screening.Decision.REJECT, Screening.detail(c, "JavaScript 和 Agent"));
        expect(Screening.Decision.PASS, Screening.detail(c, "Java Agent"));
        c.hrStatuses.add("回复");
        expect(Screening.Decision.REJECT, Screening.cardHr(c, ""));
        expect(Screening.Decision.PASS, Screening.cardHr(c, "回复率高"));
        expect(Screening.Decision.PASS, Screening.cardHr(c, "今日回复10+次"));
        expect(Screening.Decision.REJECT, Screening.cardHr(c, "昨日活跃"));
        expect(Screening.Decision.PASS, Screening.cardHr(c, "今日活跃"));
        c.hrStatuses.clear();
        expect(Screening.Decision.PASS, Screening.cardHr(c, ""));
        expect(Screening.Decision.UNKNOWN, Screening.detail(c, ""));
        c.cardExclusions.add("测试岗");
        expect(Screening.Decision.REJECT, Screening.card(c, "开发测试岗 5天/周 3个月", "200-250元/天"));
        Screening.Config defaults = Defaults.create();
        if (defaults.keywords.size() != 19 || !defaults.hrStatuses.contains("今日活跃") || defaults.detailExclusionsEnabled) throw new AssertionError("unexpected defaults");
        expect(Screening.Decision.PASS, Screening.detail(defaults, "SpringBoot、RAG"));
        defaults.bonusEnabled = false;
        expect(Screening.Decision.PASS, Screening.detail(defaults, "无匹配词"));
        defaults.cardExclusionsEnabled = false;
        expect(Screening.Decision.PASS, Screening.card(defaults, "软件测试开发 5天/周 3个月", "200-250元/天"));
        defaults.cardExclusionsEnabled = true;
        expect(Screening.Decision.REJECT, Screening.card(defaults, "软件测试开发 5天/周 3个月", "200-250元/天"));
        defaults.directionEnabled = false; defaults.cardExclusionsEnabled = false;
        expect(Screening.Decision.PASS, Screening.card(defaults, "行政 5天/周 3个月", "200-250元/天"));
        Screening.Result pass = Screening.card(defaults, "开发 5天/周 3个月", "200-250元/天");
        Screening.Result reject = Screening.card(defaults, "开发 6天/周 3个月", "200-250元/天");
        expect(Screening.Decision.PASS, Screening.combine(pass, pass, true));
        expect(Screening.Decision.REJECT, Screening.combine(pass, reject, true));
        expect(Screening.Decision.UNKNOWN, Screening.combine(pass, pass, false));
        System.out.println("ScreeningTest passed");
    }
}
