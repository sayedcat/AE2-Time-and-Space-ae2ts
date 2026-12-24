from pathlib import Path
p=Path('design-previews/eden-v1/render-interior-v4.py');s=p.read_text(encoding='utf-8');a=s.index('def tree(x,z,h=12,gold=False):');b=s.index('for x,z in [',a)
s=s[:a]+'''def tree(x,z,h=12,gold=False):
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
'''+s[b:];s=s.replace('random.randrange(8,12)','random.randrange(10,16)').replace('tree(0,-21,26,True)','tree(0,-21,33,True)').replace('原版材料方案 V4 · 草方块与石头地面','舒展树形 V5 · 高低错落、向上分枝与透光树冠').replace('interior-v4-vanilla-materials.png','interior-v5-living-trees.png');Path('design-previews/eden-v1/render-interior-v5.py').write_text(s,encoding='utf-8')
