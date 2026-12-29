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
  eq("https://www.youtube.com/watch?v=abcdefghijk",BrowserWorkspace.bookmark("https://www.youtube.com/watch?token=private&v=abcdefghijk&ref=x#form"));
  eq("https://example.com/watch",BrowserWorkspace.bookmark("https://example.com/watch?v=abcdefghijk"));
  eq("",BrowserWorkspace.bookmark("http://example.com/"));
  if(BrowserWorkspace.swipe(-60,5,42)!=1||BrowserWorkspace.swipe(50,44,42)!=0||BrowserWorkspace.swipe(50,0,42)!=-1||BrowserWorkspace.swipe(15,0,42)!=0)throw new AssertionError();
  BrowserWorkspace.Trail<String> trail=new BrowserWorkspace.Trail<>();
  trail.visit("A","C");trail.visit("C","B");eq("C",trail.previous());eq("C",trail.pop());eq("A",trail.pop());
  if(trail.previous()!=null)throw new AssertionError("back loop");
  trail.visit("B","C");trail.visit("C","A");trail.visit("A","B");trail.forget("A");eq("C",trail.pop());
  trail.restore("B");trail.restore("B");eq("B",trail.pop());if(trail.pop()!=null)throw new AssertionError("duplicate tab");
  System.out.println("Browser workspace rules PASS");
 }
 static void eq(String a,String b){if(!a.equals(b))throw new AssertionError(a+" != "+b);}
}
