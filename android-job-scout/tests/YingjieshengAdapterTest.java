import com.example.jobscout.*;
import java.util.*;

public class YingjieshengAdapterTest {
    static void check(boolean value) { if (!value) throw new AssertionError(); }
    static void put(Map<String,List<String>> m, String k, String... v) { m.put(k, Arrays.asList(v)); }
    public static void main(String[] args) {
        check(YingjieshengAdapter.screeningSalary("170元/天").equals("170-170元/天"));
        check(YingjieshengAdapter.screeningSalary(" 200元／天 ").equals("200-200元/天"));
        for (String s : new String[]{"", "0元/天", "170-200元/月", "170元/天起", "面议", "999999999999元/天"})
            check(YingjieshengAdapter.screeningSalary(s).isEmpty());
        Map<String,List<String>> values = new HashMap<>();
        put(values,"tv_job_name","AI实习生"); put(values,"tv_salary","170元/天");
        YingjieshengPage.Candidate card = YingjieshengPage.read(YingjieshengPage.PACKAGE,YingjieshengPage.Kind.LIST_CARD,values);
        Screening.Config cfg = new Screening.Config(); cfg.directionEnabled=false; cfg.cardExclusionsEnabled=false;
        cfg.minSalary=170;
        check(YingjieshengAdapter.screenCard(cfg,card,"AI实习生 5天/周·4个月").decision==Screening.Decision.PASS);
        cfg.minSalary=171;
        check(YingjieshengAdapter.screenCard(cfg,card,"AI实习生 5天/周·4个月").decision==Screening.Decision.REJECT);
        check(YingjieshengAdapter.screenCard(cfg,card,"AI实习生").decision==Screening.Decision.REJECT);
        cfg.minSalary=170;
        check(YingjieshengAdapter.screenCard(cfg,card,"AI实习生").decision==Screening.Decision.UNKNOWN);
        put(values,"tv_salary","面议");
        card=YingjieshengPage.read(YingjieshengPage.PACKAGE,YingjieshengPage.Kind.LIST_CARD,values);
        check(YingjieshengAdapter.screenCard(cfg,card,"AI实习生 5天/周·4个月").decision==Screening.Decision.UNKNOWN);
        check(YingjieshengAdapter.screenActivity(cfg,"").decision==Screening.Decision.PASS);
        cfg.hrStatuses.add("今日活跃");
        check(YingjieshengAdapter.screenActivity(cfg,"").decision==Screening.Decision.UNKNOWN);
        check(YingjieshengAdapter.screenActivity(cfg,"今日回复8次").decision==Screening.Decision.PASS);
        check(YingjieshengAdapter.screenActivity(cfg,"本周人才搜索1次").decision==Screening.Decision.REJECT);
        check(YingjieshengAdapter.screeningSalary("170-200元/天").equals("170-200元/天"));
        values.clear(); put(values,"tv_job_dec","职位描述...查看全部");
        YingjieshengPage.Candidate detail=YingjieshengPage.read(YingjieshengPage.PACKAGE,YingjieshengPage.Kind.DETAIL,values);
        check(YingjieshengAdapter.screenDetail(cfg,detail,true).decision==Screening.Decision.UNKNOWN);
        put(values,"tv_job_dec","职位描述");
        detail=YingjieshengPage.read(YingjieshengPage.PACKAGE,YingjieshengPage.Kind.DETAIL,values);
        check(YingjieshengAdapter.screenDetail(cfg,detail,false).decision==Screening.Decision.UNKNOWN);
        check(YingjieshengAdapter.screenDetail(cfg,detail,true).decision==Screening.Decision.PASS);
        check(detail.favorite==YingjieshengPage.Favorite.UNKNOWN);
        System.out.println("YingjieshengAdapterTest passed");
    }
}
