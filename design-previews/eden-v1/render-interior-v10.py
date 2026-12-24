from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
import math,random
random.seed(42)
im=Image.new('RGB',(1500,980),'#cbdcce');d=ImageDraw.Draw(im)
# Hand-built voxel concept, orthographic interior cutaway.
ox,oy=770,495;scale=5.7
STRUCTURE_SCALE=160/46
faces=[]
def project(x,y,z):return (ox+(x-z)*scale,oy+(x+z)*scale*.45-y*scale)
def poly(v,c):faces.append((sum(x+z+y*.05 for x,y,z in v)/len(v),v,c))
def box(x,y,z,w,h,dep,c):
 def shade(k):return tuple(int(a*k) for a in c)
 poly([(x,y+h,z),(x+w,y+h,z),(x+w,y+h,z+dep),(x,y+h,z+dep)],c)
 poly([(x,y,z+dep),(x+w,y,z+dep),(x+w,y+h,z+dep),(x,y+h,z+dep)],shade(.72))
 poly([(x+w,y,z),(x+w,y,z+dep),(x+w,y+h,z+dep),(x+w,y+h,z)],shade(.85))
for x in range(-42,43,2):
 for z in range(-35,36,2):
  stream=abs(z-7*math.sin(x*.055))<4
  path=abs(z-19)<3 or abs(x+24)<2
  box(x,-3,z,2,3 if not stream else 2,2,(57,91,205) if stream else random.choice([(119,119,119),(130,130,130),(140,140,140)]) if path else random.choice([(117,150,83),(128,159,91),(139,167,97)]))
# Grass-block caps close both river ends without changing the other scenery.
for x in [-42,-40,40,42]:
 for z in range(-35,36,2):
  if abs(z-7*math.sin(x*.055))<4:box(x,-3,z,2,3,2,(128,159,91))
# Central spring and stone basin rim.
for x in range(-10,11,2):
 for z in range(-11,10,2):
  rr=math.hypot(x,z+3)
  if rr<9:box(x,0,z,2,.5,2,(57,91,205))
  if 8<rr<11:box(x,0,z,2,1.3,2,(160,185,210))
# Stone footbridge with short balustrade, individual stairs.
for x in range(13,23):
 for z in range(-5,10):
  h=2+max(0,3-abs(z-2)*.5)
  box(x,0,z,1,h,1,(160,185,210))
for x in [13,22]:
 for z in range(-5,10,3):box(x,3,z,1,3,1,(160,185,210))
# Individual log and leaf voxels, with exposed branch structure.
wood={};leaves={}
life_wood=set()
life_leaves=set()
def logline(start,end,radius):
 steps=int(math.dist(start,end)*2)+1
 for i in range(steps+1):
  t=i/steps;cx,cy,cz=[start[k]+(end[k]-start[k])*t for k in range(3)];r=max(.45,radius*(1-t*.65))
  for dx in range(-math.ceil(r),math.ceil(r)+1):
   for dz in range(-math.ceil(r),math.ceil(r)+1):
    if dx*dx+dz*dz<=r*r+.3:wood[(round(cx)+dx,round(cy),round(cz)+dz)]=random.choice([(101,81,50),(110,89,55),(119,96,59)])
