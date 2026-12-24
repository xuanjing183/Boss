import com.example.jobscout.Platform;
import java.util.HashSet;
import java.util.Set;
public class PlatformTest {
    static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    public static void main(String[] args) {
        check(Platform.fromPackage("com.hpbr.bosszhipin") == Platform.BOSS);
        check(Platform.fromPackage("com.shixiseng.activity") == Platform.SHIXISENG);
        check(Platform.fromPackage("com.zhaopin.social") == Platform.ZHAOPIN);
        check(Platform.fromPackage("com.yjs.android") == Platform.YINGJIESHENG);
        check(Platform.fromPackage(null) == null && Platform.fromPackage("unknown") == null);
        check(Platform.BOSS.adapterReady && Platform.SHIXISENG.adapterReady && Platform.ZHAOPIN.adapterReady && Platform.YINGJIESHENG.adapterReady);
        String digest="0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
        Set<String> keys=new HashSet<>();
        keys.add(Platform.BOSS.seenKey(digest)); keys.add(Platform.SHIXISENG.seenKey(digest)); keys.add(Platform.ZHAOPIN.seenKey(digest)); keys.add(Platform.YINGJIESHENG.seenKey(digest));
        check(keys.size()==4 && Platform.BOSS.seenKey(digest).equals(digest));
        check(Platform.SHIXISENG.seenKey("").isEmpty() && Platform.BOSS.seenKey(null).isEmpty());
        check(Platform.historyLabel("").equals(Platform.BOSS.label));
        check(Platform.historyLabel("future").contains("未知平台"));
        System.out.println("PlatformTest passed");
    }
}
