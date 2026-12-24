from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
p=Path('design-previews/time-interface-port');a=Image.open(p/'time-interface-port-v5.png').convert('RGBA')
for y in range(16):
 for x in range(16):
  if x in (0,15) or y in (0,15):a.putpixel((x,y),(255,242,120,255))
a.save(p/'time-interface-port-v6.png')
im=Image.open(p/'preview-v5.png');d=ImageDraw.Draw(im);f=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',22);t=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',32)
d.rectangle((0,0,980,125),fill='#242832');d.text((35,25),'时间接口端口 · 配色修改 V6',font=t,fill='#e3e9ed');d.text((36,82),'卢克斯亮黄外框 / 白色面板 / 淡蓝与白紫接口',font=f,fill='#b6c4d1')
b=a.resize((416,416),Image.Resampling.NEAREST);im.paste(b,(65,165),b)
for i,k in enumerate([2,3,4]):
 b=a.resize((16*k,16*k),Image.Resampling.NEAREST);im.paste(b,(595+i*105,285),b)
im.save(p/'preview-v6.png')
