package id.munadi.laju;
import java.io.*;
import java.util.*;
import java.net.*;
import java.util.regex.*;

class Smart {
 String url,name,type,etag="";
 long size=-1;
 boolean multi;
 LinkedHashMap<String,String> choices=new LinkedHashMap<>();
 static boolean valid(String s){
  try{
   URI u=new URI(s);
   return s.startsWith("https://")&&u.getHost()!=null&&u.getRawUserInfo()==null;
  }catch(Exception e){return false;}
 }
 static String decode(String value){
  try{return URLDecoder.decode(value.replace("+","%2B"),"UTF-8");}catch(Exception e){return value;}
 }
 static String filename(URL u,String cd){
  String s=u.getPath();
  if(cd!=null){
   Matcher m=Pattern.compile("(?i)(?:^|;)\\s*filename\\*=UTF-8''([^;]+)").matcher(cd);
   if(m.find())s=m.group(1);
   else{
    m=Pattern.compile("(?i)(?:^|;)\\s*filename=\\s*\"?([^\";]+)").matcher(cd);
    if(m.find())s=m.group(1);
   }
  }
  s=decode(s).replace('\\','/');
  s=s.substring(s.lastIndexOf('/')+1).trim().replaceAll("[\\p{Cntrl}\\p{Cf}]","_");
  return s.isEmpty()?"unduhan":s;
 }
 void links(URL base,String html)throws IOException{
  Matcher tags=Pattern.compile("(?is)<(?:video|source|audio|a)\\b[^>]{1,4096}>").matcher(html);
  Pattern attr=Pattern.compile("(?i)\\s(?:href|src)\\s*=\\s*[\"']([^\"']+)[\"']");
  Pattern quality=Pattern.compile("(?i)(?:label|res|height|data-quality)=[\"']([0-9]{3,4})p?[\"']|\\b(2160|1440|1080|720|480|360|240)p");
  while(tags.find()&&choices.size()<30){
   String tag=tags.group();Matcher a=attr.matcher(tag);if(!a.find())continue;
   URL u;
   try{u=new URL(base,a.group(1).replace("&amp;","&"));}catch(Exception e){continue;}
   if(!valid(u.toString())||!u.getPath().matches("(?i).*\\.(m3u8|mp4|webm|mov|mkv|mp3|m4a|pdf|zip|rar|7z|apk|epub|docx|xlsx|iso|gz)$"))continue;
   Matcher q=quality.matcher(tag);
   String label=q.find()?(q.group(1)==null?q.group(2):q.group(1))+"p • ":"";
   choices.put(u.toString(),label+filename(u,null)+"\n"+u.getHost());
  }
  if(choices.isEmpty())throw new IOException("Tidak ada file langsung. Buka halaman di Browser dan periksa menu File.");
 }
 static Smart inspect(String link)throws IOException{
  for(int i=0;i<=6;i++){
   if(!valid(link))throw new IOException("Perlu tautan HTTPS yang valid");
   URL u=new URL(link);
   if(Streams.playlist(link)){
    Streams x=Streams.read(link);
    Smart result=new Smart();result.url=link;result.type="HLS • "+x.parts.size()+" segmen";
    result.name="video.ts";result.choices.putAll(x.options);return result;
   }
   HttpURLConnection h=Fast.open(link);
   try{
    h.setInstanceFollowRedirects(false);
    h.setRequestProperty("Range","bytes=0-0");
    int c=h.getResponseCode();
    if(c==301||c==302||c==303||c==307||c==308){
     String loc=h.getHeaderField("Location");
     if(loc==null)throw new IOException("Tujuan pengalihan kosong");
     link=new URL(u,loc).toExternalForm();continue;
    }
    if(c!=200&&c!=206)throw Fast.error(c);
    Smart s=new Smart();s.url=link;
    s.type=h.getContentType()==null?"application/octet-stream":h.getContentType().split(";")[0].trim().toLowerCase(Locale.ROOT);
    if(s.type.contains("html")){
     if(c==206){
      h.disconnect();h=Fast.open(link);h.setInstanceFollowRedirects(false);
      if(h.getResponseCode()!=200)throw new IOException("Buka di Browser");
     }
     try(InputStream in=h.getInputStream()){
      byte[] buf=new byte[524288];int k,n=0;
      while(n<buf.length&&(k=in.read(buf,n,buf.length-n))>0)n+=k;
      s.links(u,new String(buf,0,n,"UTF-8"));
     }
     return s;
    }
    if(s.type.contains("mpegurl")||s.type.contains("dash+xml")||u.getPath().matches("(?i).*\\.(m3u8|mpd)$"))
      throw new IOException("Streaming HLS/DASH belum didukung");
    s.name=filename(u,h.getHeaderField("Content-Disposition"));
    if(!s.name.contains(".")){
     if(s.type.equals("application/pdf"))s.name+=".pdf";
     if(s.type.equals("video/mp4"))s.name+=".mp4";
     if(s.type.equals("application/zip"))s.name+=".zip";
    }
    String r=h.getHeaderField("Content-Range"),etag=h.getHeaderField("ETag");
    if(c==200)s.size=h.getContentLengthLong();
    if(c==206&&r!=null&&r.matches("bytes 0-0/[0-9]+")){
     s.size=Long.parseLong(r.substring(10));
     s.etag=etag==null?"":etag;s.multi=s.size>=2L*Fast.BLOCK&&etag!=null&&etag.startsWith("\"");
    }
    return s;
   }finally{h.disconnect();}
  }
  throw new IOException("Terlalu banyak pengalihan");
 }
}
