"""Santa's three cookies, plated on the glazed dish from the owner's food modeling guide."""
from collections import defaultdict
from pathlib import Path

from asset_png import save_rgba
from menu_meal_models import FACES, P, band, drop_buried, plate
from menu_meal_textures import cells, grid_image
from model_writer import finish_closed, finish_elements, write as write_model

NAME = "santa_cookie_plate"
ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/jugcraft"

# The owner's honey_cookie and sweet_berry_cookie supply the baked edges, butter and jam.
# The chocolate is from hot_cocoa. The red and green sugar use the owner's holiday_cookie.
# The leaf highlight comes from cabbage_leaf.
# Icing uses the subdued cream of Jugcraft's glazed feast plate, borrowed from meal_glazed_side.
PALETTE = {
    "a": "b97335", "b": "d9833e", "c": "e89850", "d": "fbad66",
    "u": "966a12", "v": "c59333", "w": "e8c464", "x": "fbdc8a",
    "k": "452a13", "m": "663931", "n": "8f563b",
    "r": "820b05", "s": "a50700", "t": "df467e",
    "f": "017414", "g": "0eb429", "h": "7ab244",
    "i": "bab09e", "j": "e0d8c6", "l": "ebe5d7",
}

# North-west edge, middle, south-east edge, outer side and underside.
MATERIALS = {
    "biscuit": ("d", "c", "b", "b", "a"),
    "butter": ("x", "w", "v", "v", "u"),
    "chocolate": ("n", "m", "k", "m", "k"),
    "jam": ("t", "s", "r", "s", "r"),
    "pine": ("h", "g", "f", "g", "f"),
    "icing": ("l", "j", "i", "j", "i"),
}
ROW = {key: 2 * i for i, key in enumerate(MATERIALS)}


def cookies():
    # At the back, a thick dropped cookie with a convex center and hand-pressed chocolate chunks.
    chip = [
        P((3.25, 1.5, 4.3), (8.75, 2.58, 7.4), "biscuit"),
        P((4.1, 1.5, 3.45), (7.85, 2.58, 8.23), "biscuit"),
        P((4.0, 2.58, 4.38), (8.05, 3.12, 7.38), "biscuit"),
        P((4.55, 2.58, 3.95), (7.45, 3.12, 7.75), "biscuit"),
        P((4.25, 3.12, 4.72), (5.45, 3.7, 5.78), "chocolate"),
        P((6.25, 3.12, 4.18), (7.3, 3.48, 5.24), "chocolate"),
        P((6.0, 3.12, 6.28), (7.42, 3.58, 7.38), "chocolate"),
    ]
    # The cutout narrows toward the back of the plate. Its contrasting baked edge shows under the icing.
    tree = [
        P((10.25, 1.5, 3.55), (11.65, 2.5, 4.9), "butter"),
        P((9.68, 1.5, 4.9), (12.25, 2.5, 6.45), "butter"),
        P((9.25, 1.5, 6.45), (12.6, 2.5, 7.75), "butter"),
        P((8.92, 1.5, 7.75), (12.92, 2.5, 9.1), "butter"),
        P((10.25, 1.5, 9.1), (11.58, 2.5, 10.12), "butter"),
        P((10.46, 2.5, 3.95), (11.43, 2.89, 5.25), "pine"),
        P((9.94, 2.5, 5.25), (12.0, 2.89, 6.65), "pine"),
        P((9.55, 2.5, 6.65), (12.32, 2.89, 7.89), "pine"),
        P((9.2, 2.5, 7.89), (12.62, 2.89, 8.87), "pine"),
        P((10.12, 2.89, 5.65), (11.78, 3.14, 6.24), "icing"),
        P((10.64, 2.89, 6.83), (11.65, 3.18, 7.76), "jam"),
        P((9.74, 2.89, 7.99), (10.61, 3.11, 8.69), "icing"),
    ]
    # A scalloped berry thumbprint at the front. Its buttery rim rises around the shiny jam pocket.
    thumbprint = [
        P((4.42, 1.5, 9.48), (9.3, 2.44, 11.72), "butter"),
        P((5.25, 1.5, 8.65), (8.52, 2.44, 12.52), "butter"),
        P((5.38, 2.44, 8.88), (8.44, 2.85, 9.62), "butter"),
        P((4.83, 2.44, 9.62), (5.95, 2.85, 11.62), "butter"),
        P((7.9, 2.44, 9.62), (8.88, 2.85, 11.62), "butter"),
        P((5.4, 2.44, 11.62), (8.43, 2.85, 12.23), "butter"),
        P((5.95, 2.44, 9.62), (7.9, 2.76, 11.62), "jam"),
    ]
    return chip + tree + thumbprint


