"""Convert validated Gradle runtime input evidence into a partial CycloneDX 1.5 BOM."""
import argparse
import hashlib
import json
from pathlib import Path
import re
from urllib.parse import quote

from runtime_evidence import validate

def build_bom(report, apk, version):
    validate(report, apk)
    if not re.fullmatch(r"[0-9]+\.[0-9]+\.[0-9]+-alpha\.[0-9]+", version):
        raise ValueError("expected Android Access alpha version")
    root = "android-access-debug-inputs"
    components = []
    for row in report["artifacts"]:
        group, name, ver = (row[k] for k in ("group", "artifact", "version"))
        kind = row["file"].rsplit(".", 1)[1]
        purl = f"pkg:maven/{quote(group, safe='')}/{quote(name, safe='')}@{quote(ver, safe='')}?type={kind}"
        components.append({
            "type": "library",
            "bom-ref": "urn:android-access:runtime:" + hashlib.sha256(
                (purl + "\n" + row["file"]).encode()).hexdigest(),
            "group": group,
            "name": name,
            "version": ver,
            "purl": purl,
            "hashes": [{"alg": "SHA-256", "content": row["sha256"]}],
            "properties": [
                {"name": "goreecloud:runtime-input:filename", "value": row["file"]},
                {"name": "goreecloud:runtime-input:bytes", "value": str(row["bytes"])}
            ]
        })
    return {
        "bomFormat": "CycloneDX",
        "specVersion": "1.5",
        "version": 1,
        "metadata": {
            "component": {
                "type": "application",
                "bom-ref": root,
                "group": "com.goreecloud",
                "name": "android-access",
                "version": version,
                "hashes": [{"alg": "SHA-256", "content": report["apk"]["sha256"]}],
                "properties": [
                    {"name": "goreecloud:evidence:scope", "value": "resolved debug runtime inputs; not packaged-component inventory"},
                    {"name": "goreecloud:evidence:apk-bytes", "value": str(report["apk"]["bytes"])}
                ]
            }
        },
        "components": components,
        "compositions": [{"aggregate": "incomplete", "assemblies": [root]}]
    }

if __name__ == "__main__":
    p = argparse.ArgumentParser()
    p.add_argument("report", type=Path)
    p.add_argument("apk", type=Path)
    p.add_argument("--version", required=True)
    p.add_argument("--output", type=Path, required=True)
    args = p.parse_args()
    bom = build_bom(json.loads(args.report.read_text()), args.apk, args.version)
    # Exclusive creation: never overwrite earlier evidence.
    with args.output.open("x", encoding="utf-8") as f:
        json.dump(bom, f, indent=2)
        f.write("\n")
    print(f"Partial runtime-input CycloneDX BOM: {len(bom['components'])} components")
