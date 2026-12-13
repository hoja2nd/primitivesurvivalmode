# Compatibility entry point. High-resolution source sampling has been retired.
param([string[]]$Items=@())
$arguments=@('--category','item')
if($Items.Count -gt 0){$arguments+=@('--items')+$Items}
& "$PSScriptRoot/PixelArt.ps1" -Arguments $arguments
