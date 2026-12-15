$ErrorActionPreference = 'Stop'
$folder = Join-Path $env:LOCALAPPDATA 'SudokuZero/Signing'
$destination = Read-Host 'Full path for a NEW backup .p12 file in secure storage'
if ((Test-Path -LiteralPath $destination) -or !$destination.EndsWith('.p12')) { throw 'Choose a new .p12 file.' }
try {
    $protected = Get-Content -LiteralPath (Join-Path $folder 'password.dpapi') | ConvertTo-SecureString
    $env:SUDOKU_UPLOAD_SECRET = [Net.NetworkCredential]::new('', $protected).Password
    & 'C:/Program Files/Android/Android Studio1/jbr/bin/keytool.exe' -importkeystore -srckeystore (Join-Path $folder 'upload.p12') -srcstorepass:env SUDOKU_UPLOAD_SECRET -destkeystore $destination -deststoretype PKCS12
    if ($LASTEXITCODE) { throw 'Backup failed.' }
} finally { Remove-Item Env:SUDOKU_UPLOAD_SECRET -ErrorAction SilentlyContinue }
