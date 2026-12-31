# Changelog
All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [2.0.12] - 2026-12-31

### Added
- Tapping a chat title opens conversation details with every member. An unsaved member number can be added to contacts from that list.

### Fixed
- Search looks through SMS and MMS message text, including older messages and threads that have not been opened yet.
- Opening QuantaSMS from the launcher returns to the message list instead of restoring Settings.

## [2.0.11] - 2026-12-31

### Added
- Search matches address-book contacts, conversation names and phone numbers, and message text.
- Tapping a received message avatar opens the saved contact, or the add-contact screen for an unsaved sender number, including in group threads.

## [2.0.10] - 2026-12-31

### Fixed
- Distributed APKs are now signed with one stable QuantaSMS key, so in-app updates are no longer blocked by a signature mismatch between the website build and GitHub Releases.
- Phones that already installed an older debug-signed build must uninstall once, then install 2.0.10. Later updates can install normally.

## [2.0.9] - 2026-12-31

### Fixed
- Long-press on a text message shows Copy, Select text, Read this message, and Select, so copy/paste is available again. Hold-to-read immediately remains optional in Voice settings (off by default).

## [2.0.8] - 2026-10-21

### Security
- Disable Android Auto Backup / device-transfer of app data (`allowBackup=false` + extraction rules) so SMS prefs and local secrets are not copied off-device by backup.
- Mark Recycle Bin and Archived activities as non-exported (no other apps can launch them).
- In-app updates verify the downloaded APK is signed with the same certificate as the installed app before offering install.
- SMS API gateway: refuse empty/short passwords (min 12), bind to `127.0.0.1` by default, optional LAN bind, constant-time credential compare, and request size limits.
- Added `SECURITY.md` with threat model and vulnerability reporting guidance.

## [2.0.7] - 2026-10-20

### Fixed
- **MMS / image send (error code 5):** multi-attachment sends are paced so the system send queue is less likely to hit `RESULT_ERROR_LIMIT_EXCEEDED`; clearer toasts explain limit, radio, and generic MMS failures.
- **Retry failed MMS:** tapping “Not sent” restores attachments as well as text before resend.
- **Group / conversation list preview:** latest MMS is no longer ignored because SMS dates (ms) were compared to MMS dates (seconds); image-only MMS shows an “Attachment” snippet instead of blanking the inbox row.
- Conversation snippet overrides no longer wipe a good preview with an empty MMS body.
- After send, conversation date/snippet is refreshed so group threads show the newest message in the inbox.

### Changed
- Send-status errors map to readable messages instead of only a raw numeric code.

## [2.0.6] - 2026-07-25

### Added
- Richer **theme picker** in Appearance: live color previews, descriptions, and radio selection.
- **Camera** action on the chat compose toolbar (quick capture beside attach).
- Shared **compose-field theming** for chat, My Notes, and Nearby threads so input chrome tracks the active preset.

### Fixed
- **Quantum Daylight / light presets:** conversation-list text no longer stays white-on-white (Material You system-theme override was ignoring Quanta token colors).
- **Settings, About, Companion, Nearby, and related screens:** bento cards and rows no longer stay stuck on a fixed dark fill under light themes.
- **My Notes / chat footers:** compose bars and input pills remain visible on light backgrounds instead of blending into white.
- **Personal Notes and Nearby bubbles:** text, icons, and waveforms use bubble contrast colors for every preset (including Relic, Pulse, and Terminal).
- Section labels and settings/help accent icons now follow the selected theme primary color.
- Main **More** bottom sheet text and icons themed for light and dark presets.
- Recycle Bin empty-state text contrast; My Notes inbox avatar tint on light themes.

### Changed
- Compact bottom-nav and compose toolbar icons (debug overlay sizing).
- Wider chat bubbles with improved line spacing for long messages (debug overlay).
- Theme surfaces are retinted globally on resume so new screens inherit correct card/text contrast automatically.

## [2.0.5] - 2026-07-11

### Added
- **Personal Notes** on the bottom navigation bar (opens My Notes).
- **eSIM-aware SIM labels** in the compose SIM picker and message details dialog.
- Curated **screenshots** for the README and Play Store metadata (`docs/screenshots/`).

