"""Fetch a pinned build input, accepting it only after a digest match."""
import hashlib
import shutil
import sys
import tempfile
import urllib.request
from pathlib import Path

url, expected, name = sys.argv[1:]
target = Path(name)
target.parent.mkdir(parents=True, exist_ok=True)
with tempfile.NamedTemporaryFile(dir=target.parent, delete=False) as output:
    partial = Path(output.name)
try:
    with urllib.request.urlopen(url, timeout=90) as response, partial.open("wb") as output:
        shutil.copyfileobj(response, output)
    with partial.open("rb") as source:
        if hashlib.file_digest(source, "sha256").hexdigest() != expected:
            raise ValueError(f"SHA-256 mismatch for {url}")
    partial.replace(target)
finally:
    partial.unlink(missing_ok=True)
