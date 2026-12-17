# Minecraft paletted_permutations lookup tables. Each entry pairs a flame color
# with its soul-fire counterpart. Stone, terracotta and ash colors pass through.
$ErrorActionPreference='Stop'
Add-Type -AssemblyName System.Drawing
$groups = [ordered]@{
    '083949'='280b08 2f0c0a 400f0a'
    '06526c'='691209 6c160d 6e170d 790a04'
    '087993'='a41402 b41b02 ba1b03 b54317'
    '0c95ad'='cc2104 cc2506 d02405 db2b07 dc3703 c35d1b'
    '16bacb'='f0410a fd7b02 fd7c03 fd7d02 fe7b02 fe8303'
    '24d6df'='ed8b23 ff8f00 fdb026 feb72b febc2f fec438'
    '61f4f2'='ffd800 fed84c fde96a'
    'a5fff9'='ffff97 ffe087 ffef79 fcfaad'
}
$keys=@()
$soul=@()
foreach($entry in $groups.GetEnumerator()){
    foreach($color in $entry.Value.Split(' ')){
        $keys+=$color
        $soul+=$entry.Key
    }
}
$dir=Join-Path $PSScriptRoot '../src/main/resources/assets/primitive_survival/textures/palettes'
New-Item -Path $dir -ItemType Directory -Force | Out-Null
foreach($name in 'flame','soul'){
    $colors=if($name -eq 'flame'){$keys}else{$soul}
    $lookup=[System.Drawing.Bitmap]::new($colors.Length,1)
    try{
        for($i=0;$i -lt $colors.Length;$i++){
            $lookup.SetPixel($i,0,[System.Drawing.ColorTranslator]::FromHtml('#'+$colors[$i]))
        }
        $lookup.Save((Join-Path $dir "hearth_$name.png"),[System.Drawing.Imaging.ImageFormat]::Png)
    }finally{$lookup.Dispose()}
}
