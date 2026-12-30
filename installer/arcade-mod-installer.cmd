<# :
@echo off
rem Installs Arcade Mod for Minecraft @MINECRAFT_VERSION@. Double-click it, or see "arcade-mod-installer.cmd -Help".
setlocal
rem PowerShell 7 hands its module folders on, and Windows PowerShell can't load those modules.
set "PSModulePath="
rem Two copies started together can get the same random number. Reserve a folder before copying.
set "ARCADE_MOD_TRIES=0"
:reserve
set "ARCADE_MOD_DIR=%TEMP%\arcade-mod-installer-%RANDOM%-%ARCADE_MOD_TRIES%"
mkdir "%ARCADE_MOD_DIR%" 2>nul && goto copy_script
set /a ARCADE_MOD_TRIES+=1 >nul
if %ARCADE_MOD_TRIES% LSS 10 goto reserve
echo Could not create a temporary folder.
exit /b 1
:copy_script
set "ARCADE_MOD_SCRIPT=%ARCADE_MOD_DIR%\installer.ps1"
set "ARCADE_MOD_RESULT=1"
copy /y "%~f0" "%ARCADE_MOD_SCRIPT%" >nul || goto cleanup
powershell -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%ARCADE_MOD_SCRIPT%" %*
set "ARCADE_MOD_RESULT=%ERRORLEVEL%"
:cleanup
del "%ARCADE_MOD_SCRIPT%" >nul 2>&1
rmdir "%ARCADE_MOD_DIR%" 2>nul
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

# Downloaded files by name. They go to the mods folder when all of them are there.
$downloads = [ordered]@{}

# Downloads a file unless the mods folder already has the right one.
function Get-VerifiedFile ([string] $Url, [string] $Hash, [string] $Name) {
	$target = Join-Path $mods $Name
	if ((Test-Path -LiteralPath $target) -and (Get-FileHash -LiteralPath $target -Algorithm SHA256).Hash -eq $Hash) { return }
	Write-Host "Downloading $Name"
	$temporary = [IO.Path]::GetTempFileName()
	$downloads[$Name] = $temporary
	Invoke-WebRequest -UseBasicParsing -Uri $Url -OutFile $temporary
	$actual = (Get-FileHash -LiteralPath $temporary -Algorithm SHA256).Hash
	if ($actual -ne $Hash) { throw "The download of $Url is damaged. Expected SHA-256 $Hash, got $actual." }
}

# The version of a Fabric API jar for this Minecraft version. Nothing for other files, such as single modules of it.
function Get-FabricApiVersion ([string] $Name) {
	if ($Name -match "^fabric-api-(\d+\.\d+\.\d+)\+$([regex]::Escape($minecraft))\.jar$") { [version]$Matches[1] }
}

# Whether the folder has a newer Fabric API than the one that this installer would download.
function Test-FabricApi {
	$needed = Get-FabricApiVersion $fabricApi.File
	[bool](Get-ChildItem -LiteralPath $mods -File | Where-Object { (Get-FabricApiVersion $_.Name) -gt $needed })
}

# Replaces old files with the downloaded ones. If a step fails, everything goes back to how it was.
function Install-Downloads {
	$staging = Join-Path $mods ".arcademod-$([Guid]::NewGuid().ToString('N'))"
	$moves = New-Object Collections.Stack
	$move = {
		param ($From, $To)
		[IO.File]::Move($From, $To)
		$moves.Push(@($From, $To))
	}
	$null = [IO.Directory]::CreateDirectory($staging)
	try {
		# The copies are on the same drive as the mods folder. A full drive is noticed here, before anything changes.
		foreach ($name in $downloads.Keys) { [IO.File]::Copy($downloads[$name], (Join-Path $staging "$name.new")) }
		# Two versions of the same mod would conflict with each other.
		$old = @(Get-ChildItem -LiteralPath $mods -File | Where-Object {
			($_.Name -match '^arcademod-(fabric|quilt|forge|neoforge)-.*\.jar$' -and $_.Name -ne $file) -or
			($needsFabricApi -and (Get-FabricApiVersion $_.Name) -and $_.Name -ne $fabricApi.File) -or
			$downloads.Contains($_.Name)
		})
		foreach ($item in $old) { & $move $item.FullName (Join-Path $staging $item.Name) }
		foreach ($name in $downloads.Keys) { & $move (Join-Path $staging "$name.new") (Join-Path $mods $name) }
		foreach ($item in $old) {
			if ($downloads.Contains($item.Name)) { continue }
			if (-not (Get-FabricApiVersion $item.Name)) {
				Write-Host "Removed $($item.Name)"
				continue
			}
			# The player may have added the old Fabric API, so it stays under another name.
			$disabled = "$($item.Name).disabled"
			for ($i = 2; Test-Path -LiteralPath (Join-Path $mods $disabled); $i++) { $disabled = "$($item.Name).disabled$i" }
			& $move (Join-Path $staging $item.Name) (Join-Path $mods $disabled)
			Write-Host "Turned off $($item.Name), it is now called $disabled"
		}
		$moves.Clear()
	} finally {
		# This also runs after Ctrl+C. The list is empty if everything worked.
		while ($moves.Count) {
			$from, $to = $moves.Pop()
			try { [IO.File]::Move($to, $from) } catch { throw "Could not put your old files back. They are in $staging" }
		}
		Remove-Item -Recurse -Force -LiteralPath $staging
	}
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
	# An instance folder of Prism Launcher or MultiMC is not the game folder, which is inside it.
	if (Test-Path -LiteralPath (Join-Path $Directory 'instance.cfg')) {
		$game = 'minecraft', '.minecraft' | ForEach-Object { Join-Path $Directory $_ } | Where-Object { Test-Path -LiteralPath $_ -PathType Container } | Select-Object -First 1
		if ($game) { $Directory = $game }
		else { throw "The instance $Directory has no game folder yet. Start it once, or pick another folder." }
	}
	if (-not $Loader) { $Loader = Read-Loader }

	$mods = Join-Path $Directory 'mods'
	$null = [IO.Directory]::CreateDirectory($mods)
	$Loader = $Loader.ToLowerInvariant()
	$file = "arcademod-$Loader-$minecraft-$version.jar"
	$needsFabricApi = $Loader -in 'fabric', 'quilt' -and -not (Test-FabricApi)

	# Nothing that is already installed changes before all downloads succeeded.
	if ($needsFabricApi) { Get-VerifiedFile $fabricApi.Url $fabricApi.Hash $fabricApi.File }
	Get-VerifiedFile "$Source/$file" $loaders[$Loader].Hash $file
	Install-Downloads

	Write-Host ''
	Write-Host "Arcade Mod is in $mods" -ForegroundColor Green
	Write-Host "If Minecraft is running, restart it."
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
	$problem = $_.Exception
	if ($problem -is [Management.Automation.MethodInvocationException]) { $problem = $problem.InnerException }
	Write-Host "Not installed: $($problem.Message)" -ForegroundColor Red
	if ($problem -is [IO.IOException]) { Write-Host 'Close Minecraft if it is running, then try again.' -ForegroundColor Red }
	exit 1
} finally {
	$downloads.Values | ForEach-Object { Remove-Item -Force -LiteralPath $_ }
}
