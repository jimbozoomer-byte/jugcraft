"""Hand-built tabletop drinks. All positions use block-model pixels (16 per metre).

Source drawings: hot_cocoa.png and marshmallow.png in the owner's farming and
food textures, and the Jimta crop importer's itemMugEmpty, itemMugCoffee_0..2
and ic2.itemMugBooze.beer.Beer. The two sprites per drink are drawn specifically
for these surfaces. The held item keeps the original inventory drawing.
"""
from PIL import Image, ImageDraw

from menu_meal_models import drop_buried
from model_writer import element, finish_closed, finish_elements


MUGS = ("jimta_coffee_mug", "jimta_dark_coffee_mug", "jimta_iced_coffee_mug",
        "jimta_beer_mug", "jimta_empty_mug")
DRINKS = ("hot_cocoa", *MUGS)
# Darkest edge, shaded wall, local colour and highlight, from the source mug glazing.
PEWTER = ("#4e4e54", "#77787b", "#a8a8a9", "#d3d2ce")
BLUE_GLASS = ("#476c9c", "#6e98c3", "#a5c7e4", "#d8e7ec")
# Shadow, liquid, reflected tone, surface highlight.
LIQUID = {
    "hot_cocoa": ("#552c25", "#85503b", "#ad7355", "#cf9070"),
    "jimta_coffee_mug": ("#39271f", "#63402b", "#885835", "#b08052"),
    "jimta_dark_coffee_mug": ("#201a1b", "#382722", "#50352a", "#74523e"),
    "jimta_iced_coffee_mug": ("#442e23", "#754b30", "#9c6947", "#c49a70"),
    "jimta_beer_mug": ("#a76b24", "#d2973a", "#e7bb62", "#efdaa3"),
}
# A 4-pixel material swatch per row in the lower half of each side texture.
SWATCH = {"foot": 8, "rim": 9, "grip": 10, "lining": 11, "marshmallow": 12,
          "ice": 13, "foam": 14}
TRIM = {"marshmallow": ("#b79683", "#d4b59e", "#e5d0b8", "#f2e5d0"),
        "ice": ("#7d969f", "#a3b5bb", "#c4d4d8", "#e7edef"),
        "foam": ("#cbb98f", "#dccca8", "#e9ddbf", "#f4e8cb")}


def paint(name):
    cocoa = name == "hot_cocoa"
    metal = BLUE_GLASS if cocoa else PEWTER
    fluid = LIQUID.get(name, PEWTER)
    side = Image.new("RGB", (16, 16), metal[2])
    pen = ImageDraw.Draw(side)
    # Vertical reflection in the pressed glass or spun metal, drawn around each face.
    wall = fluid if cocoa else metal
    for x, tone in enumerate((1, 1, 2, 3, 2, 1, 0, 1, 1, 2, 3, 2, 1, 0, 1, 2)):
        pen.line((x, 0, x, 7), fill=wall[tone])
    if cocoa:
        # The cocoa shows through the filled part of the glass. Leave the body
        # opaque to match the sprite and draw the glass reflection on the outer face.
        pen.line((3, 1, 3, 3), fill=BLUE_GLASS[2])
        pen.point((4, 1), fill=BLUE_GLASS[3])
    for material, row in SWATCH.items():
        if material in TRIM:
            shades = TRIM[material]
        elif material == "lining":
            shades = (metal[0], metal[0], metal[1], metal[2])
        else:
            shades = metal
        for x in range(16):
            pen.point((x, row), fill=shades[min(3, x)])

    top = Image.new("RGB", (16, 16), fluid[1])
    pen = ImageDraw.Draw(top)
    # World X/Z coordinates within the stepped mouth. A crescent follows the edge
    # of the mug; there is no repeating noise pattern on a flat drink.
    pen.line([(5, 8), (5, 7), (6, 6), (8, 6)], fill=fluid[2])
    pen.line([(8, 9), (7, 10), (6, 10)], fill=fluid[0])
    if name == "jimta_coffee_mug":
        pen.line([(6, 7), (7, 7), (8, 8)], fill=fluid[3])
        pen.point((7, 9), fill=fluid[2])
    elif name == "jimta_dark_coffee_mug":
        pen.point((5, 8), fill=fluid[3])
    elif cocoa:
        pen.line([(5, 8), (6, 9), (7, 9)], fill=fluid[2])
    return top, side


def draw_all(save):
    for name in DRINKS:
        top, side = paint(name)
        save(top, "block", "tabletop/" + name + "_top")
        save(side, "block", "tabletop/" + name + "_side")


