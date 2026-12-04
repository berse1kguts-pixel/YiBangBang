Add-Type -AssemblyName System.Drawing
$srcPath = "D:\program\code\YiBangBang\ybb-frontend\src\assets\logo.png"
$realPngPath = "D:\program\code\YiBangBang\tools\ybb-hanger-collector-desktop\src\assets\logo.png"

$img = [System.Drawing.Image]::FromFile($srcPath)
# 重新按照真正的 PNG 格式保存
$img.Save($realPngPath, [System.Drawing.Imaging.ImageFormat]::Png)
$img.Dispose()
Write-Host "SUCCESS_REAL_PNG"
