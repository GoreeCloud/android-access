"""Compare bounded APK ZIP payloads without extraction or execution.

This is not signature verification, complete APK equivalence, or runtime
acceptance. Independently verify provenance and signatures before comparison.
"""
import argparse
import hashlib
import json
import os
import re
import stat
import zipfile
from pathlib import Path

MAX_APK_BYTES = 256 * 1024 * 1024
MAX_PAYLOAD_BYTES = 256 * 1024 * 1024
MAX_ENTRIES = 20000
CHUNK = 1024 * 1024


def require(condition, message):
    if not condition:
        raise ValueError(message)


def inventory(path):
    require(not path.is_symlink(), "symbolic link input")
    require(path.is_file(), "regular file required")
    # Linux/POSIX CI and owner-local qualification: do not follow a final
    # symlink or block opening a FIFO substituted after the initial check.
    fd = os.open(path, os.O_RDONLY | os.O_NOFOLLOW | os.O_NONBLOCK)
    with os.fdopen(fd, "rb") as handle:
        before = os.fstat(handle.fileno())
        require(stat.S_ISREG(before.st_mode), "regular file required")
        require(0 < before.st_size <= MAX_APK_BYTES, "APK size outside bound")
        whole = hashlib.file_digest(handle, "sha256").hexdigest()
        handle.seek(0)
        entries = {}
        seen = set()
        total = 0
        with zipfile.ZipFile(handle) as archive:
            infos = archive.infolist()
            require(0 < len(infos) <= MAX_ENTRIES, "entry count outside bound")
            for info in infos:
                name = info.orig_filename
                require(name == info.filename and 0 < len(name) <= 1024,
                        "invalid entry name")
                require(not name.startswith("/") and "\\" not in name and
                        ":" not in name and not any(ord(c) < 32 or ord(c) == 127 for c in name)
                        and all(part not in ("", ".", "..") for part in name.rstrip("/").split("/")),
                        "unsafe entry name")
                require(name not in seen, "duplicate ZIP entry")
                seen.add(name)
                require(not info.flag_bits & 1, "encrypted ZIP entry")
                mode = stat.S_IFMT(info.external_attr >> 16)
                require(mode in (0, stat.S_IFREG, stat.S_IFDIR), "unsupported entry type")
                if info.is_dir():
                    require(info.file_size == 0, "nonempty directory entry")
                    continue
                require(mode != stat.S_IFDIR, "directory type mismatch")
                total += info.file_size
                require(total <= MAX_PAYLOAD_BYTES, "uncompressed size outside bound")
                digest = hashlib.sha256()
                count = 0
                with archive.open(info) as payload:
                    while chunk := payload.read(CHUNK):
                        count += len(chunk)
                        require(count <= info.file_size, "entry size mismatch")
                        digest.update(chunk)
                require(count == info.file_size, "entry size mismatch")
                entries[name] = {"bytes": count, "sha256": digest.hexdigest()}
        require("AndroidManifest.xml" in entries and "classes.dex" in entries,
                "required APK payload entries absent")
        after = os.fstat(handle.fileno())
        require((before.st_size, before.st_mtime_ns, before.st_ctime_ns) ==
                (after.st_size, after.st_mtime_ns, after.st_ctime_ns), "input changed during read")
    return {"apk_bytes": before.st_size, "apk_sha256": whole,
            "entry_count": len(entries), "entries": dict(sorted(entries.items()))}


def compare(first, second):
    a, b = inventory(first), inventory(second)
    x, y = a["entries"], b["entries"]
    missing = sorted(x.keys() - y.keys())
    added = sorted(y.keys() - x.keys())
    changed = sorted(k for k in x.keys() & y.keys() if x[k] != y[k])
    dex = sorted(k for k in x.keys() | y.keys() if re.fullmatch(r"classes\d*\.dex", k))
    return {"schema": "android-access-apk-payload-comparison/1",
            "scope": "uncompressed non-directory ZIP entries only; no signature or runtime claim",
            "first": a, "second": b, "added": added, "removed": missing,
            "changed": changed, "payload_equal": not (added or missing or changed),
            "dex_equal": all(x.get(k) == y.get(k) for k in dex), "dex_entries": dex}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("first", type=Path)
    parser.add_argument("second", type=Path)
    parser.add_argument("--output", required=True, type=Path)
    parser.add_argument("--require-equal", action="store_true")
    args = parser.parse_args()
    report = compare(args.first, args.second)
    with args.output.open("x", encoding="utf-8") as f:
        json.dump(report, f, sort_keys=True, indent=2)
        f.write("\n")
    print("Compared ZIP payload entries:", report["first"]["entry_count"],
          report["second"]["entry_count"], "equal:", report["payload_equal"])
    if args.require_equal and not report["payload_equal"]:
        raise SystemExit(1)


if __name__ == "__main__":
    main()
