---
name: android-mobile-layout
description: Enforce mobile UI/UX layout standards, Jetpack Compose ergonomic design, thumb-zone placement, edge-to-edge rendering, and dead-end elimination.
---

# Android Mobile Layout & UI Design Skill

Follow this runbook when building or styling mobile screens, components, and layout hierarchies in Jetpack Compose.

## 1. Layout & UX Principles
- One Screen, One Purpose: Each screen focuses on one key task. Use `ModalBottomSheet` for secondary selections to preserve context.
- Unidirectional Section Flow: Sections must flow either vertically (`LazyColumn`) or horizontally (`LazyRow`), never multi-column desktop grids.
- Flat Containment: Never nest cards inside cards. Group items using padding, tonal elevation, or subtle backgrounds.
- Navigation & Touch Targets: Bottom navigation bars should have 3 to 4 destinations (max 5). Interactive touch targets must be at least 48dp × 48dp, decoupled from sleek Material 3 visual heights via `Modifier.minimumInteractiveComponentSize()` (using `BodyTokens.kt`: Primary CTA `44.dp` / `14.dp` radius, Floating CTA `42.dp` with `6.dp` chrome gap, Secondary tonal `38.dp` borderless, Chips `32.dp` pill, Segmented `42.dp` outer / `36.dp` inner, Header icons `36.dp`, Nav icon-only pill `56.dp × 28.dp` with `11.sp` label underneath).
- Soft Containment & Vector Icons: Use subtle `#DDE5E1` light hairline borders (`OutlineVariantLight`) on cards, keep tonal buttons borderless, and use Material Rounded vector icons (`18.dp` in buttons, `22.dp` in bottom nav) rather than OS emojis.
- Thumb Zone & Sticky Actions: Place primary action buttons at the bottom. Use sticky bottom bars (`navigationBarsPadding()`) for key actions like checkout or confirm.
- Edge-to-Edge & Insets: Always draw behind system bars and apply `WindowInsets.safeDrawing`, `statusBarsPadding()`, or `navigationBarsPadding()` to content.
- Eliminate Dead Ends: Pre-select smart defaults (paved path). Empty states must provide an illustration, message, and a recovery action/button.

## 2. Verification Checklist
- [ ] No double-nested cards; tonal buttons remain borderless.
- [ ] Minimum 48dp × 48dp hit-box (`minimumInteractiveComponentSize()`) with sleek Material 3 visual heights (`BodyTokens`).
- [ ] Active bottom nav pill highlights the `56.dp × 28.dp` icon container only, not the label.
- [ ] Proper handling of status bar and navigation bar insets.
- [ ] Primary CTAs positioned in the reachable thumb zone.
- [ ] Empty and error states include a recovery action.
