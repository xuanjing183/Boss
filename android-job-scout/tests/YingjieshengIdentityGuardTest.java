import com.example.jobscout.*;
import java.util.*;
import static com.example.jobscout.YingjieshengRun.Action.*;
import static com.example.jobscout.YingjieshengFavoriteAppearance.Observation.*;

public class YingjieshengIdentityGuardTest {
    static void check(boolean b) { if(!b) throw new AssertionError(); }
    static YingjieshengPage.Candidate card(String title,String salary,String company,String recruiter) {
        Map<String,List<String>> m=new HashMap<>();
        m.put("tv_job_name",Arrays.asList(title)); m.put("tv_salary",Arrays.asList(salary));
        m.put("tv_co_name_status",Arrays.asList(company)); m.put("bottom_tv",Arrays.asList(recruiter));
        return YingjieshengPage.read(YingjieshengPage.PACKAGE,YingjieshengPage.Kind.LIST_CARD,m);
    }
    static YingjieshengPage.Candidate detail(String title,String salary,String company,String recruiter,String description) {
        Map<String,List<String>> m=new HashMap<>();
        m.put("tv_name",Arrays.asList(title)); m.put("tv_salary",Arrays.asList(salary));
        m.put("companyBrandName",Arrays.asList(company)); m.put("tv_hr",Arrays.asList(recruiter));
        m.put("tv_job_dec",Arrays.asList(description));
        return YingjieshengPage.read(YingjieshengPage.PACKAGE,YingjieshengPage.Kind.DETAIL,m);
    }
    static void testLongDescription() {
        String title="研发实习岗/科研实习岗", pay="200元/天", company="罗辑技术（武汉）", hr="招聘者·HR";
        String full=company+"有限公司", prefix="01-光学系统研发岗\n核心职责";
        String body=prefix+String.join("",Collections.nCopies(500,"长正文\n"))+"09、自动化控制工程师";
        YingjieshengPage.Candidate other=card("研发实习岗",pay,company,hr), target=card(title,pay,company,hr);
        Screening.Config cfg=new Screening.Config();
        cfg.minSalary=200; cfg.bonusThreshold=3; cfg.keywords.add(new Screening.Keyword(3,"自动化控制工程师"));
        for(String marker:Arrays.asList("查看全部","展开","展开全部","查看更多")) {
            YingjieshengRun run=new YingjieshengRun(Arrays.asList(other,target),1,cfg,9);
            YingjieshengPage.Candidate shortText=detail(title,pay,full,hr,prefix+"..."+marker);
            YingjieshengPage.Candidate longText=detail(title,pay,"",hr,body);
            check(run.begin(title+" 5天/周·2个月")==OPEN);
            check(!run.matches(detail(other.title,pay,full,hr,body)));
            check(!run.matches(run.afterExpansion(longText,true)));
            check(run.detail(9,shortText)==EXPAND);
            check(!run.matches(run.afterExpansion(longText,false)));
            check(!run.matches(run.afterExpansion(detail(title,pay,"其他公司",hr,body),true)));
            check(!run.matches(run.afterExpansion(detail(title,pay,"",hr,"不同"+body),true)));
            check(!run.matches(run.afterExpansion(detail(title,pay,"","其他HR",body),true)));
            check(!run.matches(run.afterExpansion(detail(other.title,pay,"",hr,body),true)));
            check(run.detail(9,run.afterExpansion(longText,true))==CHECK);
            check(!run.matches(run.afterExpansion(detail(title,pay,"",hr,body+"变化"),true)));
            check(run.observe(9,run.afterExpansion(longText,true),ORANGE_FILLED_LIKE)==CHECK);
            check(run.observe(9,run.afterExpansion(longText,true),ORANGE_FILLED_LIKE)==EXISTING);
        }
    }
    public static void main(String[] args) {
        YingjieshengPage.Candidate c=card("AI实习生","170元/天","华信咨询设计研究院","杨女士·招聘专员");
        YingjieshengPage.Candidate d=detail("AI实习生","170元/天","华信咨询设计研究院有限公司","杨女士·招聘专员","正文...查看全部");
        YingjieshengPage.Candidate expanded=detail(d.title,d.salary,d.company,d.recruiter,"正文新增内容并达到结尾");
        check(YingjieshengIdentity.compare(c,d)==YingjieshengIdentity.Result.MATCH);
        check(YingjieshengIdentity.compare(c,detail(c.title,c.salary,c.company,c.recruiter,"正文"))==YingjieshengIdentity.Result.MATCH);
        check(YingjieshengIdentity.uniqueMatch(Arrays.asList(c),d)==0);
        check(YingjieshengIdentity.uniqueMatch(Arrays.asList(c),detail(d.title,d.salary,c.company+"股份有限公司",d.recruiter,"正文"))==0);
        check(YingjieshengIdentity.uniqueMatch(Arrays.asList(c,c),d)==-1);
        check(YingjieshengIdentity.uniqueMatch(Arrays.asList(c),detail(d.title,d.salary,c.company+"分公司",d.recruiter,"正文"))==-1);
        check(YingjieshengIdentity.compare(c,detail("其他",d.salary,d.company,d.recruiter,"正文"))==YingjieshengIdentity.Result.CONFLICT);
        check(YingjieshengIdentity.compare(c,detail(d.title,"200元/天",d.company,d.recruiter,"正文"))==YingjieshengIdentity.Result.CONFLICT);
        check(YingjieshengIdentity.compare(c,detail(d.title,d.salary,d.company,"其他招聘者","正文"))==YingjieshengIdentity.Result.CONFLICT);
        check(YingjieshengIdentity.compare(c,detail(d.title,"",d.company,d.recruiter,"正文"))==YingjieshengIdentity.Result.UNKNOWN);
        YingjieshengDetailGuard g=new YingjieshengDetailGuard();
        check(g.begin(1,true,true,false,1,d)==YingjieshengDetailGuard.Action.PAUSE);
        check(g.after(1,true,true,true,true,expanded)==YingjieshengDetailGuard.Action.PAUSE);
        g=new YingjieshengDetailGuard(); check(g.begin(1,true,true,true,2,d)==YingjieshengDetailGuard.Action.PAUSE);
        g=new YingjieshengDetailGuard(); check(g.begin(1,true,true,true,1,d)==YingjieshengDetailGuard.Action.EXPAND_ONCE);
        check(g.after(1,true,true,true,true,expanded)==YingjieshengDetailGuard.Action.REVIEW);
        check(g.after(1,true,true,true,true,expanded)==YingjieshengDetailGuard.Action.PAUSE);
        g=new YingjieshengDetailGuard(); g.begin(1,true,true,true,1,d);
        check(g.after(2,true,true,true,true,expanded)==YingjieshengDetailGuard.Action.PAUSE);
        g=new YingjieshengDetailGuard(); g.begin(1,true,true,true,1,d);
        check(g.after(1,false,true,true,true,expanded)==YingjieshengDetailGuard.Action.PAUSE);
        g=new YingjieshengDetailGuard(); g.begin(1,true,true,true,1,d);
        check(g.after(1,true,false,true,true,expanded)==YingjieshengDetailGuard.Action.PAUSE);
        g=new YingjieshengDetailGuard(); g.begin(1,true,true,true,1,d);
        check(g.after(1,true,true,true,false,expanded)==YingjieshengDetailGuard.Action.PAUSE);
        g=new YingjieshengDetailGuard(); g.begin(1,true,true,true,1,d);
        check(g.after(1,true,true,true,true,detail(d.title,d.salary,"别家公司",d.recruiter,"正文新增内容并达到结尾"))==YingjieshengDetailGuard.Action.PAUSE);
        g=new YingjieshengDetailGuard(); g.begin(1,true,true,true,1,d);
        check(g.after(1,true,true,true,true,d)==YingjieshengDetailGuard.Action.PAUSE);
        g=new YingjieshengDetailGuard();
        check(g.begin(1,true,true,true,0,expanded)==YingjieshengDetailGuard.Action.REVIEW);
        Screening.Config cfg=new Screening.Config();
        cfg.minSalary=170;
        String text="AI实习生 5天/周·4个月";
        for(int mode=0;mode<6;mode++) {
            YingjieshengRun run=new YingjieshengRun(Arrays.asList(c),0,cfg,5);
            check(run.begin(text)==OPEN);
            check(run.detail(5,d)==EXPAND);
            check(run.detail(5,expanded)==CHECK);
            if(mode==0) {
                check(run.observe(5,expanded,ORANGE_FILLED_LIKE)==CHECK);
                check(run.observe(5,expanded,ORANGE_FILLED_LIKE)==EXISTING);
            } else {
                check(run.observe(5,expanded,OUTLINE_LIKE)==CHECK);
                if(mode==1) check(run.observe(6,expanded,OUTLINE_LIKE)==PAUSE);
                if(mode==2) check(run.observe(5,expanded,UNKNOWN)==PAUSE);
                if(mode==3) check(run.observe(5,d,OUTLINE_LIKE)==PAUSE);
                if(mode>=4) {
                    check(run.observe(5,expanded,OUTLINE_LIKE)==CLICK);
                    YingjieshengFavoriteAppearance.Observation result=mode==4?ORANGE_FILLED_LIKE:OUTLINE_LIKE;
                    check(run.observe(5,expanded,result)==CHECK);
                    check(run.observe(5,expanded,result)==(mode==4?SAVED:PAUSE));
                }
            }
            check(run.observe(5,expanded,OUTLINE_LIKE)==PAUSE);
        }
        cfg.detailExclusionsEnabled=true; cfg.detailExclusions.add("新增");
        YingjieshengRun rejected=new YingjieshengRun(Arrays.asList(c),0,cfg,5);
        check(rejected.begin(text)==OPEN && rejected.detail(5,expanded)==REJECT);
        check(rejected.observe(5,expanded,OUTLINE_LIKE)==PAUSE);
        testLongDescription();
        int[] line=new int[300*100];
        Arrays.fill(line,0xffffffff);
        check(YingjieshengDetailGuard.linkCenter(line,300,2)==-1);
        Arrays.fill(line,15000+20,15000+95,0xffff7700);
        check(YingjieshengDetailGuard.linkCenter(line,300,2)==57);
        check(YingjieshengDetailGuard.linkCenter(line,300,4)==-1);
        System.out.println("YingjieshengIdentityGuardTest passed");
    }
}
