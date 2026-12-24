import com.example.jobscout.*;
import java.util.Arrays;

public class ZhaopinScreeningTest {
    static ZhaopinPage.Node n(String id,String text,boolean click,ZhaopinPage.Node... children) {
        return new ZhaopinPage.Node(id.isEmpty()?"":ZhaopinPage.PACKAGE+":id/"+id,text,click,Arrays.asList(children));
    }
    static void check(boolean b) { if(!b) throw new AssertionError(); }
    public static void main(String[] args) {
        Screening.Config c=new Screening.Config(); c.directionEnabled=false; c.cardExclusionsEnabled=false; c.bonusEnabled=false;
        c.hrStatuses.add("今日活跃");
        ZhaopinPage.Node card=n("","",true,n("tv_job_name","开发实习生",false),n("tv_company_name","公司",false),n("tv_salary","200-250元/天",false),n("tv_label","6个月",false),n("tv_label","5天/周",false),n("tv_online","今日活跃",false));
        ZhaopinPage.Candidate candidate=ZhaopinPage.candidates(n("rv_home_ship","",false,card)).get(0);
        Screening.Result pass=ZhaopinScreening.card(c,candidate); check(pass.decision==Screening.Decision.PASS);
        c.minSalary=300; check(ZhaopinScreening.card(c,candidate).decision==Screening.Decision.REJECT);
        c.minSalary=200; c.hrStatuses.clear(); c.hrStatuses.add("昨日活跃"); check(ZhaopinScreening.card(c,candidate).decision==Screening.Decision.REJECT);
        check(ZhaopinScreening.card(null,candidate).decision==Screening.Decision.UNKNOWN);
        ZhaopinPage.Detail d=ZhaopinPage.detail(n("","",false,n("position_detail_title","开发实习生",false),n("position_detail_salary","200-250元/天",false),n("tv_publisher_detail_info","公司",false),n("tv_postion_des","正文",false)));
        Screening.Result detail=ZhaopinScreening.detail(c,d); check(detail.decision==Screening.Decision.UNKNOWN);
        check(ZhaopinScreening.overall(pass,detail).decision==Screening.Decision.UNKNOWN);
        ZhaopinPage.Detail complete=ZhaopinPage.detail(n("","",false,n("tv_position_name","开发实习生",false),n("tv_salary","200-250元/天",false),n("tv_publisher_detail_info","公司",false),n("tv_postion_des","完整职位描述",false),n("tv_company_title","公司信息",false)));
        check(complete.descriptionComplete);
        Screening.Result detailPass=ZhaopinScreening.detail(c,complete); check(detailPass.decision==Screening.Decision.PASS);
        check(ZhaopinScreening.overall(pass,detailPass,true).decision==Screening.Decision.PASS);
        check(ZhaopinScreening.overall(pass,detailPass,false).decision==Screening.Decision.UNKNOWN);
        ZhaopinPage.Detail collapsed=ZhaopinPage.detail(n("","",false,n("tv_postion_des","正文...展开",false),n("tv_company_title","公司信息",false)));
        check(!collapsed.descriptionComplete);
        ZhaopinPage.Detail reversed=ZhaopinPage.detail(n("","",false,n("tv_company_title","公司信息",false),n("tv_postion_des","正文",false)));
        check(!reversed.descriptionComplete);
        System.out.println("ZhaopinScreeningTest passed");
    }
}
