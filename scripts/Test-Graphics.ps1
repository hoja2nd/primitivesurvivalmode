. "$PSScriptRoot/Common.ps1"
. "$PSScriptRoot/Graphics.ps1"
$ErrorActionPreference = 'Stop'
$originalRoot = $script:GraphicsProjectRoot
$testParent = [IO.Path]::GetFullPath((Join-Path $originalRoot '.local/graphics-tests'))
$fixture = Join-Path $testParent ([Guid]::NewGuid().ToString('N'))
function Assert-Graphics($condition,[string]$message) { if (-not $condition) { throw $message } }
try {
    $fixtureGraphics = Join-Path $fixture 'graphics'
    New-Item -ItemType Directory -Force $fixtureGraphics | Out-Null
    Copy-Item -LiteralPath (Join-Path $originalRoot 'graphics/defaults') -Destination $fixtureGraphics -Recurse
    $lock = Get-GraphicsLock
    $cache = Join-Path $fixture '.local/graphics/artifacts'
    New-Item -ItemType Directory -Force $cache | Out-Null
    # Synthetic locked artifacts keep validation offline and independent of the user's cache.
    foreach ($entry in $lock.files) {
        $file = Join-Path $cache ([IO.Path]::GetFileName($entry.path))
        [IO.File]::WriteAllText($file,"Fixture $($entry.path)",[Text.UTF8Encoding]::new($false))
        $entry.hashes.sha512 = (Get-FileHash -LiteralPath $file -Algorithm SHA512).Hash.ToLowerInvariant()
        $entry.fileSize = (Get-Item -LiteralPath $file).Length
    }
    $lock | ConvertTo-Json -Depth 10 | Set-Content -LiteralPath (Join-Path $fixtureGraphics 'lock.json') -Encoding utf8
    $script:GraphicsProjectRoot = $fixture
    Install-GraphicsArtifacts
    $game = Join-Path $fixture 'profile'
    New-Item -ItemType Directory -Force (Join-Path $game 'saves/sentinel') | Out-Null
    [IO.File]::WriteAllText((Join-Path $game 'saves/sentinel/level.dat'),'unchanged world sentinel')
    [IO.File]::WriteAllText((Join-Path $game 'options.txt'),"renderDistance:8`nsoundCategory_master:0.45`nfov:0.7`n")
    Initialize-GraphicsProfile $game
    $shaderEntries = @($lock.files | Where-Object { $_.path.StartsWith('shaderpacks/') })
    Assert-Graphics ($shaderEntries.Count -eq 2) 'Both default and Bliss shader downloads must be locked.'
    foreach ($entry in $shaderEntries) {
        Assert-Graphics ((Get-FileHash -LiteralPath (Join-Path $game $entry.path) -Algorithm SHA512).Hash -eq $entry.hashes.sha512) 'Every locked shader must be installed in a fresh profile.'
    }
    $bliss = $shaderEntries | Where-Object { $_.project -eq 'ZvMtQlho' } | Select-Object -First 1
    $blissPath = Join-Path $game $bliss.path
    Remove-Item -LiteralPath $blissPath
    Initialize-GraphicsProfile $game
    Assert-Graphics (Test-Path -LiteralPath $blissPath) 'An existing profile must receive missing Bliss without replacing its preferences.'
    [IO.File]::WriteAllText($blissPath,'custom user shader')
    Initialize-GraphicsProfile $game
    Assert-Graphics ([IO.File]::ReadAllText($blissPath) -ceq 'custom user shader') 'Existing shader ZIPs must not be overwritten.'
    $first = [IO.File]::ReadAllText((Join-Path $game 'options.txt'))
    Assert-Graphics ($first.Contains('renderDistance:12') -and $first.Contains('simulationDistance:5') -and $first.Contains('fov:0.75') -and $first.Contains('soundCategory_master:0.45')) 'First-run defaults or saved sound preservation failed.'
    $iris = Join-Path $game 'config/iris.properties'
    $dh = Join-Path $game 'config/DistantHorizons.toml'
    Assert-Graphics ((Get-Content -LiteralPath $iris -Raw).Contains('enableShaders=true') -and (Get-Content -LiteralPath $iris -Raw).Contains("shaderPack=$([IO.Path]::GetFileName($bliss.path))")) 'First-run shader activation missing.'
    Assert-Graphics ((Get-Content -LiteralPath $dh -Raw).Contains('lodChunkRenderDistanceRadius = 128')) 'First-run LOD radius missing.'
    Assert-Graphics ((Get-Content -LiteralPath $dh -Raw).Contains('generatorPlan = "SURFACE_THEN_CHUNKS"')) 'Native ocean coverage preview missing.'
    $oldProfile=Join-Path $fixture 'old-profile'
    New-Item -ItemType Directory -Force (Join-Path $oldProfile 'config') | Out-Null
    $oldDh=Join-Path $oldProfile 'config/DistantHorizons.toml'
    $oldText="[common.multiThreading]`r`nnumberOfThreads = 3`r`nthreadRunTimeRatio = 0.25`r`n[common.worldGenerator]`r`ngeneratorPlan = `"CHUNKS_ONLY`" # preserved comment`r`npauseIfMovingQuickly = true`r`nlimitIfServerUnhealthy = true`r`n[client.advanced.graphics.quality]`r`nlodChunkRenderDistanceRadius = 64`r`n[other]`r`ngeneratorPlan = `"CHUNKS_ONLY`"`r`n"
    [IO.File]::WriteAllText($oldDh,$oldText)
    Update-LodCoverageProfile $oldProfile
    $migrated=[IO.File]::ReadAllText($oldDh)
    $expected=$oldText.Replace('threadRunTimeRatio = 0.25','threadRunTimeRatio = 0.5').Replace('"CHUNKS_ONLY" # preserved comment','"SURFACE_THEN_CHUNKS" # preserved comment').Replace('pauseIfMovingQuickly = true','pauseIfMovingQuickly = false')
    Assert-Graphics ($migrated -ceq $expected) 'Coverage migration changed unrelated preferences/comments/sections.'
    Assert-Graphics ([IO.File]::ReadAllText((Join-Path $oldProfile 'config/DistantHorizons.before-lod-coverage-v1.toml')) -ceq $oldText) 'Original LOD configuration backup missing.'
    [IO.File]::WriteAllText($oldDh,$oldText)
    Update-LodCoverageProfile $oldProfile
    Assert-Graphics ([IO.File]::ReadAllText($oldDh) -ceq $oldText) 'Coverage migration overwrote a later user choice.'
    [IO.File]::WriteAllText($iris,'enableShaders=false')
    [IO.File]::WriteAllText($dh,'custom user LOD distance=64')
    [IO.File]::WriteAllText((Join-Path $game 'options.txt'),"renderDistance:16`nsimulationDistance:8`nsoundCategory_master:0.45`n")
    $preferences = @($iris,$dh,(Join-Path $game 'config/sodium-options.json'),(Join-Path $game 'options.txt'),(Join-Path $game "shaderpacks/$($lock.shaderPack).txt"))
    $hashes = @($preferences | ForEach-Object { (Get-FileHash -LiteralPath $_).Hash })
    Initialize-GraphicsProfile $game
    $after = @($preferences | ForEach-Object { (Get-FileHash -LiteralPath $_).Hash })
    Assert-Graphics (($hashes -join ',') -eq ($after -join ',')) 'A second setup overwrote user graphics preferences.'
    $script:graphicsTestModes = @()
    Invoke-GraphicsLaunch $game $true { param($enhanced); $script:graphicsTestModes += $enhanced; if ($enhanced) { throw 'Synthetic shader startup failure' } }
    Assert-Graphics ($script:graphicsTestModes.Count -eq 2 -and $script:graphicsTestModes[0] -and -not $script:graphicsTestModes[1]) 'Enhanced failure did not retry once in basic mode.'
    Assert-Graphics ((Get-GraphicsRecovery $game) -eq 'basic-after-error') 'Failed graphics mode was not persisted for the next launch.'
    $recovery=Join-Path $game 'config/primitive-graphics-recovery.json'
    $failure=Get-Content -LiteralPath $recovery -Raw | ConvertFrom-Json
    $failure.environment='previous-build';$failure | ConvertTo-Json | Set-Content -LiteralPath $recovery -Encoding utf8
    Assert-Graphics ((Get-GraphicsRecovery $game) -eq 'ready') 'An obsolete build failure must not permanently suppress the graphics pack.'
    [IO.File]::WriteAllText($recovery,'{"status":"basic-after-error"}')
    Assert-Graphics ((Get-GraphicsRecovery $game) -eq 'ready') 'Legacy recovery without a build identity must get one fresh attempt.'
    Set-GraphicsRecovery $game 'launching'
    Assert-Graphics ((Get-GraphicsRecovery $game) -ne 'ready') 'Interrupted launches must use basic mode next time.'
    Invoke-GraphicsLaunch $game $true { param($enhanced); Assert-Graphics $enhanced 'Explicit retry must run enhanced.' }
    Assert-Graphics ((Get-GraphicsRecovery $game) -eq 'ready') 'A successful explicit retry did not clear recovery.'
    $script:graphicsTestCount=0;$lateFailure=$false
    try { Invoke-GraphicsLaunch $game $true { param($enhanced);$script:graphicsTestCount++;Set-GraphicsRecovery $game 'ready';throw 'Synthetic failure after a rendered world' } } catch { $lateFailure=$true }
    Assert-Graphics ($lateFailure -and $script:graphicsTestCount -eq 1 -and (Get-GraphicsRecovery $game) -eq 'ready') 'A shutdown failure after successful rendering must not reopen the game or disable future graphics.'
    $script:graphicsTestCount = 0
    $thrown = $false
    try { Invoke-GraphicsLaunch $game $true { param($enhanced); $script:graphicsTestCount++; throw 'Synthetic failure in both renderers' } } catch { $thrown = $true }
    Assert-Graphics ($thrown -and $script:graphicsTestCount -eq 2) 'Fallback must stop after one retry and preserve a basic-mode failure.'
    Assert-Graphics (([IO.File]::ReadAllText((Join-Path $game 'saves/sentinel/level.dat'))) -eq 'unchanged world sentinel') 'Graphics setup touched a world.'
    Assert-Graphics ((Get-FileHash -LiteralPath $iris).Hash -eq $hashes[0]) 'Recovery changed the user shader preference.'
    Write-Host 'GRAPHICS_TOOLING_OK: offline hashes; first-run defaults; preference/audio/world preservation; fatal/interrupted startup recovery; one retry only.'
} finally {
    $script:GraphicsProjectRoot = $originalRoot
    $resolved = [IO.Path]::GetFullPath($fixture)
    if (-not $resolved.StartsWith($testParent+[IO.Path]::DirectorySeparatorChar,[StringComparison]::OrdinalIgnoreCase)) { throw 'Unsafe graphics fixture cleanup.' }
    if (Test-Path -LiteralPath $resolved) { Remove-Item -LiteralPath $resolved -Recurse -Force }
}
