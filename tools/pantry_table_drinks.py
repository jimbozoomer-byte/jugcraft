"""Corn cream, melon juice and dairy milk at table scale.

Glass, contents and garnish follow the owner's creamy_corn_drink.png,
melon_juice.png and milk_bottle.png in Blocks/farming and food textures.
Corn cream and melon juice use the same handled, flared-lip service glass.
Milk comes in the smaller-necked, red-stoppered dairy flask in its drawing.
"""
from functools import partial

from PIL import Image, ImageDraw

from tabletop_drinks import BLUE_GLASS, disc, finish_drink, part, ring


CORN = ("#dbab45", "#f2c258", "#fbe388", "#ffe4ab")
MELON = ("#7a180e", "#ac180d", "#e24334", "#fa5e39")
MILK = ("#acccd5", "#cedfe1", "#e4ebeb", "#f2f5ef")
HUSK = ("#4c7721", "#6a8e31", "#83ac32", "#9cc932")
LEAF = ("#43651f", "#5c872d", "#6aa02f", "#84b646")
STEM = ("#503919", "#6d4b21", "#865b20", "#ab8544")
STOPPER = ("#973716", "#a94725", "#d46d49", "#e29675")
KERNEL = ("#d2a347", "#edbc50", "#fce060", "#ffe4ab")
ROWS = {"foot": 8, "glass": 9, "rim": 10, "grip": 11,
        "leaf": 12, "fruit": 13, "stem": 14, "stopper": 15}
CONTENTS = {"creamy_corn_drink": CORN, "melon_juice": MELON, "milk_bottle": MILK}
DRINKS = tuple(CONTENTS)

piece = partial(part, swatches=ROWS)
band = partial(disc, make_part=piece)
lip = partial(ring, make_part=piece)


def paint(name):
    liquid = CONTENTS[name]
    top = Image.new("RGB", (16, 16), liquid[2])
    surface = ImageDraw.Draw(top)
    side = Image.new("RGB", (16, 16), liquid[1])
    wall = ImageDraw.Draw(side)
    # The wall mapping is one texel per model pixel. The lighter stripe bends
    # around the belly and the darker row at the foot thickens the glass.
    for x, tone in enumerate((0, 1, 1, 2, 2, 2, 1, 1, 0, 0, 1, 2, 2, 1, 1, 0)):
        wall.line((x, 0, x, 7), fill=liquid[tone])
    if name == "creamy_corn_drink":
        surface.line([(5, 8), (6, 7), (8, 7), (8, 8), (7, 9)], fill="#fdf4d5")
        surface.line([(6, 10), (8, 10), (9, 9)], fill=CORN[1])
        wall.line((3, 3, 3, 4), fill=CORN[3])
        wall.line([(5, 4), (6, 5), (7, 5)], fill=CORN[1])
        wall.point((4, 2), fill="#fdf4d5")
    elif name == "melon_juice":
        surface.line([(5, 8), (5, 7), (7, 6)], fill=MELON[3])
        surface.line([(7, 9), (9, 9), (9, 8)], fill=MELON[1])
        wall.line((3, 2, 3, 4), fill=MELON[3])
        wall.line([(6, 4), (7, 4), (8, 5)], fill=MELON[0])
        wall.point((3, 2), fill=BLUE_GLASS[2])
    else:
        # Keep the milk's body warm white against the colder glass heel;
        # cream shows up at the shoulders, while the empty neck is glass.
        wall.rectangle((1, 1, 7, 5), fill=MILK[2])
        wall.line([(3, 2), (3, 4), (4, 4)], fill=MILK[3])
        wall.line([(5, 6), (7, 6), (8, 5)], fill=MILK[1])
        surface.line([(6, 8), (6, 7), (7, 6), (8, 6)], fill=MILK[3])
        surface.line([(9, 10), (10, 9)], fill=MILK[1])

    shades = {"foot": BLUE_GLASS, "glass": BLUE_GLASS, "rim": BLUE_GLASS,
              "grip": BLUE_GLASS, "leaf": HUSK if name == "creamy_corn_drink" else LEAF,
              "fruit": KERNEL if name == "creamy_corn_drink" else MELON,
              "stem": STEM, "stopper": STOPPER}
    for material, row in ROWS.items():
        for x, tone in enumerate(shades[material]):
            wall.point((x, row), fill=tone)
    return top, side


