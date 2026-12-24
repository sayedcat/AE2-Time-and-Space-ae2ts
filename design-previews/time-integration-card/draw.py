from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
out=Path('design-previews/time-integration-card')
a=Image.new('RGBA',(16,16));d=ImageDraw.Draw(a)
# Match the reference family: compact grey card, inset socket and bottom contact bank.
d.rectangle((1,0,14,15),fill='#42464b');d.line((1,0,14,0),fill='#d2d6d8');d.line((1,0,1,15),fill='#bbc0c4')
d.rectangle((2,1,13,14),fill='#858b91');d.line((2,1,13,1),fill='#aeb5bb');d.line((13,2,13,14),fill='#656b73')
d.rectangle((3,2,12,11),fill='#555e69');d.rectangle((4,3,11,10),fill='#a6adb6')
d.line((4,3,11,3),fill='#ccd2d7');d.line((4,4,4,9),fill='#c0c7ce');d.line((5,10,11,10),fill='#747d8b')
# Clock-chip glyph, deliberately readable at inventory size.
d.line([(6,4),(9,4),(10,5),(10,8),(9,9),(6,9),(5,8),(5,5),(6,4)],fill='#5b6a7b')
d.line([(7,5),(7,7),(9,7)],fill='#e6f3ed');d.point((7,7),fill='#5ae0df')
for y in [4,8]:
 d.point((2,y),fill='#86d8e1');d.point((13,y),fill='#b0a0db')
d.line((4,12,11,12),fill='#4c657b')
for x in range(4,12,2):
 d.line((x,13,x,15),fill='#65c7df' if x<8 else '#a39bdb')
a.save(out/'time-integration-work-card-v1.png')
im=Image.new('RGB',(1060,680),'#25272e');dr=ImageDraw.Draw(im)
f=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',23);t=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',33)
dr.text((38,28),'时间科技大集成工作卡 · 外观预览',font=t,fill='#e6e9ee')
dr.text((40,86),'16×16 像素 / 灰色卡框 · 时钟芯片 · 青蓝与淡紫触点',font=f,fill='#b4bfcc')
b=a.resize((384,384),Image.Resampling.NEAREST);im.paste(b,(75,185),b)
dr.text((600,190),'物品栏效果',font=f,fill='#e6e9ee')
for i,k in enumerate([2,3,4]):
 x=600+i*110;y=265;dr.rectangle((x-5,y-5,x+16*k+5,y+16*k+5),fill='#8b8b8b',outline='#393b42',width=3)
 b=a.resize((16*k,16*k),Image.Resampling.NEAREST);im.paste(b,(x,y),b)
for i,text in enumerate(['沿用参考工作卡的边框和底部触点','中央时钟芯片表示时间科技','两侧青蓝 / 淡紫指示灯']):dr.text((565,410+i*45),text,font=f,fill='#b4bfcc')
dr.text((40,625),'外观草案 V1 · 尚未写入游戏',font=f,fill='#939eaf')
im.save(out/'time-integration-work-card-preview-v1.png')
