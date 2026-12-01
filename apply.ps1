# Debloat + "tocando agora" card + faster animations. Everything here is undone by restore.ps1.
param([string]$Tv = "192.168.100.111:5555")
. "$PSScriptRoot\common.ps1"

if (-not (Test-Path "$backupDir\disabled.txt")) { throw "Sem backup do estado original. Rode .\backup.ps1 primeiro." }

$apk = "$PSScriptRoot\overlay\out\nowplaying.apk"
if (-not (Test-Path $apk)) { throw "Falta $apk. Rode .\overlay\build.ps1 primeiro." }
& $adb -s $Tv install -r $apk
if ($LASTEXITCODE) { throw "install failed, nada foi alterado" }

Write-Host "liga o cartão 'tocando agora'"
& $adb -s $Tv shell cmd notification allow_listener $listenerSvc
& $adb -s $Tv shell settings put secure enabled_accessibility_services $overlaySvc
& $adb -s $Tv shell settings put secure accessibility_enabled 1

Get-Content "$PSScriptRoot\debloat.txt" | Where-Object { $_ -and -not $_.StartsWith("#") } | ForEach-Object {
    Write-Host "disable $_"
    & $adb -s $Tv shell pm disable-user --user 0 $_
}

Write-Host "animações em 0.5x"
$animKeys | ForEach-Object { & $adb -s $Tv shell settings put global $_ 0.5 }

Write-Host "bloqueia apps rodando em segundo plano"
$noBackground | ForEach-Object {
    & $adb -s $Tv shell cmd appops set $_ RUN_ANY_IN_BACKGROUND ignore
    & $adb -s $Tv shell am force-stop $_
}

# Fire OS reboots without flushing: appops and package states set just before would be lost.
Write-Host "gravando (30 s)..."
& $adb -s $Tv shell cmd appops write-settings
Start-Sleep 30
Write-Host "Pronto. Reiniciando o stick..."
& $adb -s $Tv reboot
Write-Host "Pra voltar ao normal: .\restore.ps1"
