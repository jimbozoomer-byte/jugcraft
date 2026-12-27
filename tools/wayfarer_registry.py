"""Winter workshops and Wayfarer. Frozen from the dedicated 26.3 registry delta.

The offline checker must not infer a valid registration from the resources it
is checking. Compare this catalog with SurvivalRecipeGameTests and the block
registry whenever new families ship. The earlier Mars check stays independent.
"""
import json
from pathlib import Path

_DATA = json.loads((Path(__file__).parent / "data/wayfarer-registrations.json").read_bytes())
BLOCKS = set(_DATA["block_items"] + _DATA["block_only"])
ITEMS = set(_DATA["block_items"] + _DATA["item_only"])
FEATURE = _DATA["feature"]
WOODS = ("bell_willow", "milkglass_pear", "rift_spire")
LOG_TAGS = {wood + "_logs" for wood in WOODS}
ALTERNATES = {
    f"{wood}_{variant}": f"{wood}_{result}"
    for wood in WOODS
    for variant, result in (("suspended_sign", "hanging_sign"),
                            ("chart_from_clover", "chart_table"),
                            ("shelf_from_clover", "bookshelf"))
}


def year_round(name, recipe):
    target = ALTERNATES.get(name, name)
    return target in ITEMS and target not in FEATURE and recipe.get("result", {}).get("id") == "jugcraft:" + target


def merge_resources(resources, write):
    """Apply the standalone furniture and flight families to shared files.

    Data here contains only additions to files also owned by the material
    generator. Never use a stale generated file as the source of these entries.
    """
    data = Path(__file__).parent / "data"
    language = resources / "assets/jugcraft/lang/en_us.json"
    labels = json.loads(language.read_bytes())
    for key, text in json.loads((data / "wayfarer-language.json").read_bytes()).items():
        if labels.setdefault(key, text) != text:
            raise ValueError(f"Conflicting Wayfarer translation for {key}")
    write(language, dict(sorted(labels.items())))

    def entry_id(entry):
        return entry if isinstance(entry, str) else entry["id"]

    for name, additions in json.loads((data / "wayfarer-tags.json").read_bytes()).items():
        path = resources / "data" / name
        tag = json.loads(path.read_bytes())
        existing = {entry_id(entry): entry for entry in tag["values"]}
        for entry in additions:
            if existing.setdefault(entry_id(entry), entry) != entry:
                raise ValueError(f"Conflicting tag entry in {name}: {entry}")
        tag["values"] = [existing[key] for key in sorted(existing)]
        write(path, tag)


# Dimensions of multi-part UV sheets, not flat inventory icons. Keep exact
# paths and shapes so a stretched sprite or oversized standalone tile fails.
MODEL_SHEETS = {
    "jugcraft:block/fireside/joinery": (512, 512),
    "jugcraft:block/pageant/tailoring": (512, 512),
    "jugcraft:block/giant_santa_hat": (256, 256),
    "jugcraft:item/starlight_tree_costume": (256, 128),
    "jugcraft:item/crew_snowcat_kit": (16, 4),
    "jugcraft:item/expedition_snowcoach_kit": (16, 4),
}
for family, count in {
    "ashcombe": 2, "cider": 2, "cream_kitchen": 2, "hearthside": 2,
    "nightbloom": 2, "orchard_yard": 1, "rosebow": 2, "sugartea": 1,
    "walnut_library": 2, "woodland": 2, "snowy_signs": 2,
}.items():
    prefix = {"woodland": "field", "snowy_signs": "sign"}.get(family, "paint")
    for page in range(count):
        MODEL_SHEETS[f"jugcraft:block/{family}/{prefix}_{page}"] = (256, 256)
