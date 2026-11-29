@echo off
REM Install HomeSphere TV APK on Sony BRAVIA KD-65X74L via ADB
REM 
REM Prerequisites:
REM 1. Enable USB debugging on TV (Settings -> About -> Build number, tap 7 times)
REM 2. Connect TV to PC via HDMI + USB or use network ADB
REM 3. Install Android SDK Platform-tools (adb.exe)
REM
REM Usage: install-tv.bat [path\to\app-release.apk]

setlocal enabledelayedexpansion

echo ================================
echo HomeSphere TV Installer
echo ================================
echo.

REM Check if APK path provided or use default
if "%~1"=="" (
    set "APK_PATH=dist%~dp0\release\app-release.apk"
) else (
    set "APK_PATH=%~1"
)

echo Checking APK: !APK_PATH!
if not exist "!APK_PATH!" (
    echo ERROR: APK file not found: !APK_PATH!
    echo.
    echo Please build the release APK first:
    echo   .gradlew.bat assembleRelease
    echo Then run this script again, or specify APK path as argument.
    pause
    exit /b 1
)

echo Found APK: !APK_PATH!
echo.

REM Check for ADB
where adb >nul 2>&1
if %ERRORLEVEL% neq 0 (
    echo ERROR: ADB not found in PATH
    echo Please install Android SDK Platform-tools or add ADB to PATH
    pause
    exit /b 1
)

echo ADB found
echo.

REM Get device ID
echo Searching for connected devices...
adb devices | findstr "device" >nul
if %ERRORLEVEL% neq 0 (
    echo ERROR: No Android device connected
    echo Make sure your TV is connected via USB or network ADB
    pause
    exit /b 1
)

echo Device found! Proceeding with installation...
echo.

REM Install APK with replace flag to update existing installation
adb install "!APK_PATH!" --replace
if %ERRORLEVEL% equ 0 (
    echo.
    echo ================================
    echo Installation successful!
    echo ================================
) else (
    echo ERROR: Installation failed with code %ERRORLEVEL%
    adb shell logcat -d
    pause
    exit /b 1
)

echo.
echo To launch the app, press Enter to continue...
pause
