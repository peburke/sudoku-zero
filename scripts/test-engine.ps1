$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path $PSScriptRoot -Parent
Push-Location $projectRoot
try {
    $javaRoot = $env:JAVA_HOME
    if (-not $javaRoot) { $javaRoot = 'C:/Program Files/Android/Android Studio1/jbr' }
    New-Item -ItemType Directory -Force tests/build | Out-Null
    & "$javaRoot/bin/javac.exe" -d tests/build app/src/main/java/ca/pburke/sudokuzero/Sudoku.java app/src/main/java/ca/pburke/sudokuzero/Game.java tests/EngineTest.java
    if ($LASTEXITCODE -ne 0) { throw 'Test compilation failed' }
    & "$javaRoot/bin/java.exe" -cp tests/build ca.pburke.sudokuzero.EngineTest
    if ($LASTEXITCODE -ne 0) { throw 'Engine tests failed' }
} finally { Pop-Location }
