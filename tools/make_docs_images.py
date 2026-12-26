#!/usr/bin/env python3
"""Compose the README hero images from Robolectric screenshots.

Run after `./gradlew testDebugUnitTest` (which writes app/build/snapshots/*.png):
    python tools/make_docs_images.py
Requires Pillow (pip install pillow).
"""
from __future__ import annotations

import os
import shutil
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent
SNAP = ROOT / "app" / "build" / "snapshots"
OUT = ROOT / "docs" / "screenshots"
FONT_DIR = ROOT / "app" / "src" / "main" / "res" / "font"

MAPPING = {
    "01_game_easy.png": "game-easy.png",
    "02_game_medium.png": "game-medium.png",
    "03_game_hard.png": "game-hard.png",
    "04_game_hard_dark.png": "game-hard-dark.png",
    "05_how_to_play.png": "how-to-play.png",
    "06_result_win.png": "result.png",
    "07_result_hard_dark.png": "result-dark.png",
    "08_daily.png": "daily.png",
    "09_daily_dark.png": "daily-dark.png",
    "10_stats.png": "stats.png",
    "11_stats_scrolled.png": "stats-detail.png",
    "13_stats_dark.png": "stats-dark.png",
    "14_badges.png": "badges.png",
    "15_library.png": "library.png",
    "16_library_all.png": "library-all.png",
    "17_settings.png": "settings.png",
    "19_hint.png": "hint.png",
    "20_completion_panel.png": "completion.png",
    "21_colour_blind_assist.png": "assist.png",
    "22_stats_empty.png": "stats-empty.png",
    "23_badges_scrolled.png": "badges-detail.png",
    "24_game_switcher.png": "game-switcher.png",
    "25_hive.png": "hive.png",
    "26_scramble.png": "scramble.png",
    "27_ladder.png": "ladder.png",
    "28_groups.png": "groups.png",
    "29_swap.png": "swap.png",
    "30_mini_result.png": "mini-result.png",
    "31_stats_shelf.png": "stats-shelf.png",
    "32_hard_tall_keyboard.png": "hard-tall-keyboard.png",
    "33_settings_keyboard.png": "settings-keyboard.png",
    "34_daily_hub.png": "daily-hub.png",
}

FONT_BOLD = str(FONT_DIR / "figtree_extrabold.ttf")
FONT_MED = str(FONT_DIR / "figtree_medium.ttf")
FONT_REG = str(FONT_DIR / "figtree_semibold.ttf")


def rounded(img: Image.Image, radius: int) -> Image.Image:
    w, h = img.size
    mask = Image.new("L", (w, h), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, w - 1, h - 1), radius=radius, fill=255)
    out = img.convert("RGBA")
    out.putalpha(mask)
    return out


def add_phone(canvas: Image.Image, path: Path, center_x: int, top_y: int, width: int, angle: float = 0, radius: int = 44) -> None:
    img = Image.open(path).convert("RGB")
    height = int(img.height * width / img.width)
    img = img.resize((width, height), Image.LANCZOS)
    border = 10
    framed = Image.new("RGB", (width + 2 * border, height + 2 * border), (252, 250, 245))
    framed.paste(img, (border, border))
    rounded_img = rounded(framed, radius + border)
    if angle:
        rounded_img = rounded_img.rotate(angle, expand=True, resample=Image.BICUBIC)
    w, h2 = rounded_img.size
    x = center_x - w // 2
    y = top_y
    shadow = Image.new("RGBA", (w + 80, h2 + 80), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).rounded_rectangle((40, 50, w + 40, h2 + 50), radius=radius + 14, fill=(38, 33, 24, 85))
    shadow = shadow.filter(ImageFilter.GaussianBlur(26))
    canvas.alpha_composite(shadow, (x - 40, y - 40))
    canvas.alpha_composite(rounded_img, (x, y))


def make_hero(
    panels: list[Path],
    outname: str,
    title: str,
    subtitle: str,
    footer: str,
    angles: tuple[float, ...] = (0, 0, 0),
    lifts: tuple[int, ...] = (0, 0, 0),
    width: int = 1500,
    height: int = 1240,
    top: int = 204,
) -> None:
    bg = Image.new("RGBA", (width, height), (245, 240, 231, 255))
    grad = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    gd = ImageDraw.Draw(grad)
    for y in range(height):
        t = y / height
        gd.line((0, y, width, y), fill=(int(249 - t * 8), int(245 - t * 9), int(237 - t * 11), 255))
    bg = grad
    for cx, cy, r, col in [
        (width * 0.85, 170, 460, (151, 196, 160, 72)),
        (width * 0.11, 1000, 460, (240, 197, 107, 64)),
        (width * 0.5, 540, 620, (255, 252, 246, 120)),
    ]:
        blob = Image.new("RGBA", (width, height), (0, 0, 0, 0))
        ImageDraw.Draw(blob).ellipse((cx - r, cy - r, cx + r, cy + r), fill=col)
        blob = blob.filter(ImageFilter.GaussianBlur(95))
        bg.alpha_composite(blob)
    d = ImageDraw.Draw(bg)
    f_title = ImageFont.truetype(FONT_BOLD, 92)
    f_sub = ImageFont.truetype(FONT_MED, 31)
    f_foot = ImageFont.truetype(FONT_REG, 24)
    tw = d.textlength(title, font=f_title)
    d.text(((width - tw) / 2, 42), title, font=f_title, fill=(35, 37, 31, 255))
    sw = d.textlength(subtitle, font=f_sub)
    d.text(((width - sw) / 2, 146), subtitle, font=f_sub, fill=(111, 107, 97, 255))
    n = len(panels)
    pw, gap = 400, 34
    total = n * pw + (n - 1) * gap
    start = (width - total) // 2
    for i, (path, angle, lift) in enumerate(zip(panels, angles, lifts)):
        cx = start + i * (pw + gap) + pw // 2
        add_phone(bg, path, cx, top + lift, pw, angle=angle)
    fw = d.textlength(footer, font=f_foot)
    d.text(((width - fw) / 2, height - 62), footer, font=f_foot, fill=(111, 107, 97, 255))
    bg.convert("RGB").save(OUT / outname, optimize=True)
    print("wrote", outname, bg.size)


def main() -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    for src, dst in MAPPING.items():
        shutil.copyfile(SNAP / src, OUT / dst)
    make_hero(
        [OUT / "game-easy.png", OUT / "game-medium.png", OUT / "game-hard.png"],
        "hero.png",
        "Tilewise",
        "Three moods. Three word lengths. One calmer word game.",
        "28,637 accepted words  |  3,681 curated answers  |  Daily puzzles  |  12 badges  |  Fully offline",
        angles=(-2.2, 0, 2.2),
        lifts=(34, 0, 34),
        top=204,
    )
    make_hero(
        [OUT / "hive.png", OUT / "ladder.png", OUT / "groups.png"],
        "puzzles-row.png",
        "Five more ways to play",
        "Hive, Scramble, Ladder, Groups and Swap — five new puzzles with daily challenges.",
        "40 Hive boards  |  42 Scramble boards  |  40 Ladders  |  12 Groups  |  32 Swap squares",
        top=204,
    )
    make_hero(
        [OUT / "daily.png", OUT / "stats.png", OUT / "library.png"],
        "insights-row.png",
        "A daily hub and a puzzle shelf",
        "Eight daily puzzles, a Word of the Day, stats for every mode and a searchable word bank.",
        "Puzzle of the Day  |  Word of the Day  |  12 badges  |  19,684 definitions",
        top=204,
    )


if __name__ == "__main__":
    main()
