import com.example.jobscout.*;
import java.util.Arrays;

public class PageReadinessTest {
    static void check(boolean b) { if(!b) throw new AssertionError(); }
    static ZhaopinPage.Node n(String id,String text,boolean click,ZhaopinPage.Node... children) {
        return new ZhaopinPage.Node(id.isEmpty()?"":Platform.ZHAOPIN.packageName+":id/"+id,text,click,Arrays.asList(children));
    }
    public static void main(String[] args) {
        PageReadiness gate=new PageReadiness();
        ZhaopinPage.Node splash=n("","",false), list=n("rv_home_ship","",false,n("","",true,n("tv_job_name","岗位",false),n("tv_salary","200-250元/天",false),n("tv_company_name","公司",false)));
        ReadOnlyRouter.Result loading=ReadOnlyRouter.read("zhaopin",Platform.ZHAOPIN.packageName,splash);
        ReadOnlyRouter.Result loaded=ReadOnlyRouter.read("zhaopin",Platform.ZHAOPIN.packageName,list);
        check(!loading.ready && loaded.ready);
        check(gate.sample(1,1,true,true,loading.ready,100)==PageReadiness.Decision.WAIT);
        check(gate.sample(1,1,true,true,loaded.ready,5000)==PageReadiness.Decision.READY);
        // Timer samples an already visible page even if no accessibility event arrives.
        check(gate.sample(2,2,true,true,loaded.ready,10000)==PageReadiness.Decision.READY);
        // BOSS startup uses the same gate: unknown until a supported page appears, even without an event.
        check(gate.sample(3,3,true,true,false,20000)==PageReadiness.Decision.WAIT);
        check(gate.sample(3,3,true,true,true,21000)==PageReadiness.Decision.READY);
        check(gate.sample(4,4,true,true,false,30000)==PageReadiness.Decision.WAIT);
        check(gate.sample(4,4,true,true,false,41999)==PageReadiness.Decision.WAIT);
        check(gate.sample(4,4,true,true,false,42000)==PageReadiness.Decision.PAGE_TIMEOUT);
        check(gate.sample(5,5,true,false,false,50000)==PageReadiness.Decision.WAIT);
        check(gate.sample(5,5,true,false,false,58000)==PageReadiness.Decision.FOREGROUND_TIMEOUT);
        check(gate.sample(6,6,true,true,false,60000)==PageReadiness.Decision.WAIT);
        check(gate.sample(5,6,true,true,true,61000)==PageReadiness.Decision.IGNORE);
        check(gate.sample(6,6,false,true,true,62000)==PageReadiness.Decision.IGNORE);
        check(gate.sample(6,6,true,true,false,72000)==PageReadiness.Decision.PAGE_TIMEOUT);
        check(gate.sample(7,7,true,true,false,80000)==PageReadiness.Decision.WAIT);
        check(gate.sample(7,7,true,false,false,85000)==PageReadiness.Decision.WAIT);
        check(gate.sample(7,7,true,true,false,90000)==PageReadiness.Decision.WAIT);
        check(gate.sample(7,7,true,true,true,100000)==PageReadiness.Decision.ACQUISITION_TIMEOUT);
        // Repeated foreground switching must not reset the total acquisition deadline.
        check(gate.sample(8,8,true,false,false,110000)==PageReadiness.Decision.WAIT);
        check(gate.sample(8,8,true,true,false,115000)==PageReadiness.Decision.WAIT);
        check(gate.sample(8,8,true,false,false,120000)==PageReadiness.Decision.WAIT);
        check(gate.sample(8,8,true,true,false,125000)==PageReadiness.Decision.WAIT);
        check(gate.sample(8,8,true,false,false,130000)==PageReadiness.Decision.ACQUISITION_TIMEOUT);
        check(gate.sample(9,9,true,true,true,130001)==PageReadiness.Decision.READY);
        // The acquisition deadline starts afresh after a supported BOSS page.
        check(gate.sample(9,9,true,true,false,150000)==PageReadiness.Decision.WAIT);
        check(gate.sample(9,9,true,true,true,151000)==PageReadiness.Decision.READY);
        System.out.println("PageReadinessTest passed");
    }
}
