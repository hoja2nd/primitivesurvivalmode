param([string[]]$Arguments=@())
$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot -Parent
$candidates=@($env:PRIMITIVE_PYTHON,(Join-Path $env:USERPROFILE '.cache/codex-runtimes/codex-primary-runtime/dependencies/python/python.exe'),'python')
foreach($candidate in $candidates){
    if(-not $candidate){continue}
    $command=Get-Command $candidate -ErrorAction SilentlyContinue
    if(-not $command){continue}
    & $command.Source -c 'import PIL' 2>$null
    if($LASTEXITCODE -ne 0){continue}
    & $command.Source (Join-Path $root 'scripts/Generate-PixelArt.py') @Arguments
    if($LASTEXITCODE -ne 0){throw 'Direct pixel art generation/validation failed.'}
    return
}
throw 'Python 3 with Pillow is required. Set PRIMITIVE_PYTHON to its executable.'
