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
'..oHWWHHchhhdo..',
'..oHHHhcCchddo..',
'..ohhhcCWccdpo..',
'...ohhcCcddpo...',
'...odddddppo....',
'....oppPppo.....',
'.....oooo.......',
'................']
pal={'s':'#645044','l':'#586e4c','L':'#9aaf6b','g':'#718854','o':'#414856','O':'#697485','d':'#8295a7','h':'#b9d3d8','H':'#deece8','W':'#f5fff4','p':'#777ba7','P':'#aaa7cf','c':'#497c95','C':'#79d5dd'}
sprite=Image.new('RGBA',(16,16))
for y,row in enumerate(rows):
 for x,c in enumerate(row):
  if c!='.':sprite.putpixel((x,y),tuple(bytes.fromhex(pal[c][1:]))+(255,))
sprite.save(out/'truth-fruit-v2.png')
canvas=Image.new('RGB',(1100,760),'#22232b');d=ImageDraw.Draw(canvas)
font=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',23); title=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',34)
d.text((50,30),'真理之果 · 物品外观预览',font=title,fill='#eee9d8')
d.text((52,86),'16 × 16 像素 / 银白果实 · 时间水晶青蓝 · 紫色晶化阴影',font=font,fill='#c3bead')
canvas.paste(sprite.resize((448,448),Image.Resampling.NEAREST),(65,160),sprite.resize((448,448),Image.Resampling.NEAREST))
d.text((630,170),'物品栏尺寸效果',font=font,fill='#eee9d8')
for i,k in enumerate([2,3,4]):
 x=640+i*115;y=238
 d.rectangle((x-6,y-6,x+16*k+6,y+16*k+6),fill='#8b8b8b',outline='#373737',width=3)
 a=sprite.resize((16*k,16*k),Image.Resampling.NEAREST);canvas.paste(a,(x,y),a)
d.text((630,365),'银灰轮廓，呼应本模组外壳',font=font,fill='#c3bead')
d.text((630,407),'中央青蓝晶纹，呼应时间水晶',font=font,fill='#c3bead')
d.text((630,449),'银白高光，淡紫色晶化下缘',font=font,fill='#c3bead')
d.text((52,692),'外观草案 V2 · 尚未写入游戏 · 附魔动态光泽待确认后添加',font=font,fill='#b2adbc')
canvas.save(out/'truth-fruit-preview-v2.png')
