from pathlib import Path
p=Path('design-previews/eden-v1/render-interior-v8.py');s=p.read_text(encoding='utf-8');s=s.replace("ox,oy=770,495;scale=5.7","ox,oy=770,495;scale=5.7\nSTRUCTURE_SCALE=160/46")
s=s.replace('for _,v,c in sorted(faces,key=lambda f:f[0]):d.polygon([project(*p) for p in v],fill=c)', '''# Scale the complete substructure uniformly, retaining the view framing.
original_faces=faces
faces=[(depth*STRUCTURE_SCALE,[(x*STRUCTURE_SCALE,y*STRUCTURE_SCALE,z*STRUCTURE_SCALE) for x,y,z in vertices],color) for depth,vertices,color in original_faces]
scale/=STRUCTURE_SCALE
for _,v,c in sorted(faces,key=lambda f:f[0]):d.polygon([project(*p) for p in v],fill=c)''')
s=s.replace(' px,py=project(*xyz);',' px,py=project(*(value*STRUCTURE_SCALE for value in xyz));')
s=s.replace('原版花甸 V8 · 蒲公英、虞美人、滨菊、矢车菊与绒球葱','160格高度 V9 · 树木与内部景观统一等比例放大 3.478 倍')
s=s.replace('原版方块材料示意 · 小树：橡木 · 生命树：深色橡木与杜鹃树叶 · 尚未写入游戏','高度160格 / 园心约300×275格 / 整园320×320格 · 材料不变 · 尚未写入游戏')
s=s.replace('interior-v8-vanilla-flowers.png','interior-v9-height160.png')
s+='''\nimport json,math\ncoords=[p for _,v,_ in faces for p in v]\nmins=[min(p[i] for p in coords) for i in range(3)]\nmaxs=[max(p[i] for p in coords) for i in range(3)]\nreport={'scale':STRUCTURE_SCALE,'bounds_min':mins,'bounds_max':maxs,'size':[maxs[i]-mins[i] for i in range(3)],'enclosing_blocks':[math.ceil(maxs[i]-mins[i]) for i in range(3)],'note':'Uniform concept geometry scaling; game voxelization pending. Ground Y=0.'}\nPath(__file__).with_name('height160-dimensions.json').write_text(json.dumps(report,indent=2),encoding='utf-8')\nprint(json.dumps(report))\n'''
Path('design-previews/eden-v1/render-interior-v9.py').write_text(s,encoding='utf-8')
