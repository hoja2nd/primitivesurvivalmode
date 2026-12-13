. "$PSScriptRoot\Common.ps1"
Set-ProjectBuildIsolation
$reports = Join-Path $script:ProjectRoot 'reports'
New-Item -ItemType Directory -Path $reports -Force | Out-Null
$log = Join-Path $reports 'validation.log'
try {
    & "$PSScriptRoot\Test-Art.ps1"
    & "$PSScriptRoot\Test-Tooling.ps1"
    & "$PSScriptRoot\Test-Graphics.ps1"
    Invoke-ProjectGradle -Tasks @('build') -Log $log
}
finally { & "$PSScriptRoot\Analyze-Logs.ps1" -LauncherLog $log }
