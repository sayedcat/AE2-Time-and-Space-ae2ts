from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
p=Path('design-previews/time-interface-port');a=Image.open(p/'time-interface-port-v4.png').convert('RGBA')
for y in range(3,13):
 for x in range(3,13):
  r,g,b,al=a.getpixel((x,y))
  if r>180 and g>170 and b<220 and r>b+20:
   a.putpixel((x,y),(255,242,120,255) if r>225 else (229,211,91,255))
  elif max(r,g,b)<100:
   a.putpixel((x,y),(172,216,235,255) if max(r,g,b)>40 else (152,202,225,255))
a.save(p/'time-interface-port-v5.png')
im=Image.open(p/'preview-v4.png');d=ImageDraw.Draw(im);f=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',22);t=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',32)
d.rectangle((0,0,980,125),fill='#242832');d.text((35,25),'时间接口端口 · 配色修改 V5',font=t,fill='#e3e9ed');d.text((36,82),'亮黄色标记 / 淡蓝边环 / 白紫中心',font=f,fill='#b6c4d1')
b=a.resize((416,416),Image.Resampling.NEAREST);im.paste(b,(65,165),b)
for i,k in enumerate([2,3,4]):
 b=a.resize((16*k,16*k),Image.Resampling.NEAREST);im.paste(b,(595+i*105,285),b)
im.save(p/'preview-v5.png')
