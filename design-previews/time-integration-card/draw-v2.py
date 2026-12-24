from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
out=Path('design-previews/time-integration-card')
src=Image.open('C:/Users/19799/AppData/Local/Temp/codex-clipboard-3955662a-afe6-4c1d-b0f9-9544dbda6a03.png').convert('RGBA')
# First card is a 16px sprite displayed at 4x, starting at x=3,y=10.
a=src.crop((3,10,67,74)).resize((16,16),Image.Resampling.NEAREST)
a.save(out/'reference-blank-card.png')
d=ImageDraw.Draw(a)
# Restrained hourglass on the existing untouched flat centre.
d.line((6,4,10,4),fill='#626b76');d.line((6,10,10,10),fill='#626b76')
d.line([(6,5),(7,6),(8,7),(9,6),(10,5)],fill='#747e89')
d.line([(6,9),(7,8),(8,7),(9,8),(10,9)],fill='#747e89')
d.line((7,5,9,5),fill='#b8d7dd');d.point((8,6),fill='#8bd1de');d.point((8,8),fill='#8bd1de');d.line((7,9,9,9),fill='#b8d7dd')
a.save(out/'time-integration-work-card-v2.png')
im=Image.new('RGB',(940,620),'#25272e');dr=ImageDraw.Draw(im);f=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',23);t=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',31)
dr.text((35,25),'时间科技大集成工作卡 · V2',font=t,fill='#e3e6ea');dr.text((36,80),'直接使用第一张空白卡，只添加中央沙漏标识',font=f,fill='#b7c1cd')
b=a.resize((384,384),Image.Resampling.NEAREST);im.paste(b,(55,155),b)
dr.text((560,190),'物品栏效果',font=f,fill='#e3e6ea')
for i,k in enumerate([2,3,4]):
 x=560+i*105;y=275;b=a.resize((16*k,16*k),Image.Resampling.NEAREST);im.paste(b,(x,y),b)
dr.text((35,565),'保留原卡边框、底部蓝色触点与灰色明暗 · 尚未写入',font=f,fill='#b7c1cd');im.save(out/'time-integration-work-card-preview-v2.png')
