"""Build the self-contained December field guide from Minecraft captures and game data."""
import argparse
import base64
from collections import Counter, defaultdict
import io
import json
from pathlib import Path
import re

from PIL import Image

import acquisition
import bluebell_data as blue
import export_sugar_circuit as circuit
import hollow_keepsakes as gifts
import winter_shops as shops

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources"
ART = ROOT / "assets/jugcraft"
DATA = ROOT / "data/jugcraft"
LANG = json.loads((ART / "lang/en_us.json").read_bytes())
PREFIXES = ("bluebell_", "coquette_bluebell_", "chocolate_shop_", "krampus_")

CHAPTERS = [
    ("The winter market", "Build both shops, visit the pavilion and take a lap on blue ice.",
     [
        ("circuit_market", "Sugar Circuit", "The optional Sugar-Circuit.zip contains the market, stands and track. Put the ZIP in the datapacks folder of a spare Creative Superflat world running this build. Enable commands and run /reload. Nothing builds automatically."),
        ("circuit_overhead", "Place the exhibition", "Stand on level ground at the centre of a clear 127 × 91 area. Allow 24 blocks of height including the floor. Placement replaces blocks inside the build. Keep this out of valued saves.", "/place template sugar_circuit:exhibition ~-63 ~-1 ~-45"),
        ("circuit_toyshop_dusk", "West · Bluebell", "Look for the blue roof. Inside are the ballet, winter toys and a miniature railway. The building itself displays the matching pastel materials."),
        ("circuit_cocoa_dusk", "East · The chocolatier", "Visit the counter for chocolates, a fountain and scales. Look up close for caramel seams, wafer layers and the different brick finishes."),
        ("circuit_pavilion_dusk", "South · Krampus pavilion", "See all the Hollow pieces without leaving the exhibition. Each catalog entry gives one location relative to where you stood when you placed the market."),
        ("circuit_grid", "Starting line", "Bring your own boats. Place them on the southern straight, about 33 blocks south of the centre, facing east. Boats in these photographs were added for the race.")
     ]),
    ("Race the ice", "Three numbered classes. Pick a color at the start line.",
     [
        ("boat_rear", "Agree on a class", "The number is visible on the sides and stern. The server sets the limit from the hull, even after renaming. Hosts check the grid themselves. To craft one, put an oak boat between two iron ingots, dye above and packed ice below."),
        ("boat_lagoon", "Lagoon · 50 cc", "Cyan dye. Up to 12 blocks per second on straight ice. Start here for technical tracks. Place on clear ground and board with an empty hand."),
        ("boat_citrus", "Citrus · 100 cc", "Orange dye. Up to 20 blocks per second. Steer into bends early. Release forward to coast, hold back to slow and reverse, or hold Jump to brake."),
        ("boat_comet", "Comet · 150 cc", "Purple dye. Up to 28 blocks per second. Leave room to slide. Sneak to dismount. The owner can sneak-use the stationary empty boat with a free hand to pack it up.")
     ]),
    ("Krampus Hollow", "Follow the bells through crooked firs. Bring back a little of the long night.",
     [
        ("misfit_post", "Make a crossing bell", "Place red wool above a bell, packed ice below and a gold ingot on each side. Stand on solid Overworld ground, dismount and ring into the air. In the Hollow, sneak and ring to find a landmark. Ring normally to return. Lost the bell? Use /krampus home."),
        ("misfit_post_inside", "Misfit Post", "Look for the letter above the door. Search the post for supplies, ledger tiles and a souvenir. All three landmark caches contain ribbons. The striped candy hooks are scenery."),
        ("ribbon_mill", "Ribbon Mill", "Follow the wheel to the mill. Its cache holds extra ribbons, parcels and a chance at diamonds or gold. Use /krampus trail if you lose your bearings."),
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
    if key.startswith("krampus_"):
        return "Hollow keepsakes" if key[8:] in gifts.PIECES or key == "krampus_coal_sack" else "Hollow building"
    if key.startswith("coquette_"):
        return "Bluebell decorations"
    if key.startswith("bluebell_"):
        return "Toy boutique" if key[9:] in shops.TOYS else "Bluebell building"
    return "Chocolatier" if key[15:] in shops.COCOA else "Chocolate masonry"


def placement(key):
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
    if not path.exists():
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


def build(folders, output):
    images = {re.sub(r"^\d+_", "", f.stem):f for folder in folders for f in sorted(folder.glob("*.png"))}
    plot = circuit.Plot()
    plot.build()
    locations = defaultdict(list)
    for (x,y,z), (block,props) in plot.cells.items():
        if block.startswith("jugcraft:"):
            locations[block[9:]].append((x-63, y-1, z-45))
    cards = []
    for path in sorted((ART/"blockstates").glob("*.json")):
        key = path.stem
        if not key.startswith(PREFIXES):
            continue
        coord = min(locations[key], key=lambda p:sum(v*v for v in p))
        cards.append(dict(key=key, name=label("jugcraft:"+key), group=category(key), loc=coord,
                          tip=placement(key), image=photo(images["piece_"+key], True), **recipe(key)))
    chapters = [dict(title=t, sub=s, slides=[dict(name=n, body=b, cmd=cmd[0] if cmd else "",
                 image=photo(images[k])) for k,n,b,*cmd in slides]) for t,s,slides in CHAPTERS]
    payload = json.dumps(dict(cards=cards,chapters=chapters),ensure_ascii=False).replace("</", "<\\/")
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
