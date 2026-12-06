"""Crafting, placements and blockstates for the coquette Christmas decorations."""
from copy import deepcopy
import json

import blush_decor
from model_writer import FACING_Y
from santa_table import LOAD_CONDITIONS

# Each recipe makes one placeable piece. Order matches the owner's December collection.
CATALOG = {
    "velvet_tree_bow": ("Oversized Velvet Tree Bow", "red_wool pink_dye string"),
    "pearl_swag": ("Swag of Pearls and Tiny Bows", "string jugcraft:cavern_pearl pink_wool"),
    "ballet_stocking": ("Ballet-Slipper Stocking", "pink_wool leather white_dye string"),
    "bottlebrush_tree": ("Pink Bottlebrush Mantel Tree", "spruce_sapling pink_dye flower_pot"),
    "lace_tree_skirt": ("Lace-Edged Tree Skirt", "white_carpet pink_wool string"),
    "rosebud_baubles": ("Cluster of Rosebud Baubles", "pink_stained_glass rose_bush gold_nugget"),
    "fairy_topper": ("Sugar-Plum Fairy Tree Topper", "amethyst_shard pink_dye feather gold_nugget"),
    "velvet_wreath": ("Velvet Ribbon Wreath", "spruce_leaves red_wool string sweet_berries"),
    "porcelain_swan": ("Porcelain Swan with a Holly Collar", "clay_ball feather spruce_leaves sweet_berries"),
    "slipper_globe": ("Glass-Slipper Snow Globe", "glass snowball amethyst_shard smooth_stone_slab"),
    "ribbon_music_box": ("Ribbon-Spool Music Box", "note_block cherry_slab string pink_dye"),
    "bow_candlesticks": ("Pair of Brass Bow Candlesticks", "candle candle jugcraft:brass_ingot red_dye"),
    "teacup_candle": ("Rose Teacup Candle", "candle brick pink_dye gold_nugget"),
    "heart_locket": ("Heart-Locket Tree Ornament", "gold_nugget pink_stained_glass string"),
    "hatbox_gifts": ("Stack of Satin Hatbox Gifts", "paper pink_wool purple_dye string"),
    "mistletoe": ("Ribbon-Tied Mistletoe Sprig", "spruce_leaves white_dye string red_dye"),
    "velvet_runner": ("Cranberry Velvet Table Runner", "red_carpet red_dye gold_nugget string"),
    "angel_chimes": ("Brass Angel Chimes", "jugcraft:brass_ingot feather iron_chain"),
    "bonbon_tray": ("Tiered Peppermint Bonbon Tray", "jugcraft:plate jugcraft:peppermint_pinwheel jugcraft:peppermint_pinwheel gold_nugget sweet_berries"),
    "fireside_cushion": ("Bow-Backed Fireside Cushion", "pink_wool red_wool feather string"),
}
CATALOG.update(blush_decor.CATALOG)


def model(name, facing):
    ref = {"model": "jugcraft:block/coquette_" + name}
    if FACING_Y[facing]:
        ref["y"] = FACING_Y[facing]
    return ref


def states(name):
    if name in blush_decor.TREES + blush_decor.LAMPS:
        return blush_decor.states(name, model)
    parts = []
    for facing in FACING_Y:
        def add(part, **condition):
            parts.append({"when": {"facing": facing, **condition}, "apply": model(part, facing)})
        if name == "velvet_runner":
            add(name + "_middle")
            add(name + "_north_end", front="false")
            add(name + "_south_end", back="false")
        elif name == "lace_tree_skirt":
            add(name, center="empty|tree")
            add("skirt_tree_insert", center="tree")
            add("skirt_trunk_hem", center="trunk")
        elif name in ("teacup_candle", "bow_candlesticks"):
            add(name, lit="false")
            add(name + "_lit", lit="true")
        else:
            add(name)
    return {"multipart": parts}


