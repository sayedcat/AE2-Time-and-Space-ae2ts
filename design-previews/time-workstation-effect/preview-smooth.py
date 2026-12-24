from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
import math
out=Path('design-previews/time-workstation-effect');src=Image.open('C:/Users/19799/AppData/Local/Temp/codex-clipboard-6801d70d-1338-452f-9931-9323f4ff4f2a.png').convert('RGB').resize((742,472))
f=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',20);t=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',28)
a=Image.open('src/main/resources/assets/ae2ts/textures/block/time_workstation/light_light.png').convert('RGBA');w=a.width
# Display the actual light atlas frames beside a screenshot-based placement illustration.
colors=[(249,249,242),(249,222,131),(182,131,223),(249,222,131),(249,249,242)]
mask=Image.new('L',src.size);md=ImageDraw.Draw(mask);md.polygon([(221,42),(566,51),(636,243),(606,405),(220,401),(129,227)],fill=255);md.polygon([(287,102),(479,112),(488,343),(305,342)],fill=0)
points=[]
for y in range(src.height):
 for x in range(src.width):
  r,g,b=src.getpixel((x,y))
  if mask.getpixel((x,y)) and 112<r<220 and abs(r-g)<16 and -14<b-r<25:
   if any(sum(src.getpixel((max(0,min(src.width-1,x+dx)),max(0,min(src.height-1,y+dy)))))<270 for dx,dy in [(4,0),(-4,0),(0,4),(0,-4)]):points.append((x,y))
frames=[]
for n in range(120):
 im=src.copy();px=im.load()
 for x,y in points:
  phase=(n/120-((x-127)/516+(407-y)/367)/2*.36)%1
  brightness=(.5-.5*math.cos(phase*math.tau))**1.15;u=phase*4;i=min(3,int(u));v=u-i;v=v*v*(3-2*v)
  c=[colors[i][j]*(1-v)+colors[i+1][j]*v for j in range(3)];px[x,y]=tuple(round((43,43,61)[j]*(1-brightness)+c[j]*brightness) for j in range(3))
 canvas=Image.new('RGB',(1040,630),'#222630');canvas.paste(im,(20,108));d=ImageDraw.Draw(canvas);d.text((25,20),'时间工作站 · 平滑修正版',font=t,fill='#e6eaf0');d.text((26,65),'白 → 黄 → 紫 → 黄 → 白 · 亮度渐隐 · 连续循环',font=f,fill='#bbc5d3')
 tile=a.crop((0,n*w,w,(n+1)*w)).resize((240,240),Image.Resampling.NEAREST);canvas.paste(tile,(782,170),tile);d.text((785,440),'实际动画贴图',font=f,fill='#bbc5d3');d.text((25,592),'左：截图合成示意  /  右：当前写入的灯纹帧',font=f,fill='#bbc5d3');frames.append(canvas)
frames[0].save(out/'workstation-smooth-v2.gif',save_all=True,append_images=frames[1:],duration=50,loop=0,optimize=False)
