"""Export a separate creative review pack. Nothing is placed on world load."""
import argparse
import json
from pathlib import Path
import zipfile

import copper_kettle
import current_house
import home_interiors
import home_midden
import home_practical
import night_house
import public_dome
import rose_and_rye
import vesper_garden
from retro_game_shop import DATA_VERSION, nbt_bytes, state

SIZE = (121, 28, 109)
OPPOSITE = dict(north="south", south="north", east="west", west="east")
NORTH = [(20, public_dome), (60, vesper_garden), (100, current_house)]
SOUTH = [(20, night_house), (60, rose_and_rye), (100, copper_kettle)]
SITES = (9, 23, 37, 51, 69, 83, 97, 111)


def rotate(p):
    # A half turn preserves handedness, stair shape and log axes. Side connections
    # rotate by property name and horizontal facings rotate by value.
    assert "rotation" not in p and "orientation" not in p
    return {OPPOSITE.get(k, k): OPPOSITE.get(v, v) for k, v in p.items()}


def exhibits():
    lessons = ["college_" + a[0] for a in home_practical.DESIGNS]
    midden = ["college_" + a[0] for a in home_midden.DESIGNS]
    stable = [k for k in home_interiors.CATALOG if k.startswith("stable_")]
    return ([lessons[i:i+10] for i in range(0, 80, 10)],
            [midden[:9], midden[9:18], midden[18:28], midden[28:],
             stable[:11], stable[11:21], stable[21:31], stable[31:]])


