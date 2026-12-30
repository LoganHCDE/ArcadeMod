#!/bin/sh
# Starts the Windows installer from a PowerShell 7 terminal. Run it on Windows with Git Bash:
# "sh tools/test-installer-pwsh7.sh". Set PWSH if pwsh.exe is not on the PATH.
set -eu

pwsh=${PWSH:-pwsh}
command -v "$pwsh" >/dev/null 2>&1 || { echo 'PowerShell 7 is needed for this test.' >&2; exit 2; }

root=$(cd "$(dirname "$0")/.." && pwd)
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
folder=$(cygpath -w "$work")

mkdir "$work/source" "$work/game"
echo jar >"$work/source/arcademod-forge-1.21.4-1.0.0.jar"
hash=$(sha256sum "$work/source/arcademod-forge-1.21.4-1.0.0.jar" | cut -d ' ' -f 1)

# The same tokens as the release task, for a download folder on this computer.
sed -e "s/@VERSION@/1.0.0/g" -e "s/@MINECRAFT_VERSION@/1.21.4/g" -e "s/@SHA256_FORGE@/$hash/g" \
	-e "s|@DOWNLOAD_URL@|file:///$(cygpath -m "$work")/source|g" "$root/installer/arcade-mod-installer.cmd" \
	| sed 's/\r*$/\r/' >"$work/installer.cmd"

"$pwsh" -NoProfile -Command "& '$folder\\installer.cmd' -Loader forge -Directory '$folder\\game' -Yes; exit \$LASTEXITCODE" </dev/null || true

if [ -f "$work/game/mods/arcademod-forge-1.21.4-1.0.0.jar" ]; then
	echo ok
else
	echo 'FAIL: not installed from PowerShell 7'
	exit 1
fi
