package id.munadi.laju;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import com.sun.net.httpserver.*;
import java.net.*;
class Check implements Transfer.Observer{
 long n;String tag="";boolean run=true;
 public boolean running(){return run;}
 public void progress(long x,long t,String s){n=x;tag=s;if(x>0&&x<t/2)run=false;}
 static boolean ranged;
 public static void main(String[] args)throws Exception{
  byte[] data=new byte[1500000];new Random(5).nextBytes(data);
  HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
  server.createContext("/",e->{
   String range=e.getRequestHeaders().getFirst("Range");
   int start=range==null||e.getRequestURI().getPath().equals("/ignore")?0:Integer.parseInt(range.substring(6,range.length()-1));
   e.getResponseHeaders().set("ETag","\"test\"");
   if(start>0){ranged=true;e.getResponseHeaders().set("Content-Range","bytes "+start+"-"+(data.length-1)+"/"+data.length);}
   e.sendResponseHeaders(start>0?206:200,data.length-start);
   try(OutputStream out=e.getResponseBody()){out.write(data,start,data.length-start);}
  });server.start();
  try{
   for(String path:new String[]{"resume","ignore"}){
    String url="http://127.0.0.1:"+server.getAddress().getPort()+"/"+path;
    File f=File.createTempFile("laju","tmp");Check c=new Check();
    ranged=false;Transfer.fetch(url,f,"",c);
    if(f.length()==0||f.length()>=data.length)throw new Error();
    Transfer.fetch(url,f,c.tag,new Transfer.Observer(){
     public boolean running(){return true;}
     public void progress(long n,long t,String s){}
    });
    if(!Arrays.equals(data,Files.readAllBytes(f.toPath()))||ranged!=path.equals("resume"))throw new Error();
    f.delete();System.out.println(path+" OK");
   }
  }finally{server.stop(0);}
 }
}
