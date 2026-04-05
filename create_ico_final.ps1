$pngPath = "C:\Users\Rohit\OneDrive\Desktop\JumpyJoy-Java-2D-Game-master\game_icon.png"
$resizedPngPath = "C:\Users\Rohit\OneDrive\Desktop\JumpyJoy-Java-2D-Game-master\game_icon_256.png"
$icoPath = "C:\Users\Rohit\OneDrive\Desktop\JumpyJoy-Java-2D-Game-master\game_icon.ico"

Add-Type -AssemblyName System.Drawing

# Resize to 256x256
$img = [System.Drawing.Image]::FromFile($pngPath)
$resized = New-Object System.Drawing.Bitmap(256, 256)
$g = [System.Drawing.Graphics]::FromImage($resized)
$g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
$g.DrawImage($img, 0, 0, 256, 256)
$resized.Save($resizedPngPath, [System.Drawing.Imaging.ImageFormat]::Png)
$g.Dispose()
$img.Dispose()
$resized.Dispose()

# Now create ICO from the resized PNG
$pngBytes = [System.IO.File]::ReadAllBytes($resizedPngPath)
$pngSize = $pngBytes.Length

$ms = New-Object System.IO.MemoryStream
$bw = New-Object System.IO.BinaryWriter($ms)

# Header
$bw.Write([byte]0); $bw.Write([byte]0); $bw.Write([int16]1); $bw.Write([int16]1)

# Directory
$bw.Write([byte]0) # 0 means 256 width
$bw.Write([byte]0) # 0 means 256 height
$bw.Write([byte]0); $bw.Write([byte]0); $bw.Write([int16]1); $bw.Write([int16]32)
$bw.Write([int]$pngSize)
$bw.Write([int]22)

# Data
$bw.Write($pngBytes)

[System.IO.File]::WriteAllBytes($icoPath, $ms.ToArray())

$bw.Close()
$ms.Close()

Write-Host "Created standardized 256x256 ICO at $icoPath"
