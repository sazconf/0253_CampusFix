# CampusFix — Development Roadmap & Commit Log

This document tracks the strategic development milestones and genuine commit history for the CampusFix Android Application.

---

## 🎯 Milestone Overview

- [x] **Milestone 1: Repository Initialization & Baseline Architecture**
  - Workspace inspection & Android SDK configuration verification.
  - Application package configuration (`com.sazconf.campusfix`, minSdk 28, targetSdk 37).
  - Dependency configuration via Gradle Kotlin DSL and Version Catalog (`libs.versions.toml`).
  - Architecture foundation setup (`core`, `data`, `domain`, `feature` modules).
  - Material 3 theme & Jetpack Compose Navigation baseline.
  - Project documentation (`README.md`, `.gitignore`, `docs/ROADMAP.md`).
  - Git remote linkage (`https://github.com/sazconf/0253_CampusFix`).
  - Verified compilation & initial build.

- [x] **Milestone 2: Authentication & Role-Based Access Control (RBAC)**
  - DataStore preference storage for Auth tokens and user roles (with Android Keystore AES-256-GCM token encryption).
  - Authentication remote API endpoints (`/auth/register`, `/auth/login`, `/auth/refresh`, `/auth/logout`), Bearer interceptor, 401 refresh-token authenticator, & repository integration.
  - Login & Registration Compose UI screens with client-side validation and ViewModel state handling.
  - Role-based routing for Reporter, Admin, and Technician dashboards with session restoration and logout.
  - Verified JVM unit tests & debug APK build.

- [x] **Milestone 3: Reporter Feature — Facility Complaint Management**
  - Complaint creation & draft-editing screen with mandatory category selection, manual location, and optional photo attachment (JPEG/PNG/WebP ≤ 5 MB) persisted to Android app-private storage.
  - Direct Android SQLite (`SQLiteOpenHelper`, no Room per SRS Section 18.1) persistence for `CachedComplaintCategory` and per-user isolated `ComplaintDraft` CRUDS (with pre-sync offline guard and failure-safe submission retention).
  - Full 5-tab Reporter shell: database-backed Dashboard (Total, Under Review, In Progress, Completed, Closed + Recent Complaints), My Complaints (combined AND filtering across keyword, status, category), Complaint Details (authenticated photo streaming, assigned technician, status history, completion reports), My Drafts, Notifications (manual refresh + mark read), and Account/Logout.
  - Verified JVM unit tests (35 passed, 0 failed) & debug APK build.

- [x] **Milestone 4: Admin Feature — Maintenance Workflow & Assignment**
  - Full 5-tab Admin shell: Dashboard (Total Complaints, Under Review, In Progress, Completed, Closed, Total Eligible Users + Quick Actions + Recent Complaints), Complaint Management, User Management, Notifications, and Admin Account/Logout.
  - Full remote Complaint CRUDS (`POST`, `GET` with combined AND keyword/status/category filters, `PATCH`, confirmed hard `DELETE`), including Admin-created complaints without requiring a Reporter account.
  - Technician assignment & reassignment workflow (`POST /complaints/{id}/assign`) restricted to active non-deleted Technicians and non-terminal complaints.
  - Completion report inspection with authenticated photos, Approve & Mark Completed (`PATCH /complaints/{id}/status` requiring pending completion report), Request Rework (`POST /complaints/{id}/rework` with mandatory remark), Close Complaint (mandatory closure remark), and terminal status immutability (`COMPLETED`/`CLOSED`).
  - Admin User Management strictly scoped to `REPORTER` and `TECHNICIAN` accounts (Create, Edit, Role switch `REPORTER ↔ TECHNICIAN`, Disable/Activate via `PATCH /users/{id}/status`, Soft Delete via `DELETE /users/{id}`), preventing any Admin account creation or role escalation.
  - Verified JVM unit tests (47 passed, 0 failed) & debug APK build.

- [x] **Milestone 5: Technician Feature — Task Execution & Updates**
  - Full 4-tab Technician shell: Dashboard (Active Assigned Tasks, Completed Tasks, Pending Reports, Rework Requested, Approved/Closed counts + Recent Assigned Tasks), My Tasks, Alerts (Notifications with unread badge and manual refresh), and Technician Account/Logout.
  - Assigned Tasks list (`GET /technician/tasks`) with keyword search only (category filtering excluded for Technician UI in v2.0 per SRS / Sequence 12).
  - Task Details screen (`GET /complaints/{id}`, `/photo`, `/completion-reports`, `/history`) showing Reporter complaint info, authenticated original photo, assignment metadata, highlighted Admin rework feedback banner, prior completion reports with photos, and Submit/Resubmit Completion Report CTA.
  - Completion Report Submission (`POST /complaints/{id}/completion-report`) enforcing mandatory photo proof (JPEG/PNG/WebP ≤ 5 MB) and mandatory remark (2–5000 chars), temporary photo cleanup on success/discard, and Report Submitted confirmation screen clarifying complaint status remains `ASSIGNED_IN_PROGRESS` pending Admin review.
  - Strict Technician RBAC route isolation across all Technician routes (`technician_dashboard`, `technician_task_detail`, `technician_submit_report`, `technician_report_submitted`).
  - Verified JVM unit tests (60 passed, 0 failed) & debug APK build.

