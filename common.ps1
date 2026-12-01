# Shared by the scripts: adb path + connect + lists.
$adb = "$env:LOCALAPPDATA\Microsoft\WinGet\Packages\Google.PlatformTools_Microsoft.Winget.Source_8wekyb3d8bbwe\platform-tools\adb.exe"
if (-not (Test-Path $adb)) { $adb = "adb" }
& $adb connect $Tv | Out-Null
if (-not ((& $adb devices) -match [regex]::Escape($Tv) + "\s+device")) {
    throw "Fire Stick não conectado em $Tv (IP mudou? depuração ADB ligada e permitida na TV?)"
}

$backupDir = "$PSScriptRoot\backup"
$pkg = "app.nowplaying"
$overlaySvc = "app.nowplaying/app.nowplaying.Overlay"
$listenerSvc = "app.nowplaying/app.nowplaying.Listener"

# Apps que não devem rodar em segundo plano quando não estão abertos.
# Spotify fica de fora (Spotify Connect / o cartão "tocando agora").
$noBackground = @(
    "com.amazon.firebat",               # Prime Video
    "com.netflix.ninja", "com.amazon.firetv.youtube", "com.globo.globotv", "com.hbo.hbonow",
    "com.crunchyroll.crunchyroid", "com.unitvnet.tvod", "tv.twitch.android.viewer", "com.kick.mobile",
    "com.valor.mfc.droid.tvapp.generic", "com.mm.droid.livetv.tve"
)
$animKeys = "window_animation_scale", "transition_animation_scale", "animator_duration_scale"
$secureKeys = "enabled_accessibility_services", "accessibility_enabled"

function Get-Packages { # debloat.txt, including lines commented out (restore re-enables those too)
    Get-Content "$PSScriptRoot\debloat.txt" | ForEach-Object { $_.TrimStart("#", " ") } |
        Where-Object { $_ -match '^[a-zA-Z0-9_]+(\.[a-zA-Z0-9_]+)+$' }
}
