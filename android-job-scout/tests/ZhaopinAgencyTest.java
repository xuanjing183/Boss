import com.example.jobscout.*;
import java.util.*;
import static com.example.jobscout.ZhaopinRun.Action.*;
import static com.example.jobscout.ZhaopinIdentity.Access.*;

/** Reduced fixture using the title badge and client IDs from the device. */
public class ZhaopinAgencyTest {
    static final String TITLE="Junior GenAI engineer", PAY="230-250元/天";
    static final String AGENCY="科锐尔人力资源服务(苏州)有限公司", MASKED="某制造业公司";
    static ZhaopinPage.Node n(String id,String value,ZhaopinPage.Node... children) {
        return new ZhaopinPage.Node(ZhaopinPage.PACKAGE+":id/"+id,value,"card".equals(id),Arrays.asList(children));
    }
    static ZhaopinPage.Candidate card(String company) {
        return ZhaopinPage.candidates(n("rv_home_ship","",n("card","",n("tv_job_name",TITLE),
                n("tv_salary",PAY),n("tv_company_name",company),n("tv_label","6个月"),n("tv_label","5天/周")))).get(0);
    }
    static ZhaopinPage.Detail detail(String client,String pay,String body) {
        return ZhaopinPage.detail(n("root","",n("tv_position_name",TITLE+" \uFFFC"),n("tv_salary",pay),
            n("tv_publisher_detail_info",AGENCY),n("iv_company_name_hr","客户公司"),n("tv_company_name",client),
            n("size","10000人以上"),n("tv_des_title","职位描述"),n("tv_postion_des",body),
            n("tv_company_title","公司信息"),n("risk","智联安全提醒...展开")));
    }
    static void check(boolean ok) { if(!ok) throw new AssertionError(); }
    static ZhaopinRun start(String company) {
        ZhaopinRun r=new ZhaopinRun();
        check(r.begin(1,true,true,Collections.singletonList(card(company)),0,new Screening.Config())==OPEN);
        return r;
    }
    public static void main(String[] args) {
        ZhaopinPage.Detail shortD=detail(MASKED,PAY,"职责...展开"), full=detail(MASKED,PAY,"职责和任职要求的完整文本");
        check(MASKED.equals(shortD.client));
        ZhaopinRun masked=start(MASKED);
        check(masked.detail(1,true,true,shortD,1)==EXPAND);
        check(masked.detail(1,true,true,full,0)==DEFER);
        check(masked.observe(1,true,true,full,FavoriteColor.State.EMPTY)==PAUSE);
        ZhaopinRun agency=start(AGENCY);
        check(agency.detail(1,true,true,shortD,1)==EXPAND);
        check(agency.detail(1,true,true,full,0)==CHECK_FAVORITE);
        check(agency.observe(1,true,true,detail("不同客户有限公司",PAY,full.description),FavoriteColor.State.EMPTY)==PAUSE);
        String named="示例制造有限公司";
        check(start(named).detail(1,true,true,detail(named,PAY,"完整正文"),0)==CHECK_FAVORITE);
        check(start(MASKED).detail(1,true,true,detail(MASKED,"200-210元/天","...展开"),1)==PAUSE);
        check(ZhaopinIdentity.access(Arrays.asList(card(MASKED),card(AGENCY)),0,shortD)==MISMATCH);
        check(ZhaopinIdentity.access(Collections.singletonList(card("不同公司")),0,shortD)==READ_ONLY);
        check(start(AGENCY).detail(1,true,true,full,0)==CHECK_FAVORITE);
        System.out.println("ZhaopinAgencyTest passed");
    }
}
