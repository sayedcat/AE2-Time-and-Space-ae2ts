from pathlib import Path
from PIL import Image,ImageDraw,ImageFont
p=Path('design-previews/time-integration-card');a=Image.open(p/'time-integration-work-card-v8.png').convert('RGBA')
# Preserve the reference four-contact geometry, with distinct shaded gold fingers.
for y in range(13,16):
 for x in range(4,12):
  a.putpixel((x,y),((164,121,48,255) if x%2==0 else (244,210,111,255)))
for x in range(4,12):a.putpixel((x,12),((144,116,63,255) if x%2==0 else (218,186,105,255)))
a.save(p/'time-integration-work-card-v10.png')
im=Image.open(p/'time-integration-work-card-preview-v8.png');d=ImageDraw.Draw(im)
for x,y,k in [(55,155,24),(560,275,2),(665,275,3),(770,275,4)]:
 b=a.resize((16*k,16*k),Image.Resampling.NEAREST);im.paste(b,(x,y),b)
f=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',23);t=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',31)
d.rectangle((0,0,940,125),fill='#25272e');d.text((35,25),'时间科技大集成工作卡 · V10',font=t,fill='#e3e6ea');d.text((36,80),'金黄触点 / 暗金分隔 / 浅黄高光',font=f,fill='#b7c1cd')
im.save(p/'time-integration-work-card-preview-v10.png')
