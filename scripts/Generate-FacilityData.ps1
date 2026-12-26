$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot -Parent
function Write-Data([string]$relative,$data) {
    $path=Join-Path $root "src/main/resources/$relative"
    New-Item -ItemType Directory -Path (Split-Path $path -Parent) -Force | Out-Null
    [IO.File]::WriteAllText($path,($data | ConvertTo-Json -Depth 40)+"`n")
}
function Recipe([string]$id,[string]$station,$materials,$tools,[string]$output,[int]$count=1,[int]$duration=200) {
    Write-Data "data/primitive_survival/hand_recipes/$id.json" @{category='technology';station=$station;materials=@($materials);tools=@($tools);duration=$duration;result=@{item=$output;count=$count}}
}
function M([string]$item,[int]$count) { return @{item=$item;count=$count} }
function T([string]$tag,[int]$count) { return @{tag=$tag;count=$count} }
$stone=@('minecraft:cobblestone')+@('chert','shale','hornfels','obsidian','quartzite','granite','basalt','limestone','sandstone' | ForEach-Object {"primitive_survival:$_"})
Write-Data 'data/primitive_survival/tags/item/stone_materials.json' @{replace=$false;values=$stone}
Write-Data 'data/primitive_survival/tags/item/tools/bellows.json' @{replace=$false;values=@('primitive_survival:bellows')}
$knifePath=Join-Path $root 'src/main/resources/data/primitive_survival/tags/item/tools/knife.json'
$knife=[IO.File]::ReadAllText($knifePath)|ConvertFrom-Json -AsHashtable
if('primitive_survival:iron_knife' -notin $knife.values) {$knife.values+=@('primitive_survival:iron_knife')}
Write-Data 'data/primitive_survival/tags/item/tools/knife.json' $knife
Recipe 'charcoal_kiln' 'hand' @((M 'minecraft:clay_ball' 12),(T 'primitive_survival:stone_materials' 8)) @(@{}) 'primitive_survival:charcoal_kiln'
Recipe 'bloomery' 'hand' @((M 'minecraft:brick' 12),(M 'minecraft:clay_ball' 8),(T 'primitive_survival:stone_materials' 4)) @(@{hammer=1}) 'primitive_survival:bloomery'
Recipe 'forge' 'hand' @((T 'primitive_survival:stone_materials' 12),(M 'minecraft:brick' 4)) @(@{hammer=1}) 'primitive_survival:forge'
Recipe 'bellows' 'hand' @((M 'minecraft:leather' 4),(T 'minecraft:planks' 4),(M 'primitive_survival:rope' 2)) @(@{knife=1}) 'primitive_survival:bellows'
Recipe 'clay_pot' 'hand' @((M 'minecraft:clay_ball' 4)) @(@{}) 'primitive_survival:clay_pot'
Recipe 'fired_pot' 'charcoal_kiln' @((M 'primitive_survival:clay_pot' 1)) @(@{}) 'primitive_survival:fired_pot' 1 200
Recipe 'kiln_logs' 'charcoal_kiln' @((T 'minecraft:logs' 1)) @(@{}) 'minecraft:charcoal' 2 400
Recipe 'kiln_medium_branches' 'charcoal_kiln' @((T 'primitive_survival:medium_branch_materials' 1)) @(@{}) 'minecraft:charcoal' 1 200
Recipe 'kiln_large_branches' 'charcoal_kiln' @((M 'primitive_survival:thick_branch' 1)) @(@{}) 'minecraft:charcoal' 2 200
Recipe 'iron_sand_bloom' 'bloomery' @((M 'primitive_survival:iron_sand' 4),(M 'minecraft:charcoal' 2)) @(@{bellows=1}) 'primitive_survival:iron_bloom' 1 600
Recipe 'hematite_bloom' 'bloomery' @((M 'primitive_survival:hematite' 4),(M 'minecraft:charcoal' 2)) @(@{bellows=1}) 'primitive_survival:iron_bloom' 1 600
Recipe 'refine_bloom' 'large_hearth' @((M 'primitive_survival:iron_bloom' 1)) @(@{hammer=2}) 'minecraft:iron_ingot' 1 300
Recipe 'iron_hammer' 'forge' @((M 'minecraft:iron_ingot' 2),(T 'primitive_survival:medium_branch_materials' 1),(M 'primitive_survival:rope' 1)) @(@{hammer=2}) 'primitive_survival:iron_hammer' 1 200
Recipe 'iron_knife' 'forge' @((M 'minecraft:iron_ingot' 1),(T 'primitive_survival:medium_branch_materials' 1),(M 'primitive_survival:rope' 1)) @(@{hammer=2}) 'primitive_survival:iron_knife' 1 200
Recipe 'forged_iron_axe' 'forge' @((M 'minecraft:iron_ingot' 3),(T 'primitive_survival:medium_branch_materials' 2)) @(@{hammer=2}) 'minecraft:iron_axe' 1 300
Recipe 'forged_iron_pickaxe' 'forge' @((M 'minecraft:iron_ingot' 3),(T 'primitive_survival:medium_branch_materials' 2)) @(@{hammer=2}) 'minecraft:iron_pickaxe' 1 300
foreach($station in @('charcoal_kiln','bloomery','forge')) {
    $texture=if($station -eq 'charcoal_kiln') {'bricks'} elseif($station -eq 'bloomery') {'mud_bricks'} else {'cobblestone'}
    $model=@{parent='minecraft:block/cube_all';textures=@{all="minecraft:block/$texture"}}
    Write-Data "assets/primitive_survival/models/block/$station.json" $model
    Write-Data "assets/primitive_survival/models/block/${station}_lit.json" @{parent="primitive_survival:block/$station";textures=@{all='minecraft:block/furnace_front_on'}}
    Write-Data "assets/primitive_survival/blockstates/$station.json" @{variants=@{'lit=false'=@{model="primitive_survival:block/$station"};'lit=true'=@{model="primitive_survival:block/${station}_lit"}}}
    Write-Data "assets/primitive_survival/items/$station.json" @{model=@{type='minecraft:model';model="primitive_survival:block/$station"}}
    Write-Data "data/primitive_survival/loot_table/blocks/$station.json" @{type='minecraft:block';pools=@(@{rolls=1;entries=@(@{type='minecraft:item';name="primitive_survival:$station"});condition=@{type='minecraft:survives_explosion'}})}
}
foreach($name in @('bellows','clay_pot','fired_pot','iron_bloom','iron_knife')) {
    Write-Data "assets/primitive_survival/items/$name.json" @{model=@{type='minecraft:model';model="primitive_survival:item/$name"}}
    $texture=switch($name) {bellows {'bundle'} clay_pot {'brick'} fired_pot {'flower_pot'} iron_bloom {'raw_iron'} iron_knife {'iron_sword'}}
    Write-Data "assets/primitive_survival/models/item/$name.json" @{parent='minecraft:item/generated';textures=@{layer0="minecraft:item/$texture"}}
}
$labels=@{
en_us=@{charcoal_kiln='Charcoal Kiln';bloomery='Bloomery';forge='Forge';bellows='Bellows';clay_pot='Unfired Clay Pot';fired_pot='Fired Pot';iron_bloom='Iron Bloom';iron_knife='Iron Knife';heat_tool='Ember / fuel / working tool';bellows_function='Bellows'}
ko_kr=@{charcoal_kiln='목탄 가마';bloomery='원시 제련로';forge='단조 화덕';bellows='풀무';clay_pot='굽지 않은 토기';fired_pot='구운 토기';iron_bloom='괴련철';iron_knife='철칼';heat_tool='불씨 / 연료 / 작업 도구';bellows_function='풀무'}
}
foreach($lang in $labels.Keys) {
    $path=Join-Path $root "src/main/resources/assets/primitive_survival/lang/$lang.json"
    $data=[IO.File]::ReadAllText($path)|ConvertFrom-Json -AsHashtable
    foreach($name in @('charcoal_kiln','bloomery','forge')) {$data["block.primitive_survival.$name"]=$labels[$lang][$name]}
    foreach($name in @('bellows','clay_pot','fired_pot','iron_bloom','iron_knife')) {$data["item.primitive_survival.$name"]=$labels[$lang][$name]}
    $data['primitive.facility.heat_tool']=$labels[$lang].heat_tool
    $data['primitive.function.bellows']=$labels[$lang].bellows_function
    $data['tag.item.primitive_survival.tools.bellows']=$labels[$lang].bellows
    $data['tag.item.primitive_survival.tools.pickaxe']=if($lang -eq 'ko_kr') {'곡괭이'} else {'Pickaxes'}
    $data['tag.item.primitive_survival.stone_materials']=if($lang -eq 'ko_kr') {'석재'} else {'Stone materials'}
    [IO.File]::WriteAllText($path,($data|ConvertTo-Json -Depth 20)+"`n")
}
Write-Host 'Facility recipes, working tool tags, models, loot and translations generated.'
