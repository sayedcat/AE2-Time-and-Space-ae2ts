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
# Diagonal yellow-to-blue ramp with original stepped shading preserved.
import math
ramp=[(246,208,88),(248,224,135),(231,230,168),(193,224,192),(143,209,212),(94,181,220),(69,141,204)]
brightness={'o':.43,'O':.57,'d':.76,'h':.94,'H':1.07,'W':1.2,'p':.76,'P':.9,'c':.82,'C':1.06}
for y,row in enumerate(rows):
 for x,c in enumerate(row):
  if c=='.':continue
  if c in 'slLg':rgb=tuple(bytes.fromhex(pal[c][1:]))
  else:
   t=max(0,min(1,(x+y-9)/16));index=min(len(ramp)-1,int(t*len(ramp)))
   base=ramp[index];k=brightness.get(c,1)
   rgb=tuple(min(255,round(v*k)) for v in base)
  sprite.putpixel((x,y),rgb+(255,))
sprite.save(out/'truth-fruit-v3.png')
canvas=Image.new('RGB',(1100,760),'#22232b');d=ImageDraw.Draw(canvas)
font=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',23); title=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',34)
d.text((50,30),'真理之果 · 物品外观预览',font=title,fill='#eee9d8')
d.text((52,86),'16 × 16 像素 / 左上金黄 · 中间柔和过渡 · 右下青蓝',font=font,fill='#c3bead')
canvas.paste(sprite.resize((448,448),Image.Resampling.NEAREST),(65,160),sprite.resize((448,448),Image.Resampling.NEAREST))
d.text((630,170),'物品栏尺寸效果',font=font,fill='#eee9d8')
for i,k in enumerate([2,3,4]):
 x=640+i*115;y=238
 d.rectangle((x-6,y-6,x+16*k+6,y+16*k+6),fill='#8b8b8b',outline='#373737',width=3)
 a=sprite.resize((16*k,16*k),Image.Resampling.NEAREST);canvas.paste(a,(x,y),a)
d.text((630,365),'左上金黄色，保留亮面层次',font=font,fill='#c3bead')
d.text((630,407),'中央浅黄 → 浅青逐级过渡',font=font,fill='#c3bead')
d.text((630,449),'右下青蓝色，保留晶纹细节',font=font,fill='#c3bead')
d.text((52,692),'外观草案 V3 · 尚未写入游戏 · 附魔动态光泽待确认后添加',font=font,fill='#b2adbc')
canvas.save(out/'truth-fruit-preview-v3.png')
