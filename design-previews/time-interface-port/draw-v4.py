from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
p=Path('design-previews/time-interface-port');a=Image.open(p/'time-interface-port-v3.png').convert('RGBA')
# Central inset spans x/z 3..12; keep the dark socket but blend its surrounding casing into the white panel.
for y in range(3,13):
 for x in range(3,13):
  r,g,b,al=a.getpixel((x,y))
  if not (5<=x<=10 and 5<=y<=10):
   if b>r*1.15 and g>r*1.08:
    a.putpixel((x,y),((245,237,204,255) if b>200 else (205,200,164,255)))
   else:a.putpixel((x,y),(255,255,255,255))
# Replace dark teal cardinal highlights, retaining socket geometry.
for x,y in [(7,5),(8,5),(7,10),(8,10),(5,7),(5,8),(10,7),(10,8)]:a.putpixel((x,y),(205,200,164,255))
# Four corner pairs = eight corner-position pixels of the central 4x4 motif.
white={(6,6),(7,6),(9,6),(9,7),(9,9),(8,9),(6,9),(6,8)}
for y in range(6,10):
 for x in range(6,10):a.putpixel((x,y),(245,245,247,255) if (x,y) in white else (147,111,184,255))
a.save(p/'time-interface-port-v4.png')
im=Image.new('RGB',(980,670),'#242832');d=ImageDraw.Draw(im);f=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',22);t=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',32)
d.text((35,25),'时间接口端口 · 配色修改 V4',font=t,fill='#e3e9ed');d.text((36,82),'白色面板 / 卢克斯浅黄接口 / 白紫中心',font=f,fill='#b6c4d1')
b=a.resize((416,416),Image.Resampling.NEAREST);im.paste(b,(65,165),b)
d.text((595,195),'缩小效果',font=f,fill='#e3e9ed')
for i,k in enumerate([2,3,4]):
 b=a.resize((16*k,16*k),Image.Resampling.NEAREST);im.paste(b,(595+i*105,285),b)
d.text((35,615),'贴图外观预览 · 尚未写入游戏',font=f,fill='#a5b3c5');im.save(p/'preview-v4.png')
