[CmdletBinding()]
param(
    [string]$RepoRoot = '',
    [string]$ArchiveRoot = 'W:\TNC-Archive\ModTest',
    [int]$WorkAgeDays = 14,
    [int]$BackupAgeDays = 14,
    [int]$RunAgeDays = 30,
    [int]$TempAgeDays = 7,
    [int]$RootArchiveAgeDays = 7,
    [switch]$Apply,
    [switch]$Quiet
)

$ErrorActionPreference = 'Stop'
if ([string]::IsNullOrWhiteSpace($RepoRoot)) {
    $RepoRoot = Split-Path -Parent (Split-Path -Parent $PSCommandPath)
}

function Get-DriveReport {
    $rows = @()
    foreach ($drive in Get-CimInstance Win32_LogicalDisk -Filter "DriveType=3") {
        if ($drive.DeviceID -notin @('C:', 'D:', 'W:')) { continue }
        $rows += [pscustomobject]@{
            Drive = $drive.DeviceID
            FreeGB = [math]::Round($drive.FreeSpace / 1GB, 2)
            SizeGB = [math]::Round($drive.Size / 1GB, 2)
            FreePercent = [math]::Round(100 * $drive.FreeSpace / $drive.Size, 1)
        }
    }
    return $rows
}

function Get-PathSizeBytes {
    param([Parameter(Mandatory)][string]$Path)
    if (!(Test-Path -LiteralPath $Path)) { return [long]0 }
    $item = Get-Item -LiteralPath $Path -Force
    if (!$item.PSIsContainer) { return [long]$item.Length }
    $sum = (Get-ChildItem -LiteralPath $Path -Recurse -File -Force -ErrorAction SilentlyContinue |
            Measure-Object Length -Sum).Sum
    if ($null -eq $sum) { return [long]0 }
    return [long]$sum
}

