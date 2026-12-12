"""Report tablet output and pricing gaps without editing game data (OpenAI Codex, GPT-6)."""
import argparse
from collections import Counter
import csv
from fractions import Fraction
import json
import math
from pathlib import Path
from zipfile import ZipFile

import tablet_building_sets as sets

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src/main/resources"
DATA = RES / "data/jugcraft"


def read(path):
    return json.loads(path.read_text(encoding="utf-8"))


def entries(name):
    return {x if isinstance(x, str) else x["id"]
            for x in read(DATA / f"tags/item/{name}.json")["values"]}


def overlap(paths, prefix):
    def ids(folder):
        start = f"{prefix}/{folder}/"
        return {p[len(start):-5] for p in paths if p.startswith(start) and p.endswith(".json")}
    return ids("items") & ids("blockstates")


def inventory(jar):
    rows = {}
    # A blockstate and its matching item model can come from different packs.
    with ZipFile(jar) as archive:
        for namespace, family in (("minecraft", "vanilla"), ("jugcraft", "other Jugcraft")):
            prefix = "assets/" + namespace
            paths = [p.relative_to(RES).as_posix() for folder in ("items", "blockstates")
                     for p in (RES / prefix / folder).rglob("*.json")]
            if namespace == "minecraft":
                paths.extend(archive.namelist())
            for key in overlap(paths, prefix):
                rows[namespace + ":" + key] = (family, "")
    for key, data in read(RES / "jugcraft/newest_building.json")["blocks"].items():
        rows["jugcraft:" + key] = (data["collection"], data["kind"])
    for catalog in ("builders_yard", "railway", "starfall", "tideworks", "winter_fair"):
        for data in read(DATA / (catalog + ".json")):
            family = data["id"].split("_")[0] if catalog == "builders_yard" else catalog
            rows["jugcraft:" + data["id"]] = (family, data["kind"])
    for family, names in read(ROOT / "tools/data/tablet_room_furnishings.json").items():
        for name in names:
            rows["jugcraft:" + name] = (family, "furniture")
    return rows


def price(row):
    if not row:
        return "missing", "", ""
    source = row["source"]
    amount = Fraction(row["numerator"], row["denominator"])
    status = "placeholder" if "fallback" in source or "pending" in source else "recorded"
    return status, str(amount), source


def include_registry(rows, snapshot):
    """Keep non-block placement kits on the tab and real block items with different IDs."""
    if not all(k in snapshot for k in ("block_items", "building_tab", "plain")):
        raise ValueError("Export with -Djugcraft.tabletAuditBuildings=true to include the registry")
    blocks = snapshot["block_items"]
    tab = set(snapshot["building_tab"])
    for item in set(blocks) | tab:
        rows.setdefault(item, ("registered", ""))
    return blocks, tab


def availability(item, plain, value):
    entry = plain.get(item)
    if entry is None:
        return "ineligible or absent"
    cost, numerator, denominator = entry
    if not cost:
        return "no output"
    exact = Fraction(numerator, denominator)
    if value[0] != "recorded" or Fraction(value[1]) != exact or cost != math.ceil(exact):
        return "review price"
    return "available"


def check_available_prices(items, plain, current, proposed):
    """Match every formable placement against both catalogues, including older kits."""
    problems = []
    checked = 0
    for item in sorted(items):
        entry = plain.get(item)
        if not entry or not entry[0]:
            continue
        checked += 1
        for label, catalogue in (("current", current), ("candidate", proposed)):
            value = price(catalogue.get(item))
            if availability(item, plain, value) != "available":
                problems.append(f"{item} {label} {value[:2]} disagrees with live {entry}")
    if problems:
        raise ValueError(f"{len(problems)} placement price discrepancies\n" + "\n".join(problems[:20]))
    return checked


def pending_key(row):
    return row["item"], row["in_game"], row["price_status"]


