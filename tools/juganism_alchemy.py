"""Derive the reviewed JUGANISM salvage catalogue. OpenAI Codex (GPT-6).

python tools/juganism_alchemy.py --minecraft-jar <26.3 jar> [--write]
Only the listed 605 IDs can change. Every row carries a provenance and a
non-formable flag. Costs use exact fractions through the entire calculation.
"""
import argparse
import csv
from collections import Counter
from dataclasses import dataclass
from fractions import Fraction as Q
import json
from pathlib import Path

import build_alchemy_values as prices

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src/main/resources"
DATA = RES / "data/jugcraft"
CATALOG = DATA / "alchemy/values.json"
J = "jugcraft:"
M = "minecraft:"


def read(path):
    return json.loads(path.read_bytes())


def rows(name):
    return read(RES / "jugcraft" / ("juganism_" + name + ".json"))


def reviewed():
    items = read(ROOT / "tools/data/juganism_valuation.json")
    if len(items) != 605 or sorted(set(items)) != items:
        raise ValueError("Unexpected JUGANISM salvage review")
    return set(items)


def amount(row):
    return Q(row["numerator"], row["denominator"])


@dataclass(frozen=True)
class Route:
    name: str
    inputs: tuple  # (allowed item IDs, quantity) for each paid material
    output: str
    quantity: int = 1
    returned: tuple = ()

    def cost(self, table):
        if any(key not in table for key, _ in self.returned):
            return None
        value = Q()
        for choices, n in self.inputs:
            available = [table[k] for k in choices if k in table]
            if not available:
                return None
            value += min(available) * n
        for k, count in self.returned:
            value -= table[k] * count
        return value / self.quantity


def slot(key, count=1):
    return {key}, Q(count)


# Smelting and grinding preserve these two forms of the same metal. Their
# infuser alternatives are processing gains on mined resources, so check
# those separately against withdrawal costs, including the cheaper carbon.
PROCESSED = {J+"juganism/processing/netherite/scrap_to_dust",
             J+"juganism/processing/steel/enriched_iron_to_dust"}


