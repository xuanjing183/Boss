import com.example.jobscout.FavoriteColor;
import java.util.Arrays;
public class FavoriteColorTest {
    static void expect(FavoriteColor.State expected, int[] pixels) {
        FavoriteColor.State got = FavoriteColor.classify(pixels);
        if (got != expected) throw new AssertionError(expected + " != " + got);
    }
    public static void main(String[] args) {
        int[] a = new int[10000]; Arrays.fill(a, 0xffffffff);
        expect(FavoriteColor.State.UNKNOWN, a);
        Arrays.fill(a, 0, 700, 0xff202020); expect(FavoriteColor.State.EMPTY, a);
        Arrays.fill(a, 0, 700, 0xffffb533); expect(FavoriteColor.State.FILLED, a);
        Arrays.fill(a, 700, 1400, 0xff202020); expect(FavoriteColor.State.UNKNOWN, a);
        expect(FavoriteColor.State.UNKNOWN, new int[2]);
        System.out.println("FavoriteColorTest: 5 passed");
    }
}
