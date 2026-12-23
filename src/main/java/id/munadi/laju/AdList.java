package id.munadi.laju;
import java.util.*;
import java.io.*;
import java.net.*;
class AdList{
 static volatile Set<String> domains=Collections.emptySet();
 static boolean block(String host){
  if(host==null)return false;
  String s=host.toLowerCase(Locale.ROOT);
  while(s.contains(".")){
   if(domains.contains(s))return true;
   s=s.substring(s.indexOf('.')+1);
  }
  return false;
 }
 static Set<String> parse(InputStream in)throws IOException{
  Set<String> rules=new HashSet<>();
  try(BufferedReader r=new BufferedReader(new InputStreamReader(in,"UTF-8"))){
   String line;int bytes=0;
   while((line=r.readLine())!=null){
    bytes+=line.length()+1;if(bytes>2000000)throw new IOException();
    String[] p=line.trim().split("\\s+");
    if(p.length>=2&&(p[0].equals("127.0.0.1")||p[0].equals("0.0.0.0"))&&p[1].matches("[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}"))rules.add(p[1].toLowerCase(Locale.ROOT));
   }
  }
  return rules;
 }
 static synchronized void refresh(File dir,boolean force)throws IOException{
  File file=new File(dir,"adaway-hosts");
  if(file.exists()){
   Set<String> cached=parse(new FileInputStream(file));if(cached.size()>=500)domains=cached;
   if(!force&&System.currentTimeMillis()-file.lastModified()<86400000L)return;
  }
  HttpURLConnection h=Fast.open("https://adaway.org/hosts.txt");
  File tmp=File.createTempFile("hosts","tmp",dir);
  try{
   if(h.getResponseCode()!=200)throw new IOException();
   try(InputStream in=h.getInputStream();OutputStream out=new FileOutputStream(tmp)){
    byte[] buf=new byte[8192];int n,total=0;
    while((n=in.read(buf))!=-1){total+=n;if(total>2000000)throw new IOException();out.write(buf,0,n);}
   }
   Set<String> rules=parse(new FileInputStream(tmp));
   if(rules.size()<500||!tmp.renameTo(file))throw new IOException();
   domains=rules;
  }finally{tmp.delete();h.disconnect();}
 }
}
