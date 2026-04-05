$WshShell = New-Object -comObject WScript.Shell
$DesktopPath = [Environment]::GetFolderPath("Desktop")
if (-not (Test-Path $DesktopPath)) {
    $DesktopPath = "C:\Users\Rohit\OneDrive\Desktop"
}
$ShortcutFile = Join-Path $DesktopPath "Play JumpyJoy.lnk"
$Shortcut = $WshShell.CreateShortcut($ShortcutFile)
$Shortcut.TargetPath = "C:\Users\Rohit\OneDrive\Desktop\JumpyJoy-Java-2D-Game-master\JumpyJoy.exe"
$Shortcut.WorkingDirectory = "C:\Users\Rohit\OneDrive\Desktop\JumpyJoy-Java-2D-Game-master"
$Shortcut.IconLocation = "C:\Users\Rohit\OneDrive\Desktop\JumpyJoy-Java-2D-Game-master\game_icon.ico"
$Shortcut.Save()
Write-Host "Shortcut updated with new icon at: $ShortcutFile"
