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
N=16
for j in range(N):
 a=j*math.tau/N;b=(j+1)*math.tau/N
 x1,y1=cx+outer*math.cos(a),cy+outer*math.sin(a);x2,y2=cx+outer*math.cos(b),cy+outer*math.sin(b)
 u1,v1=cx+inner*math.cos(a),cy+inner*math.sin(a);u2,v2=cx+inner*math.cos(b),cy+inner*math.sin(b)
 poly([(x1,y1,-.65),(x2,y2,-.65),(x2,y2,.65),(x1,y1,.65)],(65,66,81))
 poly([(x1,y1,.68),(x2,y2,.68),(u2,v2,.68),(u1,v1,.68)],(210,214,226))
 poly([(u1,v1,-.65),(u2,v2,-.65),(u2,v2,.65),(u1,v1,.65)],(103,119,143))
# Glass disk, pale blue with broad minimal reflection.
verts=[(inner*math.cos(j*math.tau/32),cy+inner*math.sin(j*math.tau/32),.69) for j in range(32)]
poly(verts,(164,203,216))
poly([(-2.7,10.4,.71),(-1.2,12.9,.71),(1.2,13.6,.71),(-.8,10.2,.71)],(222,239,239))
poly([(-1.8,8,.72),(.8,12.8,.72),(1.4,12.4,.72),(-1.1,7.9,.72)],(192,222,229))
for _,v,c in sorted(faces,key=lambda f:f[0]):d.polygon([p(*q) for q in v],fill=c)
f=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',23);t=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',34)
d.text((36,28),'光学方块 · 基座放大镜预览',font=t,fill='#e6ebef');d.text((38,86),'黑白基座 / 简洁支杆 / 银白镜框 / 淡蓝透镜',font=f,fill='#b8c5d3')
d.text((36,790),'外观草案 V4 · 尚未写入游戏',font=f,fill='#a6b4c7')
im.save('design-previews/searchlight/magnifier-preview-v4.png')
