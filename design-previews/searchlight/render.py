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
# 16-block-model-unit footprint, swivel base and two-arm yoke.
box(-6,0,-5,12,1.5,10,(184,187,201));box(-5,1.5,-4,10,.6,8,(246,224,126));box(-3,2.1,-2.5,6,1.2,5,(112,119,140))
for x in [-4.8,3.5]:
 box(x,3,-1.5,1.3,6,3,(185,189,205));box(x-.15,7.2,-1.7,1.6,2,3.4,(126,133,158))
box(-4,3,-1.5,8,1.1,3,(150,157,178))
# Lamp housing with stepped rectangular aperture looking toward +Z.
box(-4.6,6,-5,9.2,8,8,(166,173,193));box(-4.9,5.7,2,9.8,8.6,1,(216,220,229));box(-5.3,5.3,3,10.6,9.4,1,(244,226,139))
# Front layered recess, glass, emitter: flat polygons placed on outward Z plane.
def front(x,y,z,w,h,c):face([(x,y,z),(x+w,y,z),(x+w,y+h,z),(x,y+h,z)],c)
front(-4.65,5.95,4.015,9.3,8.1,(80,87,111));front(-4.05,6.55,4.03,8.1,6.9,(150,166,191));front(-3.4,7.2,4.045,6.8,5.6,(208,228,231));front(-2.7,7.85,4.06,5.4,4.3,(240,247,228));front(-1.6,8.7,4.08,3.2,2.6,(255,250,194))
# Cross glazing braces and four corner fasteners.
front(-.12,6.55,4.10,.24,6.9,(173,187,202));front(-4.05,9.85,4.11,8.1,.24,(173,187,202))
for x in [-4.8,4.2]:
 for y in [5.7,13.5]:front(x,y,4.12,.65,.65,(137,128,164))
# Back heat sink fins, status inset and mounting bolts.
for z in [-4.5,-3.2,-1.9,-.6]:box(-4.8,13.95,z,9.6,.45,.5,(100,109,133))
for x in [-5,4]:box(x,.9,2.7,1,.7,1,(100,106,123))
for _,v,c in sorted(faces,key=lambda f:f[0]):d.polygon([p(*q) for q in v],fill=c)
f=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',23);title=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',34)
d.text((40,28),'探照灯式方块 · 模型预览 V1',font=title,fill='#e7ebef');d.text((42,86),'银灰灯体 / 亮黄灯罩 / 双臂俯仰支架 / 白色透镜',font=f,fill='#bac6d5')
d.text((820,300),'阶梯式宽口灯罩',font=f,fill='#dce3eb');d.line((810,335,*p(4,12,4)),fill='#8b99ae',width=2)
d.text((70,390),'背部散热鳍片',font=f,fill='#dce3eb');d.line((250,420,*p(-2,14,-3)),fill='#8b99ae',width=2)
d.text((800,670),'旋转底座与支架',font=f,fill='#dce3eb');d.line((790,690,*p(3,3,1)),fill='#8b99ae',width=2)
d.text((40,840),'外观概念模型 · 约一格占地 · 尚未写入游戏，发光与转向功能未定义',font=f,fill='#a6b4c7')
im.save(Path('design-previews/searchlight/preview-v1.png'))
