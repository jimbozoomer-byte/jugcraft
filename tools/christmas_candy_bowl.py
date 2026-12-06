"""Peppermint pinwheels and stock-dependent candy piles for the existing trick-or-treat bowl."""
from math import atan2, hypot, pi
from pathlib import Path

from PIL import Image, ImageDraw

from asset_png import save_rgba
from decor_data import ALL, HORIZONTAL, box, turned
from model_writer import write

ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/jugcraft"
PINWHEEL = "peppermint_pinwheel"
SUGAR = "christmas_bowl_sugar"
CANES = ("holidayworks_candy_cane", "pocket_candy_cane")
ASSORTED = ("cavern_jelly_bean", "cavern_caramel", "pocket_rock_candy", "supps_candy")

# Owner's jims caves/textures/block/candy_cane.png. Ivory is toned down for broad surfaces.
RED, LIGHT_RED, DARK = "#e9132c", "#ff3f56", "#a91832"
IVORY, LIGHT, SHADE = "#e9e2d4", "#fff8e4", "#cdb9a4"
# Cream caramel and berry/chocolate flavour colours from agriculture.CANDY.
BONBON = (("#c8883a", "#f3cc83", "#96562c"), ("#b0122e", "#e95667", "#792541"),
          ("#40745e", "#85af84", "#34574c"))


def draw_all(save):
    atlas = Image.new("RGB", (16, 16), IVORY)
    draw = ImageDraw.Draw(atlas)
    # A four-pixel sugar wheel maps across three stepped strips of one sweet.
    for y, row in enumerate(("rrcc", "crcr", "rcrc", "ccrr")):
        for x, letter in enumerate(row):
            draw.point((x, y), (LIGHT_RED if x + y < 3 else RED) if letter == "r" else IVORY)
    # Long diagonal pull marks on the bent cane. Each face samples at model-pixel scale.
    for y in range(9):
        for x in range(5, 15):
            tint = (x - y) % 4
            draw.point((x, y), (RED, LIGHT_RED, IVORY, SHADE)[tint])
    for x, colors in enumerate(BONBON):
        for row, color in enumerate(colors):
            draw.rectangle((4 * x, 11 + row, 4 * x + 3, 11 + row), fill=color)
    draw.line((12, 11, 15, 11), fill=LIGHT)
    draw.line((12, 12, 15, 12), fill=SHADE)
    draw.line((12, 13, 15, 13), fill=IVORY)
    save(atlas, "block", SUGAR)

    icon = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            radius = hypot(dx, dy)
            if radius > 7.15:
                continue
            band = ((atan2(dy, dx) + pi) / (2 * pi) * 6 + radius * .108) % 1
            red = band < .49
            if radius > 6.2:
                color = DARK if red else SHADE
            elif dx + dy < -2:
                color = LIGHT_RED if red else LIGHT
            else:
                color = RED if red else IVORY
            icon.putpixel((x, y), tuple(bytes.fromhex(color[1:])) + (255,))
    shine = ImageDraw.Draw(icon)
    shine.line((4, 4, 6, 3), fill=LIGHT)
    save(icon, "item", PINWHEEL)


def mint(x, y, z, tilt=0):
    """A solid little cut-sugar disc with clipped corners and a continuous pinwheel across the cut face."""
    pieces = []
    origin = [x, y + .55, z]
    for left, front, right, back in ((-1, -2, 1, -1), (-2, -1, 2, 1), (-1, 1, 1, 2)):
        uvs = {face: [5, 3, 5 + (right - left if face in ("north", "south") else back - front), 4]
               for face in ("north", "south", "east", "west")}
        for face in ("up", "down"):
            uvs[face] = [2 + left, 2 + front, 2 + right, 2 + back]
        parts = box((x + left, y, z + front), (x + right, y + 1.05, z + back), "#sugar", uvs=uvs,
                    rotation={"axis": "x", "angle": tilt, "origin": origin} if tilt else None)
        pieces.append(parts)
    return pieces


