# Tilewise

**Three moods. Three word lengths. One calmer word game.**

[![Latest release](https://img.shields.io/github/v/release/reewaaz/tilewise?label=release&color=456F56)](https://github.com/reewaaz/tilewise/releases/latest)
[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com/about/versions/oreo)
[![Built with Kotlin & Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20%C2%B7%20Material%203-7F52FF?logo=kotlin&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Offline](https://img.shields.io/badge/100%25-offline-456F56)](https://github.com/reewaaz/tilewise#privacy)

![Tilewise — Easy, Medium and Hard mode](docs/screenshots/hero.png)

Tilewise is a native Android word-guessing game with a soft, tactile feel: guess a hidden word in six tries across three colour-coded moods — **Easy** (4 letters, sage), **Medium** (5 letters, honey) and **Hard** (6 letters, ember). It ships with a large offline dictionary, hand-vetted answers, definitions from WordNet, deterministic daily puzzles, streaks, twelve badges and a searchable word bank. No account, no ads, no analytics and no internet permission.

## Install on your phone

1. Open **[Releases](https://github.com/reewaaz/tilewise/releases/latest)** on your Android phone and download the latest `tilewise-x.y.z.apk` (for the first release: [`tilewise-1.0.0.apk`](https://github.com/reewaaz/tilewise/releases/download/v1.0.0/tilewise-1.0.0.apk)).
2. Open the APK and allow installing from that source when Android asks.
3. Open **Tilewise**. The one-screen "How to play" card explains the colours, hints, modes and daily puzzles; then start guessing.

Requires **Android 8.0 (API 26) or newer**. Built and tested against Android 16 (API 36). Every release is signed with the same key, so installing a newer version over an older one keeps your stats, badges and settings.

## How it plays

- **Three moods under the title** — the three pills switch between **Easy** (4 letters), **Medium** (5 letters) and **Hard** (6 letters). Each mode has its own palette, keyboard, independent saved board and answer pool. Your draft, hint and current board in each mode are kept as you switch.
- **Six tries, Wordle-style scoring** — exact matches are claimed first, then remaining letters are scored as present with duplicate letters counted correctly. Each mode's tile colours are high-contrast pastels: sage/honey/lavender for Easy, sage/honey/gray for Medium, coral/tan/charcoal for Hard.
- **Tactile feedback** — staggered tile-flip reveals, a row shake for "Not enough letters" or "Not in word list", a bounce on a winning row, press-scale keys and optional haptics. A full QWERTY keyboard sits at the bottom of the board, and a physical keyboard works too (letters, Enter, Backspace).
- **One hint per word** — tap the lightbulb in the top-left to reveal one letter in the row you are typing. The hinted tile gets a soft accent fill and a corner bulb badge; letters you type flow around it. Each new word restores the hint.
- **Daily puzzle** — the calendar icon opens the Daily hub. Every date has three deterministic words (one per mode) derived from a SHA-256 hash of the date and mode, so all devices get the same puzzles without a server. A monthly calendar shows solved days with three mode dots, today is ringed, and daily streaks run on local calendar days. Solve all three in one day for the **Daily Sweep** badge.
- **Free play** — endless random words from the curated answer pool, avoiding today's daily answer and your recent words. Every finished board has a persistent completion panel beneath the result overlay, so dismissing the overlay never leaves you stuck.
- **Insights** — tap the chart icon for three tabs: **Stats**, **Badges** and **Word bank**.

![Daily, Stats and Word bank](docs/screenshots/insights-row.png)

### Insights in detail

| Tab | What you get |
| --- | --- |
| **Stats** | Win-rate donut for all games, daily streak card with a 7-day strip, quick counters (played, solved, average guesses, hints used), guess distribution for All / Easy / Medium / Hard, and a tappable per-mode summary. |
| **Badges** | Twelve collectible badges with live progress bars: First Steps, Lucky One, Sharp Mind, Hat Trick, Triple Threat, Wordsmith, Hard Boiled, Unstoppable, Centurion, Daily Devotee, Week of Words and Daily Sweep. Unlock dates are saved locally. |
| **Word bank** | Search across all **28,637** accepted guesses and **19,684** definitions (typing 3+ letters also searches definition text). Filter by *Playable* answers or *All words* and by 4/5/6 letters. Tap any word for a detail card with its WordNet sense and whether it can be a hidden answer. |

| Result overlay | Daily hub | Badges |
| --- | --- | --- |
| ![Result overlay](docs/screenshots/result.png) | ![Daily hub](docs/screenshots/daily.png) | ![Badges](docs/screenshots/badges.png) |

| Word bank | Settings | Dark Hard mode |
| --- | --- | --- |
| ![Word bank](docs/screenshots/library.png) | ![Settings](docs/screenshots/settings.png) | ![Hard mode in dark theme](docs/screenshots/game-hard-dark.png) |

More screenshots (hint state, colour-blind markers, completion panel, dark daily/stats, compact 360 × 640 dp layouts) live in [`docs/screenshots/`](docs/screenshots).

## Word database

Everything is bundled in `app/src/main/assets/dictionary/` and loaded from local assets at runtime.

| Mode | Length | Accepted guesses | Curated answers | Notes |
| --- | --- | --- | --- | --- |
| **Easy** | 4 letters | 3,998 | **996** | Familiar everyday words |
| **Medium** | 5 letters | 8,892 | **1,249** | Common-to-mid frequency words |
| **Hard** | 6 letters | 15,747 | **1,436** | Broader, trickier vocabulary |
| **Total** | 4–6 letters | **28,637** | **3,681** | **19,684** definitions |

- **Accepted guesses** combine the ENABLE1 and TWL06 English word-game lexicons, filtered to 4–6 ASCII letters and screened against the LDNOOBW list plus a manual blocklist, so slurs and explicit terms are neither accepted nor shown.
- **Hidden answers** are a conservative, hand-reviewed subset: no regular inflections, no proper nouns, brands or slurs, frequency-ranked with `wordfreq` Zipf scores, and checked against a manual blocklist of weak or unsuitable puzzles. Every answer is guaranteed to be in its mode's accepted list, and every answer has a WordNet definition.
- **Definitions** come from Princeton WordNet 3.0 — one selected sense per word, with part of speech. Words in the full accepted list without a WordNet entry show a friendly "no definition yet" note in their detail card.
- **Daily words** are selected offline by `DailyPuzzle.indexFor(date, mode, answerCount)` using the first four bytes of a SHA-256 digest modulo the answer pool size — stable across devices, no server required.

The generated assets are committed, so building the app needs no Python or network. Counts are frozen for v1.0.0 and recorded in [`app/src/main/assets/dictionary/meta.json`](app/src/main/assets/dictionary/meta.json).

### Rebuilding the dictionary

```bash
pip install wordfreq nltk pillow
python -m nltk.downloader wordnet
python tools/build_dictionary.py          # downloads source lists into tools/.cache (git-ignored)
```

The script writes `valid_4/5/6.txt`, `answers_4/5/6.txt`, `definitions.tsv` and `meta.json` into `app/src/main/assets/dictionary/`. See [`tools/build_dictionary.py`](tools/build_dictionary.py) for the thresholds, inflection rules and reviewed blocklists.

## Privacy

- **No internet permission** is declared in the manifest. There is no telemetry, advertising, account or analytics SDK.
- Settings, statistics, badge timestamps, daily results, active boards and recently played words are stored in a private `SharedPreferences` file on the device (`tilewise_store`). Android's standard backup rules include that file so your progress can be restored on a new phone.
- Links to GitHub (source, sharing the app) open your browser explicitly — only when you tap them.
- **Reset all progress** in Settings clears stats, badges, daily history, saved boards and recent words, while keeping your appearance and accessibility choices.

## Built with

- **Kotlin 2.2.21**, **Jetpack Compose** (BOM 2025.10.01) and **Material 3**, single-activity architecture.
- **AGP 8.13.2**, Gradle 8.14.3, JDK 17, compile/target SDK 36, minSdk 26.
- **Material Icons Extended** for outline icons, R8 minification and resource shrinking for release.
- **Figtree** for UI and **Instrument Serif** for definitions (both SIL OFL 1.1).
- **Robolectric 4.16** with native graphics for unit, persistence, UI-flow and real screen-render screenshot tests.

### Project layout

```text
app/src/main/java/com/reewaaz/tilewise/
  MainActivity.kt           Edge-to-edge Compose host + splash screen
  core/
    GameModels.kt           GameMode, Guess, LetterMark, KeyPress, ActiveGame
    GameEngine.kt           Duplicate-aware scoring + keyboard colour priority
    DailyPuzzle.kt          Deterministic date/mode hash selection + date labels
    Stats.kt                StatsBlock, GameStats, DailyResult, DailyMetrics
    Achievements.kt         Badge definitions, live progress, unlock timestamps
    WordRepository.kt       Asset dictionary loader (valid, answers, definitions, entries)
  data/
    GameStore.kt            JSON SharedPreferences persistence + ThemeMode
  ui/
    TilewiseApp.kt          Theme, screen transitions, root overlays
    TilewiseState.kt        Root state: navigation, stats, dailies, badges, controllers
    GameController.kt       Per-mode board state, input, hints, reveal/result flow
    Theme.kt                Figtree/Instrument Serif, light+dark palettes, mode moods
    Components.kt           Background glows, cards, buttons, segmented controls, overlay
    GameScreen.kt           Board, keyboard, top bar, mode pills, completion panel
    DailyScreen.kt          Daily hero, mode cards, month calendar
    InsightsScreen.kt       Stats, badges and searchable word-bank tabs
    SettingsScreen.kt       Theme, haptics, colour-blind assist, reset, about
    Dialogs.kt              Result overlay, how-to-play, word detail, licences, reset confirm
app/src/main/assets/dictionary/   Valid/answer lists, definitions.tsv, meta.json
app/src/test/                     104 unit, flow and screenshot tests
docs/screenshots/                 README images and full-resolution snapshots
tools/                            Dictionary builder + README image composer
scripts/                          Release automation (PowerShell + bash)
release-notes/                    GitHub Release bodies
```

All screens are Compose; no XML layouts are used. Each mode has its own `GameController` (Compose state holder) created lazily, persisted after every change and restored on launch. The UI sizes tiles from both available width and height, so 4-, 5- and 6-letter boards fit from compact 360 × 640 dp phones to tall devices.

## Building from source

Requirements: **JDK 17**, **Android SDK platform 36** and **build-tools 36.0.0** (the Gradle wrapper downloads Gradle 8.14.3 and dependencies).

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/android-sdk

./gradlew testDebugUnitTest lintDebug assembleRelease
# debug APK:   app/build/outputs/apk/debug/app-debug.apk
# release APK: app/build/outputs/apk/release/app-release.apk
```

Release signing: create `keystore.properties` in the repo root (git-ignored) or export environment variables. Without a key, `assembleRelease` falls back to the debug key so forks and pull requests still produce an installable APK; publishing requires a real key.

```properties
storeFile=/absolute/path/to/tilewise-release.jks
storePassword=…
keyAlias=tilewise
keyPassword=…
```

Or set `TILEWISE_KEYSTORE`, `TILEWISE_KEYSTORE_PASSWORD`, `TILEWISE_KEY_ALIAS` and `TILEWISE_KEY_PASSWORD`. Keep the keystore safe: Android only installs an update over an existing app when both APKs are signed with the same key.

## Tests and visual snapshots

```bash
./gradlew testDebugUnitTest
```

**104 tests, 0 failures** (JUnit + Robolectric), including:

| Test class | Tests | What it covers |
| --- | --- | --- |
| `core.GameEngineTest` | 9 | Exact/present/absent scoring, duplicate letters, length validation, keyboard colour priority upgrades. |
| `core.DailyAndAchievementsTest` | 17 | Daily hash stability and spread, date helpers, stats blocks, daily streaks/sweeps, all badge thresholds and stable unlock timestamps. |
| `WordRepositoryTest` | 8 | Bundled counts and metadata, list cleanliness/sorting/subset rules, definitions for all 3,681 answers, blocked terms, full library index. |
| `GameStoreTest` | 10 | Settings and stats/daily/badge/active-game round-trips, corrupted-JSON fallbacks, sanitizer, reset behaviour. |
| `TilewiseStateTest` | 21 | Typing/backspace/rejections, win and loss flows, hints (including mid-row and restart), mode switching, process-restart persistence, daily rollover/reconstruction/sweep, free-word no-repeat, reset. |
| `AppFlowTest` | 9 | Real Compose flows: first-run tutorial, on-screen keyboard, hint button, win/loss overlays, navigation, library search, daily launch, settings, reset confirmation. |
| `AppScreenshotTest` | 23 | Native-graphics renders of every screen/state at 411 × 891 dp into `app/build/snapshots/` — used to generate `docs/screenshots/`. |
| `SmallScreenScreenshotTest` | 7 | Compact 360 × 640 dp layout checks for Hard/Medium boards, overlap dialogs, result overlay, Daily, Stats and Settings. |

Screenshots are real renders of the Compose UI via Robolectric's native graphics mode, not hand-made mockups. After a test run, regenerate the README images with:

```bash
python tools/make_docs_images.py
```

## Publishing a release

1. Bump `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Write `release-notes/vX.Y.Z.md` (used as the GitHub Release body).
3. Commit and push.
4. Publish locally with the GitHub CLI authenticated for the repo:

```powershell
# Windows (PowerShell 5.1 or 7+)
pwsh ./scripts/release.ps1
```

```bash
# macOS / Linux / Git Bash
./scripts/release.sh
```

The script runs unit tests, Android Lint and a signed release build, then creates or updates the matching `vX.Y.Z` GitHub Release, attaches `tilewise-X.Y.Z.apk`, marks it latest and appends the APK size and SHA-256. Add `-SkipBuild -SkipTests` (PowerShell) or `--skip-build --skip-tests` (bash) to publish an APK you just built.

### Optional GitHub Actions automation

[`ci/android.yml`](ci/android.yml) is a ready-to-use workflow template. Copy it to `.github/workflows/android.yml` and push (your GitHub login needs the `workflow` scope for that push, e.g. `gh auth refresh -s workflow`) to run tests, Lint and a release build on every push and pull request, upload the APK and test/lint/snapshot reports, and, on pushes to `main` when the signing secrets below are configured, create or refresh the GitHub Release for the current version.

| Secret | Value |
| --- | --- |
| `TILEWISE_KEYSTORE_BASE64` | Base64 of the release keystore (`base64 -w0 tilewise-release.jks`) |
| `TILEWISE_KEYSTORE_PASSWORD` | Keystore password |
| `TILEWISE_KEY_ALIAS` | `tilewise` |
| `TILEWISE_KEY_PASSWORD` | Key password (same as keystore password for PKCS#12) |

Without those secrets the workflow still runs all checks and produces a debug-signed release APK for inspection (not published).

## Licence & credits

- App code: **MIT License** © 2026 Riwaj — see [`LICENSE`](LICENSE).
- Word definitions: **Princeton WordNet 3.0** (WordNet licence, full text in [`licenses/WORDNET-3.0.txt`](licenses/WORDNET-3.0.txt) and [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md)).
- Word lists: ENABLE1 (`dolph/dictionary`) and TWL06 (`redbo/scrabble`); answer frequency ranking with `wordfreq`; profanity screening with the CC BY 4.0 LDNOOBW list plus manual review. Details are in [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).
- Typefaces: **Figtree** and **Instrument Serif** under the SIL Open Font License 1.1 (texts in [`licenses/`](licenses)).
- AndroidX, Jetpack Compose, Material 3, Material Icons and Kotlin under Apache 2.0.

Tilewise is an original implementation. It is not affiliated with, endorsed by, or connected to Wordle, The New York Times Company, or any similar game or publication.
