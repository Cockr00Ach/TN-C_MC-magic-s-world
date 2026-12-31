param([Parameter(Mandatory)][string]$GameDir,[switch]$VerifyOnly)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem
$packs = Join-Path $GameDir 'config/openloader/resources'
$archive = Join-Path $packs 'Karambit Vault x Punchy.zip'
if ((Get-FileHash -LiteralPath $archive).Hash -ne 'cfa52f3fab1f2c56c8c8ce2c56b20b1542536db9c1c8a519a147f15246ece2bc') {
    throw 'Recheck sword geometry for this Karambit version.'
}
if (!(Test-Path -LiteralPath (Join-Path $packs 'TN-C/pack.mcmeta'))) { throw 'Missing TN-C resource overlay' }
$zip = [IO.Compression.ZipFile]::OpenRead($archive)
try {
    foreach ($name in 'wooden_sword','stone_sword') {
        $key = "assets/minecraft/models/item/$name.json"
        $reader = [IO.StreamReader]::new($zip.GetEntry($key).Open())
        try { $model = $reader.ReadToEnd() | ConvertFrom-Json } finally { $reader.Dispose() }
        $count = 0
        foreach ($part in $model.elements) {
            $r = $part.rotation
            if (!$r -or $r.angle -in @(-45,-22.5,0,22.5,45)) { continue }
            if ($r.axis -ne 'z') { throw "Unexpected axis in $key" }
            # Preserve the transformed centre even on parts with off-centre pivots.
            $theta = $r.angle * [Math]::PI / 180
            $dx = ($part.from[0] + $part.to[0])/2 - $r.origin[0]
            $dy = ($part.from[1] + $part.to[1])/2 - $r.origin[1]
            $x = [Math]::Round(($r.origin[0] + $dx*[Math]::Cos($theta) - $dy*[Math]::Sin($theta)),6)
            $y = [Math]::Round(($r.origin[1] + $dx*[Math]::Sin($theta) + $dy*[Math]::Cos($theta)),6)
            $w = ($part.to[0] - $part.from[0])/2
            $h = ($part.to[1] - $part.from[1])/2
            if ($r.angle -gt 89) {
                # Bake a quarter turn into the extents, face directions and UVs.
                $w,$h = $h,$w
                $f = $part.faces
                $f | Add-Member -NotePropertyName up -NotePropertyValue $f.east
                $f | Add-Member -NotePropertyName down -NotePropertyValue $f.west
                $f.PSObject.Properties.Remove('east')
                $f.PSObject.Properties.Remove('west')
                $f.north.rotation = ($f.north.rotation + 90) % 360
                $f.south.rotation = ($f.south.rotation + 270) % 360
                if ($part.from[0] -gt $part.to[0]) {
                    foreach ($face in $f.PSObject.Properties) {
                        $face.Value.uv = @($face.Value.uv | ForEach-Object { $_ / 4 })
                    }
                }
                $r.angle = 0
            } else { $r.angle = [Math]::Round(($r.angle / 22.5))*22.5 }
            $r.origin[0]=$x
            $r.origin[1]=$y
            $part.from[0]=[Math]::Round(($x-$w),6)
            $part.to[0]=[Math]::Round(($x+$w),6)
            $part.from[1]=[Math]::Round(($y-$h),6)
            $part.to[1]=[Math]::Round(($y+$h),6)
            $count++
        }
        if ($count -ne 10) { throw "Unexpected model revision: $key" }
        $path = Join-Path $packs "TN-C/$key"
        $json = ConvertTo-Json -InputObject $model -Depth 60 -Compress
        if ([IO.File]::Exists($path)) {
            if ([IO.File]::ReadAllText($path) -cne $json) { throw "Review local sword override: $path" }
        } elseif ($VerifyOnly) { throw "Missing: $path" }
        else {
            [void][IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($path))
            [IO.File]::WriteAllText($path,$json,[Text.UTF8Encoding]::new($false))
        }
        Write-Host "Verified $name ($count corrected rotations)"
    }
} finally { $zip.Dispose() }
