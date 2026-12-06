"""Individual baked cookies on the owner's glazed feast plate; see docs/FOOD_MODELS.md."""
from collections import defaultdict
from copy import deepcopy
import json
from pathlib import Path

from asset_png import save_rgba
from menu_meal_models import FACES, P, band, drop_buried, plate
from menu_meal_textures import cells, grid_image
from model_writer import auto_uv, finish_closed, finish_elements, write as write_model

ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/jugcraft"
EMPTY = "assorted_cookie_plate"
FULL = "chocolate_chip_cookie_plate"
SLOTS = ((5.65, 5.65, 0), (10.6, 7.1, 90), (6.8, 10.8, 180))
FLOOR = 1.5
FLAVORS = ("chocolate_chip", "honey", "sweet_berry", "bat_wing", "gingerbread", "maple", "holiday", "mana")

# NW highlight, midtone, browned edge, cut edge, underside. The sources are the owner's
# honey_cookie, sweet_berry_cookie, bat_wing_cookie and gingerbread_cookie item sprites,
# menagerie/{ecology/item/maple_cookie,pocket/item/holiday_cookie}, and newest/jugtania/item/mana_cookie.
# Honey and sweet berry share their baked base tones with Minecraft's chocolate chip cookie.
MATERIAL = {
    "dough": ("fbad66", "e89850", "d9833e", "b97335", "8b4b2b"),
    "chip": ("75462b", "572f1a", "4b2817", "4b2817", "452a13"),
    "honey": ("fbdc8a", "e8c464", "c59333", "966a12", "5d2c14"),
    "nectar": ("fbdc8a", "e9b115", "c59333", "c59333", "966a12"),
    "berry": ("df467e", "a50700", "820b05", "820b05", "691f21"),
    "cocoa": ("795137", "5e3a22", "4b2e1b", "3e2414", "2a1406"),
    "amber": ("fbdc8a", "f89030", "d9833e", "b97335", "8b4b2b"),
    "spice": ("be8547", "a8682e", "8a5020", "76451d", "2a1406"),
    "icing": ("fffef8", "ebe5d7", "e0d8c6", "bab09e", "966a71"),
    "maple": ("bc3f00", "9e2c00", "882502", "721e02", "5d2c14"),
    "syrup": ("ce6228", "bc3f00", "9e2c00", "882502", "721e02"),
    "red": ("ff4642", "ff0000", "d70000", "aa0000", "820b05"),
    "green": ("59cf5e", "0eb429", "01931b", "017414", "03520f"),
    "mana": ("50c7ec", "37aee3", "34a8d6", "2d8cb6", "103544"),
    "magic": ("eb509d", "da0081", "9c005a", "8f0054", "701044"),
}
DISH_TEXTURES = {"plate": "jugcraft:block/meal_glazed_plate_top", "plate_side": "jugcraft:block/meal_glazed_side"}
DISPLAY = {
    "gui": {"rotation": [37, 28, 0], "translation": [0, 3, 0], "scale": [1, 1, 1]},
    "ground": {"translation": [0, 3, 0], "scale": [.55, .55, .55]},
    "firstperson_righthand": {"rotation": [5, 25, 0], "translation": [0, 4, 0], "scale": [.55, .55, .55]},
    "firstperson_lefthand": {"rotation": [5, 25, 0], "translation": [0, 4, 0], "scale": [.55, .55, .55]},
}


def piece(x0, z0, x1, z1, bottom, top, material, accent=False):
    """A cookie part in model pixels with its origin at the middle of the cookie."""
    return P((round(x0 + 8, 3), bottom, round(z0 + 8, 3)),
             (round(x1 + 8, 3), top, round(z1 + 8, 3)), material, accent=accent)


def round_cookie(material):
    # A baked, slightly wider base, a soft arched crown, and a flat place to rest the chips.
    return [
        piece(-2.28, -1.16, 2.28, 1.12, 0, .66, material),
        piece(-1.63, -1.7, 1.67, 1.7, 0, .66, material),
        piece(-1.12, -2.06, 1.19, 2.04, 0, .66, material),
        piece(-1.94, -.94, 1.94, .95, .66, 1.03, material),
        piece(-1.38, -1.53, 1.46, 1.5, .66, 1.03, material),
        piece(-.82, -1.78, .93, 1.76, .66, 1.03, material),
    ]


