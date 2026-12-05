import json
from pathlib import Path

eng = json.loads(Path("Lang/eng.json").read_text(encoding="utf-8"))
for p in sorted(Path("Lang").glob("*.json")):
    if p.name.endswith("commands.json") or p.name in ("eng.json", "download-ids.json"):
        continue
    data = json.loads(p.read_text(encoding="utf-8"))
    miss = [k for k in eng if k not in data]
    label = data.get("action_box_kind_launcher_settings", "")
    print(f"{p.name:16} missing={len(miss):3} ls={label[:48]!r}")
