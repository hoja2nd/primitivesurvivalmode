# Shared installer/profile functions. No changes to worlds, audio, or existing graphics preferences.
# A Windows PowerShell child of PowerShell 7 can inherit its parent's module path.
Import-Module (Join-Path $PSHOME 'Modules/Microsoft.PowerShell.Utility/Microsoft.PowerShell.Utility.psd1') -ErrorAction Stop
$script:GraphicsProjectRoot = Split-Path $PSScriptRoot -Parent
function Get-GraphicsLock {
    $lock = Get-Content -LiteralPath (Join-Path $script:GraphicsProjectRoot 'graphics/lock.json') -Raw | ConvertFrom-Json
    if ($lock.minecraft -ne '26.3' -or $lock.fabricLoader -ne '0.19.5') { throw 'Graphics lock does not match the required Minecraft/Fabric version.' }
    return $lock
}
function Install-GraphicsArtifacts {
    $lock = Get-GraphicsLock
    $cache = Join-Path $script:GraphicsProjectRoot '.local/graphics/artifacts'
    $mods = Join-Path $script:GraphicsProjectRoot '.local/graphics/mods'
    New-Item -ItemType Directory -Path $cache,$mods -Force | Out-Null
    foreach ($entry in $lock.files) {
        $name = [IO.Path]::GetFileName($entry.path)
        if ($entry.path -notmatch '^(mods|shaderpacks)/[^/\\]+$' -or $name -ne ($entry.path -split '/')[-1]) { throw 'Unsafe graphics artifact path.' }
        $target = Join-Path $cache $name
        $valid = (Test-Path -LiteralPath $target) -and (Get-FileHash -LiteralPath $target -Algorithm SHA512).Hash -eq $entry.hashes.sha512
        if (-not $valid) {
            $url = [Uri]$entry.downloads[0]
            if ($url.Scheme -ne 'https' -or $url.Host -ne 'cdn.modrinth.com') { throw 'Only the locked official Modrinth CDN is allowed.' }
            $part = "$target.download"
            Invoke-WebRequest -UseBasicParsing -Uri $url -OutFile $part -Headers @{'User-Agent'='PrimitiveSurvival/graphics-installer'} -TimeoutSec 60
            if ((Get-FileHash -LiteralPath $part -Algorithm SHA512).Hash -ne $entry.hashes.sha512 -or (Get-Item -LiteralPath $part).Length -ne $entry.fileSize) { throw "Graphics artifact verification failed: $name" }
            Move-Item -LiteralPath $part -Destination $target -Force
        }
        if ($entry.path.StartsWith('mods/')) { Copy-Item -LiteralPath $target -Destination (Join-Path $mods $name) -Force }
    }
}
function Initialize-GraphicsProfile([string]$GameDirectory) {
    $directory = [IO.Path]::GetFullPath($GameDirectory)
    $lock = Get-GraphicsLock
    $defaults = Join-Path $script:GraphicsProjectRoot 'graphics/defaults'
    foreach ($relative in @('config/iris.properties','config/DistantHorizons.toml','config/sodium-options.json',"shaderpacks/$($lock.shaderPack).txt")) {
        $target = Join-Path $directory $relative
        New-Item -ItemType Directory -Path (Split-Path $target) -Force | Out-Null
        if (-not (Test-Path -LiteralPath $target)) { Copy-Item -LiteralPath (Join-Path $defaults $relative) -Destination $target }
    }
    Update-LodCoverageProfile $directory
    $marker = Join-Path $directory 'config/primitive-graphics-defaults-v1.json'
    if (-not (Test-Path -LiteralPath $marker)) {
        $options = Join-Path $directory 'options.txt'
        $text = if (Test-Path -LiteralPath $options) { [IO.File]::ReadAllText($options) } else { '' }
        $profile = @{}
        foreach ($setting in Get-Content -LiteralPath (Join-Path $defaults 'options.txt')) {
            $key,$value = $setting -split ':',2
            $profile[$key] = $value
            $pattern = '(?m)^' + [regex]::Escape($key) + ':.*$'
            if ($text -match $pattern) { $text = [regex]::Replace($text,$pattern,[System.Text.RegularExpressions.MatchEvaluator]{param($match) $setting}) }
            else { $text = $text.TrimEnd()+"`n$setting`n" }
        }
        [IO.File]::WriteAllText($options,$text,[Text.UTF8Encoding]::new($false))
        $snapshot = @{schema=1;initialRenderDistance=[int]$profile.renderDistance;initialSimulationDistance=[int]$profile.simulationDistance}
        [IO.File]::WriteAllText($marker,($snapshot | ConvertTo-Json -Compress),[Text.UTF8Encoding]::new($false))
    }
    foreach ($entry in $lock.files | Where-Object { $_.path.StartsWith('shaderpacks/') }) {
        $shader = Join-Path $directory $entry.path
        $source = Join-Path $script:GraphicsProjectRoot (".local/graphics/artifacts/" + [IO.Path]::GetFileName($entry.path))
        if ((Get-FileHash -LiteralPath $source -Algorithm SHA512).Hash -ne $entry.hashes.sha512) { throw 'Shader cache hash mismatch.' }
        if (-not (Test-Path -LiteralPath $shader)) { Copy-Item -LiteralPath $source -Destination $shader }
    }
}
function Update-LodCoverageProfile([string]$GameDirectory) {
    # One migration of the old pack defaults. Custom values and all subsequent edits are retained.
    $config=Join-Path $GameDirectory 'config/DistantHorizons.toml'
    $marker=Join-Path $GameDirectory 'config/primitive-graphics-lod-coverage-v1.json'
    if ((Test-Path -LiteralPath $marker) -or -not (Test-Path -LiteralPath $config)) { return }
    $original=[IO.File]::ReadAllText($config)
    $text=$original
    $changes=@()
    $section=''
    $lines=[regex]::Split($text,'(?<=\n)')
    for($i=0;$i -lt $lines.Length;$i++) {
        if($lines[$i] -match '^\s*\[([^\]]+)\]') { $section=$Matches[1] }
        $old=$lines[$i]
        if($section -eq 'common.worldGenerator') {
            $lines[$i]=[regex]::Replace($lines[$i],'^(\s*generatorPlan\s*=\s*)"CHUNKS_ONLY"(\s*(?:#.*)?)$','$1"SURFACE_THEN_CHUNKS"$2')
            $lines[$i]=[regex]::Replace($lines[$i],'^(\s*pauseIfMovingQuickly\s*=\s*)true(\s*(?:#.*)?)$','$1false$2')
        }
        if($section -eq 'common.multiThreading') {
            $lines[$i]=[regex]::Replace($lines[$i],'^(\s*threadRunTimeRatio\s*=\s*)0\.25(\s*(?:#.*)?)$','${1}0.5$2')
        }
        if($old -ne $lines[$i]) { $changes+=($lines[$i].Trim()) }
    }
    $text=$lines -join ''
    if($text -ne $original) {
        $backup=Join-Path $GameDirectory 'config/DistantHorizons.before-lod-coverage-v1.toml'
        if(-not (Test-Path -LiteralPath $backup)) { Copy-Item -LiteralPath $config -Destination $backup }
        [IO.File]::WriteAllText($config,$text,[Text.UTF8Encoding]::new($false))
    }
    [IO.File]::WriteAllText($marker,(@{schema=1;changes=$changes} | ConvertTo-Json),[Text.UTF8Encoding]::new($false))
}
function Get-GraphicsRecovery([string]$GameDirectory) {
    $path = Join-Path $GameDirectory 'config/primitive-graphics-recovery.json'
    if (Test-Path -LiteralPath $path) {
        $saved = Get-Content -LiteralPath $path -Raw | ConvertFrom-Json
        # A fixed/new mod build gets one fresh attempt instead of inheriting an obsolete failure forever.
        if (-not ($saved.PSObject.Properties.Name -contains 'environment') -or $saved.environment -ne (Get-GraphicsEnvironment)) { return 'ready' }
        return $saved.status
    }
    return 'ready'
}
function Get-GraphicsEnvironment {
    $properties=Join-Path $script:GraphicsProjectRoot 'gradle.properties'
    $version=if(Test-Path -LiteralPath $properties){(Get-Content -LiteralPath $properties | Where-Object { $_ -match '^version=' }) -replace '^version=',''}else{'fixture'}
    return "$version-$((Get-FileHash -LiteralPath (Join-Path $script:GraphicsProjectRoot 'graphics/lock.json') -Algorithm SHA256).Hash)"
}
function Set-GraphicsRecovery([string]$GameDirectory,[string]$Status) {
    $path = Join-Path $GameDirectory 'config/primitive-graphics-recovery.json'
    New-Item -ItemType Directory -Path (Split-Path $path) -Force | Out-Null
    [IO.File]::WriteAllText($path,(@{status=$Status;environment=(Get-GraphicsEnvironment);changedAt=[DateTime]::UtcNow.ToString('o')} | ConvertTo-Json),[Text.UTF8Encoding]::new($false))
}
function Invoke-GraphicsLaunch([string]$GameDirectory,[bool]$Enhanced,[scriptblock]$Run) {
    if (-not $Enhanced) { & $Run $false; return }
    Set-GraphicsRecovery $GameDirectory 'launching'
    try { & $Run $true; Set-GraphicsRecovery $GameDirectory 'ready' }
    catch {
        # The client marks ready after a rendered world. A later shutdown/gameplay failure
        # must not silently disable shaders or automatically open a second game session.
        if ((Get-GraphicsRecovery $GameDirectory) -eq 'ready') { throw }
        Set-GraphicsRecovery $GameDirectory 'basic-after-error'
        Write-Warning "Enhanced graphics failed; retrying once with the original renderer. Original log retained. $($_.Exception.Message)"
        & $Run $false
    }
}
