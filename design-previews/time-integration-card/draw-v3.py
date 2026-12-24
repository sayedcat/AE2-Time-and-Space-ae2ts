from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
out=Path('design-previews/time-integration-card')
a=Image.open(out/'reference-blank-card.png').convert('RGBA');d=ImageDraw.Draw(a)
# Compact clock fits the original blank panel without altering the reference frame.
d.line([(6,4),(9,4),(11,6),(11,8),(9,10),(6,10),(4,8),(4,6),(6,4)],fill='#626c7c',width=1)
d.line([(6,5),(9,5)],fill='#dce9eb');d.line((5,6,5,8),fill='#b8c9d1');d.line((10,6,10,8),fill='#9d96c4');d.line((6,9,9,9),fill='#919cba')
d.line([(7,5),(7,7),(9,7)],fill='#77d7e1');d.point((7,7),fill='#eefcf6');d.point((8,4),fill='#bdc9df');d.point((4,7),fill='#a4e1e3');d.point((11,7),fill='#c1ade0')
a.save(out/'time-integration-work-card-v3.png')
im=Image.new('RGB',(940,620),'#25272e');dr=ImageDraw.Draw(im);f=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',23);t=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',31)
dr.text((35,25),'时间科技大集成工作卡 · V3',font=t,fill='#e3e6ea');dr.text((36,80),'原空白卡底板 / 银灰钟盘 · 青蓝指针 · 淡紫刻度',font=f,fill='#b7c1cd')
b=a.resize((384,384),Image.Resampling.NEAREST);im.paste(b,(55,155),b)
dr.text((560,190),'物品栏效果',font=f,fill='#e3e6ea')
for i,k in enumerate([2,3,4]):
 x=560+i*105;y=275;b=a.resize((16*k,16*k),Image.Resampling.NEAREST);im.paste(b,(x,y),b)
dr.text((35,565),'保留原卡边框与蓝色触点 · 尚未写入游戏',font=f,fill='#b7c1cd');im.save(out/'time-integration-work-card-preview-v3.png')
