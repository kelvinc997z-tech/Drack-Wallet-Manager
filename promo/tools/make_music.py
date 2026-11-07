#!/usr/bin/env python3
"""
Musik latar korporat yang tenang untuk video promosi (disintesis → bebas hak cipta).
Pad akor lembut (D mayor: Dmaj9 – Bm9 – Gmaj7 – Asus), bas halus, dan arpeggio piano tipis.
Hasil: public/music/bed.mp3 (90 detik, stereo). Deterministik.

Pakai:  python3 tools/make_music.py
"""
import pathlib
import subprocess
import wave

import numpy as np

SR = 44100
DUR = 90.0
OUT = pathlib.Path(__file__).resolve().parent.parent / "public" / "music"
N = int(SR * DUR)
T = np.arange(N) / SR


def hz(midi: float) -> float:
    return 440.0 * 2 ** ((midi - 69) / 12)


# Akor (MIDI), 16 × 5,625 dtk = 90 dtk
CHORDS = [
    [50, 54, 57, 61, 64],   # Dmaj9
    [47, 50, 54, 57, 61],   # Bm9
    [43, 47, 50, 54, 59],   # Gmaj7
    [45, 50, 52, 57, 59],   # Asus2/4
] * 4
SEG = DUR / len(CHORDS)


def soft_saw(f: float, t: np.ndarray, harmonics: int = 6) -> np.ndarray:
    return sum(np.sin(2 * np.pi * f * k * t) / (k ** 1.6) for k in range(1, harmonics + 1))


def pad() -> np.ndarray:
    left = np.zeros(N)
    right = np.zeros(N)
    fade = 1.6
    for i, chord in enumerate(CHORDS):
        start = i * SEG - fade / 2
        s0 = max(0, int(start * SR))
        s1 = min(N, int((start + SEG + fade) * SR))
        t = T[s0:s1] - T[s0]
        length = (s1 - s0) / SR
        env = np.minimum(1, t / fade) * np.minimum(1, (length - t) / fade)
        for j, note in enumerate(chord):
            f = hz(note + 12)
            det = 0.0018 * (1 + j * 0.3)
            left[s0:s1] += soft_saw(f * (1 - det), t) * env * 0.16
            right[s0:s1] += soft_saw(f * (1 + det), t) * env * 0.16
        bass = np.sin(2 * np.pi * hz(chord[0] - 12) * t) * env * 0.35
        left[s0:s1] += bass
        right[s0:s1] += bass
    return np.stack([left, right])


def arp() -> np.ndarray:
    out = np.zeros((2, N))
    step = 60 / 92 / 2  # seperdelapan pada 92 BPM
    k = 0
    tt = 0.0
    while tt < DUR - 1:
        chord = CHORDS[min(int(tt / SEG), len(CHORDS) - 1)]
        note = chord[[1, 2, 3, 4, 3, 2][k % 6]] + 24
        s0 = int(tt * SR)
        L = int(1.2 * SR)
        t = np.arange(min(L, N - s0)) / SR
        tone = (np.sin(2 * np.pi * hz(note) * t) + 0.25 * np.sin(2 * np.pi * hz(note) * 2 * t)) * np.exp(-t * 4.5)
        pan = 0.5 + 0.35 * np.sin(k * 0.9)
        out[0, s0:s0 + len(t)] += tone * (1 - pan) * 0.12
        out[1, s0:s0 + len(t)] += tone * pan * 0.12
        k += 1
        tt += step
    # arpeggio masuk perlahan setelah 6 dtk
    ramp = np.clip((T - 6) / 6, 0, 1)
    return out * ramp


if __name__ == "__main__":
    x = pad() + arp()
    master = np.minimum(1, T / 2.5) * np.minimum(1, (DUR - T) / 3.5)
    x = x * master
    x = x / np.max(np.abs(x)) * 0.5
    OUT.mkdir(parents=True, exist_ok=True)
    wav = OUT / "bed.wav"
    pcm = (x.T * 32767).astype(np.int16)
    with wave.open(str(wav), "wb") as w:
        w.setnchannels(2)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(pcm.tobytes())
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", str(wav), "-b:a", "160k", str(OUT / "bed.mp3")], check=True)
    wav.unlink()
    print("Musik dibuat:", OUT / "bed.mp3")
