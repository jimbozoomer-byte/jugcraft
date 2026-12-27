"""Price reviewed building sets and check their tablet permissions. OpenAI Codex (GPT-6).

Run with --minecraft-jar <26.3 client jar>. Default is a read-only verification.
--write updates just reviewed prices and appends missing explicit entries, preserving
optional entries, order, historical roots and unrelated server economy decisions.
"""
import argparse
import csv
import json
import math
from zipfile import ZipFile
from fractions import Fraction
from pathlib import Path

import build_alchemy_values as prices

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src/main/resources"
DATA = RES / "data/jugcraft"
VALUES = DATA / "alchemy/values.json"
OUTPUTS = DATA / "tags/item/tablet_outputs.json"
COLORS = "white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black".split()
COLLECTIONS = {"stoneworks", "chiselworks", "doorworks", "windowworks", "stairworks",
               "fenceworks", "bridgeworks", "factoryworks", "pathworks", "holidayworks", "lightworks",
               "furnitureworks", "homeworks"}
# These finishes become an excluded raw material in a single stonecutter operation.
RESERVED = {"minecraft:"+s+"_block" for s in "coal diamond emerald gold iron lapis quartz redstone".split()}


FAIR_PRIZES = {"fair_champion", "fair_fertility_rosette", "fair_hardiness_rosette", "fair_hearth_fleece",
               "fair_pearl_flake", "fair_sunny_down", "fair_vigour_rosette", "fair_winter_velvet", "fair_yield_rosette"}


def read(path):
    return json.loads(path.read_text(encoding="utf-8"))


def save(path, obj):
    path.write_text(json.dumps(obj, indent=2, ensure_ascii=False)+"\n", encoding="utf-8", newline="\n")


def ids(tag):
    return {v if isinstance(v, str) else v["id"] for v in tag["values"]}


def amount(row):
    return Fraction(row["numerator"], row["denominator"])


def record(value, source):
    return dict(numerator=value.numerator, denominator=value.denominator, source=source)


def reviewed():
    """Track explicit decisions, including off-tab inputs needed to price the finishes."""
    rows = {}
    for group in read(ROOT / "tools/data/tablet_building_review.json"):
        if type(group["allow"]) is not bool or not group["reason"] or not group["items"]:
            raise ValueError(f"Invalid review for {group['family']}")
        for key in group["items"]:
            if key in rows:
                raise ValueError(f"Duplicate building review for {key}")
            rows[key] = group
    return rows


