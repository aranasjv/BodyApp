---
name: android-app-architecture
description: Guide agents to scaffold, structure, and verify modern Android features using Clean Architecture, Single-Activity pattern, Jetpack Compose, and Unidirectional Data Flow (UDF).
---

# Android App Architecture Skill

Follow this runbook whenever scaffolding a new Android feature, module, or core application layer.

## 1. Architectural Foundation & Core Principles
- Single-Activity Container: Single `ComponentActivity` hosting Compose navigation destinations.
- Separation of Concerns: No business logic inside framework classes (`Activity`, `Fragment`, `Context`).
- Layered Clean Architecture: UI Layer (Compose + ViewModel) -> Optional Domain Layer (Use Cases) -> Data Layer (Repositories + Data Sources).
- Unidirectional Data Flow (UDF): Immutable state flows down to Composables; events bubble up to the ViewModel.
- Dependency Injection: Hilt for ViewModels (`@HiltViewModel`), Use Cases, and Repositories (`@Singleton`).

## 2. Scaffolding Sequence
For any new feature `[Name]`:
1. `ui/[Name]Contract.kt`: Sealed interfaces for `[Name]UiState` (`Loading`, `Success`, `Error`) and `[Name]UiEvent`.
2. `ui/[Name]ViewModel.kt`: `@HiltViewModel` exposing `StateFlow<[Name]UiState>` and handling `onEvent(event: [Name]UiEvent)`.
3. `ui/[Name]Screen.kt`:
   - `[Name]Route`: Entry composable injecting ViewModel and passing state to `[Name]Screen`.
   - `@VisibleForTesting [Name]Screen`: Pure, decoupled Composable taking state model and event lambda.
4. `ui/[Name]Preview.kt`: Compose previews for Loading, Content, and Error states.

## 3. Verification Checklist
- [ ] No Android framework classes (`Context`, `Activity`) in ViewModel or Domain layers.
- [ ] UI state is immutable and handled via `StateFlow`.
- [ ] Dual-composable pattern implemented on all screens.
- [ ] Repository acts as the single source of truth.
