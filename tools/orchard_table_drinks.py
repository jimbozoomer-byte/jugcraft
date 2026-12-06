"""Tabletop orchard flasks and the separate, bottled Cavern Hot Chocolate.

The citrus drawings and palettes are orchard_textures.juice and decor13_textures.bottle.
The chocolate flask follows the owner's Edited-2026-10-18-Part2/jims caves/
textures/item/hot_chocolate_bottle.png. All model coordinates are sixteenths of a block.
"""
from functools import partial

from PIL import Image, ImageDraw

from tabletop_drinks import disc, finish_drink, part


DRINKS = ("orange_juice", "lemonade", "cavern_hot_chocolate_bottle")
ROWS = {"foot": 8, "glass": 9, "stopper": 10, "rind": 11}
GREEN_GLASS = ("#597562", "#6a8a76", "#92a996", "#c6d7bf")
CORK = ("#90704b", "#ac8a5d", "#c8a26a", "#ddbd86")
ROSE_GLASS = ("#a76852", "#b27f6e", "#ccafa5", "#e1c7bd")
RUSSET = ("#973716", "#a94725", "#d46d49", "#e09670")

# Body, glass, stopper and peel. The two orchard drinks share the
# green bottle glass pictured in their handheld art. Cocoa has pink-tinted glass.
PALETTES = {
    "orange_juice": (("#c87617", "#e4881d", "#f0921e", "#ffc46a"),
                     GREEN_GLASS, CORK, ("#b4520a", "#e8821a", "#fca43a", "#ffd08a")),
    "lemonade": (("#cab761", "#e4d582", "#f4e48a", "#fffad0"),
                 GREEN_GLASS, CORK, ("#c09a0e", "#ecca1c", "#fbe44a", "#fff8b0")),
    "cavern_hot_chocolate_bottle": (("#432418", "#5d2e1b", "#70351a", "#a05829"),
                                    ROSE_GLASS, RUSSET, RUSSET),
}
piece = partial(part, swatches=ROWS)
band = partial(disc, make_part=piece, cx=8)

# (radius, corner inset, bottom, top, material). The wide orange belly, taller
# lemonade shoulders and high empty neck of the chocolate flask read in profile.
# Keep the shoulder steps wide enough for drop_buried's face samples to see them.
PROFILES = {
    "orange_juice": ((2.05, .62, 0, .5, "foot"), (2.63, .80, .5, 1.05, "vessel"),
                     (3, .90, 1.05, 3.86, "vessel"), (2.59, .77, 3.86, 4.7, "vessel"),
                     (2.18, .66, 4.7, 5.36, "vessel"), (1.62, .51, 5.36, 5.91, "vessel"),
                     (1.10, .35, 5.91, 7.8, "glass"), (1.40, .43, 7.8, 8.23, "glass"),
                     (1.08, .32, 8.23, 8.81, "stopper")),
    "lemonade": ((1.89, .51, 0, .5, "foot"), (2.38, .66, .5, 1.13, "vessel"),
                 (2.76, .78, 1.13, 3.70, "vessel"), (2.38, .68, 3.70, 4.77, "vessel"),
                 (2.04, .65, 4.77, 5.52, "vessel"), (1.65, .51, 5.52, 6.14, "vessel"),
                 (1.03, .30, 6.14, 8.02, "glass"), (1.30, .47, 8.02, 8.44, "glass"),
                 (1.05, .30, 8.44, 9, "stopper")),
    "cavern_hot_chocolate_bottle": ((1.91, .61, 0, .52, "foot"),
                                    (2.39, .75, .52, 1.13, "vessel"),
                                    (2.76, .80, 1.13, 3.70, "vessel"),
                                    (2.39, .71, 3.70, 4.48, "vessel"),
                                    (2.04, .60, 4.48, 5.12, "glass"),
                                    (1.72, .48, 5.12, 5.68, "glass"),
                                    (1.06, .31, 5.68, 7.87, "glass"),
                                    (1.45, .41, 7.87, 8.48, "glass"),
                                    (1.15, .32, 8.48, 9.12, "stopper")),
}


