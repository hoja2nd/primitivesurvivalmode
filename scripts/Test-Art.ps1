# Exact dimensions, every palette/pixel, alpha, manifests, coverage, resin UVs and tile edges.
& "$PSScriptRoot/PixelArt.ps1" -Arguments @('--check')

foreach($candidate in @($env:PRIMITIVE_PYTHON,(Join-Path $env:USERPROFILE '.cache/codex-runtimes/codex-primary-runtime/dependencies/python/python.exe'),'python')){
    if(-not $candidate){continue}
    $python=Get-Command $candidate -ErrorAction SilentlyContinue
    if(-not $python){continue}
    & $python.Source -X utf8 "$PSScriptRoot/pixel_art/netherite.py" --check
    if($LASTEXITCODE -ne 0){throw 'Netherite equipment pixels differ from the authored grid.'}
    & $python.Source -X utf8 "$PSScriptRoot/pixel_art/greaves.py" --check
    if($LASTEXITCODE -ne 0){throw 'Greaves equipment pixels differ from the authored grid.'}
    & $python.Source -X utf8 "$PSScriptRoot/pixel_art/gold_bracelet.py" --check
    if($LASTEXITCODE -ne 0){throw 'Bracelet slot or equipment pixels differ from the authored grid.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-MolarArt2812.py" --check
    if($LASTEXITCODE -ne 0){throw 'Bound molar native UI pixels differ from coordinate art.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-FishingFloatTexture.py" --check
    if($LASTEXITCODE -ne 0){throw 'Fishing float differs from the native bobber recolor.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-GemArt2814.py" --check
    if($LASTEXITCODE -ne 0){throw 'Native gem margins, opal colours or preserved silhouettes failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-Opal2836.py" --check
    if($LASTEXITCODE -ne 0){throw 'User opal ore palette or native pixel reproducibility failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-RedSandstone.py" --check
    if($LASTEXITCODE -ne 0){throw 'Red sandstone exact inherited pixels or color-only mapping failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-RopeBridle276.py" --check
    if($LASTEXITCODE -ne 0){throw 'Rope bridle native pixels or color-only substitution failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-Torch276.py" --check
    if($LASTEXITCODE -ne 0){throw "Torch fade stages or preserved historical pixels failed."}
    & $python.Source -X utf8 "$PSScriptRoot/Build-MapMarkers276.py" --check
    if($LASTEXITCODE -ne 0){throw 'Map marker integer pixels or white outlines failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-MapCheck277.py" --check
    if($LASTEXITCODE -ne 0){throw 'Green map check integer pixels or white outline failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-BlackSandResources.py" --check
    if($LASTEXITCODE -ne 0){throw 'Black sand or hematite powder color-only resources failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Check-YewDetail273.py" --check
    if($LASTEXITCODE -ne 0){throw 'Yew bark detail or branch shape preservation failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-WoodCaps2867.py" --check
    if($LASTEXITCODE -ne 0){throw 'Wood grain borders, texture sources or stripped log model links failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-GameMeatGrip273.py" --check
    if($LASTEXITCODE -ne 0){throw 'Wild meat held point-reflection validation failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-Seafood273Resources.py" --check
    if($LASTEXITCODE -ne 0){throw 'Seafood or native campfire resources failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Generate-Wildlife.py" --check
    if($LASTEXITCODE -ne 0){throw 'Wildlife direct UV art validation failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/pixel_art/trophy_furs.py" --check
    if($LASTEXITCODE -ne 0){throw 'Trophy furs or rare wildlife coat pixels differ.'}
    $eyeManifest = @()
    if(Test-Path -LiteralPath "$PSScriptRoot/../art/pixels/wildlife-0.13.2/manifest.json"){$eyeManifest=@('--eye-manifest',"$PSScriptRoot/../art/pixels/wildlife-0.13.2/manifest.json")}
    if(Test-Path -LiteralPath "$PSScriptRoot/../art/pixels/bear-0.13.4/manifest.json"){$eyeManifest=@('--eye-manifest',"$PSScriptRoot/../art/pixels/bear-0.13.4/manifest.json")}
    & $python.Source -X utf8 "$PSScriptRoot/Verify-WildlifeSurfaces.py" "$PSScriptRoot/../art/pixels/wildlife-0.13.1/wildlife-faces.json" --baseline "$PSScriptRoot/../art/archive/wildlife-0.13.0/baked-faces.json" --mouflon-horns "$PSScriptRoot/../art/pixels/mouflon-0.28.82/horn-faces.json" --check --eyes --contract @eyeManifest
    if($LASTEXITCODE -ne 0){throw 'Wildlife eye visibility or shape preservation failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Verify-WildlifeSurfaces.py" "$PSScriptRoot/../art/pixels/wildlife-0.13.1/wildlife-animated-faces.json" --check --contract
    if($LASTEXITCODE -ne 0){throw 'Wildlife animated surface overlap validation failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Generate-WolfArt.py" --check
    if($LASTEXITCODE -ne 0){throw 'Wolf eye-only coat preservation validation failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-WolfEyes.py" --check
    if($LASTEXITCODE -ne 0){throw 'Wolf emissive iris mask validation failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-EquipmentVisualResources.py" --check
    if($LASTEXITCODE -ne 0){throw 'Exact slot outlines or nailed shield model verification failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-PlateArmorResources.py" --check
    if($LASTEXITCODE -ne 0){throw 'Metal processing, native armor data or authored equipment atlas verification failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-ArmorShapeResources.py" --check
    if($LASTEXITCODE -ne 0){throw 'User armor shape or transparent cutout preservation failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-AppearanceArt.py" --check
    if($LASTEXITCODE -ne 0){throw 'Character appearance preset or pixel layer verification failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-MeteoricIronResources.py" --check
    if($LASTEXITCODE -ne 0){throw 'Meteoric iron direct art or recipe data verification failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-MetalWeaponsResources.py" --check
    if($LASTEXITCODE -ne 0){throw 'Metal weapon art, sharpening or recipe data verification failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-SurfaceResourceRotations.py" --check
    if($LASTEXITCODE -ne 0){throw 'Surface resource rotation model validation failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-Beta1Resources.py" --check
    if($LASTEXITCODE -ne 0){throw 'Beta1 direct pixel art or data validation failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-UnfiredLargePotArt.py" --check
    if($LASTEXITCODE -ne 0){throw 'Unfired native pot color-only verification failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-CampRefinement.py" --check
    if($LASTEXITCODE -ne 0){throw 'Camp refinement native assets and recipes failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-WoodArcheryResources.py" --check
    if($LASTEXITCODE -ne 0){throw 'Yew, bow models or archery recipe data failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-Infusions2838.py" --check
    if($LASTEXITCODE -ne 0){throw 'Unified raw-herb infusion data failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-TradeValues.py" --check
    if($LASTEXITCODE -ne 0){throw 'Trade price categories or actual metal recipe costs failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-Bowl2714Resources.py" --check
    if($LASTEXITCODE -ne 0){throw 'Unfired/fired bowl palette, names or firing recipe failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-HearthBreadResources.py" --check
    if($LASTEXITCODE -ne 0){throw 'Native hearth bread model binding failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-BreadResources.py" --check
    if($LASTEXITCODE -ne 0){throw 'Bread ingredient, resource or direct pixel checks failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-Stew280Resources.py" --check
    if($LASTEXITCODE -ne 0){throw 'Free stew ingredients, cooking matrix or resources failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-Cooked281Resources.py" --check
    if($LASTEXITCODE -ne 0){throw 'Native cooked food color-only art or nine-slice pumpkin yield failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-Recipes282Resources.py" --check
    if($LASTEXITCODE -ne 0){throw 'Requested recipe screenshots or campfire Korean name failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-Weapon283Resources.py" --check
    if($LASTEXITCODE -ne 0){throw "New metal crafting resources failed."}
    & $python.Source -X utf8 "$PSScriptRoot/Verify-Weapon283Art.py"
    if($LASTEXITCODE -ne 0){throw "Weapon recolors, protected blade pixels or enlarged tang failed."}
    & $python.Source -X utf8 "$PSScriptRoot/Build-Advanced282Resources.py" --check
    if($LASTEXITCODE -ne 0){throw 'Spearhead, glass, brewing labels or clay retort resources failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-StoneLampResources.py" --check
    if($LASTEXITCODE -ne 0){throw 'Stone lamp model, exact recipes and fuel loot failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-BeltLanternResources.py" --check
    if($LASTEXITCODE -ne 0){throw 'Bronze lamp flame/body preservation failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-Tobacco.py" --check
    if($LASTEXITCODE -ne 0){throw 'Tobacco native pixels and recipes failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-RedPebble2818.py" --check
    if($LASTEXITCODE -ne 0){throw "Red sandstone pebble resources failed."}
    & $python.Source -X utf8 "$PSScriptRoot/Build-StrippedWood2818.py" --check
    if($LASTEXITCODE -ne 0){throw "Stripped timber resources failed."}
    & $python.Source -X utf8 "$PSScriptRoot/Build-TroughEnds2840.py" --check
    if($LASTEXITCODE -ne 0){throw 'Debarked trough end-grain pixels failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-LogTroughs.py" --check
    if($LASTEXITCODE -ne 0){throw 'Log trough native texture/model verification failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Verify-TroughUV2854.py"
    if($LASTEXITCODE -ne 0){throw 'Log trough rims must match the end-grain texel size.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-Palette2857.py" --check
    if($LASTEXITCODE -ne 0){throw 'Paint palette wells or unified recipe presentation differ.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-Paint2856.py" --check
    if($LASTEXITCODE -ne 0){throw "Paint overlay texel or extinguished cigar models differ."}
    & $python.Source -X utf8 "$PSScriptRoot/Build-QuartzGeodes2855.py" --check
    if($LASTEXITCODE -ne 0){throw 'Quartz geode native colour-only resources or inherited tags differ.'}
    & $python.Source -X utf8 "$PSScriptRoot/Verify-Pipe2819.py"
    if($LASTEXITCODE -ne 0){throw "Pipe airway and localized ember geometry failed."}
    & $python.Source -X utf8 "$PSScriptRoot/Verify-Smoking2821.py"
    if($LASTEXITCODE -ne 0){throw 'Smoking and trough geometry failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-Cigars2820.py" --check
    if($LASTEXITCODE -ne 0){throw "Cigar native resources failed."}
    & $python.Source -X utf8 "$PSScriptRoot/Build-Honey2822.py" --check
    if($LASTEXITCODE -ne 0){throw 'Honey, wax, brewing or lighting-fuel resources failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-Records2838.py" --check
    if($LASTEXITCODE -ne 0){throw 'Record shelf native models, recipes and wood availability failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-Tribes2844.py" --check
    if($LASTEXITCODE -ne 0){throw 'Pale/Neanderthal native UV coordinates or palettes failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-PaleTribes2838.py" --check
    if($LASTEXITCODE -ne 0){throw 'Pale tribesman exact UV pixels or inert research model failed.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-MouflonHornArt.py" --check
    if($LASTEXITCODE -ne 0){throw 'Mouflon horn decoration texture differs from its direct pixel grid.'}
    & $python.Source -X utf8 "$PSScriptRoot/Build-TutorialWorld.py" --check
    if($LASTEXITCODE -ne 0){throw 'The bundled native tutorial world is incomplete.'}
    return
}
throw 'Python 3 with Pillow is required for direct aurochs UV validation.'
