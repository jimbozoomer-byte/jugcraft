"""Build the full-height Victorian and Witchlight standards on the peppermint boulevard frame."""
import json

from PIL import Image

from asset_png import save_rgba
from peppermint_lamps import ASSETS, DATA, DIRECTIONS, lamp_voxels, rectangles, uv_key, write

GAS = "victorian_gas_lamp_post"
OPAL = "victorian_opal_lamp_post"
WITCH = "witchlight_boulevard_post"
OLD = "witchlight_lamp_post"
COLOURS = ("purple", "green", "orange", "blue", "red")
CELLS = [(1, y) for y in range(5)] + [(0, 3), (0, 4)]
LANGUAGE = {"block.jugcraft." + GAS: "Victorian Gas Lamp Post",
            "block.jugcraft." + OPAL: "Victorian Opal Lamp Post",
            "block.jugcraft." + WITCH: "Witchlight Lamp-Post"}
TILES = ["iron", "brass", "copper", "stone", "fluting", "amber", "amber_off", "opal", "opal_off"] + [
    colour + suffix for colour in COLOURS for suffix in ("", "_off")]
ATLAS = "jugcraft:block/boulevard_lamp_materials"


def make_atlas():
    atlas = Image.new("RGBA", (128, 128), (43, 43, 46, 255))
    textures = ASSETS / "textures"
    legacy = Image.open(textures / f"block/{OLD}.png").convert("RGBA")
    for index, tile in enumerate(TILES):
        if tile == "iron":
            metal = Image.open(textures / "newest/lightworks/block/metal.png").convert("RGB")
            patch = metal.point(lambda v: round(28 + v * .8))
        elif tile in ("brass", "copper"):
            filename = "deepstead_hammered_brass" if tile == "brass" else "dr_patina"
            patch = Image.open(textures / f"block/{filename}.png")
        elif tile in ("stone", "fluting"):
            patch = legacy.crop((39, 0, 51, 12) if tile == "stone" else (52, 0, 56, 16))
        elif tile.split("_")[0] in COLOURS:
            colour = tile.split("_")[0]
            model = ASSETS / f"models/block/{OLD}_{colour}{'' if tile.endswith('_off') else '_awake'}.json"
            pane = next(e for e in json.loads(model.read_text())["elements"] if e["from"] == [6.2, 20.5, 1.7])
            uv = pane["faces"]["north"]["uv"]
            patch = legacy.crop(tuple(round(v * legacy.width / 16) for v in uv))
        else:
            amber = tile.startswith("amber")
            patch = Image.new("RGBA", (16, 16))
            for x in range(16):
                for y in range(16):
                    centre = max(0, 1 - abs(x - 6) / 10)
                    highlight = centre * 15 + (8 if x in (4, 5) else 0) + (15 - y) / 3
                    rgb = (230, 173, 89) if amber else (196, 205, 194)
                    if tile.endswith("_off"):
                        rgb = (102, 87, 62) if amber else (108, 124, 122)
                        highlight *= .55
                    patch.putpixel((x, y), tuple(min(255, round(v + highlight)) for v in rgb) + (255,))
        atlas.paste(patch.resize((16, 16), Image.Resampling.NEAREST), (index % 8 * 16, index // 8 * 16))
    save_rgba(atlas, textures / "block/boulevard_lamp_materials.png")


def sculpt(style):
    frame = lamp_voxels(True, bare_frame=True)
    voxels = {}
    for (x, y, z), material in frame.items():
        if material in ("red", "ivory", "fir"):
            material = "fluting" if y < 65 else "iron"
        if y < 3 and style == WITCH:
            material = "stone"
        voxels[x, y, z] = material

    def box(x0, y0, z0, x1, y1, z1, material):
        for x in range(x0, x1):
            for y in range(y0, y1):
                for z in range(z0, z1):
                    voxels[x, y, z] = material

    def ring(cx, y, radius, height, material):
        for x in range(cx - radius, cx + radius):
            for z in range(8 - radius, 8 + radius):
                if abs(x + .5 - cx) + abs(z + .5 - 8) <= radius * 1.53:
                    box(x, y, z, x+1, y+height, z+1, material)

    trim = "copper" if style == OPAL else "brass"
    # Ribbed cast shaft with moulded ferrules. A returning iron scroll braces the crook from below.
    for y, radius, height, material in ((16,4,2,"iron"), (18,4,1,trim), (42,3,1,trim),
                                        (50,4,2,"iron"), (52,5,1,trim), (53,4,2,"iron"), (67,3,2,trim)):
        ring(24, y, radius, height, material)
    for x, y, width, height in ((21,57,2,8), (19,62,3,4), (17,65,3,3), (15,67,3,3),
                                (13,69,3,3), (12,71,2,3), (14,72,2,2), (15,70,2,3)):
        box(x, y, 7, x+width, y+height, 9, "iron")
    # A pin, an open link and a neck suspend each lantern from the same return tip.
    box(7,65,7,9,69,9,trim)
    box(6,64,7,7,67,9,"iron")
    box(9,64,7,10,67,9,"iron")
    box(6,63,7,10,65,9,"iron")
    ring(8, 48, 1, 2, trim)
    if style == OPAL:
        for y, radius, material in ((50,2,"iron"), (51,3,trim), (52,3,"glass"), (53,4,"glass"),
                                    (54,5,"glass"), (55,6,"glass"), (56,6,"glass"), (57,6,"glass"),
                                    (58,5,"glass"), (59,5,"glass"), (60,4,"glass"), (61,3,"glass"),
                                    (62,4,trim), (63,3,"copper"), (64,2,"copper")):
            ring(8, y, radius, 1, material)
        # Four curved straps clasp the milk-glass globe at its waist.
        for y, radius in ((52,3), (53,4), (54,5), (55,6), (56,6), (57,6), (58,5), (59,5), (60,4), (61,3)):
            for x, z in ((8-radius,7), (7+radius,8), (8,8-radius), (7,7+radius)):
                box(x,y,z,x+1,y+1,z+1,trim)
    else:
        # Both cages flare towards their eaves. The gothic one has pointed corner pinnacles
        # and an open central diamond in each leaded pane, through which its moving wisp shows.
        ring(8, 50, 3, 2, trim)
        for y in range(52, 62):
            r = 3 if y < 55 else 4 if y < 58 else 5
            for x in range(8-r, 8+r):
                for z in range(8-r, 8+r):
                    edge_x = x in (8-r, 7+r)
                    edge_z = z in (8-r, 7+r)
                    if not edge_x and not edge_z:
                        continue
                    width = abs((z if edge_x else x) + .5 - 8)
                    if style == WITCH and width + abs(y - 56.5) * .65 < 2.15:
                        continue
                    material = "iron" if edge_x and edge_z else "glass"
                    box(x,y,z,x+1,y+1,z+1,material)
        for y, r, mat in ((61,6,trim), (62,5,"iron"), (63,4,trim), (64,3,"iron"), (65,2,trim)):
            ring(8, y, r, 1, mat)
        if style == WITCH:
            for x in (3, 12):
                for z in (3, 12):
                    box(x,60,z,x+1,64,z+1,"iron")
    return voxels


def tile_uv(material, side, pixels, width, height):
    _, u, v = uv_key(side, pixels[0])
    index = TILES.index(material)
    ox, oy = index % 8 * 16, index // 8 * 16
    return [(ox + u) / 8, (oy + v) / 8, (ox + u + width) / 8, (oy + v + height) / 8]


def geometry(faces, glass, lit):
    parts = [[] for _ in CELLS]
    item = []
    for cell, side, material, w, h, pixels, (low, high) in faces:
        tile = (glass if lit else glass + "_off") if material == "glass" else material
        surface = {"faces": {side: {"uv": tile_uv(tile, side, pixels, w, h), "texture": "#skin"}}}
        if material == "glass" and lit:
            surface["light_emission"] = 13
        axis = next(i for i, d in enumerate(DIRECTIONS[side]) if d)
        a, b = list(low), list(high)
        a[axis] = b[axis] = high[axis] if DIRECTIONS[side][axis] > 0 else low[axis]
        origin = (cell[0]*16, cell[1]*16, 0)
        parts[CELLS.index(cell)].append({**surface, "from": [p-o for p,o in zip(a,origin)], "to": [p-o for p,o in zip(b,origin)]})

        def miniature(p):
            return [8+(p[0]-16)*.1875, .5+p[1]*.1875, 8+(p[2]-8)*.1875]
        item.append({**surface, "from": miniature(a), "to": miniature(b)})
    return parts, item


def model(elements):
    return {"parent":"minecraft:block/block", "textures":{"skin":ATLAS,"particle":"jugcraft:newest/lightworks/block/metal"},
            "elements":elements}


def generate(name):
    faces = rectangles(sculpt(name), group_material=True)
    item_name = OLD if name == WITCH else name
    glass_types = COLOURS if name == WITCH else (("amber",) if name == GAS else ("opal",))
    variants = {}
    for glass in glass_types:
        for lit in (True, False):
            parts, item = geometry(faces, glass, lit)
            assert all(parts)
            if glass == glass_types[0] and lit:
                inventory = model(item)
                inventory["display"] = {"gui": {"rotation": [12,18,0], "scale": [1,1,1]}}
                write(ASSETS / f"models/item/{item_name}.json", inventory)
            for i, elements in enumerate(parts):
                suffix = ""
                if i == 5:
                    suffix = ("_" + glass if name == WITCH else "") + ("" if lit else "_off")
                elif not lit or glass != glass_types[0]:
                    continue
                write(ASSETS / f"models/block/{name}_{i}{suffix}.json", model(elements))
            for i in range(len(parts)):
                suffix = ("_" + glass if name == WITCH else "") + ("" if lit else "_off") if i == 5 else ""
                key = f"awake={str(lit).lower()},colour={glass}" if name == WITCH else f"lit={str(lit).lower()}"
                for rot, facing in enumerate(("north","east","south","west")):
                    variants[f"{key},facing={facing},part={i}"] = {"model":f"jugcraft:block/{name}_{i}{suffix}", "y":rot*90}
    write(ASSETS / f"blockstates/{name}.json", {"variants":variants})
    loot = {"type":"minecraft:block","pools":[{"rolls":1,"condition":{"type":"minecraft:all_of","terms":[
        {"type":"minecraft:survives_explosion"},{"type":"minecraft:match_block","blocks":"jugcraft:"+name,"state":{"part":"0"}}]},
        "entries":[{"type":"minecraft:item","name":"jugcraft:"+item_name}]}],"random_sequence":"jugcraft:blocks/"+name}
    write(DATA / f"loot_table/blocks/{name}.json", loot)
    if name != WITCH:
        rid = "jugcraft:" + name
        write(ASSETS / f"items/{name}.json", {"model":{"type":"minecraft:model","model":"jugcraft:item/"+name}})
        key = {"I":"minecraft:iron_ingot", "C":"minecraft:copper_ingot", "L":"minecraft:lantern",
               "G":"minecraft:glass_pane" if name == GAS else "minecraft:white_stained_glass"}
        write(DATA / f"recipe/{name}.json", {"type":"minecraft:crafting_shaped", "category":"building",
              "fabric:load_conditions":[{"condition":"jugcraft:feature_enabled","feature":"agriculture"}],
              "pattern":["GCL"," I ","CIC"],"key":key,"result":{"id":rid,"count":1}})
        write(DATA / f"advancement/recipes/building/{name}.json", {"parent":"minecraft:recipes/root",
              "criteria":{"has_lantern":{"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":"minecraft:lantern"}]}}},
              "rewards":{"recipes":[rid]}})


if __name__ == "__main__":
    make_atlas()
    for lamp in (GAS, OPAL, WITCH):
        generate(lamp)
