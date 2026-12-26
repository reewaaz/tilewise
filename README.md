# Tilewise

**Three moods. Three word lengths. Five more ways to play. One calmer word game.**

[![Latest release](https://img.shields.io/github/v/release/reewaaz/tilewise?label=release&color=456F56)](https://github.com/reewaaz/tilewise/releases/latest)
[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com/about/versions/oreo)
[![Built with Kotlin & Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20%C2%B7%20Material%203-7F52FF?logo=kotlin&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Offline](https://img.shields.io/badge/100%25-offline-456F56)](https://github.com/reewaaz/tilewise#privacy)

![Tilewise — Easy, Medium and Hard mode](docs/screenshots/hero.png)

Tilewise is a native Android word-puzzle collection with a soft, tactile feel. Guess a hidden word in six tries across three colour-coded moods (**Easy** 4 letters, **Medium** 5, **Hard** 6) — then switch to five more original puzzles: **Hive**, **Scramble**, **Ladder**, **Groups** and **Swap**. Everything runs offline from one large bundled dictionary, with deterministic daily puzzles, a **Word of the Day**, streaks, badges, sound effects and a resizable in-game keyboard.

No account, no ads, no analytics and no internet permission.

## What's new in 1.1.0

- **Keyboard height is yours to set** — a custom slider in Settings resizes the shared in-game keyboard from **80% to 150%** (Compact → Tall) with a live key preview. Word Guess boards, Hive, Scramble and Ladder all resize their keyboards and reflow automatically, from compact 360 × 640 dp phones to tall screens.
- **Five new word puzzles**, researched from what Wordle players actually play next ([full research notes](docs/RESEARCH.md)):
  - **Hive** — a six-letter honeycomb (gold centre + five outer letters); spell words that use the centre; pangrams score +6; reach *Solid* to solve and chase *Genius*.
  - **Scramble** — untangle 5–6 shuffled letters into words; longer words score more; find enough words to solve.
  - **Ladder** — change one letter at a time from start to target in 4–5 rungs; undo, or spend one hint to climb automatically.
  - **Groups** — 12 hand-written sets of 16 words hiding four categories of four; four mistakes allowed, one-away feedback and a reveal-a-category hint.
  - **Swap** — restore 4×4 word squares by swapping tiles; 10 swaps, par 5–7, home-tile highlights, live row/column word checks and 1–3 stars.
- **Sound effects** — original synthesized key taps, reveal plucks, hint sparkles, errors, wins and losses (96 KB total), toggleable in Settings and respected by every game.
- **Puzzle of the Day hub & Word of the Day** — the calendar icon now opens a hub with **eight daily puzzles** (3 Word Guess + 5 extra), a deterministic **Word of the Day** with its WordNet definition and share button, a combined daily streak, a daily calendar that marks every solved day and which modes were solved, and 2 × 3 status cards.
- **Game switcher** — tap the title (with the new chevron) on any game screen to hop between all eight puzzle types; every typing puzzle keeps its own board and settings.
- **Insights updates** — a new **Puzzle shelf** card in Stats shows played / solved % / streak / best score for each extra puzzle; daily badges and the daily streak now count any solved daily puzzle.

Upgrading from 1.0.0 keeps your stats, daily history, badges and settings.

## Install on your phone

1. Open **[Releases](https://github.com/reewaaz/tilewise/releases/latest)** on your Android phone and download the latest `tilewise-x.y.z.apk` (for 1.1.0: [`tilewise-1.1.0.apk`](https://github.com/reewaaz/tilewise/releases/download/v1.1.0/tilewise-1.1.0.apk)).
2. Open the APK and allow installing from that source when Android asks.
3. Open **Tilewise**. The one-screen "How to play" card explains the tile colours, hints, modes, extra puzzles, daily hub and where to find the sound and keyboard-height settings.

Requires **Android 8.0 (API 26) or newer**. Built and tested against Android 16 (API 36). Every release is signed with the same key, so installing a newer version over an older one keeps your progress.

## How Word Guess plays

- **Three moods under the title** — the three pills switch between **Easy** (4 letters), **Medium** (5 letters) and **Hard** (6 letters). Each mode has its own palette, keyboard, independent saved board and answer pool. Your draft, hint and current board in each mode are kept as you switch.
- **Six tries, duplicate-aware scoring** — exact matches are claimed first, then remaining letters are scored as present with duplicate letters counted correctly. Palettes: sage/honey/lavender for Easy, sage/honey/gray for Medium, coral/tan/charcoal for Hard.
- **Tactile feedback** — staggered tile-flip reveals, a row shake for "Not enough letters" or "Not in word list", a bounce on a winning row, press-scale keys and optional haptics. A full QWERTY keyboard sits at the bottom of the board (with physical keyboard support for letters, Enter and Backspace).
- **One hint per word** — tap the lightbulb in the top-left to reveal one letter in the row you are typing. The hinted tile gets a soft accent fill and a corner bulb badge; letters you type flow around it. Each new word restores the hint.
- **Free play** — endless random words from the curated answer pool, avoiding today's daily answer and your recent words. Finished boards show a persistent completion panel beneath the result overlay.

## Five more puzzles

![Tilewise — Hive, Ladder and Groups](docs/screenshots/puzzles-row.png)

Tap the title chevron on any game screen (or pick a card in the Daily hub) to switch puzzles. Each extra puzzle has **free play**, a **deterministic daily puzzle** and its own stats on the Insights → Puzzle shelf card.

| Mode | What you do | How you win | Bundled puzzles |
| --- | --- | --- | --- |
| **Hive** | Spell words from a six-cell honeycomb using the gold centre letter. 4 letters = 1 pt, 5 = 2 pts, 6 = 3 pts; a word using all six letters is a pangram (+6). | Reach **Solid** (60% of the curated max score) to solve; keep going for *Genius* (100%). Hints add the best unfound curated word once. | 40 honeycombs, each with 8–42 curated words |
| **Scramble** | Tap or type the shuffled letters into 4–6 letter words. Longer words score more. | Find the target count of words (60% of the curated set, at least 5) to solve; extra valid words and plurals still count. | 42 boards (34 six-letter, 8 five-letter) |
| **Ladder** | Climb from the start word to the target, changing exactly one letter on each rung. Valid rungs only; undo any time. | Land on the target within the 4–5 rung limit. One hint fills the next step along a shortest path. | 40 start → target ladders |
| **Groups** | Select four of 16 words that share a hidden link. Links include meanings, phrases, fill-in-the-blank and wordplay. | Clear all four categories before four mistakes. One-away feedback helps; one hint reveals the easiest remaining category. | 12 hand-written puzzles |
| **Swap** | Swap any two tiles on a 4×4 word square. Sage tiles are already home; dots beside each row/column confirm when that line is a real word. | Make all 8 lines (4 rows + 4 columns) valid words within 10 swaps. Stars are 3 ≤ par, 2 ≤ par+2, else 1. One hint swaps a tile home; reset restores the starting board. | 32 scrambled squares |

| Hive | Scramble | Ladder |
| --- | --- | --- |
| ![Hive](docs/screenshots/hive.png) | ![Scramble](docs/screenshots/scramble.png) | ![Ladder](docs/screenshots/ladder.png) |

| Groups | Swap | Result overlay |
| --- | --- | --- |
| ![Groups](docs/screenshots/groups.png) | ![Swap](docs/screenshots/swap.png) | ![A solved Groups puzzle](docs/screenshots/mini-result.png) |

### Why these five?

In December 2026 round-ups, the daily puzzles that consistently join Wordle at the top are **Connections**, **Spelling Bee**, **Waffle**, word **ladders** and **anagram/scramble** games. We built an original mode for each mechanic, adapted to Tilewise's 4–6 letter dictionary (for example, Hive uses six letters instead of seven so pangrams fit, and Swap uses a 4×4 word square). Alternatives such as Quordle, Strands, Semantle, Nerdle and Worldle were reviewed and deliberately left out for this release.

Read the full notes, design decisions and source links in [`docs/RESEARCH.md`](docs/RESEARCH.md).

## Puzzle of the Day & Word of the Day

![Puzzle of the Day, stats and word bank](docs/screenshots/insights-row.png)

The calendar icon opens **Puzzle of the Day**:

- **Word of the Day** — a deterministic, hand-picked six-letter word from a 48-word pool chosen for clear, evocative WordNet definitions, with part of speech, definition, date, mode tag and a Share button.
- **Word Guess dailies** — Easy, Medium and Hard cards showing solved/missed/in-progress status, guess counts and today's answer when missed.
- **More daily puzzles** — status cards for Hive, Scramble, Ladder, Groups and Swap. Tapping one resumes a live board, starts today's deterministic puzzle, or shows today's finished summary if it was completed earlier (with a shortcut to free play).
- **Combined streak and calendar** — the eight-segment progress strip shows every solved or finished daily; the daily streak counts any day with at least one solved daily puzzle (Word Guess or extra). The monthly calendar tints solved days, rings today, and shows four tiny dots per day: Word Guess Easy / Medium / Hard plus a sage dot for any extra puzzle solved.

All daily puzzles derive from a SHA-256 hash of the local date and puzzle id, so every device gets the same puzzles with no server. Everything resets at local midnight.

## Sounds & keyboard height

- **Keyboard height slider** — Settings → Gameplay & accessibility → **Keyboard height**. Drag from Compact (80%) to Tall (150%); the percentage, live key preview, percentage readout and one-tap Reset sit underneath. The slider snaps to 5% steps and is saved immediately. The same setting drives the Word Guess keyboard and the Hive, Scramble and Ladder keyboards through a shared `keyboardMetrics` calculation: board tiles and content areas resize to fit, and screens stay usable even at 150% on a 360 × 640 dp phone.
- **Sound effects** — six original WAVs generated by `tools/build_sounds.py`: `sfx_key`, `sfx_reveal`, `sfx_hint`, `sfx_error`, `sfx_win`, `sfx_lose` (96 KB total). Playback uses a small `SoundPool` wrapper (`audio/SoundEffects.kt`) that fails silently if audio is unavailable. The **Sound effects** toggle in Settings persists and mutes every screen; haptics remain a separate toggle.
- **Where sounds play** — keys and letter taps, accepted words and swaps, hint reveals, invalid input, win and loss chimes; haptic feedback is separate and also toggleable.

| Game switcher | Settings: sound + keyboard height | Tall keyboard (145%) on Hard |
| --- | --- | --- |
| ![Game switcher](docs/screenshots/game-switcher.png) | ![Settings keyboard controls](docs/screenshots/settings-keyboard.png) | ![Tall keyboard](docs/screenshots/hard-tall-keyboard.png) |

## Insights in detail

| Tab | What you get |
| --- | --- |
| **Stats** | Win-rate donut for Word Guess, daily streak with a 7-day strip, quick counters (played, solved, average guesses, hints used), guess distribution for All / Easy / Medium / Hard, a tappable per-mode summary, and the **Puzzle shelf** with played / solved % / streak / best score for Hive, Scramble, Ladder, Groups and Swap. |
| **Badges** | Twelve collectible badges with live progress bars: First Steps, Lucky One, Sharp Mind, Hat Trick, Triple Threat, Wordsmith, Hard Boiled, Unstoppable, Centurion, Daily Devotee, Week of Words and Daily Sweep. Daily badges count every solved daily puzzle, including the extra modes. |
| **Word bank** | Search all **28,637** accepted guesses and **19,684** definitions (3+ letters also searches definition text). Filter by *Playable* answers or *All words* and by 4/5/6 letters. Tap any word for its WordNet sense and whether it is a playable answer. |

| Result overlay | Daily hub | Badges | Puzzle shelf |
| --- | --- | --- | --- |
| ![Result overlay](docs/screenshots/result.png) | ![Daily hub](docs/screenshots/daily-dark.png) | ![Badges](docs/screenshots/badges.png) | ![Puzzle shelf](docs/screenshots/stats-shelf.png) |

More screenshots (light/dark, hint state, colour-blind markers, completion panel, compact 360 × 640 dp layouts) live in [`docs/screenshots/`](docs/screenshots).

## Word database

Everything is bundled in `app/src/main/assets/dictionary/` and loaded from local assets at runtime.

| Mode | Length | Accepted guesses | Curated answers | Notes |
| --- | --- | --- | --- | --- |
| **Easy** | 4 letters | 3,998 | **996** | Familiar everyday words |
| **Medium** | 5 letters | 8,892 | **1,249** | Common-to-mid frequency words |
| **Hard** | 6 letters | 15,747 | **1,436** | Broader, trickier vocabulary |
| **Total** | 4–6 letters | **28,637** | **3,681** | **19,684** definitions |

Additional offline packs live in `app/src/main/assets/puzzles/`: `hive.json` (40), `scramble.json` (42), `ladders.json` (40), `groups.json` (12) and `swaps.json` (32).

- **Accepted guesses** combine ENABLE1 and TWL06, filtered to 4–6 ASCII letters and screened against LDNOOBW plus a manual blocklist, so slurs and explicit terms are neither accepted nor shown.
- **Hidden answers** are a hand-reviewed subset: no regular inflections, proper nouns, brands or slurs, frequency-ranked with `wordfreq` Zipf scores and checked against a manual blocklist. Every answer is in its mode's accepted list and has a WordNet definition.
- **Hive and Scramble rules** accept every valid dictionary word that fits the letters; goals, ranks and hints are computed from the curated answer pools so they are always fair and achievable.
- **Word of the Day** comes from a curated 48-word pool; **Groups** is 12 hand-written category puzzles; **Swap** uses symmetric 4×4 word squares generated from curated four-letter answers; **Ladder** endpoints are curated answers and every hint path is found with BFS over the accepted four-letter dictionary.
- **Daily selection** uses the first four bytes of a SHA-256 digest of `"tilewise:<key>:<yyyy-mm-dd>"` modulo the pool size. Word Guess keeps its original keys, so 1.0 daily answers are unchanged.

Counts are frozen for v1.1.0 in [`app/src/main/assets/dictionary/meta.json`](app/src/main/assets/dictionary/meta.json).

### Rebuilding the data and assets

```bash
pip install -r tools/requirements.txt
python -m nltk.downloader wordnet
python tools/build_dictionary.py          # word lists + definitions + meta.json
python tools/build_puzzles.py             # hive / scramble / ladders / swaps / groups packs
python tools/build_sounds.py              # six synthesized WAV sound effects
python tools/make_docs_images.py          # README composites from Robolectric snapshots
```

The generated assets are committed, so normal Android builds need no Python or network.

## Privacy

- **No internet permission** is declared in the manifest. There is no telemetry, advertising, account or analytics SDK.
- Settings, statistics, badge timestamps, daily results, mini-game records, active boards and recently played words are stored in a private `SharedPreferences` file on the device (`tilewise_store`). Android's standard backup rules include that file so your progress can be restored on a new phone.
- Links to GitHub (source, sharing the app) open your browser explicitly — only when you tap them.
- **Reset all progress** in Settings clears stats, badges, daily history, mini-game stats and daily records, saved boards and recent words, while keeping your appearance, sound, haptics, colour-blind and keyboard-height preferences.

## Built with

- **Kotlin 2.2.21**, **Jetpack Compose** (BOM 2025.10.01) and **Material 3**, single-activity architecture.
- **AGP 8.13.2**, Gradle 8.14.3, JDK 17, compile/target SDK 36, minSdk 26.
- **Material Icons Extended**, R8 minification and resource shrinking for release.
- **Figtree** for UI and **Instrument Serif** for definitions (both SIL OFL 1.1).
- **Robolectric 4.16** with native graphics for unit, persistence, UI-flow and real screen-render screenshot tests.

### Project layout

```text
app/src/main/assets/
  dictionary/               valid_4/5/6.txt, answers_4/5/6.txt, definitions.tsv, meta.json
  puzzles/                  hive.json, scramble.json, ladders.json, groups.json, swaps.json
app/src/main/java/com/reewaaz/tilewise/
  MainActivity.kt           Edge-to-edge Compose host + splash screen
  audio/SoundEffects.kt     SoundPool wrapper, Sfx enum, LocalSounds
  core/
    GameModels.kt           GameMode, Guess, LetterMark, KeyPress, ActiveGame
    GameEngine.kt           Duplicate-aware scoring + keyboard colour priority
    DailyPuzzle.kt          Deterministic date/index hashing, Word of the Day pool
    Stats.kt                StatsBlock, GameStats, DailyResult, DailyMetrics
    Achievements.kt         Badge definitions, live progress, unlock timestamps
    WordRepository.kt       Asset dictionary loader (valid, answers, definitions, entries)
    MiniGames.kt            Hive, Scramble, Ladder, Groups, Swap engines + data classes
    PuzzleRepository.kt     JSON packs loader for the five extra puzzles
  data/GameStore.kt         SharedPreferences persistence (settings, stats, dailies, mini records)
  ui/
    TilewiseApp.kt          Theme, sound provider, screen transitions, root overlays
    TilewiseState.kt        Root state: navigation, stats, dailies, mini controllers, add-ons
    GameController.kt       Per-mode Word Guess state, input, hints, reveal/result flow
    MiniControllers.kt      Per-puzzle state holders for Hive, Scramble, Ladder, Groups, Swap
    Theme.kt                Figtree/Instrument Serif, light+dark palettes, mode moods
    Components.kt           Background glows, cards, buttons, overlay, keyboardMetrics
    GameScreen.kt           Word Guess board, keyboard, top bar, mode pills, completion panel
    HiveScrambleScreens.kt  Honeycomb + anagram screens
    LadderScreen.kt         Rung-based word ladder screen
    GroupsSwapScreens.kt    Category grouping and tile-swapping screens
    MiniGameCommon.kt       Shared mini-game scaffold, header, draft tiles, result overlay
    GameSwitcher.kt         Overlay for switching between all eight puzzle types
    DailyScreen.kt          Puzzle of the Day hub, Word of the Day, daily cards, calendar
    InsightsScreen.kt       Stats (with puzzle shelf), badges and searchable word-bank tabs
    SettingsScreen.kt       Theme, haptics, sounds, colour-blind assist, keyboard-height slider
    Dialogs.kt              Result overlay, how-to-play, word detail, licences, reset confirm
app/src/test/               149 unit, persistence, flow and screenshot tests
docs/                       RESEARCH.md and README screenshots
tools/                      Dictionary, puzzle pack, sound and docs image builders
scripts/                    Release automation (PowerShell + bash)
ci/android.yml              Optional GitHub Actions workflow template
release-notes/              GitHub Release bodies
```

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

**149 tests, 0 failures** (JUnit + Robolectric), including:

| Test class | Tests | What it covers |
| --- | --- | --- |
| `core.GameEngineTest` | 9 | Exact/present/absent scoring, duplicate letters, length validation, keyboard colour priority upgrades. |
| `core.DailyAndAchievementsTest` | 18 | Daily hash stability and spread, date helpers, stats blocks, daily streaks/sweeps, all badge thresholds, extra daily solved dates, stable unlock timestamps. |
| `MiniGamesTest` | 13 | Pack loading and determinism, Hive/Scramble/Ladder/Groups/Swap puzzle integrity, engine rules, scoring, hints, Word of the Day pool and generic daily hash. |
| `MiniControllerTest` | 8 | Full controller flows for all five extra puzzles: validation, hints, undo, mistakes, one-away, win/loss, stars, daily records, restart notice, combined streak and reset. |
| `WordRepositoryTest` | 8 | Bundled counts and metadata, list cleanliness/sorting/subset rules, definitions for all 3,681 answers, blocked terms, full library index. |
| `GameStoreTest` | 12 | Settings (including sound + keyboard-height clamping and persistence), stats/daily/badge/active-game round-trips, mini stats/daily round-trips, corrupted-JSON fallbacks, reset behaviour. |
| `TilewiseStateTest` | 21 | Typing/backspace/rejections, win and loss flows, hints, mode switching, process-restart persistence, daily rollover/reconstruction/sweep, free-word no-repeat, reset. |
| `AppFlowTest` | 12 | Real Compose flows: first-run tutorial, on-screen keyboard, hint, win/loss overlays, navigation, library search, daily hub, Word of the Day, game switcher, Hive submission, keyboard-height slider, sound toggle and reset confirmation. |
| `AppScreenshotTest` | 34 | Native-graphics renders of every screen and state at 411 × 891 dp into `app/build/snapshots/` — used to generate `docs/screenshots/`. |
| `SmallScreenScreenshotTest` | 14 | Compact 360 × 640 dp layout checks for Word Guess (including 150% keyboard), all five extra puzzles, overlays, Daily/Stats/Settings and the game switcher. |

Screenshots are real renders of the Compose UI via Robolectric's native graphics mode, not hand-made mockups. After a test run, regenerate the README images with `python tools/make_docs_images.py`.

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
- Sound effects and all five extra puzzles are original creations generated by the scripts in [`tools/`](tools) and the app's own dictionary.
- AndroidX, Jetpack Compose, Material 3, Material Icons and Kotlin under Apache 2.0.

Tilewise is an original implementation. It is not affiliated with, endorsed by, or connected to Wordle, The New York Times Company, Merriam-Webster, Waffle Studio, or any similar game or publication. Researched game names are trademarks of their respective owners and are referenced only for comparison in [`docs/RESEARCH.md`](docs/RESEARCH.md).
