# FlashCard Learning — Leitner Box & Anki Spaced Repetition (KMP)

An **offline-first, open-core** spaced repetition flashcard application built with **Kotlin Multiplatform (KMP)** and **Compose Multiplatform** for Android and iOS. Designed for IELTS, DELF/TCF, and multilingual learners — supporting both **Leitner 5-Box** and **SM-2 (Anki-style)** algorithms, offline **Anki `.apkg` / `.tsv` import & export**, native **Text-to-Speech**, bundled starter decks, and daily study reminders.

---

## Install & Use

- **iPhone / iPad / Web (Offline PWA — No App Store needed):** Open [flashcard.alirahimi.dev](https://flashcard.alirahimi.dev) in Safari → **Share ⎋ → Add to Home Screen**.
- **Android (Google Play & Open-Source FOSS):** `com.alirahimi.flashcard`

## Support This Open-Source Project

The `foss` Android edition and the iOS/Web PWA are **100% free, offline-first, and ad-free**. If this project helps you learn, you can support ongoing development:

- ☕ [Buy Me a Coffee](https://buymeacoffee.com/aliiiw)

---

## Key Features (v2.0)

- **Multi-Deck Organization**: Create custom English/French decks, filter your dashboard by deck, and manage your own vocabulary collections cleanly offline.
- **Dual Spaced Repetition Engine**: Switch between classic **5-Box Leitner** (1 / 2 / 4 / 8 / 16 days) and **Anki-style SM-2** (*Again / Hard / Good / Easy* with dynamic ease factor).
- **Offline Anki `.apkg` & `.tsv` Interoperability**: Import Anki `.apkg` packages directly offline (ZIP + SQLite parser with HTML/Cloze/sound sanitization), paste or pick `.txt`/`.tsv`/`.csv` lists, and export your decks back to **Anki `.tsv`** or **JSON Backup**.
- **Native Pronunciation (TTS) & Optional Dictionary Auto-Fill**: Offline `TextToSpeech` (Android) / `AVSpeechSynthesizer` (iOS) pronunciation on cards plus optional one-tap phonetic IPA & example lookup via `dictionaryapi.dev`.
- **Streaks, Accuracy Stats & Daily Reminders**: Persistent review history, daily streak tracking, and smart `WorkManager` / `UNUserNotificationCenter` reminders (only triggers when cards are due).
- **Open-Core Distribution (`foss` vs `play` Flavors)**:
  - `foss`: Pure open-source build — zero Google Play Services, AdMob, or Billing SDKs.
  - `play`: Google Play Store build with GDPR-compliant AdMob (UMP consent, non-intrusive banner never shown during review, optional rewarded ad for bonus theme colors) + Google Play Billing (one-time Remove Ads Pro & In-App Coffee Tip Jar).

---

## Multi-Module Architecture

```text
:build-logic                       # Gradle convention plugins (kmp.domain, kmp.library, kmp.compose)
:core:domain                       # Pure KMP models, Result<D, E>, DataError, data/monetization contracts
:core:data                         # SQLDelight DB v2 (+ 1.sqm migration), Ktor Dictionary, Prefs, WorkManager
:core:presentation                 # UiText, TTS, URL opener, EN/FR/FA Compose Resources
:core:design-system                # AppTheme (Dark/Light/Custom), adaptive components, language keyboard field
:core:monetization                 # Default NoOp/FOSS providers & AdaptiveBannerAdSlot
:feature:dashboard:presentation    # Dashboard, deck filter chips, streak stats, Leitner boxes
:feature:decks:(domain|presentation)
:feature:cards:(domain|presentation)
:feature:review:(domain|presentation)
:feature:importcards:(domain|data|presentation)
:feature:settings:presentation
:shared                            # Thin KMP umbrella wiring NavHost, Koin, and iOS Shared framework
:androidApp                        # Android host with `foss` and `play` distribution flavors + R8
```

---

## Build & Verify Commands

```bash
# Run all unit tests across all modules
./gradlew testAndroidHostTest

# Build clean open-source APK (zero Google SDKs)
./gradlew :androidApp:assembleFossDebug

# Build Play Store debug APK (with Google Test AdMob IDs by default)
./gradlew :androidApp:assemblePlayDebug

# Build minified Play Store Release App Bundle (.aab)
./gradlew :androidApp:bundlePlayRelease
```

See [docs/GOOGLE_PLAY_LAUNCH.md](docs/GOOGLE_PLAY_LAUNCH.md) for Google Play Console IAP IDs, AdMob production keys, signing setup, and Data Safety form answers.
