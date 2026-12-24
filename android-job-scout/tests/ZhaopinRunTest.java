import com.example.jobscout.*;
import java.util.*;
public class ZhaopinRunTest {
 static ZhaopinPage.Node n(String id,String text,boolean c,ZhaopinPage.Node...children){return new ZhaopinPage.Node(id.isEmpty()?"":ZhaopinPage.PACKAGE+":id/"+id,text,c,Arrays.asList(children));}
 static void ok(boolean b){if(!b)throw new AssertionError();}
 static ZhaopinPage.Detail detail(String body) {
  return ZhaopinPage.detail(n("","",false,n("tv_position_name","开发",false),n("tv_salary","200-250元/天",false),
    n("tv_publisher_detail_info","公司",false),n("tv_postion_des",body,false),n("tv_company_title","公司信息",false)));
 }
 public static void main(String[] args){
  ZhaopinPage.Node card=n("","",true,n("tv_job_name","开发",false),n("tv_company_name","公司",false),n("tv_salary","200-250元/天",false),n("tv_label","6个月",false),n("tv_label","5天/周",false));
  List<ZhaopinPage.Candidate> cs=ZhaopinPage.candidates(n("rv_home_ship","",false,card));
  ZhaopinPage.Detail d=ZhaopinPage.detail(n("","",false,n("tv_position_name","开发",false),n("tv_salary","200-250元/天",false),n("tv_publisher_detail_info","公司",false),n("tv_postion_des","职位描述正文",false),n("tv_company_title","公司信息",false)));
  Screening.Config c=new Screening.Config();c.directionEnabled=false;c.cardExclusionsEnabled=false;c.bonusEnabled=false;
  ZhaopinRun r=new ZhaopinRun();ok(r.begin(1,true,true,cs,0,c)==ZhaopinRun.Action.OPEN);ok(r.detail(1,true,true,d,0)==ZhaopinRun.Action.CHECK_FAVORITE);ok(r.observe(1,true,true,d,FavoriteColor.State.EMPTY)==ZhaopinRun.Action.CLICK_ONCE);ok(r.observe(1,true,true,d,FavoriteColor.State.EMPTY)==ZhaopinRun.Action.WAIT);ok(r.observe(1,true,true,d,FavoriteColor.State.FILLED)==ZhaopinRun.Action.SAVED);
  ZhaopinRun a=new ZhaopinRun();ok(a.begin(1,true,true,cs,0,c)==ZhaopinRun.Action.OPEN);ok(a.detail(1,true,true,d,0)==ZhaopinRun.Action.CHECK_FAVORITE);ok(a.observe(1,true,true,d,FavoriteColor.State.FILLED)==ZhaopinRun.Action.ALREADY_SAVED);
  ZhaopinRun b=new ZhaopinRun();ok(b.begin(1,true,true,cs,0,c)==ZhaopinRun.Action.OPEN);ok(b.detail(2,true,true,d,0)==ZhaopinRun.Action.PAUSE);
  ZhaopinRun e=new ZhaopinRun();ok(e.begin(1,true,true,Arrays.asList(cs.get(0),cs.get(0)),0,c)==ZhaopinRun.Action.OPEN);ok(e.detail(1,true,true,d,0)==ZhaopinRun.Action.PAUSE);
  ZhaopinRun u=new ZhaopinRun();ok(u.begin(1,true,true,cs,0,c)==ZhaopinRun.Action.OPEN);ok(u.detail(1,true,true,d,0)==ZhaopinRun.Action.CHECK_FAVORITE);ok(u.observe(1,true,true,d,FavoriteColor.State.UNKNOWN)==ZhaopinRun.Action.PAUSE);
  ZhaopinPage.Detail changed=detail("已变化的职位正文");
  ZhaopinRun stale=new ZhaopinRun();
  ok(stale.begin(1,true,true,cs,0,c)==ZhaopinRun.Action.OPEN);
  ok(stale.detail(1,true,true,d,0)==ZhaopinRun.Action.CHECK_FAVORITE);
  ok(stale.observe(1,true,true,changed,FavoriteColor.State.EMPTY)==ZhaopinRun.Action.PAUSE);
  ZhaopinRun expanded=new ZhaopinRun();
  ok(expanded.begin(1,true,true,cs,0,c)==ZhaopinRun.Action.OPEN);
  ok(expanded.detail(1,true,true,detail("...展开"),1)==ZhaopinRun.Action.EXPAND);
  ok(expanded.detail(1,true,true,d,0)==ZhaopinRun.Action.CHECK_FAVORITE);
  ok(expanded.observe(2,true,true,d,FavoriteColor.State.EMPTY)==ZhaopinRun.Action.PAUSE);
  c.detailExclusionsEnabled=true; c.detailExclusions.add("正文");
  ZhaopinRun rejected=new ZhaopinRun();
  ok(rejected.begin(1,true,true,cs,0,c)==ZhaopinRun.Action.OPEN);
  ok(rejected.detail(1,true,true,d,0)==ZhaopinRun.Action.REJECT);
  ok(rejected.observe(1,true,true,d,FavoriteColor.State.EMPTY)==ZhaopinRun.Action.PAUSE);
  System.out.println("ZhaopinRunTest passed");
 }
}
