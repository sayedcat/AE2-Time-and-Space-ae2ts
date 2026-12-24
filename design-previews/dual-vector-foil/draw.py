from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
out=Path('design-previews/dual-vector-foil')
a=Image.new('RGBA',(32,32));d=ImageDraw.Draw(a)
# A paper-thin, slightly skewed sheet, rather than a thick crystal or device.
d.polygon([(8,5),(27,9),(23,27),(4,22)],fill='#42435e')
d.polygon([(8,4),(27,8),(23,26),(4,21)],fill='#8e97ba')
d.polygon([(9,5),(26,9),(22,24),(5,20)],fill='#d5e1e8')
d.polygon([(10,6),(25,9),(23,16),(7,13)],fill='#edf5ee')
d.polygon([(7,14),(23,17),(22,24),(5,20)],fill='#b8c6dc')
d.line([(8,4),(27,8)],fill='#edfff8',width=1)
d.line([(4,21),(23,26)],fill='#a6a0dc',width=1)
d.line([(27,9),(24,22)],fill='#64c5d8',width=1)
d.line([(7,19),(20,22)],fill='#e2e7ef',width=1)
# Subtle nested planar cut: an empty, flattened space within the sheet.
d.polygon([(12,10),(22,12),(20,20),(10,17)],fill='#91a6bd')
d.polygon([(13,11),(21,13),(19,18),(11,17)],fill='#eaf3ef')
d.line([(13,11),(21,13),(19,18)],fill='#f7fff5',width=1)
d.line([(10,17),(20,20)],fill='#7cbecd',width=1)
# Restrained displaced edge fragments emphasize spatial separation.
d.line([(3,16),(2,20),(6,22)],fill='#75b9cc',width=1)
d.line([(25,25),(24,28),(18,27)],fill='#928bc8',width=1)
a.save(out/'dual-vector-foil-v1.png')
im=Image.new('RGB',(1150,790),'#22252e');dr=ImageDraw.Draw(im)
f=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',23);t=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',36)
dr.text((45,30),'二向箔 · 工具外观预览',font=t,fill='#e6edf0')
dr.text((47,86),'32×32 像素 / 银白薄片 · 青蓝折边 · 淡紫空间残影',font=f,fill='#aab6c8')
b=a.resize((512,512),Image.Resampling.NEAREST);im.paste(b,(50,160),b)
dr.text((655,195),'物品栏效果',font=f,fill='#e6edf0')
for i,k in enumerate([1,2,3]):
 x=655+i*120;y=265
 dr.rectangle((x-5,y-5,x+32*k+5,y+32*k+5),fill='#85858b',outline='#42414b',width=3)
 b=a.resize((32*k,32*k),Image.Resampling.NEAREST);im.paste(b,(x,y),b)
for i,s in enumerate(['薄如纸张的斜向轮廓','中央嵌套平面，表现降维感','边缘错位，呼应本模组空间配色']):dr.text((645,435+i*48),s,font=f,fill='#b6c1d0')
dr.text((45,730),'外观草案 V1 · 尚未写入游戏 · 功能未定义',font=f,fill='#aab1bf')
im.save(out/'dual-vector-foil-preview-v1.png')
