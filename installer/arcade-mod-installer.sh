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
staging=''
finished=false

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
	( : </dev/tty ) 2>/dev/null || fail 'There is no terminal to ask questions in. Use --loader, --directory and --yes.'
	printf '%s' "$1" >/dev/tty
	IFS= read -r answer </dev/tty || answer=''
}

# Reads from standard input, because the tools change their output for file names with a backslash or a line break.
sha256 () {
	if command -v sha256sum >/dev/null 2>&1; then sha256sum <"$1" | cut -d ' ' -f 1
	else shasum -a 256 <"$1" | cut -d ' ' -f 1
	fi
}

# Downloads a file into the staging folder unless the mods folder already has the right one.
download () {
	[ ! -d "$mods/$3" ] || fail "A folder already exists at $mods/$3."
	if [ -f "$mods/$3" ] && [ "$(sha256 "$mods/$3")" = "$2" ]; then return; fi
	echo "Downloading $3"
	if command -v curl >/dev/null 2>&1; then curl -fsSL "$1" >"$staging/new/$3" || fail "Could not download $1"
	elif command -v wget >/dev/null 2>&1; then wget -qO - "$1" >"$staging/new/$3" || fail "Could not download $1"
	else fail 'curl or wget is needed.'
	fi
	actual=$(sha256 "$staging/new/$3")
	[ "$actual" = "$2" ] || fail "The download of $1 is damaged. Expected SHA-256 $2, got $actual."
}

# Prints the version of a Fabric API jar for this Minecraft version. Fails for other files, such as single modules of it.
fabric_api_version () {
	# A dot in a regular expression could match a line break and split the rollback list.
	api_name=${1##*/}
	api_base=${api_name%+"$minecraft".jar}
	[ "$api_base" != "$api_name" ] || return 1
	expr "$api_base" : 'fabric-api-\([0-9][0-9]*\.[0-9][0-9]*\.[0-9][0-9]*\)$'
}

# Whether the mods folder has a newer Fabric API than the one that this installer would download.
has_newer_fabric_api () {
	needed=$(fabric_api_version "$fabric_api_file")
	for found in "$mods"/fabric-api-*.jar; do
		[ -f "$found" ] || continue
		found_version=$(fabric_api_version "$found") || continue
		printf '%s.%s\n' "$found_version" "$needed" | awk -F . '{ exit !($1 != $4 ? $1 > $4 : $2 != $5 ? $2 > $5 : $3 > $6) }' && return 0
	done
	return 1
}

# Replaces old files with the downloaded ones. The old ones stay in the staging folder until everything is in place.
install_files () {
	for old in "$mods"/arcademod-fabric-*.jar "$mods"/arcademod-quilt-*.jar "$mods"/arcademod-forge-*.jar "$mods"/arcademod-neoforge-*.jar; do
		# Two versions of the same mod would conflict with each other.
		if [ -f "$old" ] && { [ "$old" != "$mods/$file" ] || [ -f "$staging/new/$file" ]; }; then
			mv "$old" "$staging/old/" || return 1
		fi
	done
	if [ "$needs_fabric_api" = true ]; then
		for old in "$mods"/fabric-api-*.jar; do
			[ -f "$old" ] || continue
			fabric_api_version "$old" >/dev/null || continue
			if [ "$old" != "$mods/$fabric_api_file" ] || [ -f "$staging/new/$fabric_api_file" ]; then
				mv "$old" "$staging/old/" || return 1
			fi
		done
	fi
	for new in "$staging/new"/*.jar; do
		[ -f "$new" ] || continue
		echo "${new##*/}" >>"$staging/installed"
		mv "$new" "$mods/" || return 1
	done
}

# Undoes install_files and clear_old_files.
restore_files () {
	if [ -f "$staging/disabled" ]; then
		while IFS= read -r disabled; do
			old_name=${disabled%.disabled*}
			# A file that is still in the staging folder was not renamed. The loop below puts it back.
			[ -e "$staging/old/$old_name" ] || [ -L "$staging/old/$old_name" ] || mv "$mods/$disabled" "$mods/$old_name" ||
				echo "$old_name is still turned off, rename $mods/$disabled back to it." >&2
		done <"$staging/disabled"
	fi
	if [ -f "$staging/installed" ]; then
		while IFS= read -r new; do rm -f "$mods/$new"; done <"$staging/installed"
	fi
	for old in "$staging/old"/*.jar; do
		{ [ ! -e "$old" ] && [ ! -L "$old" ]; } || mv "$old" "$mods/" || return 1
	done
}

# Keeps an old Fabric API under another name, because the player may have added it. Old versions of this mod go away.
clear_old_files () {
	for old in "$staging/old"/*.jar; do
		# A relative link does not lead to its file from here.
		[ -e "$old" ] || [ -L "$old" ] || continue
		old_name=${old##*/}
		if [ "$old_name" = "$file" ] || [ "$old_name" = "$fabric_api_file" ]; then continue; fi
		if ! fabric_api_version "$old" >/dev/null; then
			echo "Removed $old_name"
			continue
		fi
		disabled="$old_name.disabled"
		number=2
		while [ -e "$mods/$disabled" ] || [ -L "$mods/$disabled" ]; do
			disabled="$old_name.disabled$number"
			number=$((number + 1))
		done
		printf '%s\n' "$disabled" >>"$staging/disabled"
		mv "$old" "$mods/$disabled" || fail 'Could not replace the old files.'
		echo "Turned off $old_name, it is now called $disabled"
	done
}

# Runs at every exit, also after an error or Ctrl+C.
clean_up () {
	# A second Ctrl+C would leave the old files in the staging folder.
	trap '' HUP INT TERM
	[ -n "$staging" ] || return 0
	if [ "$finished" = false ] && ! restore_files; then
		echo "Your old files are in $staging/old. Move them back to $mods." >&2
		return 0
	fi
	rm -rf "$staging"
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

trap clean_up EXIT
trap 'exit 130' INT
trap 'exit 143' HUP TERM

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
# An instance folder of Prism Launcher or MultiMC is not the game folder, which is inside it.
if [ -f "$directory/instance.cfg" ]; then
	if [ -d "$directory/minecraft" ]; then directory="$directory/minecraft"
	elif [ -d "$directory/.minecraft" ]; then directory="$directory/.minecraft"
	else fail "The instance $directory has no game folder yet. Start it once, or pick another folder."
	fi
fi
[ -n "$loader" ] || ask_loader
describe_loader "$loader"

mods="$directory/mods"
file="arcademod-$loader-$minecraft-$version.jar"
mkdir -p "$mods"
needs_fabric_api=false
case $loader in
	fabric|quilt) has_newer_fabric_api || needs_fabric_api=true ;;
esac

# Nothing that is already installed changes before all downloads succeeded.
staging=$(mktemp -d "$mods/.arcademod-XXXXXX") || fail "Could not write to $mods"
mkdir "$staging/new" "$staging/old"
if [ "$needs_fabric_api" = true ]; then
	download "$fabric_api_url" "$fabric_api_hash" "$fabric_api_file"
fi
download "$source_url/$file" "$hash" "$file"
# Replacing the files takes only a moment. Ctrl+C in the middle would leave the folder half done.
trap '' HUP INT TERM
install_files || fail 'Could not replace the old files.'
clear_old_files
finished=true

echo
echo "Arcade Mod is in $mods"
echo "If Minecraft is running, restart it."
# Only the normal Minecraft folder tells which loaders are installed.
if [ -f "$directory/launcher_profiles.json" ] && ! is_loader_installed; then
	echo "$name for Minecraft $minecraft is not installed yet. Get it from $page"
fi
