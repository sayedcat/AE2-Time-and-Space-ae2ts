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
$tex.Save((Join-Path $dir 'hyperspace-controller-v4-base.png'))
$on=[Drawing.Bitmap]::new($tex)
for($y=0;$y -lt 16;$y++){for($x=0;$x -lt 16;$x++){$c=$lights.GetPixel($x,$y);if($c.A -gt 0){$v=[Math]::Max($c.R,[Math]::Max($c.G,$c.B))/255.;$violet=(($x+$y) % 16) -ge 9;if($violet){$r=137;$g=122;$b=220}else{$r=81;$g=202;$b=222};$old=$on.GetPixel($x,$y);$a=$c.A/255.;$on.SetPixel($x,$y,[Drawing.Color]::FromArgb(255,[int]($old.R*(1-$a)+$r*$v*$a),[int]($old.G*(1-$a)+$g*$v*$a),[int]($old.B*(1-$a)+$b*$v*$a)))}}}
# Keep the original outer two pixels; replace the centre with a recessed pixel clock.
$palette=@{
 '.'=[Drawing.Color]::FromArgb(29,30,42)
 'o'=[Drawing.Color]::FromArgb(65,63,84)
 'r'=[Drawing.Color]::FromArgb(133,139,161)
 'h'=[Drawing.Color]::FromArgb(202,205,219)
 't'=[Drawing.Color]::FromArgb(224,229,239)
 'c'=[Drawing.Color]::FromArgb(86,205,222)
 'p'=[Drawing.Color]::FromArgb(159,140,222)
}
$rows=@(
'....rrrr....',
'..rrhtthrr..',
'.rh..tt..hr.',
'.r.t....t.r.',
'rh.t....t.hr',
'rt....c...tr',
'rt....c...tr',
'rh....cpp.hr',
'.r.t....p.r.',
'.rh..tt..hr.',
'..rrhtthrr..',
'....rrrr....'
)
for($y=0;$y -lt 12;$y++){for($x=0;$x -lt 12;$x++){$on.SetPixel($x+2,$y+2,$palette[[string]$rows[$y][$x]])}}
$on.Save((Join-Path $dir 'hyperspace-controller-v4-active.png'))
$sheet=[Drawing.Bitmap]::new(1200,670);$g=[Drawing.Graphics]::FromImage($sheet);$g.Clear([Drawing.Color]::FromArgb(33,34,40));$g.InterpolationMode=[Drawing.Drawing2D.InterpolationMode]::NearestNeighbor;$g.PixelOffsetMode=[Drawing.Drawing2D.PixelOffsetMode]::Half
$white=[Drawing.SolidBrush]::new([Drawing.Color]::FromArgb(224,228,239));$muted=[Drawing.SolidBrush]::new([Drawing.Color]::FromArgb(158,167,190));$font=[Drawing.Font]::new('Microsoft YaHei',15);$title=[Drawing.Font]::new('Microsoft YaHei',26,[Drawing.FontStyle]::Bold)
$g.DrawString('超时空控制器',$title,$white,40,28);$g.DrawString('V4 / 原版 ME 控制器材质衍生 · 16 × 16 像素',$font,$muted,42,84)
$g.DrawImage($base,45,185,256,256);$g.DrawImage($on,355,185,256,256)
$g.DrawString('原版 ME 控制器',$font,$white,70,470);$g.DrawString('超时空控制器 · 工作状态',$font,$white,350,470)
$top=[Drawing.Point[]]@([Drawing.Point]::new(900,155),[Drawing.Point]::new(1080,245),[Drawing.Point]::new(720,245));$left=[Drawing.Point[]]@([Drawing.Point]::new(720,245),[Drawing.Point]::new(900,335),[Drawing.Point]::new(720,450));$right=[Drawing.Point[]]@([Drawing.Point]::new(900,335),[Drawing.Point]::new(1080,245),[Drawing.Point]::new(900,540))
$g.DrawImage($on,$top);$g.DrawImage($on,$left);$g.DrawImage($on,$right)
$g.DrawString('AE 外框 / 阶梯钟盘 / 双指针',$font,$muted,45,560);$g.DrawString('参考闪电科技的灰紫凹槽层次 · 中央改为钟表',$font,$muted,45,594)
$sheet.Save((Join-Path $dir 'hyperspace-controller-v4-preview.png'))
$g.Dispose();$sheet.Dispose();$base.Dispose();$lights.Dispose();$tex.Dispose();$on.Dispose()