function Move-ToArchive {
    param(
        [Parameter(Mandatory)][string]$Source,
        [Parameter(Mandatory)][string]$Category
    )
    $resolvedSource = (Get-Item -LiteralPath $Source -Force).FullName
    $resolvedRoot = (Get-Item -LiteralPath $ArchiveRoot -Force).FullName
    if (!$resolvedSource.StartsWith($RepoRoot, [System.StringComparison]::OrdinalIgnoreCase)) {
        throw "Refusing to archive a path outside the repository: $resolvedSource"
    }
    if (!$resolvedRoot.StartsWith('W:\', [System.StringComparison]::OrdinalIgnoreCase)) {
        throw "Refusing to archive outside W:: $resolvedRoot"
    }

    $bytes = Get-PathSizeBytes -Path $resolvedSource
    $targetDir = Join-Path $resolvedRoot $Category
    New-Item -ItemType Directory -Force -Path $targetDir | Out-Null
    $leaf = Split-Path -Leaf $resolvedSource
    $target = Join-Path $targetDir $leaf
    if (Test-Path -LiteralPath $target) {
        $stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
        $target = Join-Path $targetDir ("$leaf-$stamp")
    }

    $item = Get-Item -LiteralPath $resolvedSource -Force
    if ($item.PSIsContainer) {
        New-Item -ItemType Directory -Force -Path $target | Out-Null
        & robocopy $resolvedSource $target /E /MOVE /R:2 /W:2 /NFL /NDL /NJH /NJS /NP | Out-Null
        if ($LASTEXITCODE -ge 8) {
            throw "robocopy failed ($LASTEXITCODE) moving $resolvedSource to $target"
        }
        Remove-Item -LiteralPath $resolvedSource -Recurse -Force -ErrorAction SilentlyContinue
    } else {
        Move-Item -LiteralPath $resolvedSource -Destination $target -Force
    }
    return [pscustomobject]@{
        Kind = 'archive'
        Category = $Category
        Source = $resolvedSource
        Target = $target
        GB = [math]::Round($bytes / 1GB, 2)
    }
}

function Clear-OldTempFiles {
    param(
        [Parameter(Mandatory)][string]$Root,
        [Parameter(Mandatory)][datetime]$Cutoff
    )
    if (!(Test-Path -LiteralPath $Root)) { return [pscustomobject]@{Kind='temp';Path=$Root;Removed=0;GB=0} }
    $resolvedRoot = (Get-Item -LiteralPath $Root -Force).FullName.TrimEnd('\') + '\'
    $removed = 0
    [long]$bytes = 0
    $entries = Get-ChildItem -LiteralPath $Root -Recurse -File -Force -ErrorAction SilentlyContinue |
            Where-Object { $_.LastWriteTime -lt $Cutoff }
    foreach ($entry in $entries) {
        if (!$entry.FullName.StartsWith($resolvedRoot, [System.StringComparison]::OrdinalIgnoreCase)) { continue }
        if ($entry.Name -match '\.(lock|pid)$') { continue }
        $size = Get-PathSizeBytes -Path $entry.FullName
        try {
            Remove-Item -LiteralPath $entry.FullName -Force -ErrorAction Stop
            $removed++
            $bytes += $size
        } catch {
            # Locked temp files are normal; they will be retried on the next pass.
        }
    }
    $emptyDirs = Get-ChildItem -LiteralPath $Root -Recurse -Directory -Force -ErrorAction SilentlyContinue |
            Where-Object { $_.LastWriteTime -lt $Cutoff } |
            Sort-Object { $_.FullName.Length } -Descending
    foreach ($dir in $emptyDirs) {
        try {
            if (@(Get-ChildItem -LiteralPath $dir.FullName -Force -ErrorAction Stop).Count -eq 0) {
                Remove-Item -LiteralPath $dir.FullName -Force -ErrorAction Stop
            }
        } catch {
            # Keep directories that are in use or not empty.
        }
    }
    return [pscustomobject]@{
        Kind = 'temp'
        Path = $Root
        Removed = $removed
        GB = [math]::Round($bytes / 1GB, 2)
    }
}

if (!(Test-Path -LiteralPath $RepoRoot)) {
    throw "Repository root not found: $RepoRoot"
}
$RepoRoot = (Get-Item -LiteralPath $RepoRoot -Force).FullName

$before = Get-DriveReport
if (!$Quiet) {
    Write-Host 'TN-C disk space before:'
    $before | Format-Table -AutoSize | Out-Host
}

if (!$Apply) {
    Write-Host 'Report-only mode. Re-run with -Apply to archive old outputs to W: and clean regenerable temp files.'
    return
}

if (!(Test-Path -LiteralPath 'W:\')) {
    throw 'W: is not mounted; nothing was moved.'
}
New-Item -ItemType Directory -Force -Path $ArchiveRoot | Out-Null
$ArchiveRoot = (Get-Item -LiteralPath $ArchiveRoot -Force).FullName

$actions = @()
$now = Get-Date
$workCutoff = $now.AddDays(-$WorkAgeDays)
$backupCutoff = $now.AddDays(-$BackupAgeDays)
$runCutoff = $now.AddDays(-$RunAgeDays)
$tempCutoff = $now.AddDays(-$TempAgeDays)
$archiveCutoff = $now.AddDays(-$RootArchiveAgeDays)

$activeBuilds = @(Get-Process java, javaw, gradle -ErrorAction SilentlyContinue)
if ($activeBuilds.Count -eq 0) {
    $workRoot = Join-Path $RepoRoot 'work'
    if (Test-Path -LiteralPath $workRoot) {
        foreach ($dir in Get-ChildItem -LiteralPath $workRoot -Directory -Force -ErrorAction SilentlyContinue |
                Where-Object { $_.LastWriteTime -lt $workCutoff -and !$_.Attributes.HasFlag([IO.FileAttributes]::ReparsePoint) }) {
            $actions += Move-ToArchive -Source $dir.FullName -Category 'work'
        }
    }

    $backupsRoot = Join-Path $RepoRoot 'backups'
    if (Test-Path -LiteralPath $backupsRoot) {
        foreach ($dir in Get-ChildItem -LiteralPath $backupsRoot -Directory -Force -ErrorAction SilentlyContinue |
                Where-Object { $_.LastWriteTime -lt $backupCutoff -and !$_.Attributes.HasFlag([IO.FileAttributes]::ReparsePoint) }) {
            $actions += Move-ToArchive -Source $dir.FullName -Category 'backups'
        }
    }

    $runRoot = Join-Path $RepoRoot 'run'
    if (Test-Path -LiteralPath $runRoot) {
        foreach ($dir in Get-ChildItem -LiteralPath $runRoot -Directory -Force -ErrorAction SilentlyContinue |
                Where-Object { $_.Name -like 'building-tests-*' -and $_.LastWriteTime -lt $runCutoff -and !$_.Attributes.HasFlag([IO.FileAttributes]::ReparsePoint) }) {
            $actions += Move-ToArchive -Source $dir.FullName -Category 'run-tests'
        }
    }
} elseif (!$Quiet) {
    Write-Host 'A Java/Gradle build is active; skipping work, backups, and test-world moves.'
}

foreach ($file in Get-ChildItem -LiteralPath $RepoRoot -File -Force -ErrorAction SilentlyContinue |
        Where-Object { $_.Length -ge 100MB -and $_.LastWriteTime -lt $archiveCutoff -and $_.Extension -in @('.zip', '.rar', '.7z') }) {
    $actions += Move-ToArchive -Source $file.FullName -Category 'archives'
}

$tempRoots = @(
    (Join-Path $env:LOCALAPPDATA 'Temp'),
    'C:\Windows\Temp',
    (Join-Path $env:LOCALAPPDATA 'NVIDIA\DXCache'),
    (Join-Path $env:LOCALAPPDATA 'NVIDIA\GLCache')
)
foreach ($tempRoot in $tempRoots) {
    $actions += Clear-OldTempFiles -Root $tempRoot -Cutoff $tempCutoff
}

$after = Get-DriveReport
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$reportDir = Join-Path $ArchiveRoot 'disk-reports'
New-Item -ItemType Directory -Force -Path $reportDir | Out-Null
$report = [pscustomobject]@{
    Timestamp = (Get-Date).ToString('o')
    RepoRoot = $RepoRoot
    ArchiveRoot = $ArchiveRoot
    Before = $before
    After = $after
    Actions = $actions
}
$reportPath = Join-Path $reportDir "disk-report-$stamp.json"
$report | ConvertTo-Json -Depth 6 | Set-Content -LiteralPath $reportPath -Encoding UTF8
$report | ConvertTo-Json -Depth 6 | Set-Content -LiteralPath (Join-Path $reportDir 'latest.json') -Encoding UTF8

if (!$Quiet) {
    Write-Host 'TN-C disk space after:'
    $after | Format-Table -AutoSize | Out-Host
    Write-Host ("Archived {0} item(s); report: {1}" -f @($actions | Where-Object { $_.Kind -eq 'archive' }).Count, $reportPath)
}
