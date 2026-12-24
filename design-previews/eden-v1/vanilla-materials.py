from pathlib import Path
p=Path('design-previews/eden-v1/render-interior-v3.py');s=p.read_text(encoding='utf-8')
s=s.replace("(204,194,155) if path else", "random.choice([(119,119,119),(130,130,130),(140,140,140)]) if path else")
s=s.replace("wood={};leaves={}","wood={};leaves={}\nlife_wood=set()\nlife_leaves=set()")
s=s.replace("random.choice([(112,88,55),(129,102,63),(143,114,71)])","random.choice([(101,81,50),(110,89,55),(119,96,59)])")
s=s.replace("[(153,178,91),(176,192,107),(192,202,124),(140,165,82)] if gold else [(65,108,57),(80,126,62),(99,144,73),(118,156,83)]","[(69,111,42),(81,125,48),(92,136,55),(105,146,62)] if gold else [(58,101,36),(68,115,42),(79,127,47),(91,139,52)]")
s=s.replace("tree(0,-21,26,True)","life_wood_before=set(wood)\ntree(0,-21,26,True)\nfor pos in set(wood)-life_wood_before:wood[pos]=random.choice([(57,43,27),(66,49,29),(74,55,33)])")
s=s.replace("逐格树木", "原版材料树木").replace("古树重设计 V3","原版材料方案 V4 · 草方块与石头地面")
s=s.replace("interior-v3-natural-trees.png","interior-v4-vanilla-materials.png")
s=s.replace("生命树：根系、分叉枝干与簇状树冠","生命树：深色橡木原木＋杜鹃树叶")
s=s.replace("果树园：低垂树冠与果实","小树：橡木原木＋橡木树叶")
s=s.replace("花甸与步行小径","石头步道与草方块花甸")
s=s.replace("园内约 85×72 格局部剖开示意 · 整园仍为 320×320 格 · 尚未写入游戏","原版方块材料示意 · 小树：橡木 · 生命树：深色橡木与杜鹃树叶 · 尚未写入游戏")
Path('design-previews/eden-v1/render-interior-v4.py').write_text(s,encoding='utf-8')
Path('design-previews/eden-v1/materials-v4.json').write_text('''{
  "ground": ["minecraft:grass_block", "minecraft:stone"],
  "small_trees": {"trunk": "minecraft:oak_log", "branches": "minecraft:oak_log", "leaves": "minecraft:oak_leaves"},
  "tree_of_life": {"trunk": "minecraft:dark_oak_log", "branches": "minecraft:dark_oak_log", "leaves": "minecraft:azalea_leaves"}
}\n''',encoding='utf-8')
