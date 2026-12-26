package id.munadi.laju;

final class TestBrowserPolicy {
 private static int count;
 static void ok(boolean b){if(!b)throw new AssertionError("Browser policy test "+(count+1));count++;}
 public static void main(String[] args){
  ok(BrowserPolicy.search("kabar hari ini",true).startsWith("https://duckduckgo.com/?q="));
  ok(BrowserPolicy.search("laju",false).startsWith("https://www.google.com/search?q="));
  ok("https://duckduckgo.com/".equals(BrowserPolicy.search("duckduckgo.com/",true)));
  ok(!BrowserPolicy.blockTop("https://duckduckgo.com/?q=laju",true,false,false,false,false));
  ok(!BrowserPolicy.blockTop("https://example.org/login",true,false,false,false,false));
  ok(!BrowserPolicy.blockTop("https://example.org/download",true,true,false,true,false));
  ok(!BrowserPolicy.blockTop("https://example.org/download",true,false,true,false,true));
  ok(BrowserPolicy.blockTop("https://ads.example.org/",true,false,false,false,true));
  ok(BrowserPolicy.blockTop("https://example.org/popup",true,false,false,true,false));
  ok(!BrowserPolicy.blockTop("https://example.org/popup",false,false,false,true,false));
  ok(BrowserPolicy.blockTop("javascript:alert(1)",false,true,true,false,false));
  ok(BrowserPolicy.blockTop("http://example.org",false,true,true,false,false));
  ok(BrowserPolicy.blockTop("https://user:pass@example.org",false,true,true,false,false));
  ok("https://example.org/file".equals(BrowserPolicy.persistedUrl("https://example.org/file?token=private#fragment")));
  ok("https://example.org/file".equals(BrowserPolicy.persistedUrl("https://example.org/file#fragment?token=private")));
  ok(BrowserPolicy.persistedUrl("file:///private").isEmpty());
  ok("example.org".equals(BrowserPolicy.host("https://EXAMPLE.ORG./")));
  ok(BrowserPolicy.initialBlank("about:blank",false,false,true));
  ok(!BrowserPolicy.initialBlank("about:blank",false,true,true));
  ok(!BrowserPolicy.initialBlank("about:blank",true,false,true));
  ok(!BrowserPolicy.initialBlank("about:blank",false,false,false));
  ok("https://example.org/".equals(BrowserPolicy.origin("https://example.org/login?token=x#private")));
  ok("https://example.org:8443/".equals(BrowserPolicy.origin("https://example.org:8443/path")));
  ok(BrowserPolicy.origin("https://user:pass@example.org/").isEmpty());
  System.out.println("BrowserPolicy: "+count+" checks passed");
 }
}
