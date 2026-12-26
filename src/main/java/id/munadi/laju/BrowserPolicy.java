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
 static boolean blockTop(String url,boolean protection,boolean userGesture,boolean direct,
                         boolean newWindow,boolean knownAd) {
  if(!https(url))return true;
  if(!protection)return false;
  // Never classify an ordinary user-selected cross-domain link as an ad.
  if(userGesture||direct)return false;
  return newWindow||knownAd;
 }
 static String persistedUrl(String raw) {
  if(!https(raw)||raw.length()>2048) return "";
  // Preserve no query/fragment, login state or form data across process death.
  int q=raw.indexOf('?'), f=raw.indexOf('#');
  return raw.substring(0,Math.min(q<0?raw.length():q,f<0?raw.length():f));
 }
}
