from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
import math
im=Image.new('RGB',(1100,850),'#242832');d=ImageDraw.Draw(im);faces=[];ox,oy=540,620;s=25
def p(x,y,z):return ox+(x-z)*s,oy+(x+z)*s*.43-y*s
def poly(v,c):faces.append((sum(x+z+y*.02 for x,y,z in v)/len(v),v,c))
def box(x,y,z,w,h,t,c):
 poly([(x,y+h,z),(x+w,y+h,z),(x+w,y+h,z+t),(x,y+h,z+t)],c)
 poly([(x+w,y,z),(x+w,y,z+t),(x+w,y+h,z+t),(x+w,y+h,z)],tuple(int(a*.78) for a in c))
 poly([(x,y,z+t),(x+w,y,z+t),(x+w,y+h,z+t),(x,y+h,z+t)],tuple(int(a*.64) for a in c))
box(-5.5,0,-4,11,1.3,8,(55,55,68));box(-5,.4,-3.5,10,1.1,7,(210,213,223))
box(-1,1.5,-.7,2,4,1.4,(54,55,70));box(-.65,1.5,-.75,1.3,4,1.5,(190,196,211))
# Upright stepped circular magnifying ring; one-block-style pixel silhouette.
cx,cy=0,10;outer=5.4;inner=4.25
# Squared optical frame with small clipped corners.
outerPts=[(-4.6,-5.4),(4.6,-5.4),(5.4,-4.6),(5.4,4.6),(4.6,5.4),(-4.6,5.4),(-5.4,4.6),(-5.4,-4.6)]
innerPts=[(-3.7,-4.25),(3.7,-4.25),(4.25,-3.7),(4.25,3.7),(3.7,4.25),(-3.7,4.25),(-4.25,3.7),(-4.25,-3.7)]
for j in range(8):
 x1,y1=outerPts[j];x2,y2=outerPts[(j+1)%8];u1,v1=innerPts[j];u2,v2=innerPts[(j+1)%8]
 poly([(x1,cy+y1,-.65),(x2,cy+y2,-.65),(x2,cy+y2,.65),(x1,cy+y1,.65)],(62,63,78))
 poly([(x1,cy+y1,.68),(x2,cy+y2,.68),(u2,cy+v2,.68),(u1,cy+v1,.68)],(214,217,227))
 poly([(u1,cy+v1,-.65),(u2,cy+v2,-.65),(u2,cy+v2,.65),(u1,cy+v1,.65)],(150,140,92))
poly([(x,cy+y,.69) for x,y in innerPts],(245,237,204))
# Sparse stepped diagonal streaks, in the style of vanilla glass highlights.
def glassMark(points,color):
 faces.append((1000,[(x,cy+y,.72) for x,y in points],color))
glassMark([(-3.3,-.3),(-3.3,.5),(-2.6,.5),(-2.6,1.3),(-1.9,1.3),(-1.9,2.1),(-1.2,2.1),(-1.2,2.7),(-.5,2.7),(-.5,1.9),(-1.2,1.9),(-1.2,1.1),(-1.9,1.1),(-1.9,.3),(-2.6,.3),(-2.6,-.3)],(255,253,235))
glassMark([(.2,-2.8),(.2,-2.2),(.9,-2.2),(.9,-1.4),(1.6,-1.4),(1.6,-.6),(2.3,-.6),(2.3,.2),(2.9,.2),(2.9,-.5),(2.3,-.5),(2.3,-1.3),(1.6,-1.3),(1.6,-2.1),(.9,-2.1),(.9,-2.8)],(255,251,226))
glassMark([(-3.5,2.2),(-3.5,2.7),(-3,2.7),(-3,3.2),(-2.5,3.2),(-2.5,2.7),(-3,2.7),(-3,2.2)],(255,255,246))
# Map actual vanilla quartz textures onto every non-glass face.
import zipfile,io
zfile=zipfile.ZipFile('C:/Users/19799/.gradle/caches/neoformruntime/artifacts/minecraft_1.21.1_client.jar')
quartz={name:Image.open(io.BytesIO(zfile.read('assets/minecraft/textures/block/quartz_block_'+name+'.png'))).convert('RGB') for name in ['side','top','bottom']}
for depth,v,c in sorted(faces,key=lambda f:f[0]):
 # Mirror and reflection geometry retain their approved colours.
 isGlass=depth==1000 or (len(v)==8 and all(abs(q[2]-.69)<.001 for q in v))
 if isGlass:
  d.polygon([p(*q) for q in v],fill=c);continue
 # Rasterise each face through a polygon mask, keeping the quartz grain visible.
 pts=[p(*q) for q in v];mask=Image.new('L',im.size);ImageDraw.Draw(mask).polygon(pts,fill=255)
 horizontal=max(q[1] for q in v)-min(q[1] for q in v)<.001
 tex=quartz['top' if horizontal else 'side']
 layer=Image.new('RGB',im.size)
 # World-aligned fine texture avoids flat solid-colour panels.
 ld=ImageDraw.Draw(layer)
 x0=max(0,int(min(q[0] for q in pts)));x1=min(im.width,int(max(q[0] for q in pts))+1)
 y0=max(0,int(min(q[1] for q in pts)));y1=min(im.height,int(max(q[1] for q in pts))+1)
 shade=1 if horizontal else .86
 for yy in range(y0,y1,4):
  for xx in range(x0,x1,4):
   col=tex.getpixel(((xx//4)%16,(yy//4)%16));ld.rectangle((xx,yy,xx+3,yy+3),fill=tuple(round(a*shade) for a in col))
 im.paste(layer,(0,0),mask)
d=ImageDraw.Draw(im)
f=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',23);t=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',34)
d.text((36,28),'光学方块 · 石英框架透镜预览',font=t,fill='#e6ebef');d.text((38,86),'原版石英块镜框、支杆与基座 / 保留浅黄玻璃镜面',font=f,fill='#b8c5d3')
d.text((36,790),'外观草案 V9 · 尚未写入游戏',font=f,fill='#a6b4c7')
im.save('design-previews/searchlight/magnifier-preview-v9.png')