def crown(cx,cy,cz,r,gold=False):
 for x in range(-r,r+1):
  for y in range(-max(2,r//2),max(2,r//2)+1):
   for z in range(-r,r+1):
    norm=x*x/(r*r)+y*y/(max(2,r*.65)**2)+z*z/(r*r)
    if norm<.88+random.random()*.22 and random.random()>.09:
     palette=[(69,111,42),(81,125,48),(92,136,55),(105,146,62)] if gold else [(58,101,36),(68,115,42),(79,127,47),(91,139,52)]
     leaves[(round(cx)+x,round(cy)+y,round(cz)+z)]=random.choice(palette)
def tree(x,z,h=12,gold=False):
 giant=gold;lean=random.choice([-1,1]);bend=3 if giant else 1.6
 # Rising curved trunk, not a uniform straight pillar.
 logline((x,0,z),(x-lean*bend,h*.32,z+1),3 if giant else 1)
 logline((x-lean*bend,h*.32,z+1),(x+lean*bend*.6,h*.7,z-.5),2 if giant else .7)
 logline((x+lean*bend*.6,h*.7,z-.5),(x+lean*2,h*1.1,z-1),1 if giant else .45)
 for i in range(7 if giant else 4):
  a=i*2.399;length=7 if giant else 2.5
  logline((x,2,z),(x+math.cos(a)*length,0,z+math.sin(a)*length),1.2 if giant else .45)
 # Distinct rising boughs: gaps reveal the branching and break the flat canopy silhouette.
 count=10 if giant else 5
 for i in range(count):
  a=i*2.399+.3;length=(10+i%3*2.5) if giant else 3+i%3
  cy=h*(.66+.14*(i%3));end=(x+math.cos(a)*length,cy,z+math.sin(a)*length)
  mid=(x+math.cos(a)*length*.5,h*(.46+.09*(i%3)),z+math.sin(a)*length*.5)
  logline((x,h*.35,z),mid,1.5 if giant else .6);logline(mid,end,.8 if giant else .4)
  for j in range(3 if giant else 2):
   aa=a+(j-1)*.5;tip=(end[0]+math.cos(aa)*(3 if giant else 1),end[1]+2+j*1.5,end[2]+math.sin(aa)*(3 if giant else 1))
   logline(end,tip,.5);crown(*tip,random.choice([4,5,6]) if giant else random.choice([2,3]),gold)
 crown(x+lean*2,h*1.12,z-1,6 if giant else 3,gold)
for x,z in [(-34,-23),(-23,-25),(31,-23),(35,-8),(-35,10),(-32,29),(28,28),(37,19)]:tree(x,z,random.randrange(10,16))
life_wood_before=set(wood)
# A single ancient spreading tree, built around a coherent asymmetric crown.
x,z=0,-21
for start,end,r in [((0,0,-21),(-3,10,-20),3.4),((-3,10,-20),(0,22,-21),2.7),((0,22,-21),(2,35,-23),1.5)]:logline(start,end,r)
for i in range(9):
 a=i*2.399;length=7+i%3
 logline((0,3,-21),(math.cos(a)*length,0,-21+math.sin(a)*length),1.6)
for i in range(8):
 a=i*2.399;length=10+i%3*2
 mid=(math.cos(a)*length*.5,18+i%3*2,-21+math.sin(a)*length*.5)
 tip=(math.cos(a)*length,26+i%3*3,-21+math.sin(a)*length)
 logline((-1,12,-21),mid,2);logline(mid,tip,1.2)
 crown(tip[0],tip[1]+3,tip[2],7,True)
# Dense central crown joins the limbs; upper lobes rise off-centre.
crown(0,31,-21,11,True)
crown(-3,37,-23,8,True)
crown(3,40,-24,5,True)
# Ragged outer foliage, individually connected to the large masses.
for i in range(18):
 a=i*2.399;r=13+random.random()*3
 crown(math.cos(a)*r,29+random.randrange(-2,5),-21+math.sin(a)*r,random.choice([3,4]),True)
for pos in set(wood)-life_wood_before:wood[pos]=random.choice([(57,43,27),(66,49,29),(74,55,33)])
for pos,color in wood.items():box(*pos,1,1,1,color)
for pos,color in leaves.items():
 if pos not in wood:box(*pos,1,1,1,color)
# Sparse hanging vines and individual fruit blocks along the lower canopy.
for (x,y,z),color in list(leaves.items()):
 if (x,y-1,z) in leaves or random.random()>.012:continue
 if random.random()<.5:
  for v in range(random.randrange(2,5)):box(x+.35,y-v,z+.35,.3,1,.3,(81,125,64))
 else:box(x+.15,y-.6,z+.15,.7,.7,.7,(218,168,77))
# Vanilla one-block plants: distinct silhouettes instead of little solid flower cubes.
plants=[('dandelion',(242,204,47)),('poppy',(201,49,43)),('oxeye_daisy',(235,232,219)),('cornflower',(70,101,190)),('allium',(170,116,181))]
for i in range(180):
 x=round(random.uniform(-28,28));z=round(random.uniform(13,31))
 if abs(z-19)<4 or abs(x+24)<3:continue
 if random.random()<.23:
  for j in range(3):box(x+.15+j*.2,0,z+.2,.12,.55+j*.2,.12,(73,121,47))
  continue
 kind,col=plants[i%len(plants)]
 box(x+.44,0,z+.44,.12,.85,.12,(68,117,43))
 box(x+.19,.3,z+.4,.3,.12,.18,(80,132,48))
 box(x+.5,.48,z+.45,.3,.12,.18,(80,132,48))
 if kind=='allium':box(x+.21,.83,z+.21,.58,.44,.58,col)
 elif kind=='poppy':
  box(x+.18,.78,z+.32,.62,.13,.35,col);box(x+.34,.85,z+.22,.3,.13,.55,col);box(x+.43,.9,z+.43,.15,.1,.15,(51,41,34))
 elif kind=='cornflower':
  box(x+.22,.8,z+.35,.55,.16,.28,col);box(x+.36,.89,z+.24,.25,.18,.55,col)
 else:
  box(x+.16,.83,z+.35,.68,.1,.3,col);box(x+.35,.83,z+.16,.3,.1,.68,col)
  box(x+.38,.94,z+.38,.24,.08,.24,(237,189,42))
# Pergola and seating to the west.
for x in [-29,-15]:
 for z in [-3,9]:box(x,0,z,1,9,1,(160,185,210))
for z in range(-4,12,3):box(-30,9,z,17,1,1,(73,91,36));box(-29,10,z,15,.7,2,(73,91,36))
for x in [-28,-17]:box(x,0,4,2,2,6,(160,185,210))
# Low terrace, waterfall ribbons at the back edge.
for x in range(-40,43,4):box(x,0,-34,4,5,3,(155,162,125))
for x in [-19,21]:box(x,0,-34,3,5.2,1,(57,91,205))
# Scale the complete substructure uniformly, retaining the view framing.
original_faces=faces
faces=[(depth*STRUCTURE_SCALE,[(x*STRUCTURE_SCALE,y*STRUCTURE_SCALE,z*STRUCTURE_SCALE) for x,y,z in vertices],color) for depth,vertices,color in original_faces]
scale/=STRUCTURE_SCALE
for _,v,c in sorted(faces,key=lambda f:f[0]):d.polygon([project(*p) for p in v],fill=c)
font=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',23);title=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',36)
d.rectangle((0,0,1500,100),fill='#182e25');d.text((35,20),'伊甸园 · 园心内部景观',font=title,fill='#efe5c6');d.text((36,66),'生命树庭院 / 160格高度 V10 · 树木与内部景观统一等比例放大 3.478 倍',font=font,fill='#b8caaa')
for text,xyz,tx,ty in [('生命树：深色橡木原木＋杜鹃树叶',(0,35,-18),1040,140),('原版水泉池＋时间约束立方池沿',(0,1,-3),1050,510),('时间约束立方桥＋原版水',(18,4,4),1120,670),('绿色混凝土顶棚＋时间约束立方',(-23,9,3),55,350),('原版花卉与短草花甸',(-4,1,24),60,745),('小树：橡木原木＋橡木树叶',(-32,13,29),45,560)]:
 px,py=project(*(value*STRUCTURE_SCALE for value in xyz));d.line((px,py,tx,ty+14),fill='#697b62',width=2);d.ellipse((px-4,py-4,px+4,py+4),fill='#edf0d1');d.text((tx,ty),text,font=font,fill='#253e30',stroke_width=1,stroke_fill='#d1dfcf')
d.rectangle((0,916,1500,980),fill='#182e25');d.text((35,934),'高度160格 / 园心约300×275格 / 整园320×320格 · 材料不变 · 尚未写入游戏',font=font,fill='#d8dfc7')
im.save(Path(__file__).parent/'interior-v10-closed-river.png')

import json,math
coords=[p for _,v,_ in faces for p in v]
mins=[min(p[i] for p in coords) for i in range(3)]
maxs=[max(p[i] for p in coords) for i in range(3)]
report={'scale':STRUCTURE_SCALE,'bounds_min':mins,'bounds_max':maxs,'size':[maxs[i]-mins[i] for i in range(3)],'enclosing_blocks':[math.ceil(maxs[i]-mins[i]) for i in range(3)],'note':'Uniform concept geometry scaling; game voxelization pending. Ground Y=0.'}
Path(__file__).with_name('height160-dimensions.json').write_text(json.dumps(report,indent=2),encoding='utf-8')
print(json.dumps(report))
