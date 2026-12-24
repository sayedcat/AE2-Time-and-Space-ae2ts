Add-Type -AssemblyName System.Drawing
$bmp=[System.Drawing.Bitmap]::new(1100,1000)
$g=[System.Drawing.Graphics]::FromImage($bmp)
$g.SmoothingMode=[System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
$g.Clear([System.Drawing.Color]::FromArgb(23,27,36))
function Point3($x,$y,$z){[System.Drawing.PointF]::new([single](550+($x-$z)*23),[single](810+($x+$z)*10-$y*23))}
function Face($pts,$color){$brush=[System.Drawing.SolidBrush]::new([System.Drawing.ColorTranslator]::FromHtml($color));$g.FillPolygon($brush,[System.Drawing.PointF[]]$pts);$pen=[System.Drawing.Pen]::new([System.Drawing.Color]::FromArgb(40,45,57),1);$g.DrawPolygon($pen,[System.Drawing.PointF[]]$pts);$brush.Dispose();$pen.Dispose()}
function Voxel($x,$y,$z,$top,$left,$right){Face @((Point3 $x ($y+1) $z),(Point3 ($x+1) ($y+1) $z),(Point3 ($x+1) ($y+1) ($z+1)),(Point3 $x ($y+1) ($z+1))) $top;Face @((Point3 $x $y ($z+1)),(Point3 ($x+1) $y ($z+1)),(Point3 ($x+1) ($y+1) ($z+1)),(Point3 $x ($y+1) ($z+1))) $left;Face @((Point3 ($x+1) $y $z),(Point3 ($x+1) $y ($z+1)),(Point3 ($x+1) ($y+1) ($z+1)),(Point3 ($x+1) ($y+1) $z)) $right}
for($y=0;$y -lt 5;$y++){ $r=6-$y;for($sum=-2*$r;$sum -le 2*$r;$sum++){for($x=-$r;$x -le $r;$x++){$z=$sum-$x;if($z -lt -$r -or $z -gt $r){continue};$edge=([Math]::Abs($x)-eq $r -or [Math]::Abs($z)-eq $r);if($edge){Voxel $x $y $z '#b2afc3' '#66647d' '#807d96'}else{Voxel $x $y $z '#85869a' '#55586c' '#676a80'}}}}
# Voxelized cube rotated 24 degrees around Z, then 24 degrees around Y.
$cells=@{};$a=24*[Math]::PI/180;$b=24*[Math]::PI/180
for($x=-6;$x -le 6;$x++){for($y=-6;$y -le 6;$y++){for($z=-6;$z -le 6;$z++){$rx=$x*[Math]::Cos($b)-$z*[Math]::Sin($b);$rz=$x*[Math]::Sin($b)+$z*[Math]::Cos($b);$ux=$rx*[Math]::Cos($a)+$y*[Math]::Sin($a);$uy=-$rx*[Math]::Sin($a)+$y*[Math]::Cos($a);if([Math]::Abs($ux)-le 3.5 -and [Math]::Abs($uy)-le 3.5 -and [Math]::Abs($rz)-le 3.5){$cells["$x,$y,$z"]=[pscustomobject]@{X=$x;Y=($y+12);Z=$z}}}}}
$sorted=$cells.Values | Sort-Object @{Expression={ $_.Y}},@{Expression={ $_.X+$_.Z}}
foreach($v in $sorted){$x=$v.X;$y=$v.Y;$z=$v.Z;$origY=$y-12;$rim=0;foreach($d in @(@(1,0,0),@(-1,0,0),@(0,1,0),@(0,-1,0),@(0,0,1),@(0,0,-1))){if(-not $cells.ContainsKey("$($x+$d[0]),$($origY+$d[1]),$($z+$d[2])")){$rim++}};if($rim -ge 2){Voxel $x $y $z '#bfc4d3' '#777d96' '#949bb2'}else{Voxel $x $y $z '#748b9c' '#405b70' '#526e83'}}
$font=[System.Drawing.Font]::new('Microsoft YaHei',25);$small=[System.Drawing.Font]::new('Microsoft YaHei',13);$white=[System.Drawing.Brushes]::Gainsboro;$muted=[System.Drawing.SolidBrush]::new([System.Drawing.Color]::FromArgb(158,171,191));$g.DrawString('托举式巨构 · V1',$font,$white,50,38);$g.DrawString('阶梯基座 + 方块化斜置立方体',$small,$muted,54,91);$g.DrawString('基座 13 → 11 → 9 → 7 → 5 格 · 共 5 层',$small,$white,54,886);$g.DrawString('上部：7 格立方体斜置后体素化 · 保留方块阶梯轮廓',$small,$white,54,919);$g.DrawString('造型预览 / 材料配色暂定 / 未写入游戏',$small,$muted,54,954);$bmp.Save('D:/D/ae2ts/design-previews/lifted-cube-v1.png');$g.Dispose();$bmp.Dispose()
