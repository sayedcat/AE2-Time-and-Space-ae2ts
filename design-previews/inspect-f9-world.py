import struct,zlib,gzip,json
from pathlib import Path
class NBT:
 def __init__(self,b):self.b=b;self.i=0
 def read(self,n):a=self.b[self.i:self.i+n];self.i+=n;return a
 def num(self,f):return struct.unpack('>'+f,self.read(struct.calcsize(f)))[0]
 def string(self):return self.read(self.num('H')).decode('utf-8',errors='replace')
 def value(self,t):
  if t in (1,2,3,4,5,6):return self.num({1:'b',2:'h',3:'i',4:'q',5:'f',6:'d'}[t])
  if t==7:return self.read(self.num('i'))
  if t==8:return self.string()
  if t==9:
   k=self.num('B');return [self.value(k) for _ in range(self.num('i'))]
  if t==10:
   d={}
   while True:
    k=self.num('B')
    if not k:return d
    n=self.string();d[n]=self.value(k)
  if t in (11,12):return [self.num('i' if t==11 else 'q') for _ in range(self.num('i'))]
 def root(self):t=self.num('B');self.string();return self.value(t)
if __name__=='__main__':
 world=Path('run/saves/新的世界 (2)');found=[]
 for file in world.rglob('*.mca'):
  data=file.read_bytes()
  for i in range(1024):
   loc=int.from_bytes(data[i*4:i*4+3],'big')*4096
   if not loc:continue
   size=int.from_bytes(data[loc:loc+4],'big');kind=data[loc+4];raw=data[loc+5:loc+4+size]
   try:
    b=zlib.decompress(raw) if kind==2 else gzip.decompress(raw) if kind==1 else raw
    n=NBT(b).root()
    for be in n.get('block_entities',[]):
     text=str(be)
     if any(k in text for k in ('crafting_system_19','Ae2tsInternalSettlement','9518a4da','Ae2tsExact','pattern_provider','time_array','spatial')):
      found.append(be)
   except Exception as e:print(file.name,i,type(e).__name__)
 Path('build/f9-world-inspection.txt').write_text('\n'.join(repr(x) for x in found),encoding='utf-8')
 print('Matched block entities:',len(found))
 for b in found:
  text=str(b)
  if 'crafting_system_19' in text or 'Ae2tsInternalSettlement' in text:print(b.get('id'),b.get('x'),b.get('y'),b.get('z'),text[:16000])