def part(low, high, material, turn=0, *, swatches=SWATCH):
    x, y, z = low
    X, Y, Z = high
    rotation = ("y", turn, [(x + X) / 2, y, (z + Z) / 2]) if turn else None
    box = element(low, high, "side", rotation=rotation)
    for face, entry in box["faces"].items():
        if material == "vessel" and face == "up":
            entry.update(texture="#top", uv=[x, z, X, Z])
        elif material == "vessel" and face not in ("up", "down"):
            a, b = (x, X) if face in ("north", "south") else (z - 1, Z - 1)
            # Paint each wall from a shared side elevation, one texel per model pixel.
            entry["uv"] = [a - 2, 7 - Y, b - 2, 7 - y]
        else:
            row = swatches["foot" if material == "vessel" else material]
            tone = {"up": 3, "north": 2, "west": 2, "south": 2, "east": 1, "down": 0}[face]
            if material in ("foot", "grip") and face == "up":
                tone = 2
            entry["uv"] = [tone + .12, row + .12, tone + .88, row + .88]
    return box


def disc(radius, corner, y, Y, material, *, cx=7, make_part=part):
    """A stepped octagonal footprint with one distinct piece per strip."""
    x, X, z, Z = cx - radius, cx + radius, 8 - radius, 8 + radius
    return [make_part((x + corner, y, z), (X - corner, Y, z + corner), material),
            make_part((x, y, z + corner), (X, Y, Z - corner), material),
            make_part((x + corner, y, Z - corner), (X - corner, Y, Z), material)]


def ring(radius, corner, thickness, y, Y, material, *, cx=7, make_part=part):
    """The eight runs of the stepped mouth; the central well is genuinely open."""
    x, X, z, Z = cx - radius, cx + radius, 8 - radius, 8 + radius
    # The long sidewalls run to the step, then four corner posts close the inner
    # corners. All adjoining ends meet at their sides.
    out = []
    for za, zb in ((z, z + thickness), (Z - thickness, Z)):
        out.append(make_part((x + corner, y, za), (X - corner, Y, zb), material))
    for xa, xb in ((x, x + thickness), (X - thickness, X)):
        out.append(make_part((xa, y, z + corner), (xb, Y, Z - corner), material))
    for xa, xb in ((x + thickness, x + corner + thickness),
                   (X - corner - thickness, X - thickness)):
        for za, zb in ((z + corner, z + corner + thickness), (Z - corner - thickness, Z - corner)):
            out.append(make_part((xa, y, za), (xb, Y, zb), material))
    # Short returns run into the lip at both ends.
    for xa, xb in ((x + corner, x + corner + thickness),
                   (X - corner - thickness, X - corner)):
        for za, zb in ((z + thickness, z + corner), (Z - corner, Z - thickness)):
            out.append(make_part((xa, y, za), (xb, Y, zb), material))
    return out


def model(name, particle):
    """The handle points along +X. The empty mug is lined down to its floor."""
    if name not in DRINKS:
        raise ValueError(name)
    pieces = disc(2.5, .75, 0, .55, "foot")
    height = 5.0
    if name == "jimta_empty_mug":
        pieces.extend(disc(2.84, .75, .55, .9, "lining"))
        pieces.extend(ring(2.84, .75, .52, .9, height, "vessel"))
    else:
        pieces.extend(disc(2.84, .75, .55, height, "vessel"))
    # Each raised lip has a narrow inside wall above the surface of the drink.
    pieces.extend(ring(3, .75, .55, height, 5.65, "rim"))
    for x, X, y, Y in [(9.84, 11.2, 3.9, 4.85), (11.2, 11.55, 3.65, 4.65),
                       (11.55, 12, 1.8, 4.35), (11.2, 11.55, 1.45, 2.4),
                       (9.84, 11.2, 1.3, 2.17)]:
        pieces.append(part((x, y, 7.5), (X, Y, 8.5), "grip"))
    if name == "hot_cocoa":
        # Two marshmallows at different angles and heights break the surface.
        pieces.extend([part((5.65, height, 7.0), (7.25, 6.5, 8.4), "marshmallow", 22.5),
                       part((7.45, height, 8.15), (8.8, 6.02, 9.45), "marshmallow", -22.5)])
    elif name == "jimta_iced_coffee_mug":
        pieces.extend([part((5.65, height, 7.1), (7.15, 5.9, 8.55), "ice", 22.5),
                       part((7.3, height, 8.0), (8.7, 5.64, 9.35), "ice", -22.5)])
    elif name == "jimta_beer_mug":
        pieces.extend([part((5.8, height, 6.5), (8.3, 5.7, 8.75), "foam"),
                       part((6.3, 5.7, 7.0), (7.8, 6.1, 8.25), "foam"),
                       part((7.4, height, 8.75), (8.6, 5.6, 9.75), "foam")])
    return finish_drink(name, particle, pieces)


def finish_drink(name, particle, pieces, *, trim=False):
    finish_closed(pieces)
    # Opt in after checking that the shoulder steps survive the burial grid.
    if trim:
        drop_buried(pieces)
        finish_elements(pieces)
    texture = "jugcraft:block/tabletop/" + name
    return {"parent": "minecraft:block/block",
            "textures": {"particle": particle, "top": texture + "_top", "side": texture + "_side"},
            "elements": pieces}