def top_image(pieces):
    areas = defaultdict(set)
    for part in pieces:
        areas[(part["hi"][1], part["mat"])].update(cells(part))
    rows = [["a"] * 16 for _ in range(16)]
    for (_, material), area in sorted(areas.items()):
        light, mid, dark, _, _ = MATERIALS[material]
        for x, z in area:
            lit = sum(pos not in area for pos in ((x - 1, z), (x, z - 1)))
            shade = sum(pos not in area for pos in ((x + 1, z), (x, z + 1)))
            rows[z][x] = light if lit > shade else dark if shade > lit else mid
    # A glint at the top left of the jam and the browned, crinkled edge of the dropped cookie.
    for x, z, color in ((6, 10, "t"), (7, 11, "r"), (3, 6, "b"), (5, 7, "b")):
        rows[z][x] = color
    return grid_image(PALETTE, rows)


def side_image():
    rows = []
    for _, _, _, crust, base in MATERIALS.values():
        rows.extend([crust * 16, base * 16])
    rows.extend([rows[-1]] * (16 - len(rows)))
    return grid_image(PALETTE, rows)


def model():
    elements = plate()
    for piece in cookies():
        lo, hi, material = piece["lo"], piece["hi"], piece["mat"]
        row = ROW[material]
        faces = {face: band("#crumb", row, lo, hi, face) for face in FACES}
        faces["up"] = {"texture": "#food", "uv": [lo[0], lo[2], hi[0], hi[2]]}
        faces["down"] = band("#crumb", row + 1, lo, hi, "down", rows=1)
        elements.append({"from": list(lo), "to": list(hi), "faces": faces})
    finish_closed(elements)
    drop_buried(elements)
    finish_elements(elements)
    return {
        "parent": "minecraft:block/block",
        "textures": {"particle": "jugcraft:item/honey_cookie", "plate": "jugcraft:block/meal_glazed_plate_top",
                     "plate_side": "jugcraft:block/meal_glazed_side", "food": "jugcraft:block/" + NAME + "_top",
                     "crumb": "jugcraft:block/" + NAME + "_side"},
        "elements": elements,
        "display": {
            "gui": {"rotation": [37, 28, 0], "translation": [0, 3, 0], "scale": [1, 1, 1]},
            "ground": {"translation": [0, 3, 0], "scale": [0.55, 0.55, 0.55]},
            "firstperson_righthand": {"rotation": [5, 25, 0], "translation": [0, 4, 0], "scale": [0.55, 0.55, 0.55]},
            "firstperson_lefthand": {"rotation": [5, 25, 0], "translation": [0, 4, 0], "scale": [0.55, 0.55, 0.55]},
        },
    }


def models(write, assets):
    write(assets / f"models/block/{NAME}.json", model())
    states = {}
    for side, angle in (("south", 0), ("west", 90), ("north", 180), ("east", 270)):
        for milk in (False, True):
            ref = "jugcraft:block/" + ("santa_cookie_setting" if milk else NAME)
            states[f"facing={side},with_milk={str(milk).lower()}"] = {"model": ref, **({"y": angle} if angle else {})}
    write(assets / f"blockstates/{NAME}.json", {"variants": states})
    write(assets / f"items/{NAME}.json", {"model": {"type": "minecraft:model", "model": "jugcraft:block/" + NAME}})


def draw_all(save):
    save(top_image(cookies()), "block", NAME + "_top")
    save(side_image(), "block", NAME + "_side")


if __name__ == "__main__":
    models(write_model, ASSETS)
    draw_all(lambda image, group, name: save_rgba(image, ASSETS / "textures" / group / (name + ".png")))