def sprinkles(toppings):
    return [piece(x, z, x + width, z + depth, 1.03, height, material, True)
            for x, z, width, depth, height, material in toppings]


def shape(flavor):
    if flavor == "bat_wing":
        # Scalloped cocoa wings rise toward the tips on either side of the little eared body.
        parts = [piece(-.49, -.6, .49, 1.24, 0, .91, "cocoa"),
                 piece(-.41, -.91, -.12, -.46, 0, .76, "cocoa"),
                 piece(.12, -.91, .41, -.46, 0, .76, "cocoa")]
        for sign in (-1, 1):
            for x0, z0, x1, z1, height in ((.49, -.12, 1.08, .75, .7), (1.08, -.48, 1.68, .97, .75),
                                           (1.68, -.89, 2.07, .4, .62), (2.07, -1.28, 2.35, -.1, .54)):
                xa, xb = sorted((x0 * sign, x1 * sign))
                parts.append(piece(xa, z0, xb, z1, 0, height, "cocoa"))
            eye = -.34 if sign < 0 else .13
            parts.append(piece(eye, -.42, eye + .21, -.14, .91, 1.02, "amber", True))
        return parts
    if flavor == "gingerbread":
        # A cutout person with an inset neck, round head, spread arms, two boots and piped sugar.
        parts = [piece(-.69, -1.84, .69, -.88, 0, .85, "spice"),
                 piece(-.43, -2.08, .43, -.68, 0, .85, "spice"),
                 piece(-.47, -.69, .47, -.41, 0, .71, "spice"),
                 piece(-1.02, -.42, 1.02, .88, 0, .91, "spice"),
                 piece(-.82, .88, .82, 1.33, 0, .76, "spice")]
        for sign in (-1, 1):
            for x0, z0, x1, z1, height in ((1.02, -.59, 1.69, .15, .72), (1.69, -.88, 1.97, -.04, .69),
                                           (.14, 1.33, .9, 2.01, .73), (.32, 1.8, 1.1, 2.12, .73)):
                xa, xb = sorted((x0 * sign, x1 * sign))
                parts.append(piece(xa, z0, xb, z1, 0, height, "spice"))
            eye = -.43 if sign < 0 else .14
            parts.append(piece(eye, -1.62, eye + .29, -1.32, .85, 1.01, "icing", True))
        for z in (-.22, .45):
            parts.append(piece(-.2, z, .2, z + .34, .91, 1.12, "icing", True))
        return parts
    if flavor == "honey":
        # Pressed buttery lozenges leave dark channels for the honey glaze.
        return round_cookie("honey") + sprinkles([
            (-1.34, -.6, .76, .79, 1.15, "nectar"), (-.35, -1.35, .80, .85, 1.22, "nectar"),
            (.62, -.58, .78, .82, 1.15, "nectar"), (-.38, .31, .84, .92, 1.22, "nectar")])
    if flavor == "maple":
        # The original is a round reddish biscuit. A small pressed maple leaf identifies the flavor in the round.
        return round_cookie("maple") + sprinkles([
            (-.32, -1.45, .63, 1.8, 1.17, "syrup"), (-1.29, -.77, .72, .87, 1.17, "syrup"),
            (.52, -.85, .76, .96, 1.17, "syrup"), (-.94, -.02, 1.89, .56, 1.17, "syrup"),
            (-.11, .54, .29, .77, 1.13, "syrup")])
    if flavor == "sweet_berry":
        return round_cookie("dough") + sprinkles([
            (-1.54, -.69, 1.01, .85, 1.31, "berry"), (.12, -1.23, .85, .74, 1.2, "berry"),
            (.33, .37, 1.01, .83, 1.32, "berry"), (-.95, .53, .63, .65, 1.18, "berry")])
    if flavor == "holiday":
        return round_cookie("dough") + sprinkles([
            (-1.36, -.55, .71, .78, 1.29, "red"), (.37, -1.17, .79, .8, 1.25, "green"),
            (.8, .29, .69, .76, 1.26, "red"), (-.78, .58, .79, .75, 1.22, "green"),
            (-.22, -.28, .56, .56, 1.17, "red")])
    # Blue crumb and pink inclusions on the Biscuit of Totality; warm baked dough and
    # staggered cocoa morsels on the vanilla cookie. Chips have individually risen heights.
    dough, topping = {"mana": ("mana", "magic"), "chocolate_chip": ("dough", "chip")}[flavor]
    return round_cookie(dough) + sprinkles([
        (-1.5, -.69, .81, .91, 1.38, topping), (.2, -1.31, .92, .73, 1.29, topping),
        (.57, .28, .94, .93, 1.35, topping), (-.91, .55, .73, .64, 1.2, topping)])


