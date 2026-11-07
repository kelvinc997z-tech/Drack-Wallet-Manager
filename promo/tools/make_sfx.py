#!/usr/bin/env python3
"""
Membuat efek suara video promosi secara sintetis (tanpa sampel pihak ketiga → bebas hak cipta).
Hasil: promo/public/sfx/*.wav (44,1 kHz, mono, 16-bit). Deterministik (seed tetap).

Pakai:  python3 tools/make_sfx.py
"""
import pathlib
import wave

import numpy as np

SR = 44100
OUT = pathlib.Path(__file__).resolve().parent.parent / "public" / "sfx"
rng = np.random.default_rng(7)


def t(sec: float) -> np.ndarray:
    return np.arange(int(SR * sec)) / SR


def env(n: int, attack: float, release: float) -> np.ndarray:
    a = max(1, int(SR * attack))
    e = np.ones(n)
    e[:a] = np.linspace(0, 1, a)
    e[a:] = np.exp(-np.linspace(0, 1, n - a) * (1 / max(release, 1e-3)) * 5)
    return e


def lowpass(x: np.ndarray, alpha: float) -> np.ndarray:
    y = np.zeros_like(x)
    acc = 0.0
    for i, v in enumerate(x):
        acc += alpha * (v - acc)
        y[i] = acc
    return y


def save(name: str, x: np.ndarray, gain: float = 0.8) -> None:
    x = x / (np.max(np.abs(x)) + 1e-9) * gain
    pcm = (np.clip(x, -1, 1) * 32767).astype(np.int16)
    OUT.mkdir(parents=True, exist_ok=True)
    with wave.open(str(OUT / f"{name}.wav"), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(pcm.tobytes())


def whoosh() -> np.ndarray:  # transisi adegan
    tt = t(0.55)
    noise = rng.standard_normal(len(tt))
    sweep = np.linspace(0.02, 0.35, len(tt)) ** 1.5
    y = np.zeros_like(noise)
    acc = 0.0
    for i, v in enumerate(noise):
        acc += sweep[i] * (v - acc)
        y[i] = acc
    shape = np.sin(np.linspace(0, np.pi, len(tt))) ** 2
    return y * shape


def pop() -> np.ndarray:  # elemen muncul
    tt = t(0.12)
    f = 900 * np.exp(-tt * 30) + 300
    return np.sin(2 * np.pi * np.cumsum(f) / SR) * env(len(tt), 0.002, 0.05)


def tap() -> np.ndarray:  # ketuk layar
    tt = t(0.06)
    click = rng.standard_normal(len(tt)) * np.exp(-tt * 120)
    body = np.sin(2 * np.pi * 180 * tt) * np.exp(-tt * 60)
    return click * 0.5 + body


def key() -> np.ndarray:  # ketikan
    tt = t(0.04)
    return lowpass(rng.standard_normal(len(tt)), 0.5) * np.exp(-tt * 140)


def ding() -> np.ndarray:  # berhasil
    tt = t(0.9)
    y = sum(a * np.sin(2 * np.pi * f * tt) for f, a in [(1318.5, 1.0), (1975.5, 0.5), (2637, 0.25)])
    tt2 = t(0.9)
    y2 = sum(a * np.sin(2 * np.pi * f * tt2) for f, a in [(1760, 0.8), (2637, 0.3)])
    y2 = np.concatenate([np.zeros(int(SR * 0.09)), y2])[: len(tt)]
    return (y * env(len(tt), 0.003, 0.35) + y2 * env(len(tt), 0.1, 0.3)) * 0.8


def notif() -> np.ndarray:  # notifikasi pengingat
    out = np.zeros(int(SR * 0.8))
    for k, f in enumerate([880, 1174.7]):
        tt = t(0.45)
        tone = np.sin(2 * np.pi * f * tt) + 0.3 * np.sin(2 * np.pi * 2 * f * tt)
        s = int(SR * 0.14 * k)
        out[s:s + len(tt)] += tone * env(len(tt), 0.004, 0.25)
    return out


def impact() -> np.ndarray:  # logo muncul
    tt = t(1.4)
    boom = np.sin(2 * np.pi * (55 + 60 * np.exp(-tt * 8)) * tt) * np.exp(-tt * 3)
    hit = lowpass(rng.standard_normal(len(tt)), 0.15) * np.exp(-tt * 12)
    shimmer = np.sin(2 * np.pi * 2093 * tt) * np.exp(-tt * 4) * 0.15
    return boom + hit * 0.6 + shimmer


def riser() -> np.ndarray:  # menuju ajakan akhir
    tt = t(1.6)
    f = np.linspace(200, 1400, len(tt)) ** 1.0
    tone = np.sin(2 * np.pi * np.cumsum(f) / SR) * 0.4
    noise = lowpass(rng.standard_normal(len(tt)), 0.25) * np.linspace(0, 1, len(tt)) ** 2
    return (tone + noise) * np.linspace(0, 1, len(tt)) ** 2


def toggle() -> np.ndarray:  # sakelar siang/malam
    tt = t(0.25)
    f = 400 + 900 * tt / 0.25
    return np.sin(2 * np.pi * np.cumsum(f) / SR) * env(len(tt), 0.005, 0.12) + tap()[: len(tt)].sum() * 0


def coin() -> np.ndarray:  # angka/saldo naik
    tt = t(0.35)
    y = np.sin(2 * np.pi * 1567.98 * tt) * (tt < 0.08) + np.sin(2 * np.pi * 2093 * tt) * (tt >= 0.08)
    return y * env(len(tt), 0.002, 0.2)


if __name__ == "__main__":
    for name, fn, g in [("whoosh", whoosh, 0.55), ("pop", pop, 0.5), ("tap", tap, 0.6), ("key", key, 0.35),
                        ("ding", ding, 0.6), ("notif", notif, 0.6), ("impact", impact, 0.85), ("riser", riser, 0.5),
                        ("toggle", toggle, 0.5), ("coin", coin, 0.45)]:
        save(name, fn(), g)
    print("SFX dibuat di", OUT)
