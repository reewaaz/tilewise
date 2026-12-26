# Research notes — five games like Wordle (December 2026)

Tilewise 1.0 shipped one format: Word Guess in three lengths. For 1.1 we looked at what players of Wordle-style daily puzzles actually play next, then built **five original modes** that cover five different mechanics.

Research was done on **26 December 2026** from the sources listed at the bottom. Game names and mechanics belong to their makers; Tilewise's implementations, names, puzzles, art and code are original and contain no assets or code from those games.

## What the research said

Across 2026 round-ups of Wordle alternatives, a few formats keep appearing at the top:

| Format | Who makes it | Why players like it | Typical daily shape |
| --- | --- | --- | --- |
| **Connections** | The New York Times | Word association and lateral thinking instead of spelling | 16 words, 4 hidden groups of 4, 4 mistakes allowed |
| **Spelling Bee** | The New York Times | A hive of letters with one required centre letter; hunting for words and the pangram | 7 letters, words of 4+ letters, centre required, all 7 letters = pangram; ranks from Beginner to Genius |
| **Waffle** | Waffle Studio | Every letter is already on the board; it is a logic swap puzzle wearing Wordle's colours | 5×5 grid of crossing words, 15 swaps, green/yellow feedback |
| **Word ladders** | Classic puzzle format (widely listed in 2026 round-ups) | One-letter-at-a-time transformation from a start word to a target word | Shortest chain of real words, usually 4–6 steps |
| **Word scramble / anagrams** | Classic format (Text Twist / Wordscapes lineage) | Unscrambling letters into as many words as possible; easy to pick up | Shuffled letters, find valid words of 4+ letters, longer words score more |
| Quordle / Octordle / Dordle | Merriam-Webster / indie | More boards at once with shared guesses | 4, 8 or 2 boards; 9, 13 or 7 guesses |
| Strands | The New York Times | Themed word search with a board-spanning spangram | Letter grid, find theme words + spangram |
| Semantle / Contexto | Indie | Guess a word by meaning, not letters | Similarity score per guess |
| Nerdle | Nerdle | Wordle logic applied to arithmetic equations | 8-character equation grid |
| Worldle | Teuteuf Games | Wordle logic applied to country shapes | Map silhouette + direction/distance hints |

