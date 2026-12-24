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
for _,v,c in sorted(faces,key=lambda f:f[0]):d.polygon([p(*q) for q in v],fill=c)
f=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',23);t=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',34)
d.text((36,28),'光学方块 · 卢克斯浅黄透镜预览',font=t,fill='#e6ebef');d.text((38,86),'黑白基座 / 简洁支杆 / 银白方框 / 卢克斯乳白浅黄镜面',font=f,fill='#b8c5d3')
d.text((36,790),'外观草案 V7 · 尚未写入游戏',font=f,fill='#a6b4c7')
im.save('design-previews/searchlight/magnifier-preview-v7.png')
