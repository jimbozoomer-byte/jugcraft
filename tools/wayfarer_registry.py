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
