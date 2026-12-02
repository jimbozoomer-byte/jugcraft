"""The two year-round offerings for Santa, individually placeable or paired on one tabletop."""
import json

from model_writer import auto_uv
import santa_cookie_art
import santa_milk_art

PLATE = "santa_cookie_plate"
MILK = "santa_milk_glass"
LOAD_CONDITIONS = [{"condition": "jugcraft:feature_enabled", "feature": "agriculture"}]


def models(write, assets):
    santa_cookie_art.models(write, assets)
    santa_milk_art.models(write, assets)
    folder = assets / "models/block"
    plate = json.loads((folder / f"{PLATE}.json").read_bytes())
    milk = json.loads((folder / f"{MILK}.json").read_bytes())
    # Keep the rim and glass inside one cell. UVs are local to each dish.
    for model, dx, dz in ((plate, -2, 2), (milk, 5.25, -5.25)):
        for part in model["elements"]:
            for side, face in part["faces"].items():
                if "uv" not in face:
                    face["uv"] = auto_uv(side, part["from"], part["to"])
            points = [part["from"], part["to"]]
            if "rotation" in part:
                points.append(part["rotation"]["origin"])
            for point in points:
                point[0] = round(point[0] + dx, 5)
                point[2] = round(point[2] + dz, 5)
    for key, texture in milk["textures"].items():
        if key != "particle":
            plate["textures"]["glass_" + key] = texture
    for part in milk["elements"]:
        for face in part["faces"].values():
            texture = face["texture"]
            if texture.startswith("#"):
                face["texture"] = "#glass_" + texture[1:]
    plate["elements"].extend(milk["elements"])
    write(folder / "santa_cookie_setting.json", plate)


def generate(write, assets, data):
    foods = {
        MILK: ("Santa's Glass of Milk", ["minecraft:milk_bucket", "minecraft:glass"]),
        PLATE: ("Santa's Cookie Plate", ["jugcraft:plate", "minecraft:cookie", "minecraft:cookie",
                                        "minecraft:cookie", "minecraft:sweet_berries", "minecraft:sugar"]),
    }
    lang_path = assets / "lang/en_us.json"
    names = json.loads(lang_path.read_bytes())
    for name, (title, ingredients) in foods.items():
        block = "jugcraft:" + name
        write(data / f"recipe/{name}.json", {
            "type": "minecraft:crafting_shapeless", "category": "misc", "fabric:load_conditions": LOAD_CONDITIONS,
            "ingredients": ingredients, "result": {"id": block, "count": 1},
        })
        write(data / f"advancement/recipes/misc/{name}.json", {
            "parent": "minecraft:recipes/root", "fabric:load_conditions": LOAD_CONDITIONS,
            "criteria": {"material": {"trigger": "minecraft:inventory_changed",
                                      "conditions": {"items": [{"items": ingredients[0]}]}}},
            "rewards": {"recipes": [block]},
        })
        pools = [{"rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
                  "entries": [{"type": "minecraft:item", "name": block}]}]
        if name == PLATE:
            pools.append({"rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
                          "entries": [{"type": "minecraft:item", "name": "jugcraft:" + MILK,
                                       "condition": {"type": "minecraft:match_block", "blocks": block,
                                                     "state": {"with_milk": "true"}}}]})
        write(data / f"loot_table/blocks/{name}.json", {
            "type": "minecraft:block", "pools": pools, "random_sequence": "jugcraft:blocks/" + name,
        })
        names["block.jugcraft." + name] = title
    names.update({
        "block.jugcraft.assorted_cookie_plate": "Assorted Cookie Plate",
        "item.jugcraft.chocolate_chip_cookie_plate": "Plate of Chocolate Chip Cookies",
        "item.jugcraft.peppermint_pinwheel": "Peppermint Pinwheel",
    })
    prefilled = "jugcraft:chocolate_chip_cookie_plate"
    write(data / "recipe/chocolate_chip_cookie_plate.json", {
        "type": "minecraft:crafting_shapeless", "category": "misc", "fabric:load_conditions": LOAD_CONDITIONS,
        "ingredients": ["jugcraft:plate", "minecraft:cookie", "minecraft:cookie", "minecraft:cookie"],
        "result": {"id": prefilled, "count": 1},
    })
    write(data / "advancement/recipes/misc/chocolate_chip_cookie_plate.json", {
        "parent": "minecraft:recipes/root", "fabric:load_conditions": LOAD_CONDITIONS,
        "criteria": {"cookie": {"trigger": "minecraft:inventory_changed",
                                "conditions": {"items": [{"items": "minecraft:cookie"}]}}},
        "rewards": {"recipes": [prefilled]},
    })
    # The showcase inventory already returns the individual cookies when the block is removed.
    block = "jugcraft:assorted_cookie_plate"
    write(data / "loot_table/blocks/assorted_cookie_plate.json", {
        "type": "minecraft:block", "random_sequence": "jugcraft:blocks/assorted_cookie_plate", "pools": [
            {"rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
             "entries": [{"type": "minecraft:item", "name": "jugcraft:plate"}]},
            {"rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
             "entries": [{"type": "minecraft:item", "name": "jugcraft:santa_milk_glass",
                          "condition": {"type": "minecraft:match_block", "blocks": block, "state": {"with_milk": "true"}}}]},
        ],
    })
    write(lang_path, names)
