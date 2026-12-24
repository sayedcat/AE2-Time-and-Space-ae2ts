from pathlib import Path
p=Path('design-previews/eden-v1/render-interior.py');s=p.read_text(encoding='utf-8');a=s.index('# Grove trees');b=s.index('# Flower beds',a)
s=s[:a]+'''# Individual log and leaf voxels, with exposed branch structure.
wood={};leaves={}
def logline(start,end,radius):
 steps=int(math.dist(start,end)*2)+1
 for i in range(steps+1):
  t=i/steps;cx,cy,cz=[start[k]+(end[k]-start[k])*t for k in range(3)];r=max(.45,radius*(1-t*.65))
  for dx in range(-math.ceil(r),math.ceil(r)+1):
   for dz in range(-math.ceil(r),math.ceil(r)+1):
    if dx*dx+dz*dz<=r*r+.3:wood[(round(cx)+dx,round(cy),round(cz)+dz)]=random.choice([(112,88,55),(129,102,63),(143,114,71)])
def crown(cx,cy,cz,r,gold=False):
 for x in range(-r,r+1):
  for y in range(-max(2,r//2),max(2,r//2)+1):
   for z in range(-r,r+1):
    norm=x*x/(r*r)+y*y/(max(2,r*.65)**2)+z*z/(r*r)
    if norm<.88+random.random()*.22 and random.random()>.09:
     palette=[(153,178,91),(176,192,107),(192,202,124),(140,165,82)] if gold else [(65,108,57),(80,126,62),(99,144,73),(118,156,83)]
     leaves[(round(cx)+x,round(cy)+y,round(cz)+z)]=random.choice(palette)
def tree(x,z,h=12,gold=False):
 giant=gold;r=2.6 if giant else .85
 logline((x,0,z),(x+1,h*.85,z-1),r)
 for i in range(7 if giant else 4):
  a=i*2.399;length=(12+i%3*3) if giant else 3+i%2
  start=(x+.7,h*(.5+i%3*.09),z-.7);end=(x+math.cos(a)*length,h*(.85+i%3*.11),z+math.sin(a)*length)
  logline(start,end,1.7 if giant else .7)
  for j in range(3 if giant else 2):
   aa=a+(j-1)*.65;tip=(end[0]+math.cos(aa)*(4 if giant else 1.7),end[1]+3+j,end[2]+math.sin(aa)*(4 if giant else 1.7))
   logline(end,tip,.7 if giant else .45);crown(*tip,5 if giant else 3,gold)
 for i in range(7 if giant else 4):
  a=i*2.399;length=8 if giant else 3;logline((x,2,z),(x+math.cos(a)*length,0,z+math.sin(a)*length),1.1 if giant else .5)
for x,z in [(-34,-23),(-23,-25),(31,-23),(35,-8),(-35,10),(-32,29),(28,28),(37,19)]:tree(x,z,random.randrange(8,12))
tree(0,-21,26,True)
for pos,color in wood.items():box(*pos,1,1,1,color)
for pos,color in leaves.items():
 if pos not in wood:box(*pos,1,1,1,color)
# Sparse hanging vines and individual fruit blocks along the lower canopy.
for (x,y,z),color in list(leaves.items()):
 if (x,y-1,z) in leaves or random.random()>.012:continue
 if random.random()<.5:
  for v in range(random.randrange(2,5)):box(x+.35,y-v,z+.35,.3,1,.3,(81,125,64))
 else:box(x+.15,y-.6,z+.15,.7,.7,.7,(218,168,77))
'''+s[b:];s=s.replace('方块景观细化 V1','逐格树木细化 V2').replace('interior-v1.png','interior-v2-detailed-trees.png').replace('生命树：分枝、宽阔树冠','生命树：根系、分叉枝干与簇状树冠');Path('design-previews/eden-v1/render-interior-v2.py').write_text(s,encoding='utf-8')
