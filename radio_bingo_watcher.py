"""Listens to KQKD at each Bingo Bells call time, transcribes locally with Whisper, marks your card and alerts on a bingo."""
import argparse
import ctypes
import datetime as dt
import threading
import time
import winsound
from pathlib import Path
from zoneinfo import ZoneInfo

import requests

import bingo

TZ = ZoneInfo("America/Chicago")       # Hub City Radio, Aberdeen SD
STREAM_URL = "https://ice24.securenetsystems.net/KQKD"  # KQKD live stream (AAC/ADTS, 64 kbps)
CALL_TIMES = [(7, 40), (12, 0), (17, 0)]  # weekdays, Nov 30 - Dec 23
LEAD_MIN, TAIL_MIN = 5, 15             # listen from 5 min before each call time until 15 min after
CHUNK_SEC = 60
MODEL_NAME = "small.en"

HERE = Path(__file__).parent
AUDIO_DIR = HERE / "audio"
STATUS_FILE = HERE / "watcher.log"
TRANSCRIPT_FILE = HERE / "transcripts.log"


def log(msg, path=STATUS_FILE):
    line = f"{dt.datetime.now(TZ):%Y-%m-%d %H:%M:%S}  {msg}"
    print(line, flush=True)
    with open(path, "a", encoding="utf-8") as f:
        f.write(line + "\n")


def alert(title, body):
    """Beeps plus a stay-on-top dialog, without blocking the watcher."""
    def show():
        for _ in range(3):
            winsound.Beep(1200, 300)
        ctypes.windll.user32.MessageBoxW(0, body, title, 0x40 | 0x40000)  # MB_ICONINFORMATION | MB_TOPMOST
    threading.Thread(target=show, daemon=True).start()


def record(url, path, seconds):
    """Save `seconds` of the stream at `url` to `path`."""
    end = time.monotonic() + seconds
    with requests.get(url, stream=True, timeout=15) as r, open(path, "wb") as f:
        r.raise_for_status()
        for block in r.iter_content(8192):
            f.write(block)
            if time.monotonic() >= end:
                break


def transcribe(model, path):
    """Return the text spoken in the audio file at `path`."""
    # no vad_filter: it drops speech over a music bed, which is how DJs read the numbers
    segments, _ = model.transcribe(str(path), language="en")
    return " ".join(s.text.strip() for s in segments)


def sync_posted():
    """Merge in the numbers Hub City Radio posts on its contest page, in case we missed or misheard any."""
    try:
        posted = bingo.fetch_posted()
    except Exception as e:  # noqa: BLE001 - the radio is the primary source; the page is a backup
        log(f"contest page: {e}")
        return
    for day, numbers in sorted(posted.items()):
        if week := bingo.week_of(day):
            calls = [(next(k for k, r in bingo.COLUMNS.items() if n in r), n) for n in numbers]
            on_calls(calls, week, f"posted {day:%m/%d}")


def on_calls(calls, week, label):
    new = bingo.add_called(week, [n for _, n in calls])
    if not new:
        return
    called = bingo.load_called()[str(week)]
    names = ", ".join(f"{letter}-{n}" for letter, n in calls if n in new)
    log(f"[{label}] week {week} new: {names}  (all: {sorted(called)})")
    card = bingo.load_card(week)
    if card is None:
        alert("Bingo Bells", f"Called: {names}\n\nNo card in cards/week{week}.txt yet.")
        return
    wins = bingo.winning_lines(card, called)
    if wins:
        log(f"[{label}] BINGO: {wins}")
        alert("BINGO!", f"Called: {names}\n\nBINGO on {wins[0]}\nCall Hub City Radio now - first caller wins!")
    else:
        left, need = bingo.closest(card, called)
        alert("Bingo Bells", f"Called: {names}\n\n{left} away from a bingo (need {need}).")


def watch_window(model, end, week):
    AUDIO_DIR.mkdir(exist_ok=True)
    label = dt.datetime.now(TZ).strftime("%Y-%m-%d %H:%M")
    prev = ""
    while dt.datetime.now(TZ) < end:
        path = AUDIO_DIR / f"{dt.datetime.now(TZ):%Y%m%d-%H%M%S}.aac"
        try:
            record(STREAM_URL, path, CHUNK_SEC)
        except requests.RequestException as e:
            log(f"[{label}] stream error: {e}")
            time.sleep(5)
            continue
        text = transcribe(model, path)
        with open(TRANSCRIPT_FILE, "a", encoding="utf-8") as f:
            f.write(f"[{label}] {text}\n")
        # include the end of the previous chunk so a call split across chunks is still caught
        if calls := bingo.find_calls(prev[-100:] + " " + text):
            on_calls(calls, week, label)
        prev = text


def cleanup_audio(max_age_hours=24):
    cutoff = time.time() - max_age_hours * 3600
    for p in AUDIO_DIR.glob("*"):
        if p.stat().st_mtime < cutoff:
            p.unlink(missing_ok=True)


def next_window(now):
    """Start and end of the next listening window after `now`, or None once the promotion is over."""
    day = max(now.date(), bingo.FIRST_DAY)
    while day <= bingo.LAST_DAY:
        if day.weekday() < 5:
            for hour, minute in CALL_TIMES:
                at = dt.datetime(day.year, day.month, day.day, hour, minute, tzinfo=TZ)
                start, end = at - dt.timedelta(minutes=LEAD_MIN), at + dt.timedelta(minutes=TAIL_MIN)
                if end > now:
                    return max(start, now), end
        day += dt.timedelta(days=1)
    return None


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--test", action="store_true", help="record and transcribe one chunk now")
    args = ap.parse_args()

    from faster_whisper import WhisperModel
    model = WhisperModel(MODEL_NAME, device="cpu", compute_type="int8")

    if args.test:
        now = dt.datetime.now(TZ)
        watch_window(model, now + dt.timedelta(seconds=CHUNK_SEC), bingo.week_of(now.date()) or 0)
        return
    sync_posted()
    while window := next_window(dt.datetime.now(TZ)):
        start, end = window
        log(f"next window {start:%a %m-%d %H:%M}-{end:%H:%M}")
        time.sleep(max(0, (start - dt.datetime.now(TZ)).total_seconds()))
        watch_window(model, end, bingo.week_of(start.date()))
        cleanup_audio()
        sync_posted()
    log("Bingo Bells is over")


if __name__ == "__main__":
    main()
