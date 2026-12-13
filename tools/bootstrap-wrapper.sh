#!/usr/bin/env bash
set -euo pipefail
if ! command -v gradle >/dev/null 2>&1; then
  echo "Gradle is not installed or not on PATH. Install a compatible Gradle distribution, then rerun." >&2
  exit 1
fi
gradle wrapper --gradle-version 9.6.0 --distribution-type bin
echo "Gradle wrapper generated. Build with: ./gradlew :app:assembleDebug"
