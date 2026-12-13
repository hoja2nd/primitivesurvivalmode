param([switch]$Force)
. "$PSScriptRoot\Common.ps1"
Set-ProjectJava
$references = Join-Path $script:ProjectRoot '.local/references'
$artifacts = Join-Path $script:ProjectRoot '.local/engines'
New-Item -ItemType Directory -Force $references, $artifacts | Out-Null
$engines = @(
    @{Name='novoatlas'; Url='https://github.com/TheDeathlyCow/novoatlas.git'; Commit='55fe7aaa5dc42c5b4d704d7a89732e5717309cc8'; Jar='novoatlas-fabric-1.9.1+26.3.x.jar'; Task=':fabric:build'},
    @{Name='exotic-worlds'; Url='https://github.com/anyttng/exotic_worlds.git'; Commit='35c900b2ad31cd1fc1ddc03c47bf58f35991bd41'; Jar='exotic_worlds-fabric-1.0.0+mc26.3.jar'; Task=':fabric:jar'}
)
foreach ($engine in $engines) {
    $destination = Join-Path $artifacts $engine.Jar
    $patch = if ($engine.Name -eq 'novoatlas') { Join-Path $script:ProjectRoot 'third_party/patches/novoatlas-26.3-deferred-settings.patch' } else { $null }
    $fingerprint = $engine.Commit + $(if ($patch) { ':' + (Get-FileHash -LiteralPath $patch -Algorithm SHA256).Hash } else { ':unmodified' })
    $stamp = $destination + '.source'
    if (!$Force -and (Test-Path -LiteralPath $destination) -and (Test-Path -LiteralPath $stamp) -and ([IO.File]::ReadAllText($stamp) -eq $fingerprint)) { continue }
    $checkout = Join-Path $references $engine.Name
    if (!(Test-Path -LiteralPath (Join-Path $checkout '.git'))) {
        & git clone --no-checkout --filter=blob:none $engine.Url $checkout
        if ($LASTEXITCODE -ne 0) { throw "Clone failed: $($engine.Name)" }
        & git -C $checkout checkout --detach $engine.Commit
        if ($LASTEXITCODE -ne 0) { throw "Pinned checkout failed: $($engine.Name)" }
    }
    $actual = (& git -C $checkout rev-parse HEAD).Trim()
    if ($actual -ne $engine.Commit) { throw "Unexpected $($engine.Name) commit: $actual" }
    $changes = & git -C $checkout status --porcelain
    if ($patch) {
        & git -C $checkout apply --reverse --check $patch 2>$null
        if ($LASTEXITCODE -ne 0) {
            if ($changes) { throw "External source has unexpected local changes: $checkout" }
            & git -C $checkout apply $patch
            if ($LASTEXITCODE -ne 0) { throw 'NovoAtlas compatibility patch failed' }
        }
        $unexpected = @(& git -C $checkout status --porcelain | Where-Object { $_ -notmatch 'common/src/main/java/com/thedeathlycow/novoatlas/impl/gen/chunk/(DeferredSettings|ImageMapChunkGenerator)\.java$' })
        if ($unexpected) { throw "Unexpected external source modifications: $unexpected" }
    } elseif ($changes) { throw "External source has local changes: $checkout" }
    $built = Join-Path $checkout "fabric/build/libs/$($engine.Jar)"
    if ($Force -or !(Test-Path -LiteralPath $built) -or $patch) {
        $engineLog = Join-Path $script:ProjectRoot "reports/engine-$($engine.Name)-build.log"
        New-Item -ItemType Directory -Force (Split-Path $engineLog -Parent) | Out-Null
        $previous = $ErrorActionPreference
        try {
            $ErrorActionPreference = 'Continue'
            & (Join-Path $checkout 'gradlew.bat') -p $checkout $engine.Task --no-daemon --console=plain '-Dorg.gradle.jvmargs=-Xmx3G' 2>&1 | Tee-Object -FilePath $engineLog | Out-Host
            $result = $LASTEXITCODE
        } finally { $ErrorActionPreference = $previous }
        if ($result -ne 0) { throw "External engine build failed: $engineLog" }
    }
    Copy-Item -LiteralPath $built -Destination $destination
    [IO.File]::WriteAllText($stamp,$fingerprint)
    Copy-Item -LiteralPath (Join-Path $checkout 'LICENSE') -Destination (Join-Path $artifacts "$($engine.Name)-LICENSE.txt")
    Write-Host "$($engine.Name): $((Get-FileHash -LiteralPath $destination -Algorithm SHA256).Hash)"
}
