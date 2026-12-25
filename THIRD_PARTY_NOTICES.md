# Third-party notices

Tilewise is built with open-source libraries, typefaces and lexical data. Thank you to their authors and maintainers.

## App code

Tilewise's source code is released under the MIT License (see `LICENSE`). Copyright 2026 Riwaj.

Tilewise is an original word-guessing game. It is not affiliated with, endorsed by, or connected to Wordle, The New York Times Company, or any similar game or publication.

## Word data

### Definitions — Princeton WordNet 3.0

`app/src/main/assets/dictionary/definitions.tsv` contains part-of-speech labels and definitions derived from **Princeton WordNet 3.0**.

WordNet 3.0 Copyright 2006 by Princeton University. All rights reserved. WordNet is distributed under the Princeton University WordNet license, reproduced in full in `licenses/WORDNET-3.0.txt`. That license requires the copyright notice and disclaimer to appear on all copies; this file and the bundled licence text satisfy that requirement. The definitions in the app are a transformed subset (one selected sense per word, normalised whitespace, upper-cased lookup keys) and remain under the WordNet licence.

- Project: https://wordnet.princeton.edu/

### Accepted words — ENABLE1 and TWL06

The accepted-guess lists (`valid_4.txt`, `valid_5.txt`, `valid_6.txt`) are built from the union of two long-standing English word-game lexicons, filtered to 4–6 letters and screened against an offensive-word blocklist:

- **ENABLE1** — the Enhanced North American Benchmark LExicon, as distributed in `dolph/dictionary` (https://github.com/dolph/dictionary).
- **TWL06** — the Tournament Word List (2006), as distributed in `redbo/scrabble` (https://github.com/redbo/scrabble).

Both are used here as sources of valid English words; no endorsement by their maintainers is implied.

### Answer curation — wordfreq

Candidate answers were ranked by English word frequency using **wordfreq** 3.1.1 (https://github.com/rspeer/wordfreq, Apache-2.0) and then filtered by part of speech, lemma/inflection rules, WordNet coverage, and a manually reviewed blocklist. wordfreq itself is not redistributed in this repository; only the resulting curated word lists are shipped.

### Offensive-word filtering — LDNOOBW

The profanity screen uses the English list from **LDNOOBW / List-of-Dirty-Naughty-Obscene-and-Otherwise-Bad-Words** (https://github.com/LDNOOBW/List-of-Dirty-Naughty-Obscene-and-Otherwise-Bad-Words), licensed under CC BY 4.0, combined with a manually maintained blocklist for inflections, slurs, explicit terms and proper names. The upstream list is not redistributed in this repository.

### Answer list

The curated answer pools (`answers_4.txt`, `answers_5.txt`, `answers_6.txt`) and the compiled dictionary assets in `app/src/main/assets/dictionary/` are original compilations produced by `tools/build_dictionary.py` from the sources above, with manual review. Counts are frozen for version 1.0.0 and recorded in `app/src/main/assets/dictionary/meta.json`.

## Typefaces — SIL Open Font License 1.1

- **Figtree** — © The Figtree Project Authors (https://github.com/erikdkennedy/figtree). Licence text: `licenses/OFL-figtree.txt`.
- **Instrument Serif** — © The Instrument Serif Project Authors (https://github.com/Instrument/instrument-serif). Licence text: `licenses/OFL-instrument_serif.txt`.

## Libraries

- **AndroidX / Jetpack Compose / Material 3 / Material Icons** — Android Open Source Project, Apache License 2.0.
- **Kotlin & kotlinx.coroutines** — JetBrains, Apache License 2.0.
- **Robolectric** (tests only) — MIT License.
- **JUnit 4** (tests only) — Eclipse Public License 1.0.
- **NLTK** (dictionary build tool only) — Apache License 2.0.

## Privacy

Tilewise declares no internet permission. It does not include analytics, advertising, account systems or remote telemetry. Settings, statistics, badge timestamps, daily history and saved boards are stored in the app's private `SharedPreferences` on the device and are included in Android's standard device backup unless the user disables backup.
