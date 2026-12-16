$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
function Write-Data([string]$relative, $data) {
    $path = Join-Path $root "src/main/resources/$relative"
    New-Item -ItemType Directory -Path (Split-Path $path -Parent) -Force | Out-Null
    [IO.File]::WriteAllText($path, ($data | ConvertTo-Json -Depth 30) + "`n")
}
$rocks = [ordered]@{chert='stone';shale='deepslate_tiles';hornfels='polished_deepslate';obsidian='obsidian';quartzite='calcite';granite='granite';basalt='basalt_side';limestone='end_stone';sandstone='sandstone'}
$blocks = @($rocks.Keys) + @('hematite_ore','copper_vein')
foreach($name in $blocks) {
    $texture = if($rocks.Contains($name)) { $rocks[$name] } elseif($name -eq 'hematite_ore') { 'iron_ore' } else { 'copper_ore' }
    Write-Data "assets/primitive_survival/blockstates/$name.json" @{variants=@{''=@{model="primitive_survival:block/$name"}}}
    Write-Data "assets/primitive_survival/models/block/$name.json" @{parent='minecraft:block/cube_all';textures=@{all="primitive_survival:block/$name"}}
    Write-Data "assets/primitive_survival/items/$name.json" @{model=@{type='minecraft:model';model="primitive_survival:block/$name"}}
    $drop = if($name -eq 'hematite_ore') { 'primitive_survival:hematite' } elseif($name -eq 'copper_vein') { 'minecraft:raw_copper' } else { "primitive_survival:$name" }
    $entry = @{type='minecraft:item';name=$drop}
    if($name -eq 'obsidian'){$entry.name='primitive_survival:obsidian_pebble';$entry.modifier=@{type='minecraft:set_count';count=@{type='minecraft:uniform';min=1;max=3}}}
    $loot = @{type='minecraft:block';pools=@(@{rolls=1;entries=@($entry);condition=@{type='minecraft:survives_explosion'}})}
    Write-Data "data/primitive_survival/loot_table/blocks/$name.json" $loot
    if($name -eq 'obsidian'){Write-Data 'data/minecraft/loot_table/blocks/obsidian.json' $loot}
}
Write-Data 'data/minecraft/tags/block/mineable/pickaxe.json' @{replace=$false;values=@($blocks | ForEach-Object { "primitive_survival:$_" })}
Write-Data 'data/primitive_survival/tags/block/geology_stone.json' @{replace=$false;values=@($rocks.Keys | ForEach-Object { "primitive_survival:$_" })}
Write-Data 'data/primitive_survival/worldgen/feature/geology.json' @{type='primitive_survival:geology'}
Write-Data 'data/primitive_survival/worldgen/placed_feature/geology.json' @{feature='primitive_survival:geology';placement=@(@{type='minecraft:biome'})}
$veins = @(
    @{block='primitive_survival:hematite_ore';min_y=-40;max_y=80;attempts=4;length=144;radius=3;rarity=1},
    @{block='minecraft:copper_ore';min_y=-16;max_y=90;attempts=3;length=128;radius=3;rarity=1},
    @{block='minecraft:coal_ore';min_y=0;max_y=120;attempts=3;length=128;radius=3;rarity=1},
    @{block='minecraft:gold_ore';min_y=-54;max_y=24;attempts=2;length=80;radius=2;rarity=2},
    @{block='minecraft:redstone_ore';min_y=-54;max_y=0;attempts=2;length=80;radius=2;rarity=2;surface_rarity=0;max_blocks=8},
    @{block='minecraft:lapis_ore';min_y=-40;max_y=32;attempts=2;length=64;radius=2;rarity=2},
    @{block='minecraft:diamond_ore';min_y=-54;max_y=-24;attempts=1;length=48;radius=1;rarity=4},
    @{block='minecraft:emerald_ore';min_y=16;max_y=112;attempts=1;length=48;radius=1;rarity=4}
)
Write-Data 'data/primitive_survival/geology/default.json' @{veins=$veins}
foreach($name in @('stone_hammer','hematite')) {
    Write-Data "assets/primitive_survival/items/$name.json" @{model=@{type='minecraft:model';model="primitive_survival:item/$name"}}
    Write-Data "assets/primitive_survival/models/item/$name.json" @{parent='minecraft:item/handheld';textures=@{layer0="primitive_survival:item/$name"}}
}
Write-Data 'data/primitive_survival/hand_recipes/stone_hammer.json' @{category='tools';station='hand';materials=@(@{items=@('primitive_survival:granite_pebble','primitive_survival:quartzite_pebble','primitive_survival:stone_pebble','primitive_survival:basalt_pebble','primitive_survival:hornfels_pebble');count=1},@{tag='primitive_survival:medium_branch_materials';count=1},@{item='primitive_survival:rope';count=1});durability_by_material=@{'primitive_survival:stone_pebble'=5;'primitive_survival:granite_pebble'=192;'primitive_survival:quartzite_pebble'=224;'primitive_survival:basalt_pebble'=160;'primitive_survival:hornfels_pebble'=160};tools=@(@{knife=1});layouts=@(@(@{slot=1;ingredient=0;count=1},@{slot=4;ingredient=2;count=1},@{slot=7;ingredient=1;count=1}));result=@{item='primitive_survival:stone_hammer';count=1}}
Write-Data 'data/primitive_survival/tags/item/tools/pickaxe.json' @{replace=$false;values=@('minecraft:iron_pickaxe')}
Write-Host 'Geology models, loot, tags, recipe and vein configuration generated.'
