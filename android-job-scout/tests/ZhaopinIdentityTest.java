import com.example.jobscout.*;
import java.util.Arrays;
public class ZhaopinIdentityTest {
    static ZhaopinPage.Node n(String id,String text,boolean click,ZhaopinPage.Node... children) { return new ZhaopinPage.Node(id.isEmpty()?"":ZhaopinPage.PACKAGE+":id/"+id,text,click,Arrays.asList(children)); }
    static void check(boolean b) { if(!b) throw new AssertionError(); }
    public static void main(String[] args) {
        ZhaopinPage.Candidate c=ZhaopinPage.candidates(n("rv_home_ship","",false,n("","",true,n("tv_job_name","开发实习",false),n("tv_company_name","公司",false),n("tv_salary","200-250元/天",false)))).get(0);
        ZhaopinPage.Detail same=ZhaopinPage.detail(n("","",false,n("tv_position_name","开发实习",false),n("tv_salary","200-250元/天",false),n("tv_publisher_detail_info","公司",false)));
        ZhaopinPage.Detail other=ZhaopinPage.detail(n("","",false,n("tv_position_name","开发实习",false),n("tv_salary","200-250元/天",false),n("tv_publisher_detail_info","另一公司",false)));
        check(ZhaopinIdentity.compare(c,same)==ZhaopinIdentity.Result.MATCH);
        check(ZhaopinIdentity.compare(c,other)==ZhaopinIdentity.Result.CONFLICT);
        check(ZhaopinIdentity.compare(c,null)==ZhaopinIdentity.Result.UNKNOWN);
        check(ZhaopinIdentity.uniqueMatch(Arrays.asList(c),same)==0);
        check(ZhaopinIdentity.uniqueMatch(Arrays.asList(c,c),same)==-1);
        check(ZhaopinIdentity.uniqueMatch(Arrays.asList(c),other)==-1);
        System.out.println("ZhaopinIdentityTest passed");
    }
}
