from PIL import Image,ImageDraw,ImageFont
import gzip,json,zipfile,math
from pathlib import Path
out=Path('design-previews/eden-trees')
a=json.load(gzip.open('src/main/resources/ae2ts/blueprints/eden.json.gz'))
vox={}
for x,y,z,X,Y,Z,m in a:
 if m not in ('minecraft:oak_log','minecraft:oak_leaves'):continue
 if X<=-133 or x>=-103 or Z<=-95 or z>=-65:continue
 for xx in range(max(x,-133),min(X,-103)):
  for yy in range(y,Y):
   for zz in range(max(z,-95),min(Z,-65)):vox[xx+118,yy,zz+80]=m
# Isolate the component attached to this tree base; exclude clipped neighbouring canopy.
seed=min(vox,key=lambda p:p[0]*p[0]+p[2]*p[2]+p[1]*p[1])
seen={seed};todo=[seed]
while todo:
 x,y,z=todo.pop()
 for q in [(x+1,y,z),(x-1,y,z),(x,y+1,z),(x,y-1,z),(x,y,z+1),(x,y,z-1)]:
  if q in vox and q not in seen:seen.add(q);todo.append(q)
vox={p:m for p,m in vox.items() if p in seen}
# Preview revision: buttress flare, winding surface roots and buried tapered tips.
import random
rr=random.Random(72)
for y in range(-2,8):
 radius=1.8+max(0,5-y)*.33
 for x in range(-5,6):
  for z in range(-5,6):
   if (x-.3*y)**2+z*z<radius*radius:vox[x,y,z]='minecraft:oak_log'
for j in range(8):
 angle=j*math.tau/8+.16
 length=rr.uniform(8,13)
 for step in range(48):
  t=step/47;a=angle+math.sin(t*3+j)*.15
  cx=round(math.cos(a)*length*t);cz=round(math.sin(a)*length*t)
  cy=round(1.8*(1-t)-2.5*t*t)
  radius=max(.45,2.0*(1-t))
  for dx in range(-2,3):
   for dz in range(-2,3):
    for dy in range(-1,2):
     if dx*dx+dz*dz+dy*dy<=radius*radius:vox[cx+dx,cy+dy,cz+dz]='minecraft:oak_log'
# Ground reveals surface roots while hiding the buried ends.
for x in range(-16,17):
 for z in range(-16,17):
  if (x*x+z*z)<255:
   if vox.get((x,-1,z))!='minecraft:oak_log':vox[x,-1,z]='minecraft:grass_block'
vox={p:m for p,m in vox.items() if p[1]>=-1}
# A connected crown with a broad lower shoulder and a gently asymmetric rising top.
vox={p:m for p,m in vox.items() if m!='minecraft:oak_leaves'}
lobes=[(-4,25,0,10,5,8),(5,27,1,10,6,9),(0,31,-2,10,6,8),(-3,35,-1,7,5,7),(7,30,2,7,4,7),(-9,27,1,6,4,6)]
for cx,cy,cz,rx,ry,rz in lobes:
 for x in range(cx-rx,cx+rx+1):
  for y in range(cy-ry,cy+ry+1):
   for z in range(cz-rz,cz+rz+1):
    edge=((x-cx)/rx)**2+((y-cy)/ry)**2+((z-cz)/rz)**2
    noise=math.sin(x*1.7+z*.8)*math.cos(y*1.3+z)*.055
    if edge<.97+noise and (x,y,z) not in vox:vox[x,y,z]='minecraft:oak_leaves'
