"""Export search terms from the registry GameTest for the local Jugcraft player guide."""
import argparse
from collections import defaultdict
import json
from pathlib import Path
import re

LANG = Path(__file__).resolve().parents[1] / "src/main/resources/assets/jugcraft/lang/en_us.json"


def build(audit, language):
    families = defaultdict(list)
    if not audit:
        raise ValueError("Expected a nonempty registry audit")
    for path, terms in audit.items():
        if not re.fullmatch("[a-z0-9_./-]+", path) or len(terms) < 2:
            raise ValueError(f"Invalid registry row {path}")
        key = "jugcraft." + path.replace("/", ".")
        name = language.get("item." + key) or language.get("block." + key)
        if not name:
            raise ValueError(f"No display name for {path}")
        families[tuple(terms)].append([name, path])
    return [
        {"terms": terms, "items": sorted(items, key=lambda row: (row[0].casefold(), row[1]))}
        for terms, items in sorted(families.items())
    ]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("audit", type=Path, help="jugcraft-families.json from -Djugcraft.familyAudit=true")
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    groups = build(json.loads(args.audit.read_bytes()), json.loads(LANG.read_bytes()))
    args.output.parent.mkdir(exist_ok=True, parents=True)
    args.output.write_text(json.dumps(groups, ensure_ascii=False, separators=(",", ":")) + "\n", encoding="utf-8")
    print(f"Exported {sum(len(group['items']) for group in groups)} names in {len(groups)} groups")


if __name__ == "__main__":
    main()