def draw_all(save):
    for name in DRINKS:
        for face, image in zip(("top", "side"), paint(name)):
            save(image, "block", f"tabletop/{name}_{face}")


def serving_glass():
    # Both drawings flare at the belly, narrow at the shoulder and end in a rolled lip.
    parts = band(2.08, .65, 0, .47, "foot")
    parts += band(2.55, .79, .47, 1.1, "vessel")
    parts += band(3, .9, 1.1, 3.64, "vessel")
    parts += band(2.56, .78, 3.64, 5.2, "vessel")
    parts += lip(2.83, .78, .47, 5.2, 5.72, "rim")
    # A bent loop joins both the narrow shoulder and the fuller lower wall.
    parts += [piece((9.56, 4.09, 7.55), (11.49, 4.76, 8.45), "grip"),
              piece((11.49, 2.48, 7.55), (12, 4.48, 8.45), "grip"),
              piece((10.76, 2.09, 7.55), (11.49, 2.87, 8.45), "grip"),
              piece((10, 1.84, 7.55), (10.76, 2.47, 8.45), "grip")]
    return parts


def corn_cream():
    parts = serving_glass()
    # Green husk folded over the back of the pale drink. Texture supplies
    # the swirl of cream; the kernels sit low enough to leave it visible.
    parts += [piece((7.98, 5.2, 6.37), (8.65, 6.21, 6.98), "leaf"),
              piece((8.2, 6.21, 6.31), (9.19, 6.97, 7.09), "leaf"),
              piece((8.74, 6.97, 6.44), (9.54, 7.53, 6.98), "leaf"),
              piece((6.03, 5.2, 8.24), (7.05, 5.68, 9.02), "fruit", -22.5),
              piece((7.15, 5.2, 7.84), (7.94, 5.52, 8.49), "fruit", 22.5)]
    return parts


def melon_juice():
    parts = serving_glass()
    # A red fruit rests half in the drink, its crooked stalk and leaf forming
    # the tall, asymmetric detail in the melon juice illustration.
    parts += [piece((5.78, 5.2, 6.28), (7.36, 5.99, 7.62), "fruit"),
              piece((6.06, 5.99, 6.5), (7.08, 6.32, 7.42), "fruit"),
              piece((6.33, 6.32, 6.81), (6.87, 7.31, 7.33), "stem"),
              piece((5.83, 7.31, 6.83), (6.65, 7.94, 7.3), "stem"),
              piece((5.33, 7.94, 6.84), (6.14, 8.5, 7.25), "stem"),
              piece((8.05, 5.2, 6.48), (8.77, 6.15, 7.06), "leaf"),
              piece((8.35, 6.15, 6.36), (9.42, 6.89, 7.15), "leaf")]
    return parts


def milk_bottle():
    # The dairyman's flask has a broad milk-filled body and an exposed neck
    # of cool glass. A clay-red stopper fits inside the thick blue collar.
    bands = ((2.12, .64, 0, .47, "foot"), (2.62, .8, .47, 1.08, "vessel"),
             (3, .97, 1.08, 3.65, "vessel"), (2.56, .82, 3.65, 4.56, "vessel"),
             (2.14, .72, 4.56, 5.36, "vessel"), (1.54, .45, 5.36, 5.98, "glass"),
             (.96, .29, 5.98, 7.74, "glass"), (1.4, .43, 7.74, 8.44, "rim"),
             (1.04, .34, 8.44, 8.96, "stopper"), (1.27, .4, 8.96, 9.5, "stopper"))
    return [p for radius, corner, y, Y, material in bands
            for p in band(radius, corner, y, Y, material, cx=8)]


_SCULPTS = {"creamy_corn_drink": corn_cream, "melon_juice": melon_juice,
            "milk_bottle": milk_bottle}


def model(name, particle):
    return finish_drink(name, particle, _SCULPTS[name](), trim=True)
