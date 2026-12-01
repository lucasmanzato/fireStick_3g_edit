# Saves the stick's ORIGINAL state to backup\ (read-only: changes nothing on the stick).
# Refuses to overwrite an existing backup: running it after apply.ps1 would save the modified state
# as "original". Use -Force only after a factory reset or restore.ps1.
param([string]$Tv = "192.168.100.111:5555", [switch]$Force)
. "$PSScriptRoot\common.ps1"
if ((Test-Path "$backupDir\disabled.txt") -and -not $Force) {
    throw "Já existe backup em $backupDir (é o estado original). Use -Force só se quiser substituir."
}
New-Item -ItemType Directory -Force $backupDir | Out-Null

& $adb -s $Tv shell pm list packages -s | Out-File "$backupDir\system.txt" -Encoding utf8
& $adb -s $Tv shell pm list packages -3 | Out-File "$backupDir\user.txt" -Encoding utf8
& $adb -s $Tv shell pm list packages -d | Out-File "$backupDir\disabled.txt" -Encoding utf8
& $adb -s $Tv shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME |
    Out-File "$backupDir\home.txt" -Encoding utf8
& $adb -s $Tv shell settings list global | Out-File "$backupDir\settings_global.txt" -Encoding utf8
& $adb -s $Tv shell settings list secure | Out-File "$backupDir\settings_secure.txt" -Encoding utf8
Write-Host "Backup salvo em $backupDir"
