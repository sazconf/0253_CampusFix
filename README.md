# CampusFix (Android Application)

CampusFix is a modern Android application for the **Campus Facility Complaint and Maintenance Management System**. It enables campus students and staff (Reporters), Facilities/Admin Staff (Admins), and Maintenance Workers (Technicians) to seamlessly submit, manage, assign, track, and resolve facility maintenance complaints across campus.

---

## 🛠️ Technology Stack

- **Language:** Kotlin 2.2+
- **UI Framework:** Jetpack Compose (Declarative UI with Material 3 Design)
- **Architecture:** MVVM (Model-View-ViewModel) + Repository Pattern
- **Asynchronous Execution:** Kotlin Coroutines & Flow
- **Navigation:** Navigation Compose (`androidx.navigation:navigation-compose`)
- **Networking:** Retrofit 2 & OkHttp 4 (with Gson converter & logging interceptor)
- **Local Persistence:** Room Database (SQLite ORM for offline complaint drafts)
- **Preferences:** DataStore Preferences
- **Build System:** Gradle Kotlin DSL with Version Catalog (`libs.versions.toml`)

---

## 📋 Requirements

- **Android Studio:** Android Studio Ladybug (2024.2.1+) or newer
- **JDK:** Java 11 or Java 17+
- **Minimum SDK:** API Level 28 (Android 9.0)
- **Target / Compile SDK:** API Level 37

---

## 🚀 How to Open and Run the Project

1. **Clone the Repository:**
   ```bash
   git clone https://github.com/sazconf/0253_CampusFix.git
   cd 0253_CampusFix
   ```

2. **Open in Android Studio:**
   - Open Android Studio.
   - Select **File > Open...** and navigate to the root directory `0253_CampusFix`.
   - Allow Gradle to sync dependencies automatically.

3. **Run Application:**
   - Select an Android Virtual Device (Emulator with API 28+) or a connected physical Android device.
   - Click the **Run** button (or press `Shift + F10`).

---

## 📦 How to Build Debug APK

Run the Gradle wrapper command from the project root directory:

```bash
# Windows
.\gradlew.bat app:assembleDebug

# Linux / macOS
./gradlew app:assembleDebug
```

The output APK will be generated at:
`app/build/outputs/apk/debug/app-debug.apk`

---

## 📂 Project Structure

```
app/src/main/java/com/sazconf/campusfix/
├── CampusFixApplication.kt       # Application Entry Point
├── MainActivity.kt               # Main Activity Container
├── core/
│   ├── common/                  # Resource wrappers & utility helpers
│   ├── navigation/              # Compose Navigation host & routes
│   ├── network/                 # Retrofit & OkHttp client configuration
│   └── ui/theme/                # Material 3 Theme, Typography, Color Palette
├── data/
│   ├── local/                   # Room database, Entities, DAOs, & DataStore
│   ├── remote/                  # Retrofit API Service contracts
│   └── repository/              # Data repository implementations
├── domain/
│   ├── model/                   # Domain entities (Complaint, UserRole)
│   └── repository/              # Repository interfaces
└── feature/
    ├── auth/                    # Authentication feature module
    ├── reporter/                # Reporter dashboard & complaint submission
    ├── admin/                   # Admin management & assignment module
    ├── technician/              # Technician workload & task status module
    └── home/                    # Minimal launchable Home screen
```
