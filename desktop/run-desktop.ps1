$ErrorActionPreference = 'Stop'

$desktopProject = Join-Path $PSScriptRoot 'waterbus-swing'
$mavenWrapper = Join-Path $PSScriptRoot '..\backend\mvnw.cmd'

if (-not (Test-Path -LiteralPath $mavenWrapper)) {
    throw "Maven Wrapper not found: $mavenWrapper"
}

Push-Location $desktopProject
try {
    & $mavenWrapper -f pom.xml package
    if ($LASTEXITCODE -ne 0) {
        throw "WaterBus Desktop build failed (exit code $LASTEXITCODE)."
    }

    & (Join-Path $desktopProject 'run.ps1')
    if ($LASTEXITCODE -ne 0) {
        throw "Could not start WaterBus Desktop (exit code $LASTEXITCODE)."
    }
}
finally {
    Pop-Location
}
