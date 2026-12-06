"""Crafting data, painted sheet metal and parked recovery crawler for the goblin yards."""
import json
import math
from pathlib import Path
from random import Random

from PIL import Image, ImageDraw
from asset_png import save_rgba
from model_writer import finish_elements, scaled_elements, split_model, unpack

RESOURCES = Path(__file__).resolve().parents[1] / "src/main/resources"
ASSETS = RESOURCES / "assets/jugcraft"
DATA = RESOURCES / "data/jugcraft"
RED = "kiln_red_corrugated_sheet"
GREEN = "aged_green_corrugated_sheet"
PLATE = "riveted_iron_plating"
CRAWLER = "goblin_salvage_crawler"
HEAVY = "goblin_heavy_recovery_crawler"
FOLDER = "goblin_ironworks"
MATERIAL = "jugcraft:block/" + FOLDER + "/"
OUTPUTS = set()


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, separators=(",", ":")) + "\n", encoding="utf8")
    OUTPUTS.add(path)


def texture(name, im):
    path = ASSETS / "textures/block" / FOLDER / (name + ".png")
    save_rgba(im, path)
    OUTPUTS.add(path)


def shade(color, amount):
    return tuple(max(0, min(255, round(c + amount))) for c in color)


def corrugated(name, seed, base, patch):
    """Rolled four-flute stock with drawn highlights, bolted laps and oxidized bare ends."""
    rng = Random(seed)
    size = 32
    im = Image.new("RGB", (size, size))
    pen = ImageDraw.Draw(im)
    # A second, overlapping sheet has its own longer rust runoff from a single corner.
    lap = (17 if seed % 2 else 25)
    wear = [rng.choice((0, 0, 1, 1, 2)) for _ in range(size)]
    for y in range(size):
        for x in range(size):
            lower = y >= lap
            fold = (x + (1 if lower else 0)) % 8
            rib = (8, 18, 12, 3, -6, -17, -18, -3)[fold]
            paint = patch if lower else base
            amount = rib + rng.randrange(-4, 5) + 4 * math.sin(x * .19 + y * .12)
            if y == lap:
                amount += 20
            elif y in (lap-1, lap+1):
                amount -= 12
            if y >= size - wear[x] or (fold == 5 and rng.random() < .06):
                paint = (123, 71, 48)
            im.putpixel((x, y), shade(paint, amount))
    for x in (3, 19):
        for y in (3, lap + 3):
            pen.line((x, y + 1, x, min(31, y + rng.randint(2, 6))), fill=shade(base, -27))
            pen.rectangle((x-1, y-1, x, y+1), fill=(64, 55, 49))
            pen.point((x-1, y-1), fill=(177, 153, 118))
    texture(name, im)


def plate_texture():
    rng = Random(53)
    im = Image.new("RGB", (32, 32))
    for y in range(32):
        for x in range(32):
            edge = min(x, y, 31-x, 31-y)
            shadow = -26 if edge == 0 else 9 if edge == 1 else 0
            warm = 0.5 + 0.5 * math.cos(.13*x+.19*y)
            im.putpixel((x, y), shade((78+14*warm, 81+4*warm, 78-7*warm), shadow + rng.randrange(-4, 5)))
    p = ImageDraw.Draw(im)
    for x,y in ((4,4),(27,4),(4,27),(27,27)):
        p.rectangle((x-1,y-1,x+1,y+1), fill=(52,48,44))
        p.line((x-1,y-1,x,y-1), fill=(155,149,128))
        p.point((x-1,y), fill=(115,113,104))
    for x,y in ((9,20),(11,19),(23,8)):
        p.line((x,y,x+2,y-1),fill=(108,102,88))
    texture("plate", im)


