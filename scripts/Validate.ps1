. "$PSScriptRoot\Common.ps1"
Set-ProjectBuildIsolation
$reports = Join-Path $script:ProjectRoot 'reports'
New-Item -ItemType Directory -Path $reports -Force | Out-Null
$log = Join-Path $reports 'validation.log'
try {
    & "$PSScriptRoot\Test-Art.ps1"
    Set-ProjectJava
    & "$env:JAVA_HOME/bin/java.exe" "-Dproject.root=$script:ProjectRoot" "$PSScriptRoot/HearthAnimation.java" --check
    if ($LASTEXITCODE -ne 0) { throw 'Hearth animation verification failed.' }
    & "$PSScriptRoot\Test-Tooling.ps1"
    & "$PSScriptRoot\Test-Graphics.ps1"
    Invoke-ProjectGradle -Tasks @('build') -Log $log
}
finally { & "$PSScriptRoot\Analyze-Logs.ps1" -LauncherLog $log }
