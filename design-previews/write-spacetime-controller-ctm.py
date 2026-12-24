from pathlib import Path
from PIL import Image
import json,runpy
root=Path(__file__).resolve().parents[1];r=root/'src/main/resources';d=r/'assets/ae2ts/textures/block/spacetime_controller_connected';d.mkdir(exist_ok=True)
ns=runpy.run_path(str(root/'design-previews/render-hyperspace-controller-ctm-v1.py'));tile=ns['tile'];src=ns['src']
animation=Image.open(r/'assets/ae2ts/textures/block/spacetime_controller.png').convert('RGBA')
for m in range(16):
 border=tile(m).convert('RGBA');atlas=animation.copy()
 for y in range(16):
  for x in range(16):
   if border.getpixel((x,y))!=src.convert('RGBA').getpixel((x,y)):
    for frame in range(192):atlas.putpixel((x,frame*16+y),border.getpixel((x,y)))
 atlas.save(d/f'{m}.png');(d/f'{m}.png.mcmeta').write_text('{"animation":{"frametime":3,"interpolate":true}}')
textures={'all':'ae2ts:block/spacetime_controller_connected/0'}
for mask in range(256):
 # existing UV mask left/right/top/bottom -> approved preview up/right/down/left
 m=(8 if mask&1 else 0)|(2 if mask&2 else 0)|(1 if mask&4 else 0)|(4 if mask&8 else 0)
 textures[f'connected_{mask}']=f'ae2ts:block/spacetime_controller_connected/{m}'
model={'loader':'ae2ts:constraint_connected','parent':'minecraft:block/block','textures':textures}
(r/'assets/ae2ts/models/block/spacetime_controller.json').write_text(json.dumps(model,indent=2))
print('16 animated variants generated; all 256 UV masks mapped.')
