from pathlib import Path
import math,json,gzip
p=Path('design-previews/eden-v1/render-interior-v10.py')
s=p.read_text(encoding='utf-8');s=s[:s.index('# Scale the complete')]
a=s.index('def box(');b=s.index('for x in range(-42',a)
s=s[:a]+'''cuboids=[]
def box(x,y,z,w,h,dep,c):
 import inspect
 line=inspect.currentframe().f_back.f_lineno
 if c==(57,91,205): material='minecraft:water'
 elif c==(160,185,210):material='ae2ts:time_constraint_cube'
 elif c==(73,91,36):material='minecraft:green_concrete'
 elif c==(155,162,125):material='minecraft:stone'
 elif c in [(119,119,119),(130,130,130),(140,140,140)]:material='minecraft:stone'
 elif c in [(117,150,83),(128,159,91),(139,167,97)]:material='minecraft:grass_block'
 elif c in [(101,81,50),(110,89,55),(119,96,59)]:material='minecraft:oak_log'
 elif c in [(57,43,27),(66,49,29),(74,55,33)]:material='minecraft:dark_oak_log'
 elif c in [(69,111,42),(81,125,48),(92,136,55),(105,146,62)]:material='minecraft:azalea_leaves'
 elif c in [(58,101,36),(68,115,42),(79,127,47),(91,139,52)]:material='minecraft:oak_leaves'
 elif c==(218,168,77):material='minecraft:ochre_froglight'
 elif c==(81,125,64):return
 else:return
 k=160/46
 lo=[round(v*k) for v in (x,y,z)];hi=[round(v*k) for v in (x+w,y+h,z+dep)]
 if min(hi[i]-lo[i] for i in range(3))>0:cuboids.append(lo+hi+[material])
''' +s[b:]
exec(compile(s,str(p),'exec'))
# Pad the complete garden to 320 x 320. Bottom -10, top 149 gives 160 blocks.
# Grass geometry has stone underneath, never floating grass strata.
base=[[-160,-10,-160,160,-1,160,'minecraft:stone'],[-160,-1,-160,160,0,160,'minecraft:grass_block']]
normalized=[]
for x,y,z,X,Y,Z,m in cuboids:
 y=max(-10,y);Y=min(150,Y)
 if m=='minecraft:grass_block':
  if Y-y>1:normalized.append([x,y,z,X,Y-1,Z,'minecraft:stone'])
  y=Y-1
 if Y>y:normalized.append([x,y,z,X,Y,Z,m])
# Individual vanilla flowers on the scaled meadow instead of enlarged solid petals.
import random
r=random.Random(6767)
for i in range(600):
 x=r.randrange(-97,98);z=r.randrange(45,108)
 if abs(z-66)<15 or abs(x+83)<10:continue
 normalized.append([x,0,z,x+1,1,z+1,r.choice(['minecraft:dandelion','minecraft:poppy','minecraft:oxeye_daisy','minecraft:cornflower','minecraft:allium','minecraft:short_grass'])])

# Replace coarse enlarged small trees with individually shaped one-block geometry.
normalized=[b for b in normalized if b[6] not in ('minecraft:oak_log','minecraft:oak_leaves')]
import math
wood=set();leaf=set()
def limb(a,b,radius):
 steps=max(1,math.ceil(math.dist(a,b)*2))
 for i in range(steps+1):
  t=i/steps;cx,cy,cz=[round(a[j]+(b[j]-a[j])*t) for j in range(3)]
  rr=max(.6,radius*(1-.65*t))
  for dx in range(-math.ceil(rr),math.ceil(rr)+1):
   for dz in range(-math.ceil(rr),math.ceil(rr)+1):
    if dx*dx+dz*dz<=rr*rr:wood.add((cx+dx,cy,cz+dz))
