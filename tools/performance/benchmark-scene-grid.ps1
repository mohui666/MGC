param(
    [Parameter(Mandatory=$true)][string]$JavaHome,
    [string]$BaselineJar = 'grasscutter-7.2.0.jar',
    [string]$CacheFile = 'cache/scene3_grid.json',
    [int]$Warmups = 3,
    [int]$Rounds = 9,
    [ValidateSet('original','fixed-java','rust')][string[]]$Modes = @('original','fixed-java','rust'),
    [string]$OutputDirectory = 'local/scene-grid-benchmark'
)
$ErrorActionPreference = 'Stop'
$projectDirectory = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
Set-Location -LiteralPath $projectDirectory
$java = Join-Path $JavaHome 'bin/java.exe'
$javac = Join-Path $JavaHome 'bin/javac.exe'
$common = Join-Path $projectDirectory 'build/scene-grid-benchmark/common'
$fixed = Join-Path $projectDirectory 'build/scene-grid-benchmark/fixed'
$fixedPackage = Join-Path $fixed 'emu/grasscutter/game/world'
New-Item -ItemType Directory -Path $common,$fixedPackage,$OutputDirectory -Force | Out-Null
Copy-Item -LiteralPath 'build/classes/java/main/emu/grasscutter/game/world/GridPosition.class' -Destination $fixedPackage
& $javac -encoding UTF-8 -cp $BaselineJar -d $common `
    'src/main/java/emu/grasscutter/utils/NativeSceneGrid.java' 'tools/performance/SceneGridBenchmark.java'
if ($LASTEXITCODE -ne 0) { throw 'Benchmark compilation failed' }
$library = (Resolve-Path -LiteralPath 'native/scene-grid/target/release/mgc_scene_grid.dll').Path
foreach ($mode in $Modes) {
    $classpath = "$common;$BaselineJar"
    if ($mode -ne 'original') { $classpath = "$fixed;$classpath" }
    $arguments = @('-Xms512m','-Xmx2g',"-Dastaps.rustSceneGrid=$library",'-cp',$classpath,
        'SceneGridBenchmark',$mode,$CacheFile,$Warmups,$Rounds)
    & $java @arguments | Tee-Object -FilePath (Join-Path $OutputDirectory "$mode.csv")
    if ($LASTEXITCODE -ne 0) { throw "Benchmark failed: $mode" }
}
