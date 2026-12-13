param([ValidateSet('dev','survival')][string]$Profile='dev', [string]$Archive)
. "$PSScriptRoot\Common.ps1"
$guard = Enter-ProfileLock $Profile
try {
    $backupRoot = [IO.Path]::GetFullPath((Join-Path $script:ProjectRoot "backups\$Profile"))
    if (-not $Archive) {
        $latest = Get-ChildItem -LiteralPath $backupRoot -Filter '*.zip' | Sort-Object Name -Descending | Select-Object -First 1
        if (-not $latest) { throw "No $Profile backups are available." }
        $Archive = $latest.FullName
    }
    $Archive = (Resolve-Path -LiteralPath $Archive).Path
    if (-not $Archive.StartsWith($backupRoot + '\', [StringComparison]::OrdinalIgnoreCase)) { throw 'Select an archive from the correct profile backup folder.' }
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $zip = [IO.Compression.ZipFile]::OpenRead($Archive)
    try {
        $saves = Join-Path $script:ProjectRoot "run\$Profile\saves"
        $suffix = '-restored-' + (Get-Date -Format 'yyyyMMdd-HHmmss-fff')
        $worlds = @($zip.Entries | ForEach-Object { ($_.FullName -split '[/\\]')[0] } | Select-Object -Unique)
        $targets = @{}
        foreach ($name in $worlds) {
            if (-not $name -or $name -in @('.', '..') -or $name.IndexOfAny([IO.Path]::GetInvalidFileNameChars()) -ge 0) { throw 'Invalid world folder in archive.' }
            $target = [IO.Path]::GetFullPath((Join-Path $saves ($name + $suffix)))
            if (Test-Path -LiteralPath $target) { throw "Restore target already exists: $target" }
            $targets[$name] = $target
        }
        # Check every destination before extracting anything. Existing worlds are never overwritten.
        foreach ($entry in $zip.Entries) {
            $parts = $entry.FullName -split '[/\\]', 2
            if ($parts.Count -lt 2) { continue }
            $target = $targets[$parts[0]]
            $file = [IO.Path]::GetFullPath((Join-Path $target $parts[1]))
            if (-not $file.StartsWith($target + '\', [StringComparison]::OrdinalIgnoreCase)) { throw 'Unsafe path inside backup archive.' }
        }
        foreach ($entry in $zip.Entries) {
            $parts = $entry.FullName -split '[/\\]', 2
            if ($parts.Count -lt 2 -or -not $entry.Name) { continue }
            $file = Join-Path $targets[$parts[0]] $parts[1]
            New-Item -ItemType Directory -Path (Split-Path $file) -Force | Out-Null
            [IO.Compression.ZipFileExtensions]::ExtractToFile($entry, $file, $false)
        }
        $targets.Values | ForEach-Object { Write-Host "Restored as a separate world: $_" }
    } finally { $zip.Dispose() }
} finally { $guard.Dispose() }