- [x] **Milestone 6: Polishing, Offline Sync, Testing & Release**
  - Connectivity monitoring (`NetworkConnectivityMonitor` + `ACCESS_NETWORK_STATE`), reusable `ConnectivityStatusBanner` across all 3 role shells, and automatic category cache synchronization on reconnect.
  - Offline sync orchestration (`OfflineSyncManager`): DataStore category sync metadata, failure-safe per-user batch `"Sync All Drafts"` workflow, and startup orphaned app-private photo reclamation.
  - Codebase polish: removed obsolete Milestone 1/2 placeholder screens (`HomeScreen`, `RoleDashboardScaffold`, `Screen.Home`).
  - Release hardening & optimization: excluded Keystore-encrypted DataStore, SQLite drafts, and app-private photos from Auto Backup & Device Transfer (`backup_rules.xml`, `data_extraction_rules.xml`), configured AGP 9.3+ full-mode R8 optimization & resource shrinking with `src/main/keepRules/campusfix-rules.keep`, debug `applicationIdSuffix`, and overridable `CAMPUSFIX_API_BASE_URL`.
  - Expanded testing suite: **72 JVM unit tests** (including `OfflineSyncManagerTest`, `AuthNetworkLayerTest`, `PreferencesManagerTest`, `DraftBatchSyncViewModelTest`) plus Android SQLite & Jetpack Compose UI instrumented tests (`CampusFixSqliteInstrumentedTest`, `CampusFixComposeUiTest`).
  - Verified full Gradle pipeline: `:app:testDebugUnitTest` (72/72 passed), `:app:assembleDebugAndroidTest`, `:app:assembleDebug`, and R8-minified `:app:assembleRelease`.

---

## 📝 Milestone 1 Commit History Log

| Commit Hash | Milestone / Scope | Commit Summary Message |
| :--- | :--- | :--- |
| `55d8a27` | Milestone 1 | `build: configure gradle version catalog and project dependencies` |
| `394d33b` | Milestone 1 | `refactor: update application package namespace to com.sazconf.campusfix` |
| `1628dcc` | Milestone 1 | `style: implement Material 3 brand palette, typography, and dark/light theme support` |
| `b8f2539` | Milestone 1 | `feat: establish project architecture structure for core, data, and domain packages` |
| `680075f` | Milestone 1 | `feat: implement compose navigation host baseline and launchable home screen` |
| `62504fa` | Milestone 1 | `docs: add README.md, comprehensive .gitignore, and development ROADMAP.md` |

---

## 📝 Milestone 2 Commit History Log

| Commit Hash | Milestone / Scope | Commit Summary Message |
| :--- | :--- | :--- |
| `ab80ea1` | Milestone 2 | `chore: configure network permissions, cleartext LAN config, and base API URL` |
| `56d7364` | Milestone 2 | `feat: add User, AuthSession domain models and AuthRepository contract` |
| `384358e` | Milestone 2 | `feat: implement Keystore-encrypted DataStore token and role persistence` |
| `7ba1001` | Milestone 2 | `feat: define authentication REST API DTOs, error parsing, and Retrofit endpoints` |
| `bac348d` | Milestone 2 | `feat: add Bearer auth interceptor, token refresh authenticator, and AuthRepositoryImpl` |
| `349414a` | Milestone 2 | `feat: implement AuthValidator and authentication ViewModels for Login and Register` |
| `1f35d2e` | Milestone 2 | `feat: build Material 3 Login and Reporter Registration Compose screens` |
| `d9e7c6c` | Milestone 2 | `feat: implement role-based navigation and Reporter, Admin, and Technician dashboards` |
| `8e0bdf7` | Milestone 2 | `test: add unit tests for auth validation, error parsing, RBAC routing, and ViewModels` |

---

## 📝 Milestone 3 Commit History Log

| Commit Hash | Milestone / Scope | Commit Summary Message |
| :--- | :--- | :--- |
| `58bc643` | Milestone 3 | `feat: add complaint, category, draft, dashboard, and notification domain models and repository contracts` |
| `b2b4385` | Milestone 3 | `refactor: replace Room stubs with direct Android SQLite helper and per-user local data sources` |
| `36bbcba` | Milestone 3 | `feat: implement app-private local photo storage and image content validation` |
| `954b91b` | Milestone 3 | `feat: define complaint, category, dashboard, and notification REST DTOs and Retrofit endpoints` |
| `fce666a` | Milestone 3 | `feat: implement Category, Draft, Complaint, and Notification repositories and DI wiring` |
| `ecae220` | Milestone 3 | `feat: add ComplaintValidator and Reporter feature ViewModels for dashboard, submission, drafts, tracking, and notifications` |
| `fa0e790` | Milestone 3 | `feat: build reusable Reporter UI components, status badges, dropdown filters, and photo previews` |
| `fa6efe5` | Milestone 3 | `feat: implement Reporter Home dashboard, Account tab, and bottom navigation bar` |
| `6e06f24` | Milestone 3 | `feat: build Submit Complaint form with photo picker and Offline Draft Management screen` |
| `c719e34` | Milestone 3 | `feat: build My Complaints tracking, Complaint Details, and Notifications Compose screens` |
| `39082cb` | Milestone 3 | `feat: wire Reporter 5-tab navigation shell, sub-screen routes, and RBAC route guard` |
| `3654690` | Milestone 3 | `test: add unit tests for Milestone 3 validation, photo rules, draft persistence, and Reporter ViewModels` |
| `b33ec42` | Milestone 3 | `docs: mark Milestone 3 complete and record commit history in ROADMAP.md` |

