import com.example.jobscout.ZhaopinPage;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class ZhaopinPageTest {
    static ZhaopinPage.Node n(String id, String text, boolean click, ZhaopinPage.Node... children) {
        return new ZhaopinPage.Node(id.isEmpty() ? "" : ZhaopinPage.PACKAGE + ":id/" + id, text, click, Arrays.asList(children));
    }
    static void check(boolean b) { if (!b) throw new AssertionError(); }
    static ZhaopinPage.Node card(String company) { return n("", "", true,
        n("tv_job_name", "Java实习生（北京）", false), n("tv_salary", "200-250元/天", false),
        n("tv_label", "6个月", false), n("tv_label", "5天/周", false),
        n("tv_company_name", company, false), n("tv_online", "今日活跃", false)); }
    public static void main(String[] args) {
        ZhaopinPage.Node list = n("", "", false, card("泰康在线"), n("", "", true, n("tv_campus_synergy_item_name", "推荐", false)));
        List<ZhaopinPage.Candidate> cs = ZhaopinPage.candidates(list);
        check(cs.size() == 1 && cs.get(0).hasIdentityFields());
        check(cs.get(0).cardText.contains("5天/周") && cs.get(0).status.equals("今日活跃"));
        check(ZhaopinPage.candidates(n("", "", false, card(""))).isEmpty());
        check(ZhaopinPage.candidates(n("", "", false, n("", "", true, n("tv_job_name", "A", false), n("tv_job_name", "B", false)))).isEmpty());
        check(ZhaopinPage.candidates(n("", "", false, n("", "", true, n("tv_job_name", "A", false), n("tv_salary", "1", false), n("tv_salary", "2", false), n("tv_company_name", "C", false)))).isEmpty());
        ZhaopinPage.Detail d = ZhaopinPage.detail(n("", "", false, n("position_detail_title", "Java实习生（北京）", false), n("position_detail_salary", "200-250元/天", false), n("tv_publisher_detail_info", "泰康在线", false), n("tv_postion_des", "...展开", false), n("img_favorite", "", true)));
        check(d.title.equals(cs.get(0).title) && d.company.equals(cs.get(0).company));
        check(!d.descriptionComplete && d.favorite == ZhaopinPage.Favorite.UNKNOWN);
        check(ZhaopinPage.detail(n("", "", false, n("position_detail_title", "A", false), n("position_detail_title", "B", false))).title.isEmpty());
        check(ZhaopinPage.candidates(null).equals(Collections.emptyList()));
        System.out.println("ZhaopinPageTest passed");
    }
}
