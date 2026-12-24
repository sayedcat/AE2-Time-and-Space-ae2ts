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
# Simplified blocky construction with ME-interface-like dark seams and pale rims.
box(-6,0,-5,12,1.7,10,(60,60,72));box(-5.5,.4,-4.5,11,1.5,9,(202,204,213))
box(-3,1.9,-2,6,2,4,(65,65,78));box(-2.5,2,-1.5,5,2.2,3,(183,187,201))
for x in [-4.8,3.5]:
 box(x,3,-1,1.5,5.5,3,(55,55,67));box(x+.2,3.3,-.7,1.1,5.1,2.4,(202,204,213))
box(-4.8,6,-4.5,9.6,8,8,(53,53,65))
box(-4.3,6.5,-4,8.6,7,7,(180,184,199))
# Broad monochrome frame, no bolts, fins or fine glazing bars.
box(-5.2,5.6,3.1,10.4,8.8,1,(49,49,60))
box(-4.7,6.1,4.1,9.4,7.8,.35,(222,223,229))
def front(x,y,z,w,h,c):face([(x,y,z),(x+w,y,z),(x+w,y+h,z),(x,y+h,z)],c)
front(-3.9,6.9,4.46,7.8,6.2,(83,87,105))
front(-3.25,7.55,4.47,6.5,4.9,(184,209,217))
front(-2.5,8.3,4.48,5,3.4,(239,242,219))
for _,v,c in sorted(faces,key=lambda f:f[0]):d.polygon([p(*q) for q in v],fill=c)
f=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',23);title=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',34)
d.text((40,28),'探照灯式方块 · 模型预览 V2',font=title,fill='#e7ebef');d.text((42,86),'简化方块造型 / ME 接口式黑白边框 / 浅色灯面',font=f,fill='#bac6d5')
d.text((40,840),'外观概念模型 · 约一格占地 · 尚未写入游戏，发光与转向功能未定义',font=f,fill='#a6b4c7')
im.save(Path('design-previews/searchlight/preview-v2.png'))
