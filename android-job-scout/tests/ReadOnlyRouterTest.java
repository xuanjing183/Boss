import com.example.jobscout.*;
import java.util.Arrays;

public class ReadOnlyRouterTest {
    static ZhaopinPage.Node n(String pkg, String id, String text, boolean click, ZhaopinPage.Node... children) {
        return new ZhaopinPage.Node(id.isEmpty()?"":pkg+":id/"+id,text,click,Arrays.asList(children));
    }
    static void check(boolean b) { if(!b) throw new AssertionError(); }
    public static void main(String[] args) {
        String z=Platform.ZHAOPIN.packageName, s=Platform.SHIXISENG.packageName, y=Platform.YINGJIESHENG.packageName;
        ZhaopinPage.Node zlist=n(z,"rv_home_ship","",false,n(z,"","",true,n(z,"tv_job_name","工程师",false),n(z,"tv_salary","200-250元/天",false),n(z,"tv_company_name","公司",false)));
        check(ReadOnlyRouter.read("zhaopin",z,zlist).text.contains("候选 1 条"));
        Screening.Config cfg=new Screening.Config(); cfg.directionEnabled=false; cfg.cardExclusionsEnabled=false; cfg.hrStatuses.clear();
        check(ReadOnlyRouter.read("zhaopin",z,zlist,cfg).text.contains("卡片初筛：UNKNOWN"));
        check(ReadOnlyRouter.read("boss",z,zlist).text.contains("无法确认"));
        check(ReadOnlyRouter.read("shixiseng",z,zlist).text.contains("无法确认"));
        ZhaopinPage.Node detail=n(s,"","",false,n(s,"tv_position","实习",false),n(s,"i_position_desc_container","",false));
        check(ReadOnlyRouter.read("shixiseng",s,detail).text.contains("职位详情：实习"));
        ZhaopinPage.Node yd=n(y,"","",false,n(y,"tv_name","岗位",false),n(y,"tv_job_dec","描述",false));
        check(ReadOnlyRouter.read("yingjiesheng",y,yd).text.contains("职位详情：岗位"));
        check(ReadOnlyRouter.read("yingjiesheng",y,yd).text.contains("收藏状态：待确认"));
        check(ReadOnlyRouter.read("yingjiesheng",y,null).text.contains("无法确认"));
        // Bare or empty title nodes must not mark any new-platform list as ready.
        check(!ReadOnlyRouter.read("shixiseng",s,n(s,"tv_job_name","",false)).ready);
        check(!ReadOnlyRouter.read("yingjiesheng",y,n(y,"tv_job_name","",false)).ready);
        check(!ReadOnlyRouter.read("zhaopin",z,n(z,"rv_home_ship","",false,n(z,"","",true,n(z,"tv_job_name","",false),n(z,"tv_salary","200元/天",false),n(z,"tv_company_name","公司",false)))).ready);
        check(!ReadOnlyRouter.read("shixiseng",s,n(s,"","",false,n(s,"tv_job_name","职位",false),n(s,"tv_company","公司",false),n(s,"tv_salary","200/天",false))).ready);
        ZhaopinPage.Node scard=n(s,"","",true,n(s,"tv_job_name","职位",false),n(s,"tv_company","公司",false),n(s,"tv_salary","200/天",false));
        check(ReadOnlyRouter.read("shixiseng",s,n(s,"rv_list","",false,scard)).ready);
        check(!ReadOnlyRouter.read("shixiseng",s,n(s,"rv_list","",false,n(s,"","",true,n(s,"tv_job_name"," ",false),n(s,"tv_company","公司",false),n(s,"tv_salary","200/天",false)))).ready);
        ZhaopinPage.Node ycard=n(y,"cell","",false,n(y,"tv_job_name","职位",false),n(y,"tv_co_name_status","公司",false),n(y,"tv_salary","200元/天",false));
        check(ReadOnlyRouter.read("yingjiesheng",y,n(y,"recyclerView","",false,ycard)).ready);
        check(!ReadOnlyRouter.read("yingjiesheng",y,n(y,"recyclerView","",false,n(y,"cell","",false,n(y,"tv_job_name","",false),n(y,"tv_co_name_status","公司",false),n(y,"tv_salary","200元/天",false)))).ready);
        check(!ReadOnlyRouter.read("yingjiesheng",y,n(y,"recyclerView","",false,n(y,"","",false,n(y,"tv_job_name","职位",false),n(y,"tv_co_name_status","公司",false),n(y,"tv_salary","200元/天",false)))).ready);
        check(!ReadOnlyRouter.read("yingjiesheng",y,n(y,"recyclerView","",false,n(y,"cell","",false,n(y,"tv_job_name","职位",false),n(y,"tv_co_name_status","公司",false),n(y,"tv_salary","200元/天",false),n(y,"tv_salary","200元/天",false)))).ready);
        check(!ReadOnlyRouter.read("zhaopin",z,n(z,"rv_home_ship","",false,n(z,"","",false,n(z,"","",true,n(z,"tv_job_name","职位",false),n(z,"tv_salary","200元/天",false),n(z,"tv_company_name","公司",false))))).ready);
        check(!ReadOnlyRouter.read("shixiseng",s,n(s,"rv_list","",false,n(s,"","",false,scard))).ready);
        // Fields from adjacent malformed cards cannot be combined into one candidate.
        check(!ReadOnlyRouter.read("zhaopin",z,n(z,"rv_home_ship","",false,n(z,"","",true,n(z,"tv_job_name","职位",false)),n(z,"","",true,n(z,"tv_salary","200元/天",false),n(z,"tv_company_name","公司",false)))).ready);
        // Nested card scopes must not supply fields to an outer card.
        ZhaopinPage.Node nestedS=n(s,"rv_list","",false,n(s,"","",true,
            n(s,"tv_job_name","职位",false),n(s,"","",true,n(s,"tv_company","公司",false),n(s,"tv_salary","200/天",false))));
        check(!ReadOnlyRouter.read("shixiseng",s,nestedS).ready);
        ZhaopinPage.Node nestedZ=n(z,"rv_home_ship","",false,n(z,"","",true,
            n(z,"tv_job_name","职位",false),n(z,"","",true,n(z,"tv_company_name","公司",false),n(z,"tv_salary","200元/天",false))));
        check(!ReadOnlyRouter.read("zhaopin",z,nestedZ).ready);
        ZhaopinPage.Node nestedY=n(y,"recyclerView","",false,n(y,"cell","",false,
            n(y,"tv_job_name","职位",false),n(y,"cell","",false,n(y,"tv_co_name_status","公司",false),n(y,"tv_salary","200元/天",false))));
        check(!ReadOnlyRouter.read("yingjiesheng",y,nestedY).ready);
        // Even a fully populated inner cell cannot rescue an ambiguous outer scope.
        check(!ReadOnlyRouter.read("yingjiesheng",y,n(y,"recyclerView","",false,n(y,"cell","",false,ycard))).ready);
        // Nested controls without job fields do not by themselves denote a card.
        ZhaopinPage.Node zControl=n(z,"rv_home_ship","",false,n(z,"","",true,n(z,"tv_job_name","职位",false),n(z,"tv_company_name","公司",false),n(z,"tv_salary","200元/天",false),n(z,"iv_delete","",true)));
        check(ReadOnlyRouter.read("zhaopin",z,zControl).ready);
        // A separate valid sibling remains independently readable.
        check(ReadOnlyRouter.read("yingjiesheng",y,n(y,"recyclerView","",false,n(y,"cell","",false,ycard),ycard)).ready);
        System.out.println("ReadOnlyRouterTest passed");
    }
}
