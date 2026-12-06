"""Placed menu models, Cooking Pot, loot and names.

Menu shapes describe interaction bounds. Each food is sculpted in its own writer.
Keep the original menu illustration for breaking particles and the inventory.
"""
import agriculture as ag
import cafe_drinks
import menu
import menu_meal_models
import orchard_table_drinks
import pantry_table_drinks
import tabletop_drinks
from decor_data import MOD, rid, turned

SIDES = ("north", "south", "east", "west")
# A dish's model is drawn with its front to the south (the icon reads the right way to a player standing south of it), and
# a dish set down faces the player who set it, so the blockstate turns the model from its opposite side.
OPPOSITE = {"north": "south", "south": "north", "east": "west", "west": "east"}


def face(uv, texture="#dish"):
    return {"texture": texture, "uv": [round(v, 3) for v in uv]}


def box(lo, hi, faces, texture="#dish"):
    return {"from": list(lo), "to": list(hi), "faces": {side: face(uv, texture) for side, uv in faces.items()}}


def around(uv):
    return {side: uv for side in SIDES}


DRINK_MODELS = {"mug": tabletop_drinks.model, "tankard": cafe_drinks.model,
                "tumbler": pantry_table_drinks.model, "bottle": pantry_table_drinks.model,
                "flask": orchard_table_drinks.model}


def dish_model(name):
    template = menu.all_placed()[name][0]
    texture = rid(f"block/menu/{name}")
    if template == "saucer":
        import cookie_plate_art
        return cookie_plate_art.single_cookie(name.removesuffix("_cookie"), texture)
    if template in DRINK_MODELS:
        vessel = DRINK_MODELS[template](name, texture)
        vessel["textures"]["dish"] = texture
        return vessel
    if template == "milkshake":
        import milkshake_data
        from model_writer import finish_elements
        elements = milkshake_data.elements(name)
        finish_elements(elements)
        return {"parent": "minecraft:block/block", "textures": {"particle": texture, "dish": texture}, "elements": elements}
    return menu_meal_models.model(name, texture)


# ---------------------------------------------------------------- the Cooking Pot, in the owner's pot

def cooking_pot_model(contents):
    """The owner's iron pot: a body, its rim at the top, a lug each side and a bail handle over it; the soup (Jugcraft's
    own texture) shows inside while it cooks."""
    pot = {"particle": rid("block/cooking_pot_side"), "side": rid("block/cooking_pot_side"), "top": rid("block/cooking_pot_top"),
           "bottom": rid("block/cooking_pot_bottom"), "handle": rid("block/cooking_pot_handle"), "parts": rid("block/cooking_pot_parts")}
    elements = [box((2, 0, 2), (14, 10, 14), {**around((2, 6, 14, 16)), "up": (2, 2, 14, 14)}, "#side"),
                box((0.5, 6, 6.5), (2, 8, 9.5), {**around((5, 0, 8, 2)), "up": (5, 0, 8, 2), "down": (5, 0, 8, 2)}, "#parts"),
                box((14, 6, 6.5), (15.5, 8, 9.5), {**around((5, 0, 8, 2)), "up": (5, 0, 8, 2), "down": (5, 0, 8, 2)}, "#parts"),
                box((1, 8, 7.5), (2, 14, 8.5), {**around((0, 2, 2, 8))}, "#handle"),
                box((14, 8, 7.5), (15, 14, 8.5), {**around((0, 2, 2, 8))}, "#handle"),
                box((1, 14, 7.5), (15, 15, 8.5), {**around((0, 0, 16, 2)), "up": (0, 0, 16, 2), "down": (0, 0, 16, 2)}, "#handle")]
    elements[0]["faces"]["up"]["texture"] = "#top"
    elements[0]["faces"]["down"] = face((2, 2, 14, 14), "#bottom")
    if contents == "soup":
        pot["contents"] = rid("block/cooking_pot_soup")
        elements.append(box((3, 8.5, 3), (13, 8.5, 13), {"up": (3, 3, 13, 13)}, "#contents"))
    return {"parent": "minecraft:block/block", "textures": pot, "elements": elements}


# ---------------------------------------------------------------- writers

def assets(root, write, lang):
    models, states = root / "models" / "block", root / "blockstates"
    for name in menu.all_placed():
        write(models / f"{name}.json", dish_model(name))
        write(states / f"{name}.json", {"variants": {f"facing={f}": turned(rid(f"block/{name}"), OPPOSITE[f])
                                                     for f in ("north", "south", "east", "west")}})
        lang[f"block.{MOD}.{name}"] = (menu.DISHES.get(name) or ag.ITEMS[name])["display"]
    write(models / "cooking_pot.json", cooking_pot_model("empty"))
    write(models / "cooking_pot_cooking.json", cooking_pot_model("soup"))


def loot(out, write):
    """A placed dish drops its food."""
    for name in menu.all_placed():
        write(out / f"{name}.json", {"type": "minecraft:block", "random_sequence": rid(f"blocks/{name}"), "pools": [{
            "rolls": 1, "entries": [{"type": "minecraft:item", "name": rid(name)}],
            "condition": {"type": "minecraft:survives_explosion"}}]})


def tags(tags):
    pass
