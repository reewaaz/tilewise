#!/usr/bin/env python3
"""Build the bundled Tilewise word database.

Outputs (into app/src/main/assets/dictionary):
  valid_4.txt, valid_5.txt, valid_6.txt     every accepted guess, sorted A-Z
  answers_4.txt, answers_5.txt, answers_6.txt  curated puzzle answers, sorted A-Z
  definitions.tsv                            word<TAB>part of speech<TAB>definition
  meta.json                                  counts, thresholds and sources

Sources
-------
* ENABLE1 (dolph/dictionary) and TWL06 (redbo/scrabble) word-game lexicons, combined
  so that accepted guesses cover everyday English plus common inflections.
* LDNOOBW English list, used to keep slurs / explicit words out of the game.
* wordfreq (Zipf frequency) used to rank candidate answers by how familiar they are.
* Princeton WordNet 3.0 (via NLTK) for definitions and lemma / inflection checks.

Answer pools are deliberately conservative: only uninflected, non-offensive,
non-proper-noun words above a frequency floor, then reviewed against a manual
blocklist. Every answer is guaranteed to be present in its mode's valid list.

Usage:
  python tools/build_dictionary.py [--cache DIR] [--out DIR]
Requires: pip install wordfreq nltk && python -m nltk.downloader wordnet
"""
from __future__ import annotations

import argparse
import collections
import datetime as dt
import json
import os
import re
import sys
import urllib.request
from pathlib import Path

from nltk.corpus import wordnet as wn
from wordfreq import zipf_frequency

ROOT = Path(__file__).resolve().parent.parent
DEFAULT_OUT = ROOT / "app" / "src" / "main" / "assets" / "dictionary"
LENGTHS = (4, 5, 6)

# Easy = very familiar 4-letter words, Medium = familiar 5-letter words,
# Hard = less common 6-letter words. Frequencies are Zipf scores.
THRESHOLDS = {4: 3.30, 5: 3.20, 6: 3.20}

SOURCES = {
    "enable1.txt": "https://raw.githubusercontent.com/dolph/dictionary/master/enable1.txt",
    "twl06.txt": "https://raw.githubusercontent.com/redbo/scrabble/master/dictionary.txt",
    "profanity_en.txt": "https://raw.githubusercontent.com/LDNOOBW/List-of-Dirty-Naughty-Obscene-and-Otherwise-Bad-Words/master/en",
}

# Words that are grammatical glue, numbers, abbreviations, interjections or
# otherwise poor hidden answers, even though they are valid guesses.
FUNCTION_WORDS = set(
    """
    have will just more some also only over then well said much most very even
    here many such both each must ever away once less thus yeah okay cant wont
    none info anti semi mini auto about there other after still never while
    every three under again might whole maybe least often quite along above
    eight seven twice fifth sixth third forty fifty sixty eighty fully truly
    really simply easily highly nearly widely newly badly sadly oddly likely
    rarely lately merely barely hardly mostly surely fairly deeply openly
    freely nicely purely gently warmly yearly hourly lastly firstly before
    around always better little please second enough though within thanks
    become almost either rather across amount turned recent except moving
    nearly beyond nobody anyway anyhow apiece awhile hereby herein indeed
    unlike first sorry below ahead extra worse prior upper inner outer forth
    hence alike aside apart being means women
    one two three four five six seven eight nine zero eleven twelve twenty
    thirty forty fifty sixty seventy eighty ninety fourth fifth sixth seventh
    eighth ninth tenth
    """.split()
)