def crawler_textures():
    """Close-grained metal, rolled steel rope, painted gauge glass and stamped hub faces."""
    palette = {"iron": (84,84,78), "oxide": (124,76,50), "red_oxide": (145,67,45),
               "steel": (125,128,119), "track": (53,51,48), "shoe": (109,98,82),
               "bronze": (168,125,70), "rim": (53,61,59), "glass": (57,99,100),
               "cable": (76,72,62), "lamp": (239,192,107), "lamp_off": (109,94,65),
               "hub": (100,90,75), "stencil": (111,67,47)}
    for i,(name, base) in enumerate(palette.items()):
        rng = Random(i + 330)
        im = Image.new("RGB",(16,16))
        for y in range(16):
            for x in range(16):
                age = 4 * math.sin(x*.5+y*.31) + rng.randrange(-4,5)
                if name in ("glass", "lamp", "lamp_off"):
                    age += (7-y)*1.8 + (14 if (x+y) in (8,9,21) else 0)
                if name == "cable":
                    age += (12, -10, 1, 4)[(x+y//3)%4]
                im.putpixel((x,y), shade(base,age))
        p = ImageDraw.Draw(im)
        if name == "hub":
            p.ellipse((0,0,15,15),fill="#45423e",outline="#777267")
            p.ellipse((2,2,13,13),fill="#83715a",outline="#a1947c")
            for x,y in ((5,3),(11,5),(10,11),(4,10)):
                p.rectangle((x,y,x+1,y+1),fill="#413f39")
            p.ellipse((5,5,10,10),fill="#a18059",outline="#574f43")
            p.line((6,6,8,6),fill="#c2ac82")
        if name == "stencil":
            # White twin chevrons, painted on the back hood to identify the yard's recovery crew.
            for x in (2,8):
                p.line((x,11,x+3,5,x+5,10),fill="#d0bb8e",width=2)
            p.point((10,7),fill=base)
        texture(name, im)
    return {name: MATERIAL + name for name in palette}


def crawler_model():
    parts = []
    def box(x,y,z,X,Y,Z,material,rotation=None):
        part = ([x,y,z],[X,Y,Z],material)
        parts.append((*part, {"rotation":rotation}) if rotation else part)

    # Two free-standing track loops. The shoe edges show daylight between the road wheels.
    for x in (1,25):
        outer = "west" if x == 1 else "east"
        box(x+.45,.55,6,x+5.6,2.0,42,"track")
        box(x+.45,7.5,6,x+5.6,8.8,42,"track")
        for z, angle in ((5, -22.5), (43, 22.5)):
            box(x+.5,1.2,z-1,x+5.55,8.3,z+1,"track",("x",angle,[x+3,4.75,z]))
        for z in range(6,43,3):
            box(x,.05,z,x+6,1.05,z+1.95,"shoe")
            box(x,8.4,z-.12,x+6,9.2,z+1.95,"shoe")
        for z in (7,13,21,28,36,42):
            faces = {"*":"iron", outer:"hub!"}
            box(x+.58,1.65,z-2.42,x+5.38,6.65,z+2.42,faces)
            box(x+.73,2.42,z-3.03,x+5.22,5.87,z+3.03,"rim")
            box(x+1.0,1.18,z-1.38,x+5.0,7.12,z+1.38,"rim")

    # Beam chassis, aprons and access steps.
    box(4.1,5.4,5.7,27.9,10.1,43.8,"track")
    box(3.1,9.36,4.7,28.9,13.0,45.4,"oxide")
    for x in (1.6,23.3):
        box(x,9.35,4.1,x+7.1,10.25,45.9,"iron")
        for z in (19,23):
            box(x+1.0,7.6,z,x+5.5,9.51,z+1.0,"track")
        box(x+.23,7.12,18.5,x+5.9,7.74,24.6,"steel")

    # The cabin starts behind a low, open winch well. Framing sits proud of inset glazing.
    box(6.2,12.8,11.4,25.8,17.65,28.5,"red_oxide")
    box(7.45,17.65,12.1,24.55,23.25,27.5,"glass")
    for x in (6.75,24.2):
        box(x,17.42,11.58,x+1.1,23.8,12.96,"oxide")
        box(x,17.42,26.4,x+1.1,23.8,28.05,"oxide")
        box(x,17.65,19.9,x+1.04,23.52,20.7,"rim")
        box(x-.28,16.8,11.6,x+1.35,18.4,28.1,"oxide")
    box(15.45,17.5,11.75,16.55,23.65,12.37,"iron")
    box(5.75,22.97,10.7,26.25,24.35,29,"iron")
    box(6.8,24.35,11.75,25.2,25.03,27.92,"oxide")
    # Off-centre inspection hatch with a bent grab handle, and a small visor over the driver.
    box(8.4,25.03,16.25,15.6,25.69,22.7,"iron")
    for z in (17.5,20.7):
        box(10.8,25.69,z,11.55,26.44,z+.8,"bronze")
    box(10.73,26.44,17.45,11.62,26.96,21.56,"bronze")
    box(12,22.37,9.66,24.83,23.16,12.05,"oxide",("x",-22.5,[18.42,22.77,10.86]))
    box(6.4,13.5,11.14,25.6,14.2,11.72,"bronze")
    # Small side door, handle, rain strip and externally bolted hinges.
    for side in (6.02,25.70):
        box(side,12.96,19.45,side+.33,17.24,26.68,"iron")
        box(side-.12,15.81,20.17,side+.51,16.32,21.67,"bronze")
    for x in (5.71,25.96):
        for z in (19.86,25.90):
            box(x,13.25,z,x+.36,13.83,z+.68,"bronze")
        for y in (14.16,16.16):
            box(x,y,25.80,x+.46,y+.56,26.85,"steel")
    # Twin exhausts with real collars and soot-black mouths.
    for x,height in ((7.2,29.25),(24.8,31.4)):
        box(x-2,13,29.2,x+2,18.9,33.6,"oxide")
        box(x-1.22,18.9,30.15,x+1.22,height-.4,32.75,"oxide")
        box(x-1.53,22.9,29.85,x+1.53,23.65,33.0,"steel")
        box(x-1.56,height-.9,29.85,x+1.56,height,33.05,"iron")
        box(x-.94,height,30.47,x+.94,height+.1,32.44,"track")

    # Engine hood and louvred side plates behind the cab.
    box(7.15,12.8,28.55,24.85,18.1,42.5,"oxide")
    box(8.4,18.11,32.95,23.6,18.92,41.6,"red_oxide")
    for x in (6.97,24.65):
        for z in (34.2,36.2,38.2,40.2):
            box(x,14.12,z,x+.38,17.05,z+.85,"track")
            box(x-.13,16.7,z-.2,x+.5,17.34,z+1.15,"steel")
    box(17.0,13.15,42.46,23.8,15.95,42.84,{"*":"oxide","south":"stencil!"})
    # Side-mounted service hatch with square hinge lugs and a fan cover over the radiator.
    box(8.80,13.21,42.45,14.86,17.46,42.9,{"*":"iron","south":"hub!"})
    for z in (34.2,36.2,38.2):
        box(11.4,18.95,z,19.2,19.45,z+.62,"iron")
    # Chassis band with pale bolt heads; tail chains and towing eye.
    for x in (3.0,28.64):
        for z in (11.4,25.4,37.2):
            box(x-.15,10.24,z,x+.53,12.58,z+.88,"iron")
    for x in (2.8,28.5):
        for z in (8,13,26,34,43):
            box(x,10.77,z,x+.83,11.53,z+.83,"bronze")
    box(8,11.2,43.9,24,13.3,46,"iron")
    for x in (13.2,17.2):
        box(x,10.15,45.65,x+1.55,12.4,47.35,"bronze")
    box(13.2,10.15,46.75,18.75,11.35,47.65,"iron")

    # The recovery winch crosses the nose. Wound cable runs forward over the fairlead into an open hook.
    for x in (7.25,22.3):
        box(x,12.9,4.55,x+2.45,17.3,10.4,"oxide")
    box(9.15,13.52,5.15,22.9,16.65,9.82,"cable")
    for x in (9.77,21.05):
        box(x,13.17,4.8,x+.97,17.0,10.18,"steel")
    for x in (11.65,13.2,14.75,16.3,17.85,19.4):
        box(x,13.47,4.94,x+.52,16.99,9.96,"steel")
    box(15.42,13.68,1.45,16.52,14.63,7.8,"cable")
    box(13.1,12.55,2.2,19.1,13.69,3.6,"steel")
    box(15.35,10.25,.8,16.55,14.10,2.2,"bronze")
    box(15.35,9.42,.8,18.15,10.65,2.2,"bronze")
    box(17.0,10.65,.8,18.15,11.6,2.2,"steel")
    for x in (3.65,25.1):
        box(x,12.5,4.6,x+3.25,15.63,7.9,"rim")
        box(x+.34,12.88,4.25,x+2.91,15.25,4.71,"lamp")
    return parts


def fleet_plate():
    """Enamel repair-shop number plate, sized to read across the yard."""
    plate = Image.new("RGB", (32, 16), "#81563b")
    p = ImageDraw.Draw(plate)
    p.rectangle((0, 0, 31, 15), outline="#503f35")
    p.rectangle((1, 1, 30, 14), outline="#bb9161")
    # Stamped 07 in warm cream, with dark scratches intentionally breaking the paint.
    p.line((9, 4, 14, 4, 14, 11, 9, 11, 9, 4), fill="#e7d6ab", width=2)
    p.line((17, 4, 24, 4, 20, 11), fill="#e7d6ab", width=2)
    p.point((9, 8), fill="#875f46")
    p.point((22, 4), fill="#875f46")
    for x in (3, 28):
        p.rectangle((x, 6, x + 1, 8), fill="#473e34")
        p.point((x, 6), fill="#d5b58b")
    texture("fleet_07", plate)


def heavy_crawler_model():
    # Keep the foundry family's exposed winch, staggered stacks and tread profile, rebuilding
    # them at chassis scale. The driver climbs a two-step grease platform to the cab door.
    def enlarge(point):
        return [round(v * factor, 4) for v, factor in zip(point, (1.5, 1.35, 4 / 3))]

    parts = []
    for frm, to, material, options in map(unpack, crawler_model()):
        start, end = enlarge(frm), enlarge(to)
        if end[1] > 32 and start[2] < 16:
            # The roof begins over the cabin. Keep the space above the nose genuinely clear.
            start[2] = 16
        box = (start, end, material)
        rotation = options.get("rotation")
        if rotation:
            axis, angle, pivot = rotation
            parts.append((*box, {"rotation": (axis, angle, enlarge(pivot))}))
        else:
            parts.append(box)

    def add(x, y, z, end_x, end_y, end_z, material):
        parts.append(([x, y, z], [end_x, end_y, end_z], material))

    # Diamond-plate lower treads project beyond the skirts. Spring-mounted upper steps and
    # paired brass grab irons align with the door posts on the outside edge of each fender.
    for right in (False, True):
        outer = "east" if right else "west"
        def side(a, y, z, b, end_y, end_z, material):
            x, end_x = (48 - b, 48 - a) if right else (a, b)
            add(x, y, z, end_x, end_y, end_z, material)

        for z in (25.2, 31.7):
            side(1.0, 7.5, z, 5.5, 8.5, z + 1.1, "rim")
            side(1.6, 8.4, z, 2.4, 13.3, z + .86, "iron")
        side(.5, 7.8, 24.5, 4.2, 8.65, 33.4, "iron")
        for z in (25.5, 27.8, 30.1, 32.4):
            side(.42, 8.65, z, 3.9, 8.94, z + .46, "steel")
        for z in (24.7, 34.7):
            side(5.45, 13.7, z, 6.2, 22.75, z + .77, "bronze")
            side(5.45, 21.96, z, 9.65, 22.75, z + .77, "bronze")
            side(5.2, 13.4, z - .2, 6.4, 14.5, z + .98, "rim")
        # Flat painted fleet plates and field-replaceable hinge pins on both hood sides.
        side(9.45, 18.1, 44.0, 10.5, 23.6, 55.2, {"*": "oxide", outer: "fleet_07!"})
        for z in (45.5, 53.5):
            side(9.1, 17.45, z, 10.9, 18.0, z + 1.55, "bronze")
        # Cast guard curls over each headlamp; the opening keeps its lit face visible.
        side(5.2, 20.8, 5.6, 10.7, 21.6, 9.1, "iron")
        side(5.25, 17.15, 5.7, 5.89, 20.84, 8.65, "steel")
    # The equipment locker under the rear deck doubles as a step for a second mechanic.
    add(11.6, 14.8, 57.1, 21.5, 20.9, 60.6, "rim")
    add(12.05, 15.35, 60.45, 21.05, 20.45, 61.15, "oxide")
    add(14.15, 19.22, 61.12, 18.85, 19.93, 61.65, "bronze")
    return parts


def heavy_crawler_cells():
    """(Across, up, away) from the front-right master in the block entity-free multipart layout."""
    base = [(across, up, away) for away in range(4) for up in range(2) for across in range(3)]
    return base + [(across, 2, away) for away in (1, 2) for across in range(3)]


def write_crawler(block_id, mesh, footprint, textures):
    def model(name, elements):
        write(ASSETS / f"models/block/{name}.json", {"parent":"minecraft:block/block",
              "textures": {"particle":MATERIAL+"oxide", **textures}, "elements":elements})
    states = {}
    for part, elements in enumerate(split_model(block_id, mesh, footprint)):
        name = f"{block_id}_{part}"
        model(name, elements)
        lit_faces = any(face["texture"] == "#lamp" for e in elements for face in e["faces"].values())
        if lit_faces:
            write(ASSETS / f"models/block/{name}_off.json", {"parent":"jugcraft:block/"+name,
                                                          "textures":{"lamp":MATERIAL+"lamp_off"}})
        for rot, facing in enumerate(("north","east","south","west")):
            variant = {"model": "jugcraft:block/"+name}
            if rot:
                variant["y"] = rot*90
            key = f"facing={facing},part={part}"
            if lit_faces:
                states[key+",lit=true"] = variant
                states[key+",lit=false"] = {**variant,"model":variant["model"]+"_off"}
            else:
                states[key] = variant
    write(ASSETS / f"blockstates/{block_id}.json", {"variants":states})
    item = scaled_elements(mesh)
    finish_elements(item)
    model(block_id, item)


def materials():
    for name, seed, main, lap in ((RED,21,(145,66,48),(126,59,48)), (GREEN,68,(90,111,86),(78,99,81))):
        states = []
        for i in range(2):
            target = name if i == 0 else name+"_patched"
            corrugated(target, seed+5*i, main, lap)
            write(ASSETS / f"models/block/{target}.json",
                  {"parent":"minecraft:block/cube_all","textures":{"all":MATERIAL+target}})
            states.append({"model":"jugcraft:block/"+target,"weight":3 if i==0 else 1})
        write(ASSETS / f"blockstates/{name}.json", {"variants":{"":states}})
    plate_texture()
    write(ASSETS / f"models/block/{PLATE}.json", {"parent":"minecraft:block/cube_all","textures":{"all":MATERIAL+"plate"}})
    write(ASSETS / f"blockstates/{PLATE}.json", {"variants":{"":{"model":"jugcraft:block/"+PLATE}}})


def craftable(name, pattern, keys, count, unlock_material, multipart=False):
    item = "jugcraft:" + name
    enabled = {"fabric:load_conditions":[{"condition":"jugcraft:feature_enabled","feature":"town"}]}
    write(DATA / f"recipe/{name}.json", {"type":"minecraft:crafting_shaped","category":"building", **enabled,
          "pattern":pattern,"key":keys,"result":{"id":item,"count":count}})
    write(DATA / f"advancement/recipes/building/{name}.json", {"parent":"minecraft:recipes/root", **enabled,
          "criteria":{"material":{"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":unlock_material}]}}},
          "rewards":{"recipes":[item]}})
    condition = {"type":"minecraft:survives_explosion"}
    if multipart:
        condition = {"type":"minecraft:all_of","terms":[condition,{"type":"minecraft:match_block","blocks":item,
                                                                  "state":{"part":"0"}}]}
    write(DATA / f"loot_table/blocks/{name}.json", {"type":"minecraft:block","pools":[{"rolls":1,"condition":condition,
          "entries":[{"type":"minecraft:item","name":item}]}],"random_sequence":"jugcraft:blocks/"+name})


