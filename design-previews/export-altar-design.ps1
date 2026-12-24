$ErrorActionPreference="Stop"
Add-Type -AssemblyName System.Drawing
$cells=@{}
$materialNames=@('field_shell','time_constraint_cube','space_constraint_cube','time_constraint_cube','space_constraint_cube','anti_entropy_core','black_hole_nucleon')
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
function Get-AltarMaterial($x,$y,$z){
$c=$cells["$x,$y,$z"];if($null -eq $c){return -1}
$localMaterial=0
if(-not $c.Black){$localMaterial=if($y -ge 19){if($x -ge 0){1}else{2}}elseif($y -ge 9){2}elseif($y -ge 6){1}else{2}}
elseif($y -ge 19 -or ($y -ge 9 -and $y -le 10)){$localMaterial=if($y -ge 19){if($x -ge 0){3}else{4}}else{if($x*$z -ge 0){3}else{4}}}if($c.Black -and $y -ge 0 -and $y -le 1){$localMaterial=if($y -eq 0){3}else{4}}
if([Math]::Abs($x)-le 1 -and [Math]::Abs($y-30)-le 1 -and [Math]::Abs($z)-le 1){$localMaterial=if($x-eq 0 -and $y-eq 30 -and $z-eq 0){6}else{5}}

if($localMaterial -eq 1){$localMaterial=3}elseif($localMaterial -eq 2){$localMaterial=4};return $localMaterial
}
function Render($path,$view){
$bmp=[System.Drawing.Bitmap]::new(1500,1450);$g=[System.Drawing.Graphics]::FromImage($bmp);$g.SmoothingMode=[System.Drawing.Drawing2D.SmoothingMode]::None;$g.InterpolationMode=[Drawing.Drawing2D.InterpolationMode]::NearestNeighbor;$g.PixelOffsetMode=[Drawing.Drawing2D.PixelOffsetMode]::Half;$g.Clear([System.Drawing.Color]::FromArgb(238,238,238));$pen=[System.Drawing.Pen]::new([System.Drawing.Color]::FromArgb(90,90,90),.38)
function P($x,$y,$z){if($view-eq 1){$xx=$x*.92-$z*.38;$zz=$x*.38+$z*.92}else{$xx=$x;$zz=$z};[System.Drawing.PointF]::new([single](750+($xx-$zz)*14),[single](1075+($xx+$zz)*6.2-$y*19))}
$connected=@{}
function Test-AltarJoin($nx,$ny,$nz,$face){
if((Get-AltarMaterial $nx $ny $nz) -ne $script:materialIndex){return $false}
return (Get-AltarMaterial ($nx+$face[0]) ($ny+$face[1]) ($nz+$face[2])) -ne $script:materialIndex
}
function F($pts,$shade,$faceName){
$texture=$materials[$script:materialIndex]
if($script:materialIndex -eq 3 -or $script:materialIndex -eq 4){
switch($faceName){'up'{$right=@(1,0,0);$down=@(0,0,1);$face=@(0,1,0)}'south'{$right=@(1,0,0);$down=@(0,-1,0);$face=@(0,0,1)}'east'{$right=@(0,0,1);$down=@(0,-1,0);$face=@(1,0,0)}}
$edges=@(@(-$right[0],-$right[1],-$right[2]),$right,@(-$down[0],-$down[1],-$down[2]),$down)
$mask=0
for($i=0;$i -lt 4;$i++){if(Test-AltarJoin ($x+$edges[$i][0]) ($y+$edges[$i][1]) ($z+$edges[$i][2]) $face){$mask=$mask -bor (1 -shl $i)}}
$corners=@(@(0,2),@(1,2),@(0,3),@(1,3))
for($i=0;$i -lt 4;$i++){$a=$corners[$i][0];$b=$corners[$i][1];if(($mask -band (1 -shl $a)) -and ($mask -band (1 -shl $b)) -and (Test-AltarJoin ($x+$edges[$a][0]+$edges[$b][0]) ($y+$edges[$a][1]+$edges[$b][1]) ($z+$edges[$a][2]+$edges[$b][2]) $face)){$mask=$mask -bor (1 -shl (4+$i))}}
$key="$script:materialIndex-$mask"
if(-not $connected.ContainsKey($key)){$name=if($script:materialIndex -eq 3){'time_constraint_cube'}else{'space_constraint_cube'};$connected[$key]=[Drawing.Bitmap]::new("D:/D/ae2ts/src/main/resources/assets/ae2ts/textures/block/connected/$($name)_$mask.png")}
$texture=$connected[$key]
}
$dest=[Drawing.PointF[]]@($pts[0],$pts[1],$pts[3])
$g.DrawImage($texture,$dest)
if($shade -lt 200){$alpha=if($shade -lt 100){48}else{25};$brush=[Drawing.SolidBrush]::new([Drawing.Color]::FromArgb($alpha,0,0,0));$g.FillPolygon($brush,[Drawing.PointF[]]$pts);$brush.Dispose()}
}# Painter ordering by camera depth: far-to-near, then elevation.
$sorted=$cells.Values|Sort-Object @{Expression={if($view-eq 1){($_.X*1.3+$_.Z*.54)+$_.Y*.75}else{($_.X+$_.Z)+$_.Y*.75}}}
foreach($c in $sorted){$x=$c.X;$y=$c.Y;$z=$c.Z;if($y -ge 19){continue}
$script:materialIndex=Get-AltarMaterial $x $y $z
if($view -eq 2 -and $y-ge 19 -and ($x-gt 0 -or $z-gt 0)){continue}
if($c.Black){$t=48;$l=25;$r=35}else{$t=248;$l=184;$r=215};if(-not $cells.ContainsKey("$x,$($y+1),$z")){F @((P $x ($y+1) $z),(P ($x+1) ($y+1) $z),(P ($x+1) ($y+1) ($z+1)),(P $x ($y+1) ($z+1))) $t 'up'};if(-not $cells.ContainsKey("$x,$y,$($z+1)")){F @((P $x $y ($z+1)),(P ($x+1) $y ($z+1)),(P ($x+1) ($y+1) ($z+1)),(P $x ($y+1) ($z+1))) $l 'south'};if(-not $cells.ContainsKey("$($x+1),$y,$z")){F @((P ($x+1) $y $z),(P ($x+1) $y ($z+1)),(P ($x+1) ($y+1) ($z+1)),(P ($x+1) ($y+1) $z)) $r 'east'}}
# Continuous rigid cube surfaces using a shared orthonormal transform.
function Get-CorePoint($u,$v,$w){
$wx=($u-$v)/[Math]::Sqrt(2)
$wy=($u+$v+$w)/[Math]::Sqrt(3)+30
$wz=($u+$v-2*$w)/[Math]::Sqrt(6)
P $wx $wy $wz
}
$panels=[Collections.Generic.List[object]]::new()
foreach($axis in 0,1,2){foreach($sign in -1,1){for($i=0;$i -lt 17;$i++){for($j=0;$j -lt 17;$j++){
$verts=@()
foreach($corner in @(@(0,0),@(1,0),@(1,1),@(0,1))){$q=@(0.0,0.0,0.0);$q[$axis]=$sign*8.5;$q[($axis+1)%3]=$i-8.5+$corner[0];$q[($axis+2)%3]=$j-8.5+$corner[1];$verts+=,(Get-CorePoint $q[0] $q[1] $q[2])}
$center=@(0.0,0.0,0.0);$center[$axis]=$sign*8.5;$center[($axis+1)%3]=$i-8;$center[($axis+2)%3]=$j-8
$wx=($center[0]-$center[1])/[Math]::Sqrt(2);$wy=($center[0]+$center[1]+$center[2])/[Math]::Sqrt(3);$wz=($center[0]+$center[1]-2*$center[2])/[Math]::Sqrt(6)
$edge=$i -lt 1 -or $i -gt 15 -or $j -lt 1 -or $j -gt 15
$middle=[Math]::Abs($i-8)-le 1 -and [Math]::Abs($j-8)-le 1
$mat=if($edge -or $middle){0}elseif($axis-eq 0){1}else{2}
$panels.Add([pscustomobject]@{Points=$verts;Depth=$wx+$wz+$wy*.75;Material=$mat})
}}}}
foreach($panel in ($panels|Sort-Object Depth)){$pts=$panel.Points;$texture=$materials[$panel.Material]
if($panel.Material -eq 1 -or $panel.Material -eq 2){
$name=if($panel.Material -eq 1){'time_constraint_cube'}else{'space_constraint_cube'}
$key="smooth-$name"
if(-not $connected.ContainsKey($key)){$connected[$key]=[Drawing.Bitmap]::new("D:/D/ae2ts/src/main/resources/assets/ae2ts/textures/block/connected/$($name)_255.png")}
$texture=$connected[$key]
}
$g.DrawImage($texture,[Drawing.PointF[]]@($pts[0],$pts[1],$pts[3]))}
$font=[System.Drawing.Font]::new('Microsoft YaHei',27);$small=[System.Drawing.Font]::new('Microsoft YaHei',15);$g.DrawString('时空圣坛 · 平滑斜置核心',$font,[System.Drawing.Brushes]::Black,55,40);$g.DrawString('力场外壳 / 时间约束立方 / 空间约束立方',$small,[System.Drawing.Brushes]::DimGray,58,95);$g.DrawString('基座宽 49 格 · 台坛高 9 格 · 核心原始边长 17 格',$small,[System.Drawing.Brushes]::Black,58,1330);$g.DrawString('顶部采用整体旋转平面模型 · 内部核心方案保留 · 仅外观预览',$small,[System.Drawing.Brushes]::DimGray,58,1370);$bmp.Save($path);$pen.Dispose();$g.Dispose();$bmp.Dispose()
}
$entries=@()
foreach($cell in ($cells.Values | Sort-Object Y,X,Z)){
if($cell.Y -ge 19){continue}
$index=Get-AltarMaterial $cell.X $cell.Y $cell.Z
$entries+=@{x=$cell.X;y=$cell.Y;z=$cell.Z;block=('ae2ts:'+$materialNames[$index])}
}
# The renderable upper cube is an unrotated local 17-cube transformed as one rigid model.
for($x=-8;$x -le 8;$x++){for($y=-8;$y -le 8;$y++){for($z=-8;$z -le 8;$z++){
$material=if([Math]::Abs($x)-le 1 -and [Math]::Abs($y)-le 1 -and [Math]::Abs($z)-le 1){if($x-eq 0 -and $y-eq 0 -and $z-eq 0){'black_hole_nucleon'}else{'anti_entropy_core'}}elseif([Math]::Abs($x)-eq 8 -and [Math]::Abs($y)-eq 8 -or [Math]::Abs($x)-eq 8 -and [Math]::Abs($z)-eq 8 -or [Math]::Abs($y)-eq 8 -and [Math]::Abs($z)-eq 8){'field_shell'}else{if($x-ge 0){'time_constraint_cube'}else{'space_constraint_cube'}}
$core+=@(@{x=$x;y=$y;z=$z;block=('ae2ts:'+$material)})
}}}
$data=@{format=1;controller='undefined';base=$entries;core=@{size=17;center=@(0,30,0);cells=$core;transform=@{x=@(0.7071067811865476,-0.7071067811865476,0);y=@(0.5773502691896258,0.5773502691896258,0.5773502691896258);z=@(0.4082482904638631,0.4082482904638631,-0.8164965809277261)}}}
New-Item -ItemType Directory -Force 'src/main/resources/data/ae2ts/structure_design' | Out-Null
$data | ConvertTo-Json -Depth 12 | Set-Content 'src/main/resources/data/ae2ts/structure_design/spacetime_altar.json'
$data.base.Count
$data.core.cells.Count