#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
node --test tests/*.test.mjs
node tests/web.logic.cjs
python3 tests/static_checks.py
if command -v javac >/dev/null; then
 out="$(mktemp -d)";trap 'rm -rf "$out"' EXIT
 javac -d "$out" app/src/main/java/personal/jarvis/Command.java app/src/main/java/personal/jarvis/VoiceTurn.java tests/CommandTest.java tests/VoiceTurnTest.java
 java -cp "$out" personal.jarvis.CommandTest
 java -cp "$out" personal.jarvis.VoiceTurnTest
else
 echo "SKIP: javac not installed; native parser tests not run."
fi
if [[ "${RUN_BROWSER_E2E:-0}" == "1" ]]; then node tests/web.e2e.cjs;else echo "SKIP: real browser E2E (set RUN_BROWSER_E2E=1 and install Chromium/Playwright).";fi
