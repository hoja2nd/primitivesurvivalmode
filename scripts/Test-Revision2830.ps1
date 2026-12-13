param([ValidateSet('native','iris','build','edge')][string]$Mode='native',[switch]$Fresh)
. "$PSScriptRoot/Common.ps1"
Set-ProjectJava
$qaBuild=Join-Path $script:ProjectRoot ".local/qa2830-$Mode-build"
$qaCache=Join-Path $script:ProjectRoot ".local/qa2830-$Mode-project-cache"
if($Fresh -and $Mode -ne 'build'){
    $qaRoot=[IO.Path]::GetFullPath((Join-Path $qaBuild 'run/clientGameTest'))
    foreach($relative in @('saves/Primitive-Tutorial-Themed','config/primitive-survival-tutorial-v3.installed')){
        $target=[IO.Path]::GetFullPath((Join-Path $qaRoot $relative))
        if(-not $target.StartsWith($qaRoot+[IO.Path]::DirectorySeparatorChar,[StringComparison]::OrdinalIgnoreCase)){throw 'Unsafe room QA cleanup target.'}
        if(Test-Path -LiteralPath $target){Remove-Item -LiteralPath $target -Recurse -Force}
    }
}
$suite=if($Mode -eq 'build'){'tutorial2830build'}elseif($Mode -eq 'edge'){'revision2830edge'}else{'revision2830'}
$arguments=@('runClientGameTest','-p',$script:ProjectRoot,"-Pbeta1Test=$suite","-PverificationBuildDir=$qaBuild",'--project-cache-dir',$qaCache,'--console=plain')
if($Mode -eq 'iris'){$arguments+='-Pgraphics';. "$PSScriptRoot/Graphics.ps1";Initialize-GraphicsProfile (Join-Path $qaBuild 'run/clientGameTest')}
$log=Join-Path $script:ProjectRoot "reports/revision2830-client-$Mode.log"
& (Join-Path $env:JAVA_HOME 'bin/java.exe') '-Xmx64m' '-Xms64m' '-Dorg.gradle.internal.instrumentation.agent=false' '-jar' (Join-Path $script:ProjectRoot 'gradle/wrapper/gradle-wrapper.jar') @arguments *> $log
$result=$LASTEXITCODE;Get-Content -LiteralPath $log -Tail 14;exit $result