def counter_crafting():
    planks = "#minecraft:planks"
    iron = "minecraft:iron_nugget"
    copper = "minecraft:copper_ingot"
    recipes = {
        "salvage_tun": (["IPI","IBI","P P"], {"I":"minecraft:iron_ingot","P":planks,"B":"minecraft:barrel"}, "minecraft:barrel", 1),
        "split_claim_hatch": (["PPP","TIT"], {"P":planks,"T":"minecraft:spruce_trapdoor","I":iron}, "minecraft:spruce_trapdoor", 1),
        "hanging_key_sign": (["PPP","C C","IKI"], {"P":planks,"C":"minecraft:iron_chain","I":iron,"K":copper}, "minecraft:iron_chain", 1),
        "claim_tag_rail": (["IPI","N N"], {"I":iron,"P":planks,"N":copper}, copper, 2),
        "patch_pane_lantern": ([" C ","GLY"," I "], {"C":"minecraft:iron_chain","G":"minecraft:green_stained_glass_pane",
                               "Y":"minecraft:yellow_stained_glass_pane","L":"minecraft:lantern","I":iron}, "minecraft:lantern", 1),
        "green_seam_crate": (["PPP","GBG","PIP"], {"P":planks,"G":"minecraft:glow_lichen","B":"minecraft:lime_dye","I":iron}, "minecraft:glow_lichen", 1),
        "rope_bound_pile_sleeve": ([" S ","SLS"," S "], {"S":"minecraft:string","L":"#minecraft:logs"}, "minecraft:string", 2),
        "riveted_knee_brace": (["IIN"," II","  I"], {"I":iron,"N":"jugcraft:"+PLATE}, "jugcraft:"+PLATE, 2),
    }
    for name, (pattern, keys, unlock, count) in recipes.items():
        craftable(name, pattern, keys, count, unlock, multipart=name == "salvage_tun")


