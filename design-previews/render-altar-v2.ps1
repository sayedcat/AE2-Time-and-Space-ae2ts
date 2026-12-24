Add-Type -AssemblyName System.Drawing
$cells=@{}
function Put($x,$y,$z,$black){$cells["$x,$y,$z"]=[pscustomobject]@{X=[int]$x;Y=[int]$y;Z=[int]$z;Black=$black}}
# Three thick octagonal terraces, with black foundation courses and perimeter bands.
for($y=0;$y -lt 9;$y++){$tier=[int][Math]::Floor($y/3);$r=@(24,19,14)[$tier];$cut=@(34,27,20)[$tier];for($x=-$r;$x -le $r;$x++){for($z=-$r;$z -le $r;$z++){if([Math]::Abs($x)+[Math]::Abs($z)-gt $cut){continue};$edge=[Math]::Abs($x)-eq $r -or [Math]::Abs($z)-eq $r -or [Math]::Abs($x)+[Math]::Abs($z)-eq $cut;Put $x $y $z (($y%3-eq 0)-or $edge)}}}
# Broad processional stairs on four axes.
for($d=15;$d -le 24;$d++){$top=[int][Math]::Floor((24-$d)*.6)+2;for($q=-3;$q -le 3;$q++){for($y=0;$y -le $top;$y++){Put $d $y $q ($q-eq -3 -or $q-eq 3);Put (-$d) $y $q ($q-eq -3 -or $q-eq 3);Put $q $y $d ($q-eq -3 -or $q-eq 3);Put $q $y (-$d) ($q-eq -3 -or $q-eq 3)}}}
# Raised central receiving dais.
for($y=9;$y -le 10;$y++){for($x=-6;$x -le 6;$x++){for($z=-6;$z -le 6;$z++){if([Math]::Abs($x)+[Math]::Abs($z)-le 9){Put $x $y $z ($y-eq 9 -or [Math]::Abs($x)+[Math]::Abs($z)-ge 8)}}}}
# Four monumental buttresses, inclining toward the suspended core.
foreach($sx in @(-1,1)){foreach($sz in @(-1,1)){for($y=9;$y -le 17;$y++){$r=12-[int][Math]::Floor(($y-9)/2);for($a=-1;$a -le 1;$a++){for($b=-1;$b -le 1;$b++){Put ($sx*$r+$a) $y ($sz*$r+$b) ($a-eq -1 -or $a-eq 1 -or $b-eq -1 -or $b-eq 1 -or $y-eq 17)}}}}}
# Orthogonal basis: a cube body diagonal points vertically. 17-block source cube.
for($x=-14;$x -le 14;$x++){for($z=-14;$z -le 14;$z++){for($dy=-15;$dy -le 15;$dy++){$u=$x/[Math]::Sqrt(2)+$z/[Math]::Sqrt(6)+$dy/[Math]::Sqrt(3);$v=-$x/[Math]::Sqrt(2)+$z/[Math]::Sqrt(6)+$dy/[Math]::Sqrt(3);$w=-2*$z/[Math]::Sqrt(6)+$dy/[Math]::Sqrt(3);$abs=@([Math]::Abs($u),[Math]::Abs($v),[Math]::Abs($w));if(($abs|Measure-Object -Maximum).Maximum-gt 8.5){continue};$edgeCount=@($abs|Where-Object {$_ -gt 6.9}).Count;$faceCenter=($abs|Where-Object {$_ -lt 2.2}).Count-ge 2;$cross=($abs|Where-Object {$_ -lt .65}).Count-ge 1;Put $x ($dy+30) $z ($edgeCount-ge 2 -or $faceCenter -or $cross)}}}
function Render($path,$view){
$bmp=[System.Drawing.Bitmap]::new(1500,1450);$g=[System.Drawing.Graphics]::FromImage($bmp);$g.SmoothingMode=[System.Drawing.Drawing2D.SmoothingMode]::AntiAlias;$g.Clear([System.Drawing.Color]::FromArgb(238,238,238));$pen=[System.Drawing.Pen]::new([System.Drawing.Color]::FromArgb(90,90,90),.38)
function P($x,$y,$z){if($view-eq 1){$xx=$x*.92-$z*.38;$zz=$x*.38+$z*.92}else{$xx=$x;$zz=$z};[System.Drawing.PointF]::new([single](750+($xx-$zz)*14),[single](1075+($xx+$zz)*6.2-$y*19))}
function F($pts,$c){$b=[System.Drawing.SolidBrush]::new([System.Drawing.Color]::FromArgb($c,$c,$c));$g.FillPolygon($b,[System.Drawing.PointF[]]$pts);$g.DrawPolygon($pen,[System.Drawing.PointF[]]$pts);$b.Dispose()}
# Painter ordering by camera depth: far-to-near, then elevation.
$sorted=$cells.Values|Sort-Object @{Expression={if($view-eq 1){($_.X*1.3+$_.Z*.54)+$_.Y*.75}else{($_.X+$_.Z)+$_.Y*.75}}}
foreach($c in $sorted){$x=$c.X;$y=$c.Y;$z=$c.Z;if($c.Black){$t=48;$l=25;$r=35}else{$t=248;$l=184;$r=215};if(-not $cells.ContainsKey("$x,$($y+1),$z")){F @((P $x ($y+1) $z),(P ($x+1) ($y+1) $z),(P ($x+1) ($y+1) ($z+1)),(P $x ($y+1) ($z+1))) $t};if(-not $cells.ContainsKey("$x,$y,$($z+1)")){F @((P $x $y ($z+1)),(P ($x+1) $y ($z+1)),(P ($x+1) ($y+1) ($z+1)),(P $x ($y+1) ($z+1))) $l};if(-not $cells.ContainsKey("$($x+1),$y,$z")){F @((P ($x+1) $y $z),(P ($x+1) $y ($z+1)),(P ($x+1) ($y+1) ($z+1)),(P ($x+1) ($y+1) $z)) $r}}
$font=[System.Drawing.Font]::new('Microsoft YaHei',27);$small=[System.Drawing.Font]::new('Microsoft YaHei',15);$g.DrawString('时空圣坛 · 黑白结构预览 V2',$font,[System.Drawing.Brushes]::Black,55,40);$g.DrawString('三级八角台坛 / 四向阶梯 / 四座内倾承托柱 / 悬浮斜方体',$small,[System.Drawing.Brushes]::DimGray,58,95);$g.DrawString('基座宽 49 格 · 台坛高 9 格 · 核心原始边长 17 格',$small,[System.Drawing.Brushes]::Black,58,1330);$g.DrawString('黑白仅区分结构 · 逐格方块造型 · 尚未写入游戏',$small,[System.Drawing.Brushes]::DimGray,58,1370);$bmp.Save($path);$pen.Dispose();$g.Dispose();$bmp.Dispose()
}
Render 'D:/D/ae2ts/design-previews/altar-v2.png' 0
Render 'D:/D/ae2ts/design-previews/altar-v2-angle.png' 1
