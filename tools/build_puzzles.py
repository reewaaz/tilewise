#!/usr/bin/env python3
"""Build the bundled puzzle packs for Tilewise's five extra games.

Outputs into app/src/main/assets/puzzles/:
  hive.json      6-letter Hive puzzles (center + 5 outer letters)
  scramble.json  6-letter (or 5-letter) anagram boards
  ladders.json   4-letter word ladders (shortest path 4-5 steps)
  swaps.json     4x4 symmetric word squares with a scrambled start
  groups.json    12 hand-written grouping puzzles (16 words, 4 categories)

Run: python tools/build_puzzles.py
"""
from __future__ import annotations

import collections
import itertools
import json
import random
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DICT = ROOT / "app" / "src" / "main" / "assets" / "dictionary"
OUT = ROOT / "app" / "src" / "main" / "assets" / "puzzles"


def load(name: str) -> list[str]:
    return (DICT / name).read_text(encoding="utf-8").split()


VALID = {n: load(f"valid_{n}.txt") for n in (4, 5, 6)}
ANSWERS = {n: load(f"answers_{n}.txt") for n in (4, 5, 6)}
ALL_VALID = [w for n in (4, 5, 6) for w in VALID[n]]
VALID_SETS = {n: set(VALID[n]) for n in (4, 5, 6)}


# --------------------------------------------------------------------------- hive

def build_hive() -> list[dict]:
    # Ranked words and goals come from the curated answer pools; the runtime game also
    # accepts every valid dictionary word the player finds.
    curated = [w for n in (4, 5, 6) for w in ANSWERS[n]]
    mask_words: dict[int, list[str]] = collections.defaultdict(list)
    word_masks: dict[str, int] = {}
    for w in curated:
        mask = 0
        for ch in set(w):
            mask |= 1 << (ord(ch) - 97)
        word_masks[w] = mask
        mask_words[mask].append(w)

    def score(w: str) -> int:
        pts = len(w) - 3
        if len(w) == 6 and len(set(w)) == 6:
            pts += 6
        return pts

    best_by_outer: dict[tuple[str, str], tuple] = {}
    for base in ANSWERS[6]:
        if len(set(base)) != 6:
            continue
        base_mask = word_masks[base]
        # collect valid words whose letters are a subset of base's six letters
        pool: list[str] = []
        submask = base_mask
        while submask:
            pool.extend(mask_words.get(submask, ()))
            submask = (submask - 1) & base_mask
        pool = [w for w in pool if 4 <= len(w) <= 6]
        if not any(len(w) == 6 and word_masks[w] == base_mask for w in pool):
            continue
        letters = sorted(set(base))
        for center in letters:
            words = [w for w in pool if center in w]
            if len(words) < 8:
                continue
            outer = "".join(sorted(set(letters) - {center}))
            key = (center, outer)
            total = sum(score(w) for w in words)
            candidate = (len(words), total, center, outer, sorted(words))
            if key not in best_by_outer or (candidate[0], candidate[1]) > (best_by_outer[key][0], best_by_outer[key][1]):
                best_by_outer[key] = candidate

    candidates = [c for c in best_by_outer.values() if 8 <= c[0] <= 42]
    # Keep puzzles readable: around 12-24 curated words, with a mix of scores.
    candidates.sort(key=lambda c: (abs(c[0] - 16), -c[1]))
    picked: list[dict] = []
    used_outer: set[str] = set()
    used_centers: collections.Counter[str] = collections.Counter()
    for count, total, center, outer, words in candidates:
        if outer in used_outer or used_centers[center] >= 6:
            continue
        used_outer.add(outer)
        used_centers[center] += 1
        picked.append({"center": center, "outer": list(outer), "wordCount": count, "maxScore": total})
        if len(picked) >= 40:
            break
    return picked


# ----------------------------------------------------------------------- scramble