def selection():
    """A finite review list. No runtime permission from registry name or mod namespace."""
    family, denied = {}, {}
    for entry in read(DATA / "builders_yard.json"):
        name = entry["id"]
        family["jugcraft:"+name] = name.split("_")[0]
    for name, block in read(RES / "jugcraft/newest_building.json")["blocks"].items():
        if block["collection"] not in COLLECTIONS:
            continue
        if name == "homeworks_falling_liquid":  # Technical flow display
            continue
        key = "jugcraft:"+name
        family[key] = block["collection"]
        if block.get("base") in RESERVED:
            denied[key] = "Stonecuts back to "+block["base"]
    for color in COLORS:
        for shape in ("slab", "stairs"):
            family[f"minecraft:{color}_concrete_{shape}"] = "colored concrete"
        family["jugcraft:jimta_cf_wall_"+color] = "construction foam"
    for part in ("concrete", "concrete_slab", "concrete_stairs", "blastproof_concrete",
                 "blastproof_concrete_slab", "blastproof_concrete_stairs"):
        family["jugcraft:"+part] = "concrete"
    for suffix in ("", "_slab", "_stairs", "_wall"):
        family["jugcraft:bastion_concrete"+suffix] = "concrete"
    for group in ("railway", "tideworks", "winter_fair", "starfall"):
        for entry in read(DATA / (group+".json")):
            name = entry["id"]
            if name.startswith("starfall_sample_") or name in FAIR_PRIZES:
                continue
            family["jugcraft:"+name] = group
    for group, names in read(ROOT / "tools/data/tablet_winter_building.json").items():
        for name in names:
            family["jugcraft:"+name] = group
    family["jugcraft:giant_santa_hat"] = "winter"
    for name in ("pocket_santa_sleigh", "little_elf_bearer", "gold_ribbon_parcel"):
        family["jugcraft:" + name] = "winter"
    for shop in ("pet", "blacksmith", "cosmetics", "general_store", "furniture"):
        family["jugcraft:snowy_" + shop + "_sign"] = "winter"
    for name in ("winterberry_fireplace", "winterberry_mantel_spray", "brass_rail_firewood_stand",
                 "cranberry_slatted_armchair", "tartan_sled_lounger", "walnut_serving_tray",
                 "fireside_cocoa_mug", "holly_green_parcel", "cranberry_parcel", "cranberry_carry_lantern"):
        family["jugcraft:" + name] = "winter"
    for name in ("trail_cot", "trail_director_chair", "ivy_log_bench",
                 "gabled_trail_shelter", "canvas_sling_chair", "leaf_ceiling_fan",
                 "bracket_cage_lantern", "trail_compass_clock", "ram_skull_mount",
                 "trail_map_drawers", "ivy_bracket_shelf", "blue_message_bottle",
                 "trail_picnic_basket", "expedition_trunk", "trail_binoculars",
                 "brass_trail_telescope", "expedition_board", "expedition_floor_chart"):
        family["jugcraft:" + name] = "woodland"
    for group, names in read(ROOT / "tools/data/tablet_room_furnishings.json").items():
        for name in names:
            family["jugcraft:" + name] = group
    for key in ids(read(DATA / "tags/item/deepstead_shop_exclusives.json")) & family.keys():
        denied[key] = "Guild exclusive"
    for key, group in reviewed().items():
        if key in family:
            raise ValueError(f"Already reviewed {key} in {family[key]}")
        family[key] = group["family"]
        if not group["allow"]:
            denied[key] = group["reason"]
    return family, denied


def solve(existing, targets, edges):
    """Rebuild these products from outside inputs. An old fallback or a circular
    one-to-one stonecut can never seed a price. Keep exact rational batch yields."""
    base = {k: amount(v) for k,v in existing.items() if k not in targets}
    if base["minecraft:water_bucket"] != base["minecraft:bucket"]:
        raise ValueError("Review the returned bucket credit before pricing concrete")
    result = {}
    relevant = [(rid, out, *prices.copy_yield(inputs, out, n))
                for rid, inputs, out, n in edges if out in targets]
    for _ in range(len(targets)+1):
        changed = False
        for rid, out, inputs, n in relevant:
            costs = [min((base[k] for k in slot if k in base), default=None) for slot in inputs]
            if not costs or None in costs:
                continue
            cost = (sum(costs)-prices.credit(rid,inputs,base))/n
            if cost <= 0:
                raise ValueError(f"Invalid price in {rid}")
            if out not in base or cost < base[out]:
                base[out] = cost
                result[out] = record(cost, "recipe "+rid)
                changed = True
        if not changed:
            break
    else:
        raise ValueError("Review a shrinking conversion cycle")
    if targets-result.keys():
        raise ValueError(f"No priced recipe for {sorted(targets-result.keys())[:12]}")
    # A cheap alternative with an unknown price must not silently disappear.
    for rid, out, inputs, n in relevant:
        for slot in inputs:
            available = [k for k in slot if k in base]
            if not available:
                raise ValueError(f"{rid} has no priced ingredient for {sorted(slot)[:3]}")
            for k in available:
                if k in targets or base[k] != min(base[i] for i in available):
                    continue
                if "fallback" in existing[k]["source"]:
                    raise ValueError(f"{rid} depends on provisional {k}")
    # Keep an existing, equally cheap recipe citation only if it is still valid.
    for rid, out, inputs, n in relevant:
        if existing.get(out, {}).get("source") == "recipe "+rid and amount(existing[out]) == base[out]:
            if sum(min(base[k] for k in slot if k in base) for slot in inputs)-prices.credit(rid,inputs,base) == n*base[out]:
                result[out] = existing[out]
    return result


