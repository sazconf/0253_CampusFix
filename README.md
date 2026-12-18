# CampusFix (Android Application)

CampusFix is a modern Android application for the **Campus Facility Complaint and Maintenance Management System**. It enables campus students and staff (**Reporters**), Facilities/Admin Staff (**Admins**), and Maintenance Workers (**Technicians**) to submit, manage, assign, track, and verify facility maintenance complaints across campus.

---

## Key Features Implemented

- **Role-Based Access Control (RBAC):** Dedicated role shells and route guards for `REPORTER`, `ADMIN`, and `TECHNICIAN`, backed by JWT Bearer auth, automatic 401 refresh-token rotation, and Android Keystore AES-256-GCM encrypted DataStore session storage.
- **Reporter Experience (5-Tab Shell):** Database-backed dashboard summary, complaint submission with JPEG/PNG/WebP (≤ 5 MB) photo attachment, offline per-user SQLite drafts (Create/Edit/Search/Delete/Submit), combined AND filtering on My Complaints, authenticated photo & status-history detail view, and notifications.
- **Admin Experience (5-Tab Shell):** Global complaint metrics & user overview, full Complaint CRUDS (including Admin-created complaints without requiring a Reporter), Technician assignment & reassignment, completion report inspection (Approve & Mark Completed, Request Rework with mandatory remark, Close with mandatory remark, immutable terminal states), and User Management scoped strictly to `REPORTER` and `TECHNICIAN` accounts.
- **Technician Experience:** Role dashboard shell ready for Milestone 4 task execution and completion report submission.

---

## Technology Stack

- **Language:** Kotlin 2.2+
- **UI Framework:** Jetpack Compose (Material 3)
- **Architecture:** MVVM + Repository Pattern + Manual DI (`AppContainer`)
- **Asynchronous Execution:** Kotlin Coroutines & StateFlow
- **Navigation:** Navigation Compose (`androidx.navigation:navigation-compose`)
- **Networking:** Retrofit 2 & OkHttp 4 (`AuthInterceptor`, `TokenAuthenticator`, Gson)
- **Local Persistence:** Direct Android SQLite (`SQLiteOpenHelper`, no Room per SRS Section 18.1) & App-Private Photo Storage (`filesDir/draft_photos`)
- **Preferences & Security:** DataStore Preferences + Android Keystore AES-256-GCM encryption

---

## Requirements

- **Android Studio:** Android Studio Ladybug (2024.2.1+) or newer
- **JDK:** Java 11 or Java 17+
- **Minimum SDK:** API Level 28 (Android 9.0)
- **Target / Compile SDK:** API Level 37

---

## How to Open and Run

1. Open the repository root in Android Studio and allow Gradle to sync.
2. Optionally override the API base URL (defaults to `http://10.0.2.2/api/v1/`):
   ```bash
   ./gradlew app:assembleDebug -PCAMPUSFIX_API_BASE_URL=http://192.168.1.10/api/v1/
   ```
3. Run unit tests:
   ```bash
   ./gradlew app:testDebugUnitTest
   ```
