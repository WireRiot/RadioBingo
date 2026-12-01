# RadioBingo

Skeleton with the same architecture as [RadioScrapper](https://github.com/WireRiot/RadioScrapper): a Windows desktop watcher plus a standalone Android app. Nothing is implemented beyond the scaffolding yet.

Station: **KQKD** — stream `https://ice24.securenetsystems.net/KQKD` (Icecast, AAC/ADTS 64 kbps), [web player](https://radio.securenetsystems.net/cwa/index.cfm?stationCallSign=KQKD), now-playing history `https://streamdb9web.securenetsystems.net/player_status_update/KQKD_history.xml`.

## Layout

| Path | Role |
| --- | --- |
| `radio_bingo_watcher.py` | Sleeps until each listening window, records the stream in chunks, transcribes locally with `faster-whisper`, looks for matches |
| `phone_link_sms.py` | Sends a text through Windows Phone Link (UI automation) |
| `android/` | Phone version: exact-alarm scheduling, foreground listen service, on-device speech with Vosk, SMS |

### Android (`android/app/src/main/java/com/wireriot/radiobingo/`)

| File | Role |
| --- | --- |
| `Config.kt` | Stream URL, phone number, listening hours |
| `Schedule.kt` | Exact alarms, `AlarmReceiver`, `BootReceiver` |
| `ListenService.kt` | Foreground service: stream → recognizer → detector → action |
| `StreamDecoder.kt` | Live AAC stream → PCM |
| `Detector.kt` | Finds matches in recognizer text (unit-tested) |
| `SmsSender.kt` | Sends SMS from the phone's number |
| `Store.kt` | Preferences and log files |
| `MainActivity.kt` | On/off, test listen, recent log |

## Setup (Windows)

```powershell
pip install -r requirements.txt
python radio_bingo_watcher.py --test
python phone_link_sms.py --dry-run
```

## Android

```powershell
# download vosk-model-small-en-us-0.15 and unzip its contents into android/app/src/main/assets/model/
cd android
.\gradlew.bat test assembleDebug
```
