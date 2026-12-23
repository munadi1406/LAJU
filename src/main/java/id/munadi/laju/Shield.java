package id.munadi.laju;
import java.util.Locale;

final class Shield {
 private static final String[] domains=("doubleclick.net googlesyndication.com googleadservices.com googletagservices.com "+
  "adservice.google.com securepubads.g.doubleclick.net adform.net adnxs.com criteo.com criteo.net rubiconproject.com "+
  "pubmatic.com openx.net taboola.com outbrain.com amazon-adsystem.com adsrvr.org smartadserver.com "+
  "moatads.com adroll.com advertising.com media.net ads.yahoo.com ads.twitter.com ads.linkedin.com "+
  "adnxs-simple.com popads.net popcash.net propellerads.com adsterra.com adsterra.network "+
  "exoclick.com trafficjunky.net adskeeper.com mgid.com revcontent.com ad-delivery.net "+
  "adsystem.com adcolony.com unityads.unity3d.com applovin.com chartboost.com scorecardresearch.com "+
  "ad.doubleclick.net adtech.de bidvertiser.com hilltopads.net onclickads.net onclkds.com "+
  "ad.plus monetag.com adpushup.com 2mdn.net adzerk.net serving-sys.com casalemedia.com "+
  "adsafeprotected.com ads-api.tiktok.com").split(" ");
 static int decide(String host,String target,boolean enabled,boolean strict,boolean denied,boolean changed){
  if(enabled&&denied)return 2;
  int result=navigation(host,target,enabled);
  if(result==0&&strict&&enabled&&changed)return 1;
  return result;
 }
 static int navigation(String from,String to,boolean active){
  if(to==null||to.isEmpty())return 2;
  if(!active||from.isEmpty()||from.equalsIgnoreCase(to))return 0;
  return block(to,false,true)?2:1;
 }
 static boolean block(String host,boolean main,boolean enabled){
  if(!enabled||main||host==null)return false;
  String h=host.toLowerCase(Locale.ROOT);
  if(h.endsWith("."))h=h.substring(0,h.length()-1);
  for(String d:domains)if(h.equals(d)||h.endsWith("."+d))return true;
  return false;
 }
}
