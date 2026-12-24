from pathlib import Path
import json
from PIL import Image
r=Path('src/main/resources/assets/ae2ts');model=json.loads((r/'models/block/spacetime_controller_offline.json').read_text());n=0
for ref in set(model['textures'].values()):
 p=r/('textures/'+ref.split(':',1)[1]+'.png');im=Image.open(p);assert im.size==(16,16);assert not p.with_suffix('.png.mcmeta').exists();n+=1
print('Verified static offline textures:',n)
