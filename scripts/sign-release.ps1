param([switch]$Initialize)
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$keyDir = Join-Path $env:LOCALAPPDATA 'SudokuZero/Signing'
$key = Join-Path $keyDir 'upload.p12'
$secret = Join-Path $keyDir 'password.dpapi'
$javaBin = 'C:/Program Files/Android/Android Studio1/jbr/bin'
$release = Join-Path $root 'play-release'
$bundle = Join-Path $root 'app/build/outputs/bundle/release/app-release.aab'
$apk = Join-Path $root 'app/build/outputs/apk/release/app-release-unsigned.apk'
$buildTools = Join-Path $env:LOCALAPPDATA 'Android/Sdk/build-tools/36.0.0'
if (!(Test-Path $bundle) -or !(Test-Path $apk)) { throw 'Build bundleRelease and assembleRelease first.' }
New-Item -ItemType Directory -Force $release | Out-Null
try {
    if ($Initialize -and !(Test-Path $key) -and !(Test-Path $secret)) {
        New-Item -ItemType Directory -Force $keyDir | Out-Null
        $bytes = New-Object byte[] 32
        [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
        $env:SUDOKU_UPLOAD_SECRET = [Convert]::ToBase64String($bytes)
        ConvertTo-SecureString $env:SUDOKU_UPLOAD_SECRET -AsPlainText -Force | ConvertFrom-SecureString | Set-Content -LiteralPath $secret
        & "$javaBin/keytool.exe" -genkeypair -keystore $key -storetype PKCS12 -alias upload -keyalg RSA -keysize 3072 -validity 12000 -dname 'CN=Sudoku Zero Upload' -storepass:env SUDOKU_UPLOAD_SECRET
        if ($LASTEXITCODE) { throw 'Key generation failed.' }
    }
    if (!(Test-Path $key) -or !(Test-Path $secret)) { throw 'Restore the upload key and its protected password.' }
    $protected = Get-Content -LiteralPath $secret | ConvertTo-SecureString
    $env:SUDOKU_UPLOAD_SECRET = [Net.NetworkCredential]::new('', $protected).Password
    $env:JAVA_HOME = Split-Path $javaBin -Parent
    & "$javaBin/jarsigner.exe" -keystore $key -storepass:env SUDOKU_UPLOAD_SECRET -signedjar "$release/SudokuZero.aab" $bundle upload
    if ($LASTEXITCODE) { throw 'Bundle signing failed.' }
    & "$javaBin/jarsigner.exe" -verify -keystore $key -storepass:env SUDOKU_UPLOAD_SECRET "$release/SudokuZero.aab" upload
    if ($LASTEXITCODE) { throw 'Bundle verification failed.' }
    & "$buildTools/apksigner.bat" sign --ks $key --ks-pass env:SUDOKU_UPLOAD_SECRET --ks-key-alias upload --out "$root/tests/build/SudokuZero-release.apk" $apk
    if ($LASTEXITCODE) { throw 'Release APK signing failed.' }
    & "$buildTools/apksigner.bat" verify --print-certs "$root/tests/build/SudokuZero-release.apk"
    if ($LASTEXITCODE) { throw 'Release APK verification failed.' }
    & "$javaBin/keytool.exe" -exportcert -rfc -alias upload -keystore $key -storepass:env SUDOKU_UPLOAD_SECRET -file "$release/upload-certificate.pem"
    if ($LASTEXITCODE) { throw 'Certificate export failed.' }
} finally { Remove-Item Env:SUDOKU_UPLOAD_SECRET -ErrorAction SilentlyContinue }
