#!/usr/bin/env python3
"""Create builds/<device>.json for the Evolution X Updater from a built OTA zip.

usage: make-ota-json.py <ota.zip> <public https download url> [output dir]
"""
import hashlib
import json
import os
import sys
import zipfile

if len(sys.argv) < 3 or not sys.argv[2].startswith("https://"):
    sys.exit(__doc__)

path, url = sys.argv[1], sys.argv[2]
outdir = sys.argv[3] if len(sys.argv) > 3 else "builds"
name = os.path.basename(path)

# EvolutionX-17.0-<date>-<device>-<version>[-Vanilla]-<type>.zip
parts = name[:-4].split("-")
if len(parts) < 6 or parts[0] != "EvolutionX":
    sys.exit("Keep the original build filename: " + name)
device, version = parts[3], parts[4]

with zipfile.ZipFile(path) as z:
    text = z.read("META-INF/com/android/metadata").decode()
meta = dict(line.split("=", 1) for line in text.splitlines() if "=" in line)

sha256 = hashlib.sha256()
with open(path, "rb") as f:
    for chunk in iter(lambda: f.read(1 << 20), b""):
        sha256.update(chunk)

entry = {
    "filename": name,
    "download": url,
    "timestamp": int(meta["post-timestamp"]),
    "sha256": sha256.hexdigest(),
    "size": os.path.getsize(path),
    "version": version,
    "buildtype": "userdebug" if "userdebug" in meta.get("post-build", "") else "user",
    "os_sdk_level": int(meta["post-sdk-level"]),
    "os_patch_level": meta.get("post-security-patch-level", ""),
    "maintainer": "Firezine",
}

os.makedirs(outdir, exist_ok=True)
out = os.path.join(outdir, device + ".json")
with open(out, "w") as f:
    json.dump({"response": [entry]}, f, indent=2)
    f.write("\n")
print("Wrote", out)
