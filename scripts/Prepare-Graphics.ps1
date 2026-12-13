param([Parameter(Mandatory=$true)][string]$GameDirectory)
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot/Graphics.ps1"
Install-GraphicsArtifacts
Initialize-GraphicsProfile $GameDirectory
Set-GraphicsRecovery $GameDirectory 'launching'
$dhVersion = ((Get-GraphicsLock).files | Where-Object { $_.project -eq "uCdwusMi" }).version
Write-Host "Graphics ready: Iris 1.11.7 / Sodium 0.9.2 / Complementary Reimagined r5.9.3 + Bliss 2.1.2 / DH $dhVersion / Lithium 0.26.2 / FerriteCore 9.0.0; $GameDirectory"
