. "$PSScriptRoot\Common.ps1"
Set-ProjectBuildIsolation
$reports = Join-Path $script:ProjectRoot 'reports'
New-Item -ItemType Directory -Path $reports -Force | Out-Null
Invoke-ProjectGradle -Tasks @('clean', 'releaseJar') -Log (Join-Path $reports 'release.log')
& "$PSScriptRoot\Package-EarthDependencies.ps1"
& "$PSScriptRoot\Package-Graphics.ps1"
Write-Host 'Install dist/mods/*.jar together (Fabric 26.3 + Fabric API required).'
