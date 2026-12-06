"""Author the modular Snow Fort kit. Existing Ecology masonry supplies the side texture."""
import json
import random
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/jugcraft"
DATA = ROOT / "src/main/resources/data/jugcraft"
TEXTURES = ASSETS / "textures/block"
BRICK = "jugcraft:menagerie/ecology/block/snow_bricks"
FORT = "jugcraft:block/"
BLOCK = "jugcraft:"
BRICK_ITEM = "jugcraft:ecology_snow_bricks"
DIRS = {"north": 0, "east": 90, "south": 180, "west": 270}
FACES = ("north", "east", "south", "west", "up", "down")


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, separators=(",", ":")) + "\n", encoding="utf-8")


def make_textures():
    TEXTURES.mkdir(parents=True, exist_ok=True)
    rng = random.Random(97)

    def frost():
        image = Image.new("RGB", (16, 16), "#e6f2f2")
        d = ImageDraw.Draw(image)
        for _ in range(42):
            x, y = rng.randrange(16), rng.randrange(16)
            d.line((x, y, min(15, x + rng.randrange(1, 4)), y),
                   fill=rng.choice(("#f7fcf9", "#d6e7ec", "#ebf5f4", "#dfedef")))
        return image

    powder = frost()
    powder.save(TEXTURES / "snow_fort_powder.png")

    # The portal's central keystone and wedge joints follow its opening on both faces.
    arch = frost()
    d = ImageDraw.Draw(arch)
    joints = (((0, 5), (2, 5)), ((0, 11), (2, 11)), ((2, 0), (4, 3)), ((4, 0), (5, 3)),
              ((7, 0), (7, 2)), ((10, 0), (9, 2)), ((13, 0), (11, 3)),
              ((13, 5), (15, 5)), ((13, 11), (15, 11)))
    for (x0, y0), (x1, y1) in joints:
        d.line((x0, y0, x1, y1), fill="#aecbd6")
        d.line((x0 + 1, y0, x1 + 1, y1), fill="#f9ffff")
    for x, y in ((0, 14), (1, 8), (3, 2), (14, 8), (15, 14)):
        d.point((x, y), fill="#bfd9df")
    arch.save(TEXTURES / "snow_fort_arch.png")

    wood = Image.new("RGB", (16, 16), "#a47850")
    d = ImageDraw.Draw(wood)
    for y in range(16):
        for _ in range(4):
            x = rng.randrange(16)
            d.line((x, y, min(15, x + rng.randrange(1, 6)), y),
                   fill=rng.choice(("#9b714b", "#b68b5c", "#b08255", "#986a48")))
    for x, y in ((1, 2), (8, 11)):
        d.line((x, y, x + 4, y), fill="#875e43")
        d.point((x + 2, y + 1), fill="#c29666")
    wood.save(TEXTURES / "snow_fort_larch.png")

    hatch = wood.copy()
    d = ImageDraw.Draw(hatch)
    for x in (4, 9, 13):
        d.line((x, 0, x, 15), fill="#70513f")
        d.line((x + 1, 0, x + 1, 14), fill="#bd9368")
    for y in (2, 12):
        d.rectangle((0, y, 15, y + 2), fill="#514d48")
        d.line((1, y, 14, y), fill="#7e827b")
        for x in (2, 7, 13):
            d.point((x, y + 1), fill="#cdac79")
    d.line((2, 10, 12, 5), fill="#775438", width=2)
    d.line((2, 9, 12, 4), fill="#bb9065", width=2)
    for x, y in ((0, 0), (1, 0), (4, 0), (15, 0), (0, 7), (15, 9), (13, 10)):
        d.line((x, y, min(15, x+2), y), fill="#d7e7e8")
        d.point((x, y+1), fill="#adc8d0")
    hatch.save(TEXTURES / "snow_fort_hatch.png")


def cuboid(box, material, **faces):
    return {"from": box[:3], "to": box[3:],
            "faces": {d: {"texture": "#" + faces.get(d, material)} for d in FACES}}


def model(name, textures, elements):
    write(ASSETS / f"models/block/{name}.json",
          {"parent": "minecraft:block/block", "textures": textures, "elements": elements})


def rotation(model_name, degrees):
    entry = {"model": FORT + model_name}
    if degrees:
        entry["y"] = degrees
    return entry


def pieces():
    tex = {"brick": BRICK, "cap": FORT + "snow_fort_powder", "arch": FORT + "snow_fort_arch", "particle": BRICK}
    wall = "snow_fort_wall"
    model(wall, tex, [
        cuboid([0,0,5,16,15,11], "brick", up="cap"),
        cuboid([0,15,4,16,16,12], "cap")
    ])
    corner = "snow_fort_corner"
    curve = [(0,5,3,11), (3,4,4,11), (4,3,5,11), (5,0,7,9), (7,0,9,7), (9,0,11,5)]
    model(corner, tex, [cuboid([x0,0,z0,x1,16,z1], "brick", up="cap") for x0,z0,x1,z1 in curve])
    tunnel = "snow_fort_tunnel"
    arch = [(0,0,2), (2,11,4), (4,13,12), (12,11,14), (14,0,16)]
    model(tunnel, tex, [cuboid([x0,y,0,x1,16,16], "brick", north="arch", south="arch", up="cap", down="cap")
                        for x0,y,x1 in arch])
    battlement = "snow_fort_battlement"
    model(battlement, tex, [
        cuboid([0,0,4,16,4,12], "brick", up="cap"), cuboid([0,4,5,4,9,11], "brick", up="cap"),
        cuboid([12,4,5,16,9,11], "brick", up="cap")
    ])
    for name in (wall, corner, tunnel, battlement):
        write(ASSETS / f"blockstates/{name}.json",
              {"variants": {"facing="+direction: rotation(name, y) for direction, y in DIRS.items()}})


