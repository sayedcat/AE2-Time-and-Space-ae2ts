from pathlib import Path
p=Path('design-previews/truth-fruit/draw-preview.py')
s=p.read_text(encoding='utf-8')
s=s.replace("'..oHWWHHhhhhdo..'","'..oHWWHHchhhdo..'").replace("'..oHHHhhhhdddo..'","'..oHHHhcCchddo..'").replace("'..ohhhhhhdddpo..'","'..ohhhcCWcc dpo..'".replace(' ','' )).replace("'...ohhhhdddpo...'","'...ohhcCcddpo...'")
s=s.replace("'#73634f'","'#414856'").replace("'#87754f'","'#697485'").replace("'#baa574'","'#8295a7'").replace("'#ded09b'","'#b9d3d8'").replace("'#f1e8c3'","'#deece8'").replace("'#fffbed'","'#f5fff4'").replace("'#aaa0b9'","'#777ba7'").replace("'#cbc0d7'","'#aaa7cf'")
s=s.replace("'P':'#aaa7cf'","'P':'#aaa7cf','c':'#497c95','C':'#79d5dd'")
s=s.replace('truth-fruit-v1.png','truth-fruit-v2.png').replace('truth-fruit-preview-v1.png','truth-fruit-preview-v2.png')
s=s.replace('象牙白果实 · 淡金阴影 · 淡紫反光','银白果实 · 时间水晶青蓝 · 紫色晶化阴影').replace('保留原版苹果的像素轮廓','银灰轮廓，呼应本模组外壳').replace('顶部青绿叶，金棕色果梗','中央青蓝晶纹，呼应时间水晶').replace('低饱和紫色点缀下缘','银白高光，淡紫色晶化下缘').replace('外观草案 V1','外观草案 V2')
Path('design-previews/truth-fruit/draw-preview-v2.py').write_text(s,encoding='utf-8')
