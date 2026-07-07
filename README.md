# QuantaSMS

<p align="center">
  <img src="graphics/QuantaSMS%20-%20Logo.png" alt="QuantaSMS logo" width="280" />
</p>

<p align="center"><b>Quantum Messaging — private, local-first SMS/MMS for Android.</b></p>

<p align="center">
  <img src="https://shieldcn.dev/badge/version-2.0.0-blue.svg" alt="version" />
  <img src="https://shieldcn.dev/badge/platform-Android-3DDC84.svg?logo=android" alt="platform" />
  <img src="https://shieldcn.dev/badge/Kotlin-2.4.0-7F52FF.svg?logo=kotlin" alt="Kotlin" />
  <img src="https://shieldcn.dev/badge/min%20SDK-26-orange.svg?logo=android" alt="min SDK" />
  <img src="https://shieldcn.dev/badge/built%20with-Gradle-02303A.svg?logo=gradle" alt="Gradle" />
  <img src="https://shieldcn.dev/badge/license-GPLv3-green.svg?logo=gnu" alt="license" />
  <img src="https://shieldcn.dev/badge/privacy-first-8B5CF6.svg?variant=secondary" alt="privacy" />
</p>

---

## What is QuantaSMS?

**QuantaSMS** is a privacy-first, open-source SMS/MMS client for Android. It began as a fork of a
Fossify/Simple Mobile Tools–style messenger and has grown into its own app with a modern themed UI,
smarter group messaging, a powerful search, compose tooling, hardened privacy controls, **optional
on-device AI**, and an **optional local API gateway** — all without shipping your messages to the cloud.

Everything stays on your device by default. Networking is only used for the things SMS/MMS genuinely
require (carrier MMS), plus features you explicitly turn on (Nearby LAN sharing, the local API gateway,
or a self-hosted / OpenAI-compatible AI endpoint you configure yourself).

> **Package ID:** `org.quanta.sms` (debug builds install as `org.quanta.sms.debug`, so they can sit
> side-by-side with a release build).

---

## Why QuantaSMS?

