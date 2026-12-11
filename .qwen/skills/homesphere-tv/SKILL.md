---
name: homesphere-tv
description: Always use this for HomeSphere TV repository work, including build, run, install, deploy, APK signing, Kotlin, Compose, Room, cleanup, and project workflow changes. It defines the stable APK path and safe Android TV update procedure.
priority: 10
---

# HomeSphere TV workflow

Use this skill when working in the HomeSphere TV repository.

## Keep the workspace reusable

- Check `git status --short` before editing. Preserve the user's existing changes.
- Prefer editing the existing Kotlin, resource, Gradle, or README files that own the behavior. Add a source file only when the feature needs a distinct class or Android resource; never create numbered, timestamped, or run-specific copies.
- Keep generated build output at its normal Gradle location. Rebuild and overwrite `app/build/outputs/apk/debug/app-debug.apk`; do not copy it to a new name or create backup APKs.
- Do not add new root-level batch files, logs, summaries, or instructions for a one-off run. Update the existing `README.md` or `build.bat` if reusable project guidance needs changing.
- Do not delete source files, signing material, user changes, or build inputs as cleanup unless the user explicitly asks for that specific removal.

## Build the app

From the repository root on Windows, run:

```bat
build.bat
```

This uses JDK 17 and runs `clean assembleDebug`, producing the same APK path on every run:

```text
app\build\outputs\apk\debug\app-debug.apk
```

If `build.bat` reports that JDK 17 is unavailable, use the repository JDK at `jdk-17\jdk-17.0.21.1+2` when present, or set `JAVA_HOME` to an installed JDK 17. The Android SDK Platform 34 must be installed and `local.properties` must point to the local SDK. Do not hardcode a machine-specific JDK or SDK path in tracked Gradle files.

After a requested code fix, build the debug APK and report whether it succeeded, the stable APK path, and any actionable warnings or errors. Do not claim the app was launched unless it was actually installed and started.

## Run on an Android TV or emulator

When the user asks to run or install the app, first check for a connected target:

```powershell
adb devices
```

If a device is available, build and install/update the existing package in place. Run the launch command only after installation succeeds:

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb shell monkey -p com.homesphere.tv 1
```

If `adb install -r` reports `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, the installed app has a different signer from the default debug APK. **Do not uninstall the app or clear its data.** Uninstalling deletes local app data.

Check whether the local HomeSphere signing key matches the installed app before updating:

1. Get the installed APK path with `adb shell pm path com.homesphere.tv`, then pull its `base.apk` to a fixed temporary path under `$env:TEMP` (never into the repository), for example `adb pull <device-base-apk-path> "$env:TEMP\homesphere-installed.apk"`. Reuse that temporary path and remove the file after the comparison.
2. Compare `& "$env:JAVA_HOME\bin\keytool.exe" -printcert -jarfile <pulled-apk>` with `& "$env:JAVA_HOME\bin\keytool.exe" -list -v -keystore homesphere_key.keystore -alias homesphere_key`. The SHA-1 certificate fingerprints must match.
3. If they match, re-sign the existing debug APK **in place** with the Android SDK's `apksigner`:

   ```powershell
   $apksigner = "$env:LOCALAPPDATA\Android\Sdk\build-tools\34.0.0\apksigner.bat" # adjust to the installed build-tools version
   & $apksigner sign --ks homesphere_key.keystore --ks-key-alias homesphere_key --ks-pass stdin --key-pass stdin app\build\outputs\apk\debug\app-debug.apk
   & $apksigner verify --print-certs app\build\outputs\apk\debug\app-debug.apk
   adb install -r app\build\outputs\apk\debug\app-debug.apk
   adb shell monkey -p com.homesphere.tv 1
   ```

   Enter the keystore and key passwords only at the interactive prompts. Never put them in command arguments, source files, scripts, logs, or Git. Confirm the verified signer matches the installed certificate before installation.
4. Delete the pulled temporary APK. Keep the original local keystore ignored by Git; never commit or push it.

If the keystore is missing or its certificate does not match, stop and ask the user before uninstalling. Do not replace the installed app with a different signer without approval. If no target is connected, finish the build and give the user the stable APK path. Do not create another installer or persistent APK copy. `apksigner` overwrites the supplied APK in place by default; see the [Android apksigner documentation](https://developer.android.com/tools/apksigner).

## App-specific notes

- This is a Kotlin, Jetpack Compose, Android TV app. Keep TV remote navigation and the existing screen structure in mind when changing UI.
- Room entities and DAOs are registered through `app/src/main/java/com/homesphere/tv/data/local/HomeSphereDatabase.kt`. Add migration coverage when changing a database schema; do not discard existing user data to make a build pass.
- The AI Assistant uses the existing Claude API integration. Never write API keys or signing passwords into source, generated files, or logs. Preserve the current runtime key entry and storage flow.
- The root `build.bat` is the single project build helper. `gradlew.bat` is the Gradle wrapper and must remain.
