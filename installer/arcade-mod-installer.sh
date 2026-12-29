#!/bin/sh
# Installs Arcade Mod for Minecraft @MINECRAFT_VERSION@ on Linux and macOS.
# Run it with "sh arcade-mod-installer.sh", or see "sh arcade-mod-installer.sh --help".
set -eu

version='@VERSION@'
minecraft='@MINECRAFT_VERSION@'
source_url='@DOWNLOAD_URL@'
fabric_api_file='fabric-api-@FABRIC_API_VERSION@.jar'
fabric_api_url='@FABRIC_API_URL@'
fabric_api_hash='@FABRIC_API_SHA256@'

loader=''
directory=''
ask=true
partial=''

fail () {
	printf '\nNot installed: %s\n' "$1" >&2
	exit 1
}

usage () {
	cat <<TEXT
Installs Arcade Mod $version for Minecraft $minecraft.

sh arcade-mod-installer.sh [--loader fabric|quilt|forge|neoforge] [--directory <folder>] [--yes]

  --loader     Mod loader to install for. The installer asks if it is missing.
  --directory  Minecraft folder, or the folder of a launcher instance or server.
               The default is the folder of the official launcher.
  --yes        Ask nothing. Needs --loader.
TEXT
}

describe_loader () {
	case $1 in
		fabric) name='Fabric' hash='@SHA256_FABRIC@' installed="fabric-loader-*-$minecraft" page='https://fabricmc.net/use/installer/' ;;
		quilt) name='Quilt' hash='@SHA256_QUILT@' installed="quilt-loader-*-$minecraft" page='https://quiltmc.org/en/install/client/' ;;
		forge) name='Forge' hash='@SHA256_FORGE@' installed="$minecraft-forge-*" page="https://files.minecraftforge.net/net/minecraftforge/forge/index_$minecraft.html" ;;
		neoforge) name='NeoForge' hash='@SHA256_NEOFORGE@' installed='neoforge-21.4.*' page='https://neoforged.net/' ;;
		*) fail "Unknown loader '$1'. Use fabric, quilt, forge or neoforge." ;;
	esac
}

# Needs describe_loader first. The pattern in $installed is meant to expand.
is_loader_installed () {
	for found in "$directory/versions/"$installed; do
		[ -d "$found" ] && return 0
	done
	return 1
}

# The script itself may come from a pipe, so answers are read from the terminal.
prompt () {
	printf '%s' "$1" >/dev/tty
	IFS= read -r answer </dev/tty || answer=''
}

sha256 () {
	if command -v sha256sum >/dev/null 2>&1; then sha256sum "$1" | cut -d ' ' -f 1
	else shasum -a 256 "$1" | cut -d ' ' -f 1
	fi
}

download () {
	partial="$3.part"
	if command -v curl >/dev/null 2>&1; then curl -fsSL -o "$partial" "$1" || fail "Could not download $1"
	elif command -v wget >/dev/null 2>&1; then wget -qO "$partial" "$1" || fail "Could not download $1"
	else fail 'curl or wget is needed.'
	fi
	actual=$(sha256 "$partial")
	[ "$actual" = "$2" ] || fail "The download of $1 is damaged. Expected SHA-256 $2, got $actual."
	mv -f "$partial" "$3"
	partial=''
}

ask_loader () {
	default=''
	number=0
	echo 'Which mod loader do you use?'
	for id in fabric quilt forge neoforge; do
		number=$((number + 1))
		describe_loader "$id"
		note=''
		if is_loader_installed; then
			note=' (installed)'
			default=${default:-$number}
		fi
		echo "  $number. $name$note"
	done
	default=${default:-1}
	while true; do
		prompt "Number [$default]: "
		case ${answer:-$default} in
			1) loader=fabric; return ;;
			2) loader=quilt; return ;;
			3) loader=forge; return ;;
			4) loader=neoforge; return ;;
		esac
	done
}

trap '[ -z "$partial" ] || rm -f "$partial"' EXIT

while [ $# -gt 0 ]; do
	case $1 in
		--loader|--directory|--source)
			[ $# -gt 1 ] || fail "$1 needs a value."
			case $1 in
				--loader) loader=$2 ;;
				--directory) directory=$2 ;;
				--source) source_url=$2 ;;
			esac
			shift 2 ;;
		--yes) ask=false; shift ;;
		--help|-h) usage; exit 0 ;;
		*) usage >&2; exit 1 ;;
	esac
done

echo "Arcade Mod $version for Minecraft $minecraft"
echo
[ "$ask" = true ] || [ -n "$loader" ] || fail '--yes needs --loader.'

if [ -z "$directory" ]; then
	case $(uname -s) in
		Darwin) directory="$HOME/Library/Application Support/minecraft" ;;
		*) directory="$HOME/.minecraft" ;;
	esac
	if [ "$ask" = true ]; then
		echo 'Press Enter to use the normal Minecraft folder. For another launcher, enter the folder of the instance.'
		prompt "Folder [$directory]: "
		case $answer in
			'') ;;
			'~/'*) directory="$HOME/${answer#??}" ;;
			*) directory=$answer ;;
		esac
	fi
fi
[ -d "$directory" ] || fail "The folder $directory does not exist. Start Minecraft once, or pick another folder."
[ -n "$loader" ] || ask_loader
describe_loader "$loader"

mods="$directory/mods"
file="arcademod-$loader-$minecraft-$version.jar"
mkdir -p "$mods"
echo "Downloading $file"
download "$source_url/$file" "$hash" "$mods/$file"

# Two versions of the mod would conflict with each other.
for old in "$mods"/arcademod-*.jar; do
	if [ -f "$old" ] && [ "$old" != "$mods/$file" ]; then
		echo "Removing ${old##*/}"
		rm -f "$old"
	fi
done

if [ "$loader" = fabric ] || [ "$loader" = quilt ]; then
	if [ ! -f "$mods/$fabric_api_file" ]; then
		echo "Downloading $fabric_api_file"
		download "$fabric_api_url" "$fabric_api_hash" "$mods/$fabric_api_file"
	fi
	for old in "$mods"/fabric-api-*+"$minecraft".jar; do
		if [ -f "$old" ] && [ "$old" != "$mods/$fabric_api_file" ]; then
			echo "Turning off ${old##*/}, it is now called ${old##*/}.disabled"
			mv -f "$old" "$old.disabled"
		fi
	done
fi

echo
echo "Arcade Mod is in $mods"
# Only the normal Minecraft folder tells which loaders are installed.
if [ -f "$directory/launcher_profiles.json" ] && ! is_loader_installed; then
	echo "$name for Minecraft $minecraft is not installed yet. Get it from $page"
fi