def build_scramble() -> list[dict]:
    curated = [w for n in (4, 5, 6) for w in ANSWERS[n]]
    anagrams: dict[str, list[str]] = collections.defaultdict(list)
    for w in curated:
        anagrams["".join(sorted(w))].append(w)

    candidates = []
    seen_letters: set[str] = set()
    rng = random.Random(20261226)
    bases = ANSWERS[6] + ANSWERS[5]
    for base in bases:
        sorted_base = "".join(sorted(base))
        if sorted_base in seen_letters:
            continue
        words: set[str] = set()
        n = len(base)
        for k in range(4, n + 1):
            for combo in set(itertools.combinations(sorted_base, k)):
                for w in anagrams.get("".join(combo), ()):
                    words.add(w)
        if base not in words:
            continue
        if 7 <= len(words) <= 22 and len(set(base)) >= 5:
            seen_letters.add(sorted_base)
            letters = list(sorted_base)
            rng.shuffle(letters)
            candidates.append({"letters": "".join(letters), "wordCount": len(words), "base": base})
    six = [c for c in candidates if len(c["letters"]) == 6]
    five = [c for c in candidates if len(c["letters"]) == 5]
    rng.shuffle(six)
    rng.shuffle(five)
    picked = six[:34] + five[:8]
    rng.shuffle(picked)
    return picked


# ------------------------------------------------------------------------- ladder

def build_ladders() -> list[dict]:
    words = ANSWERS[4]
    wset = set(words)
    patterns: dict[str, list[str]] = collections.defaultdict(list)
    for w in words:
        for i in range(4):
            patterns[w[:i] + "*" + w[i + 1 :]].append(w)
    adj: dict[str, set[str]] = {w: set() for w in words}
    for group in patterns.values():
        for a in group:
            for b in group:
                if a != b:
                    adj[a].add(b)

    def bfs(start: str) -> dict[str, int]:
        dist = {start: 0}
        q = collections.deque([start])
        while q:
            u = q.popleft()
            if dist[u] >= 5:
                continue
            for v in adj[u]:
                if v not in dist:
                    dist[v] = dist[u] + 1
                    q.append(v)
        return dist

    pairs: list[tuple[int, str, str]] = []
    rng = random.Random(1122)
    starts = words[:]
    rng.shuffle(starts)
    for s in starts:
        dist = bfs(s)
        far = [(d, t) for t, d in dist.items() if d in (4, 5) and t != s]
        rng.shuffle(far)
        for d, t in far[:6]:
            pairs.append((d, s, t))
    # Spread across step counts, keeping every start and target unique.
    rng.shuffle(pairs)
    picked: list[dict] = []
    used_starts: set[str] = set()
    used_targets: set[str] = set()
    for wanted_steps, quota in ((4, 22), (5, 18)):
        added = 0
        for d, s, t in pairs:
            if d != wanted_steps or s in used_starts or t in used_targets:
                continue
            used_starts.add(s)
            used_targets.add(t)
            picked.append({"start": s, "target": t, "steps": d})
            added += 1
            if added >= quota:
                break
    picked.sort(key=lambda p: (p["steps"], p["start"]))
    return picked


# --------------------------------------------------------------------------- swap

def build_swaps() -> list[dict]:
    words = ANSWERS[4]
    by_prefix: dict[str, list[str]] = collections.defaultdict(list)
    for w in words:
        for i in range(1, 4):
            by_prefix[w[:i]].append(w)
    squares: list[tuple[str, str, str, str]] = []
    for w0 in words:
        for w1 in by_prefix.get(w0[1], ()):
            if w1 == w0:
                continue
            for w2 in by_prefix.get(w0[2] + w1[2], ()):
                if w2 in (w0, w1):
                    continue
                for w3 in by_prefix.get(w0[3] + w1[3] + w2[3], ()):
                    if w3 in (w0, w1, w2):
                        continue
                    squares.append((w0, w1, w2, w3))
    rng = random.Random(4455)
    rng.shuffle(squares)

    valid4 = VALID_SETS[4]

    def valid_lines(grid: list[str]) -> int:
        count = 0
        for r in range(4):
            if "".join(grid[r * 4 : r * 4 + 4]) in valid4:
                count += 1
        for c in range(4):
            if "".join(grid[r * 4 + c] for r in range(4)) in valid4:
                count += 1
        return count

    picked: list[dict] = []
    seen_sets: set[frozenset[str]] = set()
    for ws in squares:
        if frozenset(ws) in seen_sets:
            continue
        solution_chars = list("".join(ws))
        ok = False
        for _attempt in range(30):
            par = rng.choice([5, 6, 7])
            grid = solution_chars[:]
            for _ in range(par):
                for _try in range(20):
                    i, j = rng.sample(range(16), 2)
                    if grid[i] != grid[j]:
                        grid[i], grid[j] = grid[j], grid[i]
                        break
            if grid != solution_chars and valid_lines(grid) <= 5:
                ok = True
                break
        if not ok:
            continue
        seen_sets.add(frozenset(ws))
        picked.append(
            {
                "solution": list(ws),
                "initial": "".join(grid),
                "par": par,
                "maxSwaps": 10,
            }
        )
        if len(picked) >= 32:
            break
    return picked


