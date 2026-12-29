<# :
@echo off
rem Installs Arcade Mod for Minecraft @MINECRAFT_VERSION@. Double-click it, or see "arcade-mod-installer.cmd -Help".
setlocal
set "ARCADE_MOD_SCRIPT=%TEMP%\arcade-mod-installer-%RANDOM%.ps1"
copy /y "%~f0" "%ARCADE_MOD_SCRIPT%" >nul || exit /b 1
powershell -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%ARCADE_MOD_SCRIPT%" %*
set "ARCADE_MOD_RESULT=%ERRORLEVEL%"
del "%ARCADE_MOD_SCRIPT%" >nul 2>&1
rem Keep the window open after a double-click.
if "%~1"=="" pause
exit /b %ARCADE_MOD_RESULT%
#>
param (
	[ValidateSet('fabric', 'quilt', 'forge', 'neoforge')]
	[string] $Loader,
	[string] $Directory,
	[string] $Source = '@DOWNLOAD_URL@',
	[switch] $Yes,
	[switch] $Help
)

$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
[Net.ServicePointManager]::SecurityProtocol = [Net.ServicePointManager]::SecurityProtocol -bor [Net.SecurityProtocolType]::Tls12

$version = '@VERSION@'
$minecraft = '@MINECRAFT_VERSION@'
$loaders = [ordered]@{
	fabric   = @{ Name = 'Fabric'; Hash = '@SHA256_FABRIC@'; Installed = "fabric-loader-*-$minecraft"; Page = 'https://fabricmc.net/use/installer/' }
	quilt    = @{ Name = 'Quilt'; Hash = '@SHA256_QUILT@'; Installed = "quilt-loader-*-$minecraft"; Page = 'https://quiltmc.org/en/install/client/' }
	forge    = @{ Name = 'Forge'; Hash = '@SHA256_FORGE@'; Installed = "$minecraft-forge-*"; Page = "https://files.minecraftforge.net/net/minecraftforge/forge/index_$minecraft.html" }
	neoforge = @{ Name = 'NeoForge'; Hash = '@SHA256_NEOFORGE@'; Installed = 'neoforge-21.4.*'; Page = 'https://neoforged.net/' }
}
$fabricApi = @{
	File = 'fabric-api-@FABRIC_API_VERSION@.jar'
	Url  = '@FABRIC_API_URL@'
	Hash = '@FABRIC_API_SHA256@'
}

if ($Help) {
	Write-Host @"
Installs Arcade Mod $version for Minecraft $minecraft.

arcade-mod-installer.cmd [-Loader fabric|quilt|forge|neoforge] [-Directory <folder>] [-Yes]

  -Loader     Mod loader to install for. The installer asks if it is missing.
  -Directory  Minecraft folder, or the folder of a launcher instance or server.
              The default is %APPDATA%\.minecraft.
  -Yes        Ask nothing. Needs -Loader.
"@
	exit 0
}

# Temporary files by the place where they belong.
$downloads = [ordered]@{}

# Downloads a file unless the right one is already there. Install-Downloads puts it in its place later.
function Get-VerifiedFile ([string] $Url, [string] $Hash, [string] $Target) {
	if ((Test-Path -LiteralPath $Target) -and (Get-FileHash -LiteralPath $Target -Algorithm SHA256).Hash -eq $Hash) { return }
	Write-Host "Downloading $(Split-Path -Leaf $Target)"
	$temporary = [IO.Path]::GetTempFileName()
	$downloads[$Target] = $temporary
	Invoke-WebRequest -UseBasicParsing -Uri $Url -OutFile $temporary
	$actual = (Get-FileHash -LiteralPath $temporary -Algorithm SHA256).Hash
	if ($actual -ne $Hash) { throw "The download of $Url is damaged. Expected SHA-256 $Hash, got $actual." }
}

function Install-Downloads {
	foreach ($target in $downloads.Keys) { Copy-Item -Force -LiteralPath $downloads[$target] -Destination $target }
}

# Whether the folder has a newer Fabric API than the one that this installer would download.
function Test-FabricApi ([string] $Mods) {
	$needed = [version]($fabricApi.File -replace '^fabric-api-|\+.*$')
	[bool](Get-ChildItem -LiteralPath $Mods -Filter "fabric-api-*+$minecraft.jar" | Where-Object {
		$_.Name -match '^fabric-api-(\d+\.\d+\.\d+)\+' -and [version]$Matches[1] -gt $needed
	})
}

