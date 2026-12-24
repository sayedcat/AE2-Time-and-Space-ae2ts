from PIL import Image,ImageDraw,ImageFont
import math
from pathlib import Path
im=Image.new('RGB',(1200,900),'#242832');d=ImageDraw.Draw(im)
ox,oy=595,620;s=24
faces=[]
def p(x,y,z):return ox+(x-z)*s,oy+(x+z)*s*.44-y*s
def face(v,c):faces.append((sum(x+z+y*.02 for x,y,z in v)/len(v),v,c))
def box(x,y,z,w,h,t,col):
 face([(x,y+h,z),(x+w,y+h,z),(x+w,y+h,z+t),(x,y+h,z+t)],col)
 face([(x+w,y,z),(x+w,y,z+t),(x+w,y+h,z+t),(x+w,y+h,z)],tuple(int(v*.78) for v in col))
 face([(x,y,z+t),(x+w,y,z+t),(x+w,y+h,z+t),(x,y+h,z+t)],tuple(int(v*.65) for v in col))
# Every component has an explicit dark seam + pale rail around every cuboid edge.
def framed(x,y,z,w,h,t):
 box(x,y,z,w,h,t,(130,135,151))
 # All twelve edges, with a narrow bright strip inset into a dark structural rail.
 for yy in [y,y+h-.55]:
  for zz in [z,z+t-.55]:
   box(x,yy,zz,w,.55,.55,(48,48,61));box(x+.1,yy+.12,zz+.12,w-.2,.25,.25,(215,218,227))
 for xx in [x,x+w-.55]:
  for zz in [z,z+t-.55]:
   box(xx,y,zz,.55,h,.55,(48,48,61));box(xx+.12,y+.1,zz+.12,.25,h-.2,.25,(215,218,227))
 for xx in [x,x+w-.55]:
  for yy in [y,y+h-.55]:
   box(xx,yy,z,.55,.55,t,(48,48,61));box(xx+.12,yy+.12,z+.1,.25,.25,t-.2,(215,218,227))
framed(-6,0,-5,12,1.7,10)
framed(-2.6,1.7,-2,5.2,1.8,4)
for x in [-4.9,3.4]:framed(x,3,-1,1.5,5.6,3)
framed(-4.8,6,-4.5,9.6,8,8)
framed(-5.2,5.6,3.5,10.4,8.8,1)
def front(x,y,z,w,h,c):face([(x,y,z),(x+w,y,z),(x+w,y+h,z),(x,y+h,z)],c)
front(-4.3,6.5,4.52,8.6,7,(61,67,85))
front(-3.6,7.2,4.54,7.2,5.6,(180,207,217))
front(-2.8,8,4.56,5.6,4,(239,242,219))
for _,v,c in sorted(faces,key=lambda f:f[0]):d.polygon([p(*q) for q in v],fill=c)
f=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',23);title=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',34)
d.text((40,28),'探照灯式方块 · 模型预览 V3',font=title,fill='#e7ebef');d.text((42,86),'灯体、支架、底座全部棱边采用黑白分层包边',font=f,fill='#bac6d5')
d.text((40,840),'外观概念模型 · 约一格占地 · 尚未写入游戏，发光与转向功能未定义',font=f,fill='#a6b4c7')
im.save(Path('design-previews/searchlight/preview-v3.png'))
