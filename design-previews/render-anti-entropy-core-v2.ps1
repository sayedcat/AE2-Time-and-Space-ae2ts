Add-Type -AssemblyName System.Drawing
$dir='D:/D/ae2ts/design-previews'
$src=[System.Drawing.Bitmap]::new("$dir/ae2/controller.png")
$core=[System.Drawing.Bitmap]::new(16,16)
$rows=@(
'abbccccccccccbba',
'bddeeeeeeeeeeddb',
'bdffffffffffffdb',
'cefgghhhhhgggfec',
'cefgiijjjiigfec',
'cefgiklll k igfec',
'cehijlmmmljih ec',
'cehjlnoponljhec',
'cehjlnoponljhec',
'cehijlmmmljihec',
'cefgiklll k igfec',
'cefgiijjjiigfec',
'cefgghhhhhgggfec',
'bdffffffffffffdb',
'bddeeeeeeeeeeddb',
'abbccccccccccbba')
# Purpose-designed panel: stepped metal casing, dark recess, inward brackets and central crystal.
$colors=@{a='#777689';b='#B0AFC1';c='#D0CFD9';d='#E5E4EA';e='#9695A9';f='#535366';g='#727186';h='#393A4A';i='#B6B6C7';j='#676477';k='#D4D2DF';l='#8B819F';m='#4C425E';n='#A899C0';o='#DBCBF1';p='#F1EBFC'}
# Exact 16-pixel rows with symmetric chamfered square core.
$rows=@('abbccccccccccbba','bddeeeeeeeeeeddb','bdffffffffffffdb','cefgghhhhhhggfec','cefgiijjjjiigfec','cefgikllllkigfec','cehijlmmmmljihec','cehjlnopponljhec','cehjlnopponljhec','cehijlmmmmljihec','cefgikllllkigfec','cefgiijjjjiigfec','cefgghhhhhhggfec','bdffffffffffffdb','bddeeeeeeeeeeddb','abbccccccccccbba')
for($y=0;$y -lt 16;$y++){for($x=0;$x -lt 16;$x++){$core.SetPixel($x,$y,[System.Drawing.ColorTranslator]::FromHtml($colors[[string]$rows[$y][$x]]))}}
# Break the broad frame with AE-style fastener recesses, not circuit paths.
foreach($pt in @(@(2,2),@(13,2),@(2,13),@(13,13))){$core.SetPixel($pt[0],$pt[1],[System.Drawing.ColorTranslator]::FromHtml('#666579'))}
$core.Save("$dir/anti-entropy-core-v2.png")
$bmp=[System.Drawing.Bitmap]::new(1100,650);$g=[System.Drawing.Graphics]::FromImage($bmp);$g.Clear([System.Drawing.Color]::FromArgb(29,30,36));$g.InterpolationMode=[System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor;$g.PixelOffsetMode=[System.Drawing.Drawing2D.PixelOffsetMode]::Half
$g.DrawImage($core,65,155,256,256);$g.DrawImage($core,402,155,256,256)
# Isometric cube using the actual 16px proposal on each face.
$top=[System.Drawing.PointF[]]@([System.Drawing.PointF]::new(877,151),[System.Drawing.PointF]::new(1005,215),[System.Drawing.PointF]::new(749,215))
$left=[System.Drawing.PointF[]]@([System.Drawing.PointF]::new(749,215),[System.Drawing.PointF]::new(877,279),[System.Drawing.PointF]::new(749,363))
$right=[System.Drawing.PointF[]]@([System.Drawing.PointF]::new(877,279),[System.Drawing.PointF]::new(1005,215),[System.Drawing.PointF]::new(877,427))
$g.DrawImage($core,$top);$g.DrawImage($core,$left);$g.DrawImage($core,$right)
$font=[System.Drawing.Font]::new('Microsoft YaHei',24);$sub=[System.Drawing.Font]::new('Microsoft YaHei',14);$brush=[System.Drawing.Brushes]::Gainsboro;$muted=[System.Drawing.Brushes]::DarkGray
$g.DrawString('反熵核心 · V2',$font,$brush,55,35);$g.DrawString('AE 风格灰紫金属 / 独立嵌板结构 / 16×16 像素',$sub,$muted,58,83)
$g.DrawString('独立设计 · 正面',$sub,$brush,115,450);$g.DrawString('反熵核心 · 单面',$sub,$brush,445,450);$g.DrawString('方块效果示意',$sub,$brush,810,450)
$g.DrawString('阶梯金属外壳、深色内腔与收束晶核；不沿用 ME 控制器纹路。',$sub,$muted,58,555);$g.DrawString('仅贴图设计预览 · 尚未注册方块或写入游戏资源',$sub,$muted,58,592)
$bmp.Save("$dir/anti-entropy-core-v2-preview.png");$g.Dispose();$bmp.Dispose();$src.Dispose();$core.Dispose()
