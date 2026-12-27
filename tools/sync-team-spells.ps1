[CmdletBinding()]
param([Parameter(Mandatory)][string]$GameDir, [switch]$VerifyOnly)
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot '_common.ps1')
$game = (Get-Item -LiteralPath $GameDir).FullName
$relative = 'kubejs/data/tnc/spells'
$source = Join-Path (Find-TncWorkPack) $relative
$dest = Join-Path $game $relative
$backup = Join-Path $game ('backups/tnc-spells/' + (Get-Date -Format yyyyMMdd-HHmmss) + '-' + [guid]::NewGuid().ToString('N'))
# These tracks live in KubeJS, not the mod jar. Keep unrelated spell overrides intact.
$tracks = [ordered]@{
    earth_move = 'earth_stir','earth_spike','rock_burst','earth_rift','star_quake'
    earth_mud = 'mud','pit','mire','earth_flow','earth_core_burst'
    earth_ring = 'earth_ring','earth_prison','rock_kingdom','all_things_grow','earth_god_blessing'
    dark_summon = 'summon_dark','summon_elite','summon_lord','dark_king','evil_god'
}
function Assert-SpellPath([string]$path) {
    for ($p = $path; $p -ne $game; $p = [IO.Path]::GetDirectoryName($p)) {
        if (!$p) { throw "Path outside game directory: $path" }
        if ((Test-Path -LiteralPath $p) -and ([IO.File]::GetAttributes($p) -band [IO.FileAttributes]::ReparsePoint)) {
            throw "Linked spell or backup path: $p"
        }
    }
}
$changes = @(
    foreach ($chain in $tracks.Keys) {
        $tier = 0
        foreach ($id in $tracks[$chain]) {
            $tier++
            $path = Join-Path $source "$id.json"
            $spell = Get-Content -LiteralPath $path -Raw -Encoding UTF8 | ConvertFrom-Json
            if ($spell.group -ne $chain -or $spell.learn.tier -ne $tier) { throw "Unexpected spell chain/tier: $id" }
            $target = Join-Path $dest "$id.json"
            Assert-SpellPath $target
            $hash = (Get-FileHash -LiteralPath $path).Hash
            if ([IO.File]::Exists($target) -and (Get-FileHash -LiteralPath $target).Hash -eq $hash) { continue }
            [pscustomobject]@{Source=$path; Target=$target; Old=(Join-Path $backup "$id.json"); Hash=$hash}
        }
    }
)
if ($changes.Count -gt 0) {
    if ($VerifyOnly) { throw "Outdated or missing spell data: $($changes[0].Target)" }
    foreach ($proc in Get-CimInstance Win32_Process -Filter "Name='java.exe' OR Name='javaw.exe'") {
        if ([string]$proc.CommandLine -match '--gameDir' -and ([string]$proc.CommandLine).Replace('/','\').Contains($game)) {
            throw 'Close the target game before switching spell data.'
        }
    }
    Assert-SpellPath $backup
    [void][IO.Directory]::CreateDirectory($backup)
    [void][IO.Directory]::CreateDirectory($dest)
    foreach ($file in $changes) {
        $stage = $file.Old + '.stage'
        [IO.File]::Copy($file.Source,$stage)
        if ((Get-FileHash -LiteralPath $stage).Hash -ne $file.Hash) { throw 'Spell source changed during sync' }
        if ([IO.File]::Exists($file.Target)) { [IO.File]::Replace($stage,$file.Target,$file.Old) }
        else { [IO.File]::Move($stage,$file.Target) }
        if ((Get-FileHash -LiteralPath $file.Target).Hash -ne $file.Hash) { throw "Failed to verify $($file.Target)" }
    }
    Write-Host "Previous spell files: $backup"
}
Write-Host "Verified 20 team spell definitions ($($changes.Count) updated)."
