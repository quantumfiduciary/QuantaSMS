# Release smoke test checklist

Complete this checklist on a **physical Android device** before tagging a GitHub release.

## Install
- [ ] Fresh install (or uninstall previous build first)
- [ ] App opens to inbox without crash

## SMS core
- [ ] Send an SMS to a contact
- [ ] Receive an SMS (or verify inbox loads)

## Quanta Nearby
- [ ] Open Nearby tab — screen loads
- [ ] Toggle Nearby ON in settings — no crash, freeze, or reload loop
- [ ] Device is discoverable on LAN (another device or companion can see it)
- [ ] Force-stop app → reopen — app stays usable (Nearby may auto-disable with a message, but must not crash-loop)
- [ ] If Nearby fails: startup log visible in Nearby settings

## Voice / read aloud
- [ ] Long-press a message → Read this message works
- [ ] Long-press read-aloud toolbar button → menu appears

## Updates (optional, needs network)
- [ ] About → Check for updates responds (up to date or offers download)

## Sign-off
- [ ] Tester name / date: _______________
- [ ] Device + Android version: _______________
- [ ] APK built from commit: _______________

When using GitHub Actions **workflow_dispatch**, set `smoke_test_confirmed` to `true` only after the checklist passes.
