# Build the HomeSphere Android TV APK on Windows

This is the repeatable build procedure for this repository. It is written for PowerShell and can also be given to Qwen as repository-specific build instructions.

## What this builds

- Android application module: `app`
- Build variant: `debug`
- Gradle wrapper: repository-root `gradlew.bat` (Gradle 8.2)
- Java: use JDK 17 for this Android build
- Android compile SDK: 34
- APK output: `app\build\outputs\apk\debug\app-debug.apk`

The filename `app-debug.apk` comes from Android Gradle's debug build variant. It is the expected output name and is installable for local development. Do not treat this debug APK as a production release.

## Prerequisites

1. Windows PowerShell.
2. JDK 17, including `bin\java.exe`.
3. Android SDK with Android SDK Platform 34 and the matching build tools installed. Android Studio's SDK Manager can install these.
4. Internet access the first time Gradle needs to download its wrapper distribution or dependencies.

The repository has a helper, `build.bat`, that prefers this known JDK path when it exists:

```text
%LOCALAPPDATA%\Programs\Temurin\jdk-17.0.21.1+2
```

If that exact path is absent, it uses the current `JAVA_HOME`. If `JAVA_HOME` is also unset, the helper falls back to `.gradle\jdks\jdk-21.0.1+12` under the repository. That fallback may not exist on another PC, so set `JAVA_HOME` explicitly when needed.

`JAVA_HOME` must point to the JDK root folder. Do not include `\bin` or `\java.exe` in its value.

## Standard build

Open PowerShell and change to the repository root (the directory containing `build.bat`):

```powershell
Set-Location 'D:\AIML\github\HomeSphere_TV'
```

Check Java. `build.bat` will prefer the repository owner's known Temurin path if it exists; otherwise the environment below supplies the JDK:

```powershell
$env:JAVA_HOME = 'C:\Path\To\Your\JDK-17'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
Test-Path "$env:JAVA_HOME\bin\java.exe"
& "$env:JAVA_HOME\bin\java.exe" -version
```

`Test-Path` should print `True`, and Java should report version 17. If the known Temurin path exists, the simpler build command is enough because `build.bat` selects it automatically:

```powershell
.\build.bat
```

The script runs `gradlew.bat clean assembleDebug`. Wait for `BUILD SUCCESSFUL`, then confirm the APK exists:

```powershell
$apk = '.\app\build\outputs\apk\debug\app-debug.apk'
Get-Item $apk | Select-Object FullName, Length, LastWriteTime
```

Optional: install it on a connected Android TV with USB debugging enabled and `adb` available on `PATH`:

```powershell
adb install -r $apk
```

## Build without `build.bat`

Use this if you want to bypass its JDK selection and control Java from the current PowerShell session:

```powershell
$env:JAVA_HOME = 'C:\Path\To\Your\JDK-17'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
.\gradlew.bat clean assembleDebug --no-daemon
```

Run the command from the repository root.

## Common Java and path failures

### `JAVA_HOME is set to an invalid directory`

Set it to the JDK root, then confirm the executable exists:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-17...'
Test-Path "$env:JAVA_HOME\bin\java.exe"
```

If the result is `False`, find the actual JDK installation folder and update the value. Do not set it to `...\bin`.

### Java 8, Java 11, or an unexpected Java version is used

The Android project compiles with Java 17. Check the process environment, not only the system-wide setting:

```powershell
$env:JAVA_HOME
where.exe java
java -version
```

Then set `JAVA_HOME` and prepend its `bin` folder as shown above. `where.exe java` may list other Java installs; Gradle's selected runtime is controlled by `JAVA_HOME` for these commands.

### `SDK location not found`

Install Android SDK Platform 34 and Build Tools using Android Studio > SDK Manager. Android Studio normally creates `local.properties` with the SDK path; that file is intentionally ignored by Git. If building on a new PC, open the project once in Android Studio and set its Android SDK location, or create `local.properties` in the repository root with the path to that machine's SDK, for example:

```properties
sdk.dir=C\:\\Users\\YourName\\AppData\\Local\\Android\\Sdk
```

Do not commit `local.properties`; it is machine-specific.

### Gradle cannot download a distribution or dependencies

The root wrapper downloads Gradle 8.2 from `services.gradle.org`; Android dependencies come from Google Maven and Maven Central. Check network/proxy access, then rerun the same build. Do not install a system Gradle to work around a wrapper download issue.

### Build uses a stale daemon or cache

Close Android Studio builds, then stop Gradle daemons and retry:

```powershell
.\gradlew.bat --stop
.\build.bat
```

The helper already runs `clean`. Avoid deleting the entire user Gradle cache unless the error points to corrupted cached files; doing so forces all dependencies to download again.

### APK builds but cannot install on the TV

Check that the TV runs Android 8.0/API 26 or later, has enough free storage, and allows app installation from your chosen transfer method. If Android reports a signature mismatch for an older install, uninstall that older app and install again; uninstalling clears that app's local data.

## Claude setup on the TV

The assistant calls Anthropic directly over HTTPS; no local backend or development certificate is needed. In the app, open **AI Assistant > Connect Claude**, enter the API key, and choose **Verify and save**. The key is encrypted locally using Android Keystore and is not included in the APK. Never put a real key in source code or commit it. If a key is exposed in chat, screenshots, or logs, revoke it and create a replacement.

## Instructions for Qwen or another coding model

Paste this prompt after opening the repository:

> Build the HomeSphere Android TV debug APK on Windows. Read `BUILDING_ANDROID_TV_APK.md` and inspect `build.bat` first. Run PowerShell from the repository root. Use JDK 17; `JAVA_HOME` must point to the JDK root, not its `bin` folder. Prefer `.\build.bat`; if its Java selection is wrong, set `JAVA_HOME` and prepend `$env:JAVA_HOME\bin` to `PATH`, then run `.\gradlew.bat clean assembleDebug --no-daemon`. If the build fails, report the first actionable error and fix only the actual cause; do not change Gradle, Android Gradle Plugin, Kotlin, SDK, or Java versions just to hide a path/environment issue. On success, verify `app\build\outputs\apk\debug\app-debug.apk` exists and report its full path and size. Never include a real Claude API key in source code, build files, or the APK.

## Build notes for reviewers

- The normal APK command is `build.bat` or the root `gradlew.bat`.
- A successful build ends with `BUILD SUCCESSFUL` and creates the APK path listed above.
- The assistant sends prompts directly to Anthropic over HTTPS. The API key is entered on the TV and stored encrypted there; it is not embedded in the APK.
- Release builds require production signing configuration.