def mould():
    name = "snow_brick_mould"
    textures = {"wood": FORT + "snow_fort_larch", "ash": "minecraft:block/stripped_birch_log",
                "iron": "minecraft:block/stripped_dark_oak_log", "cap": FORT + "snow_fort_powder",
                "particle": FORT + "snow_fort_larch"}
    frame = [cuboid([2,0,3,14,1,13], "wood"), cuboid([2,1,3,3,5,13], "wood"), cuboid([13,1,3,14,5,13], "wood"),
             cuboid([3,1,3,13,5,4], "wood"), cuboid([3,1,12,13,5,13], "wood"),
             cuboid([7.5,1,4,8.5,5,12], "ash")]
    for x in (0,14):
        frame.append(cuboid([x,2,6,x+2,4,10], "ash"))
    for x in (2.1,13.1):
        for z in (3.2,11.8):
            frame.append(cuboid([x,5,z,x+.8,5.18,z+.8], "iron"))
    model(name, textures, frame)
    variants = [{"when": {"facing": key}, "apply": rotation(name, y)} for key, y in DIRS.items()]
    for fill in range(1,5):
        level = 1 + fill*.95
        part = f"{name}_fill_{fill}"
        model(part, textures, [cuboid([3,1,4,7.5,level,12], "cap"), cuboid([8.5,1,4,13,level,12], "cap")])
        for key, y in DIRS.items():
            variants.append({"when":{"facing":key,"fill":str(fill)},"apply":rotation(part,y)})
    write(ASSETS / f"blockstates/{name}.json", {"multipart": variants})


def hatch():
    name = "snow_fort_crawl_hatch"
    states = {}
    for suffix in ("bottom","top","open"):
        write(ASSETS / f"models/block/{name}_{suffix}.json", {
            "parent": "minecraft:block/template_orientable_trapdoor_" + suffix,
            "textures":{"texture":FORT + "snow_fort_hatch"}})
    for direction, y in DIRS.items():
        for half in ("top","bottom"):
            for open_ in (False,True):
                inverted = open_ and half == "top"
                entry = rotation(name + "_" + ("open" if open_ else half), (y + 180 * inverted) % 360)
                if inverted:
                    entry["x"] = 180
                states[f"facing={direction},half={half},open={str(open_).lower()}"] = entry
    write(ASSETS / f"blockstates/{name}.json", {"variants":states})


def salvage_pool(fill):
    match = {"type":"minecraft:match_block", "blocks":"jugcraft:snow_brick_mould","state":{"fill":str(fill)}}
    entry = {"type":"minecraft:item","name":BRICK_ITEM if fill==4 else "minecraft:snowball"}
    if fill in (2,3):
        entry["modifier"] = {"type":"minecraft:set_count","count":fill}
    return {"rolls":1,"condition":{"type":"minecraft:all_of","terms":[match,{"type":"minecraft:survives_explosion"}]},
            "entries":[entry]}


def survival(name, pattern, keys, count, unlock):
    item_model = name + ("_bottom" if name == "snow_fort_crawl_hatch" else "")
    item_id = BLOCK + name
    write(ASSETS / f"items/{name}.json", {"model":{"type":"minecraft:model","model":FORT+item_model}})
    pools = [{"rolls":1,"condition":{"type":"minecraft:survives_explosion"},
              "entries":[{"type":"minecraft:item","name":item_id}]}]
    if name == "snow_brick_mould":
        pools.extend(salvage_pool(fill) for fill in range(1,5))
    write(DATA / f"loot_table/blocks/{name}.json", {"type":"minecraft:block","pools":pools,"random_sequence":"jugcraft:blocks/"+name})
    write(DATA / f"recipe/{name}.json", {"type":"minecraft:crafting_shaped","category":"building",
          "pattern":pattern,"key":keys,"result":{"id":item_id,"count":count}})
    criterion = {"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":unlock}]}}
    write(DATA / f"advancement/recipes/building/{name}.json", {"parent":"minecraft:recipes/root",
          "criteria":{"found":criterion},"rewards":{"recipes":[item_id]}})


if __name__ == "__main__":
    make_textures()
    pieces()
    mould()
    hatch()
    survival("snow_brick_mould", ["S S","PBP"],
             {"S":"minecraft:stick","P":"#minecraft:planks","B":"#minecraft:wooden_slabs"}, 1, "minecraft:snowball")
    survival("snow_fort_wall", ["BB","BB"], {"B":BRICK_ITEM}, 6, BRICK_ITEM)
    survival("snow_fort_corner", ["WW","W "], {"W":BLOCK+"snow_fort_wall"}, 3, BLOCK+"snow_fort_wall")
    survival("snow_fort_tunnel", ["BBB","B B"], {"B":BRICK_ITEM}, 4, BRICK_ITEM)
    survival("snow_fort_battlement", ["B B","WWW"], {"B":BRICK_ITEM,"W":BLOCK+"snow_fort_wall"}, 4, BLOCK+"snow_fort_wall")
    survival("snow_fort_crawl_hatch", ["S S","TTT"], {"S":"minecraft:snowball","T":"minecraft:spruce_slab"}, 2, "minecraft:spruce_slab")

