from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
import zipfile,io
p=Path('design-previews/time-interface-port');z=zipfile.ZipFile('run/mods/Mekanism-1.21.1-10.7.19.85.jar')
a=Image.open(io.BytesIO(z.read('assets/mekanism/textures/block/induction_port.png'))).convert('RGBA');a.save(p/'mek-reference.png');print(a.size)
b=a.copy();px=b.load()
for y in range(b.height):
 for x in range(b.width):
  r,g,bl,al=px[x,y]
  if g>r*1.15 and g>bl*1.08:px[x,y]=(round(g*.58),round(g*.88),g,al)
b.save(p/'time-interface-port-v1.png')
im=Image.new('RGB',(1000,650),'#252831');d=ImageDraw.Draw(im);f=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',22);t=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',32)
d.text((35,25),'时间接口端口 · 外观草案 V1',font=t,fill='#e3e9ed');d.text((36,82),'以 MEK 感应端口为基底 · 保留机械边框与接口布局',font=f,fill='#b6c4d1')
for img,x,label in [(a,70,'MEK 端口参考'),(b,550,'时间接口端口')]:
 v=img.resize((352,352),Image.Resampling.NEAREST);im.paste(v,(x,170),v);d.text((x,550),label,font=f,fill='#d8e4eb')
d.text((35,607),'青蓝时间接口配色 · 贴图正视预览 · 尚未写入游戏',font=f,fill='#a5b3c5');im.save(p/'preview-v1.png')