def paint(name):
    drink, glass, cork, peel = PALETTES[name]
    side = Image.new("RGB", (16, 16), drink[1])
    top = Image.new("RGB", (16, 16), drink[2])
    wall = ImageDraw.Draw(side)
    surface = ImageDraw.Draw(top)
    # One broad window reflection along the front, darker where the glass turns.
    for x, tone in enumerate((0, 1, 1, 2, 2, 2, 2, 1, 0, 0, 1, 2, 2, 1, 1, 0)):
        wall.line((x, 0, x, 7), fill=drink[tone])
    if name == "orange_juice":
        wall.line([(4, 3), (4, 4), (5, 5)], fill=drink[3])
        wall.point((6, 5), fill=drink[3])
        wall.point((7, 3), fill=drink[1])
        surface.line([(5, 8), (6, 7), (8, 6)], fill=drink[3])
    elif name == "lemonade":
        wall.line([(4, 2), (4, 4), (5, 5)], fill=drink[3])
        wall.point((6, 2), fill=glass[3])
        surface.line([(6, 8), (6, 7), (7, 6)], fill=drink[3])
    else:
        # Curving dark folds and a warm glint show through the rose flask.
        wall.line([(4, 3), (4, 4), (5, 5)], fill=drink[3])
        wall.line([(7, 2), (7, 3), (6, 4), (6, 5)], fill=drink[0])
        wall.line([(3, 2), (3, 3)], fill=glass[2])
        surface.arc((5, 5, 10, 9), 190, 300, fill=drink[3])

    for material, shades in (("foot", glass), ("glass", glass), ("stopper", cork), ("rind", peel)):
        for column, shade in enumerate(shades):
            wall.point((column, ROWS[material]), fill=shade)

    # Top-right patch is the stopper top, mapped continuously around its footprint.
    surface.rectangle((11, 0, 15, 4), fill=cork[2])
    surface.line([(11, 2), (12, 1), (14, 1)], fill=cork[3])
    surface.line([(15, 3), (14, 3)], fill=cork[1])
    if name != "cavern_hot_chocolate_bottle":
        # A sliced citrus face occupies the unused right half of the side atlas.
        # O is peel, p is pith, x is cut flesh and h is a juicy highlight.
        pattern = ("OOppOO", "OpxhxO", "pxxpxp", "phpxxp", "OpxhxO", "OOppOO")
        colors = {"O": peel[1], "p": peel[3], "x": peel[2], "h": drink[3]}
        for y, row in enumerate(pattern, 9):
            for x, token in enumerate(row, 8):
                wall.point((x, y), fill=colors[token])
    return top, side


def citrus_slice(name):
    # Vertical cut face toward the drinker. The rind meets the thick lip to the
    # right of the cork. The lemon is a half wheel with its straight cut below.
    if name == "orange_juice":
        left, bottom, width, height = 8.67, 6.20, 2.82, 2.78
        strips = ((.25, .75, 0, .19), (0, 1, .19, .78), (.23, .77, .78, 1))
    else:
        left, bottom, width, height = 8.65, 6.80, 2.85, 2.05
        strips = ((0, 1, 0, .52), (.1, .9, .52, .80), (.25, .75, .80, 1))
    parts = []
    for u, U, v, V in strips:
        element = piece((left + width * u, bottom + height * v, 8.60),
                        (left + width * U, bottom + height * V, 9.34), "rind")
        element["faces"]["south"]["uv"] = [8 + 6 * u, 15 - 6 * V, 8 + 6 * U, 15 - 6 * v]
        element["faces"]["north"]["uv"] = [14 - 6 * U, 15 - 6 * V, 14 - 6 * u, 15 - 6 * v]
        parts.append(element)
    return parts


def model(name, particle):
    elements = []
    for radius, corner, y, Y, material in PROFILES[name]:
        layer = band(radius, corner, y, Y, material)
        if material == "stopper":
            for element in layer:
                x, _, z = element["from"]
                X, _, Z = element["to"]
                element["faces"]["up"].update(texture="#top", uv=[x + 5.5, z - 5.5, X + 5.5, Z - 5.5])
        elements.extend(layer)
    if name != "cavern_hot_chocolate_bottle":
        elements.extend(citrus_slice(name))
    return finish_drink(name, particle, elements, trim=True)


def draw_all(save):
    for name in DRINKS:
        for face, image in zip(("top", "side"), paint(name)):
            save(image, "block", f"tabletop/{name}_{face}")
