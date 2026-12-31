param([Parameter(Mandatory)][string]$GameDir,[switch]$VerifyOnly)
$ErrorActionPreference='Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem
$target=Join-Path $GameDir 'config/openloader/resources/TNC-Dining.zip'
$rules=Join-Path $PSScriptRoot 'dining-rules.json'
$manifest=Get-Content (Join-Path $PSScriptRoot 'dining-files.json') -Raw | ConvertFrom-Json
$compat='assets/minecraft/punchy/compat/tnc_dining.json'
$metadata='{"pack":{"pack_format":15,"description":"TN-C Dining / Gardenia Fancy Punchy 5cs6tNTJ"}}'
$files=@{}
foreach ($e in $manifest.PSObject.Properties) { $files[$e.Name]=$e.Value }
$ruleBytes=[Text.Encoding]::UTF8.GetBytes([IO.File]::ReadAllText($rules).Replace("`r`n","`n"))
$files[$compat]=(Get-FileHash -InputStream ([IO.MemoryStream]::new($ruleBytes))).Hash
$files['pack.mcmeta']=(Get-FileHash -InputStream ([IO.MemoryStream]::new([Text.Encoding]::UTF8.GetBytes($metadata)))).Hash
function Test-DiningArchive($path) {
    if (![IO.File]::Exists($path)) { return $false }
    $z=[IO.Compression.ZipFile]::OpenRead($path)
    try {
        if ($z.Entries.Count -ne $files.Count) { return $false }
        foreach ($name in $files.Keys) {
            $entry=$z.GetEntry($name)
            if (!$entry) { return $false }
            $stream=$entry.Open()
            try { if ((Get-FileHash -InputStream $stream).Hash -ne $files[$name]) { return $false } }
            finally { $stream.Dispose() }
        }
        return $true
    } finally { $z.Dispose() }
}
if (!(Test-DiningArchive $target)) {
    if ($VerifyOnly -or [IO.File]::Exists($target)) { throw "Review missing or modified dining pack: $target" }
    $tmp=Join-Path $GameDir ('.tnc-client-sync/dining-'+[guid]::NewGuid().ToString('N'))
    [void][IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($tmp))
    try {
        Invoke-WebRequest -UseBasicParsing 'https://cdn.modrinth.com/data/621q6tGg/versions/5cs6tNTJ/%5B21alpha_0.0.2%5DGardenia%27s%20Fancy%20Punchy.zip' -OutFile $tmp
        if ((Get-FileHash $tmp).Hash -ne '18b1817b45e31c3b9a8b14beb2e489f318cbb8728ce46e7d513a4b472afb011c') { throw 'Dining download mismatch' }
        $src=[IO.Compression.ZipFile]::OpenRead($tmp)
        $dst=[IO.Compression.ZipFile]::Open("$tmp.zip",'Create')
        try {
            foreach ($name in $files.Keys) {
                $inputStream=if ($name -eq $compat) { [IO.MemoryStream]::new($ruleBytes) }
                    elseif ($name -eq 'pack.mcmeta') { [IO.MemoryStream]::new([Text.Encoding]::UTF8.GetBytes($metadata)) }
                    else { $src.GetEntry($name).Open() }
                $out=$dst.CreateEntry($name).Open()
                try { $inputStream.CopyTo($out) } finally { $out.Dispose(); $inputStream.Dispose() }
            }
        } finally { $dst.Dispose(); $src.Dispose() }
        if (!(Test-DiningArchive "$tmp.zip")) { throw 'Invalid dining pack' }
        [IO.File]::Move("$tmp.zip",$target)
    } finally {
        foreach ($f in @($tmp,"$tmp.zip")) { if ([IO.File]::Exists($f)) { [IO.File]::Delete($f) } }
    }
}
Write-Host "Verified dining pack: $($files.Count) files."
