#!/bin/sh
# Installs into folders with special names. Run with sh tools/test-installer-checksums.sh
set -eu

root=$(cd "$(dirname "$0")/.." && pwd)
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
cd "$work"
mkdir bin
echo jar >good
echo damaged >bad
if command -v sha256sum >/dev/null 2>&1; then hash=$(sha256sum <good | cut -d ' ' -f 1)
else hash=$(shasum -a 256 <good | cut -d ' ' -f 1)
fi
sed -e "s/@SHA256_FORGE@/$hash/g" -e 's/@MINECRAFT_VERSION@/1.21.4/g' -e 's/@VERSION@/2.0.0/g' \
	"$root/installer/arcade-mod-installer.sh" >sha256sum.sh
# The same installer on a system without sha256sum.
sed 's/command -v sha256sum/false/' sha256sum.sh >shasum.sh

# Serves a local file instead of a download, and counts the calls.
echo '#!/bin/sh
echo call >>calls
cat "$download"' >bin/curl
chmod +x bin/curl
PATH=$PWD/bin:$PATH
export PATH download

old=arcademod-forge-1.21.4-1.0.0.jar
new=arcademod-forge-1.21.4-2.0.0.jar
backslash='back\slash'
newline='line
break'
failed=0
check () {
	if [ "$2" = "$3" ]; then echo "ok   $tool, $name: $1"
	else echo "FAIL $tool, $name: $1"; failed=1
	fi
}
install () {
	status=0
	: >calls
	sh "$tool.sh" --loader forge --directory "$game" --yes >log 2>&1 || status=$?
}

for tool in sha256sum shasum; do
	command -v "$tool" >/dev/null 2>&1 || { echo "skip $tool, it is not installed"; continue; }
	for name in plain backslash newline; do
		case $name in
			plain) game=$tool-plain ;;
			backslash) game=$tool-$backslash ;;
			newline) game=$tool-$newline ;;
		esac
		mkdir -p "$game/mods"
		echo old >"$game/mods/$old"

		download=bad
		install
		check 'refuses a damaged download' "$status $(cat "$game/mods/$old") $(ls "$game/mods")" "1 old $old"
		download=good
		install
		check 'installs a good download' "$status $(ls "$game/mods")" "0 $new"
		install
		check 'keeps the right file' "$status $(wc -l <calls | tr -d ' ')" '0 0'
		echo changed >"$game/mods/$new"
		install
		check 'replaces a wrong file' "$status $(cat "$game/mods/$new" 2>/dev/null)" '0 jar'
	done
done
exit "$failed"
