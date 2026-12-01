"""Bingo Bells (Hub City Radio, Nov 30 - Dec 23 2026): finding called numbers in transcripts and checking cards."""
import datetime as dt
import json
import re
from pathlib import Path

FIRST_DAY = dt.date(2026, 11, 30)
LAST_DAY = dt.date(2026, 12, 23)
COLUMNS = {"B": range(1, 16), "I": range(16, 31), "N": range(31, 46), "G": range(46, 61), "O": range(61, 76)}

CONTEST_URL = "https://hubcityradio.com/contest/2026-bingo-bells/"  # lists "Bingo Numbers Announced" by day

HERE = Path(__file__).parent
CARDS_DIR = HERE / "cards"
CALLED_FILE = HERE / "called.json"

_ONES = {w: i for i, w in enumerate(
    "zero one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen "
    "sixteen seventeen eighteen nineteen".split())}
_TENS = {"twenty": 20, "thirty": 30, "forty": 40, "fourty": 40, "fifty": 50, "sixty": 60, "seventy": 70}
# How the recognizer tends to write each spoken letter. "and"/"a" are left out on purpose: too common.
_LETTERS = {"b": "B", "be": "B", "bee": "B", "i": "I", "eye": "I", "n": "N", "en": "N",
            "g": "G", "gee": "G", "ji": "G", "o": "O", "oh": "O"}
_NUM = (r"\d{1,2}|(?:" + "|".join(_TENS) + r")(?:[- ](?:" + "|".join(list(_ONES)[1:10]) + r"))?|"
        + "|".join(sorted(_ONES, key=len, reverse=True)))
_CALL = re.compile(
    r"\b(" + "|".join(sorted(_LETTERS, key=len, reverse=True)) + r")"
    r"(?:\s*[-.,:]\s*|\s+)(?:as in \w+[\s,]+)?(" + _NUM + r")\b",
    re.I)
_GLUED = re.compile(r"\b([BINGO])-?(\d{1,2})\b", re.I)  # "B12", "G-52"


def _word_number(s):
    s = s.lower()
    if s.isdigit():
        return int(s)
    if s in _ONES:
        return _ONES[s]
    parts = re.split(r"[- ]", s)
    return _TENS[parts[0]] + (_ONES[parts[1]] if len(parts) > 1 else 0)


def find_calls(text):
    """Called numbers in `text`, in order, as (letter, number) - only when the number fits the letter's column."""
    found = {}
    for m in list(_CALL.finditer(text)) + list(_GLUED.finditer(text)):
        letter = _LETTERS.get(m.group(1).lower(), m.group(1).upper())
        n = _word_number(m.group(2))
        if n in COLUMNS[letter]:
            found.setdefault((letter, n), m.start())
    return sorted(found, key=found.get)


def week_of(day):
    """Game week 1-4 for `day`, or None outside the promotion."""
    if not FIRST_DAY <= day <= LAST_DAY:
        return None
    return (day - FIRST_DAY).days // 7 + 1


def load_card(week):
    """5x5 card for `week` from cards/weekN.txt (five rows of five numbers, FREE in the middle), or None."""
    path = CARDS_DIR / f"week{week}.txt"
    if not path.exists():
        return None
    rows = [line.split() for line in path.read_text().splitlines() if line.strip() and not line.startswith("#")]
    if len(rows) != 5 or any(len(r) != 5 for r in rows):
        raise ValueError(f"{path}: need 5 rows of 5 entries")
    return [[0 if v.upper() == "FREE" else int(v) for v in r] for r in rows]


def lines(card):
    """All 12 possible winning lines as lists of numbers (0 is the free space)."""
    rows = [list(r) for r in card]
    cols = [[card[r][c] for r in range(5)] for c in range(5)]
    diags = [[card[i][i] for i in range(5)], [card[i][4 - i] for i in range(5)]]
    return rows + cols + diags


def winning_lines(card, called):
    marked = set(called) | {0}
    return [line for line in lines(card) if all(n in marked for n in line)]


def closest(card, called):
    """Fewest numbers still needed on any line, and those numbers."""
    marked = set(called) | {0}
    need = min(([n for n in line if n not in marked] for line in lines(card)), key=len)
    return len(need), need


_POSTED_DAY = re.compile(r"(\d{1,2})/(\d{1,2})/(\d{2})\s*[–—-]\s*((?:[BINGO]\s*\d{1,2}[\s,]*(?:and\s+)?)+)", re.I)


def parse_posted(page):
    """{date: [numbers]} from the contest page's "Bingo Numbers Announced" list (HTML or text)."""
    text = re.sub(r"<[^>]+>", " ", page).replace("&#8211;", "–").replace("&ndash;", "–")
    out = {}
    for m in _POSTED_DAY.finditer(text):
        day = dt.date(2000 + int(m.group(3)), int(m.group(1)), int(m.group(2)))
        out[day] = [n for _, n in find_calls(m.group(4))]
    return out


def fetch_posted():
    import requests
    r = requests.get(CONTEST_URL, timeout=20, headers={"User-Agent": "Mozilla/5.0"})
    r.raise_for_status()
    return parse_posted(r.text)


def load_called():
    return json.loads(CALLED_FILE.read_text()) if CALLED_FILE.exists() else {}


def add_called(week, numbers):
    """Record numbers for `week`; returns the ones that are new."""
    data = load_called()
    have = data.setdefault(str(week), [])
    new = [n for n in numbers if n not in have]
    have.extend(new)
    CALLED_FILE.write_text(json.dumps(data, indent=1))
    return new
