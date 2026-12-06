"""Check the optional creative buildings and export portable packs and building lists.

Read only the five source templates in docs/examples. Never open a game save.
Authored by OpenAI Codex (GPT-6).
"""

import argparse
from collections import Counter
import csv
import hashlib
import json
from pathlib import Path
import zipfile

import builders_yard
import nouveau_nbt


ROOT = Path(__file__).resolve().parents[1]
EXAMPLES = ROOT / "docs/examples"
STRUCTURES = Path("data/jugcraft_examples/structure")
RESOURCES = ROOT / "src/main/resources"
AIR = "minecraft:air"
WATER = "minecraft:water"
PACKS = {
    "daylight-factories": {
        "pattern_shop": ("Pattern Shop", (31, 12, 22)),
        "sunline_dispatch": ("Sunline Dispatch", (47, 21, 34)),
    },
    "three-buildings": {
        "gate": ("Three Banners", (23, 22, 21)),
        "hall": ("Hart Hall", (15, 17, 18)),
        "factory": ("North Mill", (27, 21, 25)),
    },
}


def plain(kind, value):
    """Remove the wire types from the existing NBT reader's compounds and lists."""
    if kind == 10:
        return {key: plain(*child) for key, child in value.items()}
    if kind == 9:
        element, children = value
        return [plain(element, child) for child in children]
    return value


def placement(state):
    """Return (inventory item, pieces) for one cell. Count the controller once."""
    block = state["id"]
    props = state.get("properties", {})
    if block == AIR or props.get("half") == "upper":
        return None, 0
    if block == WATER:
        return "minecraft:water_bucket", 1
    if block == "jugcraft:diagonal_millworks_clinker_wall":
        block = "jugcraft:millworks_clinker_wall"
    if "part" in props:
        anchor = {
            "jugcraft:batch_metal_press": "0",
            "jugcraft:casting_basin": "0",
            "jugcraft:bulk_steel_foundry": "0",
            "jugcraft:meridian_tower_clock": "0",
            "jugcraft:millworks_shutter": "top",
        }[block]
        if props["part"] != anchor:
            return None, 0
    return block, 2 if props.get("type") == "double" else 1


def plan(pack, key):
    name, expected = PACKS[pack][key]
    source = EXAMPLES / pack / STRUCTURES / (key + ".nbt")
    kind, _, raw = nouveau_nbt.read(source.read_bytes())
    template = plain(kind, raw)
    w, h, d = template["size"]
    if (w, h, d) != expected or template.get("entities"):
        raise ValueError(f"{key} changed size or includes entities. Review placement instructions.")
    palette = list(template["palette"])
    layers = [[-1] * (w * d) for _ in range(h)]
    items = Counter()
    stock = Counter()
    for cell in template["blocks"]:
        x, y, z = cell["pos"]
        index = cell["state"]
        if not (0 <= x < w and 0 <= y < h and 0 <= z < d and 0 <= index < len(palette)):
            raise ValueError(f"{key} invalid cell {cell['pos']} or state {index}")
        if layers[y][z*w + x] != -1:
            raise ValueError(f"{key} repeats {cell['pos']}")
        layers[y][z*w + x] = index
        item, count = placement(palette[index])
        if item:
            items[item] += count
        # Inventory belongs to the demonstration. Keep it out of structural costs.
        for field in ("Items", "jars"):
            for stack in cell.get("nbt", {}).get(field, []):
                if "id" in stack:
                    stock[stack["id"]] += stack.get("count", 1)
    sparse = pack == "three-buildings"
    if not sparse and any(-1 in layer for layer in layers):
        raise ValueError(f"{key} no longer fills the documented replacement volume")
    if sparse and any(state["id"] == AIR for state in palette):
        raise ValueError(f"{key} includes explicit air. Check the warning in the pack README.")
    # Keep -1 for untouched cells so exported plans distinguish them from explicit air.
    fills = items.pop("minecraft:water_bucket", 0)
    if fills:
        items["minecraft:water_bucket"] = 1
    return dict(key=key, name=name, pack=pack, w=w, h=h, d=d, palette=palette, layers=layers,
                items=dict(sorted(items.items())), stock=dict(sorted(stock.items())), water=fills)


