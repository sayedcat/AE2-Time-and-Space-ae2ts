import sys,zlib,gzip
from pathlib import Path
sys.path.insert(0,str(Path('design-previews').resolve()))
from importlib.machinery import SourceFileLoader
NBT=SourceFileLoader('nbtread','design-previews/inspect-f9-world.py').load_module().NBT
for f in Path('run/saves/新的世界 (2)').rglob('*.mca'):
 data=f.read_bytes()
 for i in range(1024):
  loc=int.from_bytes(data[i*4:i*4+3],'big')*4096
  if not loc:continue
  size=int.from_bytes(data[loc:loc+4],'big');raw=data[loc+5:loc+4+size]
  try:n=NBT(zlib.decompress(raw) if data[loc+4]==2 else gzip.decompress(raw)).root()
  except:continue
  for b in n.get('block_entities',[]):
   x,y,z=(b.get(k,999999) for k in ('x','y','z'))
   if ((abs(x+2)+abs(z-11)+abs(y+8)<=1) or (abs(x+11)+abs(z-13)+abs(y+8)<=1)):
    print(f.parent.parent.name,x,y,z,b.get('id'));print(str(b)[:7500])
