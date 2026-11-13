"""Narasi DrackInstitusional offline dengan VoxCPM2 (Apache-2.0): klon suara dari tools/vo-ref.wav, hingga 3 versi per kalimat, pilih yang paling cocok menurut Whisper (faster-whisper small). Butuh venv dengan voxcpm + faster-whisper (mis. /tmp/claude-0/vox)
pilih yang transkripsinya paling cocok (Whisper), sesuaikan durasi, tulis public/vo-institusional + manifest."""
import json, re, subprocess, difflib, pathlib, time
import numpy as np, soundfile as sf, torch
torch.set_num_threads(4)
from voxcpm import VoxCPM
from faster_whisper import WhisperModel

ROOT = pathlib.Path(__file__).resolve().parent.parent
script = json.loads((ROOT / "institusional-vo-script.json").read_text())
OUT = ROOT / "public" / "vo-institusional"; OUT.mkdir(parents=True, exist_ok=True)
TMP = pathlib.Path("/tmp/claude-0/vo-test/inst"); TMP.mkdir(parents=True, exist_ok=True)
REF = str(ROOT / "tools" / "vo-ref.wav")
REF_TEXT = "Perkenalkan, DRACK Wallet. Kendali penuh atas keuangan Anda."
STYLE = ""  # catatan: teks dalam kurung ikut terbaca pada mode cloning, jadi tidak dipakai

model = VoxCPM.from_pretrained("openbmb/VoxCPM2", load_denoiser=False)
sr = model.tts_model.sample_rate
asr = WhisperModel("small", device="cpu", compute_type="int8")
norm = lambda s: re.sub(r"[^a-z0-9 ]", "", s.lower().replace("drack", "drak").replace("drake", "drak").replace("drek", "drak"))

def dur(p):
    return float(subprocess.run(["ffprobe","-v","error","-show_entries","format=duration","-of","csv=p=0",str(p)],capture_output=True,text=True).stdout.strip() or 0)

import os
M = ROOT / "src" / "institusional" / "vo-manifest.json"
old = json.loads(M.read_text()) if M.exists() else {"files": {}, "durations": {}}
ONLY = os.environ.get("ONLY")  # mis. ONLY=i08 untuk membuat ulang satu kalimat saja
files, durations = (old["files"], old["durations"]) if ONLY else ({}, {})
for line in script["lines"]:
    if ONLY and line["id"] not in ONLY.split(","): continue
    best = None
    for take in range(3):
        t0 = time.time()
        wav = model.generate(text=STYLE + line["text"], prompt_wav_path=REF, prompt_text=REF_TEXT, reference_wav_path=REF, cfg_value=2.0, inference_timesteps=10)
        p = TMP / f"{line['id']}_{take}.wav"; sf.write(p, wav, sr)
        subprocess.run(["ffmpeg","-v","error","-y","-i",str(p),"-ar","16000","-ac","1",str(p.with_suffix('.16k.wav'))],check=True)
        a, _ = sf.read(p.with_suffix('.16k.wav'), dtype="float32")
        text = " ".join(s.text.strip() for s in asr.transcribe(a, language="id", beam_size=5)[0])
        score = difflib.SequenceMatcher(None, norm(text), norm(line["text"])).ratio()
        print(f"{line['id']} versi {take}: {len(wav)/sr:.1f} dtk, cocok {score:.2f} ({time.time()-t0:.0f} dtk) → {text}", flush=True)
        if not best or score > best[0]: best = (score, p)
        if score >= 0.95: break
    # rapikan: buang hening awal/akhir, normalisasi kenyaringan, percepat bila melebihi batas adegan
    dest = OUT / f"{line['id']}.mp3"
    tmpw = TMP / f"{line['id']}_clean.wav"
    subprocess.run(["ffmpeg","-v","error","-y","-i",str(best[1]),"-af","silenceremove=start_periods=1:start_threshold=-45dB,areverse,silenceremove=start_periods=1:start_threshold=-45dB,areverse,loudnorm=I=-16:TP=-1.5:LRA=7","-ar","48000",str(tmpw)],check=True)
    d = dur(tmpw); af = []
    if d > line["max"]: af = ["-filter:a", f"atempo={min(d/line['max'],1.2):.3f}"]
    subprocess.run(["ffmpeg","-v","error","-y","-i",str(tmpw),*af,"-b:a","192k",str(dest)],check=True)
    files[line["id"]] = f"vo-institusional/{line['id']}.mp3"; durations[line["id"]] = round(dur(dest), 3)
    print(f"  ✓ {line['id']}: {durations[line['id']]:.2f} dtk (batas {line['max']}) skor {best[0]:.2f}", flush=True)

(ROOT / "src" / "institusional" / "vo-manifest.json").write_text(json.dumps({"enabled": True, "files": files, "durations": durations, "engine": "VoxCPM2 (Apache-2.0)"}, indent=2) + "\n")
print("SELESAI", flush=True)
