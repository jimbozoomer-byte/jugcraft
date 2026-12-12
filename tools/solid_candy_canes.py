"""Two pillar finishes for giant striped builds. OpenAI Codex (GPT-6).

Keep the gloss and end twist of the owner's existing Candy Cavity surface.
Map shadows and highlights within each band to a single candy color.
"""
import json
from pathlib import Path
from PIL import Image

RES = Path(__file__).resolve().parents[1] / "src/main/resources"
ART = RES / "assets/jugcraft"
DATA = RES / "data/jugcraft"
ORIGINAL = "jugcraft:cavern_candy_cane_block"
FEATURE = [{"condition": "jugcraft:feature_enabled", "feature": "agriculture"}]
# Dark red, red, coral, glint, seam, lilac shadow, pale sugar and white.
SOURCE = "cc081f e9132c ff3f56 ff7182 ffadd2 ecdbf6 f9f0ff ffffff"
FINISHES = {
    "red":   "cc081f e9132c ff3f56 ff7182 dc1028 cc081f e9132c ff3f56",
    "white": "ecdbf6 f9f0ff ffffff ffffff f3e8fa ecdbf6 f9f0ff ffffff",
}
BLOCKS = {color: f"solid_{color}_candy_cane_block" for color in FINISHES}


def save(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf8", newline="\n")


def load(path):
    return json.loads(path.read_text(encoding="utf8"))


def colors(row):
    return [tuple(bytes.fromhex(s)) for s in row.split()]


def candy(color, suffix):
    path = ART / ("textures/menagerie/cavern/block/candy_cane_block" + suffix + ".png")
    with Image.open(path) as original:
        im = original.convert("RGB")
    lookup = dict(zip(colors(SOURCE), colors(FINISHES[color]), strict=True))
    for y in range(im.height):
        for x in range(im.width):
            im.putpixel((x, y), lookup[im.getpixel((x, y))])
    return im


def recipe(name, data, unlocks):
    save(DATA / "recipe" / (name + ".json"), {"fabric:load_conditions": FEATURE, **data})
    save(DATA / "advancement/recipes/building" / (name + ".json"), {
        "parent": "minecraft:recipes/root", "fabric:load_conditions": FEATURE,
        "criteria": {"material": {"trigger": "minecraft:inventory_changed",
                                 "conditions": {"items": [{"items": unlocks}]}}},
        "rewards": {"recipes": ["jugcraft:" + name]},
    })


def main():
    lang = ART / "lang/en_us.json"
    names = load(lang)
    mine = RES / "data/minecraft/tags/block/mineable/pickaxe.json"
    tag = load(mine)
    solids = []
    for color, name in BLOCKS.items():
        item = "jugcraft:" + name
        solids.append(item)
        names["block.jugcraft." + name] = f"Solid {color.title()} Candy Cane Block"
        if item not in tag["values"]:
            tag["values"].append(item)
        for suffix in ("", "_top"):
            candy(color, suffix).save(ART / "textures/block" / (name + suffix + ".png"))
        ref = "jugcraft:block/" + name
        save(ART / "models/block" / (name + ".json"), {
            "parent": "minecraft:block/cube_column", "textures": {"side": ref, "end": ref + "_top"}})
        save(ART / "blockstates" / (name + ".json"), {"variants": {
            "axis=x": {"model": ref, "x": 90, "y": 90}, "axis=y": {"model": ref},
            "axis=z": {"model": ref, "x": 90}}})
        save(ART / "items" / (name + ".json"), {"model": {"type": "minecraft:model", "model": ref}})
        save(DATA / "loot_table/blocks" / (name + ".json"), {
            "type": "minecraft:block", "pools": [{"rolls": 1,
            "condition": {"type": "minecraft:survives_explosion"},
            "entries": [{"type": "minecraft:item", "name": item}]}]})
        recipe(name, {"type": "minecraft:stonecutting", "ingredient": ORIGINAL,
                      "result": {"id": item, "count": 1}}, ORIGINAL)
    recipe("recombine_candy_cane_blocks", {
        "type": "minecraft:crafting_shapeless", "category": "building",
        "ingredients": solids, "result": {"id": ORIGINAL, "count": 2}}, solids)
    save(lang, dict(sorted(names.items())))
    save(mine, tag)


if __name__ == "__main__":
    main()
