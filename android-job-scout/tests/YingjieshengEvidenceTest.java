import com.example.jobscout.*;
import java.io.File;
import java.util.*;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;

/** Optional regression against locally captured, uncommitted UI dumps. */
public class YingjieshengEvidenceTest {
    static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
    static Document read(String path) throws Exception {
        DocumentBuilderFactory f=DocumentBuilderFactory.newInstance();
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
        return f.newDocumentBuilder().parse(new File(path));
    }
    static Element first(Node root, String id) {
        NodeList nodes=((Element)root).getElementsByTagName("node");
        for (int i=0;i<nodes.getLength();i++) {
            Element e=(Element)nodes.item(i);
            if ((YingjieshengPage.PACKAGE+":id/"+id).equals(e.getAttribute("resource-id"))) return e;
        }
        return null;
    }
    static Map<String,List<String>> values(Element root) {
        Map<String,List<String>> result=new HashMap<>();
        NodeList nodes=root.getElementsByTagName("node");
        String prefix=YingjieshengPage.PACKAGE+":id/";
        for (int i=0;i<nodes.getLength();i++) {
            Element e=(Element)nodes.item(i); String id=e.getAttribute("resource-id");
            if (id.startsWith(prefix)) result.computeIfAbsent(id.substring(prefix.length()), k -> new ArrayList<>()).add(e.getAttribute("text"));
        }
        return result;
    }
    public static void main(String[] args) throws Exception {
        check(args.length==2 || args.length==3,"Expected list and detail XML paths");
        Element list=read(args[0]).getDocumentElement(), detail=read(args[1]).getDocumentElement();
        Element title=first(list,"tv_job_name"); check(title!=null,"list title absent");
        Node cell=title;
        while (cell instanceof Element && !(YingjieshengPage.PACKAGE+":id/cell").equals(((Element)cell).getAttribute("resource-id"))) cell=cell.getParentNode();
        check(cell instanceof Element,"card scope absent");
        YingjieshengPage.Candidate c=YingjieshengPage.read(YingjieshengPage.PACKAGE,YingjieshengPage.Kind.LIST_CARD,values((Element)cell));
        YingjieshengPage.Candidate d=YingjieshengPage.read(YingjieshengPage.PACKAGE,YingjieshengPage.Kind.DETAIL,values(detail));
        check(c.hasIdentityFields() && d.hasIdentityFields(),"sample identity fields incomplete");
        check(c.title.equals(d.title) && c.salary.equals(d.salary) && c.recruiter.equals(d.recruiter),"sample fields differ");
        check(!c.company.equals(d.company),"sample company difference not reproduced");
        check(!YingjieshengAdapter.screeningSalary(c.salary).isEmpty(),"sample daily salary not understood");
        check(d.descriptionLooksCollapsed,"sample collapsed description not detected");
        Element favor=first(detail,"iv_favor"); check(favor!=null,"favorite node absent");
        check(favor.getAttribute("text").isEmpty() && favor.getAttribute("content-desc").isEmpty(),"favorite unexpectedly labeled");
        check(d.favorite==YingjieshengPage.Favorite.UNKNOWN,"favorite must remain unknown");
        check(!YingjieshengPage.read(YingjieshengPage.PACKAGE,YingjieshengPage.Kind.LIST_CARD,values(list)).hasIdentityFields(),"unscoped list accepted");
        if(args.length==3) {
            YingjieshengPage.Candidate full=YingjieshengPage.read(YingjieshengPage.PACKAGE,YingjieshengPage.Kind.DETAIL,
                    values(read(args[2]).getDocumentElement()));
            Screening.Config cfg=new Screening.Config();
            cfg.hrStatuses.add("今日活跃");
            cfg.minSalary=170;
            cfg.directions.add("AI");
            cfg.bonusThreshold=4;
            cfg.keywords.add(new Screening.Keyword(4,"杭州住宿支持"));
            YingjieshengRun run=new YingjieshengRun(Arrays.asList(c),0,cfg,1);
            check(run.begin(c.title+" "+String.join(" ",c.tags))==YingjieshengRun.Action.OPEN,run.reason);
            check(run.detail(1,d)==YingjieshengRun.Action.EXPAND,run.reason);
            check(run.detail(1,full)==YingjieshengRun.Action.CHECK,run.reason);
        }
        System.out.println("YingjieshengEvidenceTest passed");
    }
}
