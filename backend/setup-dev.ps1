param([string]$LanIp = "")
$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$data = Join-Path $root 'data'
$certDir = Join-Path $root 'dev-certs'
New-Item -ItemType Directory -Force -Path $data,$certDir | Out-Null
$user = [System.Security.Principal.WindowsIdentity]::GetCurrent().Name
icacls $data /inheritance:r /grant:r "$user`:(OI)(CI)F" | Out-Null
icacls $certDir /inheritance:r /grant:r "$user`:(OI)(CI)F" | Out-Null
if ([string]::IsNullOrWhiteSpace($LanIp)) {
  $LanIp = Get-NetIPAddress -AddressFamily IPv4 | Where-Object { $_.IPAddress -notlike '127.*' -and $_.PrefixOrigin -ne 'WellKnown' } | Select-Object -First 1 -ExpandProperty IPAddress
}
if (-not $LanIp) { throw 'Could not detect a LAN IPv4 address. Pass -LanIp explicitly.' }
$envFile = Join-Path $certDir 'dev.env.json'
$keyStore = Join-Path $certDir 'homesphere-local.p12'
$certFile = Join-Path $certDir 'homesphere-local.crt'
if (-not (Test-Path $envFile)) {
  $rng=[Security.Cryptography.RandomNumberGenerator]::Create()
  $masterBytes=New-Object byte[] 32; $passwordBytes=New-Object byte[] 24
  $rng.GetBytes($masterBytes); $rng.GetBytes($passwordBytes); $rng.Dispose()
  $master = [Convert]::ToBase64String($masterBytes)
  $password = [Convert]::ToBase64String($passwordBytes)
  @{ MasterKey=$master; TlsPassword=$password; LanIp=$LanIp } | ConvertTo-Json | Set-Content -Encoding ascii $envFile
}
 $settings = Get-Content $envFile | ConvertFrom-Json
if ($settings.LanIp -ne $LanIp) {
  if (Test-Path $keyStore) { Remove-Item -LiteralPath $keyStore,$certFile -Force -ErrorAction SilentlyContinue }
  $settings.LanIp=$LanIp; $settings | ConvertTo-Json | Set-Content -Encoding ascii $envFile
}
if (-not (Test-Path $keyStore)) {
  $jdkHome=$env:JAVA_HOME
  if (-not $jdkHome -and (Test-Path "$env:LOCALAPPDATA\Programs\Temurin\jdk-17.0.21.1+2\bin\keytool.exe")) { $jdkHome="$env:LOCALAPPDATA\Programs\Temurin\jdk-17.0.21.1+2" }
  $keytool=if($jdkHome){Join-Path $jdkHome 'bin\keytool.exe'}else{(Get-Command keytool.exe -ErrorAction SilentlyContinue).Source}
  if (-not $keytool) { throw 'keytool.exe not found. Install JDK 17+ and add its bin directory to PATH.' }
  & $keytool -genkeypair -alias homesphere-local -keyalg RSA -keysize 3072 -validity 825 -storetype PKCS12 -keystore $keyStore -storepass $settings.TlsPassword -keypass $settings.TlsPassword -dname "CN=HomeSphere Local Backend, OU=HomeSphere, O=HomeSphere, C=US" -ext "BC=ca:true" -ext "SAN=ip:$LanIp,dns:$env:COMPUTERNAME"
  & $keytool -exportcert -rfc -alias homesphere-local -keystore $keyStore -storepass $settings.TlsPassword -file $certFile
  if ($LASTEXITCODE -ne 0) { throw 'Could not create the local HTTPS certificate.' }
}
Write-Host "Local HTTPS certificate: $certFile"
Write-Host "TV/mobile backend URL: https://${LanIp}:8443"
Write-Host 'Install the certificate on each client as a trusted CA before connecting.'
