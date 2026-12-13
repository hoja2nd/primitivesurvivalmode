$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$candidates = @($env:PRIMITIVE_PYTHON,(Join-Path $env:USERPROFILE '.cache/codex-runtimes/codex-primary-runtime/dependencies/python/python.exe'),'python')
foreach ($candidate in $candidates) {
    if (-not $candidate) { continue }
    $command = Get-Command $candidate -ErrorAction SilentlyContinue
    if (-not $command) { continue }
    & $command.Source (Join-Path $root 'scripts/Build-GraphicsPack.py')
    if ($LASTEXITCODE -ne 0) { throw 'Graphics Modrinth pack failed.' }
    return
}
throw 'Python 3 is required for the Modrinth pack. Set PRIMITIVE_PYTHON to its executable.'
