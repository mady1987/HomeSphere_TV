# HomeSphere TV

Android TV family dashboard built with Kotlin, Jetpack Compose, and Room.

## Build a debug APK

Requirements: Windows, Android SDK Platform 34, and JDK 17. From the repository root, run:

```bat
build.bat
```

The APK is written to `app\build\outputs\apk\debug\app-debug.apk`.

`build.bat` uses the JDK 17 bundled in `jdk-17` when available. Otherwise, set `JAVA_HOME` to a JDK 17 folder and run the script. You can also build directly with the Gradle wrapper:

```powershell
.\gradlew.bat assembleDebug --no-daemon
```

## Install on a TV

Enable ADB on the TV, connect it, then run:

```powershell
adb devices
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

The debug APK is for development. Release builds require a separate, securely managed signing setup.

Qwen Code can use the repository skill with `/homesphere-tv`. OpenCode discovers the same workflow at `.opencode/skills/homesphere-tv/SKILL.md`.
