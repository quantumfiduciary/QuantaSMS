# QuantaSMS

<p align="center">
  <img src="https://quantasms.pages.dev/assets/logo.png" alt="QuantaSMS logo" width="280" />
</p>

<p align="center"><b>Quantum Messaging — private, local-first SMS/MMS for Android.</b></p>

<p align="center">
  <a href="https://quantasms.pages.dev"><b>🌐 quantasms.pages.dev</b></a>
  &nbsp;·&nbsp;
  <a href="https://github.com/quantumfiduciary/QuantaSMS/releases"><b>Download APK</b></a>
</p>

<p align="center">
  <img src="https://shieldcn.dev/badge/version-2.0.5-blue.svg" alt="version" />
  <img src="https://shieldcn.dev/badge/platform-Android-3DDC84.svg?logo=android" alt="platform" />
  <img src="https://shieldcn.dev/badge/Kotlin-2.4.0-7F52FF.svg?logo=kotlin" alt="Kotlin" />
  <img src="https://shieldcn.dev/badge/min%20SDK-26-orange.svg?logo=android" alt="min SDK" />
  <img src="https://shieldcn.dev/badge/built%20with-Gradle-02303A.svg?logo=gradle" alt="Gradle" />
  <img src="https://shieldcn.dev/badge/license-GPLv3-green.svg?logo=gnu" alt="license" />
  <img src="https://shieldcn.dev/badge/privacy-first-8B5CF6.svg?variant=secondary" alt="privacy" />
</p>

<p align="center">
  <a href="https://quantasms.pages.dev/assets/videos/quantasms-promo-16x9.mp4">
    <img src="https://quantasms.pages.dev/assets/videos/poster-promo-16x9.jpg" alt="QuantaSMS promo video" width="720" />
  </a>
  <br />
  <a href="https://quantasms.pages.dev/assets/videos/quantasms-promo-16x9.mp4"><b>▶ Watch promo</b></a>
</p>

---

## What is QuantaSMS?

**QuantaSMS** is a privacy-first, open-source SMS/MMS client for Android. It offers a modern themed UI,
smarter group messaging, powerful search, compose tooling, hardened privacy controls, **optional
on-device AI**, and an **optional local API gateway** — all without shipping your messages to the cloud.

Everything stays on your device by default. Networking is only used for carrier MMS and for features you
explicitly turn on (Nearby LAN sharing, the local API gateway, or an AI endpoint you configure yourself).

---

## Why QuantaSMS?

