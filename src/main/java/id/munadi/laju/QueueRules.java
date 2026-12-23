package id.munadi.laju;
import java.util.*;
class QueueRules {
 static int slots(int max,int active){return Math.max(0,Math.min(3,Math.max(1,max))-active);}
 static List<String> parse(String text,Set<String> existing){
  Set<String> result=new LinkedHashSet<>();
  for(String line:text.trim().split("\\s+")){
   if(Smart.valid(line)&&!existing.contains(line))result.add(line);
   if(result.size()==30)break;
  }
  return new ArrayList<>(result);
 }
}
