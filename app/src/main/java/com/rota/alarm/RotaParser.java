package com.rota.alarm;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.text.PDFTextStripper;
import com.tom_roush.pdfbox.text.TextPosition;
import java.io.*; import java.util.*; import java.time.*; import java.time.format.*;
final class RotaParser extends PDFTextStripper {
 static class Word { String s; float x,y; int page; Word(String s,float x,float y,int p){this.s=s;this.x=x;this.y=y;page=p;} }
 static class Day { LocalDate date; LocalTime start; Day(LocalDate d,LocalTime t){date=d;start=t;} }
 final List<Word> words=new ArrayList<>();
 RotaParser() throws IOException {setSortByPosition(true);}
 @Override protected void writeString(String text,List<TextPosition> pos){
   StringBuilder b=new StringBuilder(); float x=0,y=0,end=0;
   for(TextPosition p:pos){String u=p.getUnicode(); float px=p.getXDirAdj();
     if(b.length()>0 && (u.trim().isEmpty() || px-end>Math.max(2f,p.getWidthOfSpace()*0.65f))){words.add(new Word(b.toString(),x,y,getCurrentPageNo()));b.setLength(0);}
     if(u.trim().isEmpty())continue; if(b.length()==0){x=px;y=p.getYDirAdj();} b.append(u);end=px+p.getWidthDirAdj();
   } if(b.length()>0)words.add(new Word(b.toString(),x,y,getCurrentPageNo()));
 }
 static List<Day> parse(InputStream in,String employee)throws IOException{
  RotaParser p=new RotaParser();try(PDDocument doc=PDDocument.load(in)){p.getText(doc);} List<Day> out=new ArrayList<>();
  DateTimeFormatter fmt=DateTimeFormatter.ofPattern("dd/MM/uuuu");
  for(Word name:p.words){if(!name.s.equalsIgnoreCase(employee))continue;
   List<Word> dates=new ArrayList<>(); for(Word w:p.words)if(w.page==name.page&&w.y<name.y&&w.s.matches("\\d{2}/\\d{2}/\\d{4}"))dates.add(w);
   dates.sort(Comparator.comparingDouble(w->w.x)); if(dates.size()!=7)throw new IOException("Expected seven date columns");
   float above=Float.NEGATIVE_INFINITY,below=Float.POSITIVE_INFINITY;
   for(Word w:p.words)if(w.page==name.page && Math.abs(w.x-name.x)<45 && w.x<dates.get(0).x-15 && w.s.matches("[A-Za-z]+") && !w.s.equalsIgnoreCase(employee)){if(w.y<name.y)above=Math.max(above,w.y);if(w.y>name.y)below=Math.min(below,w.y);}
   if(!Float.isFinite(above)&&Float.isFinite(below))above=name.y-(below-name.y); if(!Float.isFinite(below)&&Float.isFinite(above))below=name.y+(name.y-above); if(!Float.isFinite(above)||!Float.isFinite(below))throw new IOException("Cannot locate employee row safely");
   float top=(above+name.y)/2,bottom=(below+name.y)/2;
   float step=(dates.get(6).x-dates.get(0).x)/6;
   for(int i=0;i<7;i++){Word d=dates.get(i);float left=d.x-step*.5f,right=left+step;LocalTime earliest=null;boolean off=false;
    for(Word w:p.words)if(w.page==name.page&&w.y>top&&w.y<bottom&&w.x>=left&&w.x<right){if(w.s.equalsIgnoreCase("OFF"))off=true; if(w.s.matches("\\d{1,2}:\\d{2}")){LocalTime t=LocalTime.parse(w.s,DateTimeFormatter.ofPattern("H:mm"));if(earliest==null||t.isBefore(earliest))earliest=t;}}
    if(off==(earliest!=null))throw new IOException("Ambiguous or unreadable shift on "+d.s);
    out.add(new Day(LocalDate.parse(d.s,fmt),earliest));
   }
  } if(out.size()!=7)throw new IOException("Name not found or multiple matching rows. Use the exact name printed in a text-based weekly PDF."); return out;
 }
}