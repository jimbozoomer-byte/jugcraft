"""Tabletop café drinks. Source images are the apple_cider.png menu drawing,
decor13_textures.latte(), herb_textures.mint_tea_item(), and the owner's
inventorypets/textures/item/mug_egg_nog.png in the Pocket Menagerie collection.
Each vessel is sculpted at table scale and has its own two opaque 16px textures.
"""
from functools import partial

from PIL import Image, ImageDraw

from model_writer import finish_closed
from tabletop_drinks import disc, part, ring


DRINKS = ("mulled_cider", "pumpkin_spice_latte", "mint_tea", "pocket_egg_nog")
SERVINGS = DRINKS[1:]
# Side texture rows 0..7 are the glass wall viewed from the side. Lower rows
# contain a short ramp for each lip, foot or garnish, darkest to lightest.
ROWS = {"foot": 8, "rim": 9, "grip": 10, "glass": 11, "garnish": 12,
        "flesh": 13, "cream": 14, "spice": 15}
BLUE = ("#5d8fc2", "#84add8", "#b3cfec", "#d4e5f7")
AMBER = ("#9c4414", "#b86633", "#c68a47", "#e0af79")
PEEL = ("#791c12", "#a50700", "#c4371d", "#e36b40")
APPLE = ("#ca9857", "#e3b673", "#edd49a", "#f4e2b5")
SAGE = ("#647a69", "#6a8a76", "#93a794", "#b7c9ad")
PUMPKIN = ("#a76838", "#c8864a", "#daa363", "#e0ad79")
MILK = ("#d3b698", "#e3ccb0", "#eee2cd", "#f6efe2")
COCOA = ("#70412b", "#8a4a1a", "#a1663c", "#bf8350")
SEA_GLASS = ("#6a8a8a", "#90adad", "#a8c8c8", "#e0f0f0")
MINT = ("#6a8a2a", "#8aaa3a", "#aac85a", "#c2d77f")
LEAF = ("#386b3f", "#4e8756", "#75aa63", "#8dc58c")
CORK = ("#6c5135", "#8a6a40", "#aa8655", "#c49f70")
GLAZE = ("#b7b7b7", "#c9c9c9", "#d8d8d8", "#ebebeb")
CUSTARD = ("#d6cc90", "#e6dea5", "#f5f4bd", "#faf9dc")
MATERIALS = {
    "mulled_cider": (BLUE, AMBER, PEEL, APPLE, AMBER, COCOA),
    "pumpkin_spice_latte": (SAGE, PUMPKIN, COCOA, PUMPKIN, MILK, COCOA),
    "mint_tea": (SEA_GLASS, MINT, LEAF, MINT, SEA_GLASS, CORK),
    "pocket_egg_nog": (GLAZE, CUSTARD, GLAZE, CUSTARD, CUSTARD, CUSTARD),
}

piece = partial(part, swatches=ROWS)
band = partial(disc, make_part=piece)
lip = partial(ring, make_part=piece)


def paint(name):
    glass, liquid, garnish, flesh, cream, spice = MATERIALS[name]
    ceramic = name == "pocket_egg_nog"
    wall = glass if ceramic else liquid
    side = Image.new("RGB", (16, 16), wall[1])
    pen = ImageDraw.Draw(side)
    # One continuous highlight and a shaded return describe a glazed surface.
    if ceramic:
        pen.rectangle((0, 0, 15, 7), fill=glass[3])
        pen.rectangle((0, 5, 15, 7), fill=glass[2])
        pen.line((2, 2, 2, 4), fill="#f0f0ed")
    else:
        for x, tone in enumerate((0, 1, 2, 2, 2, 1, 1, 1, 0, 0, 1, 2, 2, 1, 1, 0)):
            pen.line((x, 0, x, 7), fill=wall[tone])
        if name == "mulled_cider":
            pen.line((3, 3, 3, 5), fill=glass[2])
            pen.point((4, 3), fill=glass[3])
            pen.point((6, 6), fill=liquid[0])
        elif name == "pumpkin_spice_latte":
            pen.line((4, 3, 4, 4), fill=liquid[3])
            pen.point((7, 4), fill=liquid[1])
        elif name == "mint_tea":
            # Leaf silhouette and central vein visible through the tea bottle.
            pen.polygon([(3, 4), (5, 3), (6, 3), (5, 5), (4, 5)], fill=garnish[1])
            pen.line((3, 5, 5, 3), fill=garnish[2])
            pen.point((2, 2), fill=glass[2])

    materials = (glass, glass, glass, glass, garnish, flesh, cream, spice)
    for key, shades in zip(ROWS, materials):
        row = ROWS[key]
        for x in range(16):
            pen.point((x, row), fill=shades[min(x, 3)])

    top = Image.new("RGB", (16, 16), liquid[1])
    brush = ImageDraw.Draw(top)
    if name == "mulled_cider":
        brush.line([(5, 8), (5, 7), (6, 6), (8, 6)], fill=liquid[2])
        brush.line([(6, 8), (7, 8)], fill=liquid[3])
        brush.line([(8, 10), (9, 9)], fill=liquid[0])
        brush.point((6, 9), fill=spice[0])
    elif name == "pumpkin_spice_latte":
        brush.line([(5, 8), (6, 7), (7, 7), (8, 6)], fill=liquid[3])
        brush.line([(9, 9), (8, 10)], fill=liquid[0])
    elif name == "mint_tea":
        brush.line([(6, 8), (7, 7), (8, 7)], fill=liquid[3])
        brush.point((9, 9), fill=liquid[0])
    else:
        # Custard folded through whipped milk. Small bubbles collect at the rim.
        brush.line([(5, 8), (6, 7), (8, 7), (8, 8), (7, 9), (6, 9)], fill=liquid[3])
        brush.line([(8, 9), (9, 8)], fill=liquid[0])
        brush.point((5, 6), fill=liquid[2])
    return top, side


