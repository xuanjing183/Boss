import com.example.jobscout.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import javax.imageio.ImageIO;
public class ZhaopinFavoriteObservationTest {
    static void check(boolean b) { if(!b) throw new AssertionError(); }
    static int[] crop(String path) throws Exception {
        BufferedImage im=ImageIO.read(new File(path)); check(im!=null && im.getWidth()==2400 && im.getHeight()==3392);
        return im.getRGB(2209,184,63,63,null,0,63);
    }
    public static void main(String[] args) throws Exception {
        check(ZhaopinFavoriteObservation.observe(63,63,null)==ZhaopinFavoriteObservation.Appearance.UNKNOWN);
        int[] white=new int[63*63]; Arrays.fill(white,0xffffffff);
        check(ZhaopinFavoriteObservation.observe(63,63,white)==ZhaopinFavoriteObservation.Appearance.UNKNOWN);
        check(ZhaopinFavoriteObservation.safeState(ZhaopinFavoriteObservation.Appearance.OUTLINE)==FavoriteColor.State.UNKNOWN);
        check(ZhaopinFavoriteObservation.safeState(ZhaopinFavoriteObservation.Appearance.YELLOW_FILLED)==FavoriteColor.State.UNKNOWN);
        ZhaopinFavoriteObservation.Appearance empty=ZhaopinFavoriteObservation.Appearance.OUTLINE;
        ZhaopinFavoriteObservation.Appearance saved=ZhaopinFavoriteObservation.Appearance.YELLOW_FILLED;
        check(ZhaopinFavoriteObservation.calibrated("8.16.1",2400,3392,empty,empty)==FavoriteColor.State.EMPTY);
        check(ZhaopinFavoriteObservation.calibrated("8.16.1",2400,3392,saved,saved)==FavoriteColor.State.FILLED);
        check(ZhaopinFavoriteObservation.calibrated("8.16.1",2400,3392,empty,saved)==FavoriteColor.State.UNKNOWN);
        check(ZhaopinFavoriteObservation.calibrated("8.16.2",2400,3392,empty,empty)==FavoriteColor.State.UNKNOWN);
        check(ZhaopinFavoriteObservation.calibrated("8.16.1",3392,2400,empty,empty)==FavoriteColor.State.UNKNOWN);
        if(args.length==3) {
            check(ZhaopinFavoriteObservation.observe(63,63,crop(args[0]))==ZhaopinFavoriteObservation.Appearance.YELLOW_FILLED);
            check(ZhaopinFavoriteObservation.observe(63,63,crop(args[1]))==ZhaopinFavoriteObservation.Appearance.OUTLINE);
            check(ZhaopinFavoriteObservation.observe(63,63,crop(args[2]))==ZhaopinFavoriteObservation.Appearance.YELLOW_FILLED);
        }
        System.out.println("ZhaopinFavoriteObservationTest passed" + (args.length==3 ? " (local evidence)" : " (synthetic)"));
    }
}
