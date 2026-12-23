package id.munadi.laju;
public class TestNavigator {
 public static void main(String[] args){
  String[][] tests={{"  contoh.id  ","https://contoh.id"},{"berita hari ini","https://www.google.com/search?q=berita+hari+ini"},{"https://contoh.id/hal?q=abc","https://contoh.id/hal?q=abc"},{"https://user@contoh.id",null},{"http://contoh.id",null},{"javascript:alert(1)",null},{"file:///foo",null},{"",null},{"foto & video","https://www.google.com/search?q=foto+%26+video"}};
  for(String[] t:tests)if(!java.util.Objects.equals(Navigator.parse(t[0]),t[1]))throw new AssertionError(t[0]);
  System.out.println("Navigator 9 OK");
 }
}
