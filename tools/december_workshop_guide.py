"""Build the self-contained December field guide from Minecraft captures and game data."""
import argparse
import base64
from collections import Counter
import io
import json
from pathlib import Path
import re

from PIL import Image

import acquisition
import bluebell_data as blue
import hollow_keepsakes as gifts
import winter_shops as shops

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources"
ART = ROOT / "assets/jugcraft"
DATA = ROOT / "data/jugcraft"
LANG = json.loads((ART / "lang/en_us.json").read_bytes())
PREFIXES = ("bluebell_", "coquette_bluebell_", "chocolate_shop_", "krampus_", "ice_race_")

CHAPTERS = [
    ("Time your own track", "Add gates and a leaderboard to the ice your players already built.",
     [
        ("course_survey", "Mark the start", "An operator can create a course with the command below. Equip the survey wand. Face the direction of travel and use the ice at the left edge, then at the right. Repeat along the track. White arrows show the driving direction. The blue lines mark the edges. The wand leaves the road intact.", "/icerace create harbor"),
        ("course_editor", "Edit from the track", "Use the wand in the air. Select a gate, move either edge, flip the arrow or insert a gate around a bend. Lower or raise the ceiling in half-block steps. A loop returns to gate 1. A sprint ends at the last gate. Choose the lap count, then Publish and Confirm. The command below resumes a layout for editing.", "/icerace edit harbor"),
        ("bridge_example", "Cross above and below", "This isolated test crossing shows two heights on the same route. Mark pairs on the lower ice before, under and after the bridge. Continue driving, then mark the upper road when you reach it. Keep the lower ceiling below the upper ice. Limits follow the current lane between gates. Use /icerace hide to clear the private outlines.", "/icerace show harbor"),
        ("course_board", "Give the track a leaderboard", "Look at a sign within six blocks and run the command below. Its lettering stays intact. Players can use it empty-handed or run /icerace board harbor. Each class shows ten leaders and your rank. Changed courses get a new edition. Use /icerace board harbor 1 for the original.", "/icerace bind harbor"),
        ("boat_front", "Race together", "Use /icerace list to find starts. Cross in the arrow direction and stay in your boat. The server times each driver separately. If tracks share a start, select one first. Use /icerace auto to clear your selection and /icerace stop to end a run.", "/icerace select harbor"),
        ("boat_rear", "Choose a class", "The number is visible on the sides and stern. To craft a skiff, put an oak boat between two iron ingots, dye above and packed ice below. Vanilla boats and chest boats each have their own standings. Other modded hulls race under Other. Painted ice, flags, lights and cups are optional."),
        ("boat_lagoon", "Lagoon · 50 cc", "Cyan dye. Up to 12 blocks per second on straight ice. Start here for technical tracks. Place on clear ground and board with an empty hand."),
        ("boat_citrus", "Citrus · 100 cc", "Orange dye. Up to 20 blocks per second. Steer into bends early. Release forward to coast, hold back to slow and reverse, or hold Jump to brake."),
        ("boat_comet", "Comet · 150 cc", "Purple dye. Up to 28 blocks per second. Leave room to slide. Sneak to dismount. The owner can sneak-use the stationary empty boat with a free hand to pack it up.")
     ]),
    ("Krampus Hollow", "Follow the bells through crooked firs. Bring back a little of the long night.",
     [
        ("misfit_post", "Make a crossing bell", "Place red wool above a bell, packed ice below and a gold ingot on each side. Stand on solid Overworld ground, dismount and ring into the air. In the Hollow, sneak and ring to find a landmark. Ring normally to return. Use /krampus trail post, mill or belfry for a bearing. Lost the bell? Use /krampus home."),
        ("misfit_post_inside", "Misfit Post", "Look for the letter above the door. Search the post for supplies, ledger tiles and a souvenir. All three landmark caches contain ribbons. The striped candy hooks are scenery."),
        ("ribbon_mill", "Ribbon Mill", "Follow the wheel to the mill. Its cache holds extra ribbons, parcels and a chance at diamonds or gold. Use /krampus trail mill for the mill, /krampus trail post for the post or /krampus trail belfry for the tower. Each gives a direction, distance and coordinates."),
        ("ribbon_mill_inside", "Stolen Ribbon", "Cinder Elves carry one ribbon and Bell Thieves carry two. Either can drop the little coal sack. Save three ribbons for a Seal of the Long Night."),
        ("silent_belfry", "Silent Belfry", "Look for two spires. The chest holds a seal, diamonds and a rare prize. The gilt bellstone is on the dais."),
        ("silent_belfry_inside", "Call the court", "Use a seal on Gilt Bellstone inside the Hollow on a difficulty above Peaceful. Make room nearby. Leave the snowflake circle before the third toll."),
        ("court", "The Midnight Star", "Defeat Krampus for a Rimeheart, treasure and one of three keepsakes. Combine the heart with gold and diamonds. The resulting Midnight Star grants night vision and Haste while held in your off hand.")
     ]),
    ("Your first spell", "Open a blank book and cast night vision in Jug Nouveau.",
     [
        ("first_spell", "Open the Composer", "Use a blank Novice Spell Book in your main hand while looking into open air. Choose Guide. If the draft is empty and you know all three words, try the example. You can undo it."),
        ("spell_ready", "Self · Burst · Conjure Magelight", "Pick those words under Reach, Target and Effect. Skip Refine. Check the preview, choose Inscribe, close and use the book. Sneak-use the written book to edit. Capacity limits the draft. Casting draws from your personal Focus.")
     ]),
    ("Around the Overworld", "Find furniture, stock a shelf and take a quieter walk home.",
     [
        ("creative_winter", "Creative search", "Open Search and choose a category beside the results. Your text stays when you change categories. Try girl christmas, light blue or ice skiff. All restores the full catalog. Tag and namespaced searches still work."),
        ("creative_sofa", "Search by a familiar name", "Try sofa cherry. You can switch the word order. Matching groups can overlap."),
        ("repair_crafted_cherry_couch", "Sit together", "Crafted couch arms now sit on the outside ends across all eleven woods. Existing joined couches use the corrected shapes."),
        ("repair_household_light_fridge", "Kitchen fronts", "New kitchen placements face the builder. This also works when placing against a wall. The Confection Oven uses horizontal furnace placement. Old placements keep their orientation."),
        ("repair_homeworks_oak_sink_counter", "Stock the Pantry Shelf", "Aim at a slot and use an item to leave one on display. Use an empty hand to take it back. Six positions retain gaps and item details. Preserves keep their jar art."),
        ("repair_furnitureworks_oak_kitchen_sink", "Other repairs", "Use a pickaxe for ice and snow brickwork, including walls, slabs and stairs. Snow also takes a shovel. Both Christmas guards now respond to hostile Hunter Wolves. Ordinary surface enemies hit less hard and nearby players share a much rarer werewolf roll.")
     ])
]


