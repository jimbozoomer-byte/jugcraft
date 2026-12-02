"""Santa's table tumbler. Milk and glass colours come from the owner's milk_bottle.png drawing
in art/owner-library/originals/Blocks/farming and food textures. The filled part and the
eight walls are separate, so the headspace shows the table beyond the glass."""
from math import sqrt
from pathlib import Path

from PIL import Image, ImageDraw

from asset_png import save_rgba
from model_writer import element, finish_elements, write

NAME = "santa_milk_glass"
ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/jugcraft"
TEX = "jugcraft:block/" + NAME
CENTER = 8.0
OUTER = 2.75
WALL = 0.24
HEIGHT = 7.0
BASE = .65
FILL = 5.6
OCT_CORNER = sqrt(2) - 1

# The original milk uses four near-whites. Reserve its pure white for a wet edge.
MILK = "#ebeae4"
LIGHT = "#dce6e2"
SHADOW = "#acccd5"
SKY = (179, 207, 236)
EDGE = (93, 143, 194)
GLEAM = (212, 229, 247)
WHITE = (255, 255, 255)


def draw_all(save):
    top = Image.new("RGB", (16, 16), MILK)
    d = ImageDraw.Draw(top)
    # Top faces sample the drawing by position. A curved wet highlight and a
    # cool meniscus at the far edge give the milk a smooth surface.
    d.line((6, 6, 8, 6), fill="#ffffff")
    d.point((6, 7), fill="#ffffff")
    d.line((7, 10, 9, 10), fill=LIGHT)
    d.point((10, 9), fill=LIGHT)
    save(top, "block", NAME + "_top")

    side = Image.new("RGB", (16, 16), MILK)
    d = ImageDraw.Draw(side)
    d.rectangle((0, 10, 15, 10), fill=LIGHT)
    d.rectangle((0, 14, 15, 15), fill=LIGHT)
    d.line((0, 15, 15, 15), fill=SHADOW)
    save(side, "block", NAME + "_side")

    # Two atlas regions on one 16x16 sprite. Side faces read a two-texel
    # facet and the upper polished rim, foot and undersides use separate rows.
    glass = Image.new("RGBA", (16, 16), (*SKY, 23))
    d = ImageDraw.Draw(glass)
    d.line((0, 0, 15, 0), fill=(*GLEAM, 166))
    d.line((0, 6, 15, 6), fill=(*EDGE, 81))
    d.line((3, 1, 3, 3), fill=(*WHITE, 134))
    d.point((4, 1), fill=(*WHITE, 94))
    d.line((9, 2, 9, 4), fill=(*GLEAM, 63))
    d.line((0, 8, 15, 8), fill=(*GLEAM, 201))
    d.line((5, 8, 10, 8), fill=(*WHITE, 220))
    d.rectangle((0, 10, 15, 11), fill=(*SKY, 125))
    d.line((0, 11, 15, 11), fill=(*EDGE, 148))
    d.rectangle((0, 13, 15, 15), fill=(*GLEAM, 121))
    save(glass, "block", NAME + "_crystal")


def fill_bands(radius, y0, y1, shell=False):
    """Five abutting bands bevel the silhouette of the solid foot or liquid.
    Cull the coincident internal faces, retaining the exposed shoulders."""
    half_flat = radius * OCT_CORNER
    mid = (radius + half_flat) / 2
    cuts = [-radius, -mid, -half_flat, half_flat, mid, radius]
    widths = [half_flat, mid, radius, mid, half_flat]
    pieces = []
    for i, width in enumerate(widths):
        x0, x1 = CENTER - width, CENTER + width
        z0, z1 = CENTER + cuts[i], CENTER + cuts[i + 1]
        textures = "crystal" if shell else {"*": "side", "up": "top", "down": "side"}
        part = element((x0, y0, z0), (x1, y1, z1), textures)
        faces = part["faces"]
        # The wider band's exposed shoulders are part of that band's face. The
        # opposing narrow face is entirely inside the union.
        if i > 0 and width <= widths[i - 1]:
            del faces["north"]
        if i + 1 < len(widths) and width <= widths[i + 1]:
            del faces["south"]
        if shell:
            for face, f in faces.items():
                if face in ("up", "down"):
                    f["uv"] = [x0, 13, x1, 13 + z1-z0]
                else:
                    start, end = (x0, x1) if face in ("north", "south") else (z0, z1)
                    f["uv"] = [start, 10.4, end, 10.4 + y1-y0]
        pieces.append(part)
    return pieces


def panels():
    """Four cardinal faces plus their 45-degree neighbours form the hollow rim.
    Walls continue down to the foot, visible beneath the milk from below."""
    half_flat = OUTER * OCT_CORNER
    out = []
    for diagonal in (False, True):
        for side in ("north", "south", "west", "east"):
            if side == "north":
                x, X, z, Z = -half_flat, half_flat, -OUTER, -OUTER+WALL
            elif side == "south":
                x, X, z, Z = -half_flat, half_flat, OUTER-WALL, OUTER
            elif side == "west":
                x, X, z, Z = -OUTER, -OUTER+WALL, -half_flat, half_flat
            else:
                x, X, z, Z = OUTER-WALL, OUTER, -half_flat, half_flat
            # The clipped facets meet the long faces just inside the pressed
            # foot and rolled lip. The tiny relief avoids overlapping glass caps.
            inset = .12 if diagonal else 0
            lo, hi = (CENTER+x, inset, CENTER+z), (CENTER+X, HEIGHT-inset, CENTER+Z)
            turn = ("y", 45, [CENTER, 0, CENTER]) if diagonal else None
            part = element(lo, hi, "crystal", rotation=turn)
            start = {"north": 3, "south": 8, "west": 2, "east": 12}[side] + int(diagonal)
            for face, f in part["faces"].items():
                if face in ("up", "down"):
                    row = 8 if face == "up" else 13
                    f["uv"] = [start, row, start + X-x, row + Z-z]
                else:
                    width = X-x if face in ("north","south") else Z-z
                    f["uv"] = [start, 0, start+width, HEIGHT]
            out.append(part)
    return out


def models(write, assets):
    parts = fill_bands(OUTER - WALL, 0, BASE, shell=True)
    parts.extend(fill_bands(OUTER - WALL - .035, BASE, FILL))
    parts.extend(panels())
    finish_elements(parts)
    block = {"parent":"minecraft:block/block","textures":{
        "particle":"jugcraft:block/menu/milk_bottle","top":TEX+"_top","side":TEX+"_side",
        "crystal":{"sprite":TEX+"_crystal","force_translucent":True}},
        "elements":parts,
        "display":{"gui":{"rotation":[26,42,0],"translation":[0,5.1,0],"scale":[1.57,1.57,1.57]},
                   "fixed":{"translation":[0,3.6,0],"scale":[1.25,1.25,1.25]}}}
    ref = "jugcraft:block/" + NAME
    write(assets / f"models/block/{NAME}.json", block)
    write(assets / f"blockstates/{NAME}.json", {"variants":{"":{"model":ref}}})
    write(assets / f"items/{NAME}.json", {"model":{"type":"minecraft:model","model":ref}})


if __name__ == "__main__":
    draw_all(lambda image, group, name: save_rgba(image, ASSETS/f"textures/{group}/{name}.png"))
    models(write, ASSETS)
