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

- [ ] **Milestone 2: Authentication & Role-Based Access Control (RBAC)**
  - DataStore preference storage for Auth tokens and user roles.
  - Authentication remote API endpoints & repository integration.
  - Login & Registration Compose UI screens with validation.
  - Role-based routing for Reporter, Admin, and Technician.

- [ ] **Milestone 3: Reporter Feature — Facility Complaint Management**
  - Complaint creation screen with image attachment capabilities.
  - Local complaint draft persistence using Room database.
  - Reporter complaint status tracking dashboard.

- [ ] **Milestone 4: Admin Feature — Maintenance Workflow & Assignment**
  - Admin dashboard displaying campus complaint metrics & filtering.
  - Complaint triage & technician assignment workflow.

- [ ] **Milestone 5: Technician Feature — Task Execution & Updates**
  - Technician assigned work list with status updates (In Progress, Resolved).
  - Real-time work resolution notes & image proof upload.

- [ ] **Milestone 6: Polishing, Offline Sync, Testing & Release**
  - Room & DataStore offline synchronization logic.
  - Unit tests & Compose UI testing setup.
  - Release build & APK optimization.

---

## 📝 Milestone 1 Commit History Log

| Commit Hash | Milestone / Scope | Commit Summary Message |
| :--- | :--- | :--- |
| `[HASH]` | Milestone 1 | `build: configure gradle version catalog libs.versions.toml for compose and android sdk 37` |
| `[HASH]` | Milestone 1 | `refactor: update application package namespace to com.sazconf.campusfix` |
| `[HASH]` | Milestone 1 | `style: implement Material 3 brand palette, typography, and dark/light theme support` |
| `[HASH]` | Milestone 1 | `feat: establish project architecture structure for core, data, domain, and feature packages` |
| `[HASH]` | Milestone 1 | `feat: implement compose navigation host baseline and launchable home screen` |
| `[HASH]` | Milestone 1 | `docs: add README.md, comprehensive .gitignore, and development ROADMAP.md` |
| `[HASH]` | Milestone 1 | `chore: initialize repository main branch and setup remote origin` |
