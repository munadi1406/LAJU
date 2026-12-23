package id.munadi.laju;
import java.net.*;
import java.util.*;
final class Navigator {
 static String parse(String value){
  String s=value.trim();if(s.isEmpty())return null;
  boolean scheme=s.contains("://");
  if(!scheme&&(!s.matches("[^\\s/]+[.][^\\s/]+(/\\S*)?")||s.matches(".*\\s.*"))){
   if(s.matches("(?i)^[a-z][a-z0-9+.-]*:.*"))return null;
   try{return "https://www.google.com/search?q="+URLEncoder.encode(s,"UTF-8");}catch(Exception e){return null;}
  }
  try{
   URI uri=new URI(scheme?s:"https://"+s);
   if(!"https".equalsIgnoreCase(uri.getScheme())||uri.getUserInfo()!=null||uri.getHost()==null)return null;
   return "https://"+uri.toASCIIString().substring(8);
  }catch(Exception e){return null;}
 }
}
