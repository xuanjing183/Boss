import com.example.jobscout.YingjieshengPage;
import java.util.*;

public class YingjieshengPageTest {
    static void check(boolean value) { if (!value) throw new AssertionError(); }
    static void put(Map<String,List<String>> m, String k, String... v) { m.put(k, Arrays.asList(v)); }
    public static void main(String[] args) {
        Map<String,List<String>> card = new HashMap<>();
        put(card,"tv_job_name","AI大模型开发实习生（北京）"); put(card,"tv_salary","170元/天");
        put(card,"tv_co_name_status","华信咨询设计研究院"); put(card,"bottom_tv","杨女士·招聘专员");
        put(card,"tv_tag","本科","5天/周·4个月"); put(card,"ht_status_tv","今日回复8次");
        YingjieshengPage.Candidate c = YingjieshengPage.read(YingjieshengPage.PACKAGE,YingjieshengPage.Kind.LIST_CARD,card);
        check(c.hasIdentityFields() && c.tags.size()==2 && c.activity.equals("今日回复8次"));
        check(c.favorite == YingjieshengPage.Favorite.UNKNOWN && !c.descriptionLooksCollapsed);
        Map<String,List<String>> detail = new HashMap<>();
        put(detail,"tv_name",c.title); put(detail,"tv_salary",c.salary);
        put(detail,"companyBrandName","华信咨询设计研究院有限公司"); put(detail,"tv_hr",c.recruiter);
        put(detail,"tv_info","实习 | 5天/周·4个月"); put(detail,"tv_job_dec","岗位描述...查看全部");
        YingjieshengPage.Candidate d = YingjieshengPage.read(YingjieshengPage.PACKAGE,YingjieshengPage.Kind.DETAIL,detail);
        check(d.hasIdentityFields() && d.descriptionLooksCollapsed && !d.company.equals(c.company));
        check(d.favorite == YingjieshengPage.Favorite.UNKNOWN);
        put(detail,"tv_job_dec","完整职位描述");
        check(!YingjieshengPage.read(YingjieshengPage.PACKAGE,YingjieshengPage.Kind.DETAIL,detail).descriptionLooksCollapsed);
        put(card,"tv_job_name","岗位一","岗位二");
        check(!YingjieshengPage.read(YingjieshengPage.PACKAGE,YingjieshengPage.Kind.LIST_CARD,card).hasIdentityFields());
        card.remove("bottom_tv");
        check(!YingjieshengPage.read(YingjieshengPage.PACKAGE,YingjieshengPage.Kind.LIST_CARD,card).hasIdentityFields());
        check(YingjieshengPage.read("other",YingjieshengPage.Kind.DETAIL,detail)==null);
        check(YingjieshengPage.read(YingjieshengPage.PACKAGE,null,detail)==null);
        System.out.println("YingjieshengPageTest passed");
    }
}

