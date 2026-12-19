# Compose Kotlin UI/UX Rebuild Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Rebuild the AirFTP Android user interface in Jetpack Compose while keeping the existing Rust native bridge, Shizuku services, and file transfer logic unchanged.

**Architecture:** Keep `MainActivity` as the owner of all Android services, file I/O, and JNI calls. Replace the OpenGL/egui rendering surface with a Compose tree that observes a single `UiState` snapshot and sends user actions back through the existing `acts` string protocol. Migrate one screen at a time behind a feature flag so the old egui UI remains available until all screens pass.

**Tech Stack:** Kotlin, Jetpack Compose, Material 3, Compose Navigation, Hilt optional, existing Rust JNI bridge, existing Shizuku API.

**Spec:** `README.md`, `rust/airftp-native/src/ui.rs`

## Global Constraints

- Minimum SDK remains 30; target SDK remains 35.
- Do not change Rust JNI signatures, Kotlin service bindings, or transfer protocol.
- Preserve Indonesian/English text keys from `rust/airftp-core/src/i18n_table.rs`.
- Keep all destructive actions behind confirmation dialogs.
- Keep touch targets at least 48 dp.
- Support both light and dark themes.
- Do not remove the egui renderer until Compose screens pass manual parity tests.

## Review Focus

- File list with thousands of entries must not block the main thread.
- Long-press menus must close on outside tap and back press.
- Preview swipe must not trigger when zoomed in.
- Bottom navigation must stay visible during file selection.
- Transfer progress must not corrupt layout width.

---

## File Structure

- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/UiState.kt`
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/UiAction.kt`
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/theme/AirFtpTheme.kt`
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/nav/AirFtpNav.kt`
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/screens/LocalScreen.kt`
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/screens/WifiScreen.kt`
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/screens/FtpScreen.kt`
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/screens/SettingsScreen.kt`
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/components/BottomNav.kt`
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/components/HeaderBar.kt`
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/components/ContextSheet.kt`
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/components/PreviewPager.kt`
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/screens/ApkBackupScreen.kt`
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/screens/FileBrowserScreen.kt`
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/components/QrCard.kt`
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/components/AppDialogs.kt`
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/components/SnackbarHost.kt`
- Modify: `app/build.gradle.kts`
- Modify: `app/src/main/kotlin/com/udyneos/airftp/MainActivity.kt`

## UX Plan

### 1. Navigation

Use a single-activity Compose host with four bottom tabs:

1. Lokal
2. Wi-Fi
3. FTP
4. Pengaturan

Keep the bottom navigation visible on all main tabs. Hide it only for full-screen preview and APK backup.

### 2. Lokal Screen

Top bar:

- Back button when not at root.
- Title: folder name or selected count.
- Menu button (`...`) opens a modal bottom sheet.

Body:

- Horizontal chip row for file manager tabs.
- Search field.
- Quick access cards: Download, DCIM, Pictures, Data, OBB, Bookmarks.
- File list or grid.
- Selection action bar above bottom nav when items are selected.

Interactions:

- Tap item: open file or enter folder.
- Long press item: open context sheet with Copy, Cut, Delete, Rename, Share, Install, Archive, Properties, Send.
- Long press empty area: open background context sheet with New Folder, Select All, Refresh, Sort, Bookmark, Backup APK.
- Swipe selection only in list mode, not grid mode.

### 3. Wi-Fi Screen

Cards:

- Permission status card.
- Receive switch card with IP, port, PIN, QR button.
- Active devices list.
- Selected target detail card.
- File/folder picker button.
- Send queue with progress and cancel button.
- Receive progress with cancel button.

States:

- Idle
- Receiving
- Sending
- Busy
- Error

### 4. FTP Screen

Two-pane layout:

- Left pane and right pane cards.
- Pane selector chips.
- Shortcut list.
- Transfer direction buttons: Left >> Right, Left << Right.
- Multi-select checkboxes.

### 5. Settings Screen

Grouped cards:

- Theme
- Language
- Shizuku status and connect button
- File manager options
- Transfer options
- About and changelog
- Update check

### 6. Preview

Full-screen pager:

- Image with pinch zoom and pan.
- Swipe left/right only when zoom scale is 1.0.
- Previous/next buttons.
- Close button.
- Long press menu: share, delete, rename, set wallpaper if applicable.

### 8. APK Backup Screen

Full-screen replacement for the file manager:

- Back button to return to file manager.
- Format selector: XAPK or APK + split folder.
- OBB and DATA checkboxes, only for XAPK.
- Destination path display.
- Search, show system apps, select all, refresh controls.
- App list with checkbox, label, package, version, size.
- Backup button with selected count and size.
- Busy state with progress, current app, and cancel button.

### 9. File Browser / Picker Screen

Reusable full-screen picker used for send files, receive folder, and XAPK destination:

- Purpose-based title.
- Current path display.
- Up, new folder, close buttons.
- Shortcut buttons: Internal, Download, Data, OBB.
- File/folder list with selection checkboxes in send mode.
- Folder open on tap.
- Add selected items button in send mode.
- Choose current folder button in folder mode.
- Empty and unreadable folder states.

### 10. QR Display

Shown inside the Wi-Fi screen when receiving is active:

- Toggle button: show/hide QR.
- QR image sized to available width, max 240 dp.
- Helper text for scanning.
- No separate screen.

### 11. Dialogs and Feedback

Compose dialogs and snackbars for all Kotlin-side prompts:

- Text input dialog: new folder, rename, manual IP, search filter.
- Confirm dialog: delete, disconnect, cancel transfer, exit app.
- Properties dialog: file or selected items summary.
- Update dialog: version, size, notes, progress, cancel.
- Toast/snackbar for success and error messages.
- Shizuku legacy fallback button when bind fails.

### 12. Header Menu

Modal bottom sheet for file manager header:

- Switch list/grid view.
- New tab, close tab.
- New folder.
- Select all / clear selection.
- Refresh.
- Bookmark current folder.
- Backup APK entry point.
- Sort by name, size, date, type.

### 7. Theme

Use Material 3 with a custom color scheme:

- Light: white surfaces, soft gray cards, blue accent.
- Dark: near-black surfaces, dark gray cards, blue accent.
- Rounded corners 16-24 dp.
- Floating bottom bar with blur on Android 12+.

## Migration Plan

### Task 1: Add Compose Dependencies and Theme (selesai)

**Files:**
- Modify: `app/build.gradle.kts`
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/theme/AirFtpTheme.kt`

