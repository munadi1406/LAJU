package id.munadi.laju;
class TestBrowserWorkspace {
 public static void main(String[] args){
  String u="https://example.org/path?token=secret#form";
  eq("",BrowserWorkspace.address(true,u));
  eq(u,BrowserWorkspace.address(false,u));
  eq("",BrowserWorkspace.address(false,"javascript:alert(1)"));
  eq("Tab baru",BrowserWorkspace.title(true,"Example",u));
  eq("example.org",BrowserWorkspace.title(false,"Tab baru",u));
  eq("https://example.org/path",BrowserWorkspace.stored(false,u));
  eq("",BrowserWorkspace.stored(true,u));
  if(!BrowserWorkspace.matches("EXAMPLE","Title",u)||BrowserWorkspace.matches("other","Title",u))throw new AssertionError();
  if(BrowserWorkspace.capture(true,false,false,true,true)||BrowserWorkspace.capture(false,true,false,true,true)||BrowserWorkspace.capture(false,false,false,false,true)||!BrowserWorkspace.capture(false,false,false,true,true))throw new AssertionError();
  eq("E",BrowserWorkspace.monogram("https://www.example.org"));
  System.out.println("Browser workspace rules PASS");
 }
 static void eq(String a,String b){if(!a.equals(b))throw new AssertionError(a+" != "+b);}
}