# ------------------------------------------------------------------------- groups

GROUP_PUZZLES = [
    {
        "id": "sunrise-table",
        "categories": [
            {"name": "Breakfast drinks", "words": ["COFFEE", "JUICE", "SMOOTHIE", "TEA"]},
            {"name": "Things with pages", "words": ["BOOK", "CALENDAR", "DIARY", "PASSPORT"]},
            {"name": "___ light", "words": ["MOON", "STAR", "STREET", "SUN"]},
            {"name": "Beans", "words": ["KIDNEY", "LIMA", "MUNG", "PINTO"]},
        ],
    },
    {
        "id": "tree-house-table",
        "categories": [
            {"name": "Parts of a tree", "words": ["BRANCH", "LEAF", "ROOT", "TRUNK"]},
            {"name": "Tree ___", "words": ["FROG", "HOUSE", "LINE", "TOP"]},
            {"name": "Screen sights", "words": ["CURSOR", "ICON", "MENU", "WINDOW"]},
            {"name": "Apple varieties", "words": ["BRAEBURN", "FUJI", "GALA", "JAZZ"]},
        ],
    },
    {
        "id": "game-night-table",
        "categories": [
            {"name": "Classic tabletop games", "words": ["BACKGAMMON", "CHECKERS", "CHESS", "DOMINOES"]},
            {"name": "Chess pieces", "words": ["BISHOP", "KNIGHT", "PAWN", "ROOK"]},
            {"name": "Cheerful", "words": ["GLAD", "HAPPY", "MERRY", "SUNNY"]},
            {"name": "Things with keys", "words": ["KEYBOARD", "LOCK", "MAP", "PIANO"]},
        ],
    },
    {
        "id": "kitchen-table",
        "categories": [
            {"name": "Ways to cook", "words": ["BAKE", "BOIL", "FRY", "ROAST"]},
            {"name": "Kitchen utensils", "words": ["LADLE", "SPATULA", "TONGS", "WHISK"]},
            {"name": "Citrus fruits", "words": ["GRAPEFRUIT", "LEMON", "LIME", "ORANGE"]},
            {"name": "___ cake", "words": ["CHEESE", "CUP", "PAN", "SHORT"]},
        ],
    },
    {
        "id": "travel-table",
        "categories": [
            {"name": "Modes of transport", "words": ["BUS", "FERRY", "PLANE", "TRAIN"]},
            {"name": "Travel essentials", "words": ["ADAPTER", "CAMERA", "PASSPORT", "TICKET"]},
            {"name": "Airport areas", "words": ["GATE", "HANGAR", "RUNWAY", "TERMINAL"]},
            {"name": "Sea ___", "words": ["FOOD", "HORSE", "SHELL", "SIDE"]},
        ],
    },
    {
        "id": "music-table",
        "categories": [
            {"name": "Musical instruments", "words": ["DRUM", "FLUTE", "PIANO", "VIOLIN"]},
            {"name": "___ note", "words": ["BLUE", "FOOT", "KEY", "SIDE"]},
            {"name": "Music genres", "words": ["BLUES", "FOLK", "JAZZ", "TECHNO"]},
            {"name": "Band members", "words": ["BASSIST", "DRUMMER", "GUITARIST", "SINGER"]},
        ],
    },
    {
        "id": "wellbeing-table",
        "categories": [
            {"name": "Organs", "words": ["HEART", "KIDNEY", "LIVER", "LUNG"]},
            {"name": "Cold symptoms", "words": ["COUGH", "FEVER", "SNEEZE", "SNIFFLES"]},
            {"name": "Words starting with SUN", "words": ["BURN", "FLOWER", "GLASSES", "RISE"]},
            {"name": "___ ache", "words": ["BACK", "EAR", "HEAD", "TOOTH"]},
        ],
    },
    {
        "id": "home-table",
        "categories": [
            {"name": "Furniture", "words": ["CHAIR", "SHELF", "SOFA", "TABLE"]},
            {"name": "Household appliances", "words": ["BLENDER", "FRIDGE", "OVEN", "TOASTER"]},
            {"name": "Things that ring", "words": ["ALARM", "BELL", "PHONE", "TIMER"]},
            {"name": "___ room", "words": ["BATH", "BED", "CLASS", "LIVING"]},
        ],
    },
    {
        "id": "palette-table",
        "categories": [
            {"name": "Shades of red", "words": ["CRIMSON", "MAROON", "RUBY", "SCARLET"]},
            {"name": "Shades of blue", "words": ["AZURE", "COBALT", "NAVY", "TEAL"]},
            {"name": "___ berry", "words": ["BLACK", "BLUE", "RASP", "STRAW"]},
            {"name": "Things that are yellow", "words": ["BANANA", "CANARY", "LEMON", "SUNFLOWER"]},
        ],
    },
    {
        "id": "outdoors-table",
        "categories": [
            {"name": "Camping gear", "words": ["BACKPACK", "COMPASS", "LANTERN", "TENT"]},
            {"name": "Weather words", "words": ["BREEZE", "DRIZZLE", "FROST", "THUNDER"]},
            {"name": "Beach finds", "words": ["PEBBLE", "SAND", "SEAWEED", "SHELL"]},
            {"name": "___ fall", "words": ["NIGHT", "RAIN", "SNOW", "WATER"]},
        ],
    },
    {
        "id": "wildlife-table",
        "categories": [
            {"name": "Animals with stripes", "words": ["CHIPMUNK", "SKUNK", "TIGER", "ZEBRA"]},
            {"name": "Marsupials", "words": ["KANGAROO", "KOALA", "OPOSSUM", "WOMBAT"]},
            {"name": "___ fish", "words": ["GOLD", "JELLY", "SHELL", "STAR"]},
            {"name": "Baby animals", "words": ["CALF", "FOAL", "KITTEN", "PUPPY"]},
        ],
    },
    {
        "id": "school-table",
        "categories": [
            {"name": "School subjects", "words": ["ART", "HISTORY", "MUSIC", "SCIENCE"]},
            {"name": "Pencil-case items", "words": ["ERASER", "PENCIL", "RULER", "SHARPENER"]},
            {"name": "___ book", "words": ["NOTE", "TEXT", "WORK", "YEAR"]},
            {"name": "Kinds of books", "words": ["ATLAS", "BIOGRAPHY", "MYSTERY", "NOVEL"]},
        ],
    },
]


