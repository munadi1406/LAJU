package id.munadi.laju;
class Savings {
 static String report(long before,long after){
  if(before<=0)return "";
  if(before==after)return "Ukuran tetap (0%)";
  double p=100.0*Math.abs(before-after)/before;
  String value=p<0.05?"<0,1%":p>99.95&&p<100?">99,9%":String.format(new java.util.Locale("id","ID"),"%.1f%%",p);
  return (after<before?"Hemat ":"Lebih besar ")+value;
 }
}
