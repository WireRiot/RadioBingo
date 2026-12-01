# RadioBingo

Plays **Bingo Bells** (Hub City Radio, Nov 30 – Dec 23 2026) for you. Every weekday the stations announce three numbers at 7:40 AM, 12:00 PM and 5:00 PM Central. RadioBingo listens to KQKD around each call time, transcribes it locally with Whisper, marks that week's card and alerts you when you have a bingo, so you can be the first caller.

Same architecture as [RadioScrapper](https://github.com/WireRiot/RadioScrapper): a Windows desktop watcher plus an Android app.

Station: **KQKD** — stream `https://ice24.securenetsystems.net/KQKD` (Icecast, AAC/ADTS 64 kbps), [web player](https://radio.securenetsystems.net/cwa/index.cfm?stationCallSign=KQKD), now-playing history `https://streamdb9web.securenetsystems.net/player_status_update/KQKD_history.xml`.

| Week | Days | Prize |
| --- | --- | --- |
| 1 | Nov 30 – Dec 4 | $200 cash + $400 gift cards |
| 2 | Dec 7 – 11 | $400 cash + $600 gift cards |
| 3 | Dec 14 – 18 | $500 cash + $700 gift cards |
| 4 | Dec 21 – 23 | $1,000 cash + $1,200 gift cards |

## How it works

1. `radio_bingo_watcher.py` sleeps until 5 minutes before each call time and records the stream in 1-minute chunks until 15 minutes after.
2. Each chunk is transcribed with `faster-whisper` (`small.en`, CPU, int8).
3. `bingo.py` picks out calls like "B 7", "N-42", "G52" or "under the I, twenty-three". A call only counts when the number fits its column (B 1–15, I 16–30, N 31–45, G 46–60, O 61–75), which filters out times, temperatures and so on.
4. New numbers are saved to `called.json` for the week and checked against `cards/weekN.txt`. You get beeps and a stay-on-top dialog with how many numbers you still need, or **BINGO** with the winning line.

## Your cards

Each week has its own numbers. Copy `cards/week1.example.txt` to `cards/week1.txt` (and `week2.txt`, ...) and type in that week's card: five rows of five numbers with `FREE` in the middle. Numbers already called are kept, so a card added mid-week is checked right away on the next call.

## Setup (Windows)

```powershell
pip install -r requirements.txt
python -m unittest test_bingo           # matching and card tests
python radio_bingo_watcher.py --test    # record + transcribe 1 minute now
python radio_bingo_watcher.py           # run until Dec 23
```

## Android (`android/`)

Same logic ported to Kotlin (`Config`, `Schedule`, `Detector`, `Bingo`, `Store`), with unit tests. Streaming and on-device recognition in `ListenService` / `StreamDecoder` are still TODO, as is card entry in the UI.

```powershell
cd android
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"   # Gradle 8.13 doesn't run on Java 24
.\gradlew.bat testDebugUnitTest assembleDebug
```
