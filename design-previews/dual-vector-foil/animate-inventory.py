from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
import math
out=Path('design-previews/dual-vector-foil');base=Image.open(out/'dual-vector-foil-v1.png').convert('RGBA')
frames=[];sprites=[]
f=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',24);title=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',32)
for n in range(64):
 a=base.copy();d=ImageDraw.Draw(a)
 # Original exterior remains fixed. Only the planar interior and edge pulse animate.
 d.polygon([(10,9),(24,12),(21,22),(7,18)],fill='#c7d8e0')
 phase=n/64*math.tau;squeeze=.12+.88*(.5+.5*math.cos(phase))
 def shape(radius):
  pts=[]
  for x,y in [(-1,-1),(1,-1),(1,1),(-1,1)]:
   u=x*radius;v=y*radius*squeeze
   pts.append((round(15.5+u-.22*v),round(15.3+.22*u+v)))
  return pts
 for r,c in [(6,'#7799b0'),(4.5,'#eaf6ef'),(3,'#96cbd5'),(1.5,'#e7fcf7')]:d.polygon(shape(r),fill=c)
 pos=n%32
 for y in range(7,25):
  x=27-(y-7)//5
  if abs(y-(7+pos*.56))<2:d.point((x,y),fill='#c9ffff')
 sprites.append(a)
 im=Image.new('RGB',(1040,650),'#22252e');dr=ImageDraw.Draw(im)
 dr.text((38,28),'二向箔 · 物品栏动态贴图',font=title,fill='#e3edf1')
 dr.text((40,88),'薄片轮廓固定，内部平面周期性折叠为细线后展开',font=f,fill='#b0c0d0')
 big=a.resize((384,384),Image.Resampling.NEAREST);im.paste(big,(60,170),big)
 dr.text((610,190),'物品栏效果',font=f,fill='#e3edf1')
 for i,k in enumerate([1,2,3]):
  x=610+i*115;y=270;dr.rectangle((x-5,y-5,x+32*k+5,y+32*k+5),fill='#85858b',outline='#42414b',width=3)
  b=a.resize((32*k,32*k),Image.Resampling.NEAREST);im.paste(b,(x,y),b)
 dr.text((600,435),'平面收缩 / 展开',font=f,fill='#c2cfdf');dr.text((600,480),'青蓝边缘微光循环',font=f,fill='#c2cfdf')
 dr.text((40,600),'动态贴图预览 · 尚未写入游戏',font=f,fill='#939fb2');frames.append(im)
frames[0].save(out/'inventory-animation-v1.gif',save_all=True,append_images=frames[1:],duration=70,loop=0,optimize=False)
sheet=Image.new('RGBA',(32,32*len(sprites)))
for i,a in enumerate(sprites):sheet.paste(a,(0,32*i))
sheet.save(out/'inventory-animation-v1-strip.png')