# Inflected forms that are commonly used as standalone words and make good answers.
KEEP_ING = {
    "building", "morning", "evening", "ceiling", "wedding", "pudding", "herring",
    "darling", "feeling", "meaning", "painting", "clothing", "sibling", "earring",
    "thing", "nothing", "something", "anything", "everything", "king", "ring",
    "sing", "wing", "bring", "spring", "string", "swing", "sting", "fling",
    "cling", "sling", "wring", "ding", "ping", "zing", "being",
}
KEEP_ED = {
    "wicked", "sacred", "naked", "rugged", "jagged", "crooked", "learned",
    "blessed", "beloved", "ragged", "aged", "hundred", "kindred",
}
KEEP_S = {
    "news", "maths", "pants", "jeans", "shorts", "stairs", "briefs", "riches",
    "wages", "means", "series", "species", "clothes", "glasses", "thanks",
    "odds", "goods", "always", "perhaps", "across", "unless", "towards",
    "besides", "whereas", "indoors", "outdoors", "upstairs", "downstairs",
    "headquarters", "premises", "outskirts", "savings", "belongings",
    "whereabouts", "surroundings", "nonetheless", "nevertheless", "regardless",
}
KEEP_ER = {
    "better", "worst", "best", "elder", "former", "latter", "inner", "outer",
    "upper", "lower", "other", "another", "prior", "major", "minor", "senior",
    "junior", "master", "mister", "sister", "mother", "father", "brother",
    "water", "paper", "letter", "matter", "flower", "finger", "winter",
    "summer", "river", "tiger", "under", "over", "never", "ever", "after",
    "enter", "offer", "order", "power", "tower", "cover", "hover", "lover",
    "mover", "corner", "barber", "member", "number", "lumber", "timber",
    "chamber", "cancer", "danger", "hunger", "anger", "ginger", "silver",
    "shelter", "shoulder", "whisper", "temper", "proper", "super", "supper",
    "pepper", "copper", "slipper", "muster", "foster", "poster", "roster",
    "cluster", "blister", "chapter", "computer", "theater", "theatre",
    "weather", "feather", "leather", "whether", "either", "neither", "rather",
    "gather", "bother", "farther", "further", "oyster", "lobster", "hamster",
    "monster", "register", "character",
}
LY_KEEP = {
    "family", "supply", "reply", "ally", "rally", "tally", "belly", "jelly",
    "holly", "dolly", "folly", "bully", "sally", "hilly", "curly", "surly",
    "burly", "lovely", "lonely", "lively", "deadly", "costly", "early", "only",
    "friendly", "likely", "orderly", "elderly", "assembly", "anomaly",
    "monopoly", "butterfly", "firefly", "gadfly", "housefly", "mayfly",
}

# Manual review: family-friendly, non-proper answers only.
# This list is intentionally conservative: it removes slurs, explicit or crude
# terms, common first names / places / brands, and a few words that make weak
# puzzles even though they remain valid guesses.
BLOCKED_ANSWERS = set(
    """
    about above abuse abuser addict airbus alaska alps alpha amazon amen amir
    anna anon apollo arabic arson asses autism baba babe bach bailey barker
    basque batman beck been benny berlin beth beta billy blah bloke booby booty
    bosom brad bravo brent brazil brit brits broken buddha burke burton butch
    caesar cain calif cancer carter centre chad chang chico china cisco cole
    comte condom congo corrie costa crappy crap crotch crore cupid cyprus
    dalton damn danish daphne davy deacon decker dell demo devon dexter dong
    donna dope douche draper duff dyke emery emmy erica exec fanny fart fatty
    feces fella fetus fitch fowler french fuck fucker gaga gamma geneva german
    gibson ghetto gone graham greek groin guinea gypsy hades hakeem hank harper
    harry hector hell heller heroin hoover howe hubby idiot imam info intro
    japan java jeep jenny jerry jesuit jihad jimmy john johnny jones jordan
    joseph josh judas kaiser kappa kent kill kirk kris lama latino leone levant
    lewis lima ling lite logan luna lulu macho madras mafia mike miller missy
    momma monte moron morris morse murphy nancy napa nazi nelson newton noel
    omega opium palmer para paris parker pasha patty peter phoebe pimp piss
    poop prick prof prom psalm psycho pubic pussy quad queer rabbi racism
    racist randy retard rick ridley riley rolf romans romeo rudd ruth sabine
    sally saul scot scots scotch seaman seamen seneca sept serge sexist sexes
    sharia shawn shaw sheikh shiva sissy slave slay slut smack smith sperm spic
    stella swede swiss takin tammy tate tech teddy terry tesla thou thug tinder
    toby toledo torah tory tramp trey troy tucker turk twain ulster urine venus
    vicar viva vodka wanker warsaw weber weed welch whiff wight wiener yahoo
    yang yank yogi
    """.split()
)

