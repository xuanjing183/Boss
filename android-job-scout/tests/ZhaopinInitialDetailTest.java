import com.example.jobscout.*;
import java.io.File;
import java.util.*;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;
import static com.example.jobscout.ZhaopinIdentity.InitialDetail.Verdict.*;

public class ZhaopinInitialDetailTest extends ZhaopinAgencyTest {
    static ZhaopinPage.Node read(Element e) {
        List<ZhaopinPage.Node> children=new ArrayList<>();
        for(Node child=e.getFirstChild(); child!=null; child=child.getNextSibling())
            if(child instanceof Element) children.add(read((Element)child));
        return new ZhaopinPage.Node(e.getAttribute("resource-id"),e.getAttribute("text"),
                Boolean.parseBoolean(e.getAttribute("clickable")),children);
    }
    public static void main(String[] args) {
        ZhaopinPage.Detail d=detail(MASKED,PAY,"职责...展开");
        if(args.length>0) {
            try {
                DocumentBuilderFactory f=DocumentBuilderFactory.newInstance();
                f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
                Element root=f.newDocumentBuilder().parse(new File(args[0])).getDocumentElement();
                d=ZhaopinAdapter.read(ZhaopinPage.PACKAGE,read(root)).detail;
                check(d!=null && d.title.endsWith("\uFFFC") && MASKED.equals(d.client));
            } catch(Exception e) { throw new AssertionError(e); }
        }
        List<ZhaopinPage.Candidate> cards=Collections.singletonList(card(AGENCY));
        ZhaopinPage.Detail partial=detail("",PAY,d.description);
        check(ZhaopinIdentity.uniqueMatch(cards,partial)==0);
        ZhaopinPage.Detail stale=detail(MASKED,"100-120元/天",d.description);
        ZhaopinIdentity.InitialDetail gate=new ZhaopinIdentity.InitialDetail();
        check(gate.sample(cards,0,stale,0)==WAIT);
        check(gate.sample(cards,0,partial,500)==WAIT);
        check(gate.sample(cards,0,d,1000)==WAIT);
        check(gate.sample(cards,0,d,1500)==READY);
        check(start(AGENCY).detail(1,true,true,d,1)==ZhaopinRun.Action.EXPAND);
        gate=new ZhaopinIdentity.InitialDetail();
        check(gate.sample(cards,0,stale,0)==WAIT);
        check(gate.sample(cards,0,null,1600)==WAIT);
        check(gate.sample(cards,0,stale,2500)==CONFLICT);
        System.out.println("ZhaopinInitialDetailTest passed "+(args.length>0?"device XML":"synthetic"));
    }
}
