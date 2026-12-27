"""Build the Field Guide's default-world notes from Jugcraft's own deposits and public chest tables."""
from pathlib import Path
import argparse
import json

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources"
DATA = ROOT / "data/jugcraft"
OUT = ROOT / "assets/jugcraft/encyclopedia/sources.json"


def read(path):
    return json.loads(path.read_text(encoding="utf-8"))


def drops(node):
    """Only explicitly named item entries. Do not infer odds, follow arbitrary references or award loot."""
    if isinstance(node, list):
        for child in node:
            yield from drops(child)
    elif isinstance(node, dict):
        if node.get("type") == "minecraft:item":
            yield node["name"]
        for field in ("pools", "entries", "children"):
            yield from drops(node.get(field))


def pretty(name):
    return name.split(":")[-1].replace("_", " ").title()


def places(key, feature):
    if "surface_biomes" in feature:
        tag = feature["surface_biomes"].split(":")[1]
        values = read(DATA / f"tags/worldgen/biome/{tag}.json")["values"]
        return "Check the surface biome first. Look in " + ", ".join(map(pretty, values)) + "."
    return {
        "osmium_upper": "Check high mountains for pale blue flecks in stone.",
        "bauxite": "Look in jungle, savanna or badlands biomes.",
        "oil_sand": "Look in deserts and badlands.",
        "tincal": "Check desert and badlands sand.",
        "thallite_rich": "Look for additional pockets in Lush Caves and Glowcap Grotto.",
    }.get(key, "Search underground in the Overworld.")


def add(rows, category, title, note, items, icon, band=None):
    def full(item):
        return item if ":" in item else "jugcraft:" + item
    ids = sorted(set(map(full, items)))
    if not ids:
        raise ValueError(title)
    rows.append(dict(category=category, title=title, note=note, items=ids, icon=full(icon), band=band))


def tools():
    root = DATA.parent / "minecraft/tags/block"
    def ids(tag):
        return {v if isinstance(v, str) else v["id"] for v in read(root / (tag + ".json"))["values"]}
    result = {}
    for name in ("pickaxe", "shovel"):
        for k in ids("mineable/" + name):
            result[k] = name
    for tier in ("stone", "iron", "diamond"):
        for k in ids("needs_" + tier + "_tool"):
            if k in result:
                result[k] = tier + " " + result[k]
    return result


def overworld_height(anchor):
    """Resolve vertical anchors against the default Overworld used by these field notes."""
    if "above_bottom" in anchor:
        return -64 + anchor["above_bottom"]
    if "below_top" in anchor:
        return 319 - anchor["below_top"]
    return anchor["absolute"]


def ores(rows):
    tool = tools()
    for path in sorted((DATA / "worldgen/placed_feature").glob("ore_*.json")):
        key = path.stem.removeprefix("ore_")
        placement = read(path)
        feature = read(DATA / ("worldgen/feature/" + placement["feature"].split(":")[1] + ".json"))
        note = places(key, feature)
        band = None
        if "sand" in feature:
            blocks = [feature["sand"]]
            note = f"Search near the surface, under up to {feature['max_cover']} blocks of cover. " + note
        else:
            blocks = list(dict.fromkeys(t["state"] for t in feature.get("ore", feature)["targets"]))
            height = next(p["height"] for p in placement["placement"] if "height" in p)
            band = [overworld_height(height[k + "_inclusive"]) for k in ("min", "max")]
            if height["type"] == "minecraft:trapezoid" and not height.get("plateau"):
                note = f"Start near Y {(band[0] + band[1]) // 2}, the middle of the placement range. " + note
        items = set(blocks)
        for block in blocks:
            items.update(drops(read(DATA / ("loot_table/blocks/" + block.split(":")[1] + ".json"))))
        if blocks[0] in tool:
            note += " Bring a " + tool[blocks[0]] + " or better." if not tool[blocks[0]].startswith("iron") else " Bring an iron pickaxe or better."
        if len(items) > len(blocks):
            note += " Use Silk Touch for the intact block. Leave it off to gather the material."
        add(rows, "Mining", pretty(key).replace(" Secondary", " · second zone").replace(" Rich", " · rich seams"),
            note, items, blocks[0], band)


