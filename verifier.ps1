param(
    [string]$JdkPath = $env:JAVA_HOME
)

$ErrorActionPreference = 'Stop'
$previousEncoding = [Console]::OutputEncoding

if ($JdkPath) {
    $compiler = Join-Path $JdkPath 'bin\javac.exe'
    $runtime = Join-Path $JdkPath 'bin\java.exe'
} else {
    $compilerCommand = Get-Command javac -ErrorAction SilentlyContinue
    if (-not $compilerCommand) {
        throw 'JDK 17+ introuvable. Configurez JAVA_HOME ou utilisez .\verifier.ps1 -JdkPath "chemin du JDK".'
    }
    $compiler = $compilerCommand.Source
    $runtime = Join-Path (Split-Path $compiler) 'java.exe'
}

if (-not (Test-Path -LiteralPath $compiler) -or -not (Test-Path -LiteralPath $runtime)) {
    throw 'Le chemin doit désigner un JDK complet contenant bin\javac.exe et bin\java.exe.'
}

$sourceDirectory = Join-Path $PSScriptRoot 'src\main\java'
$classesDirectory = Join-Path $PSScriptRoot 'target\classes'
$sources = @(Get-ChildItem -Recurse -File -LiteralPath $sourceDirectory -Filter '*.java' |
    ForEach-Object { $_.FullName })
if ($sources.Count -eq 0) {
    throw 'Aucune source Java trouvée.'
}

New-Item -ItemType Directory -Force -Path $classesDirectory | Out-Null
& $compiler --release 17 -encoding UTF-8 -d $classesDirectory @sources
if ($LASTEXITCODE -ne 0) {
    throw 'La compilation Java a échoué.'
}

try {
    [Console]::OutputEncoding = New-Object System.Text.UTF8Encoding($false)
    & $runtime '-Dfile.encoding=UTF-8' '-Dstdout.encoding=UTF-8' '-Dstderr.encoding=UTF-8' -cp $classesDirectory fr.td.Verifications
    if ($LASTEXITCODE -ne 0) {
        throw 'Les vérifications du domaine ont échoué.'
    }
} finally {
    [Console]::OutputEncoding = $previousEncoding
}
