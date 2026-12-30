#!/bin/sh
# Run with sh tools/test-installer-rollback.sh. INSTALLER_SHELL picks the shell that runs the installer.
# A failed installation must leave the mods folder as it was, also when it fails while old files are renamed.
set -eu

root=$(cd "$(dirname "$0")/.." && pwd)
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
cd "$work"
# Makes ln create links in Git Bash instead of copies. Other systems ignore it.
MSYS=winsymlinks:sys
export MSYS

echo jar >download
if command -v sha256sum >/dev/null 2>&1; then hash=$(sha256sum download | cut -d ' ' -f 1)
else hash=$(shasum -a 256 download | cut -d ' ' -f 1)
fi
sed -e "s/@SHA256_FABRIC@/$hash/g" -e "s/@SHA256_QUILT@/$hash/g" -e "s/@FABRIC_API_SHA256@/$hash/g" \
	-e 's/@MINECRAFT_VERSION@/1.21.4/g' -e 's/@FABRIC_API_VERSION@/0.119.4+1.21.4/g' \
	-e 's/@VERSION@/1.0.0/g' "$root/installer/arcade-mod-installer.sh" >install.sh

# Serve the same local file for both downloads. mv fails on the chosen rename to a .disabled name.
mkdir bin
echo '#!/bin/sh
cat download' >bin/curl
real_mv=$(command -v mv)
export real_mv
cat >bin/mv <<'EOF'
#!/bin/sh
case "$2" in
*.disabled*)
	echo x >>renames
	if [ "$(($(wc -l <renames)))" -eq "$fail_at" ]; then
		[ "$fail_after" = false ] || "$real_mv" "$@"
		echo 'simulated I/O error' >&2
		exit 1
	fi ;;
*.jar)
	case "$1" in
	*.disabled*) [ "$stuck" = false ] || { echo 'simulated I/O error' >&2; exit 1; } ;;
	esac ;;
esac
exec "$real_mv" "$@"
EOF
chmod +x bin/curl bin/mv
PATH=$PWD/bin:$PATH
export PATH fail_at fail_after stuck

a=fabric-api-0.110.0+1.21.4.jar
b=fabric-api-0.115.0+1.21.4.jar
c=fabric-api-0.119.0+1.21.4.jar
old_mod=arcademod-fabric-1.21.4-0.9.0.jar

# Prints every entry of the mods folder with its content or link target.
snapshot () {
	for entry in "$mods"/* "$mods"/.[!.]*; do
		if [ -L "$entry" ]; then echo "${entry##*/} -> $(readlink "$entry")"
		elif [ -d "$entry" ]; then echo "${entry##*/}/"
		elif [ -f "$entry" ]; then echo "${entry##*/}: $(cat "$entry")"
		fi
	done | LC_ALL=C sort
}

# A mods folder with an old version of this mod, the given Fabric API versions and files that are none of its business.
prepare () {
	mods=$scenario/mods
	mkdir -p "$mods"
	echo mod >"$mods/$old_mod"
	for api in "$@"; do echo "$api" >"$mods/$api"; done
	for other in fabric-api-base-0.4.0.jar fabric-api-0.100.0+1.20.1.jar other.jar notes.txt.disabled; do
		echo "$other" >"$mods/$other"
	done
	rm -f renames
	fail_at=0 fail_after=false stuck=false
}

install () {
	status=0
	"${INSTALLER_SHELL:-sh}" install.sh --loader "${1:-fabric}" --directory "$scenario" --yes >"$scenario/log" 2>&1 || status=$?
}

failed=0
check () {
	if [ "$1" = "$2" ]; then
		echo "ok $scenario"
	else
		echo "FAIL $scenario"
		printf 'expected:\n%s\nactual:\n%s\nlog:\n' "$1" "$2"
		cat "$scenario/log"
		failed=1
	fi
}

# The installation fails and has to leave everything as it was.
check_rollback () {
	before=$(snapshot)
	install "${1:-fabric}"
	[ "$status" = 1 ] && grep -q 'simulated I/O error' "$scenario/log" || { cat "$scenario/log"; exit 2; }
	# Nothing may be reported as stuck when every file got its name back.
	if grep -q 'still turned off' "$scenario/log"; then before="$before
and no message about a file that is still turned off"; fi
	check "$before" "$(snapshot)"
}

scenario=first-rename-fails
prepare $a $b
fail_at=1
check_rollback

scenario=last-rename-fails
prepare $a $b
fail_at=2
check_rollback

scenario=last-of-three-fails-with-backups
prepare $a $b $c
echo backup1 >"$mods/$a.disabled"
echo backup2 >"$mods/$a.disabled2"
echo backup3 >"$mods/$b.disabled"
fail_at=3
check_rollback

# A line break in place of a version dot must not split a name into two rollback entries.
scenario=wrong-version-separator
prepare 'fabric-api-0.110.0+1
21.4.jar' $b $c
echo previously-disabled >"$mods/21.4.jar.disabled"
echo unrelated >"$mods/21.4.jar"
folder="$mods/fabric-api-0.111.0+1x21y4.jar"
mkdir "$folder"
echo keep >"$folder/keep.txt"
fail_at=2
check_rollback
[ "$(cat "$folder/keep.txt")" = keep ] || exit 2

scenario=middle-rename-fails-quilt
prepare $a $b $c
fail_at=2
check_rollback quilt

# Like Ctrl+C right after a rename: the file has its new name, and the installer stops.
scenario=stops-right-after-a-rename
prepare $a $b
fail_at=2 fail_after=true
check_rollback

scenario=linked-old-file
prepare $b
echo shared >shared.jar
ln -s "$work/shared.jar" "$mods/$a"
if [ -L "$mods/$a" ]; then
	fail_at=2
	check_rollback
else
	echo "skipped $scenario, this system can't make links"
fi

# If a file can't get its name back either, the rest is still restored and the player is told.
scenario=rename-back-fails-too
prepare $a $b
expected=$(snapshot | sed "s/^$a:/$a.disabled:/" | LC_ALL=C sort)
fail_at=2 stuck=true
install
[ "$status" = 1 ] || { cat "$scenario/log"; exit 2; }
grep -q "$a is still turned off" "$scenario/log" || expected="$expected
and a message about $a"
check "$expected" "$(snapshot)"

# Without a failure the old files get the next free .disabled name.
scenario=upgrade
prepare $a $b
echo backup1 >"$mods/$a.disabled"
echo backup2 >"$mods/$a.disabled2"
expected=$( (snapshot | sed -e "/^$old_mod:/d" -e "s/^$a:/$a.disabled3:/" -e "s/^$b:/$b.disabled:/"
	echo 'arcademod-fabric-1.21.4-1.0.0.jar: jar'
	echo 'fabric-api-0.119.4+1.21.4.jar: jar') | LC_ALL=C sort)
install
[ "$status" = 0 ] || { cat "$scenario/log"; exit 2; }
check "$expected" "$(snapshot)"

exit "$failed"
