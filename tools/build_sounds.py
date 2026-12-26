#!/usr/bin/env python3
"""Synthesize Tilewise's small, original sound-effect set (no third-party audio).

Writes 22.05 kHz, 16-bit mono WAVs into app/src/main/res/raw/.
Run: python tools/build_sounds.py
"""
from __future__ import annotations

import math
import random
import struct
import wave
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "app" / "src" / "main" / "res" / "raw"
SR = 22050


def write_wave(name: str, samples: list[float]) -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    peak = max(1e-9, max(abs(s) for s in samples))
    scale = 0.82 / peak if peak > 0.82 else 1.0
    data = b"".join(struct.pack("<h", int(max(-1.0, min(1.0, s * scale)) * 32767)) for s in samples)
    with wave.open(str(OUT / name), "wb") as wav:
        wav.setnchannels(1)
        wav.setsampwidth(2)
        wav.setframerate(SR)
        wav.writeframes(data)
    print(f"wrote {name}: {len(samples) / SR:.3f}s, {(OUT / name).stat().st_size} bytes")


def env(i: int, n: int, attack: float = 0.008, release: float = 0.08) -> float:
    t = i / SR
    a = min(1.0, t / max(attack, 1e-4))
    r = max(0.0, min(1.0, (n - i) / (SR * release + 1e-9)))
    return a * r


def tone(freq: float, dur: float, *, harmonics: tuple[float, ...] = (0.75, 0.20, 0.08), decay: float = 6.0, detune: float = 0.0) -> list[float]:
    n = int(SR * dur)
    out = []
    for i in range(n):
        t = i / SR
        e = math.exp(-decay * t) * env(i, n)
        v = sum(amp * math.sin(2 * math.pi * freq * (h + 1) * t + (h * 0.3)) for h, amp in enumerate(harmonics))
        if detune:
            v += 0.12 * math.sin(2 * math.pi * (freq + detune) * t)
        out.append(v * e)
    return out


def mix(parts: list[tuple[float, list[float]]], total: float, pad: float = 0.0) -> list[float]:
    n = int(SR * total)
    out = [0.0] * n
    for start, samples in parts:
        offset = int(start * SR)
        for i, s in enumerate(samples):
            if offset + i < n:
                out[offset + i] += s
    return out


def key_sound() -> list[float]:
    rng = random.Random(7)
    n = int(SR * 0.05)
    out = []
    for i in range(n):
        t = i / SR
        click = rng.uniform(-1, 1) * math.exp(-90 * t) * 0.45
        body = math.sin(2 * math.pi * 760 * t) * math.exp(-55 * t) * 0.55
        low = math.sin(2 * math.pi * 190 * t) * math.exp(-70 * t) * 0.25
        out.append((click + body + low) * env(i, n, attack=0.002, release=0.015))
    return out


def reveal_sound() -> list[float]:
    return tone(523.25, 0.13, harmonics=(0.7, 0.22, 0.10), decay=18.0, detune=3.0)


def hint_sound() -> list[float]:
    return mix(
        [(0.0, tone(783.99, 0.16, decay=14.0)), (0.085, tone(1046.5, 0.20, decay=12.0)), (0.17, tone(1318.5, 0.20, decay=10.0))],
        0.38,
    )


def error_sound() -> list[float]:
    n = int(SR * 0.24)
    out = []
    for i in range(n):
        t = i / SR
        pulse = 1.0 if (t < 0.085 or 0.115 < t < 0.21) else 0.0
        if pulse == 0.0:
            out.append(0.0)
            continue
        local = t if t < 0.085 else t - 0.115
        e = math.exp(-16 * local) * env(i, n, attack=0.004, release=0.03)
        v = math.sin(2 * math.pi * 155 * t) + 0.35 * math.sin(2 * math.pi * 310 * t) + 0.20 * math.sin(2 * math.pi * 233 * t)
        out.append(v * 0.38 * e)
    return out


def win_sound() -> list[float]:
    notes = [(0.0, 523.25), (0.11, 659.25), (0.22, 783.99), (0.34, 1046.5)]
    parts = [(start, tone(freq, 0.34, harmonics=(0.68, 0.22, 0.10), decay=9.0, detune=2.0)) for start, freq in notes]
    parts.append((0.34, tone(1567.98, 0.38, harmonics=(0.35, 0.15), decay=11.0)))
    return mix(parts, 0.76)


def lose_sound() -> list[float]:
    notes = [(0.0, 440.0), (0.15, 349.23), (0.30, 261.63)]
    parts = [(start, tone(freq, 0.36, harmonics=(0.75, 0.18, 0.06), decay=8.0)) for start, freq in notes]
    return mix(parts, 0.68)


def main() -> None:
    write_wave("sfx_key.wav", key_sound())
    write_wave("sfx_reveal.wav", reveal_sound())
    write_wave("sfx_hint.wav", hint_sound())
    write_wave("sfx_error.wav", error_sound())
    write_wave("sfx_win.wav", win_sound())
    write_wave("sfx_lose.wav", lose_sound())


if __name__ == "__main__":
    main()
