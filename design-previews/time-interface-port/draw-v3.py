from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
p=Path('design-previews/time-interface-port');base=Image.open('src/main/resources/assets/ae2ts/textures/block/time_constraint_cube.png').convert('RGBA');print(base.size)
a=base.resize((16,16),Image.Resampling.NEAREST)
port=Image.open(p/'time-interface-port-v1.png').convert('RGBA')
# Keep the original time-constraint border, inset the full 10px central socket.
a.paste(port.crop((3,3,13,13)),(3,3))
a.save(p/'time-interface-port-v3.png')
im=Image.new('RGB',(1000,670),'#242832');d=ImageDraw.Draw(im);f=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',22);t=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',32)
d.text((35,25),'时间接口端口 · 嵌入式外观 V3',font=t,fill='#e3e9ed');d.text((36,82),'时间约束立方底板 + 中央青蓝接口',font=f,fill='#b6c4d1')
for img,x,label in [(base,65,'时间约束立方'),(a,545,'嵌入接口后')]:
 b=img.resize((352,352),Image.Resampling.NEAREST);im.paste(b,(x,165),b);d.text((x,540),label,font=f,fill='#d9e5eb')
d.text((35,615),'沿用原方块边框和纹理 · 尚未写入游戏',font=f,fill='#a5b3c5');im.save(p/'preview-v3.png')
