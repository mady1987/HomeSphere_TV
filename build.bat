@echo off
rem Prefer JDK 17 for compatibility with the Android Gradle Plugin.
if exist "%LOCALAPPDATA%\Programs\Temurin\jdk-17.0.21.1+2\bin\java.exe" set JAVA_HOME=%LOCALAPPDATA%\Programs\Temurin\jdk-17.0.21.1+2
if not defined JAVA_HOME set JAVA_HOME=%~dp0.gradle\jdks\jdk-21.0.1+12
set JDK_HOME=%JAVA_HOME%
set PATH=%JAVA_HOME%\bin;%PATH%

call gradlew.bat clean assembleDebug %*
