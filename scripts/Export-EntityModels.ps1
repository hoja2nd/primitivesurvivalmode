# Editable Blockbench Bedrock geometry matching the runtime cuboid dimensions and UV offsets.
$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot -Parent
$output=Join-Path $root 'art/models/entities';New-Item -ItemType Directory -Path $output -Force|Out-Null
function Cube($origin,$size,$uv){@{origin=$origin;size=$size;uv=$uv}}
foreach($species in @('deer','boar','bear','wild_wolf')){
    $deer=$species-eq 'deer';$bear=$species-eq 'bear';$boar=$species-eq 'boar'
    $legs=if($deer){12}elseif($bear){7}elseif($boar){5}else{8};$width=if($bear){12}elseif($boar){10}else{7};$height=if($bear){10}else{7};$length=if($bear){18}else{14}
    $headY=$legs+$height-1;$headZ=-$length/2
    $head=@((Cube @(-3,($headY-3),($headZ-6)) @(6,6,8) @(0,0)),(Cube @(-2,($headY-2),($headZ-8)) @(4,3,3) @(32,0)),(Cube @(-4,($headY+3),$headZ) @(2,3,2) @(32,48)),(Cube @(2,($headY+3),$headZ) @(2,3,2) @(32,48)))
    $head+=@((Cube @(-3.1,($headY+.5),($headZ-4)) @(1,1,1) @(60,60)),(Cube @(2.1,($headY+.5),($headZ-4)) @(1,1,1) @(60,60)))
    if($deer){foreach($x in @(-3,2)){$head+=@((Cube @($x,($headY+3),($headZ+1)) @(1,9,1) @(48,48)))};$head+=@((Cube @(-6,($headY+9),($headZ+1)) @(4,1,1) @(48,48)),(Cube @(2,($headY+9),($headZ+1)) @(4,1,1) @(48,48)),(Cube @(-6,($headY+9),($headZ+1)) @(1,3,1) @(48,48)),(Cube @(5,($headY+9),($headZ+1)) @(1,3,1) @(48,48)))}
    if($boar){foreach($x in @(-3,2)){$head+=@((Cube @($x,($headY-3),($headZ-8)) @(1,3,3) @(48,48)))}}
    $bones=@(@{name='body';pivot=@(0,($legs+$height/2),0);cubes=@((Cube @((-$width/2),$legs,(-$length/2)) @($width,$height,$length) @(0,16)))} ,@{name='head';pivot=@(0,$headY,$headZ);cubes=$head})
    for($i=0;$i-lt 4;$i++){$x=if($i%2-eq 0){-$width/2+1}else{$width/2-1};$z=if($i-lt 2){$length/2-2}else{-$length/2+2};$bones+=@(@{name=@('right_hind_leg','left_hind_leg','right_front_leg','left_front_leg')[$i];pivot=@($x,$legs,$z);cubes=@((Cube @(($x-1.5),0,($z-1.5)) @(3,$legs,3) @(0,48)))})}
    $tailLength=if($deer-or $bear-or $boar){3}else{7};$tailY=$legs+$height/2;$tailAngle=if($boar){-1}else{.3}
    $bones+=@(@{name='tail';pivot=@(0,$tailY,($length/2));rotation=@((-$tailAngle*180/[Math]::PI),0,0);cubes=@((Cube @(-1,($tailY-2),($length/2)) @(2,2,$tailLength) @(32,48)))})
    $geo=@{format_version='1.12.0';'minecraft:geometry'=@(@{description=@{identifier="geometry.primitive_survival.$species";texture_width=64;texture_height=64;visible_bounds_width=4;visible_bounds_height=4;visible_bounds_offset=@(0,1,0)};bones=$bones})}
    [IO.File]::WriteAllText((Join-Path $output "$species.geo.json"),($geo|ConvertTo-Json -Depth 40)+"`n")
    Copy-Item (Join-Path $root "src/main/resources/assets/primitive_survival/textures/entity/$species.png") $output
}
foreach($role in @('tribe_guard','tribe_hunter','tribe_warrior')){
    # Vanilla humanoid proportions, with the same 64x64 skin UVs used by TribeRenderer.
    $bones=@(
        @{name='head';pivot=@(0,24,0);cubes=@((Cube @(-4,24,-4) @(8,8,8) @(0,0)))},
        @{name='body';pivot=@(0,24,0);cubes=@((Cube @(-4,12,-2) @(8,12,4) @(16,16)))},
        @{name='right_arm';pivot=@(-5,22,0);cubes=@((Cube @(-8,12,-2) @(4,12,4) @(40,16)))},
        @{name='left_arm';pivot=@(5,22,0);cubes=@((Cube @(4,12,-2) @(4,12,4) @(32,48)))},
        @{name='right_leg';pivot=@(-1.9,12,0);cubes=@((Cube @(-3.9,0,-2) @(4,12,4) @(0,16)))},
        @{name='left_leg';pivot=@(1.9,12,0);cubes=@((Cube @(-.1,0,-2) @(4,12,4) @(16,48)))}
    )
    $geo=@{format_version='1.12.0';'minecraft:geometry'=@(@{description=@{identifier="geometry.primitive_survival.$role";texture_width=64;texture_height=64;visible_bounds_width=2;visible_bounds_height=3;visible_bounds_offset=@(0,1.5,0)};bones=$bones})}
    [IO.File]::WriteAllText((Join-Path $output "$role.geo.json"),($geo|ConvertTo-Json -Depth 40)+"`n")
    Copy-Item (Join-Path $root "src/main/resources/assets/primitive_survival/textures/entity/$role.png") $output
}
Write-Host 'Exported seven editable Blockbench reference geometries and their original native-density UV atlases.'
