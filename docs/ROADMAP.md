# CampusFix — Development Roadmap

This document tracks the development milestones for the CampusFix Android Application.

## Milestone Overview

- [ ] **Milestone 1: Project Setup, Specifications, Database Schema, Theme & Authentication Foundation**
  - Repository initialization, Gradle wrapper, and Version Catalog setup.
  - SRS specifications, architecture diagrams, ERD, wireframes, and sequence diagrams.
  - Backend database SQL migrations and seed scripts.
  - Material 3 theme, core navigation baseline, and Keystore-encrypted JWT authentication with RBAC routing.

- [ ] **Milestone 2: Reporter Feature — Facility Complaint Management**
  - Complaint domain models, direct SQLite local cache & per-user draft storage, and app-private photo handling.
  - Reporter 5-tab shell: Dashboard, My Complaints, Submit Complaint, My Drafts, Notifications, and Account.

- [ ] **Milestone 3: Admin Feature — Maintenance Workflow & User Management**
  - Admin 5-tab shell, full Complaint CRUD, Technician assignment/reassignment, completion report review, and scoped user management.

- [ ] **Milestone 4: Technician Feature, Offline Sync, Testing & Release Hardening**
  - Technician 4-tab shell, assigned task inspection, and completion report submission.
  - Connectivity monitoring, offline draft batch sync, release R8 hardening, and full verification suite.
