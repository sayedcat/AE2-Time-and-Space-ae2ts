from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
p=Path('design-previews/time-integration-card');a=Image.open(p/'time-integration-work-card-v5.png').convert('RGBA')
for x,y,c1,c2 in [(2,4,'#eeeeee','#c6cbd1'),(12,4,'#6bbded','#4386c7'),(2,8,'#8dcc88','#5c9e65'),(12,8,'#baa0df','#8870b9')]:
 a.putpixel((x,y),tuple(bytes.fromhex(c1[1:]))+(255,));a.putpixel((x+1,y),tuple(bytes.fromhex(c2[1:]))+(255,))
# Recolour only the original blue contacts; preserve their geometry and shading.
palette=[(215,229,233),(113,207,219),(150,165,205),(179,155,217)]
for y in range(12,16):
 for x in range(16):
  red,green,blue,alpha=a.getpixel((x,y))
  if blue>150 and blue>red*1.35 and green>50:
   base=palette[min(3,max(0,(x-4)//2))]
   value=.70+.30*(green/255)
   a.putpixel((x,y),tuple(round(c*value) for c in base)+(alpha,))
a.save(p/'time-integration-work-card-v7.png')
im=Image.new('RGB',(940,620),'#25272e');d=ImageDraw.Draw(im);f=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',23);t=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',31)
d.text((35,25),'时间科技大集成工作卡 · V7',font=t,fill='#e3e6ea');d.text((36,80),'底部触点：银白 / 青蓝 / 银紫 / 淡紫',font=f,fill='#b7c1cd')
b=a.resize((384,384),Image.Resampling.NEAREST);im.paste(b,(55,155),b);d.text((560,190),'物品栏效果',font=f,fill='#e3e6ea')
for i,k in enumerate([2,3,4]):
 b=a.resize((16*k,16*k),Image.Resampling.NEAREST);im.paste(b,(560+i*105,275),b)
d.text((35,565),'灰色凹刻时钟与原卡底板保留 · 尚未写入游戏',font=f,fill='#b7c1cd');im.save(p/'time-integration-work-card-preview-v7.png')
