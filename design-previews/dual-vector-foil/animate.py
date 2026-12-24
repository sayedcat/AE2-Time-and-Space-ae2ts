from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
import math
out=Path('design-previews/dual-vector-foil');frames=[]
f=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',22);title=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',30)
def ease(t):return t*t*(3-2*t)
for n in range(100):
 t=n/99;im=Image.new('RGB',(900,640),'#171c29');d=ImageDraw.Draw(im)
 d.text((30,22),'二向箔 · 三维坍缩为二维',font=title,fill='#e0edf0')
 # Slow approach, sweep, flatten, hold, dissolve and reset.
 k=ease(max(0,min(1,(t-.24)/.47)));depth=1-k*.985
 def p(x,y,z):return (450+(x-z*.53)*63,385+(x*.10+z*.30)*63-y*63*depth)
 for x in range(-4,5):d.line((p(x,0,-3),p(x,0,3)),fill='#283344')
 for z in range(-3,4):d.line((p(-4,0,z),p(4,0,z)),fill='#283344')
 faces=[]
 for x in range(-2,2):
  for y in range(4):
   for z in range(-2,2):
    c=(110+x*6+y*13,131+y*12,151+z*6+y*8)
    for pts,sh in [([(x,y+1,z),(x+1,y+1,z),(x+1,y+1,z+1),(x,y+1,z+1)],1), ([(x+1,y,z),(x+1,y,z+1),(x+1,y+1,z+1),(x+1,y+1,z)],.72), ([(x,y,z+1),(x+1,y,z+1),(x+1,y+1,z+1),(x,y+1,z+1)],.57)]:
     faces.append((x+z+y*.01,pts,tuple(int(v*sh) for v in c)))
 for _,pts,c in sorted(faces):d.polygon([p(*v) for v in pts],fill=c,outline='#354657')
 # Thin cyan plane descends through the volume; its width expands from a small foil.
 if t<.78:
  u=ease(min(1,t/.22));height=4.7*(1-ease(max(0,min(1,(t-.18)/.5))))
  radius=.25+2.5*u
  pts=[p(-radius,height,-radius),p(radius,height,-radius),p(radius,height,radius),p(-radius,height,radius)]
  overlay=Image.new('RGBA',im.size);od=ImageDraw.Draw(overlay);od.polygon(pts,fill=(128,220,232,36),outline=(180,246,255,230),width=2)
  im=Image.alpha_composite(im.convert('RGBA'),overlay).convert('RGB');d=ImageDraw.Draw(im)
 # Planar remnant retains a tiled record, edged by spatial displacement traces.
 if k>.85:
  for j in range(3):
   yy=422+j*5;d.line((260+j*10,yy,580-j*15,yy+33),fill=(100+j*20,135+j*18,179+j*20),width=1)
 phase='薄片展开成降维平面' if t<.25 else '空间厚度消失 · 方块逐渐被压平' if t<.72 else '三维结构 → 保留纹理的二维薄片'
 d.text((30,555),phase,font=f,fill='#bcdce4');d.text((30,598),'动画概念预览 · 未写入游戏功能',font=f,fill='#7f91ac')
 frames.append(im)
frames[0].save(out/'dimensional-collapse-v1.gif',save_all=True,append_images=frames[1:],duration=70,loop=0,optimize=False)
frames[63].save(out/'dimensional-collapse-v1.png')
