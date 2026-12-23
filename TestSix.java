package id.munadi.laju;
import java.util.*;
class TestSix {
 static void check(boolean pass){if(!pass)throw new AssertionError();}
 public static void main(String[] args){
  for(int i=1;i<=3;i++)for(int k=0;k<=5;k++)check(QueueRules.slots(i,k)==Math.max(0,i-k));
  Set<String> existing=Collections.singleton("https://test.example/a");
  String batch="http://test.example/a https://test.example/a https://test.example/b\nhttps://test.example/b bogus";
  check(QueueRules.parse(batch,existing).equals(Collections.singletonList("https://test.example/b")));
  for(int i=0;i<45;i++)batch+=" https://test.example/"+i;
  check(QueueRules.parse(batch,existing).size()==30);
  String[] names={"","video.MP4","sound.flac","notes.PDF","file.7z","img.png","Laju.apk","archive.bin"};
  for(int i=1;i<names.length;i++)check(Catalog.category(names[i])==i);
  check(Catalog.match("ABC.pdf","site.example",3,"abc"));
  check(Catalog.match("ABC.pdf","site.example",0,"SITE"));
  check(!Catalog.match("ABC.pdf","site.example",2,"abc"));
  check(Shield.decide("site.example","site.example",true,true,false,true)==1);
  check(Shield.decide("site.example","site.example",true,true,false,false)==0);
  check(Shield.decide("site.example","news.example",true,false,true,true)==2);
  check(Shield.decide("site.example","news.example",false,false,true,true)==0);
  System.out.println("Queue, bulk import, catalog, page lock and custom domain OK");
 }
}
