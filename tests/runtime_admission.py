"""Fail closed on runtime input changes pending an explicit, reviewed baseline update."""
import argparse
import json
from pathlib import Path

from runtime_evidence import validate

def check(report, apk, baseline):
    validate(report, apk)
    if set(baseline) != {"schema", "configuration", "artifacts"} or baseline["schema"] != "android-access-runtime-input-baseline/1":
        raise ValueError("invalid runtime baseline schema")
    if baseline["configuration"] != report["configuration"]:
        raise ValueError("runtime baseline configuration mismatch")
    if not isinstance(baseline["artifacts"], list) or not baseline["artifacts"]:
        raise ValueError("empty runtime baseline")
    # Apply the existing structural validation to the baseline rows too.
    validate({**report, "artifacts": baseline["artifacts"]}, apk)
    def index(rows):
        return {tuple(row[k] for k in ("group", "artifact", "version", "file")): row for row in rows}
    actual = index(report["artifacts"])
    expected = index(baseline["artifacts"])
    extra = sorted(actual.keys() - expected.keys())
    missing = sorted(expected.keys() - actual.keys())
    changed = sorted(key for key in actual.keys() & expected.keys() if actual[key] != expected[key])
    if extra or missing or changed:
        raise ValueError(f"runtime baseline differs: added={extra}; removed={missing}; bytes changed={changed}")
    return len(actual)

if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("report", type=Path)
    parser.add_argument("apk", type=Path)
    parser.add_argument("baseline", type=Path)
    a = parser.parse_args()
    count = check(json.loads(a.report.read_text()), a.apk, json.loads(a.baseline.read_text()))
    print(f"Runtime input baseline matched: {count} artifacts")