def label(item):
    domain, key = item.split(":")
    for prefix in ("item", "block"):
        name = LANG.get(f"{prefix}.{domain}.{key}")
        if name:
            return name
    return key.replace("_", " ").title()


def photo(path, card=False):
    with Image.open(path) as source:
        im = source.convert("RGB")
        if card:
            w, h = im.size
            side = min(w, h)
            im = im.crop(((w-side)//2, 0, (w+side)//2, side))
        bound = 660 if card else 1440
        im.thumbnail((bound, bound), Image.Resampling.LANCZOS)
        out = io.BytesIO()
        im.save(out, "WEBP", quality=90, method=4)
    return "data:image/webp;base64," + base64.b64encode(out.getvalue()).decode()


def category(key):
    if key.startswith("ice_race_"):
        return "Race equipment"
    if key.startswith("krampus_"):
        return "Hollow keepsakes" if key[8:] in gifts.PIECES else "Hollow building"
    if key.startswith("coquette_"):
        return "Bluebell decorations"
    if key.startswith("bluebell_"):
        return "Toy boutique" if key[9:] in shops.TOYS else "Bluebell building"
    return "Chocolatier" if key.removeprefix("chocolate_shop_") in shops.COCOA else "Chocolate masonry"


def placement(key):
    if key == "ice_race_start":
        return "Optional start marking. Survey the actual gate with /icerace."
    if key == "ice_race_split":
        return "Optional checkpoint marking. Use /icerace show with the course name to see the surveyed line."
    if key == "ice_race_signal":
        return "Use an empty hand to change red to green. The marshal controls this signal by hand."
    if key.startswith("ice_race_"):
        return "Place beside the lane. The race clock runs on the two ice strips."
    if key.startswith("coquette_bluebell_"):
        stem, wall, hang, lamps = key.removeprefix("coquette_bluebell_"), blue.WALL, blue.HANG, blue.LIGHTS
    elif key.startswith("krampus_"):
        stem, wall, hang, lamps = key[8:], {"wreath"}, {"toll_bell"}, gifts.LIGHTS
    else:
        stem = key.removeprefix("bluebell_").removeprefix("chocolate_shop_")
        wall, hang, lamps = shops.WALL, shops.HANG, shops.LIGHTS
    tips = []
    if stem in wall:
        tips.append("Mount on a wall.")
    if stem in hang:
        tips.append("Hang beneath a block.")
    if stem in lamps:
        tips.append("Use an empty hand to switch the light.")
    if stem == "chair":
        tips.append("Use to sit.")
    if stem.endswith("_wall"):
        tips.append("Joins diagonally.")
    return " ".join(tips)


def recipe(key):
    path = DATA / "recipe" / (key+".json")
    if not path.exists() or key.startswith("krampus_") and key[8:] in gifts.PIECES:
        return dict(source=LANG[acquisition.PREFIX+"."+key].split(" These details apply")[0])
    doc = json.loads(path.read_bytes())
    shaped = "pattern" in doc
    if shaped:
        rows = doc["pattern"]
        grid = [doc["key"].get(c) for row in rows for c in row.ljust(3)]
    else:
        grid = list(doc["ingredients"])
    assert len(grid) <= 9 and doc["result"]["id"] == "jugcraft:"+key
    return dict(shaped=shaped, grid=grid + [None]*(9-len(grid)), count=doc["result"].get("count",1),
                ingredients=[dict(id=k, name=label(k), n=n) for k,n in Counter(filter(None,grid)).items()])


ORIGINAL_HOLLOW={"wine_ribbon","ash_mint","black_icing","mourning_planks","black_parcel","plum_parcel",
                 "bellstone","gilt_bellstone","cloven_tiles","winter_ledger","ember_glass","ghostlight","coal_sack",
                 *(k for group in gifts.GROUPS.values() for k in group)}


def build(folders, output):
    images = {re.sub(r"^\d+_", "", f.stem):f for folder in folders for f in sorted(folder.glob("*.png"))}
    cards = []
    for path in sorted((ART/"blockstates").glob("*.json")):
        key = path.stem
        # This dated guide uses the original workshop capture set. The later court has its own tour.
        if key.startswith("krampus_") and key[8:] not in ORIGINAL_HOLLOW:
            continue
        if not key.startswith(PREFIXES):
            continue
        cards.append(dict(key=key, name=label("jugcraft:"+key), group=category(key),
                          tip=placement(key), image=photo(images["piece_"+key], True), **recipe(key)))
    chapters = [dict(title=t, sub=s, slides=[dict(name=n, body=b, cmd=cmd[0] if cmd else "",
                 image=photo(images[k])) for k,n,b,*cmd in slides]) for t,s,slides in CHAPTERS]
    payload = json.dumps(dict(cards=cards,chapters=chapters,cover=photo(images["bridge_example"])),ensure_ascii=False).replace("</", "<\\/")
    template = Path(__file__).with_suffix(".html").read_text(encoding="utf8")
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(template.replace("/*GUIDE*/null", payload), encoding="utf8")
    print(Counter(c["group"] for c in cards), output.stat().st_size)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("output", type=Path)
    parser.add_argument("screenshots", nargs="+", type=Path)
    args = parser.parse_args()
    build(args.screenshots, args.output)
