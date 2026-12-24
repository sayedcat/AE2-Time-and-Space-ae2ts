Add-Type -AssemblyName System.Drawing
$cells=@{}
$materialNames=@('field_shell','time_crystal_block','spatial_crystal_block','time_constraint_cube','space_constraint_cube','anti_entropy_core','black_hole_nucleon')
$materials=@()
foreach($name in $materialNames){$source=[Drawing.Bitmap]::new("D:/D/ae2ts/src/main/resources/assets/ae2ts/textures/block/$name.png");$tile=[Drawing.Bitmap]::new(16,16);$tg=[Drawing.Graphics]::FromImage($tile);$tg.DrawImage($source,[Drawing.Rectangle]::new(0,0,16,16),0,0,16,16,[Drawing.GraphicsUnit]::Pixel);$tg.Dispose();$materials+=,$tile;$source.Dispose()}
function Put($x,$y,$z,$black){$cells["$x,$y,$z"]=[pscustomobject]@{X=[int]$x;Y=[int]$y;Z=[int]$z;Black=$black}}
# Three thick octagonal terraces, with black foundation courses and perimeter bands.
for($y=0;$y -lt 9;$y++){$tier=[int][Math]::Floor($y/3);$r=@(24,19,14)[$tier];$cut=@(34,27,20)[$tier];for($x=-$r;$x -le $r;$x++){for($z=-$r;$z -le $r;$z++){if([Math]::Abs($x)+[Math]::Abs($z)-gt $cut){continue};$edge=[Math]::Abs($x)-eq $r -or [Math]::Abs($z)-eq $r -or [Math]::Abs($x)+[Math]::Abs($z)-eq $cut;Put $x $y $z (($y%3-eq 0)-or $edge)}}}
# Broad processional stairs on four axes.
for($d=15;$d -le 24;$d++){$top=[int][Math]::Floor((24-$d)*.6)+2;for($q=-3;$q -le 3;$q++){for($y=0;$y -le $top;$y++){Put $d $y $q ($q-eq -3 -or $q-eq 3);Put (-$d) $y $q ($q-eq -3 -or $q-eq 3);Put $q $y $d ($q-eq -3 -or $q-eq 3);Put $q $y (-$d) ($q-eq -3 -or $q-eq 3)}}}
# Raised central receiving dais.
for($y=9;$y -le 10;$y++){for($x=-6;$x -le 6;$x++){for($z=-6;$z -le 6;$z++){if([Math]::Abs($x)+[Math]::Abs($z)-le 9){Put $x $y $z ($y-eq 9 -or [Math]::Abs($x)+[Math]::Abs($z)-ge 8)}}}}
# Four monumental buttresses, inclining toward the suspended core.
foreach($sx in @(-1,1)){foreach($sz in @(-1,1)){for($y=9;$y -le 17;$y++){$r=12-[int][Math]::Floor(($y-9)/2);for($a=-1;$a -le 1;$a++){for($b=-1;$b -le 1;$b++){Put ($sx*$r+$a) $y ($sz*$r+$b) ($a-eq -1 -or $a-eq 1 -or $b-eq -1 -or $b-eq 1 -or $y-eq 17)}}}}}
# Eight projecting ceremonial plinths, with white inset caps.
foreach($pair in @(@(21,0),@(-21,0),@(0,21),@(0,-21),@(15,15),@(15,-15),@(-15,15),@(-15,-15))){$cx=$pair[0];$cz=$pair[1];for($y=0;$y -le 4;$y++){for($a=-3;$a -le 3;$a++){for($b=-3;$b -le 3;$b++){if([Math]::Abs($a)+[Math]::Abs($b)-gt 5){continue};Put ($cx+$a) $y ($cz+$b) ($y-eq 0 -or $y-eq 3 -or [Math]::Abs($a)-eq 3 -or [Math]::Abs($b)-eq 3)}}}}
# Rhythmic pale pilasters and recessed dark panels in the tier walls.
foreach($tier in @(0,1,2)){$r=@(24,19,14)[$tier];$max=@(10,8,6)[$tier];for($q=-$max;$q -le $max;$q+=4){for($dy=1;$dy -le 2;$dy++){Put $r ($tier*3+$dy) $q $false;Put (-$r) ($tier*3+$dy) $q $false;Put $q ($tier*3+$dy) $r $false;Put $q ($tier*3+$dy) (-$r) $false}}}
# Raised concentric octagonal inlays on the upper terrace.
for($x=-13;$x -le 13;$x++){for($z=-13;$z -le 13;$z++){$m=[Math]::Max([Math]::Abs($x),[Math]::Abs($z));$sum=[Math]::Abs($x)+[Math]::Abs($z);if(($m-eq 12 -and $sum-le 17)-or ($sum-eq 17 -and $m-le 12)){Put $x 9 $z $true};if(($m-eq 10 -and $sum-le 14)-or ($sum-eq 14 -and $m-le 10)){Put $x 9 $z $false}}}
# Processional stair balustrades, capped in white.
for($d=15;$d -le 23;$d++){$top=[int][Math]::Floor((24-$d)*.6)+2;foreach($q in @(-4,4)){Put $d ($top+1) $q $true;Put $d ($top+2) $q $false;Put (-$d) ($top+1) $q $true;Put (-$d) ($top+2) $q $false;Put $q ($top+1) $d $true;Put $q ($top+2) $d $false;Put $q ($top+1) (-$d) $true;Put $q ($top+2) (-$d) $false}}
# Articulated buttress bases and broad, layered capitals.
foreach($sx in @(-1,1)){foreach($sz in @(-1,1)){for($y=9;$y -le 10;$y++){for($a=-2;$a -le 2;$a++){for($b=-2;$b -le 2;$b++){Put ($sx*12+$a) $y ($sz*12+$b) ($y-eq 9)}}};for($y=16;$y -le 18;$y++){$r=8;$width=if($y-eq 17){2}else{1};for($a=-$width;$a -le $width;$a++){for($b=-$width;$b -le $width;$b++){Put ($sx*$r+$a) $y ($sz*$r+$b) ($y-eq 17)}}}}}
# Orthogonal basis: a cube body diagonal points vertically. 17-block source cube.
for($x=-14;$x -le 14;$x++){for($z=-14;$z -le 14;$z++){for($dy=-15;$dy -le 15;$dy++){$u=$x/[Math]::Sqrt(2)+$z/[Math]::Sqrt(6)+$dy/[Math]::Sqrt(3);$v=-$x/[Math]::Sqrt(2)+$z/[Math]::Sqrt(6)+$dy/[Math]::Sqrt(3);$w=-2*$z/[Math]::Sqrt(6)+$dy/[Math]::Sqrt(3);$abs=@([Math]::Abs($u),[Math]::Abs($v),[Math]::Abs($w));if(($abs|Measure-Object -Maximum).Maximum-gt 8.5){continue};$edgeCount=@($abs|Where-Object {$_ -gt 6.9}).Count;$faceCenter=($abs|Where-Object {$_ -lt 2.2}).Count-ge 2;$cross=($abs|Where-Object {$_ -lt .65}).Count-ge 1;Put $x ($dy+30) $z ($edgeCount-ge 2 -or $faceCenter -or $cross)}}}
foreach($cx in -1,0,1){foreach($cy in 29,30,31){foreach($cz in -1,0,1){Put $cx $cy $cz $true}}}
function Render($path,$view){
$bmp=[System.Drawing.Bitmap]::new(1500,1450);$g=[System.Drawing.Graphics]::FromImage($bmp);$g.SmoothingMode=[System.Drawing.Drawing2D.SmoothingMode]::None;$g.InterpolationMode=[Drawing.Drawing2D.InterpolationMode]::NearestNeighbor;$g.PixelOffsetMode=[Drawing.Drawing2D.PixelOffsetMode]::Half;$g.Clear([System.Drawing.Color]::FromArgb(238,238,238));$pen=[System.Drawing.Pen]::new([System.Drawing.Color]::FromArgb(90,90,90),.38)
function P($x,$y,$z){if($view-eq 1){$xx=$x*.92-$z*.38;$zz=$x*.38+$z*.92}else{$xx=$x;$zz=$z};[System.Drawing.PointF]::new([single](750+($xx-$zz)*14),[single](1075+($xx+$zz)*6.2-$y*19))}
function F($pts,$shade){
$dest=[Drawing.PointF[]]@($pts[0],$pts[1],$pts[3])
$g.DrawImage($materials[$script:materialIndex],$dest)
if($shade -lt 200){$alpha=if($shade -lt 100){48}else{25};$brush=[Drawing.SolidBrush]::new([Drawing.Color]::FromArgb($alpha,0,0,0));$g.FillPolygon($brush,[Drawing.PointF[]]$pts);$brush.Dispose()}
}# Painter ordering by camera depth: far-to-near, then elevation.
$sorted=$cells.Values|Sort-Object @{Expression={if($view-eq 1){($_.X*1.3+$_.Z*.54)+$_.Y*.75}else{($_.X+$_.Z)+$_.Y*.75}}}
foreach($c in $sorted){$x=$c.X;$y=$c.Y;$z=$c.Z
$script:materialIndex=0
if(-not $c.Black){$script:materialIndex=if($y -ge 19){if($x -ge 0){1}else{2}}elseif($y -ge 9){2}elseif($y -ge 6){1}else{2}}
elseif($y -ge 19 -or ($y -ge 9 -and $y -le 10)){$script:materialIndex=if($y -ge 19){if($x -ge 0){3}else{4}}else{if($x*$z -ge 0){3}else{4}}}if($c.Black -and $y -ge 0 -and $y -le 1){$script:materialIndex=if($y -eq 0){3}else{4}}
if([Math]::Abs($x)-le 1 -and [Math]::Abs($y-30)-le 1 -and [Math]::Abs($z)-le 1){$script:materialIndex=if($x-eq 0 -and $y-eq 30 -and $z-eq 0){6}else{5}}
if($view -eq 2 -and $y-ge 19 -and ($x-gt 0 -or $z-gt 0)){continue}
if($c.Black){$t=48;$l=25;$r=35}else{$t=248;$l=184;$r=215};if(-not $cells.ContainsKey("$x,$($y+1),$z")){F @((P $x ($y+1) $z),(P ($x+1) ($y+1) $z),(P ($x+1) ($y+1) ($z+1)),(P $x ($y+1) ($z+1))) $t};if(-not $cells.ContainsKey("$x,$y,$($z+1)")){F @((P $x $y ($z+1)),(P ($x+1) $y ($z+1)),(P ($x+1) ($y+1) ($z+1)),(P $x ($y+1) ($z+1))) $l};if(-not $cells.ContainsKey("$($x+1),$y,$z")){F @((P ($x+1) $y $z),(P ($x+1) $y ($z+1)),(P ($x+1) ($y+1) ($z+1)),(P ($x+1) ($y+1) $z)) $r}}
$font=[System.Drawing.Font]::new('Microsoft YaHei',27);$small=[System.Drawing.Font]::new('Microsoft YaHei',15);$g.DrawString('时空圣坛 · 本模组材质搭配',$font,[System.Drawing.Brushes]::Black,55,40);$g.DrawString('力场外壳 / 时间水晶块 / 空间水晶块 / 时间约束立方 / 空间约束立方',$small,[System.Drawing.Brushes]::DimGray,58,95);$g.DrawString('基座宽 49 格 · 台坛高 9 格 · 核心原始边长 17 格',$small,[System.Drawing.Brushes]::Black,58,1330);$g.DrawString('实际贴图静态首帧预览 · 约束连纹未重算 · 尚未写入游戏',$small,[System.Drawing.Brushes]::DimGray,58,1370);$bmp.Save($path);$pen.Dispose();$g.Dispose();$bmp.Dispose()
}
Render 'D:/D/ae2ts/design-previews/altar-material-v4.png' 0
Render 'D:/D/ae2ts/design-previews/altar-material-v4-angle.png' 1

foreach($key in @($cells.Keys)){$v=$cells[$key];if($v.Y-ge 19 -and ($v.X-gt 0 -or $v.Z-gt 0)){$cells.Remove($key)}}
Render 'D:/D/ae2ts/design-previews/altar-material-v4-cutaway.png' 2