- [ ] Add Compose BOM, Material 3, Navigation Compose, and Activity Compose dependencies.
- [ ] Add `buildFeatures { compose = true }`.
- [ ] Create light and dark color schemes.
- [ ] Verify: `gradle :app:compileKotlin` passes.

### Task 2: Create UiState and UiAction (selesai)

**Files:**
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/UiState.kt`
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/UiAction.kt`

- [ ] Define immutable state data classes for tabs, file list, selection, transfer progress, menus.
- [ ] Define sealed action classes mirroring existing `acts` strings.
- [ ] Add mapping from `UiAction` to existing action strings.
- [ ] Verify: unit tests for mapping pass.

### Task 3: Compose Host and Bottom Navigation (selesai)

**Files:**
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/nav/AirFtpNav.kt`
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/components/BottomNav.kt`
- Modify: `MainActivity.kt`

- [ ] Add Compose `setContent` behind `USE_COMPOSE_UI` flag.
- [ ] Render bottom navigation with four tabs.
- [ ] Keep egui path as fallback.
- [ ] Verify: app launches and switches tabs.

### Task 4: Lokal Screen (selesai)

**Files:**
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/screens/LocalScreen.kt`
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/components/HeaderBar.kt`
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/components/ContextSheet.kt`

- [ ] Render file list/grid from `UiState`.
- [ ] Implement selection action bar.
- [ ] Implement context sheet for item and empty area.
- [ ] Verify: browse, select, copy, paste, delete work.

### Task 5: Wi-Fi Screen (selesai)

**Files:**
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/screens/WifiScreen.kt`

- [ ] Render permission, receive, devices, send queue, progress.
- [ ] Wire receive switch and cancel buttons.
- [ ] Verify: receive toggle, QR, send, cancel work.

### Task 6: FTP Screen (selesai)

**Files:**
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/screens/FtpScreen.kt`

- [ ] Render two panes.
- [ ] Wire pane switching and transfer buttons.
- [ ] Verify: copy between panes works.

### Task 7: Settings Screen (selesai)

**Files:**
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/screens/SettingsScreen.kt`

- [ ] Render grouped settings.
- [ ] Wire theme, language, Shizuku, update check.
- [ ] Verify: settings persist and apply.

### Task 8: Preview Screen (selesai)

**Files:**
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/components/PreviewPager.kt`

- [ ] Render pager with zoom and pan.
- [ ] Disable swipe when zoomed.
- [ ] Wire previous/next/close.
- [ ] Verify: preview renders and swipes correctly.

### Task 9: Remove egui Fallback (selesai)

**Files:**
- Modify: `MainActivity.kt`
- Modify: `app/build.gradle.kts`

- [x] Remove OpenGL surface and egui dependency after parity tests.
- [x] Remove `USE_COMPOSE_UI` flag.
- [x] Verify: full release build passes.

### Task 10: APK Backup Screen (selesai)

**Files:**
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/screens/ApkBackupScreen.kt`

- [ ] Render format selector, checkboxes, destination, app list, and progress.
- [ ] Wire backup and cancel actions.
- [ ] Verify: backup one app to XAPK works.

### Task 11: File Browser / Picker Screen (selesai)

**Files:**
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/screens/FileBrowserScreen.kt`

- [ ] Render purpose-based title, path, shortcuts, and list.
- [ ] Wire folder open, selection, add items, and choose folder.
- [ ] Verify: send file flow and receive folder flow work.

### Task 12: Dialogs and Feedback (selesai)

**Files:**
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/components/AppDialogs.kt`
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/components/SnackbarHost.kt`

- [ ] Implement text input, confirm, properties, and update dialogs.
- [ ] Implement snackbar host for errors and success.
- [ ] Verify: new folder, rename, delete, update flows work.

### Task 13: Header Menu and Context Menus (selesai)

**Files:**
- Modify: `app/src/main/kotlin/com/udyneos/airftp/ui/components/HeaderBar.kt`
- Modify: `app/src/main/kotlin/com/udyneos/airftp/ui/components/ContextSheet.kt`

- [ ] Implement header menu bottom sheet.
- [ ] Implement item long-press context sheet.
- [ ] Implement blank-area long-press context sheet.
- [ ] Verify: menus close on outside tap and back press.

## Definition of Done

- All four tabs work in Compose.
- APK backup screen works.
- File browser/picker works for send and receive flows.
- Dialogs and snackbars work.
- Header and context menus work.
- File operations match egui behavior.
- Wi-Fi transfer and cancel work.
- Preview swipe/zoom work.
- APK builds in release mode.
- No Rust JNI changes.
