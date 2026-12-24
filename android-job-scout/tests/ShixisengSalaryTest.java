import com.example.jobscout.ShixisengSalary;
public class ShixisengSalaryTest {
 static void eq(String x,String y) { if(!x.equals(y)) throw new AssertionError(x+" != "+y); }
 public static void main(String[] args) {
  eq("300-300元/天",ShixisengSalary.forScreening("300/天"));
  eq("200-300元/天",ShixisengSalary.forScreening("200-300/天"));
  eq("",ShixisengSalary.forScreening("面议")); eq("",ShixisengSalary.forScreening("300/月"));
  eq("",ShixisengSalary.forScreening("300-200/天")); eq("",ShixisengSalary.forScreening("0/天"));
  eq("",ShixisengSalary.forScreening("300/天起")); eq("",ShixisengSalary.forScreening(null));
  System.out.println("ShixisengSalaryTest passed");
 }
}
