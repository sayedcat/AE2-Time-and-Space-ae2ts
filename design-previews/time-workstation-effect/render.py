from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
import math
out=Path('design-previews/time-workstation-effect')
src=Image.open('C:/Users/19799/AppData/Local/Temp/codex-clipboard-6801d70d-1338-452f-9931-9323f4ff4f2a.png').convert('RGB').resize((848,539))
# Isolate the existing light circuit pixels, leaving case, glass and terrain untouched.
mask=Image.new('L',src.size);md=ImageDraw.Draw(mask)
md.polygon([(253,48),(647,58),(727,278),(692,463),(251,458),(147,259)],fill=255)
md.polygon([(328,117),(547,128),(558,392),(348,391)],fill=0)
pix=src.load();mp=mask.load();targets=[]
for y in range(src.height):
 for x in range(src.width):
  r,g,b=pix[x,y]
  if mp[x,y] and 112<r<220 and abs(r-g)<16 and b-r<25 and b-r>-14:
   # Dark background near a trace distinguishes narrow white circuitry from broad metal bands.
   dark=0
   for dx,dy in [(4,0),(-4,0),(0,4),(0,-4)]:
    xx=max(0,min(src.width-1,x+dx));yy=max(0,min(src.height-1,y+dy))
    c=pix[xx,yy];dark+=sum(c)<270
   if dark:targets.append((x,y,(r+g+b)/3))
colors=[(248,248,243),(251,224,126),(183,131,226),(251,224,126),(248,248,243)]
f=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',21);title=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',28)
frames=[]
for n in range(80):
 phase=n/80;im=src.copy();ip=im.load()
 for x,y,luma in targets:
  # A diagonal travelling wave: left precedes right, bottom precedes top.
  position=((x-145)/590+(465-y)/420)/2
  local=(phase*1.55-position*.55)%1.55
  alpha=0;col=(248,248,243)
  if local<.76:
   u=local/.76*4;i=min(3,int(u));v=u-i
   col=tuple(round(colors[i][j]*(1-v)+colors[i+1][j]*v) for j in range(3))
   alpha=min(1,local/.09,(.87-local)/.16)*.88
  elif local<.96:alpha=max(0,(.96-local)/.20)*.60
  for_col=tuple(round(pix[x,y][j]*(1-alpha)+col[j]*alpha) for j in range(3));ip[x,y]=for_col
 canvas=Image.new('RGB',(920,705),'#222630');canvas.paste(im,(36,108));d=ImageDraw.Draw(canvas)
 d.text((30,18),'时间科技工作卡 · 大集成工作站特效预览',font=title,fill='#e6eaf0')
 d.text((32,66),'左下 → 右上推进 · 白 → 黄 → 紫 → 黄 → 白 → 渐隐',font=f,fill='#bbc5d3')
 d.text((32,662),'仅插入本模组工作卡时启用 · 截图合成草案，未修改游戏代码',font=f,fill='#bbc5d3')
 frames.append(canvas)
frames[0].save(out/'workstation-wave-v1.gif',save_all=True,append_images=frames[1:],duration=80,loop=0,optimize=False)
frames[30].save(out/'workstation-wave-v1.png')