def materials(pieces):
    return tuple(dict.fromkeys(p["mat"] for p in pieces))


def sprites(pieces):
    mats = materials(pieces)
    base = MATERIAL[mats[0]][1]
    top = [[base] * 16 for _ in range(16)]
    side = [[base] * 16 for _ in range(16)]
    layers = defaultdict(set)
    for part in pieces:
        if not part["accent"]:
            layers[(part["hi"][1], part["mat"])].update(cells(part))
    for (_, mat), area in sorted(layers.items()):
        light, mid, dark, _, _ = MATERIAL[mat]
        for x, z in area:
            nw = ((x - 1, z) not in area) + ((x, z - 1) not in area)
            se = ((x + 1, z) not in area) + ((x, z + 1) not in area)
            top[z][x] = light if nw > se else dark if se > nw else mid
    for row, mat in enumerate(mats):
        light, mid, dark, crust, under = MATERIAL[mat]
        # Each garnish has an inset swatch, preserving its own icing or chocolate color at subpixel sizes.
        top[0][row * 3:row * 3 + 3] = [light, mid, mid]
        top[1][row * 3:row * 3 + 3] = [mid, mid, dark]
        side[row * 2] = [crust] * 16
        side[row * 2 + 1] = [under] * 16
    palette = {color: color for shades in MATERIAL.values() for color in shades}
    return grid_image(palette, top), grid_image(palette, side)


def cookie_model(flavor):
    pieces = shape(flavor)
    mats = materials(pieces)
    elements = []
    for part in pieces:
        lo, hi = part["lo"], part["hi"]
        row = mats.index(part["mat"])
        faces = {face: band("#crust", row * 2, lo, hi, face) for face in FACES}
        uv = [row * 3, 0, row * 3 + 3, 2] if part["accent"] else [lo[0], lo[2], hi[0], hi[2]]
        faces["up"] = {"texture": "#food", "uv": uv}
        # Every crossing piece samples the same dark baked underside. Keeping that UV
        # identical keeps all parts of the base exactly flush with the plate floor.
        under = row * 2 + 1.5
        faces["down"] = {"texture": "#crust", "uv": [8.5, under, 8.5, under]}
        elements.append({"from": list(lo), "to": list(hi), "faces": faces})
    prefix = "jugcraft:block/cookie_plate/" + flavor
    return finished(elements, {"particle": prefix + "_side", "food": prefix + "_top", "crust": prefix + "_side"})


def finished(elements, textures, display=None):
    finish_closed(elements)
    drop_buried(elements)
    finish_elements(elements)
    result = {"parent": "minecraft:block/block", "textures": textures, "elements": elements}
    if display:
        result["display"] = display
    return result


