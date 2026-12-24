from pathlib import Path
from PIL import Image,ImageDraw
p=Path('design-previews/time-integration-card')
a=Image.open(p/'time-integration-work-card-v8.png').convert('RGBA');old=a.copy()
for y in range(12,16):
 for x in range(4,12):
  r,g,b,alpha=a.getpixel((x,y))
  if max(r,g,b)-min(r,g,b)>12:
   k=(r+g+b)/(3*255)
   a.putpixel((x,y),tuple(round(c*(.60+.40*k)) for c in (245,225,153))+(alpha,))
a.save(p/'time-integration-work-card-v9.png')
im=Image.open(p/'time-integration-work-card-preview-v8.png');d=ImageDraw.Draw(im)
# Replace only sprite panels in the presentation; retain labels and layout.
for x,y,k in [(55,155,24),(560,275,2),(665,275,3),(770,275,4)]:
 b=a.resize((16*k,16*k),Image.Resampling.NEAREST);im.paste(b,(x,y),b)
from PIL import ImageFont
f=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',23);t=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',31)
d.rectangle((0,0,940,125),fill='#25272e');d.text((35,25),'时间科技大集成工作卡 · V9',font=t,fill='#e3e6ea');d.text((36,80),'底部条状触点改为黄色，保留明暗层次',font=f,fill='#b7c1cd')
im.save(p/'time-integration-work-card-preview-v9.png')
