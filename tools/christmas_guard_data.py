"""Crafting recipes and localized names for the two placeable Christmas guards."""
import json

from santa_table import LOAD_CONDITIONS


GUARDS = {
    "gingerbread_man_guard": (
        "Gingerbread Man Guard", [" C ", "SRS", "C C"],
        {"C": "jugcraft:gingerbread_cookie", "S": "minecraft:sugar", "R": "minecraft:redstone_block"}, "C",
    ),
    "toy_soldier_guard": (
        "Toy Soldier Guard", [" G ", "WRW", "P P"],
        {"G": "minecraft:gold_nugget", "W": "minecraft:red_wool", "R": "minecraft:redstone_block",
         "P": "minecraft:spruce_planks"}, "W",
    ),
}


def generate(write, assets, data):
    lang_path = assets / "lang/en_us.json"
    lang = json.loads(lang_path.read_bytes())
    for name, (label, pattern, key, unlock) in GUARDS.items():
        identifier = "jugcraft:" + name
        write(data / f"recipe/{name}.json", {
            "type": "minecraft:crafting_shaped", "category": "misc", "fabric:load_conditions": LOAD_CONDITIONS,
            "pattern": pattern, "key": key, "result": {"id": identifier, "count": 1},
        })
        write(data / f"advancement/recipes/misc/{name}.json", {
            "parent": "minecraft:recipes/root", "fabric:load_conditions": LOAD_CONDITIONS,
            "criteria": {"material": {"trigger": "minecraft:inventory_changed",
                                      "conditions": {"items": [{"items": key[unlock]}]}}},
            "rewards": {"recipes": [identifier]},
        })
        lang["item.jugcraft." + name] = label
        lang["entity.jugcraft." + name] = label
    lang["tooltip.jugcraft.christmas_guard.post"] = "Place on the ground to guard a %s-block radius."
    lang["message.jugcraft.christmas_guard.no_room"] = "This guard needs a clear place to stand."
    write(lang_path, lang)