jar=zipfile.ZipFile('C:/Users/19799/.gradle/caches/neoformruntime/artifacts/minecraft_1.21.1_client.jar')
textures={}
for name in ['oak_log','oak_log_top','oak_leaves','grass_block_top']:
 im=Image.open(jar.open('assets/minecraft/textures/block/'+name+'.png')).convert('RGBA')
 if name in ('oak_leaves','grass_block_top'):
  pix=im.load()
  for yy in range(16):
   for xx in range(16):
    r,g,b,alpha=pix[xx,yy];pix[xx,yy]=(r*92//255,g*151//255,b*58//255,alpha)
 if name=='oak_leaves':
  # Fast-leaf backing avoids the offline renderer's exaggerated see-through speckle.
  backing=Image.new('RGBA',im.size,(45,78,27,255));backing.alpha_composite(im);im=backing
 textures[name]=im
W,H=1350,1150
im=Image.new('RGBA',(W,H),'#cbdad0');d=ImageDraw.Draw(im)
scale=14
ox,oy=680,920
def proj(p):
 x,y,z=p;return (ox+(x-z)*scale,oy+(x+z)*scale*.48-y*scale)
def pasteface(points,texture,shade):
 p0,p1,p2,p3=[proj(p) for p in points]
 x0=math.floor(min(p[0] for p in (p0,p1,p2,p3)));y0=math.floor(min(p[1] for p in (p0,p1,p2,p3)))
 x1=math.ceil(max(p[0] for p in (p0,p1,p2,p3)));y1=math.ceil(max(p[1] for p in (p0,p1,p2,p3)))
 ux=(p1[0]-p0[0])/16;uy=(p1[1]-p0[1])/16;vx=(p3[0]-p0[0])/16;vy=(p3[1]-p0[1])/16;det=ux*vy-uy*vx
 A=vy/det;B=-vx/det;D=-uy/det;E=ux/det
 C=A*(x0-p0[0])+B*(y0-p0[1]);F=D*(x0-p0[0])+E*(y0-p0[1])
 t=texture.copy()
 if shade!=1:
  t=Image.merge('RGBA',tuple(t.getchannel(c).point(lambda n:int(n*shade)) for c in range(3))+(t.getchannel('A'),))
 tile=t.transform((x1-x0,y1-y0),Image.Transform.AFFINE,(A,B,C,D,E,F),Image.Resampling.NEAREST)
 im.alpha_composite(tile,(x0,y0))
faces=[]
for (x,y,z),m in vox.items():
 leaf=m.endswith('leaves');side=textures['grass_block_top' if m.endswith('grass_block') else 'oak_leaves' if leaf else 'oak_log'];top=textures['grass_block_top' if m.endswith('grass_block') else 'oak_leaves' if leaf else 'oak_log_top']
 for delta,pts,t,sh in [((0,1,0),[(x,y+1,z),(x+1,y+1,z),(x+1,y+1,z+1),(x,y+1,z+1)],top,1),((1,0,0),[(x+1,y+1,z),(x+1,y+1,z+1),(x+1,y,z+1),(x+1,y,z)],side,.8),((0,0,1),[(x+1,y+1,z+1),(x,y+1,z+1),(x,y,z+1),(x+1,y,z+1)],side,.66)]:
  q=(x+delta[0],y+delta[1],z+delta[2])
  if q not in vox:faces.append((x+z+y*.01,pts,t,sh))
for _,p,t,sh in sorted(faces,key=lambda f:f[0]):pasteface(p,t,sh)
d=ImageDraw.Draw(im);font=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',24);title=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',34)
d.rectangle((0,0,W,115),fill='#20332c');d.text((35,20),'伊甸园 · 连贯树冠预览',font=title,fill='#eee8d2');d.text((36,72),'树冠修改草案 + 原版橡木材质 · 尚未写入游戏',font=font,fill='#c9d5bd')
d.rectangle((0,H-85,W,H),fill='#20332c');d.text((35,H-65),'连贯叶冠 · 不对称轮廓 · 保留地表根系 · 离线贴图预览，非游戏截图',font=font,fill='#e1e5d3')
im.convert('RGB').save(out/'oak-canopy-preview-v3.png')
print('voxels',len(vox),'faces',len(faces))

