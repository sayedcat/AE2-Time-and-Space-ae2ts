Add-Type -AssemblyName System.Drawing
$dir='D:/D/ae2ts/design-previews'
$src=[System.Drawing.Bitmap]::new("$dir/ae2/controller.png")
$core=[System.Drawing.Bitmap]::new($src)
# Preserve the original perimeter and circuit work; replace only the central 8x8 inset.
$rows=@('..abb a..','..ac ca..','bacddcab','bcdeedcb','bcdeedcb','bacddcab','..ac ca..','..abb a..')
$rows=@('..abba..','..acca..','bacddcab','bcdeedcb','bcdeedcb','bacddcab','..acca..','..abba..')
$colors=@{a='#484456';b='#9390A5';c='#CBC9D6';d='#70638F';e='#CEB4F2'}
for($y=0;$y -lt 8;$y++){for($x=0;$x -lt 8;$x++){$k=[string]$rows[$y][$x];if($colors.ContainsKey($k)){$core.SetPixel($x+4,$y+4,[System.Drawing.ColorTranslator]::FromHtml($colors[$k]))}}}
$core.Save("$dir/anti-entropy-core-v1.png")
$bmp=[System.Drawing.Bitmap]::new(1100,650);$g=[System.Drawing.Graphics]::FromImage($bmp);$g.Clear([System.Drawing.Color]::FromArgb(29,30,36));$g.InterpolationMode=[System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor;$g.PixelOffsetMode=[System.Drawing.Drawing2D.PixelOffsetMode]::Half
$g.DrawImage($src,65,155,256,256);$g.DrawImage($core,402,155,256,256)
# Isometric cube using the actual 16px proposal on each face.
$top=[System.Drawing.PointF[]]@([System.Drawing.PointF]::new(877,151),[System.Drawing.PointF]::new(1005,215),[System.Drawing.PointF]::new(749,215))
$left=[System.Drawing.PointF[]]@([System.Drawing.PointF]::new(749,215),[System.Drawing.PointF]::new(877,279),[System.Drawing.PointF]::new(749,363))
$right=[System.Drawing.PointF[]]@([System.Drawing.PointF]::new(877,279),[System.Drawing.PointF]::new(1005,215),[System.Drawing.PointF]::new(877,427))
$g.DrawImage($core,$top);$g.DrawImage($core,$left);$g.DrawImage($core,$right)
$font=[System.Drawing.Font]::new('Microsoft YaHei',24);$sub=[System.Drawing.Font]::new('Microsoft YaHei',14);$brush=[System.Drawing.Brushes]::Gainsboro;$muted=[System.Drawing.Brushes]::DarkGray
$g.DrawString('反熵核心 · V1',$font,$brush,55,35);$g.DrawString('直接沿用 AE2 ME 控制器底材 / 中央收束核心 / 16×16 像素',$sub,$muted,58,83)
$g.DrawString('AE2 原始材质',$sub,$brush,115,450);$g.DrawString('反熵核心 · 单面',$sub,$brush,445,450);$g.DrawString('方块效果示意',$sub,$brush,810,450)
$g.DrawString('保留原版外圈与电路走向，中心增加银灰四向夹持结构和淡紫核心。',$sub,$muted,58,555);$g.DrawString('仅贴图设计预览 · 尚未注册方块或写入游戏资源',$sub,$muted,58,592)
$bmp.Save("$dir/anti-entropy-core-v1-preview.png");$g.Dispose();$bmp.Dispose();$src.Dispose();$core.Dispose()
