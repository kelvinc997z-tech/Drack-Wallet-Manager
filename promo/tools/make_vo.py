#!/usr/bin/env python3
"""
Membuat voice over bahasa Indonesia dari vo-script.json lalu menyalakannya di video.

Penyedia (pilih lewat VO_PROVIDER):
  - elevenlabs (bawaan): suara natural multibahasa. Butuh ELEVENLABS_API_KEY (atau kredensial di proxy).
      VO_VOICE = voice_id ElevenLabs (bawaan: suara multibahasa "Rachel" 21m00Tcm4TlvDq8ikWAM — ganti ke suara
      Indonesia dari Voice Library bila ada).
  - openai: model gpt-4o-mini-tts. Butuh OPENAI_API_KEY. VO_VOICE bawaan "nova".

Hasil: public/vo/<id>.mp3 + src/vo-manifest.json (enabled: true). Lalu render ulang: npm run render
"""
import json
import os
import pathlib
import subprocess
import sys
import urllib.request

ROOT = pathlib.Path(__file__).resolve().parent.parent
SCRIPT = json.loads((ROOT / "vo-script.json").read_text(encoding="utf-8"))
OUT = ROOT / "public" / "vo"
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
    voice = os.environ.get("VO_VOICE", "21m00Tcm4TlvDq8ikWAM")
    return post(f"https://api.elevenlabs.io/v1/text-to-speech/{voice}?output_format=mp3_44100_128", {"xi-api-key": key, "Accept": "audio/mpeg"}, {
        "text": text, "model_id": "eleven_multilingual_v2", "language_code": "id",
        "voice_settings": {"stability": 0.4, "similarity_boost": 0.8, "style": 0.35, "use_speaker_boost": True},
    })


def duration(path: pathlib.Path) -> float:
    out = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", str(path)], capture_output=True, text=True)
    return float(out.stdout.strip() or 0)


def main() -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    files = {}
    for line in SCRIPT["lines"]:
        dest = OUT / f"{line['id']}.mp3"
        dest.write_bytes(tts(line["text"]))
        d = duration(dest)
        if d > line["max"]:
            # Percepat sedikit (tanpa mengubah nada) agar tidak terpotong adegan berikutnya
            tempo = min(d / line["max"], 1.25)
            tmp = dest.with_suffix(".tmp.mp3")
            subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", str(dest), "-filter:a", f"atempo={tempo:.3f}", str(tmp)], check=True)
            tmp.replace(dest)
            print(f"  {line['id']}: {d:.2f} dtk > {line['max']} dtk → dipercepat ×{tempo:.2f}")
        files[line["id"]] = f"vo/{line['id']}.mp3"
        print(f"{line['id']}: {duration(dest):.2f} dtk")
    (ROOT / "src" / "vo-manifest.json").write_text(json.dumps({"enabled": True, "files": files}, indent=2) + "\n", encoding="utf-8")
    print("Voice over aktif. Render ulang: npm run render")


if __name__ == "__main__":
    try:
        main()
    except urllib.error.HTTPError as e:
        sys.exit(f"Gagal ({PROVIDER}): HTTP {e.code} {e.read()[:300]!r}")
