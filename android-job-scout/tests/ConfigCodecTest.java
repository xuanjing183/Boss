import com.example.jobscout.ConfigCodec;
public class ConfigCodecTest {
    static void reject(String s) { try { ConfigCodec.parseKeywords(s); throw new AssertionError("accepted: " + s); } catch (IllegalArgumentException expected) { } }
    public static void main(String[] args) {
        if (ConfigCodec.parseWords(" a\n\n b ").size()!=2) throw new AssertionError();
        if (!ConfigCodec.keywords(ConfigCodec.parseKeywords("2|Java|Spring Boot\n1|Redis")).equals("2|Java|Spring Boot\n1|Redis")) throw new AssertionError();
        reject("0|Java"); reject("abc|Java"); reject("2|"); reject("2|Java|"); reject("Java");
        System.out.println("ConfigCodecTest: 7 passed");
    }
}