def draw_all(save):
    for name in DRINKS:
        for face, image in zip(("top", "side"), paint(name)):
            save(image, "block", f"tabletop/{name}_{face}")


def mulled_cider():
    # A narrow foot and belly taper back into the glass rim, as in apple_cider.
    parts = band(1.95, .65, 0, .45, "foot")
    parts += band(2.45, .8, .45, 1.05, "vessel")
    parts += band(2.9, .85, 1.05, 3.2, "vessel")
    parts += band(2.63, .78, 3.2, 4.65, "vessel")
    parts += lip(3, .78, .48, 4.65, 5.2, "rim")
    for x, X, y, Y in ((9.63, 11.25, 3.9, 4.56), (11.25, 12, 2.2, 4.2),
                       (10.55, 11.25, 1.75, 2.55), (9.9, 10.55, 1.55, 2.17)):
        parts.append(piece((x, y, 7.55), (X, Y, 8.45), "grip"))
    # A red-skinned apple sliver, highest at the back, sits in the spiced cider.
    parts += [piece((7.55, 4.65, 6.55), (8.85, 6.78, 7.32), "flesh"),
              piece((8.85, 4.65, 6.55), (9.22, 6.78, 7.32), "garnish"),
              piece((8.16, 6.78, 6.55), (9.22, 7.21, 7.32), "garnish"),
              piece((8.5, 7.21, 6.68), (9.01, 7.5, 7.2), "garnish")]
    return parts


def pumpkin_spice_latte():
    # Round flask with low hips and sloped shoulders, matching the bottled latte.
    bands = ((1.83, .66, 0, .47, "foot"), (2.45, .81, .47, 1.1, "vessel"),
             (2.95, .92, 1.1, 3.25, "vessel"), (2.65, .84, 3.25, 4.16, "vessel"),
             (2.13, .7, 4.16, 4.95, "vessel"), (1.56, .57, 4.95, 5.58, "vessel"),
             (1.02, .36, 5.58, 6.62, "glass"), (1.38, .44, 6.62, 7.09, "rim"),
             (1.15, .4, 7.09, 7.48, "cream"), (.86, .32, 7.48, 7.73, "cream"))
    parts = [p for radius, corner, y, Y, material in bands
             for p in band(radius, corner, y, Y, material, cx=8)]
    parts.append(piece((7.47, 7.73, 7.6), (8.14, 7.95, 8.0), "spice", 22.5))
    return parts


def mint_tea():
    # A tall, flat-sided stoppered herbal flask; the leaf is drawn behind the glass.
    parts = band(2.22, .48, 0, .43, "foot", cx=8)
    parts += band(2.55, .55, .43, 4.15, "vessel", cx=8)
    parts += band(2.55, .55, 4.15, 4.66, "glass", cx=8)
    parts += band(2.2, .53, 4.66, 5.18, "glass", cx=8)
    parts += band(1.58, .4, 5.18, 5.66, "glass", cx=8)
    parts += band(.99, .27, 5.66, 8.19, "glass", cx=8)
    parts += band(1.25, .35, 8.19, 8.67, "rim", cx=8)
    parts += band(.92, .27, 8.67, 9.39, "spice", cx=8)
    return parts


def pocket_egg_nog():
    # Squared china pocket mug: real opening below a rectilinear rim and a
    # straight, squared loop handle echoing mug_egg_nog's profile.
    parts = [piece((4.48, 0, 5.73), (9.67, .45, 10.27), "foot"),
             piece((4.18, .45, 5.44), (9.97, 4.18, 10.56), "vessel")]
    for z, Z in ((5.36, 5.87), (10.13, 10.64)):
        parts.append(piece((4.1, 4.18, z), (10.05, 4.78, Z), "rim"))
    for x, X in ((4.1, 4.61), (9.54, 10.05)):
        parts.append(piece((x, 4.18, 5.87), (X, 4.78, 10.13), "rim"))
    parts += [piece((9.97, 3.0, 7.53), (11.95, 3.61, 8.47), "grip"),
              piece((11.35, 1.19, 7.53), (11.95, 3.0, 8.47), "grip"),
              piece((9.97, 1.19, 7.53), (11.35, 1.82, 8.47), "grip")]
    return parts


_SCULPTS = {"mulled_cider": mulled_cider, "pumpkin_spice_latte": pumpkin_spice_latte,
            "mint_tea": mint_tea, "pocket_egg_nog": pocket_egg_nog}


def model(name, particle):
    elements = _SCULPTS[name]()
    finish_closed(elements)
    prefix = "jugcraft:block/tabletop/" + name
    return {"parent": "minecraft:block/block",
            "textures": {"particle": particle, "top": prefix + "_top", "side": prefix + "_side"},
            "elements": elements}
