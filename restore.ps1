# Back to the state saved by backup.ps1: re-enables debloat.txt, original animations/accessibility,
# background allowed, removes the "tocando agora" app.
param([string]$Tv = "192.168.100.111:5555")
. "$PSScriptRoot\common.ps1"

$wasDisabled = @()
if (Test-Path "$backupDir\disabled.txt") { $wasDisabled = Get-Content "$backupDir\disabled.txt" | ForEach-Object { $_ -replace '^package:', '' } }
else { Write-Warning "Sem backup\: reativando tudo e usando os padrões de fábrica." }

Get-Packages | Where-Object { $wasDisabled -notcontains $_ } | ForEach-Object {
    Write-Host "enable $_"
    & $adb -s $Tv shell pm enable --user 0 $_
}

# settings: original value from the backup, or deleted if it wasn't set (factory default)
function Restore-Settings($ns, $keys) {
    $file = "$backupDir\settings_$ns.txt"
    $saved = @{}
    if (Test-Path $file) { Get-Content $file | ForEach-Object { if ($_ -match '^([^=]+)=(.*)$') { $saved[$Matches[1]] = $Matches[2] } } }
    foreach ($k in $keys) {
        $v = $saved[$k]
        if ($v -and $v -ne "null") { & $adb -s $Tv shell settings put $ns $k "'$v'" }
        else { & $adb -s $Tv shell settings delete $ns $k | Out-Null }
    }
}
Restore-Settings global $animKeys
Restore-Settings secure $secureKeys

$noBackground | ForEach-Object { & $adb -s $Tv shell cmd appops set $_ RUN_ANY_IN_BACKGROUND allow }
& $adb -s $Tv shell cmd notification disallow_listener $listenerSvc
& $adb -s $Tv uninstall $pkg
# Fire OS reboots without flushing: give it time to save package states and appops first
& $adb -s $Tv shell cmd appops write-settings
Start-Sleep 30
& $adb -s $Tv reboot
Write-Host "Restaurado ao estado do backup\."
