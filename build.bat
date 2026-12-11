@echo off
setlocal

rem Prefer the repository's JDK 17, then use the caller's JAVA_HOME.
if exist "%~dp0jdk-17\jdk-17.0.21.1+2\bin\java.exe" set "JAVA_HOME=%~dp0jdk-17\jdk-17.0.21.1+2"

if not defined JAVA_HOME (
    echo Set JAVA_HOME to a JDK 17 installation before building.
    exit /b 1
)

if not exist "%JAVA_HOME%\bin\java.exe" (
    echo JAVA_HOME does not contain bin\java.exe: %JAVA_HOME%
    exit /b 1
)

set "PATH=%JAVA_HOME%\bin;%PATH%"
pushd "%~dp0"
call gradlew.bat clean assembleDebug --no-daemon %*
set "BUILD_EXIT=%ERRORLEVEL%"
popd
exit /b %BUILD_EXIT%
