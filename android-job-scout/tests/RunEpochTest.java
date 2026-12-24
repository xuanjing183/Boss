import com.example.jobscout.RunEpoch;

public class RunEpochTest {
    static void check(boolean b) { if(!b) throw new AssertionError(); }
    static final class Session {
        int token=1, results=0, pauses=0, clicks=0; String state="RUNNING", platform="boss";
        void callback(int captured, String action) {
            if (!RunEpoch.allows(captured,token,state,platform)) return;
            if(action.equals("result")) results++;
            if(action.equals("pause")) pauses++;
            if(action.equals("click")) clicks++;
        }
    }
    public static void main(String[] args) {
        Session s=new Session(); int old=s.token;
        s.state="PAUSED"; s.callback(old,"click"); s.callback(old,"pause");
        s.token++; s.state="RUNNING"; s.callback(old,"result"); s.callback(old,"pause"); s.callback(old,"click");
        check(s.results==0 && s.pauses==0 && s.clicks==0);
        int current=s.token; s.callback(current,"result"); check(s.results==1);
        s.platform="zhaopin"; s.callback(current,"click"); s.callback(current,"pause"); check(s.clicks==0 && s.pauses==0);
        s.platform="boss"; s.state="STOPPED"; s.callback(current,"click"); check(s.clicks==0);
        System.out.println("RunEpochTest passed");
    }
}