def cane(x, y, z, angle):
    """A hooked sugar cane standing on its stem, with a thick returned tip and staggered shoulders."""
    segments = ((0, 0, 1, 4.8), (.38, 4.8, 1.38, 5.45), (1.38, 4.8, 2.45, 5.6),
                (2.45, 4.15, 3.15, 5.08), (2.55, 3.48, 3.45, 4.15))
    pieces = []
    for left, base, right, top in segments:
        uvs = {}
        for face in ALL:
            width = right - left if face not in ("east", "west") else 1
            height = top - base if face not in ("up", "down") else 1
            uvs[face] = [6 + left, 7 - top, 6 + left + width, 7 - top + height]
        pieces.append(box((x + left, y + base, z), (x + right, y + top, z + 1), "#sugar", uvs=uvs,
                          rotation={"axis": "y", "angle": angle, "origin": [x, y, z]} if angle else None))
    return pieces


def bonbon(x, y, z, color, angle=0):
    """A wrapped sweet with a squat caramel centre and two pinched paper ends."""
    rot = {"angle": angle, "axis": "y", "origin": [x, y, z]} if angle else None
    pieces = []
    for lo, hi, u in (((-1.05, .1, -.8), (1.05, 1.5, .8), color * 4),
                      ((-1.75, .26, -.55), (-1.04, 1.16, .55), 12),
                      ((1.04, .24, -.55), (1.75, 1.18, .55), 12)):
        bottom = tuple(a + b for a, b in zip((x, y, z), lo))
        top = tuple(a + b for a, b in zip((x, y, z), hi))
        uvs = {face: [u, 12, u + (hi[0] - lo[0] if face not in ("west", "east") else hi[2] - lo[2]), 13]
               for face in ALL}
        for face, v in (("up", 11), ("down", 13), ("north", 11), ("west", 11)):
            uvs[face][1], uvs[face][3] = v, v + 1
        pieces.append(box(bottom, top, "#sugar", uvs=uvs, rotation=rot))
    return pieces


def flat_cane(x, floor, end):
    parts = cane(x, 0, 0, 0)
    for e in parts:
        lo, hi = e["from"], e["to"]
        e["from"] = [lo[0], floor + 1 - hi[2], end + lo[1]]
        e["to"] = [hi[0], floor + 1 - lo[2], end + hi[1]]
        old_faces = dict(e["faces"])
        for face, old in zip(("up", "down", "north", "south"), ("north", "south", "down", "up")):
            e["faces"][face] = old_faces[old]
    return parts


def single_sweet(name, particle):
    import cookie_plate_art as cups
    pieces = cups.tea_saucer()
    if name == PINWHEEL:
        pieces.extend(mint(8, cups.FLOOR, 8))
    else:
        assert name in CANES
        pieces.extend(flat_cane(6.28, cups.FLOOR, 5.2))
    return cups.finished(pieces, {**cups.DISH_TEXTURES, "sugar":"jugcraft:block/" + SUGAR,
                                  "particle":particle, "dish":particle})


