"""Sends a text through Windows Phone Link by driving its UI."""
import argparse
import re

CONTACT_MATCH = re.compile(r"", re.I)  # TODO: name or number of the conversation to text


class SendError(Exception):
    pass


def _window(timeout=20):
    """Find (launching if needed) the Phone Link window."""
    raise NotImplementedError


def _open_conversation(w):
    """Open the conversation matching CONTACT_MATCH and verify its name."""
    raise NotImplementedError


def send(text, dry_run=False):
    w = _window()
    _open_conversation(w)
    if dry_run:
        return
    raise NotImplementedError  # TODO: fill the compose box with `text` and press Send


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("text", nargs="?", default="test")
    ap.add_argument("--dry-run", action="store_true")
    a = ap.parse_args()
    send(a.text, dry_run=a.dry_run)
