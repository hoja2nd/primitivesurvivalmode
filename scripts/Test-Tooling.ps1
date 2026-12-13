. "$PSScriptRoot\Common.ps1"
$tokens = $null
$parseErrors = $null
foreach ($file in (Get-ChildItem -LiteralPath $PSScriptRoot -Filter '*.ps1')) {
    # Parse the repository's UTF-8 consistently in Windows PowerShell 5.1 and PowerShell 7.
    $null = [Management.Automation.Language.Parser]::ParseInput([IO.File]::ReadAllText($file.FullName), $file.FullName, [ref]$tokens, [ref]$parseErrors)
    if ($parseErrors.Count) { throw ($parseErrors | Out-String) }
}
$testParent = [IO.Path]::GetFullPath((Join-Path $script:ProjectRoot '.local\tooling-tests'))
$fixture = Join-Path $testParent ([Guid]::NewGuid().ToString('N'))
$fixtureScripts = Join-Path $fixture 'scripts'
New-Item -ItemType Directory -Path $fixtureScripts -Force | Out-Null
foreach ($name in @('Common.ps1','Backup-Worlds.ps1','Restore-Worlds.ps1','Analyze-Logs.ps1','Launch.ps1','Graphics.ps1')) {
    Copy-Item -LiteralPath (Join-Path $PSScriptRoot $name) -Destination (Join-Path $fixtureScripts $name)
}
try {
    $savedBuild = $env:PRIMITIVE_BUILD_DIRECTORY
    $savedCache = $env:PRIMITIVE_GRADLE_PROJECT_CACHE
    try {
        $env:PRIMITIVE_BUILD_DIRECTORY = $null
        $env:PRIMITIVE_GRADLE_PROJECT_CACHE = $null
        Set-ProjectBuildIsolation
        $verificationBuild = $env:PRIMITIVE_BUILD_DIRECTORY
        $verificationCache = $env:PRIMITIVE_GRADLE_PROJECT_CACHE
        if ($verificationBuild -eq (Join-Path $script:ProjectRoot 'build') -or $verificationCache -eq (Join-Path $script:ProjectRoot '.gradle')) { throw 'Validation uses the live ordinary build.' }
        Set-ProjectBuildIsolation -Purpose play-survival -Force
        if ($env:PRIMITIVE_BUILD_DIRECTORY -eq $verificationBuild -or $env:PRIMITIVE_GRADLE_PROJECT_CACHE -eq $verificationCache) { throw 'Play and verification outputs overlap.' }
        $survivalBuild = $env:PRIMITIVE_BUILD_DIRECTORY
        Set-ProjectBuildIsolation -Purpose play-dev -Force
        if ($env:PRIMITIVE_BUILD_DIRECTORY -eq $survivalBuild) { throw 'Two play profiles share mutable outputs.' }
        Set-ProjectBuildIsolation
        if ($env:PRIMITIVE_BUILD_DIRECTORY -ne (Join-Path $script:ProjectRoot '.local/play-dev-build')) { throw 'Explicit isolation overrides were lost.' }
    } finally {
        $env:PRIMITIVE_BUILD_DIRECTORY = $savedBuild
        $env:PRIMITIVE_GRADLE_PROJECT_CACHE = $savedCache
    }
    $world = Join-Path $fixture 'run\dev\saves\fixture-world'
    New-Item -ItemType Directory -Path $world -Force | Out-Null
    [IO.File]::WriteAllText((Join-Path $world 'level.dat'), 'offline fixture data')
    $unicodeName = [string]::Concat([char]0xC778, [char]0xC0BC) + '.dat'
    [IO.File]::WriteAllText((Join-Path $world $unicodeName), 'unicode fixture data')
    $hiddenPath = Join-Path $world 'hidden.dat'
    [IO.File]::WriteAllText($hiddenPath, 'hidden fixture data')
    [IO.File]::SetAttributes($hiddenPath, 'Hidden')
    $null = New-Item -ItemType Directory -Path (Join-Path $world 'empty')
    $originalHash = (Get-FileHash -LiteralPath (Join-Path $world 'level.dat')).Hash
    $session = [IO.File]::Open((Join-Path $world 'session.lock'), 'OpenOrCreate', 'ReadWrite', 'None')
    try {
        $refused = $false
        try { & (Join-Path $fixtureScripts 'Backup-Worlds.ps1') } catch { $refused = $true }
        if (-not $refused) { throw 'Backup incorrectly accepted a locked world.' }
    } finally { $session.Dispose() }
    & (Join-Path $fixtureScripts 'Backup-Worlds.ps1')
    $firstArchive = Get-ChildItem -LiteralPath (Join-Path $fixture 'backups\dev') -Filter '*.zip' | Select-Object -First 1
    $firstZip = [IO.Compression.ZipFile]::OpenRead($firstArchive.FullName)
    try {
        foreach ($entry in @('fixture-world/hidden.dat', "fixture-world/$unicodeName", 'fixture-world/empty/')) {
            if ($firstZip.Entries.FullName -notcontains $entry) { throw "Backup omitted a saved path: $entry" }
        }
    } finally { $firstZip.Dispose() }
    & (Join-Path $fixtureScripts 'Restore-Worlds.ps1')
    $restored = Get-ChildItem -LiteralPath (Split-Path $world) -Directory -Filter 'fixture-world-restored-*' | Select-Object -First 1
    if (-not $restored -or (Get-FileHash -LiteralPath (Join-Path $restored.FullName 'level.dat')).Hash -ne $originalHash) { throw 'Restored data differs from the original.' }
    if ([IO.File]::ReadAllText((Join-Path $restored.FullName $unicodeName)) -ne 'unicode fixture data' -or [IO.File]::ReadAllText((Join-Path $restored.FullName 'hidden.dat')) -ne 'hidden fixture data') { throw 'Restore lost Unicode or hidden saved files.' }
    if ((Get-FileHash -LiteralPath (Join-Path $world 'level.dat')).Hash -ne $originalHash) { throw 'Restore modified the original world.' }
    # Launcher reuse must prove both saved content and the complete archive are unchanged.
    & (Join-Path $fixtureScripts 'Backup-Worlds.ps1') -IfChanged
    $backupCount = @(Get-ChildItem -LiteralPath (Join-Path $fixture 'backups\dev') -Filter '*.zip').Count
    [IO.File]::WriteAllText((Join-Path $fixture 'backups\dev\99999999-incomplete.zip.partial'), 'interrupted backup')
    & (Join-Path $fixtureScripts 'Backup-Worlds.ps1') -IfChanged
    if (@(Get-ChildItem -LiteralPath (Join-Path $fixture 'backups\dev') -Filter '*.zip').Count -ne $backupCount) { throw 'Unchanged saves did not reuse their verified backup.' }
    $dataPath = Join-Path $world 'level.dat'
    $savedTime = (Get-Item -LiteralPath $dataPath).LastWriteTimeUtc
    [IO.File]::WriteAllText($dataPath, 'changed fixture data')
    [IO.File]::SetLastWriteTimeUtc($dataPath, $savedTime)
    & (Join-Path $fixtureScripts 'Backup-Worlds.ps1') -IfChanged
    if (@(Get-ChildItem -LiteralPath (Join-Path $fixture 'backups\dev') -Filter '*.zip').Count -ne ($backupCount + 1)) { throw 'Backup reuse missed a same-size edit with a preserved timestamp.' }
    $lastArchive = Get-ChildItem -LiteralPath (Join-Path $fixture 'backups\dev') -Filter '*.zip' | Sort-Object Name -Descending | Select-Object -First 1
    $stream = [IO.File]::Open($lastArchive.FullName, 'Append')
    try { $stream.WriteByte(0) } finally { $stream.Dispose() }
    & (Join-Path $fixtureScripts 'Backup-Worlds.ps1') -IfChanged
    if (@(Get-ChildItem -LiteralPath (Join-Path $fixture 'backups\dev') -Filter '*.zip').Count -ne ($backupCount + 2)) { throw 'Launcher reused an altered archive.' }
    [IO.File]::Delete($dataPath)
    & (Join-Path $fixtureScripts 'Backup-Worlds.ps1') -IfChanged
    if (@(Get-ChildItem -LiteralPath (Join-Path $fixture 'backups\dev') -Filter '*.zip').Count -ne ($backupCount + 3)) { throw 'Backup reuse missed a deleted file.' }
    $malicious = Join-Path $fixture 'backups\dev\unsafe.zip'
    $zip = [IO.Compression.ZipFile]::Open($malicious, 'Create')
    $null = $zip.CreateEntry('fixture-world/../../escape.txt')
    $zip.Dispose()
    $refused = $false
    try { & (Join-Path $fixtureScripts 'Restore-Worlds.ps1') -Archive $malicious } catch { $refused = $true }
    if (-not $refused) { throw 'Restore did not reject path traversal.' }
    $log = Join-Path $fixture 'synthetic.log'
    [IO.File]::WriteAllText($log, 'Caused by: java.lang.UnsupportedClassVersionError: fixture')
    & (Join-Path $fixtureScripts 'Analyze-Logs.ps1') -LauncherLog $log
    if ([IO.File]::ReadAllText((Join-Path $fixture 'reports\latest-dev.md')) -notmatch 'Java mismatch') { throw 'Log analysis did not recognize a Java mismatch.' }
    $profileLock = [IO.File]::Open((Join-Path $fixture '.local\dev.lock'), 'OpenOrCreate', 'ReadWrite', 'None')
    try {
        & (Get-Process -Id $PID).Path -NoProfile -ExecutionPolicy Bypass -File (Join-Path $fixtureScripts 'Launch.ps1') -Profile dev -SmokeTest
        if ($LASTEXITCODE -ne 1) { throw 'Launcher accepted an occupied profile.' }
        $startupError = Get-ChildItem -LiteralPath (Join-Path $fixture 'reports') -Filter '*-launcher-error.log' | Select-Object -First 1
        if (-not $startupError -or [IO.File]::ReadAllText($startupError.FullName) -notmatch 'already running' -or [IO.File]::ReadAllText((Join-Path $fixture 'reports\latest-dev.md')) -notmatch 'World/client is in use') { throw 'Pre-Gradle launcher failure was not preserved and diagnosed.' }
    } finally { $profileLock.Dispose() }
    # Exercise the real launcher in a disposable profile; record Gradle requests without booting a user's game.
    [IO.File]::AppendAllText((Join-Path $fixtureScripts 'Common.ps1'), @'

function Invoke-ProjectGradle([string[]]$Tasks, [string]$Log) {
    [IO.File]::AppendAllText((Join-Path $script:ProjectRoot 'gradle-calls.txt'), (($Tasks -join '|') + [Environment]::NewLine))
    [IO.File]::WriteAllText($Log, 'Fixture Gradle launch')
    if (Test-Path -LiteralPath (Join-Path $script:ProjectRoot 'fail-compile')) { throw 'Fixture compilation failed before game startup' }
}
'@)
    $calls = Join-Path $fixture 'gradle-calls.txt'
    & (Get-Process -Id $PID).Path -NoProfile -ExecutionPolicy Bypass -File (Join-Path $fixtureScripts 'Launch.ps1') -Profile dev -SmokeTest -BasicGraphics
    if ($LASTEXITCODE -ne 0 -or [IO.File]::ReadAllLines($calls).Count -ne 1 -or [IO.File]::ReadAllLines($calls)[0] -ne 'runClient|-PsmokeTest') { throw 'Fast startup must use one incremental client launch without the full test suite.' }
    [IO.File]::WriteAllText($calls, '')
    & (Get-Process -Id $PID).Path -NoProfile -ExecutionPolicy Bypass -File (Join-Path $fixtureScripts 'Launch.ps1') -Profile dev -SmokeTest -BasicGraphics -FullValidation
    $fullCalls = [IO.File]::ReadAllLines($calls)
    if ($LASTEXITCODE -ne 0 -or $fullCalls.Count -ne 2 -or $fullCalls[0] -ne 'check|classes|clientClasses' -or $fullCalls[1] -ne 'runClient|-PsmokeTest') { throw 'Explicit full validation must still run before starting the client.' }
    [IO.File]::WriteAllText($calls, '')
    [IO.File]::WriteAllText((Join-Path $fixture 'fail-compile'), 'fixture')
    & (Get-Process -Id $PID).Path -NoProfile -ExecutionPolicy Bypass -File (Join-Path $fixtureScripts 'Launch.ps1') -Profile dev -SmokeTest -BasicGraphics
    if ($LASTEXITCODE -ne 1 -or [IO.File]::ReadAllLines($calls).Count -ne 1) { throw 'A failed incremental compilation must abort startup and preserve the error.' }
    Write-Host 'Tooling checks passed: parsing, locked-world refusal, backup/restore identity, original preservation, content-verified backup reuse, same-size edits/deletions, altered archives, interrupted backup exclusion, path traversal rejection, log diagnosis, one-pass incremental startup, optional full validation and compile-failure abort.'
} finally {
    # Delete only the fresh, verified test fixture; real run/ and backups/ are outside this subtree.
    $resolvedFixture = [IO.Path]::GetFullPath($fixture)
    if (-not $resolvedFixture.StartsWith($testParent + '\', [StringComparison]::OrdinalIgnoreCase)) { throw 'Invalid fixture cleanup target.' }
    if (Test-Path -LiteralPath $resolvedFixture) { Remove-Item -LiteralPath $resolvedFixture -Recurse -Force }
}
