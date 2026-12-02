"""Generate the gingerbread storefront with the owner's Candy Cavity materials and new sugar-glass artwork."""
import json
from gingerbread_joins import connected_facades
from pathlib import Path
from PIL import Image, ImageDraw
from model_writer import FACING_Y, element, finish_elements

ROOT = Path(__file__).resolve().parents[1]
ART = ROOT / "src/main/resources/assets/jugcraft"
DATA = ROOT / "src/main/resources/data/jugcraft"
TEXTURE = "jugcraft:block/gingerbread_storefront/"
CAVITY = "jugcraft:menagerie/cavern/block/"
MODEL = "jugcraft:block/"
BISCUIT = CAVITY + "gingerbread_block"
FROSTING = CAVITY + "vanilla_frosting"
CHOCOLATE = CAVITY + "block_of_polished_chocolate"
CONDITION = [{"condition": "jugcraft:feature_enabled", "feature": "agriculture"}]

# Each recipe is taught by its first ingredient.
DESIGNS = {
    "embossed_biscuit_panel": ("Embossed Biscuit Panel", ["CCC", "PPP"],
                               {"C": "jugcraft:gingerbread_cookie", "P": "minecraft:oak_slab"}, 6),
    "piped_icing_corner": ("Piped Icing Corner", [" S", "SC", " S"],
                            {"S": "minecraft:sugar", "C": "jugcraft:gingerbread_cookie"}, 4),
    "boiled_sweet_window": ("Boiled-Sweet Window", ["CSC", "BGB", "CSC"],
                             {"G": "minecraft:glass_pane", "C": "jugcraft:gingerbread_cookie",
                              "B": "minecraft:sweet_berries", "S": "minecraft:sugar"}, 4),
    "chocolate_roof_tiles": ("Chocolate Roof Tiles", ["CC", "BB"],
                              {"C": "minecraft:cocoa_beans", "B": "minecraft:brick"}, 4),
    "chocolate_roof_stairs": ("Chocolate Roof Stairs", ["T  ", "TT ", "TTT"],
                               {"T": "jugcraft:chocolate_roof_tiles"}, 4),
    "chocolate_roof_slab": ("Chocolate Roof Slab", ["TTT"], {"T": "jugcraft:chocolate_roof_tiles"}, 6),
    "peppermint_door_handle": ("Peppermint Door Handle", ["RS", " B"],
                                {"B": "minecraft:stone_button", "R": "minecraft:red_dye", "S": "minecraft:sugar"}, 2),
}


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, separators=(",", ":")) + "\n", encoding="utf-8")


def paint(name, image):
    path = ART / f"textures/block/gingerbread_storefront/{name}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path)


def icing_stamp():
    # Caramelised edges, docking holes and a piped eight-point snowflake on a pressed biscuit.
    tile = Image.new("RGB", (32, 32), "#bc743d")
    d = ImageDraw.Draw(tile)
    d.rectangle((0, 0, 31, 31), outline="#704129", width=2)
    d.rectangle((2, 2, 29, 29), outline="#df9d58")
    d.rectangle((4, 4, 27, 27), outline="#9e5931")
    for x in range(6, 27, 4):
        for y in (3, 28):
            d.point((x, y), fill="#f2b776")
        for y in (6, 25):
            d.point((x, y), fill="#82482c")
            d.point((y, x), fill="#82482c")
    for x, y in [(8, 16), (12, 8), (20, 25), (24, 20), (6, 10), (26, 13), (11, 23)]:
        d.line((x, y, x+1, y), fill="#cc8545")
    lines = [[(16,7),(16,25)], [(7,16),(25,16)], [(10,10),(22,22)], [(10,22),(22,10)],
             [(13,9),(16,12),(19,9)], [(13,23),(16,20),(19,23)],
             [(9,13),(12,16),(9,19)], [(23,13),(20,16),(23,19)]]
    for path in lines:
        d.line([(x,y+1) for x,y in path], fill="#81462e", width=2)
    for path in lines:
        d.line(path, fill="#fff0c7")
    d.polygon([(16,13),(19,16),(16,19),(13,16)], fill="#bc423e")
    d.point((15,15), fill="#ffbda0")
    paint("biscuit_stamp", tile)
    return tile