def previous_gaps(path):
    with path.open(encoding="utf-8", newline="") as f:
        reader = csv.DictReader(f)
        if not {"item", "building_tab", "in_game", "price_status"} <= set(reader.fieldnames or []):
            raise ValueError("Previous CSV must include registry results")
        return {pending_key(r) for r in reader if r["building_tab"] == "yes" and r["in_game"] not in ("available", "reserved")}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--minecraft-jar", required=True, type=Path)
    parser.add_argument("--candidate", type=Path, help="Optional separate price rebuild to compare")
    parser.add_argument("--out", required=True, type=Path, help="Review CSV outside game resources")
    parser.add_argument("--tablet", type=Path, help="Optional in-game export including the building tab and block items")
    parser.add_argument("--fail-new", type=Path, metavar="PREVIOUS_CSV",
                        help="Fail on new unresolved Building Blocks tab entries compared with an earlier registry report")
    parser.add_argument("--pending-out", type=Path, help="Write just the outstanding tab rows for review")
    parser.add_argument("--check-prices", action="store_true",
                        help="Compare every formable placement in the export with both current and rebuilt prices")
    args = parser.parse_args()
    if args.check_prices and not (args.tablet and args.candidate):
        parser.error("--check-prices needs both --tablet and --candidate")
    if (args.fail_new or args.pending_out) and not args.tablet:
        parser.error("--fail-new and --pending-out need --tablet")
    paths = [p.resolve() for p in (args.fail_new, args.pending_out, args.out, args.tablet, args.candidate,
                                     args.minecraft_jar) if p]
    if len(set(paths)) != len(paths):
        parser.error("Keep inputs and reports in separate files")
    previous = previous_gaps(args.fail_new) if args.fail_new else set()
    allowed = entries("tablet_outputs")
    guild = entries("deepstead_shop_exclusives")
    current = read(DATA / "alchemy/values.json")["items"]
    proposed = read(args.candidate)["items"] if args.candidate else {}
    rows = inventory(args.minecraft_jar)
    if args.tablet:
        snapshot = read(args.tablet)
        blocks, tab = include_registry(rows, snapshot)
        families, denied = sets.selection()
        # Check the full decision list, even if a regression removed a pattern
        # from the tab or from the registry altogether. Never excuse a price drift.
        sets.check_snapshot(snapshot["plain"], current, families.keys() - denied.keys(), denied)
        reviews = sets.reviewed()
        reserved = tab & denied.keys()
    unresolved = set()
    counts = Counter()
    args.out.parent.mkdir(parents=True, exist_ok=True)
    with args.out.open("w", newline="", encoding="utf-8") as f:
        writer = csv.writer(f)
        header = ["item", "collection", "kind", "output_tag", "price_status", "essence", "source"]
        if args.candidate:
            header += ["candidate_status", "candidate_essence", "candidate_source"]
        if args.tablet:
            header += ["placed_block", "building_tab", "in_game", "review_reason"]
        writer.writerow(header)
        for item, (family, kind) in sorted(rows.items()):
            state = "guild exclusive" if item in guild else "listed" if item in allowed else "unlisted"
            value = price(current.get(item))
            counts[state, value[0]] += 1
            extra = price(proposed.get(item)) if args.candidate else ()
            row = [item, family, kind, state, *value, *extra]
            if args.tablet:
                status = availability(item, snapshot["plain"], value)
                if item in denied:
                    status = "reserved"
                reason = denied.get(item, reviews.get(item, {}).get("reason", ""))
                row.extend([blocks.get(item, ""), "yes" if item in tab else "no", status, reason])
                if item in tab and status not in ("available", "reserved"):
                    unresolved.add((item, status, value[0]))
            writer.writerow(row)
    for key, count in sorted(counts.items()):
        print(*key, count)
    print(sum(counts.values()), "candidates, including non-building items. Review before enabling.")

    if args.tablet:
        print(len(tab), "on Building Blocks tab,", len(tab) - len(unresolved) - len(reserved),
              "available,", len(reserved), "deliberately reserved,", len(unresolved), "unreviewed")
    if args.pending_out:
        args.pending_out.parent.mkdir(parents=True, exist_ok=True)
        with args.pending_out.open("w", newline="", encoding="utf-8") as f:
            writer = csv.writer(f, lineterminator="\n")
            writer.writerow(["item", "building_tab", "in_game", "price_status"])
            for item, reason, price_state in sorted(unresolved):
                writer.writerow([item, "yes", reason, price_state])
    if args.check_prices:
        checked = check_available_prices(rows, snapshot["plain"], current, proposed)
        print(checked, "formable placements matched both catalogues and live costs")
    if args.fail_new and unresolved - previous:
        for item, reason, price_state in sorted(unresolved - previous):
            print(item, reason, price_state)
        raise SystemExit("New unresolved building items. Review prices, permissions and restrictions.")


if __name__ == "__main__":
    main()