def recipes():
    """Use only each kit's principal crafting-table recipe, never a similarly named machine job."""
    result = []
    for kit in builders_yard.kits():
        for key in builders_yard.members(kit):
            path = RESOURCES / "data/jugcraft/recipe" / (key + ".json")
            recipe = json.loads(path.read_text(encoding="utf-8"))
            item = "jugcraft:" + key
            if recipe["result"]["id"] != item:
                raise ValueError(f"Wrong output in {path}")
            shaped = recipe["type"] == "minecraft:crafting_shaped"
            if shaped:
                slots = [recipe["key"][ch] if ch != " " else None
                         for row in recipe["pattern"] for ch in row.ljust(3)]
            elif recipe["type"] == "minecraft:crafting_shapeless":
                slots = recipe["ingredients"]
            else:
                raise ValueError(f"Need a crafting-table recipe for {item}")
            if not 1 <= len(slots) <= 9 or any(
                    x is not None and (not isinstance(x, str) or x.startswith("#")) for x in slots):
                raise ValueError(f"Review alternatives or layout in {path}")
            result.append(dict(id=item, kit=kit.PREFIX.rstrip("_"), grid=shaped, slots=slots,
                               amount=recipe["result"].get("count", 1)))
    return result


def materials(wanted, catalog):
    """Expand shared intermediates after all their parents. Round just once per recipe."""
    counts = Counter(wanted)
    formulas = {row["id"]: row for row in catalog}
    order = {}
    visiting = set()

    def visit(item):
        if item in visiting:
            raise ValueError(f"Cycle through {item}")
        if item in order or item not in formulas:
            return
        visiting.add(item)
        for child in formulas[item]["slots"]:
            visit(child)
        visiting.remove(item)
        order[item] = None

    for item in counts:
        visit(item)
    batches, spare = {}, {}
    for item in reversed(order):
        recipe = formulas[item]
        requested = counts.pop(item)
        size = recipe["amount"]
        runs = (requested + size - 1) // size
        batches[item] = runs
        if runs * size > requested:
            spare[item] = runs * size - requested
        for child in recipe["slots"]:
            if child:
                counts[child] += runs
    return dict(gather=dict(sorted(counts.items())), crafts=dict(reversed(batches.items())), spare=spare)


def write_pack(pack, out):
    """Fixed file order, timestamps and text line endings for reproducible ZIPs."""
    paths = [Path("pack.mcmeta"), Path("README.md")]
    paths.extend(STRUCTURES / (key + ".nbt") for key in PACKS[pack])
    target = out / (pack + ".zip")
    with zipfile.ZipFile(target, "w") as archive:
        for path in paths:
            data = (EXAMPLES / pack / path).read_bytes()
            if path.suffix != ".nbt":
                data = data.replace(b"\r\n", b"\n")
            info = zipfile.ZipInfo(path.as_posix())
            info.create_system = 3
            info.external_attr = 0o100644 << 16
            archive.writestr(info, data, compress_type=zipfile.ZIP_DEFLATED)
    print(hashlib.sha256(target.read_bytes()).hexdigest(), target.name)


def export(out, plans, catalog):
    out.mkdir(parents=True, exist_ok=True)
    for pack in PACKS:
        write_pack(pack, out)
    (out / "buildings.json").write_text(
        json.dumps(dict(plans=plans, items=catalog), separators=(",", ":")) + "\n", encoding="utf-8")
    with (out / "building-lists.csv").open("w", encoding="utf-8", newline="") as stream:
        writer = csv.writer(stream)
        writer.writerow(["Building", "List", "Item", "Quantity"])
        for building in plans:
            lists = dict(placed=building["items"], **materials(building["items"], catalog),
                         sample_inventory=building["stock"])
            if building["water"]:
                lists["bucket_fills"] = {WATER: building["water"]}
            for section, entries in lists.items():
                for item, count in entries.items():
                    writer.writerow([building["name"], section, item, count])


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--out", type=Path, help="Write both optional packs, plans and a CSV to this directory")
    args = parser.parse_args()
    plans = [plan(pack, key) for pack in PACKS for key in PACKS[pack]]
    catalog = recipes()
    print(len(catalog), "crafting recipes")
    materials(dict.fromkeys((row["id"] for row in catalog), 1), catalog)
    for building in plans:
        print(building["name"], sum(building["items"].values()), "placement items")
    if args.out:
        export(args.out, plans, catalog)


if __name__ == "__main__":
    main()
