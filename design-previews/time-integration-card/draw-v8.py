from pathlib import Path
from PIL import Image,ImageFont,ImageDraw
p=Path('design-previews/time-integration-card');a=Image.open(p/'time-integration-work-card-v7.png').convert('RGBA')
a.putpixel((2,8),(245,237,204,255));a.putpixel((3,8),(205,200,164,255));a.save(p/'time-integration-work-card-v8.png')
im=Image.open(p/'time-integration-work-card-preview-v7.png');d=ImageDraw.Draw(im);d.rectangle((0,0,940,125),fill='#25272e');f=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',23);t=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',31);d.text((35,25),'时间科技大集成工作卡 · V8',font=t,fill='#e3e6ea');d.text((36,80),'左下横线改为卢克斯水晶母岩的浅黄色',font=f,fill='#b7c1cd')
b=a.resize((384,384),Image.Resampling.NEAREST);im.paste(b,(55,155),b)
for i,k in enumerate([2,3,4]):
 b=a.resize((16*k,16*k),Image.Resampling.NEAREST);im.paste(b,(560+i*105,275),b)
im.save(p/'time-integration-work-card-preview-v8.png')