def routes(targets, edges, expand):
    """Use real stack counts, tags, retained catalysts and reusable containers."""
    for name, inputs, product, n in edges:
        if product not in targets and not any(choices & targets for choices in inputs):
            continue
        inputs, n = prices.copy_yield(inputs, product, n)
        containers = (M+"bucket", M+"glass_bottle")
        returned = tuple((item, count) for item in containers
                         if (count := prices.credit(name, inputs, {k: int(k == item) for k in containers})))
        yield Route(name, tuple((slot, 1) for slot in inputs), product, n, returned)

    # The mechanical operations consume JE. Give no salvage credit for power
    # or freely generated gases. Reusable dies in the stamping machine stay put.
    conversions = rows("conversions")
    for job in read(RES/"assets/jugcraft/juganism/jobs.json"):
        result = job["result"]
        operation = job["type"]
        inputs = [(expand(job["ingredient"]), job.get("input_count", 1))]
        for key in ("extra_input", "third_input"):
            if key in job and operation != J+"juganism_stamping":
                extra = job[key]
                inputs.append((expand(extra["ingredient"]), extra["count"]))
        # Keep old-to-old intermediates, e.g. hedge -> sticks -> sawdust.
        # The Planter grows new crops using nutrient solution. It is not
        # a reversible conversion of the single item in its seed slot.
        if operation == J+"juganism_planting":
            continue
        # The most efficient enriched feed pays the least per unit. Only
        # count finite solid inputs for infusing. Compressor gases can arrive
        # through a network and need no extra value in the finished material.
        if operation == J+"metallurgic_infusing":
            feeds = conversions.get(job["infusion"], [])
            if feeds:
                # Each can supply the same recipe using a different quantity.
                for feed, units in feeds:
                    yield Route(job["id"]+" via "+feed,
                                (*inputs, slot(feed, Q(job["units"], units))),
                                result["id"], result.get("count", 1))
                continue
        byproducts = ()
        if job.get("secondary") and job["secondary"]["chance"] == 1:
            second = job["secondary"]["result"]
            byproducts = ((second["id"], second.get("count", 1)),)
            # Both sides can feed another job. In particular a torch can
            # refund its stick and its fuel, which in turn can be crushed.
            yield Route(job["id"]+" secondary", tuple(inputs),
                        second["id"], second.get("count", 1),
                        ((result["id"], result.get("count", 1)),))
        yield Route(job["id"], tuple(inputs), result["id"], result.get("count", 1), byproducts)

    for plan in rows("forging"):
        inputs = [slot(plan["input"])]
        if plan["kind"] == "circuit":
            inputs += [slot(J+alloy+"_alloy", n) for alloy, n in
                       zip(("infused", "reinforced", "atomic"), plan["costs"][1:]) if n]
        yield Route("forge "+plan["kind"]+" from "+plan["input"], tuple(inputs),
                    plan["result"], plan["count"])

    for job in rows("refinery"):
        if job["result"] in targets:
            for consumed, count, *_ in job["levels"]:
                yield Route("refinery "+job["ingredient"],
                            ((expand(job["ingredient"]), consumed),), job["result"], count)

    # Carry the actual dissolved material yield through the 1:1 washer to
    # crystallization. This catches the ten-crystal, three-raw-ore route.
    slurry = rows("slurry")
    crystals = {r["metal"]: r for r in slurry if r["step"] == "crystallizing" and r.get("metal")}
    for job in slurry:
        def materials():
            return tuple((expand(raw), count) for raw, count in job["items"])
        if job["step"] == "dissolving" and job.get("metal") in crystals:
            crystal = crystals[job["metal"]]
            output, n = crystal["results"][0]
            volume = job["fluid_results"][0][1]
            units = crystal["fluids"][0][1]
            if volume % units:
                raise ValueError("Unaccounted slurry in "+job["id"])
            yield Route("slurry "+job["id"], materials(), output, n*volume//units)
        if len(job["results"]) != 1 or not job["items"]:
            continue
        output, n = job["results"][0]
        if job["id"] == "substrate/ethene_oxygen":
            # Nine hydrogen batches produce nine substrate and 900 ethylene.
            # Expand one substrate into eight. The remaining 800 ethylene
            # condenses to supply all sixteen pellets at 50 mB each.
            feed = next(s for s in slurry if s["id"] == "substrate/water_hydrogen")
            if ([m for k, m in feed["items"]] != [2] or job["items"] != feed["results"]
                    or [J+"liquid_ethene", 50] not in job["fluids"] or n != 1):
                raise ValueError("Review changed HDPE material balance")
            yield Route("reactor HDPE batch", tuple((expand(k), m * 9) for k, m in feed["items"]),
                        output, 16)
            continue
        if output not in targets and job["step"] != "reacting":
            continue
        if job["id"] == "substrate/water_ethene":
            # Water + hydrogen + two bio fuel makes a substrate AND 100
            # ethylene. That pair makes eight substrate, once. The output
            # cannot feed the next batch without another 100 ethylene.
            feed = next(s for s in slurry if s["id"] == "substrate/water_hydrogen")
            if feed["fluid_results"][0] != job["fluids"][0] or feed["results"] != job["items"]:
                raise ValueError("Review changed substrate returns")
            yield Route("substrate including ethylene",
                        tuple((expand(k), m) for k, m in feed["items"]), output, n)
        else:
            yield Route("reactor "+job["id"], materials(), output, n)


def anchors(targets, table):
    # Osmium is the sole new reference tag. Its natural forms cover the
    # largest end-to-end batch, including stored raw ore. Other metals retain
    # their historical raw prices even where processing can improve yield.
    units = read(ROOT / "tools/data/alchemy_value_seeds.json")["tags"]["c:ingots/osmium"]
    yield J+"osmium_ingot", Q(units), "reference tag c:ingots/osmium"
    for row in rows("refinery"):
        if row["result"] != J+"osmium_ingot":
            continue
        raw = row["ingredient"] == "#c:raw_materials/osmium"
        if raw or row["ingredient"] == "#c:ores/osmium":
            value = units * max(Q(m, n) for n, m, *_ in row["levels"])
            for item in (["raw_osmium"] if raw else ["osmium_ore", "deepslate_osmium_ore"]):
                yield J+item, value, "local maximum osmium refinery yield"
    for key in targets:
        if key.endswith("_bucket"):
            yield key, table[M+"bucket"], "local returnable bucket"
    for item in ("antimatter_pellet", "lithium_dust"):
        yield J+item, Q(1), "local fluid-only crystallization salvage"



def withdrawal_costs(table, targets, paths, edges, ids=None):
    """Bound even multi-step crafts from the public pattern list.

    Include optional and temporarily disabled tags' individual entries.
    Use a lower bound on purchases. A batch costs ceil(count * price),
    so rounding per piece would overstate the cost of slabs and other cuts.
    """
    if ids is None:
        permitted = read(DATA / "tags/item/tablet_outputs.json")["values"]
        ids = {k if isinstance(k, str) else k["id"] for k in permitted}
    if ids & targets:
        raise ValueError("Salvage item still in the tablet output tag")
    costs = {k: table[k] for k in ids & table.keys()}
    via = {}
    # Every edge is a real recipe with a positive yield. Refuse a growing
    # cycle rather than approximating its return after a fixed number of turns.
    crafts = [(name, *prices.copy_yield(slots, out, n), out) for name, slots, out, n in edges]
    for _ in range(64):
        changed = False
        for name, slots, n, out in crafts:
            if not all(s & costs.keys() for s in slots):
                continue
            credit = prices.credit(name, slots, table)
            paid = sum(min(costs[x] for x in s if x in costs) for s in slots)
            value = (paid - credit) / n
            if value > 0 and (out not in costs or value < costs[out]):
                costs[out], via[out], changed = value, name, True
        for path in paths:
            value = path.cost(costs)
            out = path.output
            if value is not None and value > 0 and (out not in costs or value < costs[out]):
                costs[out], via[out], changed = value, path.name, True
        if not changed:
            return costs, via
    raise ValueError("Review compounding recipe chain")


def calculate(records, edges, expand, targets=None):
    targets = reviewed() if targets is None else targets
    table = {k: amount(v) for k, v in records.items() if k not in targets}
    paths = sorted(routes(targets, edges, expand), key=lambda x: x.name)
    keys = {k for path in paths for choices, _ in path.inputs for k in choices}
    unlisted = keys - table.keys() - targets
    # Unpriced, registered vanilla components dissolve for one. This includes
    # elytra. Do not invent a rarity bonus for repairing or upgrading one.
    for key in unlisted:
        table[key] = Q(1)
    sources = {}
    for item, value, why in anchors(targets, table):
        if item in targets:
            table[item], sources[item] = value, why
    attainable, via = withdrawal_costs(table, targets, paths, edges)
    for key in sorted(targets & attainable.keys()):
        if key not in table or attainable[key] < table[key]:
            table[key] = attainable[key]
            sources[key] = "recipe "+via[key]+" via tablet ingredients"
    for _ in range(len(targets) + 1):
        changed = False
        for path in paths:
            if path.output not in targets or path.name.partition(" via ")[0] in PROCESSED:
                continue
            value = path.cost(table)
            if value is None:
                continue
            if value <= 0:
                raise ValueError(f"Unfunded output from {path.name}")
            if path.output not in table or value < table[path.output]:
                table[path.output] = value
                sources[path.output] = "recipe " + path.name
                changed = True
        if not changed:
            break
    else:
        raise ValueError("Cycle increases the total yield")
    if targets - table.keys():
        raise ValueError(f"Missing salvage prices for {sorted(targets - table.keys())}")
    for key in targets:
        price = table[key]
        if (not 0 < price <= 10**9 or max(price.numerator, price.denominator) > 2**63-1
                or (key in attainable and price > attainable[key])):
            raise ValueError(f"Unsafe salvage price for {key}: {price}")
    result = {k: dict(numerator=table[k].numerator, denominator=table[k].denominator,
                      source=sources[k], formable=False) for k in sorted(targets)}
    return result, paths, table


def check_registry(snapshot, generated):
    """Compare the actual loaded prices and withdrawal rights at server start."""
    registry = snapshot["plain"]
    failures = [k for k, v in generated.items()
                if registry.get(k) != [0, v["numerator"], v["denominator"]]]
    if failures:
        raise ValueError(f"Check registered prices and withdrawal rights for {failures[:10]}")


def report(path, generated, table, paths, edges):
    costs, via = withdrawal_costs(table, set(generated), paths, edges)
    with path.open("w", newline="", encoding="utf-8") as stream:
        rows = csv.writer(stream)
        rows.writerow(["item", "salvage", "formable", "basis", "cost from patterns", "last conversion"])
        for item, record in generated.items():
            rows.writerow([item, table[item], record["formable"], record["source"],
                           costs.get(item, ""), via.get(item, "")])
    print(f"{len(costs.keys() & generated.keys())} reachable salvage outputs checked")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--minecraft-jar", required=True)
    parser.add_argument("--write", action="store_true")
    parser.add_argument("--tablet", type=Path, help="Run against a SurvivalRecipeGameTests registry export")
    parser.add_argument("--report", type=Path, help="Save the reviewed costs and limiting routes as CSV")
    args = parser.parse_args()
    if args.write and args.tablet:
        parser.error("Rebuild the catalogue first, then check against a new server export")
    if args.report and args.report.resolve() in {CATALOG.resolve(), Path(args.minecraft_jar).resolve(),
                                                args.tablet and args.tablet.resolve()}:
        parser.error("Choose a separate report file")
    recipes, expand = prices.recipe_data(args.minecraft_jar)
    edges, _ = prices.recipe_edges(recipes, expand)
    document = read(CATALOG)
    current = document["items"]
    generated, paths, table = calculate(current, edges, expand)
    changed = {k for k in generated if generated[k] != current.get(k)}
    print(f"{len(generated)} salvage records, {len(changed)} changes, {len(paths)} routes")
    print(Counter(v["source"].split()[0] for v in generated.values()))
    if args.report:
        report(args.report, generated, table, paths, edges)
    if args.tablet:
        check_registry(read(args.tablet), generated)
        print(f"Registry verified all {len(generated)} salvage-only prices")
    if changed and not args.write:
        raise SystemExit("Checked-in JUGANISM salvage records differ")
    if args.write:
        document["items"] = dict(sorted((current | generated).items()))
        CATALOG.write_text(json.dumps(document, indent=2)+"\n", encoding="utf8", newline="\n")


if __name__ == "__main__":
    main()
