# Opt-in playtest only. Never edit the public download lock or upload unpublished files.
param([Parameter(Mandatory)]$Release)
$ErrorActionPreference='Stop'
$repo=Split-Path -Parent $PSScriptRoot
Add-Type -AssemblyName System.IO.Compression.FileSystem
foreach ($entry in (@($Release.entry)+@($Release.addons))) {
    $file = switch ($entry.name) {
        'tnc-1.0.0.jar' { 'build/libs/tnc-1.0.0.jar' }
        'tnc-wild-wonders-1.0.0.jar' { 'build/libs/tnc-wild-wonders-1.0.0.jar' }
        'tncanimals-1.0.0.jar' { 'animalclient/build/libs/tncanimals-1.0.0.jar' }
        default { throw "No local build mapping for $($entry.name)" }
    }
    $path=Join-Path $repo $file
    $entry | Add-Member -NotePropertyName localArtifact -NotePropertyValue $path -Force
    $entry.sha256=(Get-FileHash -LiteralPath $path).Hash.ToLowerInvariant()
    $entry.size=(Get-Item -LiteralPath $path).Length
}
$zip=[IO.Compression.ZipFile]::OpenRead($Release.entry.localArtifact)
try {
    $reader=[IO.StreamReader]::new($zip.GetEntry('META-INF/tnc-team-build.json').Open())
    try { $stamp=$reader.ReadToEnd() | ConvertFrom-Json } finally { $reader.Dispose() }
} finally { $zip.Dispose() }
foreach ($key in $Release.sourceTrees.PSObject.Properties.Name) {
    if (!$stamp.sourceTrees.$key) { throw "Missing source tree: $key" }
    $actual=git -C $repo rev-parse --verify "HEAD:$key"
    if ($LASTEXITCODE -or $actual -ne $stamp.sourceTrees.$key) { throw "Rebuild local client for $key" }
}
$Release.sourceTrees=$stamp.sourceTrees
$Release.sourceCommit=git -C $repo rev-parse HEAD
Write-Host 'Using locally built playtest artifacts, not the published runtime.'