def sugar_glass():
    # Each sugar drop has a dark boiled rim, translucent body and a short facet highlight.
    tile = Image.new("RGBA", (32, 32), (248,204,151,43))
    d = ImageDraw.Draw(tile)
    for x, y, radius, shade, bright in [
        (16,16,7,(187,52,62,182),(246,119,103,153)),
        (4,4,4,(64,139,113,180),(128,206,153,135)), (28,28,4,(64,139,113,180),(128,206,153,135)),
        (28,4,4,(215,127,28,187),(255,217,88,159)), (4,28,4,(215,127,28,187),(255,217,88,159)),
        (16,1,4,(222,155,55,166),(255,222,133,144)), (16,30,4,(222,155,55,166),(255,222,133,144)),
        (1,16,4,(68,136,139,159),(157,230,202,142)), (30,16,4,(68,136,139,159),(157,230,202,142))
    ]:
        d.polygon([(x,y-radius),(x+radius,y),(x,y+radius),(x-radius,y)], fill=shade)
        d.polygon([(x,y-radius+1),(x+radius-2,y),(x,y+radius-1),(x-radius+2,y)], fill=bright)
        d.line([(x-radius+2,y),(x-1,y-radius+3)], fill=(255,249,208,222))
    for x,y in [(8,11),(20,7),(20,24),(8,23),(23,18),(12,4)]:
        d.line((x,y,x+2,y-2), fill=(255,251,232,126))
    paint("sugar_lights", tile)


def roof_texture():
    tile = Image.new("RGB", (32, 32), "#573023")
    d = ImageDraw.Draw(tile)
    # Overlapping scales break at alternating joints so adjacent tiles repeat across a roof.
    # Four 8px courses and a half-tile stagger tile exactly on whole- and half-block roof faces.
    # Draw the left overhang too so the scalloped lips straddle the boundary between roof blocks.
    for row in range(-1, 5):
        y = row * 8 - 3
        for col in range(-1, 3):
            x = col * 16 + 4 + 8 * (row % 2)
            d.polygon([(x,y),(x+15,y),(x+15,y+5),(x+13,y+7),(x+2,y+7),(x,y+5)],
                      fill="#75422c" if (col + row) % 2 else "#814933")
            d.line([(x+1,y+1),(x+13,y+1)], fill="#a66a49")
            d.line([(x+2,y+2),(x+2,y+4)], fill="#b27953")
            d.line([(x+1,y+5),(x+3,y+6),(x+12,y+6),(x+14,y+4)], fill="#49291e")
            d.line([(x+5,y+3),(x+11,y+3)], fill="#895037")
    paint("roof_scales", tile)


def custom_model(name, boxes, textures, joins=0):
    elements = [element(*box) for box in boxes]
    finish_elements(elements)
    # The general-purpose writer offsets coincident end caps. Shared border pieces instead
    # terminate flush at the cell boundary and have no internal end cap.
    for bit, face, end, axis, boundary in ((1, "west", "from", 0, 0), (2, "east", "to", 0, 16),
                                          (4, "up", "to", 1, 16), (8, "down", "from", 1, 0)):
        if joins & bit:
            for box, part in zip(boxes, elements):
                if box[0 if end == "from" else 1][axis] == boundary:
                    part[end][axis] = boundary
                    part["faces"].pop(face, None)
    write(ART / f"models/block/{name}.json",
          {"parent":"minecraft:block/block", "textures":textures, "elements":elements})


def facing_state(name):
    write(ART / f"blockstates/{name}.json", {"variants":{
        f"facing={side}": {"model": MODEL+name, **({"y":angle} if angle else {})}
        for side,angle in FACING_Y.items()}})


def furnishings():
    panel = "embossed_biscuit_panel"
    custom_model(panel, [((0,0,14.35),(16,16,16),{"*":"biscuit","north":"stamp!"}),
                         ((2,.8,14.0),(14,1.45,14.4),"icing"),
                         ((2,14.55,14.0),(14,15.2,14.4),"icing")],
                 {"particle":BISCUIT, "biscuit":BISCUIT, "icing":FROSTING, "stamp":TEXTURE+"biscuit_stamp"})
    facing_state(panel)

    corner = "piped_icing_corner"
    boxes = [((.65,0,.65),(3.35,16,3.35),"icing")]
    # Four overlapping flutes with raised beads loop continuously when a second trim is stacked.
    for x, z in [(0,1.2), (2.55,1.2), (1.2,0), (1.2,2.55)]:
        boxes.append(((x,0,z),(x+1.45,16,z+1.45),"icing"))
    for height in (1.0, 5.0, 9.0, 13.0):
        boxes.extend([((.24,height,.24),(3.76,height+.8,3.76),"icing"),
                      ((.45,height+.8,.45),(3.55,height+1.45,3.55),"icing")])
    custom_model(corner, boxes, {"particle":FROSTING,"icing":FROSTING})
    facing_state(corner)

    window = "boiled_sweet_window"
    boxes = [((0,0,6),(16,1.4,10),"biscuit"), ((0,14.6,6),(16,16,10),"biscuit"),
             ((0,1.4,6.3),(1.4,14.6,9.7),"biscuit"), ((14.6,1.4,6.3),(16,14.6,9.7),"biscuit"),
             ((1.4,1.4,7.85),(14.6,14.6,8.15),{"north":"sugar!","south":"sugar!"})]
    for z in (6.65,9.05):
        for x in (1.1,14.45):
            boxes.append(((x,1.15,z),(x+.45,14.85,z+.3),"icing"))
        for y in (1.1,14.45):
            boxes.append(((1.55,y,z),(14.45,y+.45,z+.3),"icing"))
    custom_model(window, boxes, {"particle":BISCUIT,"biscuit":BISCUIT,"icing":FROSTING,
                                 "sugar":{"sprite":TEXTURE+"sugar_lights","force_translucent":True}})
    facing_state(window)


