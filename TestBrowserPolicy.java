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
  // Tap-triggered script navigation is not evidence of a genuine link click.
  String current="https://news.example.org/article",ad="https://ads.example.net/promo",unknown="https://other.example.net/next";
  BrowserPolicy.Decision A=BrowserPolicy.Decision.ALLOW,B=BrowserPolicy.Decision.BLOCK,Q=BrowserPolicy.Decision.ASK;
  ok(BrowserPolicy.navigation(current,ad,true,true,true,false,false,false,true)==B);
  ok(BrowserPolicy.navigation(current,ad,true,false,true,false,false,false,true)==B);
  ok(BrowserPolicy.navigation(current,ad,true,true,true,false,true,false,true)==B);
  ok(BrowserPolicy.navigation(current,ad,true,true,false,true,false,false,true)==A);
  ok(BrowserPolicy.navigation(current,ad,true,true,false,true,false,true,true)==B);
  ok(BrowserPolicy.navigation(current,unknown,true,true,true,false,false,false,false)==Q);
  ok(BrowserPolicy.navigation(current,unknown,true,true,false,false,false,false,false)==B);
  ok(BrowserPolicy.navigation(current,unknown,true,true,false,false,false,true,false)==Q);
  ok(BrowserPolicy.navigation(current,unknown,true,true,true,false,true,false,false)==Q);
  ok(BrowserPolicy.navigation(current,unknown,true,true,false,false,true,false,false)==B);
  ok(BrowserPolicy.navigation(current,unknown,true,false,true,false,true,false,false)==A);
  ok(BrowserPolicy.navigation(current,unknown,true,false,false,false,false,false,false)==A);
  ok(BrowserPolicy.navigation(current,unknown,false,true,false,false,true,false,true)==A);
  ok(BrowserPolicy.navigation(current,"https://news.example.org/download",true,true,true,false,false,false,false)==A);
  ok(BrowserPolicy.navigation(current,"https://news.example.org/redirect",true,true,false,false,false,true,false)==A);
  ok(BrowserPolicy.navigation("https://example.org","https://www.example.org",true,true,false,false,false,true,false)==A);
  ok(BrowserPolicy.navigation("https://example.org","https://evil-example.org",true,true,false,false,false,false,false)==B);
  ok(BrowserPolicy.navigation(current,"https://news.example.org/popup",true,true,true,false,true,false,false)==Q);
  ok(BrowserPolicy.navigation(current,"https://news.example.org/popup",true,true,false,false,true,false,false)==B);
  ok(BrowserPolicy.navigation("",unknown,true,true,false,false,false,false,false)==A);
  ok(BrowserPolicy.navigation(current,"http://other.example.net",false,false,true,true,false,false,false)==B);
  ok(BrowserPolicy.canHistoryBack(true,false,1));
  ok(BrowserPolicy.canHistoryBack(true,true,-1));
  ok(!BrowserPolicy.canHistoryBack(false,true,4));
  ok(!BrowserPolicy.canHistoryBack(true,false,0));
  ok(BrowserPolicy.canHistoryForward(true,false,0,2));
  ok(!BrowserPolicy.canHistoryForward(true,false,1,2));
  ok(BrowserPolicy.back(false,true,true,true)==BrowserPolicy.BackAction.HISTORY);
  ok(BrowserPolicy.back(false,true,false,true)==BrowserPolicy.BackAction.EXIT_BROWSER);
  ok(BrowserPolicy.back(false,true,false,false)==BrowserPolicy.BackAction.NONE);
  ok(BrowserPolicy.back(true,true,false,true)==BrowserPolicy.BackAction.RESTORE_PAGE);
  ok(BrowserPolicy.back(true,false,false,true)==BrowserPolicy.BackAction.EXIT_BROWSER);
  System.out.println("BrowserPolicy: "+count+" checks passed");
 }
}
