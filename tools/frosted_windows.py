"""Bake the winter glazier's three glass patterns and their vanilla connected pane models."""
import json
import math
import random
from pathlib import Path
from PIL import Image, ImageDraw
from diagonal_connections import diagonal_parts, pane_arm

RES = Path(__file__).resolve().parents[1] / "src/main/resources"
ART = RES / "assets/jugcraft"
DATA = RES / "data/jugcraft"
SIZE = 32
BLUE = (154, 207, 229)
PALE = (221, 245, 251)
FAMILIES = {
    "rime_glass": ["minecraft:glass", "minecraft:snowball"],
    "rime_oak_window": ["minecraft:glass", "minecraft:oak_trapdoor", "minecraft:snowball"],
    "rime_abbey_glass": ["jugcraft:abbey_glass", "minecraft:snowball"],
}


def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def frost_pattern():
    frost = Image.new("RGBA", (SIZE, SIZE))
    draw = ImageDraw.Draw(frost)
    randomizer = random.Random(72)
    # Wind pushes larger crystals up from the sill and across opposing corners.
    for y in range(SIZE):
        for x in range(SIZE):
            edge = min(x, y, 31 - x, 31 - y)
            corner = max(0, 1 - (x + 31 - y) / 23, 1 - (31 - x + y) / 18)
            reach = 1 + 4.5 * corner + randomizer.random() * 1.6
            if edge < reach:
                density = (1 - edge / reach) * (.45 + .55 * corner)
                draw.point((x, y), (*BLUE, round(35 + 110 * density)))

    def feather(x, y, dx, dy, steps):
        length = math.hypot(dx, dy)
        dx, dy = dx / length, dy / length
        draw.line((x, y, x + dx * steps, y + dy * steps), fill=(*PALE, 225))
        for i in range(2, steps - 1, 3):
            for side in (-1, 1):
                scale = (steps - i) * .43
                start = x + dx * i, y + dy * i
                tip = start[0] + (dx - side * dy) * scale, start[1] + (dy + side * dx) * scale
                draw.line((*start, *tip), fill=(*BLUE, 195))
                draw.point((round(start[0]), round(start[1])), fill=(*PALE, 240))

    for branch in [(1, 31, .84, -1, 13), (2, 30, 1, -.28, 10), (0, 28, .22, -1, 9),
                   (31, 1, -1, .58, 10), (29, 0, -.35, 1, 7), (30, 31, -.55, -1, 6),
                   (1, 0, .7, 1, 5)]:
        feather(*branch)
    return frost


def face(name):
    face = Image.new("RGBA", (SIZE, SIZE), (160, 213, 226, 12))
    draw = ImageDraw.Draw(face)
    if name == "rime_abbey_glass":
        # Keep the abbey window's lead lines and rose/amber motif visible behind the frost.
        glass = Image.open(ART / "textures/block/abbey_glass.png").convert("RGBA")
        glass = glass.resize((SIZE, SIZE), Image.Resampling.NEAREST)
        glass.putalpha(glass.getchannel("A").point(lambda a: 208 if a == 255 else 76))
        face.alpha_composite(glass)
    elif name == "rime_oak_window":
        for bounds in [(0, 0, 31, 1), (0, 30, 31, 31), (0, 0, 1, 31), (30, 0, 31, 31),
                       (15, 1, 16, 30), (1, 11, 30, 12)]:
            draw.rectangle(bounds, fill=(85, 58, 42, 255))
        for line in [(0, 0, 30, 0), (0, 1, 0, 30), (15, 2, 15, 29), (2, 11, 29, 11)]:
            draw.line(line, fill=(167, 127, 80, 255))
    else:
        draw.line((10, 9, 14, 5), fill=(211, 243, 251, 62))
        draw.line((11, 11, 13, 9), fill=(211, 243, 251, 44))
    face.alpha_composite(frost_pattern())
    return face


def sprite(path):
    return {"sprite": "jugcraft:block/" + path, "force_translucent": True}


