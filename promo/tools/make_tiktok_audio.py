#!/usr/bin/env python3
"""
SFX + musik latar untuk DrackTikTokAE, dibuat dengan ElevenLabs Sound Effects API.
(Music API butuh paket berbayar: HTTP 402 paid_plan_required, jadi musik dirangkai dari loop SFX.)

  python3 tools/make_tiktok_audio.py          # buat yang belum ada (FORCE=1 untuk ulang)

Hasil: public/sfx-tiktok/<nama>.mp3 dan public/music/tiktok-bed.mp3 (BED_SECONDS, = durasi video DrackTikTokAE).
Kunci API disuntik oleh proxy; jangan set di sini.
"""
import json
import os
import pathlib
import subprocess
import urllib.error
import urllib.request

ROOT = pathlib.Path(__file__).resolve().parent.parent
SFX_DIR = ROOT / "public" / "sfx-tiktok"
LOOP_DIR = ROOT / "public" / "music" / "tiktok-loops"
BED = ROOT / "public" / "music" / "tiktok-bed.mp3"
FORCE = os.environ.get("FORCE") == "1"

BPM = 104
BAR = 4 * 60 / BPM  # detik per bar
LOOP_BARS = 8
BED_SECONDS = 103.0  # samakan dengan TIKTOK_AE_FRAMES / 60 (dibulatkan ke atas)
FADE = 2.5  # fade-out di kartu penutup

SFX = {
    "whoosh": (0.8, "soft cinematic air whoosh, smooth, modern tech transition, clean, no music"),
    "whip": (0.5, "very fast whip pan whoosh, sharp swish transition, short, clean"),
    "glitch": (0.6, "short digital glitch stutter, data corruption buzz, modern tech UI, tight"),
    "tap": (0.5, "subtle soft UI click tap, glassy smartphone button press, single click, very short"),
    "key": (0.5, "single soft laptop keyboard key typing tick, one key press, very short"),
    "pop": (0.5, "bubbly soft pop, cute UI notification pop, single, short"),
    "riser": (2.0, "shimmering synth riser building up tension, bright modern tech whoosh up, ends abruptly"),
    "impact": (1.5, "deep sub bass impact boom, cinematic hit, short tail, punchy"),
    "chime": (1.5, "bright success chime, positive UI confirmation, two clean bell notes, modern app"),
    "coin": (1.0, "coin cash sparkle, shiny money glitter jingle, short, bright"),
    "swoosh": (0.9, "smooth circular swoosh for an iris wipe transition, airy, modern"),
}

LOOPS = {
    "a": f"upbeat modern future bass lo-fi tech instrumental groove, {BPM} BPM, clean punchy four on the floor drums, bright synth plucks, warm sub bass, optimistic fintech app ad, no vocals, seamless loop",
    "b": f"energetic modern future bass tech instrumental drop, {BPM} BPM, clean punchy drums with claps and open hi-hats, bright chord stabs and synth plucks, warm sub bass, optimistic, no vocals, seamless loop",
}


def gen(text: str, seconds: float, dest: pathlib.Path, loop: bool = False) -> None:
    if dest.exists() and not FORCE:
        print(f"{dest.name}: sudah ada")
        return
    body = {"text": text, "duration_seconds": round(seconds, 2), "prompt_influence": 0.6}
    if loop:
        body.update({"loop": True, "model_id": "eleven_text_to_sound_v2"})
    req = urllib.request.Request(
        "https://api.elevenlabs.io/v1/sound-generation?output_format=mp3_44100_128",
        data=json.dumps(body).encode(),
        headers={"xi-api-key": os.environ.get("ELEVENLABS_API_KEY", "proxy"), "Content-Type": "application/json", "Accept": "audio/mpeg"},
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=180) as r:
        dest.write_bytes(r.read())
    print(f"{dest.name}: dibuat")


def ff(*args: str) -> None:
    subprocess.run(["ffmpeg", "-v", "error", "-y", *args], check=True)


def build_bed() -> None:
    """Susunan A B A B A B (tiap loop 8 bar ≈ 18,5 dtk) dipotong BED_SECONDS; ujung di-fade di kartu penutup."""
    loop_len = LOOP_BARS * BAR
    parts = {}
    for k in LOOPS:
        # potong tepat 8 bar agar ketukan tetap pada grid saat diulang
        parts[k] = LOOP_DIR / f"{k}-cut.wav"
        ff("-i", str(LOOP_DIR / f"{k}.mp3"), "-t", f"{loop_len:.4f}", "-ar", "44100", "-ac", "2", str(parts[k]))
    order = "ababab"
    lst = LOOP_DIR / "concat.txt"
    lst.write_text("".join(f"file '{parts[c].name}'\n" for c in order))
    ff("-f", "concat", "-safe", "0", "-i", str(lst), "-t", str(BED_SECONDS), "-af", f"afade=t=in:d=0.05,afade=t=out:st={BED_SECONDS - FADE}:d={FADE},loudnorm=I=-16:TP=-1.5", "-ar", "44100", "-b:a", "192k", str(BED))
    for p in parts.values():
        p.unlink()
    lst.unlink()
    print(f"{BED.name}: dirangkai ({order}, {loop_len:.2f} dtk per loop)")


def main() -> None:
    SFX_DIR.mkdir(parents=True, exist_ok=True)
    LOOP_DIR.mkdir(parents=True, exist_ok=True)
    for name, (sec, text) in SFX.items():
        gen(text, sec, SFX_DIR / f"{name}.mp3")
    for k, text in LOOPS.items():
        gen(text, LOOP_BARS * BAR, LOOP_DIR / f"{k}.mp3", loop=True)
    build_bed()


if __name__ == "__main__":
    try:
        main()
    except urllib.error.HTTPError as e:
        raise SystemExit(f"Gagal: HTTP {e.code} {e.read()[:300]!r}")
