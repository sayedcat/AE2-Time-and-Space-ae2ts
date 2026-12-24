from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
import math,random
random.seed(42)
im=Image.new('RGB',(1500,980),'#cbdcce');d=ImageDraw.Draw(im)
# Hand-built voxel concept, orthographic interior cutaway.
ox,oy=770,495;scale=5.7
faces=[]
def project(x,y,z):return (ox+(x-z)*scale,oy+(x+z)*scale*.45-y*scale)
def poly(v,c):faces.append((sum(x+z+y*.05 for x,y,z in v)/len(v),v,c))
def box(x,y,z,w,h,dep,c):
 def shade(k):return tuple(int(a*k) for a in c)
 poly([(x,y+h,z),(x+w,y+h,z),(x+w,y+h,z+dep),(x,y+h,z+dep)],c)
 poly([(x,y,z+dep),(x+w,y,z+dep),(x+w,y+h,z+dep),(x,y+h,z+dep)],shade(.72))
 poly([(x+w,y,z),(x+w,y,z+dep),(x+w,y+h,z+dep),(x+w,y+h,z)],shade(.85))
for x in range(-42,43,2):
 for z in range(-35,36,2):
  stream=abs(z-7*math.sin(x*.055))<4
  path=abs(z-19)<3 or abs(x+24)<2
  box(x,-3,z,2,3 if not stream else 2,2,(90,160,166) if stream else (204,194,155) if path else random.choice([(117,150,83),(128,159,91),(139,167,97)]))
# Central spring and stone basin rim.
for x in range(-10,11,2):
 for z in range(-11,10,2):
  rr=math.hypot(x,z+3)
  if rr<9:box(x,0,z,2,.5,2,(116,190,185))
  if 8<rr<11:box(x,0,z,2,1.3,2,(211,209,177))
# Stone footbridge with short balustrade, individual stairs.
for x in range(13,23):
 for z in range(-5,10):
  h=2+max(0,3-abs(z-2)*.5)
  box(x,0,z,1,h,1,(215,207,174))
for x in [13,22]:
 for z in range(-5,10,3):box(x,3,z,1,3,1,(224,216,183))
# Grove trees, fruit and branch geometry.
def tree(x,z,h=12,gold=False):
 box(x,0,z,2,h,2,(111,88,55))
 for i in range(5):
  a=i*2.4;xx=x+math.cos(a)*3;zz=z+math.sin(a)*3;box(min(x,xx),h-3,min(z,zz),abs(xx-x)+1,1,abs(zz-z)+1,(124,101,61))
  box(xx-3,h-1+(i%2)*2,zz-3,7,4,7,(186,195,109) if gold else random.choice([(75,119,64),(92,139,70),(113,153,79)]))
  if not gold:
   for j in range(3):box(xx-3+random.random()*6,h+random.random()*3,zz+3,.55,.55,.55,(207,140,65))
for x,z in [(-34,-23),(-23,-25),(31,-23),(35,-8),(-35,10),(-32,29),(28,28),(37,19)]:tree(x,z,random.randrange(10,15))
# Monumental life tree beyond spring.
box(-3,0,-21,6,28,6,(137,112,67))
for i in range(9):
 a=i*2.399;rr=6+i%3*3;xx=math.cos(a)*rr;zz=-18+math.sin(a)*rr
 box(min(0,xx),18+i%3,min(-18,zz),abs(xx)+2,2,abs(zz+18)+2,(144,118,69))
 box(xx-7,26+i%3*4,zz-7,15,8,15,random.choice([(181,191,108),(198,204,128),(163,183,101)]))
# Flower beds, varied little voxel blooms.
for i in range(310):
 x=random.uniform(-28,28);z=random.uniform(13,31)
 if abs(z-19)<4 or abs(x+24)<3:continue
 box(x,0,z,.3,1,.3,(76,122,65));box(x-.15,1,z-.15,.7,.4,.7,random.choice([(228,211,156),(232,229,202),(174,159,190),(207,166,159)]))
# Pergola and seating to the west.
for x in [-29,-15]:
 for z in [-3,9]:box(x,0,z,1,9,1,(214,208,176))
for z in range(-4,12,3):box(-30,9,z,17,1,1,(150,131,91));box(-29,10,z,15,.7,2,(101,137,74))
for x in [-28,-17]:box(x,0,4,2,2,6,(195,190,163))
# Low terrace, waterfall ribbons at the back edge.
for x in range(-40,43,4):box(x,0,-34,4,5,3,(155,162,125))
for x in [-19,21]:box(x,0,-34,3,5.2,1,(139,201,194))
for _,v,c in sorted(faces,key=lambda f:f[0]):d.polygon([project(*p) for p in v],fill=c)
font=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',23);title=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',36)
d.rectangle((0,0,1500,100),fill='#182e25');d.text((35,20),'伊甸园 · 园心内部景观',font=title,fill='#efe5c6');d.text((36,66),'生命树庭院 / 方块景观细化 V1',font=font,fill='#b8caaa')
for text,xyz,tx,ty in [('生命树：分枝、宽阔树冠',(0,35,-18),1040,140),('树下泉池与四河源头',(0,1,-3),1050,510),('拱桥与溪流',(18,4,4),1120,670),('藤架、石凳与休憩处',(-23,9,3),55,350),('花甸与步行小径',(-4,1,24),60,745),('果树园：低垂树冠与果实',(-32,13,29),45,560)]:
 px,py=project(*xyz);d.line((px,py,tx,ty+14),fill='#697b62',width=2);d.ellipse((px-4,py-4,px+4,py+4),fill='#edf0d1');d.text((tx,ty),text,font=font,fill='#253e30',stroke_width=1,stroke_fill='#d1dfcf')
d.rectangle((0,916,1500,980),fill='#182e25');d.text((35,934),'园内约 85×72 格局部剖开示意 · 整园仍为 320×320 格 · 尚未写入游戏',font=font,fill='#d8dfc7')
im.save(Path(__file__).parent/'interior-v1.png')
