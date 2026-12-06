"""Compare a rebuilt candidate with the installed table, without publishing prices."""
import argparse
import json
from collections import Counter
from fractions import Fraction
from pathlib import Path

TABLE = Path(__file__).resolve().parents[1] / "src/main/resources/data/jugcraft/alchemy/values.json"
SANDS = """cerium_oxide neodymium_oxide yttrium_oxide garnet_grit garnet_sanding_block
garnet_abrasive_head cerium_polishing_head neodymium_magnet neodymium_drone_motor
tilt_rotor_nacelle superconducting_motor superconducting_lift_fan zirconia_blank
zirconia_charge zirconia_insert zirconia_powder zirconia_precursor""".split()


def amount(row):
    return Fraction(row["numerator"], row["denominator"])


def compare(old, new):
    common = sorted(old.keys() & new.keys())
    changed = [k for k in common if amount(old[k]) != amount(new[k])]
    sources = [k for k in common if old[k] != new[k] and amount(old[k]) == amount(new[k])]
    added = sorted(new.keys() - old.keys())
    return {
        "existing": len(old), "candidate": len(new),
        "changed": {k: [str(amount(old[k])), str(amount(new[k]))] for k in changed},
        "same_value_other_record": sources, "removed": sorted(old.keys() - new.keys()),
        "added_by_source": dict(Counter(new[k]["source"].split()[0] for k in added)),
        "added": added,
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("candidate", type=Path)
    parser.add_argument("--baseline", type=Path, default=TABLE, help="Compare against a saved catalogue instead of the current one.")
    parser.add_argument("--check-sands", action="store_true", help="Require all 17 sand records and sources to match.")
    parser.add_argument("--json", action="store_true", help="Print full difference lists as JSON.")
    args = parser.parse_args()
    before, after = (json.loads(f.read_text(encoding="utf8")) for f in (args.baseline, args.candidate))
    for field in ("schema", "fallback"):
        if before[field] != after[field]:
            parser.error(f"{field} changed")
    old, new = before["items"], after["items"]
    report = compare(old, new)
    if args.check_sands:
        keys = ["jugcraft:" + name for name in SANDS]
        wrong = [key for key in keys if key not in old or old[key] != new.get(key)]
        if wrong:
            parser.error(f"Sand entries missing or different: {wrong}")
        report["matching_sands"] = {k: str(amount(old[k])) for k in keys}
    if not args.json:
        report["added"] = len(report["added"])
    print(json.dumps(report, indent=2))


if __name__ == "__main__":
    main()