def pane_edge():
    # The vanilla template samples the two narrow center strips in both orientations.
    edge = Image.new("RGBA", (SIZE, SIZE), (158, 211, 226, 132))
    draw = ImageDraw.Draw(edge)
    for pos, opacity in ((14, 154), (15, 225), (16, 128), (17, 185)):
        draw.line((pos, 0, pos, 31), fill=(*PALE, opacity))
        draw.line((0, pos, 31, pos), fill=(*PALE, opacity))
    return edge


def recipe(name, spec, material):
    write_json(DATA / f"recipe/{name}.json", spec)
    write_json(DATA / f"advancement/recipes/building/{name}.json", {
        "parent": "minecraft:recipes/root",
        "criteria": {"material": {"trigger": "minecraft:inventory_changed",
                                  "conditions": {"items": [{"items": material}]}}},
        "rewards": {"recipes": ["jugcraft:" + name]},
    })


def bake(name, ingredients):
    block = "jugcraft:block/" + name
    pane = name + "_pane"
    directory = ART / "textures/block"
    directory.mkdir(parents=True, exist_ok=True)
    sheet = face(name)
    sheet.save(directory / (name + ".png"))
    write_json(ART / f"models/block/{name}.json", {
        "parent": "minecraft:block/cube_all", "textures": {"all": sprite(name), "particle": sprite(name)}})
    write_json(ART / f"blockstates/{name}.json", {"variants": {"": {"model": block}}})
    write_json(ART / f"items/{name}.json", {"model": {"type": "minecraft:model", "model": block}})
    write_json(ART / f"models/item/{pane}.json", {
        "parent": "minecraft:item/generated", "textures": {"layer0": "jugcraft:block/" + name}})
    write_json(ART / f"items/{pane}.json", {"model": {"type": "minecraft:model", "model": "jugcraft:item/" + pane}})
    for section in ("post", "side", "side_alt", "noside", "noside_alt"):
        write_json(ART / f"models/block/{pane}_{section}.json", {
            "parent": "minecraft:block/template_glass_pane_" + section,
            "textures": {"edge": sprite("rime_pane_edge"), "pane": sprite(name)}})
    parts = [{"apply": {"model": block + "_pane_post"}}]
    for direction, side, rotation, cap, cap_rotation in (
            ("north", "side", 0, "noside", 0), ("east", "side", 90, "noside_alt", 0),
            ("south", "side_alt", 0, "noside_alt", 90), ("west", "side_alt", 90, "noside", 270)):
        for connected, section, angle in (("true", side, rotation), ("false", cap, cap_rotation)):
            model = {"model": block + "_pane_" + section}
            if angle:
                model["y"] = angle
            parts.append({"when": {direction: connected}, "apply": model})
    arm = "jugcraft:block/diagonal/" + pane
    write_json(ART / f"models/block/diagonal/{pane}.json",
               {"parent": block + "_pane_side", "elements": pane_arm()})
    write_json(ART / f"blockstates/{pane}.json", {"multipart": parts + diagonal_parts(arm)})

    for piece in (name, pane):
        write_json(DATA / f"loot_table/blocks/{piece}.json", {
            "type": "minecraft:block", "pools": [{"condition": "minecraft:tool/can_silk_touch", "rolls": 1,
                        "entries": [{"type": "minecraft:item", "name": "jugcraft:" + piece}]}]})
    recipe(name, {"type": "minecraft:crafting_shapeless", "category": "building", "ingredients": ingredients,
                  "result": {"id": "jugcraft:" + name}}, ingredients[0])
    recipe(pane, {"type": "minecraft:crafting_shaped", "category": "building", "pattern": ["GGG", "GGG"],
                  "key": {"G": "jugcraft:" + name}, "result": {"id": "jugcraft:" + pane, "count": 16}},
           "jugcraft:" + name)


if __name__ == "__main__":
    for family, materials in FAMILIES.items():
        bake(family, materials)
    pane_edge().save(ART / "textures/block/rime_pane_edge.png")
