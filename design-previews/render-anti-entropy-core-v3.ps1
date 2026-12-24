Add-Type -AssemblyName System.Drawing
$dir='D:/D/ae2ts/design-previews'
$src=[System.Drawing.Bitmap]::new("$dir/ae2/controller.png")
$core=[System.Drawing.Bitmap]::new(16,16)
# Solid AE-grey casing, paired inset cartridges and small restrained status pixels.
$colors=@{a='#D5D5DD';b='#A6A7B7';c='#77798D';d='#4B4D61';e='#30323E';f='#BBBDCB';g='#8B8DA2';h='#66677D';i='#C9BADF';j='#9584B0'}
$rows=@(
'abbbbbbbbbbbbbbc',
'baffffffffffffcd',
'bfgccccccccccgcd',
'bfcddeeeedddecdd',
'bfcdefghefgedcdd',
'bfcdefghefgedcdd',
'bfcdefghefgedcdd',
'bfcddeeeedddecdd',
'bfgccccccccccgcd',
'bfghhhhhhhhhhccd',
'bfghfffffhhhiccd',
'bfghggggghhhjccd',
'bfgccccccccccgcd',
'bfcccccccccccccd',
'bgdddddddddddddd',
'cddddddddddddddd')
for($y=0;$y -lt 16;$y++){for($x=0;$x -lt 16;$x++){$core.SetPixel($x,$y,[System.Drawing.ColorTranslator]::FromHtml($colors[[string]$rows[$y][$x]]))}}
$core.Save("$dir/anti-entropy-core-v3.png")
$bmp=[System.Drawing.Bitmap]::new(1100,650);$g=[System.Drawing.Graphics]::FromImage($bmp);$g.Clear([System.Drawing.Color]::FromArgb(29,30,36));$g.InterpolationMode=[System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor;$g.PixelOffsetMode=[System.Drawing.Drawing2D.PixelOffsetMode]::Half
$g.DrawImage($core,65,155,256,256);$g.DrawImage($core,402,155,256,256)
# Isometric cube using the actual 16px proposal on each face.
$top=[System.Drawing.PointF[]]@([System.Drawing.PointF]::new(877,151),[System.Drawing.PointF]::new(1005,215),[System.Drawing.PointF]::new(749,215))
$left=[System.Drawing.PointF[]]@([System.Drawing.PointF]::new(749,215),[System.Drawing.PointF]::new(877,279),[System.Drawing.PointF]::new(749,363))
$right=[System.Drawing.PointF[]]@([System.Drawing.PointF]::new(877,279),[System.Drawing.PointF]::new(1005,215),[System.Drawing.PointF]::new(877,427))
$g.DrawImage($core,$top);$g.DrawImage($core,$left);$g.DrawImage($core,$right)
$font=[System.Drawing.Font]::new('Microsoft YaHei',24);$sub=[System.Drawing.Font]::new('Microsoft YaHei',14);$brush=[System.Drawing.Brushes]::Gainsboro;$muted=[System.Drawing.Brushes]::DarkGray
$g.DrawString('反熵核心 · V3',$font,$brush,55,35);$g.DrawString('AE 灰色机壳 / 双列内嵌组件 / 16×16 像素',$sub,$muted,58,83)
$g.DrawString('独立设计 · 正面',$sub,$brush,115,450);$g.DrawString('反熵核心 · 单面',$sub,$brush,445,450);$g.DrawString('方块效果示意',$sub,$brush,810,450)
$g.DrawString('双列封装组件、下部检修盖与微型状态灯；亮部按左上光源绘制。',$sub,$muted,58,555);$g.DrawString('仅贴图设计预览 · 尚未注册方块或写入游戏资源',$sub,$muted,58,592)
$bmp.Save("$dir/anti-entropy-core-v3-preview.png");$g.Dispose();$bmp.Dispose();$src.Dispose();$core.Dispose()
