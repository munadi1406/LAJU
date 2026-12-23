package id.munadi.laju;
public class TestSavings {
 public static void main(String[] args){
  long[] end={350,1000,1250,9999,1};
  String[] expected={"Hemat 65,0%","Ukuran tetap (0%)","Lebih besar 25,0%","Hemat <0,1%","Hemat >99,9%"};
  for(int i=0;i<end.length;i++){
   String result=Savings.report(i<3?1000:10000,end[i]);System.out.println(result);
   if(!result.equals(expected[i]))throw new AssertionError(result);
  }
 }
}
