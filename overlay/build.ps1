# Builds out\nowplaying.apk with plain SDK build-tools (no Gradle).
$ErrorActionPreference = "Continue"  # native tools print notes on stderr; failures are caught by $LASTEXITCODE
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
$bt = "$sdk\build-tools\34.0.0"
$jar = "$sdk\platforms\android-34\android.jar"
$env:JAVA_HOME = (Get-ChildItem "C:\Program Files\Microsoft" -Directory -Filter "jdk-17*" | Select-Object -First 1).FullName
$java = "$env:JAVA_HOME\bin"
Set-Location $PSScriptRoot
Remove-Item out -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory out\classes | Out-Null

& "$bt\aapt2.exe" compile --dir res -o out\res.zip
if ($LASTEXITCODE) { throw "aapt2 compile failed" }
& "$bt\aapt2.exe" link -o out\base.apk -I $jar --manifest AndroidManifest.xml --min-sdk-version 28 --target-sdk-version 34 out\res.zip
if ($LASTEXITCODE) { throw "aapt2 failed" }

$src = Get-ChildItem src -Recurse -Filter *.java | ForEach-Object FullName
& "$java\javac.exe" --release 8 -encoding UTF-8 -nowarn -classpath $jar -d out\classes $src
if ($LASTEXITCODE) { throw "javac failed" }

$classes = Get-ChildItem out\classes -Recurse -Filter *.class | ForEach-Object FullName
& "$bt\d8.bat" --release --min-api 28 --lib $jar --output out $classes
if ($LASTEXITCODE) { throw "d8 failed" }

& "$java\jar.exe" -uf out\base.apk -C out classes.dex
& "$bt\zipalign.exe" -f 4 out\base.apk out\aligned.apk

$ks = "$PSScriptRoot\debug.keystore"
if (-not (Test-Path $ks)) {
    & "$java\keytool.exe" -genkeypair -keystore $ks -storepass android -keypass android -alias nowplaying `
        -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=nowplaying" | Out-Null
}
& "$bt\apksigner.bat" sign --ks $ks --ks-pass pass:android --out out\nowplaying.apk out\aligned.apk
if ($LASTEXITCODE) { throw "apksigner failed" }
Write-Host "OK: $PSScriptRoot\out\nowplaying.apk"
