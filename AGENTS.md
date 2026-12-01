# AGENTS.md — Android Project Context & Coding Guidelines

This document provides system instructions, architectural boundaries, and coding conventions for AI agents operating on this repository. Read this file before creating or modifying code.

---

## 1. Project Overview & Architecture

This repository is a modern Android application built using Kotlin, Jetpack Compose, and Clean Architecture principles.

### Core Architectural Layers
- **UI Layer (`ui/`)**: 
  - Hosts screen composables, preview providers, and `ViewModel` state holders.
  - Follows Unidirectional Data Flow (UDF): UI state flows downward from the state holder as immutable models, while user interactions bubble upward as events.
  - State holders must never hold references to Android framework UI classes (`Activity`, `Fragment`, `Context`).
- **Domain Layer (`domain/` — Optional)**:
  - Contains reusable business logic encapsulated inside single-responsibility Use Cases/Interactors (`operator fun invoke()`).
- **Data Layer (`data/`)**:
  - Implements the Single Source of Truth (SSOT) pattern via Repositories.
  - Orchestrates local data sources (Room database, DataStore) and remote data sources (network APIs).

### Application Container
- Uses a Single-Activity architecture where a single `ComponentActivity` serves as the container for Compose navigation destinations.

---

## 2. Directory & Module Structure

When scaffolding new features, organize modules and packages according to this layout:

app/
├── core/
│   ├── designsystem/          # Themes, typography, shared UI components
│   └── network/               # API clients, interceptors
feature-[name]/
├── src/main/java/com/app/feature/
│   ├── data/
│   │   ├── datasource/
│   │   └── [Name]RepositoryImpl.kt
│   ├── domain/                # Optional Use Cases
│   │   └── Get[Name]UseCase.kt
│   └── ui/
│       ├── [Name]Contract.kt  # Sealed interfaces: UiState & UiEvent
│       ├── [Name]ViewModel.kt # @HiltViewModel with StateFlow
│       ├── [Name]Screen.kt    # Dual-composable (Route + Stateless Screen)
│       └── [Name]Preview.kt   # Component previews (Loading, Success, Error)
└── src/test/java/com/app/feature/
    ├── ui/[Name]ViewModelTest.kt
    └── data/[Name]RepositoryTest.kt

---

## 3. Mandatory Coding Conventions & Patterns

### 3.1 Jetpack Compose Standards
- **Dual-Composable Pattern**: Every screen file must define two composables:
  1. `[Name]Route`: Entry composable responsible for dependency injection (`hiltViewModel()`) and navigation routing.
  2. `[Name]Screen`: Internal composable marked `@VisibleForTesting` accepting only raw immutable `UiState`, an event lambda `(UiEvent) -> Unit`, and a `Modifier`.
- **System Insets & Edge-to-Edge**: Always design screens edge-to-edge. Handle status bars and navigation bars explicitly using `WindowInsets.safeDrawing`, `statusBarsPadding()`, or `navigationBarsPadding()`.
- **Touch Target Sizing**: Maintain minimum touch targets of 48dp × 48dp for all interactive elements and buttons.

### 3.2 State Management & ViewModels
- State holders must be annotated with `@HiltViewModel` and receive dependencies via constructor injection.
- Expose state as an immutable `StateFlow<UiState>` using private backing properties (`private val _uiState = MutableStateFlow(...)`).
- UI states must be represented using `@Immutable` data classes or sealed interfaces with explicit variants for `Loading`, `Success`, and `Error`.
- Check feature flags and configuration toggles once at ViewModel initialization, storing them in a property rather than re-evaluating inside recompositions.

### 3.3 Mobile UI Layout & UX Rules
- **One Screen, One Purpose**: Keep each screen focused on a single responsibility; use `ModalBottomSheet` for contextual workflows without navigating away.
- **Flat Containment**: Avoid double-nested cards (`Card` inside `Card`); use subtle backgrounds, tonal elevation, or whitespace to separate content.
- **Thumb Zone Ergonomics**: Place primary action buttons and checkout bars in the lower screen thumb zone. For multi-step tasks, stick primary actions above navigation insets.
- **Eliminate Dead Ends**: Always provide recovery actions, illustrations, or sensible defaults on empty states or zero-result search screens.

---

## 4. Specialized Agent Skills

Detailed step-by-step playbooks for specific tasks are located in `.agents/skills/`. You must invoke the relevant skill when executing matching tasks:

| Task Type | Skill Runbook | File Path |
| :--- | :--- | :--- |
| **Feature Scaffolding & Architecture** | `android-app-architecture` | `.agents/skills/android-app-architecture.md` |
| **Screen Layouts, Compose UI & Ergonomics** | `android-mobile-layout` | `.agents/skills/android-mobile-layout.md` |

---

## 5. Verification & Testing Strategy

Before presenting code, verify that:
1. **Unit Tests**: ViewModels and Repositories are accompanied by unit tests using MockK and Turbine for Flow assertions.
2. **Main-Safety**: Long-running background or disk operations execute on appropriate background dispatchers (`Dispatchers.IO` / `Dispatchers.Default`).
3. **Detekt & Linter Compliance**: Code strictly adheres to project formatting rules.
