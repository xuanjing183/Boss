import com.example.jobscout.ZhaopinAdapter;
import com.example.jobscout.ZhaopinPage;
import java.util.Arrays;

public class ZhaopinAdapterTest {
    static ZhaopinPage.Node n(String id, String text, boolean clickable, ZhaopinPage.Node... children) {
        return new ZhaopinPage.Node(id.isEmpty() ? "" : ZhaopinPage.PACKAGE + ":id/" + id, text, clickable, Arrays.asList(children));
    }
    static void check(boolean v) { if (!v) throw new AssertionError(); }
    public static void main(String[] args) {
        ZhaopinPage.Node card = n("", "", true, n("tv_job_name", "开发实习", false), n("tv_salary", "200-250元/天", false), n("tv_company_name", "公司", false));
        ZhaopinPage.Node list = n("", "", false, n("rv_home_ship", "", false, card));
        check(ZhaopinAdapter.read(ZhaopinPage.PACKAGE, list).page == ZhaopinAdapter.Page.LIST);
        check(ZhaopinAdapter.read("other", list).page == ZhaopinAdapter.Page.UNKNOWN);
        check(ZhaopinAdapter.read(ZhaopinPage.PACKAGE, n("", "", false, n("rv_home_ship", "", false, card), n("rv_home_ship", "", false, card))).page == ZhaopinAdapter.Page.UNKNOWN);
        ZhaopinPage.Node detail = n("", "", false, n("position_detail_title", "开发实习", false), n("position_detail_salary", "200-250元/天", false), n("tv_publisher_detail_info", "公司", false), n("img_favorite", "", true), n("similar_job_listview", "", false));
        ZhaopinAdapter.Snapshot snapshot = ZhaopinAdapter.read(ZhaopinPage.PACKAGE, detail);
        check(snapshot.page == ZhaopinAdapter.Page.DETAIL && snapshot.detail.favorite == ZhaopinPage.Favorite.UNKNOWN && !snapshot.detail.descriptionComplete);
        check(ZhaopinAdapter.read(ZhaopinPage.PACKAGE, n("", "", false, list, detail)).page == ZhaopinAdapter.Page.UNKNOWN);
        check(ZhaopinAdapter.read(ZhaopinPage.PACKAGE, n("", "", false, n("position_detail_title", "开发实习", false), n("img_favorite", "", true))).page == ZhaopinAdapter.Page.UNKNOWN);
        ZhaopinPage.Node initial = n("", "", false, n("tv_position_name", "开发实习", false), n("tv_salary", "200-250元/天", false), n("tv_publisher_detail_info", "公司", false), n("img_favorite", "", true), n("similar_job_listview", "", false));
        ZhaopinAdapter.Snapshot first = ZhaopinAdapter.read(ZhaopinPage.PACKAGE, initial);
        check(first.page == ZhaopinAdapter.Page.DETAIL && first.detail.title.equals("开发实习") && first.detail.salary.equals("200-250元/天"));
        check(first.detail.favorite == ZhaopinPage.Favorite.UNKNOWN && !first.detail.descriptionComplete);
        ZhaopinPage.Node mixed = n("", "", false, n("tv_position_name", "开发实习", false), n("position_detail_salary", "200-250元/天", false), n("tv_publisher_detail_info", "公司", false), n("img_favorite", "", true), n("similar_job_listview", "", false));
        check(ZhaopinAdapter.read(ZhaopinPage.PACKAGE, mixed).page == ZhaopinAdapter.Page.UNKNOWN);
        ZhaopinPage.Node both = n("", "", false, initial, n("position_detail_title", "其他职位", false), n("position_detail_salary", "200-250元/天", false));
        check(ZhaopinAdapter.read(ZhaopinPage.PACKAGE, both).page == ZhaopinAdapter.Page.UNKNOWN);
        ZhaopinPage.Node duplicated = n("", "", false, initial, n("tv_salary", "200-250元/天", false));
        check(ZhaopinAdapter.read(ZhaopinPage.PACKAGE, duplicated).page == ZhaopinAdapter.Page.UNKNOWN);
        check(ZhaopinAdapter.read(ZhaopinPage.PACKAGE, n("", "", false, list, n("tv_position_name", "职位", false))).page == ZhaopinAdapter.Page.UNKNOWN);
        check(ZhaopinAdapter.read(ZhaopinPage.PACKAGE, null).page == ZhaopinAdapter.Page.UNKNOWN);
        System.out.println("ZhaopinAdapterTest passed");
    }
}