# A handful of irregular past / participle forms that make weak hidden answers.
# (They all stay valid as guesses.)
WEAK_INFLECTIONS = set(
    """
    been began begun blew blown bore borne bought broke broken brought built
    burnt came caught chose chosen dealt did done drank drawn dreamt drew drove
    drunk eaten fallen fell felt flew flown forbade forgotten forgot froze
    frozen gave gotten grew grown heard held hid hidden knew known laid lain
    leapt lent lay led left lost meant paid rose sang sank sat saw seen sent
    shook shone shot shown slept slid sold sought spoke spoken spent spoke
    stole stolen stood struck stuck sung sunk swam swept swore sworn taken
    taught threw thrown told took tore torn thought woke wore worn woven wrote
    bought brought caught fought gotten thrown ran rang rose came
    """.split()
)
# Irregular plurals and a few extra weak forms.
EXTRA_BLOCKS = set(
    """
    feet mice geese teeth women children
    bong dumb lame lust coca coco conn maya
    bobby booze chevy dutch henry louis lupus lymph mummy palsy papal polio
    potty quasi snuck stung swung flung texas trump tweed ultra wacky worst
    quid berg pong ting ditto lefty pinky fetal contra
    dishes echoes heroes inches losses messes misses pushes rushes wishes washes
    lashes crises biases legged linden madden magnum manila martin mercer
    merlin methyl mickey mister murder ninety oxford panama polish pseudo
    saliva sherry sierra sinner sooner soviet stupid surrey techno thorpe
    uterus vulgar killer
    """.split()
)
BLOCKED_ANSWERS |= EXTRA_BLOCKS
BLOCKED_ANSWERS |= WEAK_INFLECTIONS

BLOCKED_BY_LENGTH = {
    4: """
        felt fell held lent sent sold told took gave woke wore worn torn
        tore blew drew grew fled flew slid sang sank sung sunk swam
        arse bach beth blah brad cain chad chap coke cole comp crap deco dong
        dope dork duff dyke emmy emir expo fiat gaga gore grad gran hank hell
        homo howe hype imam jeep jerk jock joss junk khan kill lama laws lewd
        limo lulu mack marc mara matt mayo memo meth mick midi mike milo mina
        mods mojo mono napa nazi ness nick noel oral para pimp ping piss poop
        prep prof prom punk quad raja rand ruth scum sept shah shaw shay shiv
        spec stab sync tate thou thug tons trey turd turk viva wank weed weir
        whit wits yang yank
        anal anus bitch cock coon cunt dick dildo fags fuck homo kike porn
        rape shag slut spic twat
    """.split(),
    5: """
        abort after alpha anime asses bailey belle benny bible bloke booby booty
        bosom bowel boxes bravo brent brits burke buses calif caste chang chico
        chile china cisco colon comfy congo costa crore daddy devil devon dummy
        eaten elder erect erica feces fella fitch foxes fries gases geese gemma
        greek gypsy hades hairy hogan hubby idiot inter intro jenny jerry jihad
        judas junta kappa kraft leone lewis lynch mafia maria mason maths mecca
        mamma momma mommy monte moron morse naked nancy nasty omega opium paddy
        patty perry prima prick psalm pubic queer rabbi randy riley roman romeo
        sally sassy scots seaman serge sexes shawn shiva sigma siren sissy slain
        silva smack sonny sperm stein stink swede swiss takin tammy teddy terry
        tesla thigh torah tramp tummy twain urine venus vicar vodka vomit weber
        welsh whack wight yahoo
        blown broke chose drove eaten flown given grown known risen shook shown
        slept spent spoke stood stole swept sworn threw woke woven wrote
    """.split(),
    6: """
        abuser addict afghan airbus alaska alumni amazon apache apollo arabic
        arches arson asses autism bailey basque batman beaten bennet biases
        bitten bonnie booker bosom bourne bowman boxers brazil breast brent
        buddha burton caesar cancer canton carina carter cayman celiac centre
        chico cicero coffin condom corpse corrie costa crappy crotch cuckoo
        cutler cyprus dalton damned danish daphne deacon decker dexter dharma
        diaper doggie douche draper easter echo eureka fetish fishes fowler
        french fucker ghetto gibson graham greek gringo guinea gunman gunmen
        hakeem hamlet harper hector heller herpes hitman hobbit hoover 
        jagger jasper jesuit jordan joseph judas junkie kaiser kisses laguna
        latino levant lister madras madman marcel medina midget missus mohawk
        molest mongol morgan morris mosque muller murphy nelson newton nordic
        nutter pascal patten pawnee phoebe pisses priest pueblo quaker racial
        racism racist ramona regina retard ridley ripper sabine sawyer scotch
        seaman seamen seneca sexism sexist sexes sharia sheikh shiva slater
        slayer squirt stella sucker tarzan testes tucker tumour turner ulster
        venus voodoo wanker warner warsaw weiner whore wiener wright yakuza
        yankee
        arisen fallen hidden proven shaken stolen thrown forgotten given grown
        known seen shown spoken sprung strung swollen woken woven written
    """.split(),
}
BLOCKED_ANSWERS |= set().union(*BLOCKED_BY_LENGTH.values())