def treasure(rows):
    for chest, clue in {
        "misfit_post": "Look for the envelope above the post office.",
        "ribbon_mill": "Follow the waterwheel to the mill.",
        "silent_belfry": "Look between the twin spires.",
        "sugarplum_theatre": "Look for pink fanlights and a stage.",
        "clockwork_fort": "Find the parade clock.",
        "hollow_waxworks": "Look for candle towers and choir benches.",
        "crooked_depot": "Find the striped sorting hall.",
        "blackpine_hall": "Search the hall with the horned arch.",
        "hollow_strongbox": "Search upstairs at the theatre, fort, waxworks or depot. Blackpine Hall has two.",
    }.items():
        items = drops(read(DATA / f"loot_table/chests/{chest}.json"))
        add(rows, "Treasure", pretty(chest), "Krampus Hollow. " + clue +
            " Check the chest. Its contents can vary.", items, "minecraft:chest")


    for chest, where in {
        "cavern_gingerbread_town": "Candy Cavity",
        "cavern_licowitch_tower": "Candy Cavity",
        "cavern_abyssal_ruins": "Abyssal Chasm",
        "cavern_magnetic_ruins": "Magnetic Caves",
        "cavern_toxic_ruins": "Toxic Caves",
        "cavern_caveman_house": "Primordial Caves",
        "cavern_underground_cabin": "the underground cave network",
        "landscape_keep_loot_table": "an Overworld keep",
        "landscape_camp_loot_table": "an Overworld camp",
    }.items():
        title = pretty(chest.removeprefix("cavern_").removeprefix("landscape_").removesuffix("_loot_table"))
        add(rows, "Treasure", title, f"Search the structure chests in {where}. This is a possible find.",
            drops(read(DATA / f"loot_table/chests/{chest}.json")), "minecraft:chest")


