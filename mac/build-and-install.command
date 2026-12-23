#!/bin/bash
# Builds SuppA.apk from launcher/, copies it to windows/SuppA.apk,
# and installs it on the Shield via mac/install-suppa.command (with backups and safe a11y merging).
set -e
M="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(cd "$M/.." && pwd)"

echo "Building SuppA.apk…"
"$ROOT/launcher/build.sh"
cp "$ROOT/launcher/build/SuppA.apk" "$ROOT/windows/SuppA.apk"

exec "$M/install-suppa.command" "$ROOT/windows/SuppA.apk"
