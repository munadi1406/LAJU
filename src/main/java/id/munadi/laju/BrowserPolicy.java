package id.munadi.laju;

import java.net.URI;
import java.util.Locale;

/** Navigation policy shared by the Gecko pilot and regression tests. */
final class BrowserPolicy {
 static boolean https(String raw) {
  try {
   URI u = new URI(raw);
   return "https".equalsIgnoreCase(u.getScheme()) && u.getHost()!=null && u.getUserInfo()==null;
  } catch (Exception e) { return false; }
 }
 static boolean initialBlank(String raw,boolean direct,boolean newWindow,boolean home) {
  return home&&!direct&&!newWindow&&"about:blank".equals(raw);
 }
 static String origin(String raw) {
  if(!https(raw))return "";
  try { URI u=new URI(raw);return new URI("https",null,u.getHost(),u.getPort(),"/",null,null).toString(); }catch(Exception e){return "";}
 }
 static String host(String raw) {
  try { String h=new URI(raw).getHost();return h==null?"":h.toLowerCase(Locale.ROOT).replaceFirst("\\.$",""); }
  catch(Exception e){return "";}
 }
 static String search(String raw, boolean duck) {
  String url=Navigator.parse(raw);
  if(duck && url!=null && url.startsWith("https://www.google.com/search?q=")
      && !raw.trim().startsWith("https://") && !raw.trim().startsWith("www.google.com/"))
   return url.replace("https://www.google.com/search?q=","https://duckduckgo.com/?q=");
  return url;
 }
 enum Decision { ALLOW, BLOCK, ASK }
 static boolean related(String a,String b){
  return !a.isEmpty()&&!b.isEmpty()&&(a.equals(b)||a.endsWith("."+b)||b.endsWith("."+a));
 }
 /** User activation does not prove that a website initiated a desired navigation. */
 static Decision navigation(String source,String url,boolean protection,boolean strict,boolean userGesture,
                            boolean direct,boolean newWindow,boolean redirect,boolean knownAd){
  if(!https(url))return Decision.BLOCK;
  if(!protection)return Decision.ALLOW;
  String from=host(source),to=host(url);
  boolean same=related(from,to);
  if(direct&&!newWindow&&!redirect)return Decision.ALLOW;
  if(knownAd&&(!same||newWindow))return Decision.BLOCK;
  if(newWindow){
   if(!userGesture)return Decision.BLOCK;
   return strict?Decision.ASK:Decision.ALLOW;
  }
  if(from.isEmpty()||same)return Decision.ALLOW;
  if(strict)return userGesture||redirect?Decision.ASK:Decision.BLOCK;
  return Decision.ALLOW;
 }
 static boolean blockTop(String url,boolean protection,boolean userGesture,boolean direct,
                         boolean newWindow,boolean knownAd){
  return navigation("",url,protection,false,userGesture,direct,newWindow,false,knownAd)==Decision.BLOCK;
 }
 enum BackAction { RESTORE_PAGE, HISTORY, EXIT_BROWSER, NONE }
 static boolean canHistoryBack(boolean open,boolean delegate,int index){return open&&(delegate||index>0);}
 static boolean canHistoryForward(boolean open,boolean delegate,int index,int size){return open&&(delegate||(index>=0&&index<size-1));}
 static BackAction back(boolean home,boolean savedPage,boolean hasHistory,boolean system){
  if(home&&savedPage)return BackAction.RESTORE_PAGE;
  if(!home&&hasHistory)return BackAction.HISTORY;
  return system?BackAction.EXIT_BROWSER:BackAction.NONE;
 }
 static String persistedUrl(String raw) {
  if(!https(raw)||raw.length()>2048) return "";
  // Preserve no query/fragment, login state or form data across process death.
  int q=raw.indexOf('?'), f=raw.indexOf('#');
  return raw.substring(0,Math.min(q<0?raw.length():q,f<0?raw.length():f));
 }
}