def roofs():
    tiles, slab, stairs = "chocolate_roof_tiles", "chocolate_roof_slab", "chocolate_roof_stairs"
    material = {"side":TEXTURE+"roof_scales", "top":TEXTURE+"roof_scales", "bottom":CHOCOLATE}
    for name, template in [(tiles,"cube_bottom_top"),(slab,"slab"),(slab+"_top","slab_top"),
                           (stairs,"stairs"),(stairs+"_inner","inner_stairs"),(stairs+"_outer","outer_stairs")]:
        write(ART / f"models/block/{name}.json", {"parent":"minecraft:block/"+template,"textures":material})
    write(ART / f"blockstates/{tiles}.json", {"variants":{"":{"model":MODEL+tiles}}})
    write(ART / f"blockstates/{slab}.json", {"variants":{
        "type=bottom":{"model":MODEL+slab},"type=top":{"model":MODEL+slab+"_top"},"type=double":{"model":MODEL+tiles}}})
    # Match the template orientations of the existing native Scrapwater stairs, including upside-down joins.
    source = (ART / "blockstates/salt_worn_hull_stairs.json").read_text(encoding="utf-8")
    write(ART / f"blockstates/{stairs}.json", json.loads(source.replace("salt_worn_hull_stairs",stairs)))


def handles():
    name = "peppermint_door_handle"
    textures = {"particle":CHOCOLATE,"base":CHOCOLATE,"rim":CAVITY+"small_peppermint_side",
                "mint":CAVITY+"small_peppermint_front"}
    for pressed, height in [(False,2),(True,1)]:
        key = name + ("_pressed" if pressed else "")
        custom_model(key, [((5,0,6),(11,.5,10),"base"), ((6,.45,6.18),(10,height,9.82),
                          {"*":"rim","up":"mint!"})], textures)
    variants = {}
    for face, x in [("floor",0),("wall",90),("ceiling",180)]:
        for side, angle in FACING_Y.items():
            y = (angle + (180 if face == "ceiling" else 0)) % 360
            for powered in (False,True):
                variants[f"face={face},facing={side},powered={str(powered).lower()}"] = {
                    "model":MODEL+name+("_pressed" if powered else ""), **({"x":x} if x else {}), **({"y":y} if y else {})}
    write(ART / f"blockstates/{name}.json", {"variants":variants})


def item_and_recipe(name, pattern, keys, count):
    write(ART / f"items/{name}.json", {"model":{"type":"minecraft:model","model":MODEL+name}})
    write(DATA / f"recipe/{name}.json", {"type":"minecraft:crafting_shaped","category":"building",
          "fabric:load_conditions":CONDITION, "pattern":pattern, "key":keys, "result":{"id":"jugcraft:"+name,"count":count}})
    write(DATA / f"advancement/recipes/building/{name}.json", {"parent":"minecraft:recipes/root",
          "fabric:load_conditions":CONDITION, "criteria":{"material":{"trigger":"minecraft:inventory_changed",
          "conditions":{"items":[{"items":next(iter(keys.values()))}]}}},"rewards":{"recipes":["jugcraft:"+name]}})
    entry = {"type":"minecraft:item","name":"jugcraft:"+name}
    pool = {"rolls":1, "condition":{"type":"minecraft:survives_explosion"}, "entries":[entry]}
    if name == "chocolate_roof_slab":
        del pool["condition"]
        entry["modifier"] = [{"type":"minecraft:set_count","count":2,"condition":{
            "type":"minecraft:match_block","blocks":"jugcraft:"+name,"state":{"type":"double"}}},
            {"type":"minecraft:explosion_decay"}]
    write(DATA / f"loot_table/blocks/{name}.json", {"type":"minecraft:block","pools":[pool],
          "random_sequence":"jugcraft:blocks/"+name})


def generate():
    stamp = icing_stamp()
    sugar_glass()
    roof_texture()
    furnishings()
    connected_facades(paint, custom_model, BISCUIT, FROSTING, TEXTURE, stamp)
    roofs()
    handles()
    for name, (_, pattern, keys, count) in DESIGNS.items():
        item_and_recipe(name, pattern, keys, count)


if __name__ == "__main__":
    generate()

