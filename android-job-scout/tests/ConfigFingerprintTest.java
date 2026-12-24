import com.example.jobscout.*;
public class ConfigFingerprintTest {
    public static void main(String[] args) {
        Screening.Config a=Defaults.create(), b=Defaults.create();
        if(!ConfigFingerprint.key(a).equals(ConfigFingerprint.key(b))) throw new AssertionError("equal profiles differ");
        b.minSalary++; if(ConfigFingerprint.key(a).equals(ConfigFingerprint.key(b))) throw new AssertionError("numeric change missed");
        b=Defaults.create(); b.bonusEnabled=false; if(ConfigFingerprint.key(a).equals(ConfigFingerprint.key(b))) throw new AssertionError("toggle change missed");
        b=Defaults.create(); b.directions.add("custom"); if(ConfigFingerprint.key(a).equals(ConfigFingerprint.key(b))) throw new AssertionError("word change missed");
        System.out.println("ConfigFingerprintTest: 4 passed");
    }
}
