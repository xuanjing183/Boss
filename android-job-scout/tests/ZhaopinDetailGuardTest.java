import com.example.jobscout.*;
import java.util.Arrays;
public class ZhaopinDetailGuardTest {
    static ZhaopinPage.Node n(String id,String text,ZhaopinPage.Node... children) { return new ZhaopinPage.Node(id.isEmpty()?"":ZhaopinPage.PACKAGE+":id/"+id,text,false,Arrays.asList(children)); }
    static ZhaopinPage.Detail d(String text) { return ZhaopinPage.detail(n("","",n("tv_position_name","岗位"),n("tv_salary","200-250元/天"),n("tv_publisher_detail_info","公司"),n("tv_postion_des",text))); }
    static void check(boolean b) { if(!b) throw new AssertionError(); }
    public static void main(String[] args) {
        check(new ZhaopinDetailGuard().begin(1,true,true,false,d("正文...展开"),1,true)==ZhaopinDetailGuard.Action.PAUSE);
        ZhaopinDetailGuard g=new ZhaopinDetailGuard(); check(g.begin(1,true,true,true,d("正文...展开"),1,false)==ZhaopinDetailGuard.Action.EXPAND_ONCE);
        check(g.after(2,true,true,true,true,d("更多完整描述内容"),true)==ZhaopinDetailGuard.Action.PAUSE);
        ZhaopinDetailGuard h=new ZhaopinDetailGuard(); check(h.begin(1,true,true,true,d("正文...展开"),1,false)==ZhaopinDetailGuard.Action.EXPAND_ONCE);
        check(h.after(1,true,true,true,true,d("更多完整描述内容"),true)==ZhaopinDetailGuard.Action.REVIEW);
        check(new ZhaopinDetailGuard().begin(1,true,true,true,d("短描述"),0,false)==ZhaopinDetailGuard.Action.PAUSE);
        check(new ZhaopinDetailGuard().begin(1,true,true,true,d("短描述"),0,true)==ZhaopinDetailGuard.Action.REVIEW);
        System.out.println("ZhaopinDetailGuardTest passed");
    }
}
