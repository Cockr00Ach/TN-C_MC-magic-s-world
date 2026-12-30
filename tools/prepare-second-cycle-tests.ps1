param([Parameter(Mandatory=$true)][string]$GameDir)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$deps = Join-Path $root 'work/second-cycle-deps'
$fixture = Join-Path $root 'work/second-cycle-server-tests/kubejs'
$source = Join-Path $root ('modpack/' + (Split-Path -Leaf $GameDir) + '/kubejs')
New-Item -ItemType Directory -Force -Path $deps,$fixture | Out-Null
foreach ($file in @('architectury-9.2.14-forge','ftb-library-forge-2001.2.13','ftb-teams-forge-2001.3.2',
    'p1neros-dialogue-lib-2.3.0-mc1.20.1-forge','whisperingquests-3.2','rhino-forge-2001.2.3-build.10','kubejs-forge-2001.6.5-build.26')) {
    $name = $file -replace '(-mc1\.20\.1)?-forge$', ''
    Copy-Item -LiteralPath (Join-Path $GameDir "mods/$file.jar") -Destination (Join-Path $deps "$name.jar")
}
# A fresh task directory prevents removed definitions from surviving a fixture refresh.
$tasks = Join-Path $fixture 'data/tnc/whisperingquests'
if (Test-Path -LiteralPath $tasks) {
    $previous = Join-Path $root ('work/second-cycle-fixture-' + [guid]::NewGuid().ToString('N'))
    Move-Item -LiteralPath $tasks -Destination $previous
}
foreach ($file in @('startup_scripts/item/warrior_badges.js','startup_scripts/item/tnc_yan_waystone.js','data/tnc/recipes/yan_waystone.json','server_scripts/world/tnc_second_cycle_story.js',
    'server_scripts/world/tnc_quest_start.js','server_scripts/world/tnc_story_guide.js','server_scripts/warrior_ascension_quests.js',
    'data/tnc/sky_island/manifest.json','data/tnc/whisperingquests/chapters/*.json',
    'data/tnc/whisperingquests/tasks/main/*.json')) {
    $dest = Join-Path $fixture (Split-Path -Parent $file)
    New-Item -ItemType Directory -Force -Path $dest | Out-Null
    Copy-Item -Path (Join-Path $source $file) -Destination $dest
}
