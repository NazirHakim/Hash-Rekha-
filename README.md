# Hast Rekha — Hasta Samudrika Shastra (Indian Palmistry)

**Hast Rekha** is a native Android application built with Kotlin, Jetpack Compose, and Material Design 3 that offers traditional Indian palmistry (*Hasta Samudrika Shastra*) readings powered by Google's Gemini (`gemini-3.5-flash-lite` by default, configurable in Settings), paired with an interactive palm line map and bilingual English/Hindi voice narration.

---

## Features

- **Consent-First Onboarding**: Transparent disclosure explaining that palm photos are sent to Google's Gemini API for visual analysis and that all insights are strictly for entertainment and self-reflection.
- **Traditional Profile & Hand Conventions**: Collects name, gender, dominant hand, required date of birth, and optional time/place of birth. Applies traditional *Hasta Samudrika Shastra* conventions (right hand primary for men, left hand primary for women, dominant hand when gender is unspecified) while noting that traditions vary.
- **Guided Dual-Palm Capture & Quality Verification**:
  - Live **CameraX** viewfinder with an anatomical Left/Right **hand-outline guide** and lighting/finger tips, plus zero-permission Android **Photo Picker** gallery import.
  - Pre-analysis photo check asks for a retake if an image is blurry, not a palm, or shows the wrong hand—never guessing.
- **Structured Gemini Flash-Lite Analysis**:
  - Uses `gemini-3.5-flash-lite` via `v1beta/models/{model}:generateContent` with structured JSON schema output (`responseMimeType: "application/json"` and `responseSchema`).
  - Covers **Life (Jeevan)**, **Head (Mastishk)**, **Heart (Hridaya)**, **Fate (Bhagya)**, **Sun (Surya)**, and **Marriage (Vivah)** lines, plus **Mounts (Parvat)**, **Hand Shape**, and **Finger Features**.
  - Reports Personality, Career, Money, Marriage & Relationships, General Vitality, Strengths, Cautions, and Left vs Right comparison.
  - Honestly notes when a line is faint or not clearly visible instead of inventing features.
- **Interactive Hand Map**:
  - Colored vector line overlays drawn directly on the user's EXIF-normalized palm photos.
  - Pinch-to-zoom, drag-to-pan, double-tap to reset—with overlays locked to the photo coordinate space.
  - Filter chips (**All**, **Marriage**, **Money**, **Career**, **Life**, **Head**, **Heart**).
  - Tap any line to inspect its observed traits, traditional meaning, and play section audio.
  - **Adjust Lines Mode** allows dragging individual control points to refine line alignment.
- **Bilingual Voice Narration**:
  - Android `TextToSpeech` in **English** and **Hindi** with Play, Pause/Resume, Stop, and speed controls (`0.75x`, `1x`, `1.25x`, `1.5x`) for either the full report or individual sections.
- **Offline Sample Reading Demo**:
  - Includes a complete interactive sample reading (*Aarav Sharma*) that works without an API key or internet connection.
- **Privacy, Local History & Export**:
  - User-entered Gemini API key encrypted on-device with **Android Keystore AES-256-GCM**, plus customizable Gemini model selection in Settings.
  - All palm photos and saved readings stored strictly on-device in Room + private app storage, with a one-tap **Delete All Data** button.
  - Share readings as an annotated **PNG image** or a multi-page **PDF report**.
  - Deep Indigo & Gold Material 3 theme supporting Light, Dark, and System modes.

---

## Setup Steps

1. **Clone or open the project** in Android Studio (Ladybug or newer recommended, JDK 11+).
2. **Sync Gradle**: Android Studio will resolve Jetpack Compose, CameraX, Room, Moshi, OkHttp, and Coil dependencies automatically via `gradle/libs.versions.toml`.
3. **Run on a device or emulator** (Android 7.0 / API 24+, CameraX viewfinder works best on a physical device; gallery upload and the Sample Reading work everywhere).

---

## Gemini API Key Instructions

Hast Rekha **never** hardcodes an API key. Each user brings their own key:

1. Visit [Google AI Studio](https://aistudio.google.com/) and create a Gemini API key.
2. Open **Hast Rekha** and tap **Settings & API Key** (gear icon on the Welcome screen).
3. Paste your key into the **Gemini API Key** field and tap **Save Encrypted**.
4. Optionally customize the **Gemini Model** in Settings (defaults to `gemini-3.5-flash-lite`).
5. Your key is encrypted using Android Keystore (`AES/GCM/NoPadding`) and stored locally on your device only.
6. No key yet? Tap **Try Sample Reading (No Key Needed)** on the Welcome screen to explore the full Interactive Hand Map, voice narration, and export features offline.

---

## Privacy & Security

- **Zero Backend Servers**: Hast Rekha does not operate any remote database or analytics server.
- **On-Device Storage**: Captured palm images (`filesDir/palms/`), reading history (Room SQLite), and your encrypted API key reside exclusively on your device (`android:allowBackup="false"`).
- **Full Erasure**: Use **Settings → Delete All Data** at any time to permanently remove all photos, readings, consent preferences, and your API key.

---

## Disclaimer

Hast Rekha provides traditional *Hasta Samudrika Shastra* palmistry interpretations for **cultural exploration, self-reflection, and entertainment purposes only**. It does **not** predict death, illness, lifespan, or guaranteed wealth, and does **not** constitute medical, financial, psychological, or legal advice.

---

## Screenshots

| Welcome & Consent | Guided Palm Capture | Interactive Hand Map |
| :---: | :---: | :---: |
| ![Welcome Screen](screenshots/welcome.png) | ![Capture Guide](screenshots/capture_guide.png) | ![Interactive Hand Map](screenshots/hand_map.png) |

| Bilingual Voice & Results | Settings & Encrypted Key |
| :---: | :---: |
| ![Results and Voice Narration](screenshots/voice_results.png) | ![Settings and Privacy](screenshots/settings.png) |
