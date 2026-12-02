#!/usr/bin/env python3
"""
Membuat voice over bahasa Indonesia dari vo-script.json lalu menyalakannya di video.

Penyedia (pilih lewat VO_PROVIDER):
  - elevenlabs (bawaan): suara natural multibahasa. Butuh ELEVENLABS_API_KEY (atau kredensial di proxy).
      Suara & pengaturan dibaca dari vo-script.json ("voice", "settings"); VO_VOICE menimpa voice_id. Ganti ke suara
      Indonesia dari Voice Library bila ada).
  - openai: model gpt-4o-mini-tts. Butuh OPENAI_API_KEY. VO_VOICE bawaan "nova".

Hasil: public/vo/<id>.mp3 + src/vo-manifest.json (enabled: true). Lalu render ulang: npm run render
"""
import json
import os
import pathlib
import subprocess
import sys
import urllib.error
import urllib.request

ROOT = pathlib.Path(__file__).resolve().parent.parent
# Mode: "python3 tools/make_vo.py" (video 90 dtk) atau "python3 tools/make_vo.py reel" (reel 60 dtk, suara perempuan)
# "python3 tools/make_vo.py web" = reel web drack.site 90 dtk (DrackWebReel)
# "python3 tools/make_vo.py story" = promo karakter Dita 60 dtk (DrackStory)
# "python3 tools/make_vo.py tiktok" = promo TikTok gaya After Effects (DrackTikTokAE)
MODE = sys.argv[1] if len(sys.argv) > 1 else "promo"
SCRIPT_NAME, OUT_NAME, SRC_DIR = {"reel": ("reel-vo-script.json", "vo-reel", "reel"), "web": ("web-vo-script.json", "vo-web", "web"), "story": ("story-vo-script.json", "vo-story", "story"), "tiktok": ("tiktok-vo-script.json", "vo-tiktok", "tiktok")}.get(MODE, ("vo-script.json", "vo", ""))
SCRIPT_FILE = ROOT / SCRIPT_NAME
SCRIPT = json.loads(SCRIPT_FILE.read_text(encoding="utf-8"))
OUT = ROOT / "public" / OUT_NAME
MANIFEST = ROOT / "src" / SRC_DIR / "vo-manifest.json"
PROVIDER = os.environ.get("VO_PROVIDER", "elevenlabs").lower()


def post(url: str, headers: dict, body: dict) -> bytes:
    req = urllib.request.Request(url, data=json.dumps(body).encode(), headers={**headers, "Content-Type": "application/json"}, method="POST")
    with urllib.request.urlopen(req, timeout=120) as r:
        return r.read()


def tts(text: str) -> bytes:
    if PROVIDER == "openai":
        key = os.environ.get("OPENAI_API_KEY", "sk-proxy")
        return post("https://api.openai.com/v1/audio/speech", {"Authorization": f"Bearer {key}"}, {
            "model": "gpt-4o-mini-tts", "voice": os.environ.get("VO_VOICE", "nova"), "input": text, "response_format": "mp3",
            "instructions": "Bicara dalam bahasa Indonesia yang natural, ceria, dan bersemangat seperti promosi aplikasi di TikTok.",
        })
    key = os.environ.get("ELEVENLABS_API_KEY", "proxy")
    voice = os.environ.get("VO_VOICE") or SCRIPT.get("voice", "onwK4e9ZLuTAKqWW03F9")
    settings = SCRIPT.get("settings") or {"stability": 0.68, "similarity_boost": 0.85, "style": 0.05, "use_speaker_boost": True}
    return post(f"https://api.elevenlabs.io/v1/text-to-speech/{voice}?output_format=mp3_44100_128", {"xi-api-key": key, "Accept": "audio/mpeg"}, {
        "text": text, "model_id": os.environ.get("VO_MODEL", "eleven_v3"), "language_code": "id", "voice_settings": settings,
    })


def duration(path: pathlib.Path) -> float:
    out = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", str(path)], capture_output=True, text=True)
    return float(out.stdout.strip() or 0)


def main() -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    files, durations = {}, {}
    failed = []
    force = os.environ.get("FORCE") == "1"
    for line in SCRIPT["lines"]:
        dest = OUT / f"{line['id']}.mp3"
        if dest.exists() and not force:
            # Sudah ada: lewati agar tidak menghabiskan kuota (FORCE=1 untuk membuat ulang)
            files[line["id"]] = f"{OUT.name}/{line['id']}.mp3"
            durations[line["id"]] = round(duration(dest), 3)
            print(f"{line['id']}: sudah ada ({durations[line['id']]:.2f} dtk)")
            continue
        try:
            dest.write_bytes(tts(line["text"]))
        except urllib.error.HTTPError as e:
            failed.append(line["id"])
            print(f"{line['id']}: GAGAL — HTTP {e.code} {e.read()[:160]!r}")
            continue
        d = duration(dest)
        if d > line["max"]:
            # Percepat sedikit (tanpa mengubah nada) agar tidak terpotong adegan berikutnya
            tempo = min(d / line["max"], 1.25)
            tmp = dest.with_suffix(".tmp.mp3")
            subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", str(dest), "-filter:a", f"atempo={tempo:.3f}", str(tmp)], check=True)
            tmp.replace(dest)
            print(f"  {line['id']}: {d:.2f} dtk > {line['max']} dtk → dipercepat ×{tempo:.2f}")
        files[line["id"]] = f"{OUT.name}/{line['id']}.mp3"
        durations[line["id"]] = round(duration(dest), 3)
        print(f"{line['id']}: {durations[line['id']]:.2f} dtk")
    MANIFEST.parent.mkdir(parents=True, exist_ok=True)
    MANIFEST.write_text(json.dumps({"enabled": bool(files), "files": files, "durations": durations}, indent=2) + "\n", encoding="utf-8")
    if failed:
        print("Belum dibuat (kuota/izin):", ", ".join(failed), "— jalankan lagi setelah kuota tersedia.")
    print("Voice over aktif. Render ulang: npm run render")


if __name__ == "__main__":
    try:
        main()
    except urllib.error.HTTPError as e:
        sys.exit(f"Gagal ({PROVIDER}): HTTP {e.code} {e.read()[:300]!r}")
