#!/usr/bin/env bash
set -euo pipefail
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
base=app/src/main/java/io/github/d4vram369/museful
javac -Xlint:all -d "$tmp" "$base/CipherBox.java" "$base/Placement.java" "$base/BackupBox.java" "$base/Search.java" tests/HostChecks.java
java -cp "$tmp" io.github.d4vram369.museful.HostChecks
