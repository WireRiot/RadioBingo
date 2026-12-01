"""Records a radio stream around the top of each hour, transcribes it locally with Whisper and acts on matches."""
import argparse
import datetime as dt
import subprocess
import time
from pathlib import Path
from zoneinfo import ZoneInfo

TZ = ZoneInfo("America/Denver")
STREAM_URL = "https://ice24.securenetsystems.net/KQKD"  # KQKD live stream (AAC/ADTS, 64 kbps)
FIRST_HOUR, LAST_HOUR = 6, 18          # listening hours, inclusive
LEAD_MIN, TAIL_MIN = 2, 12             # listen from :58 until :12
CHUNK_SEC = 60
MODEL_NAME = "small.en"

HERE = Path(__file__).parent
AUDIO_DIR = HERE / "audio"
STATUS_FILE = HERE / "watcher.log"
TRANSCRIPT_FILE = HERE / "transcripts.log"
AUTO_SEND = False                      # master switch for texting matches through Phone Link


def log(msg, path=STATUS_FILE):
    line = f"{dt.datetime.now(TZ):%Y-%m-%d %H:%M:%S}  {msg}"
    print(line, flush=True)
    with open(path, "a", encoding="utf-8") as f:
        f.write(line + "\n")


def record(url, path, seconds):
    """Save `seconds` of the stream at `url` to `path`."""
    raise NotImplementedError


def transcribe(model, path):
    """Return the text spoken in the audio file at `path`."""
    segments, _ = model.transcribe(str(path), language="en")
    return " ".join(s.text.strip() for s in segments)


def find_match(text):
    """Whatever we're watching for in `text`, or None."""
    return None  # TODO: implement


def on_match(match, label):
    log(f"[{label}] match: {match}")
    if AUTO_SEND:
        import phone_link_sms
        phone_link_sms.send(match)


def watch_window(model, end):
    AUDIO_DIR.mkdir(exist_ok=True)
    label = dt.datetime.now(TZ).strftime("%Y-%m-%d %H:%M")
    while dt.datetime.now(TZ) < end:
        path = AUDIO_DIR / f"{dt.datetime.now(TZ):%Y%m%d-%H%M%S}.aac"
        record(STREAM_URL, path, CHUNK_SEC)
        text = transcribe(model, path)
        with open(TRANSCRIPT_FILE, "a", encoding="utf-8") as f:
            f.write(f"[{label}] {text}\n")
        if match := find_match(text):
            on_match(match, label)


def cleanup_audio(max_age_hours=24):
    cutoff = time.time() - max_age_hours * 3600
    for p in AUDIO_DIR.glob("*"):
        if p.stat().st_mtime < cutoff:
            p.unlink(missing_ok=True)


def next_window(now):
    """Start and end of the next listening window after `now`."""
    for day in range(2):
        for hour in range(FIRST_HOUR, LAST_HOUR + 1):
            top = (now + dt.timedelta(days=day)).replace(hour=hour, minute=0, second=0, microsecond=0)
            start, end = top - dt.timedelta(minutes=LEAD_MIN), top + dt.timedelta(minutes=TAIL_MIN)
            if end > now:
                return max(start, now), end
    raise RuntimeError("no window found")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--test", action="store_true", help="record and transcribe one chunk now")
    args = ap.parse_args()

    from faster_whisper import WhisperModel
    model = WhisperModel(MODEL_NAME, device="cpu", compute_type="int8")

    if args.test:
        watch_window(model, dt.datetime.now(TZ) + dt.timedelta(seconds=CHUNK_SEC))
        return
    while True:
        start, end = next_window(dt.datetime.now(TZ))
        log(f"next window {start:%H:%M}-{end:%H:%M}")
        time.sleep(max(0, (start - dt.datetime.now(TZ)).total_seconds()))
        watch_window(model, end)
        cleanup_audio()


if __name__ == "__main__":
    main()
