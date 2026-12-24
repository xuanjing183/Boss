import com.example.jobscout.*;
import java.util.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;

public class ShixisengSafetyTest {
    static void check(boolean b) { if(!b) throw new AssertionError(); }
    static ShixisengParser.Field f(String id,String text) { return new ShixisengParser.Field("com.shixiseng.activity:id/"+id,text,true); }
    static ShixisengParser.Snapshot s(ShixisengParser.Field... f) { return new ShixisengParser.Snapshot("com.shixiseng.activity",Arrays.asList(f)); }
    static ShixisengParser.Job card(String title,String company,String salary) { return ShixisengParser.card(s(f("tv_job_name",title),f("tv_company",company),f("tv_salary",salary))); }
    static ShixisengParser.Job detail(String title,String company,String salary) { return ShixisengParser.detail(s(f("tv_position",title),f("i_position_desc_container",""),f("tv_company",company),f("tv_salary",salary))); }
    static void image(String path,ShixisengFavoriteObservation.Appearance expected) throws Exception {
        BufferedImage image=ImageIO.read(new File(path)); check(image.getWidth()==2400 && image.getHeight()==3392);
        int[] crop=image.getRGB(2089,105,79,116,null,0,79);
        check(ShixisengFavoriteObservation.classify(crop,79,116)==expected);
        check(ShixisengFavoriteObservation.safeState(expected)==FavoriteColor.State.UNKNOWN);
        Arrays.fill(crop,0xffffffff); check(ShixisengFavoriteObservation.classify(crop,79,116)==ShixisengFavoriteObservation.Appearance.UNKNOWN);
    }
    public static void main(String[] args) throws Exception {
        ShixisengParser.Job c=card("岗位(A1)","公司","300/天"), d=detail("岗位(A1)","公司","");
        check(ShixisengIdentity.compare(c,d)==ShixisengIdentity.Result.CONSISTENT_UNVERIFIED);
        check(!ShixisengIdentity.actionAllowed(ShixisengIdentity.compare(c,d)));
        check(ShixisengIdentity.compare(c,detail("其他","公司",""))==ShixisengIdentity.Result.CONFLICT);
        check(ShixisengIdentity.compare(c,detail("岗位(A1)","其他",""))==ShixisengIdentity.Result.CONFLICT);
        check(ShixisengIdentity.compare(c,detail("岗位(A1)","公司","200/天"))==ShixisengIdentity.Result.CONFLICT);
        check(ShixisengIdentity.compare(c,detail("岗位(A1)","公司...",""))==ShixisengIdentity.Result.INSUFFICIENT);
        check(ShixisengIdentity.compare(null,d)==ShixisengIdentity.Result.INSUFFICIENT);
        for(ShixisengIdentity.Result r:ShixisengIdentity.Result.values()) { check(!ShixisengIdentity.actionAllowed(r)); for(FavoriteColor.State state:FavoriteColor.State.values()) check(ShixisengIdentity.decision(r,state)==ShixisengIdentity.Decision.PAUSE); }
        check(ShixisengIdentity.decision(null,null)==ShixisengIdentity.Decision.PAUSE);
        check(ShixisengFavoriteObservation.classify(null,79,116)==ShixisengFavoriteObservation.Appearance.UNKNOWN);
        check(ShixisengFavoriteObservation.classify(new int[79*116],78,116)==ShixisengFavoriteObservation.Appearance.UNKNOWN);
        for(ShixisengFavoriteObservation.Appearance a:ShixisengFavoriteObservation.Appearance.values()) check(ShixisengFavoriteObservation.safeState(a)==FavoriteColor.State.UNKNOWN);
        if(args.length==1) {
            String p=args[0]; image(p+"/candidate-before.png",ShixisengFavoriteObservation.Appearance.OUTLINE);
            image(p+"/candidate-after.png",ShixisengFavoriteObservation.Appearance.RED_HEART);
            image(p+"/candidate-restored.png",ShixisengFavoriteObservation.Appearance.OUTLINE);
            image(p+"/existing-detail.png",ShixisengFavoriteObservation.Appearance.RED_HEART);
            image(p+"/favorite-detail.png",ShixisengFavoriteObservation.Appearance.RED_HEART);
            System.out.println("Saved screenshots verified");
        }
        System.out.println("ShixisengSafetyTest passed");
    }
}