Sources such as [Tickle](https://tickle.io/blog/games-like-wordle), [Speculative Chic](https://speculativechic.com/games-like-wordle), [WordleList](https://wordlelist.com/wordle-alternatives), [How To Video Game](https://howtovideogame.com/best-games-like-wordle) and the [NYT insider piece on how Spelling Bee words are chosen](https://www.nytimes.com/2026/08/05/insider/games-language-wordle-crossplay-spelling-bee.html) all place Connections, Spelling Bee and Waffle at or near the top of the category, with word ladders and anagram games as the evergreen classics.

## What we chose for Tilewise 1.1

We picked the five formats that fit Tilewise's existing **4–6 letter offline dictionary** and add genuinely different things to do with words, without building a second six-guess Wordle clone.

| Tilewise mode | Researched inspiration | Our original adaptation | Daily + free play |
| --- | --- | --- | --- |
| **Hive** | Spelling Bee | **Six-letter honeycomb** (one gold centre + five outer letters) instead of seven, so pangrams fit our 4–6 letter dictionary. Words need the centre letter; 4-letter = 1 pt, 5 = 2 pts, 6 = 3 pts, pangram (all six letters) = +6 pts. Curated words set the goal at **Solid** (60% of max score); keep going for **Genius** (100%). Every accepted word counts. | 40 puzzles, deterministic daily index + endless free play |
| **Scramble** | Word Scramble / Text Twist | A shuffled **5- or 6-letter board**; find words of 4+ letters using only those letter tiles. Points grow with length; the goal is 60% of the curated word list (minimum 5), with extra valid words and plurals still accepted. | 42 boards, daily + free play |
| **Ladder** | Word Ladder | Curated 4-letter **start → target** pairs at 4–5 steps. Type a valid word that changes exactly one letter each rung; undo freely; the lightbulb fills the next step along a shortest path (once per puzzle). | 40 ladders, daily + free play |
| **Groups** | Connections | **12 hand-written puzzles**, 16 words, four categories of four, four mistakes allowed. One-away feedback, shuffle, and a one-time hint that reveals the easiest remaining category. Categories range from straightforward sets to fill-in-the-blank wordplay. | 12 puzzles, daily + free play |
| **Swap** | Waffle | **4×4 symmetric word squares** (four words that read the same across and down, 8 valid lines in total). Tiles start scrambled 5–7 swaps from home; you get 10 swaps. Sage tiles mark home positions, dots on the right/bottom confirm which lines are currently real words. One hint swaps a tile home; reset keeps the board; 1–3 stars by par. | 32 square boards, daily + free play |

### Why these five and not Quordle, Strands, Nerdle or Worldle?

- **Quordle / Octordle** multiplies the same six-guess board; we wanted more variety, and Tilewise already has three independent Word Guess boards. (A multi-board mode is a good future idea.)
- **Strands** needs a hand-built themed letter grid and spangram for every day; it is a larger content pipeline than the five modes chosen.
- **Semantle / Contexto** need a semantic-similarity model and a much larger embedding-heavy build; it would break the 2 MB offline APK goal.
- **Nerdle** and **Worldle** leave words behind. Tilewise is a word game; Hive, Scramble, Ladder, Groups and Swap all stay inside the dictionary and WordNet definitions we already ship.

## How the modes fit the rest of the app

- **Game switcher** — tap the title (with the little chevron) on any game screen to jump between Word Guess's three lengths and the five new puzzles. Each keeps its own live board, and the five typing puzzles reuse the same resizable on-screen keyboard.
- **Puzzle of the Day** — the calendar icon now opens a hub with **eight daily puzzles** (3 Word Guess + 5 extra), a deterministic **Word of the Day** with its WordNet definition and a share button, daily status cards, a combined daily streak and a monthly calendar that marks solved days and which modes were solved.
- **Puzzle shelf** — the Stats tab gained per-puzzle counters (played, win %, streak, best score) for Hive, Scramble, Ladder, Groups and Swap.
- **Daily streak and badges** — solving any daily puzzle (including the five extra ones) counts toward the daily streak and the Daily Devotee / Week of Words badges.
- **Sound** — original synthesized tones (`tools/build_sounds.py`) for keys, reveals, hints, errors, wins and losses, toggleable in Settings.
- **Keyboard height** — a custom slider in Settings resizes the shared typing keyboard from 80% to 150%; Word Guess boards and the extra typing puzzles reflow automatically.

## Sources (accessed 26 December 2026)

- [Games Like Wordle: 15 Daily Puzzles to Try in 2026 — Speculative Chic](https://speculativechic.com/games-like-wordle)
- [Games Like Wordle: The Best Free Ones, Ads Checked (2026) — Tickle](https://tickle.io/blog/games-like-wordle)
- [Games Like Wordle: 8 Daily Word Puzzles to Play Next — Lingo Ladders](https://lingoladders.com/news/games-like-wordle)
- [Games Like Wordle: 20 Best Wordle Alternatives — WordleList](https://wordlelist.com/wordle-alternatives)
- [20 Best Games Like Wordle (2026) — How To Video Game](https://howtovideogame.com/best-games-like-wordle)
- [Games Like Wordle (2026): The Best Wordle Alternatives — WordleList](https://wordlelist.com/wordle-alternatives)
- [The 10 Best Browser Word Games to Play Free in 2026 — Dinogame](https://dinogame.gg/blog/best-browser-word-games-2026)
- [How Words Are Chosen for NYT Games (Spelling Bee) — The New York Times, 5 Aug 2026](https://www.nytimes.com/2026/08/05/insider/games-language-wordle-crossplay-spelling-bee.html)
- Official destinations referenced for mechanics: [Waffle](https://wafflegame.net/), [Connections](https://www.nytimes.com/games/connections), [Quordle](https://www.merriam-webster.com/games/quordle/), [Spelling Bee](https://www.nytimes.com/games/spelling-bee).
