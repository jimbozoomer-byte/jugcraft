"""Paint the field rifles for the December reference set on the Drover's in-game rig."""
import copy
import json
import math

from PIL import Image, ImageDraw

# The donor atlas occupies the left half. These UV swatches occupy the right.
MATERIALS = ("stock", "fore", "grain_end", "upper", "silver", "nose", "loop", "butt", "sling", "inset")
FINISHES = {
    "midnight": ("Midnight", "black_dye", ("1d2226", "303a40", "525d5e", "11171c"), ("252d32", "536168", "a0afa9")),
    "smoke_ash": ("Smoke Ash", "light_gray_dye", ("464550", "85828a", "bdb9b5", "312f37"), ("788994", "b2c1c4", "e3e8de")),
    "striped_walnut": ("Striped Walnut", "brown_dye", ("623929", "a4694c", "cc9474", "462d2a"), ("2c3038", "505b63", "959f9b")),
    "silver_charcoal": ("Silver Charcoal", "gray_dye", ("26292d", "373c41", "5c6568", "1b1e21"), ("88959a", "bcc8c6", "ecece0")),
}


ATLAS_SIZE = (256, 128)


def ids():
    return [finish + "_field_rifle" for finish in FINISHES]


def rgb(value):
    return tuple(bytes.fromhex(value))


def mix(a, b, proportion):
    return tuple(round(x + (y - x) * max(0, min(1, proportion))) for x, y in zip(a, b))


