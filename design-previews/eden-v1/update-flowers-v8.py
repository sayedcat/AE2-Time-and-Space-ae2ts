from pathlib import Path
import json
p=Path('design-previews/eden-v1/render-interior-v7.py');s=p.read_text(encoding='utf-8');a=s.index('# Flower beds');b=s.index('# Pergola',a)
s=s[:a]+'''# Vanilla one-block plants: distinct silhouettes instead of little solid flower cubes.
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
'''+s[b:];s=s.replace('材料调整 V7 · 原版水 / 绿色混凝土 / 时间约束立方','原版花甸 V8 · 蒲公英、虞美人、滨菊、矢车菊与绒球葱').replace('interior-v7-materials.png','interior-v8-vanilla-flowers.png').replace('石头步道与草方块花甸','原版花卉与短草花甸');Path('design-previews/eden-v1/render-interior-v8.py').write_text(s,encoding='utf-8')
p=Path('design-previews/eden-v1/materials-v7.json');m=json.loads(p.read_text());m['meadow_plants']=['minecraft:dandelion','minecraft:poppy','minecraft:oxeye_daisy','minecraft:cornflower','minecraft:allium','minecraft:short_grass'];Path('design-previews/eden-v1/materials-v8.json').write_text(json.dumps(m,ensure_ascii=False,indent=2),encoding='utf-8')
