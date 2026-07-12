# QuantaSMS

<p align="center">
  <img src="https://raw.githubusercontent.com/quantumfiduciary/QuantaSMS/refs/heads/main/graphics/QuantaSMS%20-%20Logo.png" alt="QuantaSMS logo" width="280" />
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
  <video src="https://raw.githubusercontent.com/quantumfiduciary/QuantaSMS/refs/heads/main/docs/videos/quantasms-promo-16x9.mp4" controls width="900" poster="https://raw.githubusercontent.com/quantumfiduciary/QuantaSMS/refs/heads/main/docs/videos/poster-promo-16x9.jpg">
    <a href="https://raw.githubusercontent.com/quantumfiduciary/QuantaSMS/refs/heads/main/docs/videos/quantasms-promo-16x9.mp4">Watch the QuantaSMS promo (MP4)</a>
  </video>
  <br />
  <sub>Privacy-first SMS · themes · Quanta AI · Nearby · open source — produced with <a href="https://github.com/quantumfiduciary/Volta-Studio">Volta Studio</a></sub>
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
- **Bottom navigation** — Notes, Search, Nearby, and Settings (compose via the + FAB).
- **Powerful search** — filter by unread, groups, attachments, and scheduled messages.
- **Compose tools** — schedule messages, templates, attachments, dual-SIM picker.
- **My Notes** — local text and voice notes with waveform playback.
- **Gesture shortcuts** — shake (compose / search / scroll to top), swipe up to search, swipe down to
  compose, and double-tap to jump to the top of the inbox.
- **Privacy & security** — screenshot blocking, incognito threads, an audit log, and a local-only mode.
- **Quanta Nearby** — LocalSend-compatible LAN messaging and file sharing (off by default).
- **Quanta AI (optional)** — connect a local server or any OpenAI-compatible API you control. All AI
  features are free and open source.
- **Developer SMS gateway (optional)** — a local HTTP server (off by default) for programmatic SMS.

---

## Feature deep-dive

QuantaSMS ships several capabilities you won't find in a typical SMS app. Each is **local-first** and,
where networking is involved, **opt-in** and pointed at infrastructure you control.

### ✨ Quanta AI — bring-your-own AI, no cloud lock-in

Most "AI messaging" sends your texts to a vendor's servers. Quanta AI never does that automatically —
**you choose the provider and you choose when to invoke it.**

- **Two modes:** connect an **OpenAI-compatible API** (with your own key) or a **local server** you run
  yourself (llama.cpp / Ollama on your LAN). Presets included: GPT-4o mini / GPT-4o for cloud,
  VibeThinker 3B / Qwen 0.5B / Gemma 2 2B for local — or enter a custom model name.
- **Where to use it:** in any conversation, tap the **AI button on the compose bar** (or the overflow
  menu) for:
  - **Suggest a reply** — drafts a context-aware response into your input box.
  - **Rewrite my draft** — with a tone picker (friendly, formal, shorter, warmer, or fix grammar).
  - **Summarize thread** — condenses a long conversation into a few bullet points in a dialog.
- **Privacy:** SMS stays on-device. Text is only sent to your configured endpoint when you explicitly
  trigger an AI action. Configure it under **Settings → Quanta AI**. It's free and open source.

### 📡 Quanta Nearby — LocalSend-style LAN sharing

Send messages and files to your other devices over **Wi‑Fi, with no internet and no account** —
inspired by LocalSend.

- **Peer-to-peer over your LAN** (HTTP + app-layer E2E encryption) with mDNS discovery, so devices find each other automatically.
- **End-to-end encrypted** transfers with **PIN pairing** and pinned trusted devices.
- **Stealth mode** keeps you undiscoverable until you want to pair.
- **Per-device incognito** hides a peer from the inbox strip and suppresses its notifications.
- Find it in the **bottom bar → Nearby**, or configure it under **Settings → Nearby**. Off by default.

### 🖥️ Web Companion — your phone's SMS on your computer

A **KDE Connect–inspired** companion that runs a local web UI so you can work from your desktop —
over your own network, not a cloud relay.

- **SMS sync** — read and send texts from the browser.
- **Notification relay** — see phone notifications on your computer.
- **Telephony relay**, **clipboard sync**, and **find-my-phone** (ring your device).
- Paired and served locally; open it from **Nearby → Companion**. Everything is opt-in per feature.

### 🗒️ My Notes — private text & voice notes

A local scratchpad that lives inside your messaging app, so quick thoughts don't require another app.

- **Text notes** and **voice notes** with **waveform playback**.
- Stored **on-device**; nothing is uploaded.
- Optionally pinned to the top of your inbox for fast access. Find it under **Settings → My Notes**.

### 🔌 Developer SMS gateway — automate texting

A small **local HTTP server** (Ktor) for programmatic SMS from your scripts, home automation, or LAN
tools — entirely self-hosted.

- **Off by default**, disabled entirely in local-only mode.
- **HTTP Basic auth** (your username/password) on a configurable **port (default 8080)**.
- Send via `POST /message`:

```bash
curl -u USER:PASS http://PHONE_IP:8080/message \
  -H "Content-Type: application/json" \
  -d '{"textMessage":{"text":"Hello from QuantaSMS"},"phoneNumbers":["+15551234567"]}'
```

- Every gateway send is written to the on-device **audit log**. Configure under **Settings → Developer**.

### 🕵️ Incognito conversations — how it works

Incognito is a **per-conversation privacy toggle**, useful when you don't want a specific chat drawing
attention or leaving your phone.

- **How to enable:** open the conversation → **⋮ overflow menu → Incognito conversation**. Toggle it off
  the same way (a toast confirms the change).
- **What it does today:**
  - **Silences notifications** for that thread — no banner, sound, or preview when new messages arrive.
  - **Excludes the thread from Web Companion sync / notification relay**, so it won't appear on your
    paired computer.
- **What it does *not* do:** it doesn't hide the thread from the inbox or lock it behind a password.
  For that, use **App lock** and **screenshot blocking** under **Settings → Privacy & security**.
- **Tip:** combine incognito (no alerts) with **app lock** (no access without unlock) for a sensitive
  conversation you want kept quiet and protected.

---

## Screenshots

<p align="center">
  <img src="https://raw.githubusercontent.com/quantumfiduciary/QuantaSMS/refs/heads/main/docs/screenshots/02-inbox.jpg" alt="QuantaSMS inbox" width="240" />
  <img src="https://raw.githubusercontent.com/quantumfiduciary/QuantaSMS/refs/heads/main/docs/screenshots/03-new-conversation.jpg" alt="New conversation compose" width="240" />
  <img src="https://raw.githubusercontent.com/quantumfiduciary/QuantaSMS/refs/heads/main/docs/screenshots/04-conversation.jpg" alt="Conversation thread" width="240" />
</p>

<p align="center">
  <img src="https://raw.githubusercontent.com/quantumfiduciary/QuantaSMS/refs/heads/main/docs/screenshots/05-settings.jpg" alt="Bento-style settings" width="240" />
  <img src="https://raw.githubusercontent.com/quantumfiduciary/QuantaSMS/refs/heads/main/docs/screenshots/06-nearby.jpg" alt="Quanta Nearby" width="240" />
</p>

Store listing assets also live under `fastlane/metadata/android/en-US/images/`.

---

## Install

### Option A — download a prebuilt APK

1. Grab the latest `QuantaSMS-*.apk` from the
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
app/build/outputs/apk/core/debug/QuantaSMS-2.0.5.apk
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
