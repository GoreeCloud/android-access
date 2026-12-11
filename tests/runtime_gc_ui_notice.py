"""Verify the pinned shared UI copyright notice in an already built APK."""
import argparse
import hashlib
from pathlib import Path
import zipfile

NOTICE = "assets/licenses/gc-ui-MIT.txt"
SHA256 = "cf6d03d1d5b1a0bf28ce369c3df4a9386ca5fe1449014a2f540a8d21181a10f6"
BYTES = 1067

def verify(path):
    with zipfile.ZipFile(path) as archive:
        entries = [entry for entry in archive.infolist() if entry.filename == NOTICE]
        if len(entries) != 1 or entries[0].is_dir() or entries[0].file_size != BYTES:
            raise ValueError("Missing, duplicate or unexpected-length GC UI notice")
        data = archive.read(entries[0])
        if len(data) != BYTES or hashlib.sha256(data).hexdigest() != SHA256:
            raise ValueError("GC UI notice digest mismatch")

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    verify(parser.parse_args().apk)
    print("Packaged pinned GC UI MIT notice verified")
