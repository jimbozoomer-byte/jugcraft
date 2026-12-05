"""Read-only review of new catalogue entries against packaged vanilla-style crafting.

Reports gross ingredient and product values, never an automatic price change. A flagged
direction still needs a registry, unlock, recipe remainder and exchange eligibility check.
"""
import argparse
from collections import Counter, defaultdict
from fractions import Fraction
import json
from pathlib import Path
import zipfile

from compare_alchemy_values import amount

ROOT = Path(__file__).resolve().parents[1]
SINGLE = {"stonecutting", "smelting", "blasting", "campfire_cooking", "smoking"}


def collect(jar, tags, recipes):
    for name in sorted(jar.namelist()):
        if not name.startswith("data/") or not name.endswith(".json"):
            continue
        parts = name[:-5].split("/", 2)
        if len(parts) != 3:
            continue
        _, namespace, path = parts
        if path.startswith("recipe/"):
            recipes[namespace + ":" + path[7:]] = json.loads(jar.read(name))
        elif path.startswith("tags/item/"):
            key = namespace + ":" + path[10:]
            data = json.loads(jar.read(name))
            if data.get("replace"):
                tags[key] = []
            tags.setdefault(key, []).extend(data["values"])


def choices(value, tags, seen=frozenset()):
    if isinstance(value, list):
        return set().union(*(choices(v, tags, seen) for v in value))
    if isinstance(value, dict):
        value = value.get("id", value.get("item", "#" + value.get("tag", "")))
    if not isinstance(value, str) or not value:
        return set()
    if not value.startswith("#"):
        return {value if ":" in value else "minecraft:" + value}
    key = value[1:]
    if ":" not in key:
        key = "minecraft:" + key
    if key in seen:
        return set()
    return choices(tags.get(key, []), tags, seen | {key})


def slots(recipe):
    kind = recipe.get("type", "").removeprefix("minecraft:")
    if kind == "crafting_shaped":
        return [recipe["key"][c] for row in recipe["pattern"] for c in row if c != " "]
    if kind == "crafting_shapeless":
        return recipe["ingredients"]
    if kind in SINGLE:
        return [recipe["ingredient"]]
    return []


def mentions(value, tags):
    """Find review leads even in serializers whose yields we cannot interpret."""
    if isinstance(value, dict):
        if isinstance(value.get("tag"), str):
            yield from choices("#" + value["tag"], tags)
        for child in value.values():
            yield from mentions(child, tags)
    elif isinstance(value, list):
        for child in value:
            yield from mentions(child, tags)
    elif isinstance(value, str):
        yield from choices(value, tags)


def registry_review(registry, old, candidate, report):
    if not isinstance(registry, list) or "minecraft:paper" not in registry:
        raise ValueError("Expected the full survival-item-registry.json array from GameTest")
    present = set(registry)
    return dict(new_missing=sorted(set(candidate) - set(old) - present),
                old_missing=sorted(set(old) - present),
                unregistered_choices=sorted(set(report["absent_from_candidate"]) - present))


def tablet_review(report, recipes, tags, snapshot):
    """One craft, buying plain inputs individually, dissolving the entire result once.

    A screen of the installed warnings only. Retain every skipped reason. Other
    sources, unlocks, components, remainders and pooling can change the result.
    """
    loaded = set(snapshot["recipes"])
    plain = snapshot["plain"]
    findings = []
    for row in report["directions"]["installed"]:
        rid = row["recipe"]
        record = dict(recipe=rid)
        findings.append(record)
        if rid not in loaded:
            record["status"] = "not loaded"
            continue
        if row["output"] not in plain:
            record["status"] = "output not plain"
            continue
        groups = [[(plain[k][0], k) for k in choices(v, tags) if k in plain and plain[k][0] > 0]
                  for v in slots(recipes[rid])]
        if any(not group for group in groups):
            record["status"] = "no tablet input for a slot"
            continue
        picks = [min(group) for group in groups]
        cost = sum(price for price, _ in picks)
        _, n, d = plain[row["output"]]
        gain = row["count"] * n // d
        record.update(status="review gain" if gain > cost else "no single craft gain",
                      inputs=dict(Counter(k for _, k in picks)), cost=cost, gain=gain)
    return findings