def basics(rows):
    for title, note, words in [
        ("Timber", "Chop a tree and turn its logs into planks. Stack two planks vertically for four sticks. Dead bushes can also drop sticks.",
         "stick oak_log spruce_log birch_log jungle_log acacia_log dark_oak_log oak_planks spruce_planks birch_planks jungle_planks acacia_planks dark_oak_planks"),
        ("First stone", "Mine ordinary stone with a pickaxe for cobblestone. Smelt it back into stone, or collect stone directly with Silk Touch.", "cobblestone stone"),
        ("Clay beds", "Look underwater in rivers, shallow lakes or lush caves. Break clay without Silk Touch for clay balls. Fire individual balls for bricks.", "clay clay_ball brick"),
        ("Glass", "Collect sand on beaches or in deserts. Smelt it for glass. Use Silk Touch to recover placed glass.", "sand glass"),
        ("Loose gravel", "Dig gravel near rivers or underground. Without Silk Touch, some gravel drops flint.", "gravel flint"),
        ("First fuel", "Look for dark flecks on exposed hillsides. A wooden pickaxe works for coal. Set some aside for the coke oven.", "coal coal_ore"),
        ("Charcoal", "Smelt a log in an ordinary furnace. Reserve charcoal as an ingredient for silicon. Put separate fuel in the fuel slot.", "charcoal"),
        ("Sand", "Look on beaches, river banks or in deserts. Bring ordinary sand for the fireclay and die blanks.", "sand"),
        ("Cobblestone", "Mine ordinary stone with a pickaxe without Silk Touch. Smelt cobblestone for stone, then fire stone again for smooth stone.", "cobblestone stone smooth_stone"),
        ("Iron", "Mine tan-flecked ore with a stone pickaxe or better. Smelt raw iron for ingots. Check mountain faces as well as caves.", "raw_iron iron_ore deepslate_iron_ore iron_ingot"),
        ("Copper", "Explore dripstone caves for copper. Mine with a stone pickaxe or better and smelt the raw pieces.", "raw_copper copper_ore deepslate_copper_ore copper_ingot"),
        ("Gold", "Badlands have extra gold. Use an iron pickaxe or better on Overworld ore and smelt the raw gold.", "raw_gold gold_ore deepslate_gold_ore gold_ingot"),
        ("Deep stone", "Search deep below the surface for pale blue flecks. Bring an iron pickaxe or better.", "diamond diamond_ore deepslate_diamond_ore"),
        ("Redstone", "Look for red flecks in deep caves. Use an iron pickaxe or better without Silk Touch for dust.", "redstone redstone_ore deepslate_redstone_ore"),
        ("Amethyst geodes", "Search for hollow pockets lined with purple crystals. Harvest full clusters with an iron pickaxe or better. Leave budding blocks in place for regrowth.", "amethyst_shard amethyst_cluster amethyst_block"),
        ("Nether quartz", "Look for white veins in netherrack. Mine with a pickaxe without Silk Touch for quartz.", "quartz nether_quartz_ore"),
        ("Ancient debris", "Search underground in the Nether with a diamond pickaxe or better. Smelt the debris for scrap.", "ancient_debris netherite_scrap"),
        ("River cane", "Look along water edges for sugar cane. Leave the bottom stalk planted and harvest the tops. Three cane in a row make paper.", "sugar_cane paper"),
        ("Leather", "Cows can drop leather. Four rabbit hides also make one leather.", "leather rabbit_hide"),
        ("String", "Spiders can drop string. Breaking cobwebs with a suitable tool is another source.", "string"),
        ("Honeycomb", "Use shears on a full bee nest or hive with a lit campfire below it. Keep the smoke path clear.", "honeycomb"),
    ]:
        items = ["minecraft:" + word for word in words.split()]
        add(rows, "Gather", title, note, items, items[0])


def seasons(rows):
    watch = ("Use a Starfall Basin under open Overworld sky at night. Choose Watch the fall, "
             "follow the streak and stay within nine blocks for five seconds. One catch per player each night.")
    add(rows, "Sky", "Any shower", watch + " Collect both materials with the specimen. Echo Comets double the materials.",
        ["starfall_iron", "starfall_glass"], "starfall_basin")
    for phase, code in zip(("Full moon", "Waning gibbous", "Last quarter", "Waning crescent",
                            "New moon", "Waxing crescent", "First quarter", "Waxing gibbous"),
                           "crown petal sail pine eclipse ember drift twin".split(), strict=True):
        add(rows, "Sky", phase, "Read the basin forecast for this moon. " + watch,
            ["starfall_sample_" + code], "starfall_basin")
    add(rows, "Sky", "Eight nights", "Personally catch all eight different showers at a Starfall Basin. "
        "Trading specimens helps with the crafting route but only personal catches mark the album.",
        ["starfall_orrery"], "starfall_basin")
    for grade in ("yield", "vigour", "fertility", "hardiness", "champion"):
        requirement = "8 in every class on the same animal" if grade == "champion" else "6 in " + grade.title()
        add(rows, "Fair", "County fair", "Bring an adult with a family line within five blocks of a Judging Desk. "
            "Enter it with a grade of at least " + requirement + ". Replace earned awards with a gold ingot at any desk.",
            ["fair_champion" if grade == "champion" else "fair_" + grade + "_rosette"], "fair_desk")
    for material, animals in {
        "winter_velvet": "reindeer, moose or deer", "hearth_fleece": "highland yak, bison, boar, hedgehog, ferret or otter",
        "sunny_down": "duck, ostrich or turkey", "pearl_flake": "wildlife tortoise or snail",
    }.items():
        add(rows, "Fair", "Brush a show animal", "Use the Astrawand to check an adult " + animals +
            " for the showing gift. Crouch and brush once per game day. Yield affects how many bundles you get.",
            ["fair_" + material], "minecraft:brush")