def fetch(url: str, dest: Path) -> None:
    if dest.exists() and dest.stat().st_size > 0:
        return
    dest.parent.mkdir(parents=True, exist_ok=True)
    print(f"Downloading {dest.name} ...", file=sys.stderr)
    req = urllib.request.Request(url, headers={"User-Agent": "tilewise-dictionary-builder"})
    with urllib.request.urlopen(req, timeout=60) as r:
        dest.write_bytes(r.read())


def load_alpha(path: Path) -> set[str]:
    with open(path, encoding="utf-8", errors="ignore") as f:
        return {w.strip().lower() for w in f if w.strip().isalpha()}


def matches_regular(base: str, word: str, suffixes: tuple[str, ...]) -> bool:
    for suf in suffixes:
        if word == base + suf:
            return True
        if base.endswith("e") and word == base[:-1] + suf:
            return True
        if (
            len(base) >= 2
            and base[-1] not in "aeiouwxy"
            and base[-2] in "aeiou"
            and (len(base) < 3 or base[-3] not in "aeiou")
            and word == base + base[-1] + suf
        ):
            return True
        if base.endswith("y") and word == base[:-1] + "i" + suf:
            return True
    return False


def is_inflected(word: str, lexicon: set[str]) -> bool:
    """True when word is a regular inflection (plural, past tense, -ing, comparative).

    Lexicon is the full ENABLE+TWL vocabulary (including 2- and 3-letter words) so
    that e.g. DAYS (day), TRIES (try) and BIGGER (big) are recognised.
    """
    if word.endswith("ing") and word not in KEEP_ING:
        base = wn.morphy(word, wn.VERB)
        if base and base != word and matches_regular(base, word, ("ing",)):
            return True
        if word[:-3] in lexicon or (word[:-3] + "e") in lexicon:
            return True
    if word.endswith("ed") and word not in KEEP_ED:
        base = wn.morphy(word, wn.VERB)
        if base and base != word and matches_regular(base, word, ("ed",)):
            return True
    if word.endswith("s") and not word.endswith("ss") and word not in KEEP_S:
        for pos in (wn.NOUN, wn.VERB):
            base = wn.morphy(word, pos)
            if base and base != word and matches_regular(base, word, ("s",)):
                return True
        if word[:-1] in lexicon:
            return True
        if word.endswith("es") and word[:-2] in lexicon:
            return True
        if word.endswith("ies") and (word[:-3] + "y") in lexicon:
            return True
        if word.endswith("ves") and ((word[:-3] + "f") in lexicon or (word[:-3] + "fe") in lexicon):
            return True
    if (word.endswith("er") or word.endswith("est")) and word not in KEEP_ER:
        base = wn.morphy(word, wn.ADJ)
        if base and base != word and matches_regular(base, word, ("er", "est")):
            return True
        suffix = "er" if word.endswith("er") else "est"
        stem = word[: -len(suffix)]
        # consonant doubling: bigger -> big, hottest -> hot
        if len(stem) >= 3 and stem[-1] == stem[-2] and stem[:-1] in lexicon and wn.synsets(stem[:-1], wn.ADJ):
            return True
        for base in (stem, stem + "e", stem[:-1] + "y" if stem.endswith("i") else ""):
            if base and base in lexicon and wn.synsets(base, wn.ADJ):
                return True
    return False


def answer_candidate(word: str, lexicon: set[str]) -> bool:
    if word in FUNCTION_WORDS or word in BLOCKED_ANSWERS:
        return False
    if zipf_frequency(word, "en") < THRESHOLDS[len(word)]:
        return False
    if not wn.synsets(word):
        return False
    if word.endswith("ly") and word not in LY_KEEP:
        return False
    if is_inflected(word, lexicon):
        return False
    return True


POS_LABEL = {"n": "noun", "v": "verb", "a": "adjective", "s": "adjective", "r": "adverb"}
POS_ORDER = ["n", "v", "a", "s", "r"]


