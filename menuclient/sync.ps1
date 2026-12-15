param([Parameter(Mandatory)][string]$GameDir,[switch]$VerifyOnly)
$ErrorActionPreference='Stop'
$game=(Resolve-Path -LiteralPath $GameDir).Path
$mods=Join-Path $game 'mods'
if (!(Get-ChildItem -LiteralPath $mods -Filter 'drippyloadingscreen*.jar' -File)) {
    Write-Host 'Skipping Origin: Miracle menu for a client without Drippy Loading Screen.'
    return
}

$expected='B0E6AD58BC672A0F144462E2B4742F2B276EEBE072A4E4A22D359EAA68F17BF1'
$url='https://github.com/Cockr00Ach/TN-C_MC-magic-s-world/releases/download/origin-miracle-283848231fb1/tnc-menu-1.0.0.jar'
$installed=Join-Path $mods 'tnc-menu-1.0.0.jar'
$installer=Join-Path $PSScriptRoot 'install.ps1'
if ((Test-Path -LiteralPath $installed) -and (Get-FileHash -LiteralPath $installed).Hash -eq $expected) {
    & $installer -GameDir $game -JarPath $installed -VerifyOnly:$VerifyOnly
    return
}
if ($VerifyOnly) { throw 'Origin: Miracle menu JAR is missing or outdated.' }

$stage=Join-Path $mods ("tnc-menu-" + [guid]::NewGuid().ToString('N') + '.tmp')
try {
    Invoke-WebRequest -UseBasicParsing -Uri $url -OutFile $stage
    if ((Get-FileHash -LiteralPath $stage).Hash -ne $expected) {
        throw 'The Origin: Miracle download failed SHA-256 verification.'
    }
    & $installer -GameDir $game -JarPath $stage
} finally {
    if (Test-Path -LiteralPath $stage) { Remove-Item -LiteralPath $stage }
}
