from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
import math,random
random.seed(7);im=Image.new('RGB',(1100,870),'#101b19');d=ImageDraw.Draw(im);font=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',18);title=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',31)
d.text((35,22),'伊甸园 · 总体布局预览',font=title,fill='#eee3c4');d.text((36,68),'320 × 320 格 / 20 × 20 区块 · V1',font=font,fill='#b8c5a7')
ox,oy,s=45,125,2.1
for x in range(0,320,2):
 for z in range(0,320,2):
  X,Z=x-160,z-160;r=math.hypot(X,Z);river=abs(X-3*math.sin(abs(Z)*.045))<4 or abs(Z-3*math.sin(abs(X)*.04))<4 or r<12
  path=abs(Z-18)<3 and X>12 or abs(r-40)<2 or abs(r-95)<2
  color='#69bfc0' if river else '#cbbd95' if path else random.choice(['#708a50','#789659','#829d5c'])
  d.rectangle((ox+x*s,oy+z*s,ox+(x+2)*s,oy+(z+2)*s),fill=color)
for i in range(400):
 x=random.randrange(12,308);z=random.randrange(12,308);X,Z=x-160,z-160;r=math.hypot(X,Z)
 if r<32 or abs(X)<8 or abs(Z)<8 or (abs(Z-18)<8 and X>0) or abs(r-40)<7 or abs(r-95)<7:continue
 xx,yy=ox+x*s,oy+z*s;rr=random.randrange(5,12);d.rectangle((xx-rr,yy-rr,xx+rr,yy+rr),fill=random.choice(['#345b36','#426b3f','#557b44']))
d.rectangle((ox+10*s,oy+10*s,ox+310*s,oy+310*s),outline='#d2c6a0',width=4)
for X,Z,R in [(0,0,22),(-62,-52,13)]:
 xx,yy=ox+(X+160)*s,oy+(Z+160)*s
 for a in range(8):
  aa=a*2.4;dx=math.cos(aa)*R*.5;dy=math.sin(aa)*R*.5;d.ellipse((xx+dx-R,yy+dy-R,xx+dx+R,yy+dy+R),fill='#bdc77b',outline='#e1dba3',width=2)
for a in range(4):
 x=160+math.cos(a*math.pi/2)*40;z=160+math.sin(a*math.pi/2)*40;d.rectangle((ox+(x-6)*s,oy+(z-6)*s,ox+(x+6)*s,oy+(z+6)*s),fill='#e1d2aa')
labels=[('生命树与泉眼',160,160),('知善恶树',98,108),('东门',308,178)]
for text,x,z in labels:d.text((ox+x*s+12,oy+z*s-27),text,font=font,fill='#fff5d8',stroke_width=2,stroke_fill='#314333')
text=['内部结构','中央高地：生命树、泉眼','四道河流：贯通园林','内园：果林、花甸与藤架','四桥：连接环形步道','西北静默林：知善恶树','外围：层叠丘陵与密林','东侧：双翼门柱与长道','','浅石、苔石、木、藤蔓','自然绿冠与淡金色树冠','','可旋转立体预览见链接','仅设计，尚未写入游戏']
for i,t in enumerate(text):d.text((760,140+i*39),t,font=font,fill='#dddcc0' if i else '#fff0c2')
im.save(Path(__file__).parent/'plan.png')
