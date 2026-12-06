"""Searchable stock-world clues. The in-game log separately checks loaded biome tags."""
from collections import defaultdict
import json


def condition(node):
    if "predicate" in node:
        return node["predicate"]["biomes"].split(":is_")[1]
    if node["type"] == "minecraft:inverted":
        return "!" + condition(node["term"])
    parts = list(map(condition, node["terms"]))
    if len(parts) == 1:
        return parts[0]
    join = {"minecraft:all_of": "&", "minecraft:any_of": "|"}[node["type"]]
    return "(" + join.join(parts) + ")"


def description(rule):
    habitats = {
        "((cold&ocean)|(cold&beach))": "cold oceans and cold beaches",
        "((ocean|beach)&!hot)": "oceans and beaches outside hot biomes",
        "((cold&beach)|(cold&aquatic))": "cold beaches and cold aquatic biomes",
        "((cold&ocean)|(cold&beach)|(river&!hot))": "cold coasts or rivers outside hot biomes",
        "(dry&!cold)": "dry biomes outside the cold regions",
        "(ocean|beach)": "oceans and beaches",
        "jungle": "jungle waters",
        "mushroom": "mushroom biomes",
        "swamp": "swamps",
        "twilight": "Twilight biomes if present",
    }
    if rule.startswith("(!") and all(term.startswith("!") for term in rule[1:-1].split("&")):
        terms = [term[1:] for term in rule[1:-1].split("&")]
        return "waters outside the following biome groups — " + ", ".join(terms)
    return habitats[rule]


def fishing(rows, data, add, drops):
    def table(key):
        return json.loads((data / "loot_table" / (key + ".json")).read_text(encoding="utf-8"))

    prefix = "aquatic_gameplay/fishing/"
    groups = defaultdict(list)
    for entry in table(prefix + "fish")["pools"][0]["entries"]:
        groups[condition(entry["condition"])].append(entry["name"])
    for rule, fish in groups.items():
        add(rows, "Fishing", "Regional rod catch",
            "Cast in " + description(rule) + ". The float decides the biome. Open Angler’s log for named waters and your personal catch record.",
            fish, fish[0])
    add(rows, "Fishing", "Common rod catch", "Fish in any suitable water. Angler’s log keeps new rod records separately for each player.",
        ["minecraft:" + key for key in ("cod", "salmon", "pufferfish", "tropical_fish")], "minecraft:fishing_rod")
    add(rows, "Fishing", "Odd catches", "Possible finds when reeling in a line. Keep sealed boxes to open in hand.",
        drops(table(prefix + "junk")), "aquatic_box")
    add(rows, "Fishing", "Open water", "Leave clear open water around the float for a chance at special treasure, including Neptune’s Bounty.",
        drops(table(prefix + "neptunium")), "aquatic_neptunes_bounty")
    for key, title in (("box","Box"), ("lockbox","Lockbox"), ("treasure_chest","Angler Treasure Chest")):
        add(rows, "Fishing", title, "One possible source is the " + title + ". Reel one in and use it in hand. Contents vary.",
            drops(table("aquatic_box/" + key)), "aquatic_" + key)
    loot = list(drops(table("aquatic_box/neptunes_bounty"))) + list(drops(table("aquatic_box/neptunes_bounty_junk")))
    add(rows, "Fishing", "Neptune’s Bounty", "Possible treasure inside Neptune’s Bounty. Fish in open water for a chance to land one.",
        loot, "aquatic_neptunes_bounty")
