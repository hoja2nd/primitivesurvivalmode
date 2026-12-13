$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot -Parent
function Write-Data([string]$relative,$data){$path=Join-Path $root "src/main/resources/$relative";New-Item -ItemType Directory -Path (Split-Path $path -Parent) -Force|Out-Null;[IO.File]::WriteAllText($path,($data|ConvertTo-Json -Depth 30)+"`n")}
Write-Data 'data/primitive_survival/wildlife/default.json' @{
    deer=@{health=20;speed=.28;detect=10;trigger=0;chase=32;damage=0;nature='shy';meat=4;hide=2;bones=3;antlers=1}
    boar=@{health=26;speed=.25;detect=9;trigger=0;chase=32;damage=5;nature='retaliate';meat=5;hide=2;bones=3;antlers=0}
    bear=@{health=40;speed=.24;detect=12;trigger=3;chase=40;damage=8;nature='territorial';meat=7;hide=3;bones=5;antlers=0}
    wild_wolf=@{health=20;speed=.3;detect=16;trigger=16;chase=40;damage=5;nature='predator';meat=3;hide=1;bones=2;antlers=0}
}
Write-Data 'data/primitive_survival/worldgen/feature/tribal_camp.json' @{type='primitive_survival:tribal_camp'}
Write-Data 'data/primitive_survival/worldgen/placed_feature/tribal_camp.json' @{feature='primitive_survival:tribal_camp';placement=@(@{type='minecraft:rarity_filter';chance=64},@{type='minecraft:biome'})}
foreach($name in @('venison','cooked_venison','game_meat','cooked_game_meat','antler')){
    Write-Data "assets/primitive_survival/items/$name.json" @{model=@{type='minecraft:model';model="primitive_survival:item/$name"}}
    $texture=if($name -eq 'antler'){'bone'}elseif($name.StartsWith('cooked')){'cooked_beef'}else{'beef'}
    Write-Data "assets/primitive_survival/models/item/$name.json" @{parent='minecraft:item/generated';textures=@{layer0="minecraft:item/$texture"}}
}
foreach($kind in @('venison','game_meat')){Write-Data "data/primitive_survival/recipe/cook_$kind.json" @{type='minecraft:smelting';category='food';ingredient="primitive_survival:$kind";result=@{id="primitive_survival:cooked_$kind"};experience=.35;cookingtime=200}}
Write-Data 'data/primitive_survival/hand_recipes/stone_spear.json' @{category='tools';station='hand';materials=@(@{item='primitive_survival:chert_flake';count=2},@{item='primitive_survival:rope';count=1},@{item='primitive_survival:thick_branch';count=1});tools=@(@{});result=@{item='minecraft:stone_spear';count=1}}
$labels=@{
en_us=@{deer='Deer';boar='Wild Boar';bear='Brown Bear';wild_wolf='Wild Wolf';tribe_guard='Tribal Guard';tribe_hunter='Tribal Hunter';tribe_warrior='Tribal Warrior';carcass='Carcass';title='%s Carcass';need='Knife needed for meat and hide';ready='Knife ready';remaining='Expires in %s seconds';venison='Venison';cooked_venison='Cooked Venison';game_meat='Game Meat';cooked_game_meat='Cooked Game Meat';antler='Antler';parts=@('Meat','Hide','Bone','Horn')}
ko_kr=@{deer='사슴';boar='멧돼지';bear='불곰';wild_wolf='야생 늑대';tribe_guard='부족 경비병';tribe_hunter='부족 사냥꾼';tribe_warrior='부족 전사';carcass='사체';title='%s 사체';need='고기와 가죽에는 칼이 필요합니다';ready='칼 준비됨';remaining='%s초 후 소멸';venison='사슴고기';cooked_venison='구운 사슴고기';game_meat='야생 고기';cooked_game_meat='구운 야생 고기';antler='사슴뿔';parts=@('고기','가죽','뼈','뿔')}
}
foreach($lang in $labels.Keys){
    $path=Join-Path $root "src/main/resources/assets/primitive_survival/lang/$lang.json";$data=[IO.File]::ReadAllText($path)|ConvertFrom-Json -AsHashtable
    foreach($name in @('deer','boar','bear','wild_wolf','tribe_guard','tribe_hunter','tribe_warrior','carcass')){$data["entity.primitive_survival.$name"]=$labels[$lang][$name]}
    foreach($name in @('venison','cooked_venison','game_meat','cooked_game_meat','antler')){$data["item.primitive_survival.$name"]=$labels[$lang][$name]}
    $data['primitive.carcass.title']=$labels[$lang].title;$data['primitive.carcass.need_knife']=$labels[$lang].need;$data['primitive.carcass.knife_ready']=$labels[$lang].ready;$data['primitive.carcass.remaining']=$labels[$lang].remaining
    for($i=0;$i -lt 4;$i++){$data["primitive.carcass.part.$i"]=$labels[$lang].parts[$i]}
    [IO.File]::WriteAllText($path,($data|ConvertTo-Json -Depth 20)+"`n")
}
# These UV textures are authored from the cuboid model's exact face layout, not photographic skins.
Add-Type -AssemblyName System.Drawing
function Rect($image,[int]$x,[int]$y,[int]$w,[int]$h,[string]$hex){$color=[Drawing.ColorTranslator]::FromHtml($hex);for($py=$y;$py-lt [Math]::Min(64,$y+$h);$py++){for($px=$x;$px-lt [Math]::Min(64,$x+$w);$px++){$image.SetPixel($px,$py,$color)}}}
foreach($name in @('deer','boar','bear','wild_wolf','tribe_guard','tribe_hunter','tribe_warrior')){
    $bitmap=[Drawing.Bitmap]::new(64,64,[Drawing.Imaging.PixelFormat]::Format32bppArgb)
    try{
        if($name.StartsWith('tribe_')){
            Rect $bitmap 0 0 32 16 '#B3815B';Rect $bitmap 0 0 32 8 '#36251B';Rect $bitmap 8 8 8 2 '#36251B';Rect $bitmap 10 11 1 1 '#151515';Rect $bitmap 13 11 1 1 '#151515';Rect $bitmap 11 14 3 1 '#6D4234'
            $cloth=if($name -eq 'tribe_guard'){'#716344'}elseif($name-eq 'tribe_hunter'){'#596349'}else{'#7A4F3C'}
            Rect $bitmap 0 16 64 16 $cloth;Rect $bitmap 20 29 8 2 '#30251B';Rect $bitmap 44 25 4 7 '#B3815B';Rect $bitmap 4 29 4 3 '#30251B';Rect $bitmap 16 48 16 16 $cloth;Rect $bitmap 32 48 16 16 '#B3815B'
        }else{
            $color=if($name-eq 'deer'){'#936341'}elseif($name-eq 'boar'){'#5B4839'}elseif($name-eq 'bear'){'#624936'}else{'#77807D'}
            Rect $bitmap 0 0 64 64 $color
            Rect $bitmap 48 48 12 12 '#DDD2AC';Rect $bitmap 60 60 4 4 '#191817';Rect $bitmap 32 0 12 10 '#584333'
            if($name-eq 'deer'){for($n=0;$n-lt 12;$n++){Rect $bitmap (20+($n*7)%36) (22+($n*3)%15) 2 2 '#D5BE96'}}
            if($name-eq 'boar'){for($y=18;$y-lt 42;$y+=5){Rect $bitmap 0 $y 56 1 '#3D312A'}}
            if($name-eq 'wild_wolf'){Rect $bitmap 0 26 50 7 '#B2B5A9'}
        }
        $path=Join-Path $root "src/main/resources/assets/primitive_survival/textures/entity/$name.png";New-Item -ItemType Directory -Path (Split-Path $path -Parent) -Force|Out-Null;$bitmap.Save($path,[Drawing.Imaging.ImageFormat]::Png)
    }finally{$bitmap.Dispose()}
}
Write-Host 'Wildlife profiles, camps, carcass labels, food recipes and seven authored UV skins generated.'
