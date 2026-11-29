$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$data = Join-Path $root 'data'
$certDir = Join-Path $root 'dev-certs'
if (-not (Test-Path (Join-Path $certDir 'dev.env.json'))) { & (Join-Path $root 'setup-dev.ps1') }
$settings = Get-Content (Join-Path $certDir 'dev.env.json') | ConvertFrom-Json
$lanIp = $settings.LanIp
$jdkHome=$env:JAVA_HOME
if (-not $jdkHome -and (Test-Path "$env:LOCALAPPDATA\Programs\Temurin\jdk-17.0.21.1+2\bin\java.exe")) { $jdkHome="$env:LOCALAPPDATA\Programs\Temurin\jdk-17.0.21.1+2" }
if ($jdkHome) { $env:JAVA_HOME=$jdkHome; $env:Path="$jdkHome\bin;$env:Path" }
$env:HOMESPHERE_TLS_KEYSTORE = Join-Path $certDir 'homesphere-local.p12'
$env:HOMESPHERE_TLS_PASSWORD = $settings.TlsPassword
$env:HOMESPHERE_MASTER_KEY_B64 = $settings.MasterKey
$env:HOMESPHERE_DATA_DIRECTORY = $data
$env:HOMESPHERE_PUBLIC_BASE_URL = "https://${lanIp}:8443"
Set-Location $root
.\gradlew.bat bootRun
