# CampusFix — Development Roadmap

This document tracks the development milestones for the CampusFix Android Application.

## Milestone Overview

- [x] **Milestone 1: Project Setup, Specifications, Database Schema, Theme & Authentication Foundation**
  - Repository initialization, Gradle wrapper, and Version Catalog setup.
  - SRS specifications, architecture diagrams, ERD, wireframes, and sequence diagrams.
  - Backend database SQL migrations and seed scripts.
  - Material 3 theme, core navigation baseline, and Keystore-encrypted JWT authentication with RBAC routing.

- [x] **Milestone 2: Reporter Feature — Facility Complaint Management**
  - Complaint, category, draft, dashboard, and notification domain models and repository contracts.
  - Direct Android SQLite (`SQLiteOpenHelper`) persistence for cached categories and per-user isolated drafts, plus app-private JPEG/PNG/WebP photo validation & storage.
  - Full 5-tab Reporter shell: Dashboard, My Complaints (combined AND filtering), Submit/Edit Complaint, My Drafts (failure-safe submission), Notifications, Complaint Details, and Account/Logout.
  - Unit tests covering photo validation, complaint validation, draft/category repositories, and Reporter ViewModels.

- [x] **Milestone 3: Admin Feature — Maintenance Workflow & User Management**
  - Full 5-tab Admin shell: Dashboard (KPI metrics, user counts, quick actions, recent complaints), Complaint Management, User Management, Notifications, and Admin Account/Logout.
  - Full remote Complaint CRUDS (`POST`, `GET` with combined AND keyword/status/category filters, `PATCH`, confirmed hard `DELETE`), including Admin-created complaints without requiring a Reporter.
  - Technician assignment & reassignment, completion report inspection with authenticated photos, Approve & Mark Completed, Request Rework (mandatory remark), Close Complaint (mandatory remark), and terminal status immutability.
  - Scoped Admin User Management (`REPORTER` and `TECHNICIAN` only: create, edit, role switch, disable/activate, soft delete) blocking Admin creation or role escalation.
  - Unit tests covering `AdminValidator`, `UserRepositoryImpl`, admin `ComplaintRepositoryImpl` flows, and all Admin ViewModels.

- [ ] **Milestone 4: Technician Feature, Offline Sync, Testing & Release Hardening**
  - Technician 4-tab shell, assigned task inspection, and completion report submission.
  - Connectivity monitoring, offline draft batch sync, release R8 hardening, and full verification suite.
