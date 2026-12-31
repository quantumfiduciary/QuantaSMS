# Security Policy

QuantaSMS is a local-first SMS/MMS client. Core messaging stays on the device and on the carrier network. Optional features (AI, Nearby, Companion, developer gateway, in-app updates) can use the network when the user enables them.

## Supported versions

| Version | Supported |
| --- | --- |
| 2.0.x | Yes |
| &lt; 2.0 | No |

## What we protect against

- Accidental cloud backup / device-transfer of app prefs and local databases
- Installing a tampered update APK that is not signed with the same key as the installed app
- Enabling the SMS API gateway with an empty password or exposing it on the LAN by default
- Optional features running while **Local-only mode** is on (updates, cloud AI TTS, gateway)

## What we do *not* claim

- SMS/MMS over the carrier is **not** end-to-end encrypted by the phone network. Optional Quanta E2E only applies between QuantaSMS users who exchange keys.
- Sideloaded APKs are only as trustworthy as the download source and signing key. Prefer official [GitHub Releases](https://github.com/quantumfiduciary/QuantaSMS/releases) or [quantasms.pages.dev](https://quantasms.pages.dev).
- The developer HTTP gateway uses Basic auth over HTTP on the local network when LAN access is enabled — treat it like an open SMS send button on your Wi‑Fi.

## Reporting a vulnerability

Please **do not** open a public GitHub issue for exploitable bugs that could expose messages or allow remote SMS send.

Report via a [GitHub private security advisory](https://github.com/quantumfiduciary/QuantaSMS/security/advisories/new) on the QuantaSMS repository (preferred), or contact the maintainers through [GitHub Sponsors](https://github.com/sponsors/quantumfiduciary).

Include:

- Affected version / build
- Steps to reproduce
- Impact (e.g. message read, SMS send, LAN pivot)
- Whether you have a suggested fix

We aim to acknowledge within a few business days and ship a fix in a tagged release when confirmed.

## Hardening checklist for users

1. Keep **Local-only mode** on if you do not need AI, Companion, or the gateway.
2. Leave **App updates** on Notify (default); never install APKs from random sites.
3. Keep the **API gateway off** unless you need it; set a long unique password; leave **LAN access** off unless Home Assistant / scripts on another device must reach the phone.
4. Use **App lock** / biometrics and **Incognito** threads for sensitive chats.
5. Prefer Wi‑Fi you trust when using Nearby or Companion.
6. Official APKs from 2.0.10 onward share one signing key. If the phone still has an older debug-signed build, uninstall QuantaSMS once and install the current APK. Android cannot update across different signing keys. Export anything you need before uninstalling.