def build_groups() -> list[dict]:
    result = []
    for p_index, puzzle in enumerate(GROUP_PUZZLES):
        words = [w for cat in puzzle["categories"] for w in cat["words"]]
        assert len(words) == 16, f"{puzzle['id']}: expected 16 words, got {len(words)}"
        assert len(set(words)) == 16, f"{puzzle['id']}: duplicate words"
        assert len(puzzle["categories"]) == 4
        for cat in puzzle["categories"]:
            assert len(cat["words"]) == 4, f"{puzzle['id']}: category {cat['name']} does not have 4 words"
        rng = random.Random(1000 + p_index)
        board = words[:]
        rng.shuffle(board)
        result.append(
            {
                "id": puzzle["id"],
                "board": board,
                "categories": [
                    {"name": cat["name"], "words": cat["words"], "difficulty": d}
                    for d, cat in enumerate(puzzle["categories"])
                ],
            }
        )
    return result


def main() -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    packs = {
        "hive.json": build_hive(),
        "scramble.json": build_scramble(),
        "ladders.json": build_ladders(),
        "swaps.json": build_swaps(),
        "groups.json": build_groups(),
    }
    for name, data in packs.items():
        (OUT / name).write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8", newline="\n")
        print(f"{name}: {len(data)} puzzles")
    print("Hive sample:", packs["hive.json"][:3])
    print("Scramble sample:", packs["scramble.json"][:3])
    print("Ladder sample:", packs["ladders.json"][:4])
    print("Swap sample:", packs["swaps.json"][:2])


if __name__ == "__main__":
    main()
