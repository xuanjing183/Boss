import com.example.jobscout.EdgeGuard;
import java.util.Arrays;
public class EdgeGuardTest {
    public static void main(String[] args) {
        EdgeGuard.Anchor edge=new EdgeGuard.Anchor("全栈开发实习生", "上海酉术量子科技", "150-250元/天");
        EdgeGuard.Anchor sameTitle=new EdgeGuard.Anchor("全栈开发实习生", "深至科技", "400-600元/天");
        if(!EdgeGuard.uniquelyCovered(edge,Arrays.asList(sameTitle,edge))) throw new AssertionError("same title different companies");
        if(EdgeGuard.uniquelyCovered(edge,Arrays.asList(sameTitle))) throw new AssertionError("missing anchor");
        if(EdgeGuard.uniquelyCovered(edge,Arrays.asList(edge,edge))) throw new AssertionError("duplicate anchor");
        if(!EdgeGuard.uniquelyCovered(new EdgeGuard.Anchor("全栈开发实习生", "上海酉术量子科技", ""),Arrays.asList(sameTitle,edge))) throw new AssertionError("partial edge");
        if(EdgeGuard.uniquelyCovered(new EdgeGuard.Anchor("全栈开发实习生", "", ""),Arrays.asList(sameTitle,edge))) throw new AssertionError("ambiguous partial edge");
        if(EdgeGuard.uniquelyCovered(new EdgeGuard.Anchor("", "", ""),Arrays.asList(edge))) throw new AssertionError("empty");
        System.out.println("EdgeGuardTest: 6 passed");
    }
}