def check_routes(old, updated, edges, added, permitted):
    """Reject new profitable directions, including those downstream of a repriced item.
    Ignore optional aliases absent from this catalogue. The registry tests cover loaded IDs."""
    before = {k:amount(v) for k,v in old.items()}
    after = {k:amount(v) for k,v in updated.items()}
    changed = {k for k in after if before.get(k) != after[k]}
    def margin(table, rid, inputs, out, n):
        choices = [min((table[k] for k in slot if k in table), default=None) for slot in inputs]
        if None in choices or out not in table:
            return None
        return n*table[out]+prices.credit(rid,inputs,table)-sum(choices)
    watch = changed | added
    issues = []
    for rid, inputs, out, n in edges:
        if out in RESERVED and any(added.intersection(slot) for slot in inputs):
            issues.append(f"{rid} would recover reserved {out}")
        if out not in watch and not any(watch.intersection(slot) for slot in inputs):
            continue
        gain = margin(after, rid, inputs, out, n)
        if gain is None or gain <= 0:
            continue
        previous = margin(before, rid, inputs, out, n)
        if previous is None or gain > previous or all(any(k in permitted for k in slot) for slot in inputs):
            issues.append(f"{rid} gains {gain} essence per batch")
    if issues:
        raise ValueError("\n".join(issues[:20]))


def check_upgrade(previous_mod, updated, edges, permitted):
    """Recheck changes against the previous package even after regenerating in place."""
    with ZipFile(previous_mod) as previous:
        before = json.loads(previous.read(VALUES.relative_to(RES).as_posix()))["items"]
        existing = ids(json.loads(previous.read(OUTPUTS.relative_to(RES).as_posix())))
    removed = existing - permitted
    if removed:
        raise ValueError(f"Lost {len(removed)} previous tablet permissions. Review {sorted(removed)[:20]}")
    added = permitted - existing
    check_routes(before, updated, edges, added, permitted)
    return len(existing), len(added)


