[CmdletBinding()]
param([Parameter(Mandatory)][string]$GameDir,[switch]$VerifyOnly)
$ErrorActionPreference='Stop'
. (Join-Path $PSScriptRoot '_common.ps1')
$game=(Get-Item -LiteralPath $GameDir).FullName
$backup=Join-Path $game ('backups/elemental-accessories/'+[guid]::NewGuid().ToString('N'))
$utf8=New-Object System.Text.UTF8Encoding($false)
function Assert-LocalPath([string]$file){
    for($p=$file;$p -ne $game;$p=[IO.Path]::GetDirectoryName($p)){
        if(!$p){throw "Outside instance: $file"}
        if((Test-Path -LiteralPath $p) -and ([IO.File]::GetAttributes($p) -band [IO.FileAttributes]::ReparsePoint)){
            throw "Linked jewelry path: $p"
        }
    }
}
$script='kubejs/server_scripts/tnc_elemental_jewelry.js'
$changes=@{}
$target=Join-Path $game $script
Assert-LocalPath $target
$src=Join-Path (Find-TncWorkPack) $script
if(![IO.File]::Exists($target) -or (Get-FileHash -LiteralPath $src).Hash -ne (Get-FileHash -LiteralPath $target).Hash){
    $changes[$script]=[IO.File]::ReadAllBytes($src)
}
# Patch only retired IDs. Preserve other jewelry, including non-elemental quest ingredients.
$catalog=@{
    'config/jewelry/items_v4.json'='^jewelry:((netherite_)?(topaz|tanzanite|citrine)|unique_(fire|frost|arcane|healing))_(ring|necklace)$'
    'config/additional_rpg_jewelry/items_v8.json'='^additional_rpg_jewelry:(netherite_|unique_)?(sky|earth|ocean)_(ring|necklace)$'
}
foreach($rel in $catalog.Keys){
    $file=Join-Path $game $rel
    Assert-LocalPath $file
    if(![IO.File]::Exists($file)){continue}
    $config=Get-Content -LiteralPath $file -Raw -Encoding UTF8 | ConvertFrom-Json
    if(!$config.items){throw "Invalid jewelry config: $file"}
    $edited=$false
    foreach($prop in $config.items.PSObject.Properties){
        if($prop.Name -match $catalog[$rel] -and $prop.Value.attributes.Count -gt 0){
            $prop.Value.attributes=@()
            $edited=$true
        }
    }
    if($edited){$changes[$rel]=$utf8.GetBytes(($config | ConvertTo-Json -Depth 80))}
}
if($changes.Count){
    if($VerifyOnly){throw "Outdated elemental jewelry files: $($changes.Keys -join ', ')"}
    if(Get-CimInstance Win32_Process -Filter "Name='java.exe' OR Name='javaw.exe'" | Where-Object {
        $_.CommandLine -match 'forgeclient|--gameDir|net.minecraft.client.main.Main' -and $_.CommandLine.Replace('/','\').Contains($game)
    }){throw 'Close Minecraft before installing jewelry.'}
    Assert-LocalPath $backup
    foreach($rel in $changes.Keys){
        $target=Join-Path $game $rel
        $old=Join-Path $backup $rel
        [void][IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($old))
        [void][IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($target))
        $stage=$old+'.stage'
        [IO.File]::WriteAllBytes($stage,$changes[$rel])
        $hash=(Get-FileHash -LiteralPath $stage).Hash
        if([IO.File]::Exists($target)){[IO.File]::Replace($stage,$target,$old)}
        else{[IO.File]::Move($stage,$target)}
        if((Get-FileHash -LiteralPath $target).Hash -ne $hash){throw "Invalid installed file: $target"}
    }
    Write-Host "Jewelry backup: $backup"
}
Write-Host "Verified elemental jewelry ($($changes.Count) files updated)."
