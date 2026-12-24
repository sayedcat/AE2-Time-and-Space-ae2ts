from pathlib import Path
import json, math
from PIL import Image
root=Path(__file__).resolve().parents[1]
r=root/'src/main/resources'
j=root/'src/main/java/org/ae2ts/ae2ts/Ae2ts.java'
s=j.read_text(encoding='utf-8')
anchor='    public static final DeferredBlock<Block> TIME_CRYSTAL_BLOCK'
insert='''    public static final DeferredBlock<Block> SPACETIME_CONTROLLER = BLOCKS.registerSimpleBlock("spacetime_controller",
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F,6.0F)
                    .sound(net.minecraft.world.level.block.SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> SPACETIME_CONTROLLER_ITEM = ITEMS.registerSimpleBlockItem("spacetime_controller", SPACETIME_CONTROLLER);

'''
assert 'SPACETIME_CONTROLLER =' not in s
s=s.replace(anchor,insert+anchor).replace('        output.accept(PHOTOELECTRIC_IRRADIATION_CONTROLLER_ITEM.get());','        output.accept(PHOTOELECTRIC_IRRADIATION_CONTROLLER_ITEM.get());\n        output.accept(SPACETIME_CONTROLLER_ITEM.get());')
j.write_text(s,encoding='utf-8')
def write(path,data):
 p=r/path;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
write(Path('assets/ae2ts/blockstates/spacetime_controller.json'),{'variants':{'':{'model':'ae2ts:block/spacetime_controller'}}})
write(Path('assets/ae2ts/models/block/spacetime_controller.json'),{'parent':'minecraft:block/cube_all','textures':{'all':'ae2ts:block/spacetime_controller'}})
write(Path('assets/ae2ts/models/item/spacetime_controller.json'),{'parent':'ae2ts:block/spacetime_controller'})
write(Path('data/ae2ts/loot_table/blocks/spacetime_controller.json'),{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'ae2ts:spacetime_controller'}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
p=r/'data/minecraft/tags/block/mineable/pickaxe.json';data=json.loads(p.read_text(encoding='utf-8'));data['values'].append('ae2ts:spacetime_controller');write(p.relative_to(r),data)
for lang,name in [('zh_cn','超时空控制器'),('en_us','Spacetime Controller')]:
 p=r/f'assets/ae2ts/lang/{lang}.json';s=p.read_text(encoding='utf-8');i=s.rfind('}');s=s[:i]+',"block.ae2ts.spacetime_controller": '+json.dumps(name,ensure_ascii=False)+'\n'+s[i:];p.write_text(s,encoding='utf-8');json.loads(s)
src=Image.open(root/'design-previews/hyperspace-controller-v8-active.png').convert('RGBA')
colors=[(246,246,249),(108,111,124),(201,169,230),(164,225,183),(134,156,214),(164,225,183),(201,169,230),(108,111,124)]
atlas=Image.new('RGBA',(16,16*192))
for step in range(8):
 for n in range(24):
  tex=src.copy()
  for y in range(2,14):
   for x in range(2,14):
    rgb=src.getpixel((x,y));v=sum(rgb[:3])/3
    if v<65:continue
    distance=math.hypot(x-7.5,y-7.5)/math.hypot(5.5,5.5)
    u=max(0,min(1,(n/24*1.65-distance)/.65));u=u*u*(3-2*u);shade=.67+.33*v/255
    tex.putpixel((x,y),tuple(round((colors[step][k]*(1-u)+colors[(step+1)%8][k]*u)*shade) for k in range(3))+(255,))
  atlas.paste(tex,(0,(step*24+n)*16))
p=r/'assets/ae2ts/textures/block/spacetime_controller.png';atlas.save(p)
write(Path('assets/ae2ts/textures/block/spacetime_controller.png.mcmeta'),{'animation':{'frametime':3,'interpolate':True}})
assert atlas.size==(16,3072)
for i in range(192):
 for y in range(16):
  for x in range(16):
   if x<2 or x>13 or y<2 or y>13:assert atlas.getpixel((x,i*16+y))==src.getpixel((x,y))
print('Registered block and resources; 192 frames, fixed border verified.')
