$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot -Parent
# A cell mapping is slot -> [material index, count]; the sum must equal the recipe material count.
$special=@{
rope=@{3=@(0,1);4=@(0,1);5=@(0,1)}
stone_knife=@{1=@(0,1);4=@(1,1);7=@(2,1)}
stone_axe=@{1=@(0,1);2=@(0,1);4=@(1,1);5=@(2,1)}
stone_hammer=@{1=@(0,1);4=@(2,1);7=@(1,1)}
chest=@{0=@(0,1);1=@(0,1);2=@(0,1);3=@(0,1);5=@(0,1);6=@(0,1);7=@(0,1);8=@(0,1)}
clay_furnace=@{0=@(0,1);1=@(0,1);2=@(0,1);3=@(0,1);5=@(0,1);6=@(0,1);7=@(0,1);8=@(0,1)}
clay_bowl=@{3=@(0,1);5=@(0,1);7=@(0,1)}
clay_pot=@{3=@(0,1);5=@(0,1);7=@(0,2)}
bow_drill=@{1=@(0,1);4=@(0,1);2=@(1,1);6=@(2,1);7=@(2,1)}
torch=@{7=@(0,1);4=@(1,1);1=@(2,1);0=@(3,1)}
stone_spear=@{0=@(0,1);1=@(0,1);4=@(1,1);7=@(2,1)}
forged_iron_pickaxe=@{0=@(0,1);1=@(0,1);2=@(0,1);4=@(1,1);7=@(1,1)}
forged_iron_axe=@{0=@(0,1);1=@(0,1);3=@(0,1);4=@(1,1);7=@(1,1)}
}
foreach($file in Get-ChildItem -LiteralPath (Join-Path $root 'src/main/resources/data/primitive_survival/hand_recipes') -Filter '*.json'){
    $data=[IO.File]::ReadAllText($file.FullName)|ConvertFrom-Json -AsHashtable
    $options=[Collections.Generic.List[object]]::new();$options.Add(@($data.materials));if($data.ContainsKey('material_options')){foreach($set in $data.material_options){$options.Add(@($set))}}
    $layouts=[Collections.Generic.List[object]]::new()
    for($option=0;$option-lt $options.Count;$option++){
        $materials=$options[$option];$mapping=@{}
        if($special.ContainsKey($file.BaseName)-and $option-eq 0){$mapping=$special[$file.BaseName]}
        elseif($file.BaseName.EndsWith('_door')-and $option-eq 0){$mapping=@{0=@(0,1);1=@(0,1);3=@(0,1);4=@(0,1);6=@(0,1);7=@(0,1);2=@(1,2);5=@(1,1);8=@(1,1)}}
        elseif($file.BaseName.EndsWith('_door')-and $option-eq 1){$mapping=@{1=@(0,1);4=@(0,1);2=@(1,2);5=@(1,1);8=@(1,1)}}
        else{$order=@(4,3,5,1,7,0,2,6,8);for($i=0;$i-lt $materials.Count;$i++){$mapping[$order[$i]]=@($i,[int]$materials[$i].count)}}
        $cells=@($mapping.Keys|Sort-Object|ForEach-Object{@{slot=[int]$_;ingredient=[int]$mapping[$_][0];count=[int]$mapping[$_][1]}})
        $totals=@{};foreach($cell in $cells){$totals[$cell.ingredient]+=$cell.count}
        for($i=0;$i-lt $materials.Count;$i++){if($totals[$i]-ne $materials[$i].count){throw "Invalid layout counts for $($file.BaseName), material $i"}}
        $layouts.Add($cells)
    }
    $data['layouts']=$layouts.ToArray();[IO.File]::WriteAllText($file.FullName,($data|ConvertTo-Json -Depth 40)+"`n")
}
Write-Host 'Fixed 3x3 recipe layouts generated and material totals checked.'
