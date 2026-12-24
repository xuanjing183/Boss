import com.example.jobscout.ZhaopinShareId;
public class ZhaopinShareIdTest {
    static void check(boolean b) { if(!b) throw new AssertionError(); }
    public static void main(String[] args) {
        String url="https://m.zhaopin.com/jobs/CC123456J789012.html?platform=4";
        check(ZhaopinShareId.extract("职位\n"+url).equals("CC123456J789012"));
        check(ZhaopinShareId.extract(null).isEmpty());
        check(ZhaopinShareId.extract("https://m.zhaopin.com.evil/jobs/CC123J456.html").isEmpty());
        check(ZhaopinShareId.extract("https://evil.example/?next="+url).isEmpty());
        check(ZhaopinShareId.extract(url+" "+url).isEmpty());
        check(ZhaopinShareId.extract("https://m.zhaopin.com/jobs/CC123J456.html.evil").isEmpty());
        check(ZhaopinShareId.extract("https://m.zhaopin.com/jobs/CC123J456.html#fake").isEmpty());
        System.out.println("ZhaopinShareIdTest passed");
    }
}
