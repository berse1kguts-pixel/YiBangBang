Add-Type -AssemblyName System.Drawing
$srcPath = "D:\program\code\YiBangBang\ybb-frontend\src\assets\logo.png"
$destAssets = "D:\program\code\YiBangBang\tools\ybb-hanger-collector-desktop\src\assets"
$destIcons = "D:\program\code\YiBangBang\tools\ybb-hanger-collector-desktop\src-tauri\icons"

New-Item -ItemType Directory -Force -Path $destAssets | Out-Null
New-Item -ItemType Directory -Force -Path $destIcons | Out-Null

Copy-Item $srcPath (Join-Path $destAssets "logo.png") -Force
Copy-Item $srcPath (Join-Path $destIcons "icon.png") -Force

$bmp = [System.Drawing.Bitmap]::FromFile($srcPath)
$hIcon = $bmp.GetHicon()
$icon = [System.Drawing.Icon]::FromHandle($hIcon)
$fs = New-Object System.IO.FileStream (Join-Path $destIcons "icon.ico"), "Create"
$icon.Save($fs)
$fs.Close()

$bmp32 = New-Object System.Drawing.Bitmap 32, 32
$g32 = [System.Drawing.Graphics]::FromImage($bmp32)
$g32.DrawImage($bmp, 0, 0, 32, 32)
$bmp32.Save((Join-Path $destIcons "32x32.png"), [System.Drawing.Imaging.ImageFormat]::Png)

$bmp128 = New-Object System.Drawing.Bitmap 128, 128
$g128 = [System.Drawing.Graphics]::FromImage($bmp128)
$g128.DrawImage($bmp, 0, 0, 128, 128)
$bmp128.Save((Join-Path $destIcons "128x128.png"), [System.Drawing.Imaging.ImageFormat]::Png)

$bmp256 = New-Object System.Drawing.Bitmap 256, 256
$g256 = [System.Drawing.Graphics]::FromImage($bmp256)
$g256.DrawImage($bmp, 0, 0, 256, 256)
$bmp256.Save((Join-Path $destIcons "128x128@2x.png"), [System.Drawing.Imaging.ImageFormat]::Png)

Write-Host "SUCCESS: 衣帮帮官方 Logo 已成功转换为客户端图标！"
