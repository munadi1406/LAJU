package id.munadi.laju;
import java.util.*;
class Catalog {
 static final String[] labels={"Semua jenis","Video","Audio","Dokumen","Arsip","Gambar","Aplikasi","Lainnya"};
 static int category(String name){
  String s=name.toLowerCase(Locale.ROOT);
  if(s.matches(".*\\.(ts|mp4|mkv|webm|mov|avi|m4v|3gp)"))return 1;
  if(s.matches(".*\\.(mp3|m4a|flac|wav|ogg|aac)"))return 2;
  if(s.matches(".*\\.(pdf|txt|epub|docx?|xlsx?|pptx?|csv|odt)"))return 3;
  if(s.matches(".*\\.(zip|7z|rar|tar|gz|xz|iso)"))return 4;
  if(s.matches(".*\\.(png|webp|gif|jpe?g|heic|svg|avif)"))return 5;
  if(s.matches(".*\\.(apk|apks|xapk|aab)"))return 6;
  return 7;
 }
 static boolean match(String name,String host,int type,String query){
  return (type==0||category(name)==type)&&(name+" "+host).toLowerCase(Locale.ROOT).contains(query.trim().toLowerCase(Locale.ROOT));
 }
}
