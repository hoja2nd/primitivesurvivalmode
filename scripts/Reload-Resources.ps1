. "$PSScriptRoot\Common.ps1"
$reports = Join-Path $script:ProjectRoot 'reports'
New-Item -ItemType Directory -Path $reports -Force | Out-Null
Invoke-ProjectGradle -Tasks @('processResources', 'processClientResources') -Log (Join-Path $reports 'resources.log')
Write-Host 'Resources updated. Use F3+T for textures/translations; /reload for server recipe/tag data. Java, mixins, registrations and world generation require a restart.'