---

## 📝 Milestone 4 Commit History Log

| Commit Hash | Milestone / Scope | Commit Summary Message |
| :--- | :--- | :--- |
| `87320a1` | Milestone 4 | `feat(admin): add admin domain models and repository contracts` |
| `af0a8a9` | Milestone 4 | `feat(admin): add admin REST DTOs and Retrofit endpoints` |
| `9374a8d` | Milestone 4 | `feat(admin): implement admin repository methods and wire AppContainer` |
| `b7291cb` | Milestone 4 | `feat(admin): add admin validator and feature ViewModels` |
| `2363e46` | Milestone 4 | `feat(admin): add admin bottom navigation, home dashboard, and account tabs` |
| `1da7c48` | Milestone 4 | `feat(admin): add complaint management list and create/edit complaint screen` |
| `9dd00ae` | Milestone 4 | `feat(admin): add complaint detail, technician assignment, and report review UI` |
| `d76ceb7` | Milestone 4 | `feat(admin): add user management screen for Reporter and Technician accounts` |
| `0364811` | Milestone 4 | `feat(admin): wire 5-tab admin shell, navigation routes, and RBAC guards` |
| `d779390` | Milestone 4 | `test(admin): add unit tests for admin validator, repositories, and ViewModels` |
| `3e24708` | Milestone 4 | `docs: mark Milestone 4 complete and record commit history in ROADMAP.md` |

---

## 📝 Milestone 5 Commit History Log

| Commit Hash | Milestone / Scope | Commit Summary Message |
| :--- | :--- | :--- |
| `c36c00a` | Milestone 5 | `feat(technician): add technician dashboard domain models and repository contracts` |
| `c37cbeb` | Milestone 5 | `feat(technician): add technician REST DTOs and Retrofit API endpoints` |
| `294dd75` | Milestone 5 | `feat(technician): implement TechnicianRepositoryImpl and wire AppContainer` |
| `36df68b` | Milestone 5 | `feat(technician): add TechnicianValidator and Technician ViewModels` |
| `1d64f36` | Milestone 5 | `feat(technician): add technician bottom navigation, dashboard home, and account tabs` |
| `9866fef` | Milestone 5 | `feat(technician): build Assigned Tasks list screen with keyword search` |
| `f02ef05` | Milestone 5 | `feat(technician): build Task Details screen with photo preview and rework history` |
| `86113c7` | Milestone 5 | `feat(technician): build Submit Completion Report and Report Submitted confirmation screens` |
| `de4c6f4` | Milestone 5 | `feat(technician): wire 4-tab technician shell, sub-screen routes, and RBAC guards` |
| `cb72f46` | Milestone 5 | `test(technician): add unit tests for technician validator, repository, and ViewModels` |
| `d728c33` | Milestone 5 | `docs: mark Milestone 5 complete and record commit history in ROADMAP.md` |

---

## 📝 Milestone 6 Commit History Log

| Commit Hash | Milestone / Scope | Commit Summary Message |
| :--- | :--- | :--- |
| `b99d41d` | Milestone 6 | `feat(offline): add NetworkConnectivityMonitor and ACCESS_NETWORK_STATE permission` |
| `88542bf` | Milestone 6 | `feat(offline): add category sync metadata, orphaned photo cleanup, and OfflineSyncManager` |
| `bd79f6e` | Milestone 6 | `feat(offline): add connectivity banner, auto category refresh, and Sync All Drafts workflow` |
| `563fd8f` | Milestone 6 | `refactor(polish): remove obsolete baseline HomeScreen and RoleDashboardScaffold stubs` |
| `2b1912d` | Milestone 6 | `chore(release): harden backup rules, configure AGP 9 R8 keepRules, and enable full release optimization` |
| `43efcc5` | Milestone 6 | `test(offline): add unit tests for OfflineSyncManager, AuthInterceptor, and TokenAuthenticator` |
| `27e38bd` | Milestone 6 | `test(storage): add unit tests for PreferencesManager metadata and DraftListViewModel batch sync` |
| `dd6c431` | Milestone 6 | `test(androidTest): add Compose UI and SQLite instrumented test suites` |
| `0880f64` | Milestone 6 | `docs: update README.md with complete architecture, offline sync, testing, and release guide` |