def skirt_models(write, assets):
    folder = assets / "models/block"
    for original, new, scale, lift in (("bottlebrush_tree", "skirt_tree_insert", 1, .5),
                                        ("lace_tree_skirt", "skirt_trunk_hem", 2, 0)):
        mesh = json.loads((folder / f"coquette_{original}.json").read_bytes())
        for part in mesh["elements"]:
            points = [part["from"], part["to"]]
            if "rotation" in part:
                points.append(part["rotation"]["origin"])
            for xyz in points:
                xyz[:] = [round(8 + (xyz[0] - 8) * scale, 4), round(xyz[1] + lift, 4),
                          round(8 + (xyz[2] - 8) * scale, 4)]
        if new == "skirt_trunk_hem":
            # Inset the trunk inside the hem so surrounding light reaches the cloth at floor level.
            mesh["ambientocclusion"] = False
            mesh["textures"].update(bark="minecraft:block/spruce_log", end="minecraft:block/spruce_log_top")
            sides = {face: {"texture": "#bark"} for face in ("north", "south", "east", "west")}
            mesh["elements"].append({
                "from": [1, 0, 1], "to": [15, 16, 15],
                "faces": {**sides, "up": {"texture": "#end"}, "down": {"texture": "#end"}},
            })
        write(folder / f"coquette_{new}.json", mesh)


def loot(name):
    block = "jugcraft:coquette_" + name
    pool = {"rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
            "entries": [{"type": "minecraft:item", "name": block}]}
    if name in blush_decor.TREES:
        pool["condition"] = {"type": "minecraft:all_of", "terms": [pool["condition"],
                             {"type": "minecraft:match_block", "blocks": block, "state": {"part": "0"}}]}
    pools = [pool]
    if name == "lace_tree_skirt":
        for center, item in (("tree", "jugcraft:coquette_bottlebrush_tree"), ("trunk", "minecraft:spruce_log")):
            extra = deepcopy(pool)
            extra["entries"] = [{"type": "minecraft:item", "name": item,
                                 "condition": {"type": "minecraft:match_block", "blocks": block,
                                               "state": {"center": center}}}]
            pools.append(extra)
    return {"type": "minecraft:block", "pools": pools, "random_sequence": "jugcraft:blocks/coquette_" + name}


def textures(assets):
    from asset_png import save_rgba
    import coquette_mantel_art
    import coquette_tree_art

    def save(image, group, name):
        save_rgba(image, assets / "textures" / group / (name + ".png"))

    blush_decor.art.textures(assets)
    coquette_tree_art.draw_all(save)
    coquette_mantel_art.draw_all(save)


def generate(write, assets, data):
    import coquette_mantel_art
    import coquette_tree_art

    coquette_tree_art.models(write, assets)
    coquette_mantel_art.models(write, assets)
    skirt_models(write, assets)
    blush_decor.models(write, assets)
    lang = assets / "lang/en_us.json"
    labels = json.loads(lang.read_bytes())
    for name, (title, recipe) in CATALOG.items():
        key = "coquette_" + name
        identifier = "jugcraft:" + key
        ingredients = [i if ":" in i else "minecraft:" + i for i in recipe.split()]
        write(assets / f"blockstates/{key}.json", states(name))
        write(assets / f"items/{key}.json", {"model": {"type": "minecraft:model", **model(name, "north")}})
        write(data / f"recipe/{key}.json", {
            "type": "minecraft:crafting_shapeless", "category": "misc", "fabric:load_conditions": LOAD_CONDITIONS,
            "ingredients": ingredients, "result": {"id": identifier, "count": 1},
        })
        write(data / f"advancement/recipes/misc/{key}.json", {
            "parent": "minecraft:recipes/root", "fabric:load_conditions": LOAD_CONDITIONS,
            "criteria": {"material": {"trigger": "minecraft:inventory_changed",
                                      "conditions": {"items": [{"items": ingredients[0]}]}}},
            "rewards": {"recipes": [identifier]},
        })
        write(data / f"loot_table/blocks/{key}.json", loot(name))
        labels["block.jugcraft." + key] = title
    write(lang, labels)
