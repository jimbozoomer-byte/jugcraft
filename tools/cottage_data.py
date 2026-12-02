"""Survival and building data for the fifteen Christmas cottage pieces."""
import json
from pathlib import Path

RES = Path(__file__).resolve().parents[1] / "src/main/resources"
CONDITION = [{"condition": "jugcraft:feature_enabled", "feature": "agriculture"}]
# The first ingredient teaches the pattern in the recipe book.
DESIGNS = {
    "blush_beadboard": ("Blush Beadboard Wall", ["PP", "DD"], dict(P="birch_planks", D="pink_dye"), 4),
    "winter_rose_wallpaper": ("Winter Rose Wallpaper", ["PRP", "BBB"], dict(P="paper", R="rose_bush", B="birch_planks"), 6),
    "ivory_wainscot": ("Ivory Wainscot", ["GG", "BB"], dict(B="birch_planks", G="gold_nugget"), 4),
    "ribbon_frieze": ("Ribbon Plaster Frieze", ["RGR", "CCC"], dict(C="calcite", R="pink_dye", G="gold_nugget"), 6),
    "checkerboard_tile": ("Rose-and-Cream Checkerboard Tile", ["PC", "CP"], dict(P="pink_terracotta", C="calcite"), 4),
    "pearl_mosaic": ("Mother-of-Pearl Mosaic", ["CQ", "QC"], dict(C="calcite", Q="quartz"), 4),
    "bow_parquet": ("Bow-Inlay Parquet", ["BGB", "CCC"], dict(C="cherry_planks", B="birch_planks", G="gold_nugget"), 6),
    "cranberry_shingles": ("Cranberry Scalloped Shingles", ["RBR", "BBB"], dict(B="brick", R="red_dye"), 4),
    "cranberry_stairs": ("Cranberry Shingle Stairs", ["T  ", "TT ", "TTT"], dict(T="jugcraft:cottage_cranberry_shingles"), 4),
    "cranberry_slab": ("Cranberry Shingle Slab", ["TTT"], dict(T="jugcraft:cottage_cranberry_shingles"), 6),
    "lace_fascia": ("Ivory Lace Fascia", ["BBB", "S S"], dict(B="birch_slab", S="string"), 6),
    "fluted_column": ("Fluted Cream Porch Column", [" B ", " Q ", " B "], dict(B="stripped_birch_log", Q="quartz"), 3),
    "bow_railing": ("Bow Wrought-Iron Railing", ["IGI", "I I"], dict(I="iron_nugget", G="gold_nugget"), 3),
    "rose_casement": ("Rose-Glass Casement Window", ["BGB", "GRG", "BGB"], dict(G="glass", B="stick", R="pink_dye"), 4),
    "ribbon_door": ("Carved Ribbon-Panel Door", ["BC", "GC", "BC"], dict(C="cherry_planks", B="birch_planks", G="gold_nugget"), 3),
}
TAGS = {
    "block/mineable/axe": ("blush_beadboard", "winter_rose_wallpaper", "ivory_wainscot", "bow_parquet",
                           "lace_fascia", "fluted_column", "ribbon_door"),
    "block/mineable/pickaxe": ("ribbon_frieze", "checkerboard_tile", "pearl_mosaic", "cranberry_shingles",
                               "cranberry_stairs", "cranberry_slab", "bow_railing", "rose_casement"),
    "block/stairs": ("cranberry_stairs",), "item/stairs": ("cranberry_stairs",),
    "block/slabs": ("cranberry_slab",), "item/slabs": ("cranberry_slab",),
    "block/fences": ("bow_railing",), "item/fences": ("bow_railing",),
    "block/wooden_doors": ("ribbon_door",), "item/wooden_doors": ("ribbon_door",),
    "block/impermeable": ("rose_casement",),
}


def names():
    return {"block.jugcraft.cottage_" + key: row[0] for key, row in DESIGNS.items()}


def write_json(path, value):
    if path.is_file() and json.loads(path.read_bytes()) == value:
        return
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def write_tags(write, *, include_cottage):
    """Apply the cottage's optional memberships after the shared tag generators run."""
    for tag, keys in TAGS.items():
        path = RES / f"data/minecraft/tags/{tag}.json"
        if not include_cottage and not path.exists():
            continue
        table = json.loads(path.read_bytes()) if path.exists() else {"replace": False, "values": []}
        values = table["values"]
        owned = ["jugcraft:cottage_" + key for key in keys]
        if include_cottage:
            present = {v if isinstance(v, str) else v["id"] for v in values}
            values.extend({"id": item, "required": False} for item in owned if item not in present)
        else:
            # Strip only entries contributed by this pass from the previous run.
            values[:] = [v for v in values if not (
                isinstance(v, dict) and v.get("required") is False and v.get("id") in owned)]
        write(path, table)


def generate(write=write_json):
    data = RES / "data/jugcraft"
    for key, (_, pattern, ingredients, count) in DESIGNS.items():
        name = "cottage_" + key
        block = "jugcraft:" + name
        ingredients = {k: v if ":" in v else "minecraft:" + v for k, v in ingredients.items()}
        write(data / f"recipe/{name}.json", {
            "type": "minecraft:crafting_shaped", "category": "building", "fabric:load_conditions": CONDITION,
            "pattern": pattern, "key": ingredients, "result": {"id": block, "count": count},
        })
        write(data / f"advancement/recipes/building/{name}.json", {
            "parent": "minecraft:recipes/root", "fabric:load_conditions": CONDITION,
            "criteria": {"material": {"trigger": "minecraft:inventory_changed",
                                      "conditions": {"items": [{"items": next(iter(ingredients.values()))}]}}},
            "rewards": {"recipes": [block]},
        })
        entry = {"type": "minecraft:item", "name": block}
        pool = {"rolls": 1, "entries": [entry], "condition": {"type": "minecraft:survives_explosion"}}
        if key == "ribbon_door":
            entry["condition"] = {"type": "minecraft:match_block", "blocks": block, "state": {"half": "lower"}}
        elif key == "cranberry_slab":
            del pool["condition"]
            entry["modifier"] = [{"type": "minecraft:set_count", "count": 2,
                                  "condition": {"type": "minecraft:match_block", "blocks": block,
                                                "state": {"type": "double"}}}, {"type": "minecraft:explosion_decay"}]
        write(data / f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [pool],
                                                        "random_sequence": "jugcraft:blocks/" + name})
    write_tags(write, include_cottage=True)

    path = RES / "assets/jugcraft/lang/en_us.json"
    labels = json.loads(path.read_bytes())
    labels.update(names())
    write(path, labels)


if __name__ == "__main__":
    generate()
