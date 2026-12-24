Add-Type -AssemblyName System.Drawing
$dir=Join-Path $PSScriptRoot '.'
$base=[Drawing.Bitmap]::new((Join-Path $dir 'ae2/controller.png'))
$lights=[Drawing.Bitmap]::new((Join-Path $dir 'ae2/controller_lights.png'))
$tex=[Drawing.Bitmap]::new(16,16)
for($y=0;$y -lt 16;$y++){for($x=0;$x -lt 16;$x++){
$c=$base.GetPixel($x,$y);$v=($c.R+$c.G+$c.B)/3
if($v -gt 205){$n=[Drawing.Color]::FromArgb(255,[Math]::Min(255,$c.R-9),[Math]::Min(255,$c.G-3),[Math]::Min(255,$c.B+3))}
elseif($v -lt 65){$n=[Drawing.Color]::FromArgb(255,29,30,42)}
else{$n=[Drawing.Color]::FromArgb(255,[Math]::Min(255,$c.R-4),[Math]::Min(255,$c.G),[Math]::Min(255,$c.B+12))}
$tex.SetPixel($x,$y,$n)
}}
$tex.Save((Join-Path $dir 'hyperspace-controller-v6-base.png'))
$on=[Drawing.Bitmap]::new($base)
# A small dark recess separates the hands from the original maze.
$dark=[Drawing.Color]::FromArgb(25,27,34)
for($y=5;$y -le 10;$y++){for($x=5;$x -le 10;$x++){if(!(($x -eq 5 -or $x -eq 10) -and ($y -eq 5 -or $y -eq 10))){$on.SetPixel($x,$y,$dark)}}}
$hand=[Drawing.Color]::FromArgb(205,240,244)
$short=[Drawing.Color]::FromArgb(166,155,224)
$hub=[Drawing.Color]::FromArgb(248,249,250)
$on.SetPixel(8,5,$hand)
$on.SetPixel(8,6,$hand)
$on.SetPixel(8,7,$hand)
$on.SetPixel(8,8,$hub)
$on.SetPixel(7,8,$short)
$on.SetPixel(6,9,$short)
$on.Save((Join-Path $dir 'hyperspace-controller-v6-active.png'))
$sheet=[Drawing.Bitmap]::new(1200,670);$g=[Drawing.Graphics]::FromImage($sheet);$g.Clear([Drawing.Color]::FromArgb(33,34,40));$g.InterpolationMode=[Drawing.Drawing2D.InterpolationMode]::NearestNeighbor;$g.PixelOffsetMode=[Drawing.Drawing2D.PixelOffsetMode]::Half
$white=[Drawing.SolidBrush]::new([Drawing.Color]::FromArgb(224,228,239));$muted=[Drawing.SolidBrush]::new([Drawing.Color]::FromArgb(158,167,190));$font=[Drawing.Font]::new('Microsoft YaHei',15);$title=[Drawing.Font]::new('Microsoft YaHei',26,[Drawing.FontStyle]::Bold)
$g.DrawString('超时空控制器',$title,$white,40,28);$g.DrawString('V6 / 原版 ME 控制器材质衍生 · 16 × 16 像素',$font,$muted,42,84)
$g.DrawImage($base,45,185,256,256);$g.DrawImage($on,355,185,256,256)
$g.DrawString('原版 ME 控制器',$font,$white,70,470);$g.DrawString('超时空控制器 · 工作状态',$font,$white,350,470)
$top=[Drawing.Point[]]@([Drawing.Point]::new(900,155),[Drawing.Point]::new(1080,245),[Drawing.Point]::new(720,245));$left=[Drawing.Point[]]@([Drawing.Point]::new(720,245),[Drawing.Point]::new(900,335),[Drawing.Point]::new(720,450));$right=[Drawing.Point[]]@([Drawing.Point]::new(900,335),[Drawing.Point]::new(1080,245),[Drawing.Point]::new(900,540))
$g.DrawImage($on,$top);$g.DrawImage($on,$left);$g.DrawImage($on,$right)
$g.DrawString('原版材质保留 / 仅中央加入微型指针',$font,$muted,45,560);$g.DrawString('中央加深凹槽 / 亮色长短针 / 保留外围原版纹路',$font,$muted,45,594)
$sheet.Save((Join-Path $dir 'hyperspace-controller-v6-preview.png'))
$g.Dispose();$sheet.Dispose();$base.Dispose();$lights.Dispose();$tex.Dispose();$on.Dispose()