def casting(rows):
    blanks = ["fireclay_lining", "gear_mould", "shaft_mould", "beam_mould"]
    add(rows, "Workshop", "Shape a blank", "At a Workshop Bench page to the unfired jobs. Use a workshop hammer, "
        "four clay balls, one sand and two brick items per blank. Start with the lining and one mould.",
        ["green_" + k for k in blanks], "workshop_bench")
    add(rows, "Workshop", "Fire the fittings", "Select the matching job in a Small Ceramic Kiln. Fire the unfired blank "
        "with ordinary fuel. The basin keeps the lining and mould for the next pour.",
        ["fired_fireclay_lining"] + ["steel_" + k for k in blanks[1:]], "small_ceramic_kiln")
    add(rows, "Workshop", "Set up the casting floor", "Craft with two steel plates, four brick blocks, a ceramic crucible "
        "and a furnace. Place against a low side of the Bulk Steel Foundry. Face bellows into the basin.",
        ["casting_basin"], "bulk_steel_foundry")
    add(rows, "Workshop", "Cast steel parts", "Select the job, fit its mould and the fired lining. Add steel ingots and "
        "fuel. Pump with the menu open or drive the bellows from behind. The foundry can make steel independently.",
        ["steel_gear", "steel_shaft_blank", "steel_i_beam"], "casting_basin")


def pressing(rows):
    from batch_press import METALS
    add(rows, "Workshop", "Build a batch press", "Craft with two gears, two plates and two blocks of steel, a piston "
        "and an iron shaft. Place at the front left of a clear three wide, two deep, three high space.",
        ["batch_metal_press"], "steel_gear")
    add(rows, "Workshop", "Shape a die", "Choose the matching unfired die at a Workshop Bench. Use a hammer, "
        "two steel plates, four clay balls and one sand. Fire the blank in a Small Ceramic Kiln for 20 seconds.",
        [prefix + kind + "_die" for prefix in ("", "green_") for kind in ("plate", "rod", "beam")], "small_ceramic_kiln")
    add(rows, "Workshop", "Run a batch press", "A crank can drive the lower left socket through a shaft. Supply 16 KE per tick. "
        "Use the plate die for four at a time, the rod die for steel shaft blanks or the beam die for I-beams.",
        [m + "_plate" for m in METALS] + ["steel_i_beam", "steel_shaft_blank"], "batch_metal_press")
    add(rows, "Workshop", "Hammer your first plates", "Choose the plate at a Workshop Bench. Fit a workshop hammer and "
        "one matching ingot. Press Start Work and keep the window open. Use the arrows to see the rest of the jobs.",
        [m + "_plate" for m in ("iron", "copper", "tin", "zinc", "lead", "bronze", "brass", "steel")], "workshop_bench")


