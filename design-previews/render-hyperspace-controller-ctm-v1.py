from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
p=Path(__file__).parent
src=Image.open(p/'hyperspace-controller-v8-active.png').convert('RGB')
# Local face mask: up=1,right=2,down=4,left=8. Only shared border strips change.
def tile(mask):
 im=src.copy();px=im.load();dark=(25,27,34);rail=(148,151,169);light=(202,205,219)
 for bit in (1,2,4,8):
  if not mask&bit:continue
  for depth in range(3):
   for along in range(16):
    if bit==1:x,y=along,depth
    elif bit==4:x,y=along,15-depth
    elif bit==8:x,y=depth,along
    else:x,y=15-depth,along
    # Preserve external perpendicular edge for straight joined runs.
    if along<2 and not(mask&(8 if bit in (1,4) else 1)):continue
    if along>13 and not(mask&(2 if bit in (1,4) else 4)):continue
    px[x,y]=dark
  # Two continuous, offset conductors through each shared seam.
  for along in (6,9):
   for depth in range(4):
    if bit==1:x,y=along,depth
    elif bit==4:x,y=along,15-depth
    elif bit==8:x,y=depth,along
    else:x,y=15-depth,along
    px[x,y]=light if along==6 else rail
 return im
out=p/'hyperspace-controller-ctm-v1';out.mkdir(exist_ok=True)
for m in range(16):tile(m).save(out/f'{m:02d}.png')
sheet=Image.new('RGB',(1160,850),(34,35,40));d=ImageDraw.Draw(sheet)
fontpath='C:/Windows/Fonts/msyh.ttc';font=ImageFont.truetype(fontpath,21);small=ImageFont.truetype(fontpath,17);title=ImageFont.truetype(fontpath,30)
d.text((35,25),'超时空控制器 · 连接纹理 V1',font=title,fill=(234,236,242))
d.text((35,75),'共享边框收起 / 双线路跨块衔接 / 外沿保留 AE 灰白框',font=small,fill=(171,178,196))
def grid(cols,rows,x,y,scale):
 for j in range(rows):
  for i in range(cols):
   mask=(1 if j else 0)|(2 if i<cols-1 else 0)|(4 if j<rows-1 else 0)|(8 if i else 0)
   sheet.paste(tile(mask).resize((16*scale,16*scale),Image.Resampling.NEAREST),(x+i*16*scale,y+j*16*scale))
grid(1,1,40,155,10);d.text((40,330),'单块：原材质',font=font,fill='white')
grid(3,1,265,155,10);d.text((265,330),'横向三连：消除内部重复外框',font=font,fill='white')
grid(3,3,40,405,8);d.text((460,435),'3 × 3 面板',font=font,fill='white');d.text((460,480),'每块保留中央时针图案',font=small,fill=(180,185,202));d.text((460,515),'四向邻接自动选择 16 种连接状态',font=small,fill=(180,185,202));d.text((460,550),'浅色渐变仍由各块中心向四角扩散',font=small,fill=(180,185,202));d.text((460,585),'连接处灰白线路保持固定，外轮廓清楚',font=small,fill=(180,185,202));d.text((460,660),'仅设计预览 · 未写入游戏',font=small,fill=(180,185,202))
sheet.save(p/'hyperspace-controller-ctm-v1-preview.png')
