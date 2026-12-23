package id.munadi.laju;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import android.graphics.*;
import android.graphics.pdf.PdfDocument;
import android.text.*;
import android.text.style.*;
import android.util.Xml;
import org.xmlpull.v1.XmlPullParser;

// Layout in quarter points. OOXML uses twips for page geometry and EMU for pictures.
final class WordPdf {
 static class N extends ArrayList<N>{
  String tag="",text="";
  HashMap<String,String> attrs=new HashMap<>();
  N child(String t){for(N c:this)if(c.tag.equals(t))return c;return EMPTY;}
  N find(String t){if(tag.equals(t))return this;for(N c:this){N r=c.find(t);if(r!=EMPTY)return r;}return EMPTY;}
  String a(String key){return attrs.getOrDefault(key,"");}
  String val(String key){return child(key).a("val");}
  int num(String key,int def){try{return Integer.parseInt(a(key));}catch(Exception e){return def;}}
  int tw(String key,int def){return Math.round(num(key,def*5)/5f);}
 }
 static final N EMPTY=new N();
 ZipFile zip;int nodes,chars;
 Map<String,N> styles=new HashMap<>();
 Map<String,String> rel=new HashMap<>();
 N defaults,section;
 PdfDocument pdf;PdfDocument.Page page;Canvas canvas;
 int width,height,left,right,top,bottom,y,number;
 N read(String path)throws Exception{
  ZipEntry entry=zip.getEntry(path);
  if(entry==null)return EMPTY;
  if(entry.getSize()>8000000)throw new IOException("Bagian DOCX terlalu besar");
  try(InputStream in=zip.getInputStream(entry)){
   XmlPullParser p=Xml.newPullParser();p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES,true);p.setInput(in,null);
   ArrayDeque<N> stack=new ArrayDeque<>();N root=new N();stack.push(root);
   for(int e=p.nextToken();e!=1;e=p.nextToken()){
    if(e==10)throw new IOException("DTD tidak didukung");
    if(e==2){
     if(++nodes>110000||stack.size()>80)throw new IOException("DOCX terlalu rumit");
     N n=new N();n.tag=p.getName();
     for(int i=0;i<p.getAttributeCount();i++)n.attrs.put(p.getAttributeName(i),p.getAttributeValue(i));
     stack.peek().add(n);stack.push(n);
    }else if(e==3)stack.pop();
    else if((e==4||e==5||e==6)&&stack.peek().tag.equals("t")){
     String text=p.getText();if(text==null)continue;
     if((chars+=text.length())>1500000)throw new IOException("Teks terlalu panjang");
     stack.peek().text+=text;
    }
   }return root.get(0);
  }
 }
 static void write(File input,File output)throws Exception{
  try(ZipFile z=new ZipFile(input);MediaTools.Doc doc=new MediaTools.Doc();OutputStream out=new FileOutputStream(output)){
   WordPdf w=new WordPdf();w.zip=z;w.pdf=doc;
   try{w.render();}finally{if(w.page!=null)doc.finishPage(w.page);}
   doc.writeTo(out);
  }
 }
 void render()throws Exception{
  N body=read("word/document.xml").child("body");
  if(body==EMPTY)throw new IOException("DOCX tidak valid");
  N st=read("word/styles.xml");defaults=st.child("docDefaults");
  for(N s:st)if(s.tag.equals("style"))styles.put(s.a("styleId"),s);
  for(N r:read("word/_rels/document.xml.rels"))if(!r.a("TargetMode").equals("External"))rel.put(r.a("Id"),r.a("Target"));
  int start=0;
  for(int i=0;i<body.size();i++){
   N item=body.get(i),sec=item.tag.equals("sectPr")?item:item.child("pPr").child("sectPr");
   if(sec==EMPTY&&i<body.size()-1)continue;
   section=sec;N sz=sec.child("pgSz"),m=sec.child("pgMar");
   width=sz.tw("w",2448);height=sz.tw("h",3168);
   left=m.tw("left",288);right=width-m.tw("right",288);top=m.tw("top",288);bottom=height-m.tw("bottom",288);
   if(width>20000||height>20000||left<0||top<0||right>width||bottom>height||right-left<40||bottom-top<40)throw new IOException("Ukuran halaman tidak didukung");
   next();
   for(int j=start;j<=i;j++)block(body.get(j));
   start=i+1;
  }
  if(page==null)throw new IOException("Dokumen kosong");
 }
 void next()throws Exception{
  if(++number>300)throw new IOException("Maksimal 300 halaman");
  if(page!=null){pdf.finishPage(page);page=null;}
  page=pdf.startPage(new PdfDocument.PageInfo.Builder(Math.round(width/4f),Math.round(height/4f),number).create());
  canvas=page.getCanvas();canvas.scale(.25f,.25f);y=top;
  for(N ref:section)if(ref.a("type").equals("default")&&(ref.tag.equals("headerReference")||ref.tag.equals("footerReference"))){
   String path=rel.get(ref.a("id"));if(path==null||!path.matches("(header|footer)[0-9]+[.]xml"))continue;
   N part=parts.get(path);if(part==null){part=read("word/"+path);parts.put(path,part);}
   int pos=ref.tag.startsWith("header")?section.child("pgMar").tw("header",144):height-section.child("pgMar").tw("footer",144)-54;
   for(N p:part)if(p.tag.equals("p")){Layout l=layout(p,right-left);draw(l,left,pos);pos+=l.getHeight();}
  }
 }
 Map<String,N> parts=new HashMap<>();
 N prop(N p,N run,String key){
  String kind=run==null?"pPr":"rPr";
  if(run!=null&&run.child(kind).child(key)!=EMPTY)return run.child(kind).child(key);
  if(run==null&&p.child(kind).child(key)!=EMPTY)return p.child(kind).child(key);
  String id=p.child("pPr").val("pStyle");
  for(String name:new String[]{run==null?"":run.child(kind).val("rStyle"),id.isEmpty()?"Normal":id}){
   N s=styles.get(name);for(int i=0;s!=null&&i<12;i++,s=styles.get(s.val("basedOn"))){
    N n=s.child(kind).child(key);if(n!=EMPTY)return n;
   }
  }
  return defaults.child(kind+"Default").child(kind).child(key);
 }
 boolean on(N n){return n!=EMPTY&&!n.a("val").matches("0|false|off");}
 int color(String s,int fallback){try{return Color.parseColor("#"+s);}catch(Exception e){return fallback;}}
 void span(SpannableStringBuilder b,Object o,int start){if(b.length()>start)b.setSpan(o,start,b.length(),33);}
 void runs(N p,N container,SpannableStringBuilder b)throws Exception{
  for(N r:container){
   if(!r.tag.equals("r")){if(r.tag.matches("hyperlink|ins|sdt|sdtContent|smartTag|fldSimple"))runs(p,r,b);continue;}
   int start=b.length();
   for(N n:r){
    if(n.tag.equals("t"))b.append(n.text);
    if(n.tag.equals("tab"))b.append("\t");
    if(n.tag.equals("br")&&!n.a("type").equals("page")||n.tag.equals("cr"))b.append("\n");
    if(n.tag.equals("drawing"))picture(n,b);
   }
   if(b.length()==start)continue;
   span(b,new AbsoluteSizeSpan(Math.max(4,Math.min(800,2*prop(p,r,"sz").num("val",22)))),start);
   String f=prop(p,r,"rFonts").a("ascii").toLowerCase(Locale.ROOT);
   span(b,new TypefaceSpan(f.matches(".*(times|cambria|georgia|garamond).*")?"serif":f.contains("courier")?"monospace":"sans-serif"),start);
   span(b,new StyleSpan((on(prop(p,r,"b"))?1:0)+(on(prop(p,r,"i"))?2:0)),start);
   if(on(prop(p,r,"u"))&&!prop(p,r,"u").a("val").equals("none"))span(b,new UnderlineSpan(),start);
   span(b,new ForegroundColorSpan(color(prop(p,r,"color").a("val"),Color.BLACK)),start);
  }
 }
 long pixels;
 void picture(N n,SpannableStringBuilder b)throws Exception{
  String path=rel.get(n.find("blip").a("embed"));if(path==null||!path.startsWith("media/"))return;
  ZipEntry e=zip.getEntry("word/"+path);if(e==null||e.getSize()>25000000)throw new IOException("Gambar terlalu besar");
  BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
  try(InputStream in=zip.getInputStream(e)){BitmapFactory.decodeStream(in,null,o);}
  o.inJustDecodeBounds=false;o.inSampleSize=1;
  while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>1800)o.inSampleSize*=2;
  if((pixels+=(long)o.outWidth*o.outHeight/o.inSampleSize/o.inSampleSize)>14000000)throw new IOException("Terlalu banyak gambar");
  Bitmap bm;try(InputStream in=zip.getInputStream(e)){bm=BitmapFactory.decodeStream(in,null,o);}
  if(bm==null)throw new IOException("Format gambar belum didukung");
  N size=n.find("extent");int w=Math.max(1,size.num("cx",bm.getWidth()*9525)/3175),h=Math.max(1,size.num("cy",bm.getHeight()*9525)/3175);
  float scale=Math.min(1,Math.min((right-left)/(float)w,(bottom-top)/(float)h));
  android.graphics.drawable.BitmapDrawable d=new android.graphics.drawable.BitmapDrawable(android.content.res.Resources.getSystem(),bm);
  d.setBounds(0,0,(int)(scale*w),(int)(scale*h));b.append("\ufffc");span(b,new ImageSpan(d),b.length()-1);
 }
 Layout layout(N p,int w)throws Exception{
  SpannableStringBuilder b=new SpannableStringBuilder();runs(p,p,b);
  N ind=prop(p,null,"ind"),sp=prop(p,null,"spacing");
  int hang=ind.tw("hanging",0);
  if(prop(p,null,"numPr")!=EMPTY)b.insert(0,"•  ");
  if(b.length()==0)b.append(" ");
  span(b,new LeadingMarginSpan.Standard(ind.tw("firstLine",0)-hang,0),0);
  TextPaint paint=new TextPaint(129);paint.setTextSize(44);
  String align=prop(p,null,"jc").a("val");
  float factor=sp.a("lineRule").matches("exact|atLeast")?1f:Math.max(.5f,Math.min(5,sp.num("line",240)/240f));
  return StaticLayout.Builder.obtain(b,0,b.length(),paint,Math.max(1,w)).setIncludePad(false).setLineSpacing(0,factor)
   .setAlignment(align.equals("center")?Layout.Alignment.ALIGN_CENTER:align.matches("right|end")?Layout.Alignment.ALIGN_OPPOSITE:Layout.Alignment.ALIGN_NORMAL)
   .setJustificationMode(align.equals("both")?1:0).build();
 }
 void draw(Layout l,int x,int pos){canvas.save();canvas.translate(x,pos);l.draw(canvas);canvas.restore();}
 void block(N p)throws Exception{
  if(p.tag.equals("tbl")){table(p);return;}
  if(p.tag.equals("sdt")){for(N n:p.child("sdtContent"))block(n);return;}
  if(!p.tag.equals("p"))return;
  if(on(prop(p,null,"pageBreakBefore"))&&y>top)next();
  N sp=prop(p,null,"spacing"),ind=prop(p,null,"ind");
  int x=left+ind.tw("left",ind.tw("start",0));
  Layout l=layout(p,right-x-ind.tw("right",0));
  if(y>top)y+=sp.tw("before",0);
  int i=0;
  while(i<l.getLineCount()){
   int base=l.getLineTop(i);
   if(y>top&&y+l.getLineBottom(i)-base>bottom)next();
   int j=i+1;
   while(j<l.getLineCount()&&y+l.getLineBottom(j)-base<=bottom)j++;
   int h=l.getLineBottom(j-1)-base;
   canvas.save();canvas.clipRect(0,y,width,y+h);draw(l,x,y-base);canvas.restore();y+=h;i=j;
   if(i<l.getLineCount())next();
  }
  y+=sp.tw("after",0);
  if(p.find("br").a("type").equals("page"))next();
 }
 void table(N t)throws Exception{
  Paint pen=new Paint();pen.setStrokeWidth(2);
  N grid=t.child("tblGrid"),pr=t.child("tblPr");
  int sum=0;for(N col:grid)sum+=col.tw("w",0);
  int tw=sum>0?Math.min(sum,right-left):right-left;
  int ox=left+("center".equals(pr.val("jc"))?(right-left-tw)/2:0);
  for(N row:t)if(row.tag.equals("tr")){
   List<N> cells=new ArrayList<>();for(N n:row)if(n.tag.equals("tc"))cells.add(n);
   ArrayList<List<Layout>> contents=new ArrayList<>();List<Integer> widths=new ArrayList<>();
   int h=row.child("trPr").child("trHeight").tw("val",0),idx=0;
   for(N cell:cells){
    int count=Math.min(256,cell.child("tcPr").child("gridSpan").num("val",1)),w=0;
    while(count-->0&&idx<grid.size())w+=grid.get(idx++).tw("w",0);
    w=sum>0?Math.round(w*(float)tw/sum):tw/cells.size();widths.add(w);
    ArrayList<Layout> lines=new ArrayList<>();int total=16;
    for(N p:cell)if(p.tag.equals("p")){Layout l=layout(p,w-32);lines.add(l);total+=l.getHeight();}
    h=Math.max(h,total);contents.add(lines);
   }
   if(h>bottom-top)throw new IOException("Baris tabel melebihi satu halaman");
   if(y+h>bottom)next();
   int x=ox;
   for(int k=0;k<cells.size();k++){
    int w=widths.get(k);pen.setStyle(Paint.Style.FILL);pen.setColor(color(cells.get(k).child("tcPr").child("shd").a("fill"),Color.WHITE));canvas.drawRect(x,y,x+w,y+h,pen);
    if(pr.child("tblBorders")!=EMPTY||pr.val("tblStyle").contains("Grid")){
     pen.setColor(Color.BLACK);pen.setStyle(Paint.Style.STROKE);canvas.drawRect(x,y,x+w,y+h,pen);
    }
    int pos=y+8;for(Layout l:contents.get(k)){draw(l,x+16,pos);pos+=l.getHeight();}x+=w;
   }
   y+=h;
  }
 }
}
