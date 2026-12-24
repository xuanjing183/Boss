import com.example.jobscout.YingjieshengFavoriteAppearance;
import com.example.jobscout.YingjieshengFavoriteAppearance.Observation;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import javax.imageio.ImageIO;

public class YingjieshengFavoriteAppearanceTest {
    static void check(boolean b) { if (!b) throw new AssertionError(); }
    static int[] crop(String path) throws Exception {
        BufferedImage image=ImageIO.read(new File(path));
        check(image!=null && image.getWidth()==2400 && image.getHeight()==3392);
        return image.getRGB(2115,132,63,63,null,0,63);
    }
    public static void main(String[] args) throws Exception {
        check(YingjieshengFavoriteAppearance.observe(63,63,null)==Observation.UNKNOWN);
        check(YingjieshengFavoriteAppearance.observe(62,63,new int[62*63])==Observation.UNKNOWN);
        int[] blank=new int[63*63]; Arrays.fill(blank,0xffffffff);
        check(YingjieshengFavoriteAppearance.observe(63,63,blank)==Observation.UNKNOWN);
        Arrays.fill(blank,0xff161616);
        check(YingjieshengFavoriteAppearance.observe(63,63,blank)==Observation.UNKNOWN);
        Arrays.fill(blank,0xffff8800);
        check(YingjieshengFavoriteAppearance.observe(63,63,blank)==Observation.UNKNOWN);
        if (args.length != 0) {
            check(args.length==4);
            BufferedImage detail=ImageIO.read(new File(args[0]));
            int[] last=detail.getRGB(53,2411,2294,100,null,0,2294);
            check(com.example.jobscout.YingjieshengDetailGuard.linkCenter(last,2294,4)>=0);
            check(com.example.jobscout.YingjieshengDetailGuard.linkCenter(last,2294,2)==-1);
            int[] before=crop(args[0]), after=crop(args[1]), revisit=crop(args[2]), restored=crop(args[3]);
            check(YingjieshengFavoriteAppearance.observe(63,63,before)==Observation.OUTLINE_LIKE);
            check(YingjieshengFavoriteAppearance.observe(63,63,after)==Observation.ORANGE_FILLED_LIKE);
            check(YingjieshengFavoriteAppearance.observe(63,63,revisit)==Observation.ORANGE_FILLED_LIKE);
            check(YingjieshengFavoriteAppearance.observe(63,63,restored)==Observation.OUTLINE_LIKE);
            int[] mixed=before.clone(); for(int i=0;i<mixed.length/2;i++) mixed[i]=after[i];
            check(YingjieshengFavoriteAppearance.observe(63,63,mixed)==Observation.UNKNOWN);
            int[] transparent=before.clone(); transparent[0]=0;
            check(YingjieshengFavoriteAppearance.observe(63,63,transparent)==Observation.UNKNOWN);
            int[] shifted=new int[before.length]; Arrays.fill(shifted,0xffffffff);
            for(int y=0;y<63;y++) for(int x=0;x<60;x++) shifted[y*63+x+3]=before[y*63+x];
            check(YingjieshengFavoriteAppearance.observe(63,63,shifted)==Observation.UNKNOWN);
        }
        System.out.println("YingjieshengFavoriteAppearanceTest passed" + (args.length==0 ? " (synthetic only)" : " (including local screenshots)"));
    }
}
