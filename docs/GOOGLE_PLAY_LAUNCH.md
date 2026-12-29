# Google Play Console & Open-Core Launch Guide

## 1. Local Release Secrets (`local.properties` — never commit!)
Add the following keys to `local.properties` (or CI secrets) when building your signed Play Store bundle:

```properties
# AdMob Production IDs (replace Google test defaults)
ADMOB_APP_ID=ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY
ADMOB_BANNER_UNIT_ID=ca-app-pub-XXXXXXXXXXXXXXXX/1111111111
ADMOB_REWARDED_UNIT_ID=ca-app-pub-XXXXXXXXXXXXXXXX/2222222222

# Release Upload Keystore
RELEASE_STORE_FILE=/path/to/flashcard-upload.jks
RELEASE_STORE_PASSWORD=your_store_password
RELEASE_KEY_ALIAS=flashcard_upload
RELEASE_KEY_PASSWORD=your_key_password
```

Generate an upload keystore once:
```bash
keytool -genkey -v -keystore flashcard-upload.jks -keyalg RSA -keysize 2048 -validity 10000 -alias flashcard_upload
```

Build the signed Play Store `.aab`:
```bash
./gradlew :androidApp:bundlePlayRelease
```
Output: `androidApp/build/outputs/bundle/playRelease/androidApp-play-release.aab`

Build the clean Open-Source APK (for GitHub Releases / F-Droid):
```bash
./gradlew :androidApp:assembleFossRelease
```

---

## 2. Google Play Console In-App Products (Monetization → Products → In-app products)
Create these exact Product IDs (matching `SupportProduct` in `:core:domain`):

| Product ID | Type | Suggested Price | Description |
| :--- | :--- | :--- | :--- |
| `flashcard_remove_ads_pro` | One-time (Non-consumable) | €3.99 / $3.99 | Permanently remove all ads & unlock all custom themes |
| `flashcard_tip_coffee_small` | One-time (Consumable) | €1.99 / $1.99 | Buy the developer a small coffee (In-app Tip Jar) |
| `flashcard_tip_coffee_large` | One-time (Consumable) | €4.99 / $4.99 | Buy the developer a big coffee (In-app Tip Jar) |

---

## 3. AdMob & GDPR (EU / France) Checklist
1. Create an Android app in [Google AdMob](https://admob.google.com) and link it to `com.alirahimi.flashcard`.
2. Create 2 Ad Units: **Banner** and **Rewarded**.
3. In AdMob → **Privacy & messaging → European regulations (GDPR)**, create and publish a consent message (the app already integrates Google UMP SDK automatically in the `play` flavor!).
4. Enable **GitHub Pages** on `Aliiiw/FlashCard-Learning` (Settings → Pages → Source: **GitHub Actions**), add a DNS record on `alirahimi.dev` (`CNAME` `flashcard` → `aliiiw.github.io`), and set Custom Domain to `flashcard.alirahimi.dev` with **Enforce HTTPS**. This automatically serves:
   - iOS & Web PWA: `https://flashcard.alirahimi.dev/`
   - Privacy Policy (for Google Play & AdMob): `https://flashcard.alirahimi.dev/privacy-policy.html`
   - Also host `app-ads.txt` at the root of `https://alirahimi.dev/app-ads.txt`.

---

## 4. Google Play Data Safety Form Answers (`play` flavor)
- **Does your app collect or share required user data?** Yes (via Google AdMob SDK: Device/Other IDs, Approximate Location, App Interactions & Diagnostics for Advertising/Analytics).
- **Are user flashcards/decks uploaded?** No — 100% stored locally on device.
- **Is data encrypted in transit?** Yes (HTTPS for AdMob, Play Billing, and optional Dictionary API).

---

## 5. Store Listing ASO Copy (Ready to Paste)
- **Title (EN):** Leitner Box & Anki Flashcards
- **Short Description (EN):** Offline spaced repetition flashcards (Leitner & SM-2) with Anki .apkg import & TTS.
- **Title (FR):** Flashcards Leitner & Anki — Vocabulaire
- **Short Description (FR):** Cartes mémoire hors ligne (Leitner & SM-2), import Anki .apkg, prononciation TTS.
- **Title (FA):** جعبه لایتنر و فلش‌کارت انکی (آفلاین)
- **Short Description (FA):** یادگیری لغت آیلتس و فرانسه با لایتنر و SM-2، ایمپورت Anki (.apkg) و تلفظ صوتی
