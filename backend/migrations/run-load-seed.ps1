param(
    [double]$Scale = 1.0,
    [int]$Threads = 4,
    [long]$Seed = 20261206,
    [switch]$Clean,
    [switch]$CleanAll,
    [switch]$CleanOnly,
    [switch]$VerifyOnly,
    [string]$Targets = "postgres,mongo,elastic",
    [switch]$SkipBuild,
    [Parameter(ValueFromRemainingArguments = $true)]
    [string[]]$ExtraArgs
)

$ErrorActionPreference = "Stop"

$MigrationsDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$SeederDir = Join-Path $MigrationsDir "data-seeder"
$PomPath = Join-Path $SeederDir "pom.xml"
$JarPath = Join-Path $SeederDir "target\kalyan-vedic-seeder.jar"

if (-not $SkipBuild -or -not (Test-Path $JarPath)) {
    Write-Host "[1/2] Building Kalyan Vedic Data Seeder..." -ForegroundColor Cyan
    & mvn -f $PomPath -o package -DskipTests
    if ($LASTEXITCODE -ne 0) {
        Write-Host "Offline Maven build incomplete; retrying with central resolution..." -ForegroundColor Yellow
        & mvn -f $PomPath package -DskipTests
        if ($LASTEXITCODE -ne 0) {
            throw "Failed to build kalyan-vedic-seeder.jar"
        }
    }
}

$javaArgs = @(
    "-Xms256m",
    "-Xmx1536m",
    "-jar", $JarPath,
    "--scale", "$Scale",
    "--threads", "$Threads",
    "--seed", "$Seed",
    "--targets", "$Targets"
)

if ($CleanOnly) {
    $javaArgs += @("--clean-only", "--clean-mode", $(if ($CleanAll) { "TRUNCATE_ALL" } else { "LOAD_ONLY" }), "--no-verify")
} elseif ($CleanAll) {
    $javaArgs += @("--clean", "--clean-mode", "TRUNCATE_ALL")
} elseif ($Clean) {
    $javaArgs += @("--clean", "--clean-mode", "LOAD_ONLY")
}

if ($VerifyOnly) {
    $javaArgs += "--verify-only"
}

if ($ExtraArgs) {
    $javaArgs += $ExtraArgs
}

Write-Host "[2/2] Executing Seeder: java $($javaArgs -join ' ')" -ForegroundColor Cyan
& java @javaArgs
exit $LASTEXITCODE
