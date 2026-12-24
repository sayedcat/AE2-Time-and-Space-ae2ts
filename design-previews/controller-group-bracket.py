from pathlib import Path
p=Path('src/main/java/org/ae2ts/ae2ts/controller/ControllerDevicesScreen.java');s=p.read_text(encoding='utf-8');s=s.replace(')),14,yy);String name=', ')),r.child()?40:24,yy);String name=');s=s.replace('):"    ")+Component','):"")+Component');s=s.replace('font.plainSubstrByWidth(name,190),36,yy+4','font.plainSubstrByWidth(name,r.child()?160:180),r.child()?62:46,yy+4');needle='  g.drawString(font,"‹ 上页"';i=s.index(needle);s=s[:i]+'''  // One bracket for each visible run of children; page boundaries retain continuation strokes.
  for(int first=0;first<rows.size();first++){
   if(!rows.get(first).child())continue;
   int last=first;while(last+1<rows.size()&&rows.get(last+1).child()&&rows.get(last+1).group().equals(rows.get(first).group()))last++;
   int top=48+first*25,bottom=71+last*25;
   g.fill(27,top,29,bottom,0xff677087);
   if(first>0)g.fill(27,top,36,top+2,0xff677087);
   if(last<rows.size()-1||menu.page==menu.pages-1)g.fill(27,bottom-2,36,bottom,0xff677087);
   first=last;
  }
'''+s[i:];p.write_text(s,encoding='utf-8')