def check(recipes, tags, old, candidate):
    fresh = set(candidate) - set(old)
    fallback = {k for k in fresh if candidate[k]["source"].startswith("fallback")}
    prices = [{k: amount(v) for k, v in table.items()} for table in (old, candidate)]
    missing, unresolved, ignored = set(), [], Counter()
    outputs, inputs = defaultdict(set), defaultdict(set)
    gains = {"installed": [], "candidate": []}
    edges = defaultdict(list)
    leads = defaultdict(list)
    touched = 0
    for rid, recipe in sorted(recipes.items()):
        result = recipe.get("result", {})
        if isinstance(result, str):
            result = {"id": result}
        raw = slots(recipe) if isinstance(result, dict) and result.get("id") else []
        if not raw:
            ignored[recipe.get("type", "?")] += 1
            for item in fallback.intersection(mentions(recipe, tags)):
                leads[item].append(rid)
            continue
        out = result["id"]
        if ":" not in out:
            out = "minecraft:" + out
        options = [choices(v, tags) for v in raw]
        involved = set().union(*options)
        if out not in fresh and not involved.intersection(fresh):
            continue
        touched += 1
        outputs[out].add(rid)
        for item in involved:
            inputs[item].add(rid)
        if any(not group for group in options):
            unresolved.append(rid)
            continue
        missing.update((involved | {out}) - set(candidate))
        count = result.get("count", recipe.get("count", 1))
        for table, name in zip(prices, gains):
            # Uncatalogued but registered items have the same one-unit default in AlchemyValues.
            pick = [min(group, key=lambda k: (table.get(k, 1), k)) for group in options]
            cost = sum((table.get(k, 1) for k in pick), Fraction())
            value = table.get(out, 1) * count
            if value > cost:
                gains[name].append(dict(recipe=rid, inputs=dict(Counter(pick)), output=out, count=count,
                                        cost=str(cost), value=str(value), difference=str(value - cost),
                                        conditional=bool(recipe.get("fabric:load_conditions"))))
        # Only count an actual reversible pair if a single material can fill every slot.
        for item in set.intersection(*options):
            if item != out and (item in fresh or out in fresh):
                edges[item, out].append((rid, Fraction(count, len(options))))
    pairs = []
    for (a, b), forward in sorted(edges.items()):
        if a >= b:
            continue
        for f, x in forward:
            for r, y in edges.get((b, a), []):
                pairs.append(dict(start=a, other=b, forward=f, reverse=r, returned=str(x * y)))
    report = {k: dict(made_by=sorted(outputs[k]), used_by=sorted(inputs[k]), inspect_other=leads[k]) for k in sorted(fallback)}
    return dict(new_entries=len(fresh), touched=touched, unresolved=unresolved, absent_from_candidate=sorted(missing),
                skipped_types_in_whole_pack=dict(sorted(ignored.items())), provisional=report, directions=gains, pairs=pairs)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("candidate", type=Path)
    parser.add_argument("--minecraft-jar", required=True, type=Path)
    parser.add_argument("--mod-jar", required=True, type=Path)
    parser.add_argument("--tablet", type=Path, help="GameTest jugcraft.tabletAuditOutput snapshot from this build")
    parser.add_argument("--registry", type=Path, help="GameTest survival-item-registry.json from the same build")
    parser.add_argument("--json", action="store_true", help="Print every finding for review")
    args = parser.parse_args()
    candidate = json.loads(args.candidate.read_bytes())
    recipes, tags = {}, {}
    with zipfile.ZipFile(args.minecraft_jar) as jar:
        collect(jar, tags, recipes)
    common = json.loads((ROOT / "tools/data/survival-reference-26.3.json").read_bytes())["tags"]
    for key, values in common.items():
        if key.startswith("c:"):
            tags.setdefault(key, []).extend(values)
    with zipfile.ZipFile(args.mod_jar) as jar:
        installed = json.loads(jar.read("data/jugcraft/alchemy/values.json"))
        collect(jar, tags, recipes)
    if any(t.get("fallback") != 1 or t.get("schema") != 1 for t in (candidate, installed)):
        parser.error("Expected schema 1 with a one-unit fallback.")
    result = check(recipes, tags, installed["items"], candidate["items"])
    if args.tablet:
        result["tablet"] = tablet_review(result, recipes, tags, json.loads(args.tablet.read_bytes()))
    if args.registry:
        result["registry"] = registry_review(json.loads(args.registry.read_bytes()), installed["items"], candidate["items"], result)
    if args.json:
        print(json.dumps(result, indent=2))
        return
    if "tablet" in result:
        print("installed plain tablet", dict(Counter(r["status"] for r in result["tablet"])))
    if "registry" in result:
        for key, rows in result["registry"].items():
            print(key, len(rows))
    for key in ("new_entries", "touched"):
        print(key, result[key])
    for key in ("provisional", "pairs", "unresolved", "absent_from_candidate"):
        print(key, len(result[key]))
    print("pairs returning more than one", sum(Fraction(p["returned"]) > 1 for p in result["pairs"]))
    for name, rows in result["directions"].items():
        print(name, "directions with higher gross output", len(rows))


if __name__ == "__main__":
    main()
