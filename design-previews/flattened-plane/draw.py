from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
out=Path('design-previews/flattened-plane')
a=Image.new('RGBA',(16,16));d=ImageDraw.Draw(a)
# Vanilla-paper scale: stepped parchment silhouette and restrained internal detail.
d.polygon([(4,2),(10,2),(10,3),(13,3),(13,9),(12,9),(12,12),(6,12),(6,11),(2,11),(2,5),(3,5),(3,3),(4,3)],fill='#596b79')
d.polygon([(4,2),(10,2),(10,3),(12,3),(12,9),(11,9),(11,11),(6,11),(6,10),(2,10),(2,5),(3,5),(3,3),(4,3)],fill='#cbd9d9')
d.polygon([(4,3),(9,3),(9,4),(11,4),(11,8),(10,8),(10,10),(6,10),(6,9),(3,9),(3,5),(4,5)],fill='#eff0df')
d.line([(3,9),(6,10),(10,11),(12,9)],fill='#89b7c1')
d.line([(4,2),(9,2)],fill='#fff9e6')
# Flattened tile imprint uses two displaced straight traces, not a raised crystal.
d.line([(5,5),(9,6),(8,9),(4,8),(5,5)],fill='#91a7aa')
d.line([(5,6),(9,7)],fill='#b3c8c6')
d.line([(7,6),(6,8)],fill='#b3c8c6')
d.point((10,10),fill='#a5a2c6')
a.save(out/'flattened-plane-v1.png')
im=Image.new('RGB',(1080,720),'#24262d');dr=ImageDraw.Draw(im)
f=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',23);t=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',34)
dr.text((40,28),'二维化平面 · 物品外观预览',font=t,fill='#eeeedd')
dr.text((42,86),'16×16 像素 / 原版纸张轮廓 · 淡青折边 · 压平方格印痕',font=f,fill='#bac5cb')
b=a.resize((448,448),Image.Resampling.NEAREST);im.paste(b,(55,165),b)
dr.text((620,185),'物品栏效果',font=f,fill='#eeeedd')
for i,k in enumerate([2,3,4]):
 x=620+i*115;y=265;dr.rectangle((x-5,y-5,x+16*k+5,y+16*k+5),fill='#8b8b8b',outline='#38383f',width=3)
 b=a.resize((16*k,16*k),Image.Resampling.NEAREST);im.paste(b,(x,y),b)
for i,text in enumerate(['保持纸张的轻薄、不规则边缘','中央保留被压平的方格痕迹','浅米白主体，青蓝与淡紫点缀']):dr.text((600,420+i*46),text,font=f,fill='#bac5cb')
dr.text((40,665),'外观草案 V1 · 尚未写入游戏',font=f,fill='#929cae')
im.save(out/'flattened-plane-preview-v1.png')
