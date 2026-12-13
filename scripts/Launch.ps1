param([ValidateSet('dev','survival')][string]$Profile='dev', [switch]$SmokeTest, [switch]$BasicGraphics, [switch]$RetryGraphics, [switch]$FullValidation)
. "$PSScriptRoot\Common.ps1"
. "$PSScriptRoot\Graphics.ps1"
$guard = $null
$exitCode = 0
$reportDir = Join-Path $script:ProjectRoot 'reports'
New-Item -ItemType Directory -Path $reportDir -Force | Out-Null
$log = Join-Path $reportDir "launch-$Profile-$(Get-Date -Format 'yyyyMMdd-HHmmss').log"
[IO.File]::WriteAllText($log, "Starting Minecraft 26.3 ($Profile). Preparing world backup...`r`n", [Text.UTF8Encoding]::new($false))
Write-Host "Starting Minecraft 26.3 ($Profile). Launcher log: $log"
try {
    $guard = Enter-ProfileLock $Profile
    # Only this locked play profile writes these classes/resources while its game runs.
    Set-ProjectBuildIsolation -Purpose "play-$Profile" -Force
    & "$PSScriptRoot\Backup-Worlds.ps1" -Profile $Profile -LockHeld -IfChanged
    if ($FullValidation) {
        Write-Host 'Running the requested full validation before Minecraft 26.3...'
        Invoke-ProjectGradle -Tasks @('check', 'classes', 'clientClasses') -Log $log
    }
    $task = if ($Profile -eq 'dev') { 'runClient' } else { 'runSurvival' }
    Write-Host "Starting $Profile profile with incremental compilation. Saves: run/$Profile/saves"
    $runTasks = @($task)
    if ($SmokeTest) { $runTasks += '-PsmokeTest' }
    $gameDirectory = Join-Path $script:ProjectRoot "run/$Profile"
    $enhanced = -not $BasicGraphics -and ($RetryGraphics -or (Get-GraphicsRecovery $gameDirectory) -eq 'ready')
    if (-not $enhanced -and -not $BasicGraphics) { Write-Warning 'Graphics startup recovery is active for this build. Use -RetryGraphics to try Iris/Distant Horizons again.' }
    if ($enhanced) {
        try { Install-GraphicsArtifacts; Initialize-GraphicsProfile $gameDirectory }
        catch { Write-Warning "Graphics setup unavailable; starting with the original renderer. $_"; $enhanced = $false }
    }
    Invoke-GraphicsLaunch $gameDirectory $enhanced {
        param($withGraphics)
        $tasks = @($runTasks)
        if ($withGraphics) { $tasks += '-Pgraphics' }
        $suffix = if ($withGraphics) { '-graphics-game.log' } else { '-game.log' }
        Invoke-ProjectGradle -Tasks $tasks -Log ($log -replace '\.log$', $suffix)
    }
} catch {
    Write-Host $_.Exception.Message -ForegroundColor Red
    # Keep startup failures even before Gradle runs, without mixing UTF-8 with its UTF-16 log.
    [IO.File]::WriteAllText(($log -replace '\.log$', '-launcher-error.log'), ($_ | Out-String), [Text.UTF8Encoding]::new($false))
    $exitCode = 1
} finally {
    & "$PSScriptRoot\Analyze-Logs.ps1" -Profile $Profile -LauncherLog @($log, ($log -replace '\.log$', '-graphics-game.log'), ($log -replace '\.log$', '-game.log'), ($log -replace '\.log$', '-launcher-error.log'))
    if ($guard) {
        try { & "$PSScriptRoot\Backup-Worlds.ps1" -Profile $Profile -LockHeld -IfChanged } catch { Write-Warning "Post-run backup failed: $_"; $exitCode = 1 }
        $guard.Dispose()
    }
}
exit $exitCode
