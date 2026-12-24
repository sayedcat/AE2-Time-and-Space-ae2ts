from pathlib import Path
p=Path('design-previews/eden-v1/render-interior-v6.py');s=p.read_text(encoding='utf-8');s=s.replace('(90,160,166)','(57,91,205)').replace('(116,190,185)','(57,91,205)').replace('(139,201,194)','(57,91,205)')
for old in ['(211,209,177)','(215,207,174)','(224,216,183)','(214,208,176)','(195,190,163)']:s=s.replace(old,'(160,185,210)')
s=s.replace('(101,137,74)','(73,91,36)').replace('(150,131,91)','(73,91,36)')
s=s.replace('生命树重设计 V6 · 连贯巨冠、扭转主干与板根','材料调整 V7 · 原版水 / 绿色混凝土 / 时间约束立方').replace('interior-v6-ancient-life-tree.png','interior-v7-materials.png').replace('藤架、石凳与休憩处','绿色混凝土顶棚＋时间约束立方').replace('树下泉池与四河源头','原版水泉池＋时间约束立方池沿').replace('拱桥与溪流','时间约束立方桥＋原版水')
Path('design-previews/eden-v1/render-interior-v7.py').write_text(s,encoding='utf-8')
import json
p=Path('design-previews/eden-v1/materials-v4.json');m=json.loads(p.read_text());m.update({'river_and_spring':'minecraft:water','pergola_roof':'minecraft:green_concrete','pale_structure_blocks':'ae2ts:time_constraint_cube'});Path('design-previews/eden-v1/materials-v7.json').write_text(json.dumps(m,ensure_ascii=False,indent=2),encoding='utf-8')
