#!/usr/bin/env bash
# The checks a change must pass: unit tests and web TV content validation. CI runs this before every release.
# Extra arguments go to Gradle:  scripts/check.sh --no-daemon
set -euo pipefail
cd "$(dirname "$0")/.."
node --test web/tools/content.test.mjs
./gradlew test --console=plain "$@"
