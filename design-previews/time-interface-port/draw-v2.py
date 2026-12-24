from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
p=Path('design-previews/time-interface-port');a=Image.new('RGBA',(16,16),'#85889a');d=ImageDraw.Draw(a)
d.rectangle((1,1,14,14),fill='#bdc1cd');d.line((1,1,14,1),fill='#e2e3e9');d.line((1,1,1,14),fill='#d9dce4');d.line((2,14,14,14),fill='#626679');d.line((14,2,14,14),fill='#72768a')
# Inset segmented AE-like casing; dark corner joints.
for x,y in [(2,2),(12,2),(2,12),(12,12)]:
 d.rectangle((x,y,x+1,y+1),fill='#858a9f');d.point((x,y),fill='#a9b0c0')
d.rectangle((4,3,11,12),fill='#6d738b');d.rectangle((3,4,12,11),fill='#6d738b');d.rectangle((4,4,11,11),fill='#323b50')
# Four short recessed channels with white-to-time-blue accents.
for box in [(7,1,8,3),(7,12,8,14),(1,7,3,8),(12,7,14,8)]:d.rectangle(box,fill='#7a8399')
for x,y in [(7,2),(7,12),(2,7),(12,7)]:d.rectangle((x,y,x+1,y+1),fill='#8fcddc')
# Constraint-like square rim, broken at the corners, surrounding a dark aperture.
d.line([(6,4),(10,4),(11,5),(11,9)],fill='#b8e8ed');d.line([(4,6),(4,10),(5,11),(9,11)],fill='#71a9c5')
d.line((5,5,9,5),fill='#718ca8');d.line((10,6,10,10),fill='#9b95bd');d.line((6,10,9,10),fill='#5c7799')
d.rectangle((6,6,9,9),fill='#242c3d')
# Engraved two-hand marker on the aperture instead of a MEK dark socket.
d.line([(7,6),(7,8),(9,8)],fill='#96cbd5');d.point((7,8),fill='#edf3ed')
a.save(p/'time-interface-port-v2.png')
im=Image.new('RGB',(1060,710),'#242832');dr=ImageDraw.Draw(im);f=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',22);t=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',32)
dr.text((35,25),'时间接口端口 · 独立外观 V2',font=t,fill='#e3e9ed');dr.text((36,82),'银灰分层外壳 / 青蓝约束接口 / 中央钟针刻纹',font=f,fill='#b6c4d1')
b=a.resize((416,416),Image.Resampling.NEAREST);im.paste(b,(65,165),b)
dr.text((610,185),'缩小效果',font=f,fill='#e3e9ed')
for i,k in enumerate([2,3,4]):
 b=a.resize((16*k,16*k),Image.Resampling.NEAREST);im.paste(b,(610+i*110,265),b)
for i,text in enumerate(['四角接缝与阶梯式边框','四向青蓝连接，中央深色接口','沿用本模组银灰、青蓝与淡紫配色']):dr.text((560,420+i*45),text,font=f,fill='#b6c4d1')
dr.text((35,655),'16×16 像素贴图草案 · 尚未写入游戏',font=f,fill='#a5b3c5');im.save(p/'preview-v2.png')
