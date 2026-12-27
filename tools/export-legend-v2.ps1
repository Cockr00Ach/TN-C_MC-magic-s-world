Add-Type -AssemblyName System.Drawing
$base=(Resolve-Path docs/previews/boss-relics).Path
$im=[Drawing.Bitmap]::FromFile("$base/legends-v2.png")
$preview=[Drawing.Bitmap]::new(480,126)
$canvas=[Drawing.Graphics]::FromImage($preview)
$canvas.Clear([Drawing.Color]::FromArgb(35,41,54))
$dest="$base/legend-v2"
[void][IO.Directory]::CreateDirectory($dest)
$i=0
foreach($id in @('ignis','the_leviathan','ender_dragon','frostmaw','wither','scylla')){
 $x=@(50,510,1028,8,522,1000)[$i];$y=@(0,0,0,495,469,490)[$i]
 $w=@(440,500,508,498,470,536)[$i];$h=@(495,469,484,529,555,534)[$i]
 $tile=$im.Clone([Drawing.Rectangle]::new($x,$y,$w,$h),[Drawing.Imaging.PixelFormat]::Format32bppArgb)
 foreach($size in @(128,64,32,16)){
  $b=[Drawing.Bitmap]::new($size,$size);$g=[Drawing.Graphics]::FromImage($b)
  $g.InterpolationMode='HighQualityBicubic';$g.PixelOffsetMode='Half'
  $ratio=$size*0.96/[Math]::Max($w,$h)
  $g.DrawImage($tile,[Drawing.RectangleF]::new(($size-$w*$ratio)/2,($size-$h*$ratio)/2,$w*$ratio,$h*$ratio))
  if($size -eq 128){$b.Save("$dest/war_legend_$id.png",[Drawing.Imaging.ImageFormat]::Png)}
  else{$canvas.DrawImageUnscaled($b,80*$i+(80-$size)/2,@{64=2;32=72;16=108}[$size])}
  $g.Dispose();$b.Dispose()
 }
 $tile.Dispose();$i++
}
$canvas.Dispose();$preview.Save("$base/legend-sizes.png",[Drawing.Imaging.ImageFormat]::Png);$preview.Dispose();$im.Dispose()
