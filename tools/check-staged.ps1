# Reject staged files that should never enter this repository.
#
#   Run by the pre-commit hook (tools/git-hooks/pre-commit), or by hand:
#     powershell -NoProfile -ExecutionPolicy Bypass -File tools\check-staged.ps1
#
#   Why this exists:
#     On 2026-09-16 the very first commit silently swallowed the 1.5 GB modpack
#     zip sitting in the repo root, and .git ballooned to 1545 MB. A single
#     `git add -A` is all it takes - .gitignore only helps for patterns someone
#     remembered to write down. So the rule is enforced mechanically instead.
#
#   Health baseline for this repo: ~309 files / ~1.6 MB total.
#   If a commit suddenly reports far more, something big got in.
#
#   This file is deliberately pure ASCII (no UTF-8 BOM needed on a GBK host).

param(
    # Any staged file larger than this (MB) is rejected.
    [double]$MaxMB = 2.0,

    # Report problems but exit 0 (used for a dry run).
    [switch]$WarnOnly
)

$ErrorActionPreference = 'Stop'

$repoRoot = Split-Path $PSScriptRoot -Parent

# ---------------------------------------------------------------- staged list
$staged = @(& git -C $repoRoot -c core.quotepath=false diff --cached --name-only --diff-filter=ACMR 2>$null)
if ($LASTEXITCODE -ne 0) {
    Write-Output 'check-staged: not a git repository (or git not on PATH) - skipping.'
    exit 0
}
if ($staged.Count -eq 0) {
    Write-Output 'check-staged: nothing staged (working tree matches HEAD) - ok'
    exit 0
}

# ---------------------------------------------------------------- path rules
# Anything matching one of these must never be committed. Each entry is
# (regex, why). The regex runs against the repo-relative path with '/'.
$forbidden = @(
    @('(^|/)mods/[^/]+\.jar$',          'third-party mod jar (copyright + size)'),
    @('\.(zip|7z|rar)$',                'archive - the modpack zip alone is 1.5 GB'),
    @('^libs/[^/]+\.jar$',              'third-party jar for compiling; fetched by tools/fetch-libs.ps1'),
    @('(^|/)\.connector/',              'Connector-remapped third-party mods'),
    @('(^|/)tlm_custom_pack/',          '37 MB maid model pack'),
    @('(^|/)build/',                    'build output'),
    @('(^|/)run/',                      'dev run directory (world saves, logs)'),
    @('(^|/)\.gradle/',                 'gradle cache'),
    @('(^|/)logs?/[^/]+\.log$',         'log file'),
    @('\.(class|dll|so|dylib)$',        'compiled binary')
)

$problems = New-Object System.Collections.Generic.List[string]

# The packaged Skyhaven template is a first-party runtime resource. Its exact
# path is the only allowed archive, with a distinct size ceiling below.
$skyhavenTemplate = 'src/main/resources/data/tnc/skyhaven/starter.zip'
foreach ($f in $staged) {
    $path = $f -replace '\\', '/'
    foreach ($rule in $forbidden) {
        if ($path -match $rule[0]) {
            if ($path -ceq $skyhavenTemplate -and $rule[1] -like 'archive -*') { continue }
            $problems.Add(("  [forbidden] {0}`n              -> {1}" -f $f, $rule[1]))
            break
        }
    }
}

# ---------------------------------------------------------------- size rules
# One deliberate exception: our own background music. It is the only thing in
# this repo that is legitimately larger than the limit (14 tracks, ~45 MB total,
# committed on purpose on 2026-09-21 so that a fresh `gradlew build` produces a
# jar WITH music - see src/main/resources/assets/tnc/sounds/music/).
# Everything else still obeys $MaxMB.
# The three user-provided inn tracks are also intentional build resources.
# Original generated 1254px GUI plate (2.74 MiB), retained without lossy edits.
# Exact-path exception only; other images and generated artifacts keep the 2 MB guard.
$sizeExempt = '^(src/main/resources/assets/tnc/sounds/(music/travel/.*|tavern/(wander_ward(_1)?|tavern_third))\.ogg|src/main/resources/assets/tnc/textures/gui/arcane_grimoire\.png)$'

