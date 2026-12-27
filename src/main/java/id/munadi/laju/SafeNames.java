package id.munadi.laju;
final class SafeNames {
 static String limit(String name,int max){
  if(name.length()<=max)return name;
  int dot=name.lastIndexOf('.');
  if(dot>0&&name.length()-dot<=16&&name.length()-dot<max)return prefix(name,max-(name.length()-dot))+name.substring(dot);
  return prefix(name,max);
 }
 private static String prefix(String s,int length){
  if(length>0&&length<s.length()&&Character.isHighSurrogate(s.charAt(length-1)))length--;
  return s.substring(0,length);
 }
}
