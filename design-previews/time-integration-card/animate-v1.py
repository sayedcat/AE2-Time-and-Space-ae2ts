from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
import math
p=Path('design-previews/time-integration-card');base=Image.open(p/'time-integration-work-card-v10.png').convert('RGBA');blank=Image.open(p/'reference-blank-card.png').convert('RGBA');frames=[];sprites=[]
f=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',23);title=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',31)
for n in range(64):
 a=base.copy();d=ImageDraw.Draw(a)
 # Restore only interior, then redraw fixed engraved dial and rotating hands.
 for y in range(4,8):
  for x in range(6,10):a.putpixel((x,y),blank.getpixel((x,y)))
 angle=n/64*math.tau-math.pi/2
 for theta,length in [(angle,2.4),(angle/12-1.35,1.5)]:
  end=(round(7+math.cos(theta)*length),round(6+math.sin(theta)*length))
  d.line([(7,6),end],fill='#686f77',width=1)
 d.point((7,6),fill='#81878e')
 # Soft pulses preserve the white / blue / Lux yellow / purple scheme.
 colors=[(238,238,238),(107,189,237),(245,237,204),(186,160,223)]
 for j,(x,y) in enumerate([(2,4),(12,4),(2,8),(12,8)]):
  pulse=.77+.23*max(0,math.cos(n/64*math.tau-j*math.pi/2))**4
  for dx,k in [(0,1),(1,.78)]:a.putpixel((x+dx,y),tuple(round(c*pulse*k) for c in colors[j])+(255,))
 for y in range(12,16):
  for x in range(4,12):
   c=base.getpixel((x,y));pulse=.92+.08*math.sin(n/64*math.tau-x*.5)
   a.putpixel((x,y),tuple(round(v*pulse) for v in c[:3])+(255,))
 sprites.append(a)
 im=Image.new('RGB',(940,620),'#25272e');dr=ImageDraw.Draw(im)
 dr.text((35,25),'时间科技大集成工作卡 · 动画预览',font=title,fill='#e3e6ea');dr.text((36,80),'灰色指针转动 / 四侧指示条依次微亮 / 金黄触点呼吸',font=f,fill='#b7c1cd')
 for x,y,k in [(55,155,24),(560,275,2),(665,275,3),(770,275,4)]:
  b=a.resize((16*k,16*k),Image.Resampling.NEAREST);im.paste(b,(x,y),b)
 dr.text((560,190),'物品栏效果',font=f,fill='#e3e6ea');dr.text((35,565),'物品栏动态贴图草案 · 尚未写入游戏',font=f,fill='#b7c1cd');frames.append(im)
frames[0].save(p/'time-integration-work-card-animation-v1.gif',save_all=True,append_images=frames[1:],duration=100,loop=0,optimize=False)
sheet=Image.new('RGBA',(16,1024))
for i,a in enumerate(sprites):sheet.paste(a,(0,i*16))
sheet.save(p/'time-integration-work-card-animation-v1-strip.png')
