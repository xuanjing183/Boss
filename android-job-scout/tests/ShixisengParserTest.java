import com.example.jobscout.*;
import java.util.*;
import javax.xml.parsers.*;
import org.w3c.dom.*;
import java.io.File;

public class ShixisengParserTest {
    static final String PKG="com.shixiseng.activity", P=PKG+":id/";
    static void check(boolean b) { if (!b) throw new AssertionError(); }
    static ShixisengParser.Field f(String id,String text) { return new ShixisengParser.Field(P+id,text,true); }
    static ShixisengParser.Snapshot snap(String pkg, ShixisengParser.Field... f) { return new ShixisengParser.Snapshot(pkg,Arrays.asList(f)); }
    static void collect(Node n,List<ShixisengParser.Field> out) {
        if(n instanceof Element) { Element e=(Element)n; out.add(new ShixisengParser.Field(e.getAttribute("resource-id"),e.getAttribute("text"),true)); }
        for(Node c=n.getFirstChild();c!=null;c=c.getNextSibling()) collect(c,out);
    }
    static Document xml(String path) throws Exception {
        DocumentBuilderFactory f=DocumentBuilderFactory.newInstance(); f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
        return f.newDocumentBuilder().parse(new File(path));
    }
    static ShixisengParser.Snapshot snapshot(Node n) { List<ShixisengParser.Field> f=new ArrayList<>(); collect(n,f); return new ShixisengParser.Snapshot(PKG,f); }
    public static void main(String[] args) throws Exception {
        ShixisengParser.Snapshot card=snap(PKG,f("tv_job_name","岗位"),f("tv_company","公司"),f("tv_salary","300/天"),f("actv_desc","5天/周 5个月"));
        ShixisengParser.Job c=ShixisengParser.card(card);
        check(c!=null && c.salary.equals("300/天") && c.identity()==ShixisengParser.Certainty.UNKNOWN && c.favorite()==FavoriteColor.State.UNKNOWN);
        check(ShixisengParser.page(card)==ShixisengParser.Page.LIST);
        check(ShixisengParser.card(snap(PKG,f("tv_job_name","A"),f("tv_job_name","B")))==null);
        check(ShixisengParser.card(snap("wrong",f("tv_job_name","A")))==null);
        check(ShixisengParser.page(snap(PKG,f("tv_job_name","A"),f("tv_position","B"),f("i_position_desc_container","")))==ShixisengParser.Page.UNKNOWN);
        ShixisengParser.Snapshot detail=snap(PKG,f("tv_position","岗位"),f("i_position_desc_container",""),f("tv_company","公司"),f("tv_salary",""),f("tv_position_detail","描述"));
        ShixisengParser.Job d=ShixisengParser.detail(detail);
        check(d!=null && d.salary.isEmpty() && d.description.equals("描述") && d.favorite()==FavoriteColor.State.UNKNOWN);
        check(ShixisengParser.detail(snap(PKG,f("tv_position","岗位")))==null);
        check(ShixisengParser.card(snap(PKG,f("tv_job_name","A"),f("tv_salary","1"),f("tv_salary","2"))).salary.isEmpty());
        if(args.length==2) {
            Document list=xml(args[0]); NodeList nodes=list.getElementsByTagName("node"); Node title=null;
            for(int i=0;i<nodes.getLength();i++) if((P+"tv_job_name").equals(((Element)nodes.item(i)).getAttribute("resource-id"))) {title=nodes.item(i); break;}
            check(title!=null); c=ShixisengParser.card(snapshot(title.getParentNode()));
            check(c!=null && c.title.contains("A167092") && c.company.equals("NIO蔚来") && c.salary.equals("300/天"));
            d=ShixisengParser.detail(snapshot(xml(args[1]).getDocumentElement()));
            check(d!=null && d.title.equals(c.title) && d.company.equals(c.company) && d.salary.isEmpty() && !d.description.isEmpty() && d.favorite()==FavoriteColor.State.UNKNOWN);
            System.out.println("Saved XML sample verified");
        }
        System.out.println("ShixisengParserTest passed");
    }
}
