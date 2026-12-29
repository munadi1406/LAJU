package id.munadi.laju;
import java.util.Locale;

/** Pure browser presentation rules. Never store private or token-bearing URLs. */
final class BrowserWorkspace {
 static String address(boolean home,String url){return home||!BrowserPolicy.https(url)?"":url;}
 static String title(boolean home,String title,String url){
  if(home)return "Tab baru";
  String host=BrowserPolicy.host(url);
  String value=clean(title,140);
  return value.isEmpty()||value.equals("Tab baru")?(host.isEmpty()?"Halaman":host):value;
 }
 static String clean(String s,int max){
  if(s==null)return "";
  s=s.replaceAll("[\\p{Cntrl}\\p{Cf}]"," ").trim();
  return s.length()>max?s.substring(0,max):s;
 }
 static boolean matches(String query,String... values){
  String q=clean(query,256).toLowerCase(Locale.ROOT);
  if(q.isEmpty())return true;
  for(String v:values)if(v!=null&&v.toLowerCase(Locale.ROOT).contains(q))return true;
  return false;
 }
 // Most recent first. A back operation consumes its target instead of pushing the current tab again.
 static final class Trail<T>{
  private final java.util.ArrayList<T> entries=new java.util.ArrayList<>();
  void visit(T leaving,T arriving){
   if(leaving==arriving)return;
   entries.remove(arriving);
   if(leaving!=null){entries.remove(leaving);entries.add(0,leaving);}
  }
  void forget(T tab){entries.remove(tab);}
  T previous(){return entries.isEmpty()?null:entries.get(0);}
  T pop(){return entries.isEmpty()?null:entries.remove(0);}
  int rank(T tab){return entries.indexOf(tab);}
  void restore(T tab){if(!entries.contains(tab))entries.add(tab);}
 }
 static int swipe(float dx,float dy,int threshold){return Math.abs(dx)>=threshold&&Math.abs(dx)>Math.abs(dy)*1.5f?(dx<0?1:-1):0;}
 static String bookmark(String raw){
  String base=stored(false,raw);if(base.isEmpty())return "";
  String host=BrowserPolicy.host(raw);
  if((host.equals("youtube.com")||host.equals("www.youtube.com")||host.equals("m.youtube.com"))&&base.equals("https://"+host+"/watch")){
   String q=java.net.URI.create(raw).getRawQuery();
   if(q!=null)for(String part:q.split("&"))if(part.matches("v=[a-zA-Z0-9_-]{11}"))return base+"?"+part;
  }
  return base;
 }
 static String stored(boolean privateMode,String url){return privateMode?"":BrowserPolicy.persistedUrl(url);}
 static boolean capture(boolean privateMode,boolean home,boolean loading,boolean active,boolean visible){
  return !privateMode&&!home&&!loading&&active&&visible;
 }
 static String monogram(String url){String h=BrowserPolicy.host(url);if(h.startsWith("www."))h=h.substring(4);return h.isEmpty()?"•":h.substring(0,1).toUpperCase(Locale.ROOT);}
}
