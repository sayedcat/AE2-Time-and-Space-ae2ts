from pathlib import Path
p=Path('design-previews/eden-v1/render-interior-v5.py');s=p.read_text(encoding='utf-8');s=s.replace('tree(0,-21,33,True)', '''# A single ancient spreading tree, built around a coherent asymmetric crown.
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
 crown(math.cos(a)*r,29+random.randrange(-2,5),-21+math.sin(a)*r,random.choice([3,4]),True)''');s=s.replace('舒展树形 V5 · 高低错落、向上分枝与透光树冠','生命树重设计 V6 · 连贯巨冠、扭转主干与板根').replace('interior-v5-living-trees.png','interior-v6-ancient-life-tree.png');Path('design-previews/eden-v1/render-interior-v6.py').write_text(s,encoding='utf-8')