# Authored dragon source models and the runtime mesh are intentional project
# resources, not third-party packs. Exact paths only, still capped at 20 MiB.
$authoredDragonAssets = @(
    # Generated wind boss texture atlas, retained at original pixel resolution.
    'art/generated/element_boss_blocks/wind_atlas.png',
    # CC0 calligraphy brush source; provenance is stored beside the model.
    'model-source/ink-calligraphy-brush/source.glb',
    'model-source/ink-celestial-dragon/ink_celestial_dragon.bbmodel',
    'model-source/ink-celestial-dragon/ink_celestial_dragon_flight.bbmodel',
    'model-source/ink-celestial-dragon/ink_celestial_dragon.glb',
    'src/main/resources/assets/tnc/meshes/ink_celestial_dragon.mesh'
)

$authoredRuntimeLimits = @{
    $skyhavenTemplate = 5MB
    'src/main/resources/assets/tnc/animations/entity/warrior_signatures.json' = 48MB
    'src/main/resources/assets/tnc/textures/entity/sanctum/seraph.png' = 3MB
}

$totalBytes = 0
$mergeHead = @(& git -C $repoRoot rev-parse -q --verify MERGE_HEAD 2>$null)
foreach ($f in $staged) {
    $full = Join-Path $repoRoot ($f -replace '/', '\')
    if (-not (Test-Path -LiteralPath $full)) { continue }
    $len = (Get-Item -LiteralPath $full).Length
    $totalBytes += $len
    if (($f -replace '\\', '/') -match $sizeExempt) { continue }
    if (($authoredDragonAssets -contains ($f -replace '\\', '/')) -and $len -le 20MB) { continue }
    $knownLimit = $authoredRuntimeLimits[$f -replace '\\', '/']
    if ($knownLimit -and $len -le $knownLimit) { continue }
    if ($len -gt ($MaxMB * 1MB)) {
        # A merge may bring in assets already published by its other parent.
        # Identical staged blobs add no new large object; modified/new blobs
        # still obey the normal size guard. Forbidden paths remain blocked.
        if ($mergeHead.Count -eq 1) {
            $parentBlob = @(& git -C $repoRoot rev-parse --verify ('{0}:{1}' -f $mergeHead[0], $f) 2>$null)
            $stagedBlob = @(& git -C $repoRoot rev-parse --verify (':' + $f) 2>$null)
            if ($parentBlob.Count -eq 1 -and $stagedBlob.Count -eq 1 -and $parentBlob[0] -eq $stagedBlob[0]) { continue }
        }
        $problems.Add(("  [too big]   {0}`n              -> {1:N1} MB (limit {2} MB)" -f $f, ($len / 1MB), $MaxMB))
    }
}

# ---------------------------------------------------------------- verdict
if ($problems.Count -gt 0) {
    Write-Output ' '
    Write-Output '============================================================'
    Write-Output ' COMMIT REJECTED - staged files that must not be committed:'
    Write-Output '============================================================'
    foreach ($p in $problems) { Write-Output $p }
    Write-Output ' '
    Write-Output 'How to fix:'
    Write-Output '  unstage them      :  git reset HEAD <file>'
    Write-Output '  or unstage all    :  git reset'
    Write-Output '  keep the file on disk, just not in git - add a pattern to .gitignore'
    Write-Output '  (do NOT use "git add -f": that bypasses .gitignore on purpose)'
    Write-Output ' '
    Write-Output 'The modpack itself is shared separately (a 1.5 GB zip over a file host),'
    Write-Output 'never through this repository.'
    Write-Output ' '
    if ($WarnOnly) { Write-Output '(warn only - not blocking)'; exit 0 }
    exit 1
}

# ---------------------------------------------------------------- ok summary
Write-Output ("check-staged: {0} file(s), {1:N2} MB - ok" -f $staged.Count, ($totalBytes / 1MB))
exit 0
