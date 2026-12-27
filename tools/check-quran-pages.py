#!/usr/bin/env python3
import json
from pathlib import Path

root = Path(__file__).resolve().parent.parent
special = {
    536: ("85-86", 14, 1),
    2434: ("317-318", 14, 2),
    2824: ("354-355", 14, 2),
    2830: ("355-356", 12, 1),
}

for name, expected_ayahs in (("hafs_smart", 6236), ("warsh", 6214)):
    path = root / "app/src/main/assets/quran" / f"{name}.json"
    ayahs = json.loads(path.read_text(encoding="utf-8"))
    assert len(ayahs) == expected_ayahs, (name, len(ayahs))
    assert len({ayah["sura_no"] for ayah in ayahs}) == 114
    pages = {}
    for ayah in ayahs:
        raw = str(ayah["page"])
        parts = [int(part) for part in raw.split("-")]
        assert 1 <= parts[0] <= parts[-1] <= 604
        for page in range(parts[0], parts[-1] + 1):
            pages.setdefault(page, []).append(ayah)
    assert set(pages) == set(range(1, 605)), (name, sorted(set(range(1, 605)) - set(pages)))
    assert all(pages.values())
    if name == "warsh":
        ranges = {ayah["id"]: (ayah["page"], ayah["line_start"], ayah["line_end"]) for ayah in ayahs if isinstance(ayah["page"], str)}
        assert ranges == special, ranges
        for ayah_id, (raw, start, end) in special.items():
            assert start > end
            first, last = (int(part) for part in raw.split("-"))
            for page in (first, last):
                records = [ayah for ayah in pages[page] if ayah["id"] == ayah_id]
                assert len(records) == 1 and records[0]["aya_text"], (ayah_id, page)
    print(f"PASS: {name}: {len(ayahs)} ayahs, 114 surahs, 604 bundled pages")

print("PASS: four Warsh ranges retain their original text and reversed lines on both referenced pages")
