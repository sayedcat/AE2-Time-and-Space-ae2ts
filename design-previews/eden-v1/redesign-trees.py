from pathlib import Path
p=Path('design-previews/eden-v1/render-interior-v2.py');s=p.read_text(encoding='utf-8');a=s.index('def tree(x,z,h=12,gold=False):');b=s.index('for x,z in [',a)
s=s[:a]+'''def tree(x,z,h=12,gold=False):
 giant=gold
 # Curved tapered bole and low spreading buttress roots.
 bend=2 if giant else 1
 logline((x,0,z),(x-bend,h*.38,z+1),2.8 if giant else 1.1)
 logline((x-bend,h*.38,z+1),(x+1,h*.75,z),1.9 if giant else .8)
 logline((x+1,h*.75,z),(x,h,z-1),1.1 if giant else .5)
 for i in range(7 if giant else 5):
  a=i*2.399;length=6 if giant else 2
  logline((x,2,z),(x+math.cos(a)*length,0,z+math.sin(a)*length),1.3 if giant else .6)
 # Overlapping lobes form a continuous asymmetric umbrella, with sheltered limbs.
 for i in range(13 if giant else 7):
  a=i*2.399;length=(7+(i%3)*2) if giant else 2.5+(i%2)
  cy=h*(.78+.06*(i%3));end=(x+math.cos(a)*length,cy,z+math.sin(a)*length)
  mid=(x+math.cos(a)*length*.45,h*.65,z+math.sin(a)*length*.45)
  logline((x,h*.48,z),mid,1.4 if giant else .65)
  logline(mid,end,.85 if giant else .45)
  crown(end[0],end[1]+2,end[2],8 if giant else 4,gold)
 crown(x-1,h+2,z,9 if giant else 4,gold)
'''+s[b:];s=s.replace('逐格树木细化 V2','古树重设计 V3').replace('interior-v2-detailed-trees.png','interior-v3-natural-trees.png');Path('design-previews/eden-v1/render-interior-v3.py').write_text(s,encoding='utf-8')
