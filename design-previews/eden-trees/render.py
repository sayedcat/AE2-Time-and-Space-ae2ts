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
jar=zipfile.ZipFile('C:/Users/19799/.gradle/caches/neoformruntime/artifacts/minecraft_1.21.1_client.jar')
textures={}
for name in ['oak_log','oak_log_top','oak_leaves','grass_block_top']:
 im=Image.open(jar.open('assets/minecraft/textures/block/'+name+'.png')).convert('RGBA')
 if name in ('oak_leaves','grass_block_top'):
  pix=im.load()
  for yy in range(16):
   for xx in range(16):
    r,g,b,alpha=pix[xx,yy];pix[xx,yy]=(r*92//255,g*151//255,b*58//255,alpha)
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
 leaf=m.endswith('leaves');side=textures['oak_leaves' if leaf else 'oak_log'];top=textures['oak_leaves' if leaf else 'oak_log_top']
 for delta,pts,t,sh in [((0,1,0),[(x,y+1,z),(x+1,y+1,z),(x+1,y+1,z+1),(x,y+1,z+1)],top,1),((1,0,0),[(x+1,y+1,z),(x+1,y+1,z+1),(x+1,y,z+1),(x+1,y,z)],side,.8),((0,0,1),[(x+1,y+1,z+1),(x,y+1,z+1),(x,y,z+1),(x+1,y,z+1)],side,.66)]:
  q=(x+delta[0],y+delta[1],z+delta[2])
  if q not in vox:faces.append((x+z+y*.01,pts,t,sh))
for _,p,t,sh in sorted(faces,key=lambda f:f[0]):pasteface(p,t,sh)
d=ImageDraw.Draw(im);font=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',24);title=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',34)
d.rectangle((0,0,W,115),fill='#20332c');d.text((35,20),'伊甸园 · 修复后小树近景',font=title,fill='#eee8d2');d.text((36,72),'实际方块蓝图 + 原版橡木原木 / 橡木树叶贴图',font=font,fill='#c9d5bd')
d.rectangle((0,H-85,W,H),fill='#20332c');d.text((35,H-65),'单方块枝干与不规则树冠 · 离线贴图预览，非游戏截图',font=font,fill='#e1e5d3')
im.convert('RGB').save(out/'oak-fixed-textured.png')
print('voxels',len(vox),'faces',len(faces))

