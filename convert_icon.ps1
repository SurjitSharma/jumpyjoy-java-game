Add-Type -AssemblyName System.Drawing
$pngPath = "C:\Users\Rohit\OneDrive\Desktop\JumpyJoy-Java-2D-Game-master\game_icon.png"
$icoPath = "C:\Users\Rohit\OneDrive\Desktop\JumpyJoy-Java-2D-Game-master\game_icon.ico"

if (-not (Test-Path $pngPath)) {
    Write-Error "PNG file not found at $pngPath"
    exit
}

# Load the image
$img = [System.Drawing.Image]::FromFile($pngPath)
$bitmap = New-Object System.Drawing.Bitmap($img)

# Convert to ICO using a simple handle method or saving as memory stream
# Note: Saving directly as .ico format isn't natively supported by basic Save(), need a workaround or specific format.
# A simple hack for creating a valid ICO from a Bitmap in PowerShell:
# We need to make sure it's square and potentially resized to standard icon sizes (e.g. 256x256).

$icon = [System.Drawing.Icon]::FromHandle($bitmap.GetHicon())

# This saves a valid, albeit single-size, icon file.
try {
    $fs = New-Object System.IO.FileStream($icoPath, 'Create')
    $icon.Save($fs)
    $fs.Close()
    Write-Host "Icon created successfully at $icoPath"
}
catch {
    Write-Error "Failed to save icon: $_"
}
finally {
    if ($fs) { $fs.Dispose() }
    if ($icon) { $icon.Dispose() }
    if ($bitmap) { $bitmap.Dispose() }
    if ($img) { $img.Dispose() }
}
