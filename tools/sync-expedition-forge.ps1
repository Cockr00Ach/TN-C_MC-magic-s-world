param([Parameter(Mandatory)][string]$GameDir, [switch]$VerifyOnly)
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
$utf8 = New-Object Text.UTF8Encoding($false)
$pin = Get-Content -Raw -LiteralPath (Join-Path $PSScriptRoot 'expedition-forge.lock.json') | ConvertFrom-Json
$game = Get-Item -LiteralPath $GameDir
$mc = $game.Parent.Parent.FullName
$libraries = Join-Path $mc 'libraries'
$versionPath = Join-Path $game.FullName ($game.Name + '.json')
$version = [IO.File]::ReadAllText($versionPath) | ConvertFrom-Json
$gameArgs = @($version.arguments.game)
$forgeIndex = [Array]::IndexOf($gameArgs, '--fml.forgeVersion')
if ($forgeIndex -lt 0 -or $forgeIndex + 1 -ge $gameArgs.Length -or $version.mainClass -ne 'cpw.mods.bootstraplauncher.BootstrapLauncher' -or $gameArgs -notcontains '1.20.1') {
    throw 'Expected a Minecraft 1.20.1 Forge PCL version.'
}
function Get-MissingForgeFiles {
    foreach ($item in $pin.runtime) {
        $path = Join-Path $libraries $item.path
        if (!(Test-Path -LiteralPath $path -PathType Leaf) -or (Get-FileHash -LiteralPath $path -Algorithm SHA1).Hash -ne $item.sha1) { $item.path }
    }
}
$missing = @(Get-MissingForgeFiles)
$upgrade = $gameArgs[$forgeIndex+1] -ne $pin.version
if ($VerifyOnly -and ($missing.Count -or $upgrade)) { throw "Forge $($pin.version) is not synchronized." }
if ($upgrade) {
    $before = (Get-FileHash -LiteralPath $versionPath).Hash
    $existingJvm = @($version.arguments.jvm)
    $begin = [Array]::IndexOf($existingJvm, $pin.jvmOld[0])
    if ($gameArgs[$forgeIndex+1] -ne '47.4.22' -or $begin -lt 0 -or $begin + $pin.jvmOld.Count -gt $existingJvm.Count) {
        throw 'Expected the team base Forge 47.4.22 PCL profile.'
    }
    for ($i = 0; $i -lt $pin.jvmOld.Count; $i++) {
        if ($existingJvm[$begin+$i] -cne $pin.jvmOld[$i]) { throw 'Unexpected Forge module arguments in the PCL profile.' }
    }
    $version.arguments.jvm = @(
        for ($i = 0; $i -lt $begin; $i++) { $existingJvm[$i] }
        $pin.jvmNew
        for ($i = $begin+$pin.jvmOld.Count; $i -lt $existingJvm.Count; $i++) { $existingJvm[$i] }
    )
    $replaceGroups = @{}
    foreach ($lib in $pin.libraries) { $replaceGroups[($lib.name -split ':' | Select-Object -First 2) -join ':'] = $true }
    $version.libraries = @(
        foreach ($lib in $version.libraries) {
            if (!$replaceGroups.ContainsKey((($lib.name -split ':' | Select-Object -First 2) -join ':'))) { $lib }
        }
        $pin.libraries
    )
    $gameArgs[$forgeIndex+1] = $pin.version
    $version.arguments.game = $gameArgs
}
if ($missing.Count) {
    $workspace = Join-Path $game.FullName '.tnc-client-sync/forge-installer'
    [void][IO.Directory]::CreateDirectory($workspace)
    [void][IO.Directory]::CreateDirectory($libraries)
    $libraryLink = Join-Path $workspace 'libraries'
    if (!(Test-Path -LiteralPath $libraryLink)) { New-Item -ItemType Junction -Path $libraryLink -Target $libraries | Out-Null }
    $link = Get-Item -LiteralPath $libraryLink
    if ($link.LinkType -ne 'Junction' -or [IO.Path]::GetFullPath([string]@($link.Target)[0]) -ne [IO.Path]::GetFullPath($libraries)) {
        throw 'Forge staging libraries must point to this PCL launcher library directory.'
    }
    $launcherProfile = Join-Path $workspace 'launcher_profiles.json'
    if (!(Test-Path -LiteralPath $launcherProfile)) { [IO.File]::WriteAllText($launcherProfile, '{"profiles":{}}', $utf8) }
    $installer = Join-Path $workspace "forge-$($pin.version)-installer.jar"
    if (!(Test-Path -LiteralPath $installer) -or (Get-FileHash -LiteralPath $installer).Hash -ne $pin.installerSha256) {
        Invoke-WebRequest -UseBasicParsing -Uri $pin.installerUrl -OutFile "$installer.partial" -TimeoutSec 180
        if ((Get-FileHash -LiteralPath "$installer.partial").Hash -ne $pin.installerSha256) { throw 'Forge installer SHA256 mismatch.' }
        Move-Item -LiteralPath "$installer.partial" -Destination $installer -Force
    }
    $java = $null
    if ($env:JAVA_HOME) {
        $candidate = Join-Path $env:JAVA_HOME 'bin/java.exe'
        if (Test-Path -LiteralPath $candidate) { $java = $candidate }
    }
    if (!$java) { $java = (Get-Command java.exe -ErrorAction SilentlyContinue).Source }
    if (!$java) {
        $runtimeDirs = @((Join-Path $mc 'runtime'), (Join-Path $env:APPDATA '.minecraft/runtime'))
        foreach ($runtimeDir in $runtimeDirs) {
            $java = Get-ChildItem -LiteralPath $runtimeDir -Recurse -Filter 'java.exe' -File -ErrorAction SilentlyContinue |
                Where-Object FullName -Match 'java-runtime-(delta|gamma)' |
                Select-Object -First 1 -ExpandProperty FullName
            if ($java) { break }
        }
    }
    if (!$java) { throw 'No Java executable found for the Forge installer.' }
    Push-Location -LiteralPath $workspace
    try {
        & $java -jar $installer --installClient $workspace
        if ($LASTEXITCODE -ne 0) { throw "Forge installer exited $LASTEXITCODE." }
    } finally { Pop-Location }
    $missing = @(Get-MissingForgeFiles)
    if ($missing.Count) { throw ("Forge library verification failed: " + ($missing -join ', ')) }
}
if ($upgrade) {
    $id = [Guid]::NewGuid().ToString('N')
    $backupDir = Join-Path $game.FullName "backups/tnc-team/$id"
    [void][IO.Directory]::CreateDirectory($backupDir)
    $pending = "$versionPath.$id.pending"
    try {
        [IO.File]::WriteAllText($pending, ($version | ConvertTo-Json -Depth 100), $utf8)
        if ((Get-FileHash -LiteralPath $versionPath).Hash -ne $before) { throw 'PCL profile changed during Forge installation.' }
        [IO.File]::Replace($pending, $versionPath, (Join-Path $backupDir ($game.Name + '.json')))
    } finally { if ([IO.File]::Exists($pending)) { [IO.File]::Delete($pending) } }
}
Write-Host "Verified Forge $($pin.version) and $($pin.runtime.Count) library files."