def swatch(finish, material):
    _, _, wood, steel = FINISHES[finish]
    dark, mid, edge, line = map(rgb, wood)
    iron, light, glint = map(rgb, steel)
    image = Image.new("RGB", (30, 14))
    pen = ImageDraw.Draw(image)
    for y in range(14):
        for x in range(30):
            if material in ("stock", "fore", "grain_end"):
                row = (y + 2 * math.sin((x + 6) * .16) + 1.2 * math.cos(x * .21 + y * .4))
                vein = row % 5.4
                if material == "grain_end":
                    vein = math.hypot((x - 12) * .6, (y + 2) * 1.6) % 4.5
                if finish in ("smoke_ash", "striped_walnut"):
                    color = mix(dark, mid, .25 + .55 * (1 - y / 16))
                    if vein < .82:
                        color = mix(dark, line, .76)
                    elif vein < 1.8:
                        color = mix(mid, edge, .60)
                    elif vein > 4.5:
                        color = mid
                else:
                    shade = .36 if (y > 8 and (x + 2 * y) % 6 < 2) else .62
                    color = mix(dark, mid, shade + .2 * (1 - y / 14))
                if y == 0:
                    color = mix(mid, edge, .73)
                if y > 11:
                    color = mix(color, line, .34)
            elif material in ("upper", "silver", "nose", "loop"):
                band = [light, glint, light, iron, iron, mix(iron, light, .3), light,
                        light, mix(iron, light, .55), iron, iron, iron, mix(iron, line, .32), iron]
                color = band[y]
                if material == "nose" and x % 9 < 2:
                    color = mix(iron, line, .70)
                if material == "silver":
                    color = mix(color, glint, .16)
                if material == "loop":
                    color = mix(color, iron, .22)
            elif material == "sling":
                color = rgb("4e4c43" if y < 3 else "242627" if y > 9 else "373833")
                if y in (4, 8) and x % 6 < 2:
                    color = rgb("8c8877")
            else:
                color = rgb("41484b" if y <= 2 else "222a30" if (x // 2 + y) % 5 else "364048")
            image.putpixel((x, y), color)
    if material == "upper":
        for x in (5, 24):
            pen.line((x, 7, x + 1, 7), fill=glint)
            pen.point((x + 1, 8), fill=iron)
    return image


def patch(material):
    i = MATERIALS.index(material)
    return 129 + i % 4 * 32, 1 + i // 4 * 16


def atlas(donor, finish):
    image = Image.new("RGBA", ATLAS_SIZE)
    image.paste(donor, (0, 0))
    for material in MATERIALS:
        image.paste(swatch(finish, material), patch(material))
    return image


def mapped(cube, side, ends=None, top=None):
    """Wrap a face in a broad painted panel. Retain its donor rotation and pivot."""
    cube = copy.deepcopy(cube)
    uv = {}
    for face in ("north", "south", "west", "east", "up", "down"):
        material = side
        if face in ("north", "south") and ends:
            material = ends
        elif face in ("up", "down") and top:
            material = top
        u, v = patch(material)
        if face in ("west", "east"):
            uv[face] = {"uv": [u, v], "uv_size": [30, 14]}
        elif face in ("north", "south"):
            uv[face] = {"uv": [u + 8, v], "uv_size": [11, 14]}
        else:
            uv[face] = {"uv": [u + 1, v + 1], "uv_size": [8, 12]}
    cube["uv"] = uv
    return cube


def box(origin, size, material, angle=0):
    cube = {"origin": origin, "size": size}
    if angle:
        cube["pivot"] = [round(v + d / 2, 4) for v, d in zip(origin, size)]
        cube["rotation"] = [angle, 0, 0]
    return mapped(cube, material)


def geometry(donor, slung):
    geometry = copy.deepcopy(donor)
    mesh = geometry["minecraft:geometry"][0]
    desc = mesh["description"]
    name = "slung_field_rifle" if slung else "field_rifle"
    desc.update(identifier="geometry.jugcraft." + name, texture_width=ATLAS_SIZE[0])
    bones = {bone["name"]: bone for bone in mesh["bones"]}
    body = bones["gun_body"]["cubes"]
    for i, material in enumerate(("stock", "butt", "upper", "silver", "loop", "upper",
                                  "upper", "fore", "fore", "upper", "nose")):
        body[i] = mapped(body[i], material, "grain_end" if material in ("stock", "fore") else material)
    # Broaden the shoulder and break the lower line over the wrist and cheek.
    body[0]["size"] = [1.48, 1.76, 4.175]
    body.extend([box([-.79, 1.38, 8.3], [1.58, 1.43, 2.85], "stock", -10),
                 box([-.80, 1.25, 10.88], [1.60, 1.98, .34], "butt", -10),
                 box([-.80, 2.60, -.98], [1.60, 1.03, 3.92], "fore")])
    # The hollow loop is visible from either side, including in the inventory.
    bones["lever"]["cubes"] = [
        box([-.15, .47, 4.47], [.30, 1.89, .28], "loop", -15),
        box([-.15, .13, 4.62], [.30, .34, 2.94], "loop", -5),
        box([-.15, .61, 7.31], [.30, .32, 1.48], "loop", -35),
        box([-.15, 1.43, 8.38], [.30, .30, .80], "loop", -52),
    ]
    for i, cube in enumerate(bones["std_barrel"]["cubes"]):
        bones["std_barrel"]["cubes"][i] = mapped(cube, "nose" if i == 1 else "upper")
    if slung:
        # A loose woven carry strap hangs to one side of the stock.
        body.extend([box([.62, .11, 7.65], [.27, .30, 2.96], "sling", -38),
                     box([.62, -.52, 2.56], [.27, .30, 5.62], "sling", -2),
                     box([.62, .39, -1.16], [.27, .30, 4.10], "sling", 29)])
    return geometry


def data_files(assets, data, condition):
    for finish, (title, dye, _, _) in FINISHES.items():
        name = finish + "_field_rifle"
        yield assets / "items" / (name + ".json"), {"model": {"type": "minecraft:special",
            "base": "jugcraft:item/" + name, "model": {"type": "geckolib:geckolib"}}}
        yield assets / "models/item" / (name + ".json"), {"parent": "jugcraft:item/drover_rifle",
            "textures": {"particle": "jugcraft:item/guns/" + name}}
        family = ["drover_rifle", *ids()]
        yield data / "recipe" / (name + ".json"), {"type": "minecraft:crafting_transmute",
            "fabric:load_conditions": condition("guns"), "category": "equipment", "group": "field_rifle_finishes",
            "input": ["jugcraft:" + other for other in family if other != name],
            "material": "minecraft:" + dye, "result": {"id": "jugcraft:" + name}}
        yield data / "advancement/recipes/equipment" / (name + ".json"), {
            "parent": "minecraft:recipes/root", "fabric:load_conditions": condition("guns"),
            "criteria": {"has_rifle": {"trigger": "minecraft:inventory_changed",
                "conditions": {"items": [{"items": ["jugcraft:" + item for item in family]}]}},
                "has_the_recipe": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipes": "jugcraft:" + name}}},
            "requirements": [["has_rifle", "has_the_recipe"]], "rewards": {"recipes": ["jugcraft:" + name]}}


def write_data(write, assets, data, lang, condition):
    for path, payload in data_files(assets, data, condition):
        write(path, payload)
    for finish, (title, *_) in FINISHES.items():
        name = finish + "_field_rifle"
        lang["item.jugcraft." + name] = title + " Field Rifle"
        lang["tooltip.jugcraft.guns." + name] = title + " finish. " + lang["tooltip.jugcraft.guns.drover_rifle"]


def art_files(assets):
    donor_geo = json.loads((assets / "geckolib/models/item/drover_rifle.geo.json").read_text())
    with Image.open(assets / "textures/item/guns/drover_rifle.png") as donor:
        for finish in FINISHES:
            yield assets / ("textures/item/guns/" + finish + "_field_rifle.png"), atlas(donor, finish)
    for slung, name in [(False, "field_rifle"), (True, "slung_field_rifle")]:
        yield assets / ("geckolib/models/item/" + name + ".geo.json"), geometry(donor_geo, slung)


def write_art(assets, dump, files=art_files):
    for path, content in files(assets):
        if isinstance(content, Image.Image):
            content.save(path)
        else:
            dump(path, content)


def check(assets, files=art_files):
    problems = []
    for path, expected in files(assets):
        if not path.exists():
            problems.append(f"Missing {path.name}")
        elif isinstance(expected, Image.Image):
            with Image.open(path) as actual:
                if actual.size != expected.size or actual.convert("RGBA").tobytes() != expected.tobytes():
                    problems.append(f"Outdated pixel art in {path.name}")
        elif json.loads(path.read_text()) != expected:
            problems.append(f"Outdated geometry in {path.name}")
    return problems
