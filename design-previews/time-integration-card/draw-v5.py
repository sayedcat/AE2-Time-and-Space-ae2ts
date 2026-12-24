from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
out=Path('design-previews/time-integration-card')
a=Image.open(out/'reference-blank-card.png').convert('RGBA');d=ImageDraw.Draw(a)
original_draw=d
class ShiftedDraw:
 def line(self,xy,**kw):
  if isinstance(xy[0],tuple):xy=[(x,y-1) for x,y in xy]
  else:xy=(xy[0],xy[1]-1,xy[2],xy[3]-1)
  original_draw.line(xy,**kw)
 def point(self,xy,**kw):original_draw.point((xy[0],xy[1]-1),**kw)
d=ShiftedDraw()
# Compact clock fits the original blank panel without altering the reference frame.
d.line([(6,4),(9,4),(11,6),(11,8),(9,10),(6,10),(4,8),(4,6),(6,4)],fill='#70757b',width=1)
d.line([(6,5),(9,5)],fill='#c4c7ca');d.line((5,6,5,8),fill='#858b91');d.line((10,6,10,8),fill='#c1c4c7');d.line((6,9,9,9),fill='#c4c7ca')
d.line([(7,5),(7,7),(9,7)],fill='#686f77');d.point((7,7),fill='#767d84');d.point((8,4),fill='#777e85');d.point((4,7),fill='#7b8289');d.point((11,7),fill='#bcc0c4')
d.line((8,5,8,6),fill='#c4c7ca');d.line((8,8,9,8),fill='#c4c7ca')
a.save(out/'time-integration-work-card-v5.png')
im=Image.new('RGB',(940,620),'#25272e');dr=ImageDraw.Draw(im);f=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',23);t=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',31)
dr.text((35,25),'时间科技大集成工作卡 · V5',font=t,fill='#e3e6ea');dr.text((36,80),'原空白卡底板 / 灰色凹刻钟盘 · 灰色指针 · 浅色槽沿',font=f,fill='#b7c1cd')
b=a.resize((384,384),Image.Resampling.NEAREST);im.paste(b,(55,155),b)
dr.text((560,190),'物品栏效果',font=f,fill='#e3e6ea')
for i,k in enumerate([2,3,4]):
 x=560+i*105;y=275;b=a.resize((16*k,16*k),Image.Resampling.NEAREST);im.paste(b,(x,y),b)
dr.text((35,565),'保留原卡边框与蓝色触点 · 尚未写入游戏',font=f,fill='#b7c1cd');im.save(out/'time-integration-work-card-preview-v5.png')
