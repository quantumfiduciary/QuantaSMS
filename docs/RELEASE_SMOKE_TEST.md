# Release smoke test checklist

Complete this checklist on a **physical Android device** before tagging a GitHub release.

## Install
- [ ] Fresh install (or uninstall previous build first)
- [ ] App opens to inbox without crash
- [ ] APK is signed with the shared QuantaSMS release key, not a one-off debug key
- [ ] In-app update from the previous stably signed build is not blocked for a signature mismatch

## SMS core
- [ ] Send an SMS to a contact
- [ ] Receive an SMS (or verify inbox loads)

## Quanta Nearby
- [ ] Open Nearby tab — screen loads
- [ ] Toggle Nearby ON in settings — no crash, freeze, or reload loop
- [ ] Device is discoverable on LAN (another device or companion can see it)
- [ ] Force-stop app → reopen — app stays usable (Nearby may auto-disable with a message, but must not crash-loop)
- [ ] If Nearby fails: startup log visible in Nearby settings

## Voice / read aloud / copy
- [ ] Long-press a text message → menu shows Copy, Select text, Read this message, and Select
- [ ] Copy from that menu, then paste into compose
- [ ] Select text, highlight a range, and copy
- [ ] Read this message from that menu speaks the bubble
- [ ] Voice → Long-press message to read aloud ON → hold speaks immediately
- [ ] Long-press read-aloud toolbar button → menu appears

## Themes / Appearance
- [ ] Settings → Appearance → switch to **Quantum Daylight** — inbox list text is readable
- [ ] Settings, About QuantaSMS, and Help cards are light (not stuck dark) with readable text
- [ ] Open a chat — compose footer and input pill are visible; Camera action is present
- [ ] My Notes — compose footer visible; note bubbles readable
- [ ] Switch to **Quantum Void** (or another dark preset) — cards/text remain readable
- [ ] Theme picker shows previews and a selected radio state

## Updates (optional, needs network)
- [ ] About → Check for updates responds (up to date or offers download)

## Sign-off
- [ ] Tester name / date: _______________
- [ ] Device + Android version: _______________
- [ ] APK built from commit: _______________

When using GitHub Actions **workflow_dispatch**, set `smoke_test_confirmed` to `true` only after the checklist passes.
