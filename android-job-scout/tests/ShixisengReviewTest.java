import com.example.jobscout.*;
import com.example.jobscout.FavoriteColor.State;
import com.example.jobscout.FavoriteTransaction.Action;
import java.io.File;
import javax.imageio.ImageIO;
import org.w3c.dom.*;

public class ShixisengReviewTest extends ShixisengParserTest {
    static void sample(String dir,String list,String detail) throws Exception {
        Document doc=xml(dir+"/"+detail+".xml");
        ShixisengParser.Job d=ShixisengParser.detail(snapshot(doc.getDocumentElement()));
        String[] fields=new String[5];
        NodeList all=doc.getElementsByTagName("node");
        for (int i=0;i<all.getLength();i++) {
            Element e=(Element)all.item(i);
            if ((P+"fbl_require").equals(e.getAttribute("resource-id"))) {
                NodeList children=e.getElementsByTagName("node");
                check(children.getLength()==5);
                for (int j=0;j<5;j++) fields[j]=((Element)children.item(j)).getAttribute("text");
            }
        }
        NodeList nodes=xml(dir+"/"+list+".xml").getElementsByTagName("node");
        ShixisengParser.Job c=null;
        for (int i=0;i<nodes.getLength();i++) {
            Element el=(Element)nodes.item(i);
            if ((P+"tv_job_name").equals(el.getAttribute("resource-id")) && d.title.equals(el.getAttribute("text"))) {
                check(c==null);
                c=ShixisengParser.card(snapshot(el.getParentNode()));
            }
        }
        Screening.Config cfg=Defaults.create();
        check(ShixisengReview.screen(cfg,c).decision==Screening.Decision.PASS);
        System.out.println(detail+" defaults: "+ShixisengReview.review(cfg,c,d,fields).reason);
        check(ShixisengReview.review(cfg,c,d,fields).decision==(detail.equals("candidate-b")?Screening.Decision.PASS:Screening.Decision.REJECT));
        cfg.bonusEnabled=false;
        check(ShixisengReview.review(cfg,c,d,fields).decision==Screening.Decision.PASS);
        String id=ShixisengReview.id(cfg,c);
        check(id.matches("shixiseng:[0-9a-f]{64}"));
        cfg.minSalary=301;
        check(!id.equals(ShixisengReview.id(cfg,c)));
        check(ShixisengReview.screen(cfg,c).decision==Screening.Decision.REJECT);
        cfg.minSalary=200;
        cfg.detailExclusionsEnabled=true;
        cfg.detailExclusions.add(d.description.substring(0,3));
        check(ShixisengReview.review(cfg,c,d,fields).decision==Screening.Decision.REJECT);
        cfg.detailExclusionsEnabled=false;
        for (int i=0;i<4;i++) {
            String[] bad=fields.clone();
            bad[i]="other";
            check(ShixisengReview.review(cfg,c,d,bad).decision==Screening.Decision.UNKNOWN);
        }
    }
    static void image(String path,State expected) throws Exception {
        int[] pixels=ImageIO.read(new File(path+".png")).getRGB(2089,105,79,116,null,0,79);
        check(ShixisengReview.heart(pixels)==expected);
        pixels[0]^=1;
        check(ShixisengReview.heart(pixels)==State.UNKNOWN);
    }
    public static void main(String[] args) throws Exception {
        for (State initial:State.values()) for (State pre:State.values()) for (State post:State.values()) {
            ShixisengReview r=new ShixisengReview("a");
            check(r.offer("a",initial)==(initial==State.EMPTY));
            check(r.confirm("a")== (initial==State.EMPTY));
            boolean click=initial==State.EMPTY && pre==State.EMPTY;
            check((r.observe("a",pre)==Action.CLICK_ONCE)==click);
            Action result=r.observe("a",post);
            check(result!=Action.CLICK_ONCE);
            check((result==Action.SUCCESS)==(click && post==State.FILLED));
            check(r.observe("a",State.EMPTY)==Action.STOP);
        }
        for (int i=0;i<4;i++) {
            ShixisengReview r=new ShixisengReview("a");
            r.offer(i==0?"b":"a",State.EMPTY);
            if (i!=1) r.confirm(i==2?"b":"a");
            check(r.observe(i==3?"b":"a",State.EMPTY)==Action.STOP);
        }
        if (args.length>0) {
            String a=args[0]+"/favorite-check",b=args[0]+"/multi-state";
            sample(a,"candidate-list","candidate-before");
            sample(b,"recommend-list","candidate-b");
            for (String name:new String[]{"candidate-before","candidate-restored"}) image(a+"/"+name,State.EMPTY);
            for (String name:new String[]{"candidate-after","existing-detail","favorite-detail"}) image(a+"/"+name,State.FILLED);
            image(b+"/candidate-b",State.EMPTY);
            image(b+"/favorite-b",State.FILLED);
            image(b+"/favorite-b-rotation",State.UNKNOWN);
        }
        int[] row=new int[400*60];
        check(ShixisengReview.expandX(row,400)==-1);
        for(int y=22;y<35;y++) for(int x=100;x<245;x++) row[y*400+x]=0xff2288ff;
        check(ShixisengReview.expandX(row,400)==172);
        row[399]=0xff2288ff;
        check(ShixisengReview.expandX(row,400)==-1);
        if(args.length>1) {
            String dir=args[1];
            ShixisengParser.Job shortJob=ShixisengParser.detail(snapshot(xml(dir+"/mi.xml").getDocumentElement()));
            ShixisengParser.Job full=ShixisengParser.detail(snapshot(xml(dir+"/miFull.xml").getDocumentElement()));
            check(shortJob.description.endsWith("...查看全部") && full.description.startsWith(
                shortJob.description.substring(0,shortJob.description.length()-7)));
            check(full.description.contains("GitHub") && !shortJob.description.contains("GitHub"));
            int[] real=ImageIO.read(new File(dir+"/miStart.png")).getRGB(39,2151,2322,60,null,0,2322);
            check(ShixisengReview.expandX(real,2322)>0);
            image(dir+"/miNext",State.FILLED);
        }
        if (args.length>2) {
            String dir=args[2];
            ShixisengParser.Snapshot top=snapshot(xml(dir+"/top.xml").getDocumentElement());
            ShixisengParser.Snapshot down=snapshot(xml(dir+"/down.xml").getDocumentElement());
            ShixisengParser.Snapshot back=snapshot(xml(dir+"/backtop.xml").getDocumentElement());
            check(top.unique("tv_light_spot_title").isEmpty());
            check(down.unique("tv_position").isEmpty());
            check("职位亮点".equals(down.unique("tv_light_spot_title")));
            String body=top.unique("tv_position_detail");
            check(body.length()>1300 && body.equals(down.unique("tv_position_detail")));
            check(body.equals(back.unique("tv_position_detail")));
            check(top.unique("tv_position").equals(back.unique("tv_position")));
            check(top.unique("tv_company").equals(back.unique("tv_company")));
            Screening.Config config=Defaults.create();
            config.detailExclusionsEnabled=true;
            config.detailExclusions.clear();
            config.detailExclusions.add(body.substring(body.length()-8));
            check(Screening.detail(config,body).decision==Screening.Decision.REJECT);
            image(dir+"/retry2",State.EMPTY);
            image(dir+"/retry3",State.FILLED);
        }
        System.out.println("ShixisengReviewTest passed");
    }
}
