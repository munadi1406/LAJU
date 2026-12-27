package id.munadi.laju;

import java.net.URI;

/** DNS selection is runtime-wide, not a certificate or content-blocking override. */
final class DnsPolicy {
 enum Mode {
  AUTO("auto","Otomatis","Gecko memilih DNS aman jika jaringan mendukung.",""),
  SYSTEM("system","DNS sistem","Gunakan resolver Android dan pengaturan Private DNS perangkat.",""),
  CLOUDFLARE("cloudflare","Cloudflare","DNS-over-HTTPS","https://cloudflare-dns.com/dns-query"),
  GOOGLE("google","Google Public DNS","DNS-over-HTTPS","https://dns.google/dns-query"),
  QUAD9("quad9","Quad9","DNS-over-HTTPS • filter domain berbahaya","https://dns.quad9.net/dns-query"),
  ADGUARD("adguard","AdGuard DNS","DNS-over-HTTPS • filter iklan dan tracker","https://dns.adguard-dns.com/dns-query"),
  CUSTOM("custom","Penyedia kustom","Masukkan URL DNS-over-HTTPS sendiri.","");
  final String id,label,description,endpoint;
  Mode(String id,String label,String description,String endpoint){
   this.id=id;this.label=label;this.description=description;this.endpoint=endpoint;
  }
 }
 static Mode read(String id,String custom){
  for(Mode m:Mode.values())if(m.id.equals(id))return m==Mode.CUSTOM&&!validCustom(custom)?Mode.AUTO:m;
  return Mode.AUTO;
 }
 static String endpoint(Mode mode,String custom){
  if(mode==Mode.CUSTOM){if(!validCustom(custom))throw new IllegalArgumentException("Invalid DoH URI");return custom.trim();}
  return mode.endpoint;
 }
 static boolean validCustom(String text){
  if(text==null||text.length()>2048)return false;
  try{
   URI u=new URI(text.trim());
   return "https".equalsIgnoreCase(u.getScheme())&&u.getHost()!=null&&!u.getHost().isEmpty()
     &&u.getRawUserInfo()==null&&u.getRawQuery()==null&&u.getRawFragment()==null
     &&(u.getPort()==-1||u.getPort()>0&&u.getPort()<=65535)
     &&u.getRawPath()!=null&&!u.getRawPath().isEmpty();
  }catch(Exception e){return false;}
 }
}