def seated(element, cx, cz, degrees):
    """Seat a centered model in the same north-facing pose as the in-world renderer."""
    result = deepcopy(element)
    turns = degrees // 90
    def coordinates(point):
        x, y, z = point
        x, z = x - 8, z - 8
        for _ in range(turns):
            x, z = z, -x  # positive right-handed rotation about +Y
        return [round(cx + x, 4), round(y + FLOOR, 4), round(cz + z, 4)]
    corners = list(zip(coordinates(element["from"]), coordinates(element["to"])))
    result["from"], result["to"] = [min(p) for p in corners], [max(p) for p in corners]
    cycle = ("north", "west", "south", "east")
    faces = {}
    for face, data in result["faces"].items():
        if face in cycle:
            face = cycle[(cycle.index(face) + turns) % 4]
        elif turns:
            rotation = (data.get("rotation", 0) + (-degrees if face == "up" else degrees)) % 360
            if rotation:
                data["rotation"] = rotation
            else:
                data.pop("rotation", None)
        faces[face] = data
    result["faces"] = faces
    return result


def tea_saucer():
    saucer = plate()
    for element in saucer:
        for corner in ("from", "to"):
            x, y, z = element[corner]
            # Keep the glazed pattern and seating height. Lower the lip to show the crust.
            element[corner] = [round(8 + (x - 8) * 2 / 3, 4), min(y, FLOOR + .5),
                               round(8 + (z - 8) * 2 / 3, 4)]
    return saucer


def single_cookie(flavor, particle):
    """Use the assorted plate's cookie at full size on an eight-pixel tea saucer."""
    saucer = tea_saucer()
    cookie = cookie_model(flavor)
    saucer.extend(seated(piece, 8, 8, 0) for piece in cookie["elements"])
    return finished(saucer, {**DISH_TEXTURES, **cookie["textures"], "particle": particle, "dish": particle})


def beside_milk(dish, glass):
    """NORTH, seen from the entrance side. Move the dish forward/left and the glass back/right."""
    pieces = []
    for model, dx, dz in ((dish, 2, -2), (glass, -5.25, 5.25)):
        for part in deepcopy(model["elements"]):
            for side, face in part["faces"].items():
                if "uv" not in face:
                    face["uv"] = auto_uv(side, part["from"], part["to"])
            points = [part["from"], part["to"]]
            if "rotation" in part:
                points.append(part["rotation"]["origin"])
            for p in points:
                p[0] = round(p[0] + dx, 5)
                p[2] = round(p[2] + dz, 5)
            pieces.append(part)
    return {"parent": "minecraft:block/block", "textures": {**glass["textures"], **dish["textures"]}, "elements": pieces}


def models(write, assets):
    def item(name, model):
        write(assets / f"items/{name}.json", {"model": {"type": "minecraft:model", "model": "jugcraft:block/" + model}})
    ceramic = {**DISH_TEXTURES, "particle": DISH_TEXTURES["plate"]}
    dish = finished(plate(), ceramic, DISPLAY)
    write(assets / f"models/block/{EMPTY}.json", dish)
    item(EMPTY, EMPTY)
    glass = json.loads((assets / "models/block/santa_milk_glass.json").read_bytes())
    paired = EMPTY + "_with_milk"
    write(assets / f"models/block/{paired}.json", beside_milk(dish, glass))
    variants = {}
    for facing, angle in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        for milk in (False, True):
            key = f"facing={facing},with_milk={str(milk).lower()}"
            variants[key] = {"model": "jugcraft:block/" + (paired if milk else EMPTY), **({"y": angle} if angle else {})}
    write(assets / f"blockstates/{EMPTY}.json", {"variants": variants})
    for flavor in FLAVORS:
        model = cookie_model(flavor)
        name = "cookie_plate/" + flavor
        write(assets / f"models/block/{name}.json", model)
        item("plated_cookie/" + flavor, name)
        if flavor == "chocolate_chip":
            full = plate() + [seated(e, *slot) for slot in SLOTS for e in model["elements"]]
            write(assets / f"models/block/{FULL}.json", finished(full, {**ceramic, **model["textures"]}, DISPLAY))
            item(FULL, FULL)


def draw_all(save):
    for flavor in FLAVORS:
        top, side = sprites(shape(flavor))
        save(top, "block/cookie_plate", flavor + "_top")
        save(side, "block/cookie_plate", flavor + "_side")


if __name__ == "__main__":
    models(write_model, ASSETS)
    draw_all(lambda img, group, name: save_rgba(img, ASSETS / "textures" / group / (name + ".png")))
