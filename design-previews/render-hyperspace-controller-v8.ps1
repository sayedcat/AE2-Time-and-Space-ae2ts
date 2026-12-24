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
$tex.Save((Join-Path $dir 'hyperspace-controller-v8-base.png'))
$on=[Drawing.Bitmap]::new($base)
# Centre dial: hands replace the inner maze; staggered corner brackets suggest spatial offset.
$palette=@{
 '.'=[Drawing.Color]::FromArgb(25,27,34)
 'd'=[Drawing.Color]::FromArgb(65,63,84)
 'g'=[Drawing.Color]::FromArgb(148,151,169)
 's'=[Drawing.Color]::FromArgb(187,190,202)
 'w'=[Drawing.Color]::FromArgb(230,230,234)
 'h'=[Drawing.Color]::FromArgb(246,246,247)
}
$rows=@(
'gg..w.....',
'g...w..gg.',
'..s.w...g.',
'....w.....',
'....w..s..',
'.ssshwwww.',
'...s......',
'..s....s..',
'.g.....ggg',
'.ggg......'
)
for($y=0;$y -lt 10;$y++){for($x=0;$x -lt 10;$x++){$on.SetPixel($x+3,$y+3,$palette[[string]$rows[$y][$x]])}}
$on.Save((Join-Path $dir 'hyperspace-controller-v8-active.png'))
$sheet=[Drawing.Bitmap]::new(1200,670);$g=[Drawing.Graphics]::FromImage($sheet);$g.Clear([Drawing.Color]::FromArgb(33,34,40));$g.InterpolationMode=[Drawing.Drawing2D.InterpolationMode]::NearestNeighbor;$g.PixelOffsetMode=[Drawing.Drawing2D.PixelOffsetMode]::Half
$white=[Drawing.SolidBrush]::new([Drawing.Color]::FromArgb(224,228,239));$muted=[Drawing.SolidBrush]::new([Drawing.Color]::FromArgb(158,167,190));$font=[Drawing.Font]::new('Microsoft YaHei',15);$title=[Drawing.Font]::new('Microsoft YaHei',26,[Drawing.FontStyle]::Bold)
$g.DrawString('超时空控制器',$title,$white,40,28);$g.DrawString('V8 / 原版 ME 控制器材质衍生 · 16 × 16 像素',$font,$muted,42,84)
$g.DrawImage($base,45,185,256,256);$g.DrawImage($on,355,185,256,256)
$g.DrawString('原版 ME 控制器',$font,$white,70,470);$g.DrawString('超时空控制器 · 工作状态',$font,$white,350,470)
$top=[Drawing.Point[]]@([Drawing.Point]::new(900,155),[Drawing.Point]::new(1080,245),[Drawing.Point]::new(720,245));$left=[Drawing.Point[]]@([Drawing.Point]::new(720,245),[Drawing.Point]::new(900,335),[Drawing.Point]::new(720,450));$right=[Drawing.Point[]]@([Drawing.Point]::new(900,335),[Drawing.Point]::new(1080,245),[Drawing.Point]::new(900,540))
$g.DrawImage($on,$top);$g.DrawImage($on,$left);$g.DrawImage($on,$right)
$g.DrawString('中央折线改为指针 / 错位刻度与空间折角',$font,$muted,45,560);$g.DrawString('原版灰白色板 · 长短针与断开的方形轨迹',$font,$muted,45,594)
$sheet.Save((Join-Path $dir 'hyperspace-controller-v8-preview.png'))
$g.Dispose();$sheet.Dispose();$base.Dispose();$lights.Dispose();$tex.Dispose();$on.Dispose()