def crafting():
    recipes = {RED: (["NNN","IDI"], {"N":"minecraft:iron_nugget","I":"minecraft:iron_ingot","D":"minecraft:red_dye"},8),
               GREEN: (["NNN","IDI"], {"N":"minecraft:iron_nugget","I":"minecraft:iron_ingot","D":"minecraft:green_dye"},8),
               PLATE: (["NIN"," I ","NIN"], {"N":"minecraft:iron_nugget","I":"minecraft:iron_ingot"},8),
               CRAWLER: (["SGS","LPL","CBC"], {"S":"minecraft:copper_ingot","G":"minecraft:tinted_glass",
                    "L":"jugcraft:"+RED,"P":"minecraft:piston","C":"minecraft:iron_chain","B":"jugcraft:"+PLATE},1),
               HEAVY: ([" I ","PCP","TIT"], {"I":"minecraft:iron_ingot","P":"jugcraft:"+PLATE,
                    "C":"jugcraft:"+CRAWLER,"T":"minecraft:iron_chain"},1)}
    for name, (pattern,keys,count) in recipes.items():
        write(ASSETS / f"items/{name}.json", {"model":{"type":"minecraft:model","model":"jugcraft:block/"+name}})
        required = keys["C"] if name == HEAVY else keys["B"] if name == CRAWLER else keys["I"]
        craftable(name, pattern, keys, count, required, multipart=name in (CRAWLER, HEAVY))
    counter_crafting()


def generate():
    materials()
    textures = crawler_textures()
    compact = [(1-right, up, away) for away in range(3) for up in range(2) for right in range(2)]
    write_crawler(CRAWLER, crawler_model(), compact, textures)
    fleet_plate()
    heavy = [(2-across, up, away) for across, up, away in heavy_crawler_cells()]
    write_crawler(HEAVY, heavy_crawler_model(), heavy, {**textures, "fleet_07": MATERIAL+"fleet_07"})
    crafting()


if __name__ == "__main__":
    generate()

