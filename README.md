# CampusFix (Android Application)

CampusFix is a modern Android application for the **Campus Facility Complaint and Maintenance Management System**. It enables campus students and staff (**Reporters**), Facilities/Admin Staff (**Admins**), and Maintenance Workers (**Technicians**) to submit, manage, assign, track, and verify facility maintenance complaints across campus.

---

## ✨ Key Features

- **Role-Based Access Control (RBAC):** Dedicated role shells and route guards for `REPORTER`, `ADMIN`, and `TECHNICIAN`, backed by JWT Bearer auth, automatic 401 refresh-token rotation, and Android Keystore AES-256-GCM encrypted DataStore session storage.
- **Reporter Experience (5-Tab Shell):** Database-backed dashboard summary, complaint submission with JPEG/PNG/WebP (≤ 5 MB) photo attachment, offline per-user SQLite drafts (Create/Edit/Search/Delete/Submit/Sync All), combined AND filtering on My Complaints, authenticated photo & status-history detail view, and notifications.
- **Admin Experience (5-Tab Shell):** Global complaint metrics & user overview, full Complaint CRUDS (including Admin-created complaints without requiring a Reporter), Technician assignment & reassignment, completion report inspection (Approve & Mark Completed, Request Rework with mandatory remark, Close with mandatory remark, immutable terminal states), and User Management scoped strictly to `REPORTER` and `TECHNICIAN` accounts.
- **Technician Experience (4-Tab Shell):** Assigned workload dashboard, keyword-searchable Assigned Tasks list, Task Details with original Reporter photo and Admin rework feedback highlights, and Completion Report submission requiring both photo proof and remarks.
- **Offline Resilience & Sync:** Connectivity-aware offline banner across all role dashboards, automatic category cache synchronization on reconnect, failure-safe per-user SQLite draft persistence & batch sync (`OfflineSyncManager`), and startup orphaned app-private photo cleanup.

---

## 🛠️ Technology Stack

- **Language:** Kotlin 2.2+
- **UI Framework:** Jetpack Compose (Material 3)
- **Architecture:** MVVM + Repository Pattern + Manual DI (`AppContainer`)
- **Asynchronous Execution:** Kotlin Coroutines & StateFlow
- **Navigation:** Navigation Compose (`androidx.navigation:navigation-compose`)
- **Networking:** Retrofit 2 & OkHttp 4 (`AuthInterceptor`, `TokenAuthenticator`, Gson)
- **Local Persistence:** Direct Android SQLite (`SQLiteOpenHelper`, no Room per SRS Section 18.1) & App-Private Photo Storage (`filesDir/draft_photos`)
- **Preferences & Security:** DataStore Preferences + Android Keystore AES-256-GCM encryption + hardened `backup_rules.xml` / `data_extraction_rules.xml`
- **Build & Release:** AGP 9.4.1 Kotlin DSL, Version Catalog (`libs.versions.toml`), R8 Full-Mode code & optimized resource shrinking (`src/main/keepRules/campusfix-rules.keep`)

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
   - Select **File > Open...** and open the repository root directory.
   - Allow Gradle to sync dependencies automatically.

3. **Configure API Base URL (Optional):**
   - Defaults to `http://10.0.2.2/api/v1/` (Android Emulator host loopback to local XAMPP Apache API).
   - Override for a LAN device or production host via Gradle property:
     ```bash
     ./gradlew app:assembleDebug -PCAMPUSFIX_API_BASE_URL=http://192.168.1.10/api/v1/
     ```

4. **Run Application:**
   - Select an Android Emulator (API 28+) or physical device and click **Run** (`Shift + F10`).

---

## 🧪 Testing & Verification

```bash
# Run all JVM unit tests (72 tests covering auth, validation, RBAC, SQLite/draft logic, sync, repositories, ViewModels)
.\gradlew.bat app:testDebugUnitTest

# Build Android instrumentation & Compose UI tests (SQLite + Compose UI suites)
.\gradlew.bat app:assembleDebugAndroidTest

# Run instrumentation tests on a connected device/emulator
.\gradlew.bat app:connectedDebugAndroidTest
```

---

## 📦 Building Debug & Release APKs

```bash
# Debug APK (applicationId: com.sazconf.campusfix.debug)
.\gradlew.bat app:assembleDebug

# R8-optimized Release APK (applicationId: com.sazconf.campusfix)
.\gradlew.bat app:assembleRelease
```

Generated artifacts:
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- Release APK: `app/build/outputs/apk/release/app-release-unsigned.apk`

---

## 📂 Project Structure

```
app/src/
├── main/
│   ├── keepRules/campusfix-rules.keep    # AGP 9.3+ R8 full-mode Gson/Retrofit keep rules
│   ├── res/xml/                          # Hardened backup, data extraction, & network security configs
│   └── java/com/sazconf/campusfix/
│       ├── CampusFixApplication.kt       # App entry point & startup orphan photo cleanup
│       ├── MainActivity.kt               # Edge-to-edge Compose host Activity
│       ├── core/
│       │   ├── common/                   # Resource wrapper
│       │   ├── di/                       # AppContainer manual dependency graph
│       │   ├── navigation/               # CampusFixNavHost, Screen routes, & RBAC guard
│       │   ├── network/                  # NetworkClient, AuthInterceptor, TokenAuthenticator, ConnectivityMonitor
│       │   └── ui/                       # Material 3 theme & reusable ConnectivityStatusBanner
│       ├── data/
│       │   ├── local/                    # Direct SQLite helper, data sources, photo storage, Keystore DataStore
│       │   ├── remote/                   # Retrofit ApiService, DTOs, & ApiErrorParser
│       │   ├── repository/               # Repository implementations
│       │   └── sync/                     # OfflineSyncManager (category sync, batch drafts, orphan cleanup)
│       ├── domain/
│       │   ├── model/                    # Domain entities & status enums
│       │   └── repository/               # Repository interfaces
│       └── feature/
│           ├── auth/                     # Login, Reporter Registration, & Session management
│           ├── reporter/                 # 5-tab Reporter shell, complaint submission, drafts, notifications
│           ├── admin/                    # 5-tab Admin shell, complaint workflow, user management
│           └── technician/               # 4-tab Technician shell, task details, completion reports
├── test/                                 # 72 JVM unit tests
└── androidTest/                          # SQLite & Jetpack Compose UI instrumented tests
```
