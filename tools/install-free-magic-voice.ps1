param(
    [Parameter(Mandatory)][string]$GameDir,
    [switch]$VerifyOnly
)
$ErrorActionPreference = 'Stop'
$game = Get-Item -LiteralPath $GameDir
if (!$game.PSIsContainer -or !(Test-Path -LiteralPath (Join-Path $game.FullName 'mods') -PathType Container)) {
    throw 'Pass the installed Minecraft gameDir (the directory containing mods).'
}
$target = Join-Path $game.FullName 'free-magic-voice'
$installer = Join-Path $PSScriptRoot 'free_magic_voice/install.py'
$existing = Join-Path $target 'venv/Scripts/python.exe'
if (Test-Path -LiteralPath $existing -PathType Leaf) {
    & $existing -I $installer --target $target --verify-only
    if ($LASTEXITCODE -eq 0) { return }
}
if ($VerifyOnly) { throw "Voice runtime verification failed. Run the installer for $($game.FullName)." }

if ($env:PROCESSOR_ARCHITECTURE -ne 'AMD64' -and $env:PROCESSOR_ARCHITEW6432 -ne 'AMD64') {
    throw 'The automatic voice installer requires Windows x64. See tools/free_magic_voice/README.md.'
}
# Use a relocatable interpreter; neither the player's PATH nor administrator rights are needed.
$bootstrap = Join-Path $target 'python-3.13.11-20251205'
$python = Join-Path $bootstrap 'python/python.exe'
if (!(Test-Path -LiteralPath $python -PathType Leaf)) {
    [void][IO.Directory]::CreateDirectory($target)
    $staging = Join-Path $target ('.python-' + [guid]::NewGuid().ToString('N'))
    [void][IO.Directory]::CreateDirectory($staging)
    $archive = Join-Path $staging 'python.tar.gz'
    try {
        $url = 'https://github.com/astral-sh/python-build-standalone/releases/download/20251205/cpython-3.13.11%2B20251205-x86_64-pc-windows-msvc-install_only_stripped.tar.gz'
        Invoke-WebRequest -UseBasicParsing -Uri $url -OutFile $archive -TimeoutSec 180
        if ((Get-FileHash -LiteralPath $archive).Hash -ne 'd8a2b5e05ef71fc71f048a6f409d69b940bc5d33da8b112611cfba68fc5b86c3') {
            throw 'Voice Python download did not match the pinned SHA-256.'
        }
        & tar.exe -xzf $archive -C $staging
        if ($LASTEXITCODE -ne 0 -or !(Test-Path -LiteralPath (Join-Path $staging 'python/python.exe') -PathType Leaf)) {
            throw 'Could not extract the pinned Windows voice interpreter.'
        }
        [IO.File]::Delete($archive)
        [IO.Directory]::Move($staging, $bootstrap)
    } finally {
        if ([IO.File]::Exists($archive)) { [IO.File]::Delete($archive) }
        if ([IO.Directory]::Exists($staging) -and ![IO.Directory]::EnumerateFileSystemEntries($staging).GetEnumerator().MoveNext()) {
            [IO.Directory]::Delete($staging)
        }
    }
}
& $python -I $installer --target $target
if ($LASTEXITCODE -ne 0) { throw "Voice runtime installation failed (exit $LASTEXITCODE). Re-run to retry." }
& $python -I $installer --target $target --verify-only
if ($LASTEXITCODE -ne 0) { throw "Voice runtime verification failed (exit $LASTEXITCODE)." }
