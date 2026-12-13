$ErrorActionPreference = 'Stop'

$gradle = Get-Command gradle -ErrorAction SilentlyContinue
if (-not $gradle) {
    Write-Error "Gradle is not installed or not on PATH. Install a compatible Gradle distribution, then rerun this script."
    exit 1
}

gradle wrapper --gradle-version 9.6.0 --distribution-type bin
if ($LASTEXITCODE -ne 0) {
    Write-Error "Gradle wrapper generation failed with exit code $LASTEXITCODE."
    exit $LASTEXITCODE
}
Write-Host "Gradle wrapper generated. Build with: .\gradlew.bat :app:assembleDebug"
