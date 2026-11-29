# HomeSphere TV - Sony BRAVIA KD-65X74L Native Android TV Application

## Overview

HomeSphere TV is a premium 65-inch TV dashboard application designed for Sony BRAVIA KD-65X74L with a Google TV-style interface. Built with Kotlin and Jetpack Compose, it features offline operation with persistent storage using Room database and DataStore.

## Features

- **Premium Dashboard UI**: Dark navy background with teal/blue accent colors
- **Family Profiles**: Support for 4 family members (2 parents, 2 children)
- **Daily Challenges**: Interactive daily tasks and challenges
- **Weather Widget**: Weather placeholder display
- **Six Navigation Cards**:
  - Setup Assistant
  - Aquarium
  - Kids Learning
  - AI Assistant
  - Family Games
  - Daily Dashboard

## Technology Stack

- **Language**: Kotlin
- **UI Framework**: Jetpack Compose for TV
- **Database**: Room (SQLite)
- **Preferences**: DataStore
- **Architecture**: MVVM (Model-View-ViewModel)
- **Target**: Android 14 (API 34)
- **TV Support**: LEANBACK_LAUNCHER, D-pad navigation, remote/back handling

## Project Structure

```
app/
├── src/main/
│   ├── java/com/homesphere/tv/
│   │   ├── data/local/           # Database entities and DAOs
│   │   │   ├── FamilyProfile.kt
│   │   │   ├── FamilyProfileDao.kt
│   │   │   ├── ThemeSettings.kt
│   │   │   ├── ThemeSettingsDao.kt
│   │   │   ├── NetworkStatus.kt
│   │   │   ├── NetworkStatusDao.kt
│   │   │   ├── DatabaseExporter.kt
│   │   │   └── HomeSphereDatabase.kt
│   │   ├── data/repository/      # Repository classes
│   │   │   ├── FamilyProfileRepository.kt
│   │   │   └── SettingsRepository.kt
│   │   ├── model/                # ViewModels
│   │   │   └── DashboardViewModel.kt
│   │   ├── ui/                   # UI composables
│   │   │   ├── SplashScreen.kt
│   │   │   └── theme/
│   │   │       ├── HomeSphereTheme.kt
│   │   │       └── AppTheme.kt
│   │   └── MainActivity.kt
│   └── AndroidManifest.xml
├── build.gradle.kts
└── settings.gradle.kts
```

## Build Instructions

### Prerequisites

1. **Android Studio**: Install the latest version with Android TV templates
2. **Java JDK**: Version 17 or higher
3. **Gradle**: Version 8.2 or higher

### Environment Setup

Option 1: Use Android Studio's built-in SDK manager
- Open Android Studio → Tools → SDK Manager
- Install "Android TV" package
- Set minSdkVersion to 26, targetSdkVersion to 34

Option 2: Manual setup (if using groww_portfolio_reviewer_mobile)
```bash
# Check for available JDK
find "$HOME/.android-sdk" -name "jdk*" -o -name "jre*" 2>/dev/null | head -5

# Or use system Java if available
java -version

# Set JAVA_HOME if needed
export JAVA_HOME=/path/to/jdk17
```

### Building the Project

1. **Open in Android Studio**:
   ```bash
   cd D:\AIML\github\HomeSphere_TV
   # Open with Android Studio or use command line build
   ```

2. **Sync Gradle**:
   - In Android Studio: File → Sync Project with Gradle Files
   - Or from command line:
     ```bash
     cd D:\AIML\github\HomeSphere_TV
     .gradlew.bat wrapper
     .gradlew.bat assembleDebug
     ```

3. **Build APK**:
   ```bash
   # Debug build (for development/testing)
   .gradlew.bat assembleDebug
   
   # Release build (requires signing)
   .gradlew.bat assembleRelease
   ```

4. **Install on TV**:
   ```bash
   # Copy APK to TV for installation
   adb install app/build/outputs/apk/debug/app-debug.apk
   ```

### Gradle Configuration

The project uses:
- **Compose BOM**: 2023.10.01
- **Room**: 2.6.0
- **Coroutines**: Android integration
- **DataStore**: Preferences API

## Installation on Sony BRAVIA KD-65X74L

### Method 1: ADB Installation

```bash
# Enable USB debugging on TV
# Settings → About → Build number (tap 7 times)
# Settings → Developer options → USB debugging

# Connect TV to PC via HDMI and USB, or use network ADB
adb install app/build/outputs/apk/debug/app-debug.apk --replace
```

### Method 2: APK Side-load

1. Build release APK with proper signature
2. Transfer APK to TV via USB drive or network share
3. Install from Settings → Apps → Manage apps → Add from source

## Features Implementation

### Family Profiles System

The app supports four family profiles:
- Parent 1 (Adult)
- Parent 2 (Adult)
- Child 1 (Age 5)
- Child 2 (Age 10)

Each profile has:
- Unique avatar/icon
- Age-appropriate content filtering
- Personalized dashboard widgets

### Daily Challenges

Daily challenge card displays:
- Current date and time
- Weather placeholder
- Today's featured challenge
- Profile-specific suggestions

### Settings Menu

Settings includes:
- Theme toggle (light/dark)
- Sound on/off
- Notification preferences
- Network status display
- Profile management
- About/HomeSphere info

## UI Design Guidelines

- **Dark Navy Background**: `#1A2332`
- **Teal Accent**: `#4DB6AC`
- **Blue Accent**: `#4A90E2`
- **Large Typography**: TV-friendly readable sizes
- **Rounded Corners**: 24dp for cards, 20dp for avatars
- **TV Spacing**: 16dp margins, comfortable touch targets
- **Focus Indicators**: Clear focus states for D-pad navigation

## Database Schema

### FamilyProfile Entity
```kotlin
@Entity(tableName = "family_profiles")
data class FamilyProfile(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val profileType: ProfileType,
    val age: Int?,
    val isActive: Boolean = false
)

enum class ProfileType { PARENT, CHILD }
```

### ThemeSettings Entity
```kotlin
@Entity(tableName = "theme_settings")
data class ThemeSettings(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val themeMode: String,      // LIGHT/DARK
    val soundEnabled: Boolean,
    val notificationsEnabled: Boolean
)
```

### NetworkStatus Entity
```kotlin
@Entity(tableName = "network_status")
data class NetworkStatus(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val ssid: String?,
    val ipAddress: String?,
    val isConnected: Boolean
)
```

## Testing

### Unit Tests

```bash
.gradlelew.bat testDebugUnitTest
```

### UI Tests (Compose Test Rules)

```kotlin
@get:Rule val composeTestRule = createComposeRule()

@Test
fun splashScreenTest() {
    composeTestRule.setContent {
        SplashScreen()
    }
    // Test assertions
}
```

## Troubleshooting

### Build Issues

1. **Gradle sync failed**: Delete `.gradle` folder and rebuild
2. **Compose compiler errors**: Update Android Gradle plugin to latest version
3. **Room migration issues**: Ensure database schema is properly migrated

### TV Installation Issues

1. **ADB connection failed**: Enable USB debugging on TV, check cable
2. **APK install blocked**: Install from trusted sources only
3. **Leanback launcher not working**: Check Android version compatibility

## License

This project is for educational and portfolio purposes.

## Contributing

1. Fork the repository
2. Create a feature branch
3. Commit changes with clear messages
4. Push to the branch and create pull request

## Support

For issues or questions, check:
- Project README
- Android TV developer documentation
- Jetpack Compose for TV samples

---

**Note**: This project is designed for offline operation. All data persists using Room database and DataStore, with no external API dependencies required.
