#!/usr/bin/env python3
"""Publish a new in-app update.

Usage:
    ./release.py 1.2 "ملاحظات التحديث"

Bumps versionCode, sets versionName, builds the APK, refreshes updates/
(version.json + the APK) and pushes to GitHub. Every installed copy of the
app then offers the update itself on its next launch.
"""

import json
import pathlib
import re
import subprocess
import sys

root = pathlib.Path(__file__).resolve().parent

if len(sys.argv) < 2:
    sys.exit('usage: ./release.py <versionName> ["notes"]')
name = sys.argv[1]
notes = sys.argv[2] if len(sys.argv) > 2 else ""

# 1) bump the version
gradle = root / "app/build.gradle"
text = gradle.read_text()
code = int(re.search(r"versionCode (\d+)", text).group(1)) + 1
text = re.sub(r"versionCode \d+", f"versionCode {code}", text)
text = re.sub(r"versionName '[^']*'", f"versionName '{name}'", text)
gradle.write_text(text)
print(f"bumped to {name} (versionCode {code})")

# 2) build
subprocess.run(["./gradlew", "assembleDebug"], cwd=root, check=True)

# 3) refresh updates/ (only the latest APK is kept in the repo)
updates = root / "updates"
updates.mkdir(exist_ok=True)
for old in updates.glob("*.apk"):
    old.unlink()
apk = updates / f"HskLab-{name}.apk"
apk.write_bytes((root / "app/build/outputs/apk/debug/app-debug.apk").read_bytes())

remote = subprocess.run(
    ["git", "remote", "get-url", "origin"], cwd=root, capture_output=True, text=True
).stdout
m = re.search(r"github\.com[:/]([^/]+)/([^/.\s]+)", remote)
user, repo = m.group(1), m.group(2)

# keep the history of every release so an old install sees everything it missed
version_file = updates / "version.json"
history = []
if version_file.exists():
    try:
        old = json.loads(version_file.read_text(encoding="utf-8"))
        history = [r for r in old.get("releases", []) if r.get("versionCode") != code]
    except Exception:
        history = []
history.append({"versionCode": code, "versionName": name, "notes": notes})
history.sort(key=lambda r: r["versionCode"])

version_file.write_text(
    json.dumps(
        {
            "versionCode": code,
            "versionName": name,
            "apkUrl": f"https://raw.githubusercontent.com/{user}/{repo}/main/updates/{apk.name}",
            "notes": notes,
            "releases": history,
        },
        ensure_ascii=False,
        indent=2,
    )
    + "\n",
    encoding="utf-8",
)
print(f"published {apk.name} (history: {len(history)} releases)")

# 4) push - installed apps pick it up on their next launch
subprocess.run(["git", "add", "-A"], cwd=root, check=True)
subprocess.run(
    ["git", "commit", "-m", f"Release {name}: {notes or 'update'}"],
    cwd=root,
    check=True,
)
subprocess.run(["git", "push"], cwd=root, check=True)

# 5) tag - GitHub Actions turns the tag into a Release page with the APK attached
tag = f"v{name}"
subprocess.run(
    ["git", "tag", "-f", "-a", tag, "-m", f"HskLab {name}"], cwd=root, check=True
)
subprocess.run(["git", "push", "-f", "origin", tag], cwd=root, check=True)
print(f"pushed tag {tag} - the Release page with the APK appears on GitHub in a minute")
