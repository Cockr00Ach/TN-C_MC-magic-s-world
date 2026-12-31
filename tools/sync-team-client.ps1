param(
    [string]$GameDir,
    [switch]$LocalBuild,
    [switch]$VerifyOnly,
    [ValidateRange(0, 1440)][int]$WaitMinutes = 60
)
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot '_common.ps1')

function Get-RunningGameDirs {
    foreach ($proc in Get-CimInstance Win32_Process -Filter "Name='java.exe' OR Name='javaw.exe'") {
        # Launch arguments can contain access tokens. Extract only the instance directory.
        $match = [regex]::Match([string]$proc.CommandLine, '(?i)(?:^|\s)--gameDir(?:=|\s+)(?:"([^"]+)"|(\S+))')
        if ($match.Success) {
            $path = ($match.Groups[1].Value + $match.Groups[2].Value)
            if ([IO.Path]::IsPathRooted($path)) { [IO.Path]::GetFullPath($path).TrimEnd('\','/') }
        }
    }
}

function Resolve-TeamInstance([string]$explicit) {
    $workPack = Find-TncWorkPack
    if (!$workPack) { throw 'Cannot identify base pack in this checkout.' }
    $name = Split-Path $workPack -Leaf
    if (!$explicit -and $env:TNC_LIVE_ROOT) { $explicit = Join-Path $env:TNC_LIVE_ROOT $name }
    if ($explicit) {
        $dir = (Get-Item -LiteralPath $explicit).FullName
    } else {
        $active = @(Get-RunningGameDirs | Where-Object { (Split-Path $_ -Leaf) -eq $name } | Sort-Object -Unique)
        if ($active.Count -eq 1) { $dir = $active[0] }
        else {
            $candidates = @(
                $appDataVersion = Join-Path $env:APPDATA ".minecraft\versions\$name"
                if (Test-Path -LiteralPath $appDataVersion) { $appDataVersion }
                foreach ($drive in Get-PSDrive -PSProvider FileSystem | Where-Object { $_.Name.Length -eq 1 }) {
                    foreach ($place in @('.minecraft','*\.minecraft','*\*\.minecraft','*\*\*\.minecraft')) {
                        $pattern = Join-Path $drive.Root "$place\versions\$name"
                        Get-Item -Path $pattern -ErrorAction SilentlyContinue | ForEach-Object { $_.FullName }
                    }
                }
            )
            $candidates = @($candidates | Where-Object { Test-Path -LiteralPath (Join-Path $_ 'mods') -PathType Container } | Sort-Object -Unique)
            if ($candidates.Count -ne 1) {
                throw "Expected one installed PCL base pack. Candidates: $($candidates -join ', '). Re-run with -GameDir from the actual PCL profile."
            }
            $dir = $candidates[0]
        }
    }
    if ($dir -eq $workPack -or !(Test-Path -LiteralPath (Join-Path $dir 'mods') -PathType Container) -or
        !(Test-Path -LiteralPath (Join-Path $dir 'config') -PathType Container)) {
        throw "Expected an installed gameDir with mods and config, separate from the source mirror: $dir"
    }
    return $dir.TrimEnd('\','/')
}

function Confirm-ReleaseSource($lock) {
    # Tree IDs work for shallow clones. Documentation-only commits may follow the build.
    foreach ($entry in $lock.sourceTrees.PSObject.Properties) {
        $actual = & git -C $TncRepoRoot rev-parse --verify "HEAD:$($entry.Name)"
        if ($LASTEXITCODE -ne 0 -or $actual -ne $entry.Value) {
            throw "The pinned runtime predates the pulled source ($($entry.Name)). Update the release lock before installing this build."
        }
    }
}

function Sync-ModernFix([string]$dir) {
    $file = Join-Path $dir 'config\modernfix-mixins.properties'
    $exists = [IO.File]::Exists($file)
    $content = if ($exists) { [IO.File]::ReadAllText($file) } else { '' }
    $key = 'mixin.perf.dynamic_resources=true'
    $pattern = '(?m)^[ \t\f]*mixin\.perf\.dynamic_resources(?:(?:[ \t\f]*[=:][ \t\f]*|[ \t\f]+)[^\r\n]*)?(?:\r?\n|\z)'
    $hits = [regex]::Matches($content, $pattern)
    if ($hits.Count -eq 1 -and $hits[0].Value.Trim() -match '^mixin\.perf\.dynamic_resources\s*=\s*true$') { return }
    if ($VerifyOnly) { throw "Expected exactly one $key in $file" }
    $nl = if ($content.Contains("`n") -and !$content.Contains("`r`n")) { "`n" } else { "`r`n" }
    $updated = [regex]::Replace($content, $pattern, '')
    if ($updated.Length -and !$updated.EndsWith("`n")) { $updated += $nl }
    $updated += $key + $nl
    $id = [guid]::NewGuid().ToString('N')
    $stage = "$file.$id.tmp"
    try {
        [IO.File]::WriteAllText($stage, $updated, [Text.UTF8Encoding]::new($false))
        if ($exists) {
            $backup = Join-Path $dir "backups\tnc-team\$id\modernfix-mixins.properties"
            [void][IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($backup))
            if ([IO.File]::ReadAllText($file) -cne $content) { throw "Config changed during sync: $file" }
            [IO.File]::Replace($stage, $file, $backup)
        } else { [IO.File]::Move($stage, $file) }
    } finally { if ([IO.File]::Exists($stage)) { [IO.File]::Delete($stage) } }
    $got = [regex]::Matches([IO.File]::ReadAllText($file), $pattern)
    if ($got.Count -ne 1 -or $got[0].Value.Trim() -ne $key) { throw "ModernFix verification failed: $file" }
}

function Move-OldWarriorOverlays([string]$dir) {
    $overlays = @{
        'tnc-warrior-arsenal.zip' = @(
            'F6245904D025FC262577C84ADD67E5D93705C94483177BE01C9F57396C5163D5',
            '09028EE7C5242D379A5B313C4B7178194810E6A26F04DD7C8BEE8D0DA7C9C635',
            '7E7C7176E26F6BFD4E17215361C4E2DB54B0A0D09D6B351A44D32B1CB6040045',
            '1AB38A80322C89C30F76DD1BB3F3EF2D8E4C358F22EC4B40550C5F49E1260534'
        )
        'tnc-warrior-inventory-icons.zip' = @('482C57E6601C6C966DDD6262A5C162FE3796A18C00E3B0F3DFAD234185BD5A94')
    }
    foreach ($name in $overlays.Keys) {
        $path = Join-Path $dir "config/openloader/resources/$name"
        if (![IO.File]::Exists($path)) { continue }
        if ((Get-FileHash -LiteralPath $path -Algorithm SHA256).Hash -notin $overlays[$name]) {
            Write-Warning "A locally modified weapon overlay remains enabled: $name"
            continue
        }
        if ($VerifyOnly) { throw "Obsolete team weapon overlay is still active: $path" }
        $id = [guid]::NewGuid().ToString('N')
        $backup = Join-Path $dir "backups/tnc-team/$id/$name"
        [void][IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($backup))
        [IO.File]::Move($path, $backup)
    }
}

function Assert-WarriorLocalPath([string]$dir, [string]$path) {
    $root = [IO.Path]::GetFullPath($dir).TrimEnd('\', '/')
    for ($cursor = [IO.Path]::GetFullPath($path); $cursor -ne $root; $cursor = [IO.Path]::GetDirectoryName($cursor)) {
        if (!$cursor) { throw "Path outside target instance: $path" }
        if (([IO.File]::Exists($cursor) -or [IO.Directory]::Exists($cursor)) -and
            ([IO.File]::GetAttributes($cursor) -band [IO.FileAttributes]::ReparsePoint)) {
            throw "Review the linked weapon overlay or backup directory before syncing: $cursor"
        }
    }
}

function Move-OldWarriorModels([string]$dir) {
    $manifest = Join-Path $PSScriptRoot 'tnc-warrior-model-migration.json'
    $legacy = (Get-Content -Raw -Encoding UTF8 -LiteralPath $manifest | ConvertFrom-Json).PSObject.Properties
    $overlay = Join-Path $dir 'config/openloader/resources/TN-C'
    if (![IO.Directory]::Exists($overlay)) { return }
    Assert-WarriorLocalPath $dir $overlay

    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $jar = [IO.Compression.ZipFile]::OpenRead((Join-Path $dir 'mods/tnc-1.0.0.jar'))
    $backupRoot = Join-Path $dir ("backups/tnc-team/" + [guid]::NewGuid().ToString('N') + '/warrior-models')
    try {
        foreach ($item in $legacy) {
            $relative = $item.Name
            if ($relative -cnotmatch '^assets/tnc/models/item/(warrior_ghost/)?[a-z0-9_]+\.json$') {
                throw "Invalid warrior model migration path: $relative"
            }
            $path = Join-Path $overlay $relative
            if (![IO.File]::Exists($path)) { continue }
            Assert-WarriorLocalPath $dir $path
            $entry = $jar.GetEntry($relative)
            if (!$entry) { throw "The installed team JAR lacks the warrior model: $relative" }

            $current = (Get-FileHash -LiteralPath $path -Algorithm SHA256).Hash
            $stream = $entry.Open()
            try { $wanted = (Get-FileHash -InputStream $stream -Algorithm SHA256).Hash }
            finally { $stream.Dispose() }
            if ($current -eq $wanted) { continue }
            if ($current -notin $item.Value) {
                Write-Warning "A locally modified model may override the team weapon: $relative"
                continue
            }
            if ($VerifyOnly) { throw "An old team weapon model is still active: $relative" }
            $backup = Join-Path $backupRoot $relative
            Assert-WarriorLocalPath $dir $backup
            [void][IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($backup))
            if ((Get-FileHash -LiteralPath $path -Algorithm SHA256).Hash -ne $current) {
                throw "Weapon overlay changed during sync: $relative"
            }
            [IO.File]::Move($path, $backup)
        }
    } finally {
        $jar.Dispose()
    }
}

function Move-RetiredSpellOverrides([string]$dir) {
    $retired = @{
        earth_stir = @('C68A7C1A4F8D789C0570364A7EFAE9BA6D3F83D1A58B75CACF647E0945179C12', '75180A62D1ADCBCE0E9B027E57DD7018F3DA9E7B38CCE6F5D45324B0298765D7')
        earth_rift = @('28A2BD76521AEA49EE02C3EA6B75EFA2D98D6E529ADBF20A3CA58417C4286CF9', '0D775FB038A0A634D0449576E654CA46BD4619AF66634832B05D0A490D322B98')
        star_quake = @('5791A61B40944E4575135EE80B5421C03FA313D0C0E34AE27C000ADFB4D28BB2', '254595E6A39C235AE6D3A436B6EBCE90CCE8F7704D619E82EF6FF1C2746037F6')
    }
    $backupRoot = Join-Path $dir ("backups/tnc-team/" + [guid]::NewGuid().ToString('N') + '/spell-overrides')
    foreach ($name in $retired.Keys) {
        $relative = "kubejs/data/tnc/spells/$name.json"
        $path = Join-Path $dir $relative
        if (![IO.File]::Exists($path)) { continue }
        Assert-WarriorLocalPath $dir $path
        $ownerProfile = Get-Content -LiteralPath (Join-Path $PSScriptRoot 'tnc-origin-profile.json') -Raw -Encoding UTF8 | ConvertFrom-Json
        $ownerFile = Join-Path $TncRepoRoot "modpack/$($ownerProfile.instance)/$relative"
        $installedHash = (Get-FileHash -LiteralPath $path -Algorithm SHA256).Hash
        if ($relative -in $ownerProfile.files -and $installedHash -eq (Get-FileHash -LiteralPath $ownerFile -Algorithm SHA256).Hash) { continue }
        if ($installedHash -notin $retired[$name]) {
            Write-Warning "Local spell override may take precedence over the team JAR: $relative"
            continue
        }
        if ($VerifyOnly) { throw "A retired spell override is still active: $relative" }
        $backup = Join-Path $backupRoot $relative
        Assert-WarriorLocalPath $dir $backup
        [void][IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($backup))
        if ((Get-FileHash -LiteralPath $path -Algorithm SHA256).Hash -notin $retired[$name]) {
            throw "Spell override changed during sync: $relative"
        }
        [IO.File]::Move($path, $backup)
    }
}

function Sync-TeamQuestChapter([string]$dir, [string]$chapter) {
    if (!(Get-ChildItem -LiteralPath (Join-Path $dir 'mods') -Filter 'ftb-quests*.jar' -File)) { return }
    $source = Join-Path $TncRepoRoot "questbook/ftbquests/chapters/$chapter.snbt"
    $target = Join-Path $dir "config/ftbquests/quests/chapters/$chapter.snbt"
    $wanted = (Get-FileHash -LiteralPath $source -Algorithm SHA256).Hash
    $previous = if ([IO.File]::Exists($target)) { (Get-FileHash -LiteralPath $target -Algorithm SHA256).Hash }
    if ($previous -eq $wanted) { return }
    if ($VerifyOnly) { throw "Team quest chapter is out of sync: $target" }
    [void][IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($target))
    $id = [guid]::NewGuid().ToString('N')
    $stage = "$target.$id.tmp"
    try {
        [IO.File]::Copy($source, $stage)
        if ((Get-FileHash -LiteralPath $stage -Algorithm SHA256).Hash -ne $wanted) { throw "Staging failed: $target" }
        if ($previous) {
            $backup = Join-Path $dir "backups/tnc-team/$id/$chapter.snbt"
            [void][IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($backup))
            if ((Get-FileHash -LiteralPath $target -Algorithm SHA256).Hash -ne $previous) { throw "Chapter changed during sync: $target" }
            [IO.File]::Replace($stage, $target, $backup)
        } else { [IO.File]::Move($stage, $target) }
    } finally { if ([IO.File]::Exists($stage)) { [IO.File]::Delete($stage) } }
    if ((Get-FileHash -LiteralPath $target -Algorithm SHA256).Hash -ne $wanted) { throw "Quest chapter verification failed: $target" }
}

function Sync-ArsenalIcons([string]$dir) {
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $jar = [IO.Compression.ZipFile]::OpenRead((Join-Path $dir 'mods/tnc-1.0.0.jar'))
    $overlay = Join-Path $dir 'config/openloader/resources/TN-C'
    $known = Get-Content -Raw -Encoding UTF8 -LiteralPath (Join-Path $PSScriptRoot 'legacy-arsenal-icons.json') | ConvertFrom-Json
    try {
        if (!$jar.GetEntry('com/tnc/tnc/warrior/client/WarriorInventoryIcons.class')) { throw 'Missing built-in arsenal renderer' }
        $base = Join-Path $TncRepoRoot 'src/main/resources'
        $icons = @(Get-ChildItem -LiteralPath (Join-Path $base 'assets/tnc/textures/item/arsenal_icons') -Filter '*.png' -File)
        if (!$icons.Count) { throw 'No arsenal source icons' }
        foreach ($icon in $icons) {
            $key = "assets/tnc/textures/item/arsenal_icons/$($icon.Name)"
            $entry = $jar.GetEntry($key)
            if (!$entry -or !$jar.GetEntry("assets/tnc/models/item/arsenal_icons/$($icon.BaseName).json")) { throw "Missing released weapon icon/model: $key" }
            $stream = $entry.Open()
            try { $sha = (Get-FileHash -InputStream $stream -Algorithm SHA256).Hash } finally { $stream.Dispose() }
            if ($sha -ne (Get-FileHash -LiteralPath $icon.FullName).Hash) { throw "Unreleased weapon icon: $key" }
            $override = Join-Path $overlay $key
            if ([IO.File]::Exists($override)) {
                $got = (Get-FileHash -LiteralPath $override).Hash
                if ($got -ne $sha -and $got -ne $known.$key) { throw "Review custom weapon override: $override" }
            }
        }
        foreach ($item in $known.PSObject.Properties) {
            $relative = $item.Name
            if ($relative -cnotmatch '^(mods/tnc-arsenal-icons-[a-z0-9.-]+[.]jar|assets/tnc/textures/item/arsenal_icons/[a-z0-9_]+[.]png)$') { throw "Invalid icon manifest path: $relative" }
            $path = if ($relative.StartsWith('mods/')) { Join-Path $dir $relative } else { Join-Path $overlay $relative }
            if (![IO.File]::Exists($path)) { continue }
            Assert-WarriorLocalPath $dir $path
            if ((Get-FileHash -LiteralPath $path).Hash -ne $item.Value) { continue }
            if ($VerifyOnly) { throw "Legacy icon override: $path" }
            $dest = Join-Path $dir ("backups/tnc-team/" + [guid]::NewGuid().ToString('N') + '/' + $relative)
            Assert-WarriorLocalPath $dir $dest
            [void][IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($dest))
            [IO.File]::Move($path,$dest)
        }
        if (Get-ChildItem -LiteralPath (Join-Path $dir 'mods') -File -Filter 'tnc-arsenal-icons*.jar') { throw 'Review standalone arsenal renderer before playing' }
        Write-Host "Verified $($icons.Count) native arsenal icons and models."
    } finally { $jar.Dispose() }
}

function Sync-OriginProfile([string]$dir) {
    $profile = Get-Content -LiteralPath (Join-Path $PSScriptRoot 'tnc-origin-profile.json') -Raw -Encoding UTF8 | ConvertFrom-Json
    $sourceRoot = Join-Path $TncRepoRoot "modpack/$($profile.instance)"
    $archive = Join-Path $dir 'backups/tnc-origin'
    $utf8 = New-Object System.Text.UTF8Encoding($false)
    # A server script without its startup registry used to pass VerifyOnly.
    foreach ($pattern in @('kubejs/startup_scripts/warrior*.js','kubejs/server_scripts/warrior*.js','kubejs/assets/kubejs/textures/item/war_*.png')) {
        foreach ($asset in (Get-ChildItem -Path (Join-Path $sourceRoot $pattern) -File)) {
            $rel = $asset.FullName.Substring($sourceRoot.Length + 1).Replace('\','/')
            if ($rel -notin $profile.files) { throw "Warrior asset not distributed by Origin profile: $rel" }
        }
    }
    foreach ($relative in $profile.files) {
        if ($relative -notmatch '^kubejs/[a-zA-Z0-9_./-]+$' -or $relative -match '(^|/)\.\.(/|$)') {
            throw "Invalid Origin profile path: $relative"
        }
        $source = Join-Path $sourceRoot $relative
        $target = Join-Path $dir $relative
        $wanted = (Get-FileHash -LiteralPath $source -Algorithm SHA256).Hash
        $current = if ([IO.File]::Exists($target)) { (Get-FileHash -LiteralPath $target -Algorithm SHA256).Hash }
        if ($wanted -eq $current) { continue }
        if ($VerifyOnly) { throw "Origin profile file is out of sync: $relative" }
        [void][IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($target))
        $stage = "$target.$([guid]::NewGuid().ToString('N')).tmp"
        try {
            [IO.File]::Copy($source, $stage)
            if ($current) {
                $backup = Join-Path $archive "$relative.$current"
                [void][IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($backup))
                [IO.File]::Replace($stage, $target, $backup)
            } else { [IO.File]::Move($stage, $target) }
        } finally { if ([IO.File]::Exists($stage)) { [IO.File]::Delete($stage) } }
    }
    # Archive only the superseded personal story definitions. Leave saves, FTB and side quests alone.
    $legacy = 's1_self s1_guild s1_zhuang s1_shield s1_leave s2_bell s2_wall s2_mountain s2_see s2_door s3_gate s3_him s3_account s3_stone s4_hand s4_lynn s4_ge s4_stones'.Split(' ')
    $obsolete = @($legacy | ForEach-Object { "data/tnc/whisperingquests/tasks/main/$_.json" })
    $obsolete += @('data/tnc/whisperingquests/chapters/s3.json', 'data/tnc/whisperingquests/chapters/s4.json',
                   'server_scripts/world/tnc_zombie_story_repair.js','server_scripts/world/tnc_bell_handoff.js')
    foreach ($file in $obsolete) {
        $target = Join-Path $dir "kubejs/$file"
        if (![IO.File]::Exists($target)) { continue }
        if ($VerifyOnly) { throw "Retired story file active: $file" }
        $destination = Join-Path $archive "legacy-story/$file.$([guid]::NewGuid().ToString('N'))"
        Assert-WarriorLocalPath $dir $target
        Assert-WarriorLocalPath $dir $destination
        [void][IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($destination))
        [IO.File]::Move($target,$destination)
    }
    # Beyond Storage requires Beyond Dimensions. Retire the add-on first, including on already migrated clients.
    $legacyStorage = @(
        Get-ChildItem -LiteralPath (Join-Path $dir 'mods') -Filter 'BS_addon_forge-*.jar' -File
        Get-ChildItem -LiteralPath (Join-Path $dir 'mods') -Filter 'beyonddimensions-*.jar' -File
    )
    foreach ($jar in $legacyStorage) {
        if ($VerifyOnly) { throw "Legacy Beyond Dimensions or Beyond Storage mod is still active: $($jar.Name)" }
        $destination = "$($jar.FullName).disabled"
        if ([IO.File]::Exists($destination)) {
            [void][IO.Directory]::CreateDirectory($archive)
            $destination = Join-Path $archive "$($jar.Name).$([guid]::NewGuid().ToString('N')).disabled"
        }
        [IO.File]::Move($jar.FullName, $destination)
    }
    if (!(Get-ChildItem -LiteralPath (Join-Path $dir 'mods') -Filter 'ftb-quests*.jar' -File)) { return }
    foreach ($chapter in $profile.chapters) {
        if ($chapter -notmatch '^om_[a-z_]+$') { throw "Invalid Origin chapter: $chapter" }
        Sync-TeamQuestChapter $dir $chapter
    }
    $groupPath = Join-Path $dir 'config/ftbquests/quests/chapter_groups.snbt'
    $groups = Get-Content -LiteralPath (Join-Path $TncRepoRoot 'questbook/ftbquests/origin_groups.snbt') -Raw -Encoding UTF8 | ConvertFrom-Json
    $existing = if ([IO.File]::Exists($groupPath)) { [IO.File]::ReadAllText($groupPath, $utf8) } else { "{chapter_groups: []}" }
    $missing = @($groups.chapter_groups | Where-Object { $existing -notmatch ('"' + $_.id + '"') })
    if ($missing.Count) {
        if ($VerifyOnly) { throw 'Origin chapter groups are missing.' }
        $slot = [regex]::Match($existing, '"?chapter_groups"?\s*:\s*\[')
        if (!$slot.Success) { throw "Could not locate chapter_groups in $groupPath" }
        $offset = $slot.Index + $slot.Length
        $rows = @($missing | ForEach-Object { "{id: `"$($_.id)`", title: `"$($_.title)`"}" })
        $tail = $existing.Substring($offset)
        $separator = if ($tail -match '^\s*\]') { '' } else { ',' }
        $updated = $existing.Insert($offset, ($rows -join ',') + $separator)
        $stage = "$groupPath.$([guid]::NewGuid().ToString('N')).tmp"
        try {
            [IO.File]::WriteAllText($stage, $updated, $utf8)
            if ([IO.File]::Exists($groupPath)) {
                [void][IO.Directory]::CreateDirectory($archive)
                [IO.File]::Replace($stage, $groupPath, (Join-Path $archive "chapter_groups-$([guid]::NewGuid().ToString('N')).snbt"))
            } else { [IO.File]::Move($stage, $groupPath) }
        } finally { if ([IO.File]::Exists($stage)) { [IO.File]::Delete($stage) } }
    }
    foreach ($chapter in $profile.retired) {
        if ($chapter -notmatch '^[a-zA-Z0-9_]+\.snbt$') { throw "Invalid retired chapter: $chapter" }
        $active = Join-Path $dir "config/ftbquests/quests/chapters/$chapter"
        if (![IO.File]::Exists($active)) { continue }
        if ($VerifyOnly) { throw "Retired Origin chapter is still active: $chapter" }
        $destination = Join-Path $archive "retired/$chapter.$((Get-FileHash -LiteralPath $active -Algorithm SHA256).Hash)"
        [void][IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($destination))
        if ([IO.File]::Exists($destination)) { [IO.File]::Delete($active) }
        else { [IO.File]::Move($active, $destination) }
    }
    Write-Host "Verified Origin profile: $($profile.chapters.Count) chapters and $($profile.files.Count) KubeJS files."
}

$lock = Get-Content -Raw -Encoding UTF8 -LiteralPath (Join-Path $PSScriptRoot 'tnc-client-release.lock.json') | ConvertFrom-Json
if ($LocalBuild) { & (Join-Path $PSScriptRoot 'use-local-build.ps1') $lock }
Confirm-ReleaseSource $lock
$dir = Resolve-TeamInstance $GameDir
Write-Host "PCL gameDir: $dir"
if (!(Get-ChildItem -LiteralPath (Join-Path $dir 'mods') -Filter 'modernfix*.jar' -File)) {
    throw 'ModernFix is missing. This is not the expected installed base pack.'
}
if (!$VerifyOnly) {
    $deadline = (Get-Date).AddMinutes($WaitMinutes)
    $waiting = $false
    while (@(Get-RunningGameDirs) -contains $dir) {
        if ((Get-Date) -ge $deadline) { throw 'Target Minecraft instance is still running. Resume the same sync after the game closes.' }
        if (!$waiting) { Write-Host 'Waiting for this Minecraft instance to exit...'; $waiting = $true }
        Start-Sleep -Seconds 5
    }
    & (Join-Path $PSScriptRoot 'preserve-local-pack-assets.ps1') -GameDir $dir
    if (!$?) { throw 'Local pack asset migration failed before replacing the old TN-C jar.' }
}
& (Join-Path $PSScriptRoot 'sync-expedition-forge.ps1') -GameDir $dir -VerifyOnly:$VerifyOnly
if (!$?) { throw 'Expedition Forge install or verification failed.' }
$installer = Join-Path $PSScriptRoot 'sync-skyhaven-client.ps1'
& $installer -GameDir $dir -LocalBuild:$LocalBuild -VerifyOnly:$VerifyOnly
if (!$?) { throw 'Client install or verification failed.' }
& (Join-Path $PSScriptRoot 'sync-team-wands.ps1') -GameDir $dir -LocalBuild:$LocalBuild -VerifyOnly:$VerifyOnly
if (!$?) { throw 'Team wand resource verification failed.' }
& (Join-Path $PSScriptRoot 'sync-team-spells.ps1') -GameDir $dir -VerifyOnly:$VerifyOnly
if (!$?) { throw 'Team magic data verification failed.' }
& (Join-Path $PSScriptRoot 'sync-team-jewelry.ps1') -GameDir $dir -VerifyOnly:$VerifyOnly
if (!$?) { throw 'Elemental jewelry verification failed.' }
Sync-ModernFix $dir
Sync-OriginProfile $dir
Move-OldWarriorOverlays $dir
Move-OldWarriorModels $dir
Sync-ArsenalIcons $dir
& (Join-Path $PSScriptRoot 'sync-dining.ps1') -GameDir $dir -VerifyOnly:$VerifyOnly
& (Join-Path $PSScriptRoot 'sync-karambit.ps1') -GameDir $dir -VerifyOnly:$VerifyOnly
Move-RetiredSpellOverrides $dir
if ([IO.File]::Exists((Join-Path $dir "config/ftbquests/quests/chapters/tnc_play_04_expedition.snbt"))) {
    Sync-TeamQuestChapter $dir "tnc_play_04_expedition"
}
# ForgeQuest also grants vanilla advancements in distributions without the optional FTB chapter.
if (Test-Path -LiteralPath (Join-Path $TncRepoRoot 'questbook/ftbquests/chapters/tnc_smithy.snbt') -PathType Leaf) {
    Sync-TeamQuestChapter $dir "tnc_smithy"
} else {
    Write-Warning 'Optional tnc_smithy.snbt not distributed in this checkout. Smithy chapter left untouched and not verified.'
}
if ($env:PROCESSOR_ARCHITECTURE -eq 'AMD64' -or $env:PROCESSOR_ARCHITEW6432 -eq 'AMD64') {
    & (Join-Path $PSScriptRoot 'install-free-magic-voice.ps1') -GameDir $dir -VerifyOnly:$VerifyOnly
} else {
    Write-Warning 'Automatic voice runtime setup requires Windows x64. See tools/free_magic_voice/README.md.'
}
& (Join-Path $TncRepoRoot 'menuclient/sync.ps1') -GameDir $dir -VerifyOnly:$VerifyOnly
Write-Host "Verified team runtime $($lock.sourceCommit) SHA256 $($lock.entry.sha256), dependencies, wands, ModernFix and the Academy chapter if FTB Quests is installed."
