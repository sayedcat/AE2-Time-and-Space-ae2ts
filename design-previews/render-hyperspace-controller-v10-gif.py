from PIL import Image, ImageDraw
import math
from pathlib import Path
p=Path(__file__).parent
src=Image.open(p/'hyperspace-controller-v8-active.png').convert('RGB')
colors=[(239,240,244),(20,21,28),(157,83,215),(87,208,119),(30,52,151),(87,208,119),(157,83,215),(20,21,28)]
frames=[]
for step in range(8):
 for n in range(24):
  progress=n/24
  tex=src.copy()
  for y in range(16):
   for x in range(16):
    rgb=src.getpixel((x,y));v=sum(rgb)/3
    if v<65:continue
    distance=math.hypot(x-7.5,y-7.5)/math.hypot(7.5,7.5)
    u=max(0,min(1,(progress*1.28-distance)/.28));u=u*u*(3-2*u);shade=.67+.33*v/255
    tex.putpixel((x,y),tuple(round((colors[step][k]*(1-u)+colors[(step+1)%8][k]*u)*shade) for k in range(3)))
  frame=Image.new('RGB',(720,390),(34,35,40))
  frame.paste(tex.resize((288,288),Image.Resampling.NEAREST),(24,42))
  # Isometric cube: use inverse affine transforms for each texture face.
  for a,b,d in [((510,24),(666,102),(354,102)),((354,102),(510,180),(354,336)),((510,180),(666,102),(510,414))]:
   ux=(b[0]-a[0])/16;uy=(b[1]-a[1])/16;vx=(d[0]-a[0])/16;vy=(d[1]-a[1])/16;det=ux*vy-uy*vx
   coeff=(vy/det,-vx/det,(-vy*a[0]+vx*a[1])/det,-uy/det,ux/det,(uy*a[0]-ux*a[1])/det)
   rgba=tex.convert('RGBA').transform(frame.size,Image.Transform.AFFINE,coeff,Image.Resampling.NEAREST)
   frame.paste(rgba,(0,0),rgba)
  frames.append(frame)
frames[0].save(p/'hyperspace-controller-v10-full-color-cycle.gif',save_all=True,append_images=frames[1:],duration=125,loop=0,optimize=True,disposal=2)
print('Saved',len(frames),'frames')
