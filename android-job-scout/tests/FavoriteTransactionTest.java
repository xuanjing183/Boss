import com.example.jobscout.FavoriteColor.State;
import com.example.jobscout.FavoriteTransaction;
import com.example.jobscout.FavoriteTransaction.Action;
public class FavoriteTransactionTest {
    static void eq(Action a, Action b) { if (a != b) throw new AssertionError(a + " != " + b); }
    public static void main(String[] args) {
        FavoriteTransaction t = new FavoriteTransaction("job-a");
        eq(Action.CLICK_ONCE,t.observe("job-a",State.EMPTY));
        eq(Action.WAIT,t.observe("job-a",State.EMPTY));
        eq(Action.SUCCESS,t.observe("job-a",State.FILLED));
        eq(Action.STOP,t.observe("job-a",State.EMPTY));
        t = new FavoriteTransaction("job-a"); eq(Action.ALREADY_FAVORITED,t.observe("job-a",State.FILLED));
        t = new FavoriteTransaction("job-a"); eq(Action.STOP,t.observe("job-b",State.EMPTY));
        t = new FavoriteTransaction("job-a"); eq(Action.STOP,t.observe("job-a",State.UNKNOWN));
        t = new FavoriteTransaction(""); eq(Action.STOP,t.observe("",State.EMPTY));
        t = new FavoriteTransaction("job-a"); eq(Action.CLICK_ONCE,t.observe("job-a",State.EMPTY)); eq(Action.STOP,t.timeout()); eq(Action.STOP,t.observe("job-a",State.FILLED));
        System.out.println("FavoriteTransactionTest: 11 passed");
    }
}
