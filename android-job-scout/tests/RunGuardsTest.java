import com.example.jobscout.*;
public class RunGuardsTest {
    static void eq(Object a,Object b) { if(!a.equals(b)) throw new AssertionError(a+" != "+b); }
    public static void main(String[] args) {
        eq(RunGuards.Choice.SKIP_SEEN,RunGuards.choose(true,1,Screening.Decision.PASS));
        eq(RunGuards.Choice.AMBIGUOUS,RunGuards.choose(false,2,Screening.Decision.PASS));
        eq(RunGuards.Choice.AMBIGUOUS,RunGuards.choose(false,0,Screening.Decision.PASS));
        eq(RunGuards.Choice.SKIP_FILTER,RunGuards.choose(false,1,Screening.Decision.REJECT));
        eq(RunGuards.Choice.SKIP_FILTER,RunGuards.choose(false,1,Screening.Decision.UNKNOWN));
        eq(RunGuards.Choice.OPEN,RunGuards.choose(false,1,Screening.Decision.PASS));
        eq(1,RunGuards.unchanged("a","a",0)); eq(2,RunGuards.unchanged("a","a",1)); eq(0,RunGuards.unchanged("a","b",1));
        System.out.println("RunGuardsTest: 9 passed");
    }
}