function Test-LoaderInstalled ([string] $Id) {
	$versions = Join-Path $Directory 'versions'
	(Test-Path -LiteralPath $versions) -and [bool](Get-ChildItem -LiteralPath $versions -Directory | Where-Object Name -Like $loaders[$Id].Installed)
}

function Read-Loader {
	$ids = @($loaders.Keys)
	$default = 0
	Write-Host 'Which mod loader do you use?'
	for ($i = 0; $i -lt $ids.Count; $i++) {
		$note = ''
		if (Test-LoaderInstalled $ids[$i]) {
			$note = ' (installed)'
			if (-not $default) { $default = $i + 1 }
		}
		Write-Host "  $($i + 1). $($loaders[$ids[$i]].Name)$note"
	}
	if (-not $default) { $default = 1 }
	while ($true) {
		$answer = Read-Host "Number [$default]"
		if (-not $answer) { return $ids[$default - 1] }
		if ($answer -match '^[1-4]$') { return $ids[[int]$answer - 1] }
	}
}

try {
	Write-Host "Arcade Mod $version for Minecraft $minecraft"
	Write-Host ''
	if ($Yes -and -not $Loader) { throw '-Yes needs -Loader.' }
	if (-not $Directory) {
		$Directory = Join-Path $env:APPDATA '.minecraft'
		if (-not $Yes) {
			Write-Host 'Press Enter to use the normal Minecraft folder. For another launcher, paste the folder of the instance.'
			$answer = Read-Host "Folder [$Directory]"
			if ($answer) { $Directory = $answer.Trim().Trim('"') }
		}
	}
	if (-not (Test-Path -LiteralPath $Directory -PathType Container)) { throw "The folder $Directory does not exist. Start Minecraft once, or pick another folder." }
	$Directory = (Resolve-Path -LiteralPath $Directory).ProviderPath
	if (-not $Loader) { $Loader = Read-Loader }

	$mods = Join-Path $Directory 'mods'
	$null = [IO.Directory]::CreateDirectory($mods)
	$Loader = $Loader.ToLowerInvariant()
	$file = "arcademod-$Loader-$minecraft-$version.jar"
	$needsFabricApi = $Loader -in 'fabric', 'quilt' -and -not (Test-FabricApi $mods)

	# Nothing that is already installed changes before all downloads succeeded.
	if ($needsFabricApi) { Get-VerifiedFile $fabricApi.Url $fabricApi.Hash (Join-Path $mods $fabricApi.File) }
	Get-VerifiedFile "$Source/$file" $loaders[$Loader].Hash (Join-Path $mods $file)

	# Two versions of the same mod would conflict with each other.
	Get-ChildItem -LiteralPath $mods -File | Where-Object { $_.Name -match '^arcademod-(fabric|quilt|forge|neoforge)-.*\.jar$' -and $_.Name -ne $file } | ForEach-Object {
		Write-Host "Removing $($_.Name)"
		Remove-Item -Force -LiteralPath $_.FullName
	}
	if ($needsFabricApi) {
		Get-ChildItem -LiteralPath $mods -Filter "fabric-api-*+$minecraft.jar" | Where-Object Name -NE $fabricApi.File | ForEach-Object {
			$disabled = "$($_.Name).disabled"
			for ($i = 2; Test-Path -LiteralPath (Join-Path $mods $disabled); $i++) { $disabled = "$($_.Name).disabled$i" }
			Write-Host "Turning off $($_.Name), it is now called $disabled"
			Move-Item -LiteralPath $_.FullName -Destination (Join-Path $mods $disabled)
		}
	}
	Install-Downloads

	Write-Host ''
	Write-Host "Arcade Mod is in $mods" -ForegroundColor Green
	# Only the normal Minecraft folder tells which loaders are installed.
	if ((Test-Path -LiteralPath (Join-Path $Directory 'launcher_profiles.json')) -and -not (Test-LoaderInstalled $Loader)) {
		$name = $loaders[$Loader].Name
		$page = $loaders[$Loader].Page
		Write-Host "$name for Minecraft $minecraft is not installed yet. Get it from $page" -ForegroundColor Yellow
		if (-not $Yes -and (Read-Host 'Open the page now? [Y/n]') -notmatch '^\s*n') { Start-Process $page }
	}
	exit 0
} catch {
	Write-Host ''
	Write-Host "Not installed: $($_.Exception.Message)" -ForegroundColor Red
	if ($_.Exception -is [IO.IOException]) { Write-Host 'Close Minecraft if it is running, then try again.' -ForegroundColor Red }
	exit 1
} finally {
	$downloads.Values | ForEach-Object { Remove-Item -Force -LiteralPath $_ }
}
