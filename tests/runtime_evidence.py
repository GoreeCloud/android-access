"""Validate an Android Access runtime input inventory; not an APK SBOM or advisory scan."""
import hashlib
import json
import pathlib
import re
import sys

def require(condition, message):
    if not condition:
        raise ValueError(message)

def validate(report, apk):
    require(report.get("schema") == "android-access-runtime-evidence/1", "schema")
    require(report.get("configuration") == "debugRuntimeClasspath", "configuration")
    require(set(report) == {"schema", "configuration", "apk", "artifacts"}, "unexpected report fields")
    info = report["apk"]
    require(set(info) == {"file", "bytes", "sha256"}, "APK fields")
    require(info["file"] == apk.name == "app-debug.apk", "APK name")
    require(info["bytes"] == apk.stat().st_size, "APK size mismatch")
    with apk.open("rb") as f:
        require(info["sha256"] == hashlib.file_digest(f, "sha256").hexdigest(), "APK hash mismatch")
    rows = report["artifacts"]
    require(isinstance(rows, list) and bool(rows), "empty inventory")
    keys = []
    for row in rows:
        require(set(row) == {"group", "artifact", "version", "file", "bytes", "sha256"}, "artifact fields")
        for k in ("group", "artifact", "version", "file"):
            require(isinstance(row[k], str) and re.fullmatch(r"[A-Za-z0-9_.+~-]+", row[k]), "invalid " + k)
        require(row["file"].endswith((".jar", ".aar")), "unexpected runtime file")
        require(type(row["bytes"]) is int and row["bytes"] > 0, "artifact size")
        require(isinstance(row["sha256"], str) and re.fullmatch(r"[0-9a-f]{64}", row["sha256"]), "artifact digest")
        keys.append(tuple(row[k] for k in ("group", "artifact", "version", "file")))
    require(len(keys) == len(set(keys)), "duplicate artifact")
    require(keys == sorted(keys), "unsorted inventory")
    return len(keys)

if __name__ == "__main__":
    if len(sys.argv) != 3:
        raise SystemExit("usage: runtime_evidence.py REPORT APK")
    count = validate(json.loads(pathlib.Path(sys.argv[1]).read_text()), pathlib.Path(sys.argv[2]))
    print(f"Runtime artifact evidence validated: {count} files")