def canopy(x,y,z,rx,ry,rz):
 for dx in range(-rx,rx+1):
  for dy in range(-ry,ry+1):
   for dz in range(-rz,rz+1):
    n=dx*dx/rx**2+dy*dy/ry**2+dz*dz/rz**2
    if n<.87+r.random()*.2 and (n<.65 or r.random()>.13):leaf.add((x+dx,y+dy,z+dz))
centers=[(-118,-80),(-80,-87),(107,-80),(121,-28),(-122,35),(-111,101),(97,97),(129,66)]
for i in range(80):
 x=r.randrange(-148,149);z=r.randrange(-145,145)
 if (x*x+(z+73)**2<65**2 or abs(z-66)<15 or abs(x+83)<14 or abs(z-24*math.sin(x*.016))<22 or (-110<x<-42 and -20<z<50)):continue
 if all((x-X)**2+(z-Z)**2>19**2 for X,Z in centers):centers.append((x,z))
for x,z in centers:
 h=r.randrange(25,36);lean=r.choice([-1,1]);angle=r.random()*math.tau
 def transform(dx,dy,dz):
  k=h/32
  return (round(x+(dx*math.cos(angle)-dz*math.sin(angle))*k),round(dy*k),round(z+(dx*math.sin(angle)+dz*math.cos(angle))*k))
 limb((x,0,z),transform(lean*2,30,0),2.5)
 # Connected wide shoulders and a softly rising off-centre crown, based on approved V3.
 lobes=[(-4,25,0,10,5,8),(5,27,1,10,6,9),(0,31,-2,10,6,8),(-3,35,-1,7,5,7),(7,30,2,7,4,7),(-9,27,1,6,4,6)]
 for dx,dy,dz,rx,ry,rz in lobes:
  tip=transform(dx,dy-2,dz)
  limb(transform(0,17,0),tip,1.5)
  for xx in range(-rx,rx+1):
   for yy in range(-ry,ry+1):
    for zz in range(-rz,rz+1):
     n=(xx/rx)**2+(yy/ry)**2+(zz/rz)**2
     noise=math.sin((dx+xx)*1.7+(dz+zz)*.8)*math.cos((dy+yy)*1.3+dz+zz)*.055
     if n<.97+noise:leaf.add(transform(dx+xx,dy+yy,dz+zz))
 # Buttress roots flare into the ground, then taper into buried tips.
 for yy in range(-2,8):
  radius=1.8+max(0,5-yy)*.33
  for dx in range(-5,6):
   for dz in range(-5,6):
    if dx*dx+dz*dz<radius*radius:wood.add((x+dx,yy,z+dz))
 for j in range(8):
  direction=j*math.tau/8+angle;length=r.uniform(8,13)
  for step in range(48):
   t=step/47;aa=direction+math.sin(t*3+j)*.15
   cx=round(x+math.cos(aa)*length*t);cz=round(z+math.sin(aa)*length*t);cy=round(1.8*(1-t)-2.5*t*t)
   radius=max(.45,2*(1-t))
   for dx in range(-2,3):
    for dz in range(-2,3):
     for dy in range(-1,2):
      if dx*dx+dz*dz+dy*dy<=radius*radius:wood.add((cx+dx,cy+dy,cz+dz))
# Keep foliage connected to the tree's main canopy; no decorative leaf litter.
for x,y,z in wood:normalized.append([x,y,z,x+1,y+1,z+1,'minecraft:oak_log'])
for x,y,z in leaf-wood:normalized.append([x,y,z,x+1,y+1,z+1,'minecraft:oak_leaves'])
print('small trees',len(centers))
normalized=[b for b in normalized if b[0]>=-160 and b[3]<=160 and b[2]>=-160 and b[5]<=160]
raw=json.dumps(base+normalized,separators=(',',':')).encode()
with gzip.GzipFile('src/main/resources/ae2ts/blueprints/eden.json.gz','wb',mtime=0) as f:f.write(raw)
print('cuboids',len(base+normalized),'bytes',len(raw))
