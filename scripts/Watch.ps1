. "$PSScriptRoot\Common.ps1"
Write-Host 'Watching source and build configuration. Ctrl+C to stop.'
$last = ''
while ($true) {
    $inputs = @(Get-ChildItem -LiteralPath (Join-Path $script:ProjectRoot 'src') -File -Recurse)
    $inputs += @(Get-ChildItem -LiteralPath $script:ProjectRoot -File | Where-Object { $_.Name -match '\.gradle$|gradle.properties' })
    $stamp = ($inputs | Sort-Object FullName | ForEach-Object { "$($_.FullName):$($_.LastWriteTimeUtc.Ticks):$($_.Length)" }) -join '|'
    if ($stamp -ne $last) {
        $last = $stamp
        try { & "$PSScriptRoot\Validate.ps1" } catch { Write-Warning $_ }
    }
    Start-Sleep -Seconds 2
}
