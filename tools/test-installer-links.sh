#!/bin/sh
# Run with sh tools/test-installer-links.sh. In Git Bash set MSYS=winsymlinks:sys before starting sh.
set -eu

root=$(cd "$(dirname "$0")/.." && pwd)
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
cd "$work"
mkdir bin shared
old=fabric-api-0.110.0+1.21.4.jar
target=../../shared/$old
echo old >"shared/$old"
echo jar >download
if command -v sha256sum >/dev/null 2>&1; then hash=$(sha256sum download | cut -d ' ' -f 1)
else hash=$(shasum -a 256 download | cut -d ' ' -f 1)
fi
sed -e "s/@SHA256_FABRIC@/$hash/g" -e "s/@FABRIC_API_SHA256@/$hash/g" \
	-e 's/@MINECRAFT_VERSION@/1.21.4/g' -e 's/@FABRIC_API_VERSION@/0.115.0+1.21.4/g' \
	-e 's/@VERSION@/1.0.0/g' "$root/installer/arcade-mod-installer.sh" >install.sh

# Serve the same local file for both downloads. Fail the first new file move to exercise rollback.
echo '#!/bin/sh
cat download' >bin/curl
real_mv=$(command -v mv)
export real_mv
cat >bin/mv <<'EOF'
#!/bin/sh
case "$scenario:$1" in
	rollback:*/new/*.jar) echo failed >move-failed; exit 1 ;;
esac
exec "$real_mv" "$@"
EOF
chmod +x bin/curl bin/mv
PATH=$PWD/bin:$PATH
export PATH scenario

check_links () {
	[ "$(readlink "$expected")" = "$target" ] && cmp "$expected" "shared/$old" || return 1
	if [ "$scenario" = collision ]; then
		[ "$(readlink "$mods/$old.disabled")" = ../../shared/missing.jar ] || return 1
		[ "$(readlink "$mods/$old.disabled2")" = ../../shared/missing2.jar ] || return 1
	fi
}

failed=0
for scenario in upgrade rollback collision; do
	mods=$scenario/mods
	mkdir -p "$mods"
	ln -s "$target" "$mods/$old"
	[ -L "$mods/$old" ] && [ -f "$mods/$old" ] || exit 2
	expected=$mods/$old.disabled
	if [ "$scenario" = collision ]; then
		ln -s ../../shared/missing.jar "$mods/$old.disabled"
		ln -s ../../shared/missing2.jar "$mods/$old.disabled2"
		expected=$mods/$old.disabled3
	fi
	status=0
	sh install.sh --loader fabric --directory "$scenario" --yes >"$scenario/log" 2>&1 || status=$?
	if [ "$scenario" = rollback ]; then
		[ "$status" = 1 ] && [ -f move-failed ] || exit 2
		expected=$mods/$old
	else
		[ "$status" = 0 ] && [ -f "$mods/arcademod-fabric-1.21.4-1.0.0.jar" ] || exit 2
	fi
	if check_links; then
		echo "ok $scenario"
	else
		echo "FAIL $scenario"
		cat "$scenario/log"
		failed=1
	fi
done
exit "$failed"
