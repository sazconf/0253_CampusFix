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

## 📅 Weekly Development

Development of CampusFix was structured across four weekly milestones (32 commits per week, 128 commits total):

| Week | Date | Milestone Focus | Commits |
| :--- | :--- | :--- | :---: |
| **Week 1** | 03/12/2026 | Project Foundation, Material 3 Theme, Networking, Keystore Storage & Auth/RBAC | 32 |
| **Week 2** | 10/12/2026 | Domain Models, Direct SQLite Offline Storage & Reporter Experience (5-Tab Shell) | 32 |
| **Week 3** | 18/12/2026 | Admin Experience (5-Tab Shell), Complaint CRUDS, Assignment/Review & User Management | 32 |
| **Week 4** | 25/12/2026 | Technician Experience (4-Tab Shell), Offline Sync Resilience, Release Hardening & Full Test Suite | 32 |

### Week 1 — 03/12/2026: Foundation, Security & Authentication
- Bootstrapped the Android Gradle project (AGP 9 Kotlin DSL, Version Catalog, `AndroidManifest.xml`, architecture docs, and UI wireframes).
- Built the Material 3 design system, core `Resource` wrapper, manual DI graph (`AppContainer`), and Retrofit/OkHttp networking with `AuthInterceptor` and `TokenAuthenticator` (automatic 401 refresh-token rotation).
- Implemented Android Keystore AES-256-GCM encrypted `PreferencesManager` (DataStore) for secure JWT session persistence.
- Delivered Reporter Registration, Login, Session restoration, and Role-Based Access Control (RBAC) route guards in `CampusFixNavHost`, backed by initial Auth unit tests.

### Week 2 — 10/12/2026: Local SQLite & Reporter Experience
- Defined core complaint, category, status, notification, and draft domain models along with DTOs and `ApiService` endpoints.
- Built direct Android `SQLiteOpenHelper` persistence (`categories_cache` and per-user `complaint_drafts` tables) and app-private photo storage (`filesDir/draft_photos`) with JPEG/PNG/WebP (≤ 5 MB) validation.
- Implemented the full 5-tab Reporter shell (**Home**, **My Complaints**, **Drafts**, **Notifications**, **Account**), complaint submission/draft editing, combined AND filtering, and authenticated detail/timeline views.
- Added Reporter validation, repository, draft/category SQLite, and ViewModel unit tests.

### Week 3 — 18/12/2026: Admin Experience & Workflow Governance
- Extended repositories and `ApiService` with Admin dashboard metrics, full Complaint CRUDS, Technician assignment/reassignment, completion report review, and `UserRepository` endpoints.
- Implemented Admin ViewModels and validation rules enforcing mandatory remarks for rework requests and closures as well as immutable terminal statuses (`Completed`, `Closed`).
- Built the full 5-tab Admin shell (**Dashboard**, **Complaints**, **Users**, **Notifications**, **Account**), complaint create/edit forms, detailed review & assignment dialogs, and User Management strictly scoped to `REPORTER` and `TECHNICIAN` accounts.
- Added Admin validator, repository, and ViewModel unit tests.

### Week 4 — 25/12/2026: Technician Experience, Offline Sync & Release Hardening
- Built the full 4-tab Technician shell (**Dashboard**, **My Tasks**, **Alerts**, **Account**), keyword-searchable assigned tasks, task detail view with Reporter photo & Admin rework feedback banners, and completion report submission (requiring both photo proof and remarks) plus Technician unit tests.
- Added `NetworkConnectivityMonitor`, category sync timestamp tracking, `OfflineSyncManager`, reusable `ConnectivityStatusBanner` across all role dashboards, batch **Sync All Drafts**, and startup orphan photo cleanup.
- Hardened `backup_rules.xml` and `data_extraction_rules.xml`, configured AGP 9 R8 full-mode optimization with `campusfix-rules.keep`, and added debug `applicationIdSuffix`.
- Completed network/storage/sync unit tests, on-device SQLite and Compose UI instrumentation tests, and final compliance audit documentation.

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
