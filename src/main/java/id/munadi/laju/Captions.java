package id.munadi.laju;
import java.io.*;
import java.util.*;
import java.util.regex.*;
final class Captions{
 static class Cue{long start,end;String text;Cue(long a,long b,String s){start=a;end=b;text=s;}}
 static long time(String s){
  String[] a=s.trim().replace(',','.').split(":");
  if(a.length<2||a.length>3)throw new IllegalArgumentException();
  double seconds=0;for(String v:a)seconds=seconds*60+Double.parseDouble(v);
  return Math.round(seconds*1000);
 }
 static List<Cue> read(InputStream in)throws IOException{
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();byte[] buf=new byte[8192];
  for(int n;(n=in.read(buf))!=-1;){if(bytes.size()+n>3000000)throw new IOException();bytes.write(buf,0,n);}
  String[] lines=bytes.toString("UTF-8").replace("\r","").split("\n");
  ArrayList<Cue> result=new ArrayList<>();
  for(int i=0;i<lines.length&&result.size()<30000;i++)try{
   String line=lines[i].trim();long start,end;String text;
   if(line.startsWith("Dialogue:")){
    String[] fields=line.split(",",10);start=time(fields[1]);end=time(fields[2]);text=fields[9].replace("\\N","\n").replaceAll("\\{[^}]*\\}","");
   }else if(line.contains("-->")){
    String[] range=line.split("-->");start=time(range[0]);end=time(range[1].trim().split("\\s+")[0]);StringBuilder out=new StringBuilder();
    while(i+1<lines.length&&!lines[i+1].trim().isEmpty()){i++;if(out.length()<4096)out.append(lines[i]).append('\n');}
    text=out.toString().replaceAll("<[^>]*>","").trim();
   }else continue;
   if(end>start&&!text.isEmpty())result.add(new Cue(start,end,text.substring(0,Math.min(4096,text.length()))));
  }catch(RuntimeException ignored){}
  if(result.isEmpty())throw new IOException("Subtitle tidak terbaca");
  result.sort(Comparator.comparingLong(c->c.start));return result;
 }
 static String at(List<Cue> list,long position){
  int lo=0,hi=list.size();while(lo<hi){int mid=(lo+hi)/2;if(list.get(mid).start<=position)lo=mid+1;else hi=mid;}
  if(lo==0)return "";Cue c=list.get(lo-1);return position<c.end?c.text:"";
 }
}
