param([ValidateSet('dev','survival','server')][string]$Profile='dev', [string[]]$LauncherLog)
. "$PSScriptRoot\Common.ps1"
$reportDir = Join-Path $script:ProjectRoot 'reports'
New-Item -ItemType Directory -Path $reportDir -Force | Out-Null
$sources = @()
$latest = Join-Path $script:ProjectRoot "run\$Profile\logs\latest.log"
if (Test-Path -LiteralPath $latest) { $sources += Get-Item -LiteralPath $latest }
$crashDir = Join-Path $script:ProjectRoot "run\$Profile\crash-reports"
if (Test-Path -LiteralPath $crashDir) { $sources += @(Get-ChildItem -LiteralPath $crashDir -Filter '*.txt' | Sort-Object LastWriteTime -Descending | Select-Object -First 1) }
foreach ($path in $LauncherLog) { if (Test-Path -LiteralPath $path) { $sources += Get-Item -LiteralPath $path } }
$lines = @('# Log analysis', '', "Profile: $Profile", "Generated: $(Get-Date -Format o)", '')
$rules = [ordered]@{
    'UnsupportedClassVersionError|requires Java|invalid source release' = 'Java mismatch: launch with scripts/Launch.ps1 (JDK 25).'
    'Mixin.*(failed|error)|InvalidMixinException|InjectionError' = 'Mixin incompatibility: inspect the first caused-by and verify Minecraft 26.3 method signatures.'
    'OutOfMemoryError' = 'Memory exhausted: inspect heap usage and Gradle/client memory settings.'
    'Failed to download|Could not resolve|UnknownHostException|SSLHandshakeException' = 'Dependency/network failure: retry after checking connectivity. Versions must remain pinned.'
    'session.lock|already locked|already running' = 'World/client is in use: close the existing instance; do not delete session.lock.'
    'JsonParseException|MalformedJsonException|Failed to.*recipe|Unknown.*item' = 'Data validation failed: inspect recipe IDs, counts and tool functions, then reload.'
}
foreach ($source in $sources) {
    $body = Get-Content -LiteralPath $source.FullName -Raw
    $lines += "## $($source.FullName)"
    foreach ($rule in $rules.GetEnumerator()) { if ($body -match $rule.Key) { $lines += "- $($rule.Value)" } }
    $matches = @($body -split '\r?\n' | Select-String -Pattern 'ERROR|FATAL|Caused by:|Exception|FAILURE:|error:' | Select-Object -Last 30)
    $lines += @('', '```text') + @($matches | ForEach-Object { $_.Line }) + @('```', '')
}
if ($sources.Count -eq 0) { $lines += 'No log files have been generated yet.' }
$out = Join-Path $reportDir "latest-$Profile.md"
$lines | Set-Content -LiteralPath $out -Encoding UTF8
Write-Host "Analysis: $out"
