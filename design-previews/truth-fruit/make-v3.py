from pathlib import Path
p=Path('design-previews/truth-fruit/draw-preview-v2.py')
s=p.read_text(encoding='utf-8')
a=s.index('for y,row in enumerate(rows):');b=s.index("sprite.save",a)
s=s[:a]+'''# Diagonal yellow-to-blue ramp with original stepped shading preserved.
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
''' +s[b:]
s=s.replace('truth-fruit-v2.png','truth-fruit-v3.png').replace('truth-fruit-preview-v2.png','truth-fruit-preview-v3.png')
s=s.replace('银白果实 · 时间水晶青蓝 · 紫色晶化阴影','左上金黄 · 中间柔和过渡 · 右下青蓝')
s=s.replace('银灰轮廓，呼应本模组外壳','左上金黄色，保留亮面层次').replace('中央青蓝晶纹，呼应时间水晶','中央浅黄 → 浅青逐级过渡').replace('银白高光，淡紫色晶化下缘','右下青蓝色，保留晶纹细节').replace('外观草案 V2','外观草案 V3')
Path('design-previews/truth-fruit/draw-preview-v3.py').write_text(s,encoding='utf-8')