def build():
    cells, contents = {}, {}

    def put(x, y, z, k, **props):
        assert 0 <= x < SIZE[0] and 0 <= y < SIZE[1] and 0 <= z < SIZE[2]
        cells[x, y, z] = state(k if ":" in k else "minecraft:" + k, **props)

    # A continuous floor also lets the owner inspect it above ground in a flat test world.
    for x in range(121):
        for z in range(109):
            path = 42 <= z <= 84 or 56 <= x <= 64
            k = "grass_block"
            if path:
                k = "stone_bricks" if (x + 3*z) % 17 == 0 else "andesite"
                if z in (42, 46, 58, 68, 80, 84):
                    k = "polished_andesite"
                if abs(x-60) <= 2 or abs(z-63) <= 2:
                    k = "bricks"
                if abs(x-60) == 3 or abs(z-63) == 3:
                    k = "smooth_sandstone"
            put(x, 0, z, k)

    for south, row in enumerate((NORTH, SOUTH)):
        for mid, source in row:
            t = source.build()
            w, _, depth = t["size"]
            assert not t["entities"]
            for b in t["blocks"]:
                u, y, v = b["pos"]
                x = mid + (w//2-u if south else u-w//2)
                z = 85+depth-1-v if south else 41-depth+v
                s = t["palette"][b["state"]]
                props = s.get("properties", {})
                put(x, y, z, s["id"], **(rotate(props) if south else props))
                if "nbt" in b:
                    contents[x, y, z] = b["nbt"]
            for z in range(85, 88) if south else range(39, 42):
                for x in range(mid-4, mid+5):
                    if cells[x, 0, z][0] == "minecraft:grass_block":
                        put(x, 0, z, "stone_bricks")

    # Sixteen open-front show windows, one per lesson or workshop collection.
    for side, row in enumerate(exhibits()):
        z, step, facing = (52, 1, "south") if not side else (74, -1, "north")
        colors = ("yellow orange light_blue brown cyan lime magenta purple" if not side
                  else "orange red green blue brown green red cyan").split()
        for mid, keys, color in zip(SITES, row, colors, strict=True):
            assert 9 <= len(keys) <= 11
            for dx in range(-6, 7):
                x = mid+dx
                for run in range(-1, 3):
                    put(x, 0, z+step*run, "spruce_planks")
                    put(x, 5 if run <= 0 else 4, z+step*run, (color if dx % 2 == 0 else "white")+"_wool")
                for y in range(1, 5):
                    frame = abs(dx) == 6 or y in (1, 4)
                    put(x, y, z-step, "stripped_dark_oak_log" if frame else "smooth_sandstone")
                put(x, 4, z, "stripped_spruce_log", axis="x")
                if abs(dx) == 6:
                    for y in (1, 2, 3):
                        put(x, y, z+2*step, "dark_oak_fence")
                else:
                    put(x, 1, z, "stripped_dark_oak_log")
                if abs(dx) == 5:
                    put(x, 1, z+2*step, "potted_fern")
                if dx in (-4, 4):
                    put(x, 3, z+step, "lantern", hanging=True)
            for i, key in enumerate(keys):
                x = mid+step*(i-len(keys)//2)
                if key.endswith("_mobile"):
                    put(x, 3, z, "stripped_spruce_log")
                put(x, 2, z, "jugcraft:"+key, facing=facing)

    # Planted seats face the main aisle. Leave uninterrupted paths around the fountain.
    for x in (12, 27, 42, 78, 93, 108):
        for z, facing in ((58, "north"), (68, "south")):
            for dx in range(-3, 4):
                if abs(dx) < 2:
                    put(x+dx, 1, z, "spruce_stairs", facing=facing)
                else:
                    put(x+dx, 1, z, "bricks")
                    if abs(dx) == 3:
                        put(x+dx, 2, z, "flowering_azalea_leaves", persistent=True)
                    else:
                        put(x+dx, 2, z, "potted_allium")
            back = z+(-1 if facing == "north" else 1)
            for dx in range(-2, 3):
                put(x+dx, 1, back, "azalea_leaves", persistent=True)

    # A low illuminated basin keeps the view between the garden and bakery open.
    for dx in range(-3, 4):
        for dz in range(-3, 4):
            x, z = 60+dx, 63+dz
            if abs(dx)+abs(dz) > 5:
                continue
            edge = max(abs(dx), abs(dz)) == 3 or abs(dx)+abs(dz) == 5
            put(x, 0, z, "sea_lantern" if abs(dx)+abs(dz) == 1 else "prismarine_bricks")
            put(x, 1, z, "waxed_oxidized_cut_copper" if edge else "water")
    put(60, 1, 63, "prismarine_bricks")
    put(60, 2, 63, "prismarine_bricks")
    put(60, 3, 63, "water")
    for dx in (-2, 2):
        for dz in (-2, 2):
            put(60+dx, 1, 63+dz, "waxed_oxidized_cut_copper")
            put(60+dx, 2, 63+dz, "lantern")

    for z in (44, 82):
        for x in (3, 33, 46, 74, 87, 117):
            put(x, 1, z, "bricks")
            for y in range(2, 5):
                put(x, y, z, "oak_log")
            for dx in range(-2, 3):
                for dz in range(-2, 3):
                    for y in range(4, 8):
                        if abs(dx)+abs(dz)+abs(y-5) <= 2:
                            put(x+dx, y, z+dz, "azalea_leaves" if y < 6 else "flowering_azalea_leaves", persistent=True)
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                put(x+dx, 1, z+dz, "brick_slab")
    for x in (5, 20, 35, 49, 71, 85, 100, 115):
        for z in (58, 68):
            put(x, 1, z, "polished_deepslate")
            put(x, 2, z, "dark_oak_fence")
            put(x, 3, z, "dark_oak_fence")
            put(x, 4, z, "ochre_froglight")
            put(x, 5, z, "waxed_cut_copper_slab")

    palette = sorted(set(cells.values()))
    indices = {s: i for i, s in enumerate(palette)}
    return dict(DataVersion=DATA_VERSION, size=list(SIZE), entities=[],
                palette=[{"id": k, **({"properties": dict(p)} if p else {})} for k, p in palette],
                blocks=[dict(pos=list(pos), state=indices[s], **({"nbt": contents[pos]} if pos in contents else {}))
                        for pos, s in sorted(cells.items(), key=lambda kv: kv[0][1])])


def export(path):
    pack = dict(description="Jugcraft Winter Walk • creative review • place manually on a clear test plot",
                min_format=121, max_format=121)
    with zipfile.ZipFile(path, "w") as z:
        for name, data in [("pack.mcmeta", json.dumps({"pack": pack}).encode()),
                           ("data/winter_walk/structure/exhibition.nbt", nbt_bytes(build()))]:
            z.writestr(zipfile.ZipInfo(name), data)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("output", type=Path)
    export(parser.parse_args().output)
