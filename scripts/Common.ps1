Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$script:ProjectRoot = Split-Path $PSScriptRoot -Parent

function Set-ProjectBuildIsolation([string]$Purpose = 'verification', [switch]$Force) {
    if ($Purpose -notmatch '^[a-z0-9-]+$') { throw 'Invalid build isolation purpose.' }
    if ($Force -or -not $env:PRIMITIVE_BUILD_DIRECTORY) {
        $env:PRIMITIVE_BUILD_DIRECTORY = Join-Path $script:ProjectRoot ".local/$Purpose-build"
    }
    if ($Force -or -not $env:PRIMITIVE_GRADLE_PROJECT_CACHE) {
        $env:PRIMITIVE_GRADLE_PROJECT_CACHE = Join-Path $script:ProjectRoot ".local/$Purpose-project-cache"
    }
}

function Set-ProjectJava {
    $candidates = @()
    if ($env:PRIMITIVE_JAVA_HOME) { $candidates += $env:PRIMITIVE_JAVA_HOME }
    if ($env:JAVA_HOME) { $candidates += $env:JAVA_HOME }
    foreach ($base in @("$env:LOCALAPPDATA\Programs\Eclipse Adoptium", "$env:ProgramFiles\Eclipse Adoptium", "$env:ProgramFiles\Java", "$script:ProjectRoot\.local\jdk")) {
        if (Test-Path -LiteralPath $base) {
            $candidates += @(Get-ChildItem -LiteralPath $base -Directory | Sort-Object Name -Descending | Select-Object -ExpandProperty FullName)
        }
    }
    foreach ($candidate in ($candidates | Select-Object -Unique)) {
        $javac = Join-Path $candidate 'bin\javac.exe'
        if (Test-Path -LiteralPath $javac) {
            $version = & $javac -version 2>&1 | Out-String
            if ($version -match 'javac 25(?:\.|\s)') {
                $env:JAVA_HOME = $candidate
                $env:Path = "$candidate\bin;$env:Path"
                return
            }
        }
    }
    throw 'JDK 25 was not found. Set PRIMITIVE_JAVA_HOME to an installed JDK 25 directory.'
}

function Enter-ProfileLock([string]$Profile) {
    $dir = Join-Path $script:ProjectRoot '.local'
    New-Item -ItemType Directory -Path $dir -Force | Out-Null
    try {
        return [IO.File]::Open((Join-Path $dir "$Profile.lock"), 'OpenOrCreate', 'ReadWrite', 'None')
    } catch {
        throw "The $Profile client or backup is already running. Close the game before retrying."
    }
}

function Invoke-ProjectGradle([string[]]$Tasks, [string]$Log) {
    Set-ProjectJava
    & "$PSScriptRoot\Build-EarthEngines.ps1"
    Push-Location $script:ProjectRoot
    try {
        $previous = $ErrorActionPreference
        try {
            # Windows PowerShell wraps native stderr as ErrorRecord, including harmless JVM warnings.
            $ErrorActionPreference = 'Continue'
            $isolation = @()
            if ($env:PRIMITIVE_GRADLE_PROJECT_CACHE) { $isolation += @('--project-cache-dir',$env:PRIMITIVE_GRADLE_PROJECT_CACHE) }
            if ($env:PRIMITIVE_BUILD_DIRECTORY) { $isolation += "-PverificationBuildDir=$env:PRIMITIVE_BUILD_DIRECTORY" }
            & (Join-Path $script:ProjectRoot 'gradlew.bat') @Tasks @isolation --console=plain --stacktrace 2>&1 | Tee-Object -FilePath $Log | Out-Host
            $code = $LASTEXITCODE
        } finally { $ErrorActionPreference = $previous }
        if ($code -ne 0) { throw "Gradle failed (exit $code). See $Log" }
    } finally { Pop-Location }
}
