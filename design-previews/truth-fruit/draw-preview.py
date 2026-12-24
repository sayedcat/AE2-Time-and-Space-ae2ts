from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
import zipfile
out=Path('design-previews/truth-fruit')
# Deliberately drawn sixteen-pixel item, vanilla-sized clusters and stepped outline.
rows=[
'................',
'........ss......',
'.......slLg.....',
'.......sLg......',
'....ooooOooo....',
'...odHHhHhhdo...',
'..odHWWWHhhhdo..',
'..oHWWWHHhhhdo..',
'..oHWWHHhhhhdo..',
'..oHHHhhhhdddo..',
'..ohhhhhhdddpo..',
'...ohhhhdddpo...',
'...odddddppo....',
'....oppPppo.....',
'.....oooo.......',
'................']
pal={'s':'#645044','l':'#586e4c','L':'#9aaf6b','g':'#718854','o':'#73634f','O':'#87754f','d':'#baa574','h':'#ded09b','H':'#f1e8c3','W':'#fffbed','p':'#aaa0b9','P':'#cbc0d7'}
sprite=Image.new('RGBA',(16,16))
for y,row in enumerate(rows):
 for x,c in enumerate(row):
  if c!='.':sprite.putpixel((x,y),tuple(bytes.fromhex(pal[c][1:]))+(255,))
sprite.save(out/'truth-fruit-v1.png')
canvas=Image.new('RGB',(1100,760),'#22232b');d=ImageDraw.Draw(canvas)
font=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',23); title=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',34)
d.text((50,30),'真理之果 · 物品外观预览',font=title,fill='#eee9d8')
d.text((52,86),'16 × 16 像素 / 象牙白果实 · 淡金阴影 · 淡紫反光',font=font,fill='#c3bead')
canvas.paste(sprite.resize((448,448),Image.Resampling.NEAREST),(65,160),sprite.resize((448,448),Image.Resampling.NEAREST))
d.text((630,170),'物品栏尺寸效果',font=font,fill='#eee9d8')
for i,k in enumerate([2,3,4]):
 x=640+i*115;y=238
 d.rectangle((x-6,y-6,x+16*k+6,y+16*k+6),fill='#8b8b8b',outline='#373737',width=3)
 a=sprite.resize((16*k,16*k),Image.Resampling.NEAREST);canvas.paste(a,(x,y),a)
d.text((630,365),'保留原版苹果的像素轮廓',font=font,fill='#c3bead')
d.text((630,407),'顶部青绿叶，金棕色果梗',font=font,fill='#c3bead')
d.text((630,449),'低饱和紫色点缀下缘',font=font,fill='#c3bead')
d.text((52,692),'外观草案 V1 · 尚未写入游戏 · 附魔动态光泽待确认后添加',font=font,fill='#b2adbc')
canvas.save(out/'truth-fruit-preview-v1.png')
