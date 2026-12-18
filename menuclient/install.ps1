param([Parameter(Mandatory)][string]$GameDir,[string]$JarPath,[switch]$VerifyOnly)
$ErrorActionPreference='Stop'
$game=(Resolve-Path -LiteralPath $GameDir).Path.TrimEnd('\')
$fancy=Join-Path $game 'config/fancymenu'
$jar=if($JarPath){$JarPath}else{Join-Path $PSScriptRoot 'build/libs/tnc-menu-1.0.0.jar'}
$dst=Join-Path $game 'mods/tnc-menu-1.0.0.jar'
if (!(Test-Path "$game/mods/tnc-*.jar") -or !(Test-Path "$game/mods/drippyloadingscreen*.jar")) { throw 'Expected TN-C and Drippy Loading Screen' }
if (!$VerifyOnly) {
    foreach ($proc in Get-CimInstance Win32_Process -Filter "Name like 'java%.exe'") {
        if ($proc.CommandLine -match '(?i)--gameDir(?:\s+|=)(?:"([^"]+)"|([^\s"]+))') {
            $runningDir = ($Matches[1] + $Matches[2]).Replace('/','\').TrimEnd('\')
            if ($runningDir -ieq $game) { throw "Exit Minecraft first (PID $($proc.ProcessId))" }
        }
    }
}
if (!(Test-Path -LiteralPath $jar)){throw 'Build menuclient first'}
$assets=@('lake.jpg','forest.jpg','title.png','star16.png','star32.png')
$root='/config/fancymenu/assets/tnc/'
$changes=@{}
function Set-MenuSetting([string]$file,[string]$pattern,[string]$value) {
    $path=Join-Path $fancy $file
    if(!$changes.ContainsKey($path)){$changes[$path]=[IO.File]::ReadAllText($path)}
    $regex=[regex]::new($pattern,[Text.RegularExpressions.RegexOptions]::Multiline)
    if($regex.Matches($changes[$path]).Count -ne 1){throw "Unexpected FancyMenu layout in $file ($pattern)"}
    $changes[$path]=$regex.Replace($changes[$path],$value)
}
Set-MenuSetting 'customization/menu.txt' '^  is_enabled = (true|false)(?=\r?$)' '  is_enabled = false'
Set-MenuSetting 'customization/menu.txt' '^  source = \[source:local\]/config/fancymenu/assets/(elemental_awakening_9000px_optimized\.png|tnc/title\.png)(?=\r?$)' "  source = [source:local]${root}title.png"
Set-MenuSetting 'customization/menu.txt' '^  height = (110|82)(?=\r?$)' '  height = 82'
foreach($pair in @{
    'drippy_loading_overlay'='lake.jpg'
    'level_loading_screen'='forest.jpg'
    'select_world_screen'='lake.jpg'
    'create_world_screen'='forest.jpg'
    'join_multiplayer_screen'='lake.jpg'
}.GetEnumerator()){
    $file="customization/$($pair.Key)_layout.txt"
    Set-MenuSetting $file '^  image_path = \[source:local\]/config/fancymenu/assets/(minecraft-blurred.png|bj3_blurred.png|bj2.png|tnc/(lake|ridge|forest).jpg)(?=\r?$)' "  image_path = [source:local]$root$($pair.Value)"
    if($pair.Key -in 'drippy_loading_overlay','level_loading_screen'){
        Set-MenuSetting $file '^  source = \[source:local\]/config/fancymenu/assets/(elemental_awakening_9000px_optimized.png|tnc/(seal|title).png)(?=\r?$)' "  source = [source:local]${root}title.png"
        # 2:1 crest and the progress bar anchored below it.
        Set-MenuSetting $file '^  x = -(177|180)(?=\r?$)' '  x = -180'
        Set-MenuSetting $file '^  y = -(144|140|116)(?=\r?$)' '  y = -116'
        Set-MenuSetting $file '^  width = (363|362)(?=\r?$)' '  width = 362'
        Set-MenuSetting $file '^  height = (243|181)(?=\r?$)' '  height = 181'
        Set-MenuSetting $file '^  x = -(64|67|62)(?=\r?$)' '  x = -62'
        Set-MenuSetting $file '^  y = (263|272|205)(?=\r?$)' '  y = 205'
    }
}
Set-MenuSetting 'options.txt' "^S:custom_window_title = '[^']*';" "S:custom_window_title = 'Origin: Miracle';"
foreach($size in 16,32) {
    Set-MenuSetting 'options.txt' "^S:custom_window_icon_$size = '[^']*';" "S:custom_window_icon_$size = '${root}star$size.png';"
}
$assetDir=Join-Path $fancy 'assets/tnc'
if(!$VerifyOnly){[IO.Directory]::CreateDirectory($assetDir) | Out-Null}
foreach($name in $assets){
    $src=Join-Path $PSScriptRoot "art/$name"
    $target=Join-Path $assetDir $name
    if(!$VerifyOnly -and (!(Test-Path -LiteralPath $target) -or (Get-FileHash $src).Hash -ne (Get-FileHash $target).Hash)){
        Copy-Item -LiteralPath $src -Destination $target -Force
    }
    if((Get-FileHash $src).Hash -ne (Get-FileHash $target).Hash){throw $name}
}
$pcl=Join-Path $game 'PCL/Setup.ini'
if(Test-Path -LiteralPath $pcl){
    $ini=[IO.File]::ReadAllText($pcl)
    $nl=if($ini.Contains("`r`n")){"`r`n"}else{"`n"}
    foreach($line in 'Logo:PCL\Logo.png','LogoCustom:True'){
        $key='(?m)^'+$line.Split(':')[0]+':[^\r\n]*'
        if($ini -match $key){$ini=$ini -replace $key,$line}
        else{$ini=$ini.TrimEnd("`r","`n")+$nl+$line+$nl}
    }
    $changes[$pcl]=$ini
    $src=Join-Path $PSScriptRoot 'art/star256.png'
    $target=Join-Path $game 'PCL/Logo.png'
    if(!$VerifyOnly -and (!(Test-Path -LiteralPath $target) -or (Get-FileHash $src).Hash -ne (Get-FileHash $target).Hash)){
        Copy-Item -LiteralPath $src -Destination $target -Force
    }
    if((Get-FileHash $src).Hash -ne (Get-FileHash $target).Hash){throw 'PCL icon mismatch'}
}
if(!$VerifyOnly -and (!(Test-Path -LiteralPath $dst) -or (Get-FileHash $jar).Hash -ne (Get-FileHash $dst).Hash)){
    Copy-Item -LiteralPath $jar -Destination $dst -Force
}
if((Get-FileHash $jar).Hash -ne (Get-FileHash $dst).Hash){throw 'JAR mismatch'}
foreach ($entry in $changes.GetEnumerator()){
    if(!$VerifyOnly -and [IO.File]::ReadAllText($entry.Key) -cne $entry.Value){
        [IO.File]::WriteAllText($entry.Key,$entry.Value,[Text.UTF8Encoding]::new($false))
    }
    if([IO.File]::ReadAllText($entry.Key) -cne $entry.Value){throw $entry.Key}
}
Get-FileHash $dst