### Fixed
- Bottom navigation **Notes** item now opens Personal Notes reliably (first-tap selection bug).
- **Settings** bottom-nav item no longer hidden behind the compose FAB.
- **New conversation** UX: message-first compose screen, cleaner recipient bar, optional recipient until send, no overlapping checkmarks.
- **Launcher icon** safe-zone tuning for Samsung One UI adaptive icon masks.

### Changed
- Compose **+ FAB** opens a blank message screen directly; add recipients via the toolbar.
- Bottom navigation: **Notes · Search · Nearby · Settings** (compose via FAB).
- Logo asset pipeline uses `graphics/QuantaSMS-transparent-small-Logo.png` and `graphics/new-Messages-Icon-02.png`.

## [2.0.4] - 2026-07-11

### Added
- Audit log viewer (Privacy → View audit log) with share and clear.
- Nearby health status on the Nearby screen with restart and disable-reason hints.
- Nearby startup and crash diagnostic logs in Nearby settings.
- Read-aloud toolbar menu (long-press): last message, full thread, current scope, voice settings.
- TTS speech pitch control in Voice settings.
- In-app update checker with download progress (GitHub Releases).
- Gateway webhook POST on successful `/message` send (when URL is configured).
- Clipboard auto-clear option in Integration settings.
- Bento-style sub-settings screens and Help & Features layout.
- Release smoke-test checklist and manual confirmation gate for workflow_dispatch releases.

### Fixed
- **Quanta Nearby stability (device-verified):** CIO engine no longer attempts HTTPS (unsupported on
  Android), preventing async startup crashes.
- Fixed UI freeze/ANR when enabling Nearby caused by blocking `start(wait = true)` on the server
  thread while the UI polled startup health.
- Fixed X25519 identity key generation on Android by replacing the system stub Bouncy Castle
  provider with the bundled provider; identity keys are preloaded during startup.
- Hardened Nearby discovery announce loop so crypto/network errors cannot crash the process.
- Nearby auto-resumes on app launch when previously enabled (unless a crash-loop watchdog is active).
- Gradle APK packaging no longer overwrites a valid release APK with a truncated incremental build.
- Crash guard gracefully handles port conflicts, CIO HTTPS errors, and crypto provider failures.

### Changed
- Nearby LAN protocol defaults to HTTP with app-layer E2E encryption (CIO-compatible).
- Nearby debug bisect flags only apply in debug builds.

## [2.0.3] - 2026-07-07
### Fixed
- Quanta Nearby crash-on-launch (real root cause): switched the on-device HTTP/HTTPS server from the
  Netty engine to Ktor's CIO engine. Netty reaches into JVM internals that aren't available on
  Android and was crashing natively, which the in-app crash handler could not intercept.
- Added a persistent Nearby start watchdog that survives native crashes: if a previous start never
  finished, Nearby is disabled on the next launch so the app can never get stuck in a crash loop.

## [2.0.2] - 2026-07-07
### Fixed
- Quanta Nearby foreground service now always fulfils the `startForeground()` contract, fixing an
  uncatchable crash (`RemoteServiceException`) that killed the app when turning Nearby on.
- Added a crash guard that records the last crash and automatically disables Nearby if it is the
  cause, so the app can no longer get stuck in a crash-on-open loop.
- Redrew the launcher icon so the quantum "Q" is centered and no longer cropped by the icon mask.

## [2.0.1] - 2026-07-07
### Fixed
- Quanta Nearby no longer crashes when opening the screen: hardened the local database (recovery
  after corrupt or mismatched SQLCipher state), synchronized Nearby startup, and removed a redundant
  service restart on every screen open.

## [2.0.0] - 2026-07-07
First QuantaSMS release, an independent fork of Fossify Messages 1.8.0. Created as a privacy-first
alternative after Samsung Messages was discontinued on 2026-07-06 and users were pushed toward
cloud-based Google Messages.

### Added
- Quanta AI (optional): connect an OpenAI-compatible API or a local llama.cpp / Ollama server to
  suggest replies, rewrite drafts (with tone options), and summarize threads. Messages are only sent
  to AI when you explicitly trigger an AI action.
- AI action button on the conversation compose bar plus an in-app usage hint.
- Quantum light and dark themes with a system auto option.
- Bento-style settings layout with section icons.
- Voice compose and gesture shortcuts.

### Changed
- Rebranded to QuantaSMS with a new app name, icon, and identity.
- Refreshed the About screen with sponsor and source-code links.
- Fixed the top search bar styling so it matches the toolbar.