On **July 6, 2026, Samsung shut down Samsung Messages** in the US and began pushing Galaxy owners to
switch to **Google Messages**, promising to migrate their message history over
([Droid Life](https://www.droid-life.com/2026/07/06/samsung-messages-discontinued-switch-google-messages/)).
For most people the "default" path now leads to Google Messages — a closed-source app tied to a Google
account, with cloud-routed RCS and Gemini-powered features
([9to5Google](https://9to5google.com/2026/06/27/new-google-messages-featur)).

That's a great experience for many users, but it isn't a *privacy-first* one. QuantaSMS exists as the
alternative for people who want a modern, well-designed messaging app **without** handing their
conversations to a cloud provider. Your messages stay on your device, there are no ads or trackers, and
every networked feature is opt-in and points at infrastructure **you** control.

---

## Highlights

- **Modern themed UI** — six theme presets plus a fully custom theme:
  - **Quantum Void** (deep dark / AMOLED), **Quantum Daylight** (clean light), **System** (auto
    light/dark), **Quantum Pulse** (neon), **Quantum Relic** (parchment), **Quantum Terminal** (green-on-black), and **Custom**.
- **Light *and* dark mode** — pick Daylight for light, or System to follow your phone automatically.
- **Bento-style Settings** — grouped rounded cards, section headers, and icons for fast navigation.
- **Group MMS by default** — sensible group replies out of the box, with a per-thread broadcast toggle.
- **Bottom navigation** — Inbox, Search, Compose, Archive, Settings.
- **Powerful search** — filter by unread, groups, attachments, and scheduled messages.
- **Compose tools** — schedule messages, templates, attachments, dual-SIM picker.
- **My Notes** — local text and voice notes with waveform playback.
- **Privacy & security** — screenshot blocking, incognito threads, an audit log, and a local-only mode.
- **Quanta Nearby** — LocalSend-compatible LAN messaging and file sharing (off by default).
- **Quanta AI (optional)** — connect a local server or any OpenAI-compatible API you control. All AI
  features are free and open source.
- **Developer API gateway (optional)** — a local HTTP server (off by default) for programmatic SMS.

---

## Screenshots

> Add screenshots to `fastlane/metadata/android/en-US/images/` and reference them here.

---

## Install

### Option A — download a prebuilt APK

1. Grab the latest `quantasms-*-core-debug.apk` from the
   [**Releases**](https://github.com/quantumfiduciary/QuantaSMS/releases) page.
2. On your phone, enable **Settings → Apps → Special access → Install unknown apps** for your browser/file manager.
3. Open the APK and tap **Install**.
4. Launch QuantaSMS and, when prompted, set it as your **default SMS app** (required by Android for any SMS client).

### Option B — build from source

**Prerequisites:** Android Studio (or the Android SDK + JDK 17), and an Android device/emulator on API 26+.

```bash
git clone https://github.com/quantumfiduciary/QuantaSMS.git
cd QuantaSMS

# Windows (PowerShell)
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
./gradlew.bat assembleCoreDebug

# macOS / Linux
./gradlew assembleCoreDebug
```

The APK is written to:

```
app/build/outputs/apk/core/debug/quantasms-2.0.0-core-debug.apk
```

Install it over USB with `adb install -r <path-to-apk>`.

---

## QuantaSMS vs. Google Messages

If Samsung (or your carrier) is nudging you toward Google Messages, here's how QuantaSMS compares. The
goal isn't feature parity with a cloud platform — it's giving you a private, local-first option.

| Capability | Google Messages | **QuantaSMS** |
| --- | :---: | :---: |
| Open source | ❌ Proprietary | ✅ GPL v3 |
| No ads / no tracking / no telemetry | ❌ Google analytics & services | ✅ None |
| Works without a Google account | ❌ | ✅ |
| Messages stored locally by default | ⚠️ Cloud-backed (RCS, backup) | ✅ On-device only |
| SMS + MMS | ✅ | ✅ |
| RCS chat (typing, read receipts, hi-res media) | ✅ via Google servers | ❌ SMS/MMS only |
| End-to-end encryption | ✅ RCS (Google-routed, incl. iOS 26.5+) | ✅ Optional SMS E2EE between QuantaSMS users |
| AI assist | ✅ Magic Compose / Gemini (cloud) | ✅ Quanta AI — **bring-your-own** local or OpenAI-compatible endpoint |
| Chat themes / customization | ✅ Chat themes | ✅ 6 theme presets + fully custom |
| Scheduled messages | ✅ | ✅ |
| Advanced search & filters | ⚠️ basic | ✅ unread / groups / attachments / scheduled |
| Local notes (text + voice) | ❌ | ✅ |
| Screenshot block / incognito / audit log | ❌ | ✅ |
| LAN file/message sharing | ❌ | ✅ Quanta Nearby (LocalSend-compatible) |
| Local API gateway for automation | ❌ | ✅ (opt-in) |

**Honest trade-off:** Google Messages has full **RCS** (delivered through Google's servers). QuantaSMS
is deliberately **SMS/MMS-only** and local-first — you trade cloud RCS features for keeping your
conversations off third-party servers.

### How QuantaSMS compares to other open-source clients

| Capability | Stock / carrier SMS | Fossify Messages | **QuantaSMS** |
| --- | :---: | :---: | :---: |
| Open source | ❌ | ✅ | ✅ |
| No ads / no tracking | ⚠️ varies | ✅ | ✅ |
| SMS + MMS | ✅ | ✅ | ✅ |
| Group MMS sensible defaults | ⚠️ | ⚠️ | ✅ (default + per-thread toggle) |
| Theme presets | ⚠️ limited | ⚠️ colors only | ✅ 6 presets + custom |
| Light **and** dark mode | ⚠️ | ✅ | ✅ (Daylight / System) |
| Scheduled messages | ⚠️ varies | ✅ | ✅ |
| Advanced search & filters | ⚠️ | ⚠️ | ✅ |
| Local notes (text + voice) | ❌ | ❌ | ✅ |
| Screenshot block / incognito / audit log | ❌ | ❌ | ✅ |
| LAN file/message sharing | ❌ | ❌ | ✅ Quanta Nearby |
| Optional on-device / self-hosted AI | ❌ | ❌ | ✅ Quanta AI |
| Local API gateway for automation | ❌ | ❌ | ✅ (opt-in) |

*Comparisons reflect typical configurations as of mid-2026; cloud apps and OEM SMS apps change often.*

---

## Privacy

- **Local-first:** messages, notes, and settings live on your device.
- **No analytics or trackers.**
- **Opt-in networking:** Nearby, the API gateway, and AI are all off until you enable them, and AI talks
  only to the endpoint *you* configure.
- **Hardening options:** screenshot blocking, incognito threads, and an on-device audit log.

---

## Support the project

QuantaSMS is **free and open source** (GPL v3). If it's useful to you, optional support funds new
features, maintenance, and on-device AI work:

<p>
  <a href="https://github.com/sponsors/quantumfiduciary"><img src="https://shieldcn.dev/badge/GitHub-Sponsors-EA4AAA.svg?logo=githubsponsors" alt="GitHub Sponsors" /></a>
  <a href="https://buymeacoffee.com/quantumelements"><img src="https://shieldcn.dev/badge/support-Buy%20Me%20a%20Coffee-yellow.svg?logo=buymeacoffee" alt="Buy Me a Coffee" /></a>
</p>

- **GitHub:** https://github.com/quantumfiduciary
- **GitHub Sponsors:** https://github.com/sponsors/quantumfiduciary
- **Buy Me a Coffee:** https://buymeacoffee.com/quantumelements

The **Sponsor** button on this repo is driven by [`.github/FUNDING.yml`](.github/FUNDING.yml). Enable it
under **Settings → General → Sponsorships** if it isn't visible yet.

---

## Tech & credits

- **Language:** Kotlin · **Build:** Gradle · **Min SDK:** 26
- MMS handling via `android-smsmms`; UI/common utilities via the `fossify-commons` library (Apache 2.0 / GPL).
- QuantaSMS is an independent fork and is not affiliated with or endorsed by Fossify or Simple Mobile Tools.

## License

GPL v3 — see [LICENSE](LICENSE).

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md).