def first_builds(rows):
    for title, icon, items, text in [
        ("Fire the first pottery", "small_ceramic_kiln", "small_ceramic_kiln ceramic_crucible unfired_ceramic_crucible basic_ceramic_lining unfired_ceramic_lining",
         "Surround a furnace on four sides with brick blocks for a small kiln. Shape seven clay balls into a pot or four in a T for a lining. Fire each blank with fuel."),
        ("Kiln insulation", "ceramic_insulator", "unfired_insulator ceramic_insulator copper_cable",
         "One clay ball crafts two unfired insulators. Fire both in a Small Ceramic Kiln. Craft both with six copper wires and one tin ingot for eight cables."),
        ("Cut copper wire", "wire_cutters", "wire_cutters copper_wire",
         "Craft two iron ingots above two sticks, leaving the middle column empty. Fit these cutters at the bench and work one copper ingot into three wires."),
        ("Fit the hot crucible", "small_crucible_furnace", "small_crucible_furnace crucible_heat_insert silicon",
         "Fit a basic lining and pot. Combine a second lining with two brick blocks for the insert. Add bellows. Pump while heating one Nether quartz with one charcoal to make silicon."),
        ("Air at the nozzle", "crucible_bellows", "crucible_bellows",
         "Craft four planks, two leather and an iron shaft together. Place beside a crucible or casting basin with the nozzle pointing in. Start pumping in the station menu or drive from behind."),
        ("Tin and lead solder", "solder_ingot", "solder_ingot",
         "Heat one tin ingot and one lead ingot together in a fitted Small Crucible Furnace. One batch gives two solder bars. This job needs no bellows."),
        ("Solder at the bench", "basic_circuit", "basic_circuit soldering_tool",
         "Craft a copper ingot, stick and clay ball into the soldering tool. Fit it at the bench. Work one silicon, three wires and one solder with heat for four basic circuits."),
        ("Hand drive", "hand_crank", "iron_shaft hand_crank",
         "Craft two iron ingots vertically for four shafts. A plank to the left of a shaft makes a crank. Point the shaft along the drive and turn the crank on its free end."),
        ("Steel before power", "steel_foundry", "steel_ingot steel_block coke coke_oven steel_foundry",
         "Bake coal in the coke oven. Feed one coke and one iron ingot to the steel foundry. Nine steel ingots make a block. First builds has a complete shopping list."),
        ("Upgrade the foundry", "bulk_steel_foundry", "bulk_steel_foundry",
         "Save three steel blocks before picking up the ordinary foundry. Reuse it with two blast furnaces, two brick blocks, a hopper and the steel blocks. Leave five wide, six deep and six high."),
    ]:
        add(rows, "Workshop", title, text, items.split(), icon)


def building_kit(rows,kit):
    import builders_yard
    chapter=kit.chapter()["title"]
    # Derive the ingredients from the same definitions as the crafting recipes.
    from collections import Counter
    labels = read(ROOT / "assets/jugcraft/lang/en_us.json")
    def label(key):
        if key.startswith(("$", "@")):
            name = (kit.PREFIX if key.startswith("$") else "") + key[1:]
            for kind in ("block", "item"):
                if kind+".jugcraft."+name in labels:
                    return labels[kind+".jugcraft."+name]
        return pretty(key)
    def entry(key, title, ingredients, count, items):
        parts = ", ".join((str(n)+" " if n > 1 else "") + label(i) for i,n in Counter(ingredients.split()).items())
        add(rows, "Workshop", title, f"Craft {count} with {parts}. See {chapter} in the handbook for placement.",
            items, kit.PREFIX + key)
    for k,(title,_,_,ingredients,_) in kit.STONE.items():
        items = [i for i in builders_yard.members(kit) if i.startswith(kit.PREFIX + k)]
        entry(k, title + " and trim", ingredients, 4, items)
    for p in kit.pieces():
        entry(p.key, p.title, p.ingredients, p.count, [kit.PREFIX+p.key])


def build():
    rows = []
    ores(rows)
    seasons(rows)
    basics(rows)
    casting(rows)
    pressing(rows)
    first_builds(rows)
    import pattern_shop, sunline
    for kit in (pattern_shop,sunline):building_kit(rows,kit)
    from harvest_sources import harvest
    harvest(rows, DATA, add, drops, pretty)
    treasure(rows)
    from fishing_sources import fishing
    fishing(rows, DATA, add, drops)
    return json.dumps(rows, ensure_ascii=False, indent=2) + "\n"


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    data = build()
    if args.check:
        if OUT.read_text(encoding="utf-8") != data:
            raise SystemExit("Refresh the guide with python tools/field_sources.py")
    else:
        OUT.write_text(data, encoding="utf-8", newline="\n")
    print(len(json.loads(data)), "field notes")