def check_snapshot(plain, values, wanted, denied):
    """Compare the loaded registry's [form cost, reclaim numerator, denominator] for plain stacks."""
    issues = []
    for key in sorted(set(wanted) | set(denied)):
        if key not in plain:
            issues.append(f"{key} missing from the game registry export")
            continue
        value = amount(values[key])
        expected = [0 if key in denied else math.ceil(value), value.numerator, value.denominator]
        if plain[key] != expected:
            issues.append(f"{key} expected {expected}, got {plain[key]}")
    if issues:
        raise ValueError(f"{len(issues)} tablet discrepancies\n" + "\n".join(issues[:20]))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--minecraft-jar", type=Path, required=True)
    parser.add_argument("--previous-mod", type=Path,
                        help="Check for removed permissions and profitable changes since a previous Jugcraft jar")
    parser.add_argument("--write", action="store_true")
    parser.add_argument("--report", type=Path)
    parser.add_argument("--tablet", type=Path, help="Verify the SurvivalRecipeGameTests registry export")
    args = parser.parse_args()
    doc, tag = read(VALUES), read(OUTPUTS)
    existing = doc["items"]
    family, denied = selection()
    wanted = family.keys()-denied.keys()
    allowed = ids(tag)
    if allowed & denied.keys():
        raise ValueError(f"Review restricted outputs {sorted(allowed & denied.keys())[:8]}")
    edges, _ = prices.recipe_edges(*prices.recipe_data(args.minecraft_jar))
    updated = dict(existing)
    for key, (value, source) in prices.building_roots().items():
        updated[key] = record(Fraction(value),source)
    # Some restricted crafts also need exact reclaim values.
    recent = reviewed()
    # Preserve separately valued harvests and natural materials. Rebuild the
    # remaining finishes from their actual recipes, including returned buckets.
    natural = {"jugcraft:" + s for s in (
        "ribbits_mossy_oak_planks", "banana_stem", "bramble_bush_leaves", "cinnamon_log", "forbidden_aurum_leaves",
        "forbidden_aurum_sapling", "forbidden_yellow_orchid",
        "stripped_cinnamon_log", "tree_fern_trunk")}
    # An axe strips the bark without changing the log's price. The offline
    # catalogue establishes log and walnut alias prices independently of crafts.
    for k, group in recent.items():
        if group["family"] == "Stripped forest timber":
            raw = k.replace("_stripped_", "_")
            if amount(updated[k]) != amount(updated[raw]):
                raise ValueError(f"Stripping changes the price of {raw}")
            if k.endswith("_log") or "_walnut_" in k:
                natural.add(k)
    auxiliary = {"jugcraft:wayfarer_berth_card", "jugcraft:curd_cap", "jugcraft:crescent_cream_wheel",
                 "jugcraft:sugartea_cupcake", "jugcraft:krampus_gilt_bellstone",
                 "jugcraft:organic_compost", "jugcraft:rice_bale",
                 "jugcraft:forbidden_clibano_core", "jugcraft:forbidden_darkstone_pedestal",
                 "jugcraft:forbidden_utrem_jar", "jugcraft:jugtania_quartz_sunny",
                 "jugcraft:nouveau_ritual_sunrise"}
    auxiliary.update(k for k,v in recent.items() if v["family"] in {"Martian farming","Milkglass porch","Bellmarket shellfish beds","Drift Harbor work and food","Orchid flotilla harvests and flight"})
    auxiliary.update(("jugcraft:honey_pear_tart", "jugcraft:silverbee_hive"))
    auxiliary.update(("jugcraft:jugtania_corporea_brick", "jugcraft:jugtania_shimmerwood_planks"))
    auxiliary.update(k for k, v in recent.items() if v["family"] == "Reversible magic slabs")
    auxiliary.update(k for k in recent if k.startswith("minecraft:waxed_"))
    auxiliary.update(k for k,v in recent.items() if v["family"]=="Flight systems" and k!="jugcraft:eva_full_cylinder")
    auxiliary.update("jugcraft:" + k for k in (
        "lunar_aging_rack", "lunar_cheese_press", "milkglass_vat", "moon_milk_can",
        "crater_swiss_fondue", "crescent_cream_toast", "sunwheel_tart", "glazier_date_mat"))
    auxiliary.update(k for k, v in recent.items() if v["family"] == "Lunar field survey")
    targets = (family.keys() - recent.keys()) | wanted | auxiliary
    updated.update(solve(updated, targets - natural - prices.building_roots().keys(), edges))
    updated["jugcraft:eva_full_cylinder"] = record(amount(updated["jugcraft:eva_air_cylinder"]), "local refillable air cylinder")
    updated["jugcraft:milkglass_water"] = record(amount(updated["jugcraft:milkglass_cup"]), "local refillable cup")
    for key, whole, n, source in prices.dairy_portions():
        updated[key] = record(amount(updated[whole])/n, source)
    for key, material, source in prices.press_patterns():
        updated[key] = record(amount(updated[material]),source)
    check_routes(existing, updated, edges, wanted, allowed|wanted)
    if args.previous_mod:
        if args.report and args.report.resolve() == args.previous_mod.resolve():
            parser.error("Choose a report path separate from the previous mod")
        retained, added = check_upgrade(args.previous_mod, updated, edges, allowed | wanted)
        print(f"Retained {retained} previous permissions and added {added}. Checked changes against {len(edges)} recipe routes.")
    missing = wanted-allowed
    changes = {k for k,v in updated.items() if existing.get(k)!=v}
    if args.tablet:
        check_snapshot(read(args.tablet)["plain"], updated, wanted, denied)
        print(f"Registry matched {len(wanted)} allowed and {len(denied)} reserved patterns")
    unpriced = sorted(family.keys() - updated.keys())
    if unpriced:
        raise ValueError(f"Reviewed items missing prices {unpriced[:20]}")
    if args.report:
        with args.report.open("w", encoding="utf-8", newline="") as f:
            writer = csv.writer(f)
            writer.writerow(["item","family","essence","source","decision"])
            for k in sorted(family):
                writer.writerow([k, family[k], amount(updated[k]), updated[k]["source"], denied.get(k,"allow")])
    print(f"{len(wanted)} approved, {len(denied)} reserved, {len(missing)} missing, {len(changes)} prices to write")
    if not args.write and (missing or changes):
        raise SystemExit("Review the report and run with --write to apply")
    if args.write:
        doc["items"] = updated
        save(VALUES, doc)
        tag["values"].extend(sorted(missing))
        save(OUTPUTS, tag)


if __name__ == "__main__":
    main()
