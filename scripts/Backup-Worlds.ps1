param([ValidateSet('dev','survival')][string]$Profile='dev', [switch]$LockHeld, [switch]$IfChanged)
. "$PSScriptRoot\Common.ps1"

function Get-SaveFingerprint([string]$Directory) {
    $records = @(Get-ChildItem -LiteralPath $Directory -Recurse -File -Force | Sort-Object FullName | ForEach-Object {
        [ordered]@{ path=$_.FullName.Substring($Directory.Length + 1); length=$_.Length; sha256=(Get-FileHash -LiteralPath $_.FullName -Algorithm SHA256).Hash }
    })
    $emptyDirectories = @(Get-ChildItem -LiteralPath $Directory -Recurse -Directory -Force | Where-Object { $_.GetFileSystemInfos().Count -eq 0 } | Sort-Object FullName | ForEach-Object { $_.FullName.Substring($Directory.Length + 1) })
    $json = ConvertTo-Json -InputObject ([ordered]@{files=$records; emptyDirectories=$emptyDirectories}) -Depth 5 -Compress
    $sha = [Security.Cryptography.SHA256]::Create()
    try { return ([BitConverter]::ToString($sha.ComputeHash([Text.Encoding]::UTF8.GetBytes($json)))).Replace('-','') }
    finally { $sha.Dispose() }
}

$guard = $null
try {
    if (-not $LockHeld) { $guard = Enter-ProfileLock $Profile }
    $saves = Join-Path $script:ProjectRoot "run\$Profile\saves"
    if (-not (Test-Path -LiteralPath $saves)) { Write-Host "No $Profile worlds to back up yet."; return }
    # Refuse to archive a world held by a Minecraft instance started outside our launcher.
    foreach ($world in @(Get-ChildItem -LiteralPath $saves -Directory -Force)) {
        $session = Join-Path $world.FullName 'session.lock'
        if (Test-Path -LiteralPath $session) {
            $probe = [IO.File]::Open($session, 'Open', 'ReadWrite', 'None')
            $probe.Dispose()
        }
    }
    $destination = Join-Path $script:ProjectRoot "backups\$Profile"
    New-Item -ItemType Directory -Path $destination -Force | Out-Null
    Write-Host "Checking $Profile world backup (reading saved files; please keep this window open)..."
    $fingerprint = Get-SaveFingerprint $saves
    $latest = Get-ChildItem -LiteralPath $destination -Filter '*.zip' | Sort-Object Name -Descending | Select-Object -First 1
    if ($IfChanged -and $latest -and (Test-Path -LiteralPath ($latest.FullName + '.snapshot.json'))) {
        try {
            $snapshot = Get-Content -LiteralPath ($latest.FullName + '.snapshot.json') -Raw | ConvertFrom-Json
            if ($snapshot.schema -eq 1 -and $snapshot.savesSha256 -eq $fingerprint -and
                $snapshot.archiveSha256 -eq (Get-FileHash -LiteralPath $latest.FullName -Algorithm SHA256).Hash) {
                Write-Host "Worlds unchanged; verified existing backup: $($latest.FullName)"
                return
            }
        } catch { Write-Warning "Previous backup index is unavailable; creating a fresh backup. $($_.Exception.Message)" }
    }
    $archive = Join-Path $destination ((Get-Date -Format 'yyyyMMdd-HHmmss-fff') + '.zip')
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $files = @(Get-ChildItem -LiteralPath $saves -Recurse -File -Force)
    $total = ($files | Measure-Object Length -Sum).Sum
    Write-Host ("Backing up {0} files ({1:N2} GiB). Progress will appear below." -f $files.Count, ($total / 1GB))
    $zip = [IO.Compression.ZipFile]::Open(($archive + '.partial'), 'Create')
    $done = 0L
    $timer = [Diagnostics.Stopwatch]::StartNew()
    try {
        foreach ($file in $files) {
            $relative = $file.FullName.Substring($saves.Length + 1).Replace('\','/')
            $null = [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip, $file.FullName, $relative, 'Optimal')
            $done += $file.Length
            if ($timer.Elapsed.TotalSeconds -ge 5) {
                $percent = if ($total -gt 0) { [math]::Floor(100 * $done / $total) } else { 100 }
                Write-Host ("World backup: {0}% ({1:N2}/{2:N2} GiB)" -f $percent, ($done / 1GB), ($total / 1GB))
                $timer.Restart()
            }
        }
        foreach ($directory in @(Get-ChildItem -LiteralPath $saves -Recurse -Directory -Force | Where-Object { $_.GetFileSystemInfos().Count -eq 0 })) {
            $null = $zip.CreateEntry($directory.FullName.Substring($saves.Length + 1).Replace('\','/') + '/')
        }
    } finally { $zip.Dispose() }
    Move-Item -LiteralPath ($archive + '.partial') -Destination $archive
    # Never reuse a snapshot taken while saved files were changing.
    if ((Get-SaveFingerprint $saves) -eq $fingerprint) {
        $snapshot = @{schema=1; savesSha256=$fingerprint; archiveSha256=(Get-FileHash -LiteralPath $archive -Algorithm SHA256).Hash} | ConvertTo-Json
        [IO.File]::WriteAllText(($archive + '.snapshot.json'), $snapshot, [Text.UTF8Encoding]::new($false))
    } else { Write-Warning 'Saved files changed during backup; this archive will not be reused by the launcher.' }
    Write-Host "World backup: $archive"
} finally { if ($guard) { $guard.Dispose() } }