def candy_pile(mask, fill):
    # Stage 1 sits on the bowl floor. Stages 2 and 3 build real layers beneath the visible pieces.
    parts = []
    layers = (0, 2, 4)[fill - 1]
    centers = ((6.32, 6.35), (9.64, 8), (6.45, 9.7))
    sweets = [kind for kind in (1, 4, 2) if mask & kind]
    for layer in range(layers):
        for index, (x, z) in enumerate(centers):
            kind = sweets[(index + layer) % len(sweets)]
            floor = 1 + layer * 1.1
            if kind == 1:
                parts.extend(mint(x, floor, z))
            elif kind == 4:
                parts.extend(bonbon(x, floor, z, (index + layer) % 3, (0, 22.5, -22.5)[index]))
            else:
                # Canes underneath lie on their side. Rotate all five pieces together around their shared pivot.
                parts.extend(flat_cane(x - 1.6, floor, 5.1 + index * .4))
    top = 1 + 1.1 * layers
    if mask & 2:
        parts.extend(cane(7.15 if mask == 2 else 7.7, top - (1.2 if layers else 0), 9.1, -22.5))
        if fill > 1:
            parts.extend(cane(5.0, top - 1.95, 7.75, 22.5))
    if mask & 1:
        parts.extend(mint(7.35 if mask == 1 else 6.35, top + .04, 7.1, 22.5 if layers else 0))
        if fill > 1 and not mask & 4:
            parts.extend(mint(9.6, top + .10, 9.4, -22.5))
    if mask & 4:
        parts.extend(bonbon(9.35 if mask != 4 else 7.7, top + .04, 6.1, 0, -22.5))
        if fill > 1:
            parts.extend(bonbon(9.4, top + .08, 8.05, 1, 22.5))
    return {"parent": "minecraft:block/block", "textures": {"particle": "jugcraft:block/" + SUGAR,
            "sugar": "jugcraft:block/" + SUGAR}, "elements": parts}


def models(write, assets):
    data = assets.parents[1] / "data/jugcraft"
    parts = []
    for facing in HORIZONTAL:
        for fill in range(4):
            condition = {"facing": facing, "fill": str(fill)}
            if fill:
                condition["sweets"] = "0"
            parts.append({"when": condition, "apply": turned(f"jugcraft:block/candy_bowl_{fill}", facing)})
        parts.append({"when": {"facing": facing, "fill": "1|2|3", "sweets": "1|2|3|4|5|6|7"},
                      "apply": turned("jugcraft:block/candy_bowl_0", facing)})
    for mask in range(1, 8):
        for fill in range(1, 4):
            path = f"christmas_candy_bowl/pile_{mask}_{fill}"
            write(assets / f"models/block/{path}.json", candy_pile(mask, fill))
            for facing in HORIZONTAL:
                parts.append({"when": {"facing": facing, "fill": str(fill), "sweets": str(mask)},
                              "apply": turned("jugcraft:block/" + path, facing)})
    write(assets / "blockstates/candy_bowl.json", {"multipart": parts})
    write(assets / f"models/item/{PINWHEEL}.json", {"parent": "minecraft:item/generated",
          "textures": {"layer0": "jugcraft:item/" + PINWHEEL}})
    write(assets / f"items/{PINWHEEL}.json", {"model": {"type": "minecraft:model", "model": "jugcraft:item/" + PINWHEEL}})
    for name, items in (("canes", CANES), ("assorted", ASSORTED)):
        write(data / f"tags/item/christmas_bowl/{name}.json",
              {"replace": False, "values": ["jugcraft:" + item for item in items]})
    write(data / "tags/item/christmas_bowl_candies.json", {"replace": False,
          "values": ["jugcraft:" + PINWHEEL, "#jugcraft:christmas_bowl/canes", "#jugcraft:christmas_bowl/assorted"]})
    ingredients = ["minecraft:sugar", "minecraft:sugar", "jugcraft:mint"]
    conditions = [{"condition": "jugcraft:feature_enabled", "feature": "agriculture"}]
    write(data / f"recipe/{PINWHEEL}.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
          "fabric:load_conditions": conditions,
          "ingredients": ingredients, "result": {"id": "jugcraft:" + PINWHEEL, "count": 4}})
    write(data / f"advancement/recipes/misc/{PINWHEEL}.json", {"parent": "minecraft:recipes/root",
          "fabric:load_conditions": conditions,
          "criteria": {"mint": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": "jugcraft:mint"}]}}},
          "rewards": {"recipes": ["jugcraft:" + PINWHEEL]}})


if __name__ == "__main__":
    models(write, ASSETS)
    draw_all(lambda image, group, name: save_rgba(image, ASSETS / f"textures/{group}/{name}.png"))