def pick_definition(word: str) -> tuple[str, str] | None:
    synsets = wn.synsets(word)
    if not synsets:
        return None
    by_pos: dict[str, list] = collections.defaultdict(list)
    for syn in synsets:
        by_pos[syn.pos()].append(syn)
    pos = max(by_pos, key=lambda p: (len(by_pos[p]), -POS_ORDER.index(p)))
    definition = by_pos[pos][0].definition()
    definition = re.sub(r"\s+", " ", definition).strip().replace("\t", " ")
    return POS_LABEL[pos], definition


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--cache", default=str(ROOT / "tools" / ".cache"))
    parser.add_argument("--out", default=str(DEFAULT_OUT))
    args = parser.parse_args()

    try:
        wn.ensure_loaded()
    except Exception:
        wn.download("wordnet")
        wn.ensure_loaded()

    cache = Path(args.cache)
    out = Path(args.out)
    out.mkdir(parents=True, exist_ok=True)
    for name, url in SOURCES.items():
        fetch(url, cache / name)

    enable = load_alpha(cache / "enable1.txt")
    twl = load_alpha(cache / "twl06.txt")
    lexicon = {w for w in (enable | twl) if w.isascii() and w.isalpha()}
    valid = {w for w in lexicon if len(w) in LENGTHS}

    blocked = set()
    with open(cache / "profanity_en.txt", encoding="utf-8", errors="ignore") as f:
        for line in f:
            s = line.strip().lower()
            if s and re.fullmatch(r"[a-z]+", s):
                blocked.add(s)
    # Extra terms that should never be accepted, answered or shown in the dictionary.
    # (The upstream list is broad but misses some inflections and common variants.)
    blocked |= {
        "abortion", "anus", "arses", "arsehole", "arseholes", "asses", "asshole",
        "assholes", "bastard", "bastards", "beaner", "beaners", "bitch", "bitches",
        "bitching", "bollocks", "boner", "boners", "boob", "boobs", "booby", "bugger",
        "buggered", "buggering", "buggers", "chinks", "clit", "clitoris", "cock",
        "cocks", "cocksucker", "coon", "coonass", "coons", "crap", "crappy", "craps",
        "cum", "cums", "cunt", "cunts", "dick", "dickhead", "dicks", "dildo", "dildos",
        "dyke", "dykes", "fag", "fags", "faggot", "faggots", "fuck", "fucked", "fucker",
        "fuckers", "fucking", "fucks", "gooks", "homo", "homos", "horny", "jizz",
        "kike", "kikes", "nigga", "niggas", "nigger", "niggers", "piss", "pissed",
        "pisses", "pissing", "porn", "porno", "prick", "pricks", "pube", "pubes",
        "pubic", "pussy", "pussies", "raghead", "rape", "raped", "raper", "rapes",
        "rapist", "rapists", "retard", "retarded", "retards", "scrotum", "semen",
        "sex", "sexes", "sexy", "shit", "shits", "shitty", "shitting", "slut", "sluts",
        "slutty", "smut", "spic", "spics", "sperm", "tits", "titties", "titty",
        "tranny", "turd", "turds", "twat", "twats", "vagina", "vaginas", "vulva",
        "wank", "wanked", "wanker", "wankers", "wanking", "wetback", "wetbacks",
        "whore", "whores", "whoring", "jews",
    }
    valid -= blocked

    by_length = {n: sorted(w for w in valid if len(w) == n) for n in LENGTHS}
    answers = {}
    for n in LENGTHS:
        pool = [w for w in by_length[n] if answer_candidate(w, lexicon)]
        answers[n] = sorted(pool)

    # Every answer must be a valid guess.
    for n in LENGTHS:
        missing = set(answers[n]) - set(by_length[n])
        assert not missing, missing

    meta = {
        "version": 1,
        "generatedAt": dt.date.today().isoformat(),
        "lengths": {},
        "thresholds": {str(k): v for k, v in THRESHOLDS.items()},
        "sources": {
            "valid": "ENABLE1 + TWL06 (combined, profanity filtered)",
            "frequency": "wordfreq Zipf frequency (en)",
            "definitions": "Princeton WordNet 3.0",
            "profanity": "LDNOOBW English list + manual additions",
        },
    }

    for n in LENGTHS:
        (out / f"valid_{n}.txt").write_text("\n".join(by_length[n]) + "\n", encoding="utf-8", newline="\n")
        (out / f"answers_{n}.txt").write_text("\n".join(answers[n]) + "\n", encoding="utf-8", newline="\n")
        meta["lengths"][str(n)] = {
            "valid": len(by_length[n]),
            "answers": len(answers[n]),
        }

    definitions = []
    for n in LENGTHS:
        for w in by_length[n]:
            picked = pick_definition(w)
            if picked:
                definitions.append(f"{w}\t{picked[0]}\t{picked[1]}")
    (out / "definitions.tsv").write_text("\n".join(definitions) + "\n", encoding="utf-8", newline="\n")

    meta["totalValid"] = sum(len(v) for v in by_length.values())
    meta["totalAnswers"] = sum(len(v) for v in answers.values())
    meta["totalDefinitions"] = len(definitions)
    (out / "meta.json").write_text(json.dumps(meta, indent=2) + "\n", encoding="utf-8", newline="\n")

    print(json.dumps(meta, indent=2))
    print(f"Wrote {out}")


if __name__ == "__main__":
    main()
