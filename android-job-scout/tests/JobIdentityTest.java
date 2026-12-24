import com.example.jobscout.JobIdentity;
public class JobIdentityTest {
    static void yes(boolean v) { if (!v) throw new AssertionError(); }
    static void no(boolean v) { yes(!v); }
    public static void main(String[] args) {
        JobIdentity a = new JobIdentity(" 大模型 Agent 开发工程师 ", "惠每云科技", "180-200元/天", "邹女士");
        yes(a.complete());
        yes(a.matchesDetail("大模型 Agent 开发工程师", "惠每云科技 • HRBP", "180-200元/天", "邹女士"));
        no(a.matchesDetail("大模型 Agent 开发工程师", "别家公司 • HRBP", "180-200元/天", "邹女士"));
        no(a.matchesDetail("大模型 Agent 开发工程师", "惠每云科技 • HRBP", "200-250元/天", "邹女士"));
        no(a.matchesDetail("大模型 Agent 开发工程师", "惠每云科技 • HRBP", "180-200元/天", "李女士"));
        no(a.matchesDetail("大模型 Agent 开发工程师", "惠每云科技", "180-200元/天", "邹女士"));
        no(new JobIdentity("开发", "", "180-200元/天", "邹女士").complete());
        JobIdentity b = new JobIdentity("Agent 引擎后端工程师实习生", "Yahaha Studios", "290-310元/天", "郭栋");
        yes(b.matchesDetail("Agent 引擎后端工程师实习生", "Yahaha Stu... • HR", "290-310元/天", "郭栋"));
        yes(b.matchesDetail("Agent 引擎后端工程师实习生", "Yahaha Stu… • HR", "290-310元/天", "郭栋"));
        no(b.matchesDetail("Agent 引擎后端工程师实习生", "Yah... • HR", "290-310元/天", "郭栋"));
        no(b.matchesDetail("Agent 引擎后端工程师实习生", "Yahaha Stu... • HR", "290-310元/天", "其他"));
        no(b.matchesDetail("Agent 引擎后端工程师实习生", "Yahaha Stu • HR", "290-310元/天", "郭栋"));
        System.out.println("JobIdentityTest: 12 passed");
    }
}
