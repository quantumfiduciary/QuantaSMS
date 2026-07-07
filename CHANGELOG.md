# Changelog
All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]
### Added
- More gesture shortcuts: swipe down on the inbox to compose, double-tap to scroll to top, and a
  configurable shake action (new conversation, search, or scroll to top).

### Changed
- Output APKs are now named `QuantaSMS-<version>.apk` (no "core"/"debug" in the filename).
- Rewrote the launcher icon so the quantum mark is centered in the adaptive icon safe zone.

### Fixed
- Debug builds no longer show "Messages_debug" as the app name; the launcher label is now "QuantaSMS".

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

### Removed
- Removed upstream Fossify release plumbing, store metadata, and the "fake app" warning.

[Unreleased]: https://github.com/quantumfiduciary/QuantaSMS/compare/2.0.0...HEAD
[2.0.0]: https://github.com/quantumfiduciary/QuantaSMS/releases/tag/2.0.0