On **July 6, 2026, Samsung shut down Samsung Messages** in the US and began pushing Galaxy owners to
switch to **Google Messages**, promising to migrate their message history over
([Droid Life](https://www.droid-life.com/2026/07/06/samsung-messages-discontinued-switch-google-messages/)).
For most people the default path now leads to Google Messages — a closed-source app tied to a Google
account, with cloud-routed RCS and Gemini-powered features
([9to5Google](https://9to5google.com/2026/06/27/new-google-messages-featur)).

QuantaSMS is the alternative for people who want a modern messaging app **without** handing their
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
- **Bottom navigation** — Notes, Search, Nearby, and Settings (compose via the + FAB).
- **Powerful search** — filter by unread, groups, attachments, and scheduled messages.
- **Compose tools** — schedule messages, templates, attachments, dual-SIM picker.
- **My Notes** — local text and voice notes with waveform playback.
- **Gesture shortcuts** — shake, swipe, and double-tap actions for compose, search, and inbox navigation.
- **Privacy & security** — screenshot blocking, incognito threads, an audit log, and a local-only mode.
- **Quanta Nearby** — LocalSend-compatible LAN messaging and file sharing (off by default).
- **Quanta AI (optional)** — connect a local server or any OpenAI-compatible API you control.
- **Developer SMS gateway (optional)** — a local HTTP server (off by default) for programmatic SMS.

---

## Feature deep-dive

### ✨ Quanta AI — bring-your-own AI, no cloud lock-in

Most "AI messaging" sends your texts to a vendor's servers. Quanta AI never does that automatically —
**you choose the provider and you choose when to invoke it.**

- Connect an **OpenAI-compatible API** (with your own key) or a **local server** you run yourself.
- **Suggest a reply**, **rewrite my draft** (with tone options), or **summarize thread**.
- Text is only sent to your configured endpoint when you explicitly trigger an AI action.

### 📡 Quanta Nearby — LocalSend-style LAN sharing

Send messages and files to your other devices over **Wi‑Fi, with no internet and no account**.

- Automatic device discovery with **PIN pairing** and trusted devices.
- **Stealth mode** and per-device incognito options.
- Find it in the **bottom bar → Nearby**. Off by default.

### 🖥️ Web Companion — your phone's SMS on your computer

A local web companion so you can read and send SMS from your desktop over your own network.

- SMS sync, notification relay, clipboard sync, and find-my-phone.
- Open it from **Nearby → Companion**. Everything is opt-in.

### 🗒️ My Notes — private text & voice notes

A local scratchpad inside the messaging app — text and voice notes with waveform playback, stored on-device.

### 🔌 Developer SMS gateway

A self-hosted HTTP API for programmatic SMS from scripts or home automation. Off by default.
See [docs/API.md](docs/API.md) for usage.

### 🕵️ Incognito conversations

Silence notifications for a specific thread and exclude it from Web Companion sync. Combine with
**app lock** and **screenshot blocking** for sensitive chats.

---

## Screenshots

<p align="center">
  <img src="https://quantasms.pages.dev/assets/screenshots/02-inbox.jpg" alt="QuantaSMS inbox" width="240" />
  <img src="https://quantasms.pages.dev/assets/screenshots/03-new-conversation.jpg" alt="New conversation compose" width="240" />
  <img src="https://quantasms.pages.dev/assets/screenshots/04-conversation.jpg" alt="Conversation thread" width="240" />
</p>

<p align="center">
  <img src="https://quantasms.pages.dev/assets/screenshots/05-settings.jpg" alt="Bento-style settings" width="240" />
  <img src="https://quantasms.pages.dev/assets/screenshots/06-nearby.jpg" alt="Quanta Nearby" width="240" />
</p>

---

## Install

### Option A — download a prebuilt APK

1. Grab the latest `QuantaSMS-*.apk` from the
   [**Releases**](https://github.com/quantumfiduciary/QuantaSMS/releases) page.
2. On your phone, enable **Settings → Apps → Special access → Install unknown apps** for your browser/file manager.
3. Open the APK and tap **Install**.
4. Launch QuantaSMS and set it as your **default SMS app** when prompted.

### Option B — build from source

**Prerequisites:** Android Studio (or the Android SDK + JDK 17), and a device or emulator on API 26+.

```bash
git clone https://github.com/quantumfiduciary/QuantaSMS.git
cd QuantaSMS
./gradlew assembleCoreDebug
```

Install the APK from `app/build/outputs/apk/core/debug/` with `adb install -r <path-to-apk>`.

---

## QuantaSMS vs. Google Messages

| Capability | Google Messages | **QuantaSMS** |
| --- | :---: | :---: |
| Open source | ❌ Proprietary | ✅ GPL v3 |
| No ads / no tracking / no telemetry | ❌ Google analytics & services | ✅ None |
| Works without a Google account | ❌ | ✅ |
| Messages stored locally by default | ⚠️ Cloud-backed (RCS, backup) | ✅ On-device only |
| SMS + MMS | ✅ | ✅ |
| RCS chat (typing, read receipts, hi-res media) | ✅ via Google servers | ❌ SMS/MMS only |
| End-to-end encryption | ✅ RCS (Google-routed) | ✅ Optional SMS E2EE between QuantaSMS users |
| AI assist | ✅ Magic Compose / Gemini (cloud) | ✅ Quanta AI — bring-your-own endpoint |
| Chat themes / customization | ✅ Chat themes | ✅ 6 theme presets + fully custom |
| Scheduled messages | ✅ | ✅ |
| Advanced search & filters | ⚠️ basic | ✅ unread / groups / attachments / scheduled |
| Local notes (text + voice) | ❌ | ✅ |
| Screenshot block / incognito / audit log | ❌ | ✅ |
| LAN file/message sharing | ❌ | ✅ Quanta Nearby |
| Local API gateway for automation | ❌ | ✅ (opt-in) |

**Trade-off:** Google Messages has full **RCS** through Google's servers. QuantaSMS is deliberately
**SMS/MMS-only** and local-first.

### How QuantaSMS compares to other open-source clients

| Capability | Stock / carrier SMS | Fossify Messages | **QuantaSMS** |
| --- | :---: | :---: | :---: |
| Open source | ❌ | ✅ | ✅ |
| No ads / no tracking | ⚠️ varies | ✅ | ✅ |
| SMS + MMS | ✅ | ✅ | ✅ |
| Group MMS sensible defaults | ⚠️ | ⚠️ | ✅ |
| Theme presets | ⚠️ limited | ⚠️ colors only | ✅ 6 presets + custom |
| Light **and** dark mode | ⚠️ | ✅ | ✅ |
| Scheduled messages | ⚠️ varies | ✅ | ✅ |
| Advanced search & filters | ⚠️ | ⚠️ | ✅ |
| Local notes (text + voice) | ❌ | ❌ | ✅ |
| Screenshot block / incognito / audit log | ❌ | ❌ | ✅ |
| LAN file/message sharing | ❌ | ❌ | ✅ Quanta Nearby |
| Optional on-device / self-hosted AI | ❌ | ❌ | ✅ Quanta AI |
| Local API gateway for automation | ❌ | ❌ | ✅ (opt-in) |

---

## Privacy

- **Local-first:** messages, notes, and settings live on your device.
- **No analytics or trackers.**
- **Opt-in networking:** Nearby, the API gateway, and AI are all off until you enable them.
- **Hardening options:** screenshot blocking, incognito threads, and an on-device audit log.

---

## Support the project

QuantaSMS is **free and open source** (GPL v3). Optional support helps fund maintenance and new features:

<p>
  <a href="https://github.com/sponsors/quantumfiduciary"><img src="https://shieldcn.dev/badge/GitHub-Sponsors-EA4AAA.svg?logo=githubsponsors" alt="GitHub Sponsors" /></a>
  <a href="https://buymeacoffee.com/quantumelements"><img src="https://shieldcn.dev/badge/support-Buy%20Me%20a%20Coffee-yellow.svg?logo=buymeacoffee" alt="Buy Me a Coffee" /></a>
</p>

- **GitHub Sponsors:** https://github.com/sponsors/quantumfiduciary
- **Buy Me a Coffee:** https://buymeacoffee.com/quantumelements

---

## Tech & credits

- **Language:** Kotlin · **Build:** Gradle · **Min SDK:** 26
- MMS handling via `android-smsmms`; UI/common utilities via the `fossify-commons` library (Apache 2.0 / GPL).
- QuantaSMS is an independent fork and is not affiliated with or endorsed by Fossify or Simple Mobile Tools.

## License

GPL v3 — see [LICENSE](LICENSE).

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md).
