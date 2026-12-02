$ErrorActionPreference = 'Stop'
$userHome = $env:USERPROFILE
if ([string]::IsNullOrWhiteSpace($userHome)) {
    $userHome = [Environment]::GetFolderPath([Environment+SpecialFolder]::UserProfile)
}
if ([string]::IsNullOrWhiteSpace($userHome)) {
    throw 'Could not determine the user home directory for Maven libraries.'
}

$base = Join-Path $userHome '.m2\repository\com\fasterxml\jackson\core'
$version = '2.18.3'
$desktopJar = @(
    (Join-Path $PSScriptRoot 'target\waterbus-desktop-0.1.0.jar'),
    (Join-Path $PSScriptRoot 'target\waterbus-desktop-updated.jar')
) | Where-Object { Test-Path -LiteralPath $_ } | Get-Item | Sort-Object LastWriteTimeUtc -Descending | Select-Object -First 1
if (-not $desktopJar) { throw 'Desktop JAR not found. Build the application first.' }
$classpath = @(
    $desktopJar.FullName,
    (Join-Path $base "jackson-databind\$version\jackson-databind-$version.jar"),
    (Join-Path $base "jackson-core\$version\jackson-core-$version.jar"),
    (Join-Path $base "jackson-annotations\$version\jackson-annotations-$version.jar")
)
$missing = $classpath | Where-Object { -not (Test-Path -LiteralPath $_) }
if ($missing) { throw "Missing build/dependency files: $($missing -join ', '). Run ..\..\backend\mvnw.cmd -f pom.xml package first." }
& java -cp ($classpath -join ';') vn.waterbus.desktop.app.WaterBusDesktop
