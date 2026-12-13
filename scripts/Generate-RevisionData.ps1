$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot -Parent
function W([string]$relative,$data){$path=Join-Path $root "src/main/resources/$relative";New-Item -ItemType Directory -Path (Split-Path $path -Parent) -Force|Out-Null;[IO.File]::WriteAllText($path,($data|ConvertTo-Json -Depth 40)+"`n")}
function M([string]$item,[int]$count=1){@{item=$item;count=$count}}
function Write-RevisionRecipe([string]$name,$materials,$tools,[string]$out,[int]$count=1,[string]$station='hand',[int]$duration=200){W "data/primitive_survival/hand_recipes/$name.json" @{category=if($station-eq 'hand'){'materials'}else{'technology'};station=$station;materials=@($materials);tools=@($tools);duration=$duration;result=@{item=$out;count=$count}}}
Write-RevisionRecipe 'wooden_spear' @((M 'primitive_survival:thick_branch')) @(@{axe=1}) 'minecraft:wooden_spear'
Write-RevisionRecipe 'stone_spear' @((M 'primitive_survival:chert_flake' 2),(M 'primitive_survival:rope'),(M 'primitive_survival:thick_branch')) @(@{}) 'minecraft:stone_spear'
Write-RevisionRecipe 'clay_bowl' @((M 'minecraft:clay_ball' 3)) @(@{}) 'primitive_survival:clay_bowl'
Write-RevisionRecipe 'torch' @((M 'primitive_survival:branch'),(M 'primitive_survival:rope'),(M 'primitive_survival:resin'),(M 'primitive_survival:ember')) @(@{}) 'primitive_survival:torch'
Write-RevisionRecipe 'pine_planks' @((M 'primitive_survival:pine_log')) @(@{axe=1;hammer=1},@{wedge=1;hammer=1}) 'primitive_survival:pine_planks' 4
Write-RevisionRecipe 'refine_iron_pieces' @((M 'primitive_survival:iron_piece' 4)) @(@{hammer=2}) 'minecraft:iron_ingot' 1 'forge' 300
foreach($name in @('iron_sand','hematite')){W "data/primitive_survival/recipe/${name}_smelting.json" @{type='minecraft:smelting';ingredient="primitive_survival:$name";result=@{id='primitive_survival:iron_piece';count=1};experience=.7;cookingtime=200}}
W 'data/primitive_survival/recipe/fire_hardened_spear.json' @{type='minecraft:smelting';ingredient='minecraft:wooden_spear';result=@{id='primitive_survival:fire_hardened_spear';count=1};experience=.1;cookingtime=200}
foreach($name in @('resin','clay_bowl','iron_piece','fire_hardened_spear','torch')){
    W "assets/primitive_survival/items/$name.json" @{model=@{type='minecraft:model';model="primitive_survival:item/$name"}}
    $texture=switch($name){resin{'resin_clump'}clay_bowl{'bowl'}iron_piece{'iron_nugget'}fire_hardened_spear{'wooden_spear'}torch{'torch'}}
    W "assets/primitive_survival/models/item/$name.json" @{parent='minecraft:item/generated';textures=@{layer0="minecraft:item/$texture"}}
}
# Preserve remaining life when a placed torch is recovered.
foreach($name in @('torch','wall_torch')){
    W "data/primitive_survival/loot_table/blocks/$name.json" @{type='minecraft:block';pools=@(@{rolls=1;entries=@(@{type='minecraft:item';name='primitive_survival:torch';modifier=@{type='minecraft:copy_components';source='block_entity';include=@('primitive_survival:torch_deadline')}})})}
}
W 'assets/primitive_survival/models/block/torch.json' @{parent='minecraft:block/torch';textures=@{torch='minecraft:block/torch'}}
W 'assets/primitive_survival/models/block/wall_torch.json' @{parent='minecraft:block/template_torch_wall';textures=@{torch='minecraft:block/torch'}}
W 'assets/primitive_survival/blockstates/torch.json' @{variants=@{''=@{model='primitive_survival:block/torch'}}}
W 'assets/primitive_survival/blockstates/wall_torch.json' @{variants=@{'facing=north'=@{model='primitive_survival:block/wall_torch';y=270};'facing=south'=@{model='primitive_survival:block/wall_torch';y=90};'facing=east'=@{model='primitive_survival:block/wall_torch'};'facing=west'=@{model='primitive_survival:block/wall_torch';y=180}}}
foreach($name in @('pine_log','pine_planks','pine_leaves','pine_sapling')){
    W "assets/primitive_survival/items/$name.json" @{model=@{type='minecraft:model';model="primitive_survival:block/$name"}}
    $texture=$name.Replace('pine','spruce')
    if($name -eq 'pine_log'){
        W "assets/primitive_survival/models/block/$name.json" @{parent='minecraft:block/cube_column';textures=@{end='minecraft:block/spruce_log_top';side='minecraft:block/spruce_log'}}
        W "assets/primitive_survival/blockstates/$name.json" @{variants=@{'axis=y'=@{model="primitive_survival:block/$name"};'axis=x'=@{model="primitive_survival:block/$name";x=90;y=90};'axis=z'=@{model="primitive_survival:block/$name";x=90}}}
    }elseif($name -eq 'pine_sapling'){
        W "assets/primitive_survival/models/block/$name.json" @{parent='minecraft:block/cross';textures=@{cross="minecraft:block/$texture"}}
        W "assets/primitive_survival/blockstates/$name.json" @{variants=@{''=@{model="primitive_survival:block/$name"}}}
    }else{
        W "assets/primitive_survival/models/block/$name.json" @{parent=if($name-eq 'pine_leaves'){'minecraft:block/leaves'}else{'minecraft:block/cube_all'};textures=@{all="minecraft:block/$texture"}}
        W "assets/primitive_survival/blockstates/$name.json" @{variants=@{''=@{model="primitive_survival:block/$name"}}}
    }
    # Pine leaves have a curated vanilla-compatible shear/silk/fortune table. Preserve that source.
    if($name-ne 'pine_leaves'){W "data/primitive_survival/loot_table/blocks/$name.json" @{type='minecraft:block';pools=@(@{rolls=1;entries=@(@{type='minecraft:item';name="primitive_survival:$name"});condition=@{type='minecraft:survives_explosion'}})}}
}
W 'assets/primitive_survival/models/block/hardened_resin.json' @{textures=@{particle='minecraft:block/resin_clump';resin='minecraft:block/resin_clump'};elements=@(@{from=@(5,4,14);to=@(11,11,16);faces=@{north=@{texture='#resin';uv=@(0,0,6,7)};south=@{texture='#resin';uv=@(0,0,6,7)};east=@{texture='#resin';uv=@(0,0,2,7)};west=@{texture='#resin';uv=@(0,0,2,7)};up=@{texture='#resin';uv=@(0,0,6,2)};down=@{texture='#resin';uv=@(0,0,6,2)}}})}
W 'assets/primitive_survival/blockstates/hardened_resin.json' @{variants=@{'facing=north'=@{model='primitive_survival:block/hardened_resin'};'facing=south'=@{model='primitive_survival:block/hardened_resin';y=180};'facing=east'=@{model='primitive_survival:block/hardened_resin';y=90};'facing=west'=@{model='primitive_survival:block/hardened_resin';y=270}}}
W 'data/primitive_survival/loot_table/blocks/hardened_resin.json' @{type='minecraft:block';pools=@(@{rolls=1;entries=@(@{type='minecraft:item';name='primitive_survival:resin'})})}
W 'data/primitive_survival/worldgen/feature/pine_tree.json' @{type='primitive_survival:pine_tree'}
W 'data/primitive_survival/worldgen/placed_feature/pine_tree.json' @{feature='primitive_survival:pine_tree';placement=@(@{type='minecraft:rarity_filter';chance=3},@{type='minecraft:in_square'},@{type='minecraft:heightmap';heightmap='WORLD_SURFACE_WG'},@{type='minecraft:biome'})}
W 'data/minecraft/tags/block/logs.json' @{replace=$false;values=@('primitive_survival:pine_log')}
W 'data/minecraft/tags/block/leaves.json' @{replace=$false;values=@('primitive_survival:pine_leaves')}
W 'data/minecraft/tags/block/mineable/axe.json' @{replace=$false;values=@('primitive_survival:pine_log','primitive_survival:pine_planks')}
W 'data/minecraft/tags/item/logs.json' @{replace=$false;values=@('primitive_survival:pine_log')}
W 'data/minecraft/tags/item/planks.json' @{replace=$false;values=@('primitive_survival:pine_planks')}
$labels=@{
en_us=@{resin='Hardened Resin';clay_bowl='Unfired Clay Bowl';iron_piece='Iron Piece';fire_hardened_spear='Fire-hardened Wooden Spear';torch='Primitive Torch';pine_log='Pine Log';pine_planks='Pine Planks';pine_leaves='Pine Leaves';pine_sapling='Pine Sapling';hardened_resin='Hardened Resin';craftable='Craftable only';short='Craftable';coated='%s (Resin coated)';status='Match the fixed recipe layout.';categories=@('All','Materials','Tools','Building','Technology','Resin coating','Smelting')}
ko_kr=@{resin='굳은 송진';clay_bowl='굽지 않은 점토그릇';iron_piece='철조각';fire_hardened_spear='끝을 태운 나무 창';torch='원시 횃불';pine_log='소나무 통나무';pine_planks='소나무 판자';pine_leaves='소나무 잎';pine_sapling='소나무 묘목';hardened_resin='굳은 송진';craftable='제작 가능만';short='가능만';coated='%s (송진 코팅)';status='제작법의 정해진 위치에 놓으세요.';categories=@('전체','재료','도구','건축','기술','송진 코팅','화로')}
}
foreach($lang in $labels.Keys){$path=Join-Path $root "src/main/resources/assets/primitive_survival/lang/$lang.json";$data=[IO.File]::ReadAllText($path)|ConvertFrom-Json -AsHashtable
    foreach($name in @('resin','clay_bowl','iron_piece','fire_hardened_spear','torch')){$data["item.primitive_survival.$name"]=$labels[$lang][$name]}
    foreach($name in @('pine_log','pine_planks','pine_leaves','pine_sapling','hardened_resin')){$data["block.primitive_survival.$name"]=$labels[$lang][$name]}
    $data['primitive.craftable_only']=$labels[$lang].craftable;$data['primitive.craftable_short']=$labels[$lang].short;$data['primitive.coated_name']=$labels[$lang].coated;$data['primitive.status.wrong_layout']=$labels[$lang].status
    $keys=@('all','materials','tools','building','technology','coating','smelting');for($i=0;$i-lt 7;$i++){$data["primitive.category.$($keys[$i])"]=$labels[$lang].categories[$i]}
    [IO.File]::WriteAllText($path,($data|ConvertTo-Json -Depth 20)+"`n")
}
Write-Host 'Pine/resin, real-time torch, clay bowl, spear and iron-piece data generated.'

