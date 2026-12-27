package id.munadi.laju;

final class TestDnsPolicy {
 static void ok(boolean b){if(!b)throw new AssertionError("DNS policy regression");}
 public static void main(String[] args){
  for(DnsPolicy.Mode mode:DnsPolicy.Mode.values()){
   if(mode==DnsPolicy.Mode.CUSTOM)continue;
   ok(DnsPolicy.read(mode.id,"")==mode);
   String url=DnsPolicy.endpoint(mode,"");
   ok(url.isEmpty()?mode==DnsPolicy.Mode.AUTO||mode==DnsPolicy.Mode.SYSTEM:DnsPolicy.validCustom(url));
  }
  ok(DnsPolicy.read("invalid","")==DnsPolicy.Mode.AUTO);
  ok(DnsPolicy.read("custom","http://example.org/dns-query")==DnsPolicy.Mode.AUTO);
  ok(DnsPolicy.read("custom","https://example.org/dns-query")==DnsPolicy.Mode.CUSTOM);
  ok(DnsPolicy.endpoint(DnsPolicy.Mode.CUSTOM," https://example.org/dns-query ").equals("https://example.org/dns-query"));
  for(String bad:new String[]{"","http://example.org/dns-query","https://","https://example.org","https://u:p@example.org/dns-query","https://example.org/dns-query?x=1","https://example.org/dns-query#frag","https://example.org:70000/dns-query","https://bad host/dns-query","file:///dns-query"})ok(!DnsPolicy.validCustom(bad));
  System.out.println("DNS policy OK");
 }
}
