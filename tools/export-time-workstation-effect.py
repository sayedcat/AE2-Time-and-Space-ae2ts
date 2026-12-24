from pathlib import Path
from PIL import Image
import zipfile,json,math,io
z=zipfile.ZipFile('run/mods/neoecoae-21.3.1.jar');root=Path('src/main/resources/assets/ae2ts');tex=root/'textures/block/time_workstation';tex.mkdir(parents=True,exist_ok=True);models=root/'models/block';models.mkdir(parents=True,exist_ok=True)
colors=[(249,249,242),(249,222,131),(182,131,223),(249,222,131),(249,249,242)]
source=json.loads(z.read('assets/neoecoae/models/block/large_integrated_working_station_on.json'))
for key in ['light_light','light_dark']:
 name='neoecoae:block/working_station/controller_formed/controller_formed_light/'+('dark' if key=='light_light' else 'light');a=Image.open(io.BytesIO(z.read('assets/'+name.split(':')[0]+'/textures/'+name.split(':')[1]+'.png'))).convert('RGBA');w=a.width;h=w
 a=a.crop((0,0,w,h));sheet=Image.new('RGBA',(w,h*120))
 for n in range(120):
  frame=a.copy();px=frame.load()
  for y in range(h):
   for x in range(w):
    r,g,b,alpha=a.getpixel((x,y))
    if not alpha:continue
    position=(x/max(1,w-1)+(h-1-y)/max(1,h-1))/2
    phase=(n/120-position*.10+.10)%1
    # Dark rest at both ends makes the spatially delayed wrap continuous.
    dark=(43,43,61)
    knots=[(0,colors[0]),(.12,colors[0]),(.28,colors[1]),(.44,colors[2]),(.60,colors[3]),(.74,colors[4]),(.88,dark),(.92,dark),(1,colors[0])]
    for (start,left),(end,right) in zip(knots,knots[1:]):
     if start<=phase<=end:
      f=(phase-start)/(end-start);f=f*f*(3-2*f)
      # Preserve the two original circuit layers' white/grey hierarchy.
      shade=1 if key=='light_dark' else .76
      c=[round((left[j]*(1-f)+right[j]*f)*shade) for j in range(3)]
      px[x,y]=tuple(c)+(alpha,)
      break
  sheet.paste(frame,(0,n*h))
 dst=tex/(key+'.png');sheet.save(dst);Path(str(dst)+'.mcmeta').write_text(json.dumps({'animation':{'frametime':1,'interpolate':True}}),encoding='utf-8')
print('Generated 120-frame smooth circuit textures; models untouched')

