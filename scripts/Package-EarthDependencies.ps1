. "$PSScriptRoot\Common.ps1"
$dist = Join-Path $script:ProjectRoot 'dist'
$mods = Join-Path $dist 'mods'
$notices = Join-Path $dist 'licenses'
$sources = Join-Path $dist 'sources'
New-Item -ItemType Directory -Force $mods, $notices, $sources | Out-Null
foreach ($name in @('novoatlas-fabric-1.9.1+26.3.x.jar','exotic_worlds-fabric-1.0.0+mc26.3.jar')) {
    Copy-Item -LiteralPath (Join-Path $script:ProjectRoot ".local/engines/$name") -Destination $mods
}
$version = ((Get-Content (Join-Path $script:ProjectRoot 'gradle.properties') | Where-Object { $_ -match '^version=' }) -split '=',2)[1]
$archiveDir = Join-Path $dist 'previous-mods'
foreach ($previousMod in Get-ChildItem -LiteralPath $mods -Filter 'primitive-survival-*.jar' -File) {
    if ($previousMod.Name -eq "primitive-survival-$version.jar") { continue }
    $sourcePath = [IO.Path]::GetFullPath($previousMod.FullName)
    $destinationPath = [IO.Path]::GetFullPath((Join-Path $archiveDir $previousMod.Name))
    $distRoot = [IO.Path]::GetFullPath($dist) + [IO.Path]::DirectorySeparatorChar
    if (-not $sourcePath.StartsWith($distRoot, [StringComparison]::OrdinalIgnoreCase) -or
        -not $destinationPath.StartsWith($distRoot, [StringComparison]::OrdinalIgnoreCase)) { throw 'Archive path escaped distribution directory' }
    New-Item -ItemType Directory -Force $archiveDir | Out-Null
    Move-Item -LiteralPath $sourcePath -Destination $destinationPath -Force
}
Copy-Item -LiteralPath (Join-Path $dist "primitive-survival-$version.jar") -Destination $mods
Copy-Item -LiteralPath (Join-Path $script:ProjectRoot 'THIRD_PARTY.md'), (Join-Path $script:ProjectRoot 'EARTH_WORLD.md'), (Join-Path $script:ProjectRoot 'NORMAL_WORLD.ko.md'), (Join-Path $script:ProjectRoot 'PANNING.ko.md'), (Join-Path $script:ProjectRoot 'ENTITIES.md') -Destination $dist
Copy-Item -Path (Join-Path $script:ProjectRoot 'third_party/licenses/*.txt') -Destination $notices
Copy-Item -LiteralPath (Join-Path $script:ProjectRoot 'LICENSE') -Destination (Join-Path $notices 'Primitive-Survival-MIT.txt')
$checkout = Join-Path $script:ProjectRoot '.local/references/novoatlas'
$archive = Join-Path $sources 'novoatlas-55fe7aa-primitive-compat-source.zip'
& git -C $checkout archive --format=zip "--output=$archive" 55fe7aaa5dc42c5b4d704d7a89732e5717309cc8
if ($LASTEXITCODE -ne 0) { throw 'Cannot archive the pinned LGPL source' }
# Supply exact modified corresponding source, including upstream build scripts and notices.
$zip = [IO.Compression.ZipFile]::Open($archive,'Update')
try {
    foreach ($name in @('DeferredSettings.java','ImageMapChunkGenerator.java')) {
        $entry = "common/src/main/java/com/thedeathlycow/novoatlas/impl/gen/chunk/$name"
        $old = $zip.GetEntry($entry)
        if ($old) { $old.Delete() }
        [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip,(Join-Path $checkout $entry),$entry) | Out-Null
    }
} finally { $zip.Dispose() }
Copy-Item -LiteralPath (Join-Path $script:ProjectRoot 'third_party/patches/novoatlas-26.3-deferred-settings.patch') -Destination $sources
$manifest = Get-ChildItem -LiteralPath $mods,$notices,$sources -File -Recurse | ForEach-Object {
    [ordered]@{path=[IO.Path]::GetRelativePath($dist,$_.FullName);bytes=$_.Length;sha256=(Get-FileHash -LiteralPath $_.FullName).Hash}
}
[IO.File]::WriteAllText((Join-Path $dist 'SHA256.json'),($manifest | ConvertTo-Json -Depth 5)+"`n")
Write-Host "Earth distribution: $mods (all three mods required, plus Fabric API). LGPL corresponding source and separate licenses supplied."
