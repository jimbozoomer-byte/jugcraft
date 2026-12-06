"""Audited placeable foods. Uses original textures; never edits source art."""

import json, zipfile, copy, os
from pathlib import Path
import cafe_drinks
import table_produce
import menu_meal_models
import orchard_table_drinks
import tabletop_drinks

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src/main/resources"
GRADLE_HOME = Path(os.environ.get("GRADLE_USER_HOME") or Path.home() / ".gradle")
VANILLA = GRADLE_HOME / "caches/fabric-loom/26.3/minecraft-client.jar"


def read_asset(ns, path):
    p = RES / "assets" / ns / path
    if p.exists():
        return p.read_bytes()
    if ns == "minecraft":
        with zipfile.ZipFile(VANILLA) as z:
            return z.read("assets/minecraft/" + path)
    raise FileNotFoundError(p)


def model(ref, seen=()):
    if ref in seen:
        raise ValueError(ref)
    ns, p = ref.split(":") if ":" in ref else ("minecraft", ref)
    d = json.loads(read_asset(ns, "models/" + p + ".json"))
    parent = d.get("parent", "")
    if parent and parent not in (
        "minecraft:item/generated",
        "item/generated",
        "minecraft:item/handheld",
        "item/handheld",
        "builtin/generated",
        "minecraft:builtin/generated",
    ):
        base = model(parent, seen + (ref,))
        base.update({k: v for k, v in d.items() if k != "textures"})
        base["textures"] = {**base.get("textures", {}), **d.get("textures", {})}
        d = base
    return d


def reference(node):
    if isinstance(node, dict):
        if isinstance(node.get("model"), str):
            return node["model"]
        if isinstance(node.get("base"), str):
            return node["base"]
        for v in node.values():
            r = reference(v)
            if r:
                return r
    if isinstance(node, list):
        for v in node:
            r = reference(v)
            if r:
                return r


def source(item):
    ns, p = item.split(":")
    ref = reference(json.loads(read_asset(ns, "items/" + p + ".json")))
    if not ref:
        raise ValueError("No model: " + item)
    d = model(ref)
    tex = d.get("textures", {})
    t = tex.get("layer0") or tex.get("particle") or next(iter(tex.values()))
    while t.startswith("#"):
        t = tex[t[1:]]
    n, p = t.split(":") if ":" in t else ("minecraft", t)
    read_asset(n, "textures/" + p + ".png")  # Validate the particle reference without sampling the icon.
    return ref, d, t


def classify(n):
    # Ordered families, frozen into the reviewed catalog; unknowns are fatal.
    if n in tabletop_drinks.MUGS:
        return "mug"
    rules = [
        ("bucket", ("bucket",)),
        (
            "bottle",
            (
                "bottle",
                "cider",
                "nog",
                "latte",
                "punch",
                "cola",
                "tin_can",
                "tea",
                "syrup",
                "fish_oil",
                "slime",
                "jam",
                "tincan",
            ),
        ),
        (
            "bowl",
            (
                "soup",
                "stew",
                "salad",
                "porridge",
                "chili",
                "rice",
                "stuffing",
                "sauce",
                "sopa_",
                "soy lent",
                "soylent",
                "bowl_of",
                "nachos",
                "slam",
                "biome_treat",
                "alexs_meal",
                "alex_meal",
                "sauerkraut",
                "pasta",
                "custard",
                "tempura",
                "repellent",
            ),
        ),
        ("pizza", ("pizza",)),
        ("sandwich", ("sandwich", "toastie", "burger", "toast", "bread_slice")),
        ("slice", ("slice", "tart", "pie")),
        ("cake", ("cake", "cupcake", "pan_de_muerto", "pudding")),
        ("cookie", ("cookie", "donut", "biscuit", "pancake", "waffle", "spelunkie")),
        ("bread", ("bread", "roll", "dough")),
        ("pinwheel", ("peppermint_pinwheel",)),
        ("cane", ("candy_cane", "licorice")),
        ("lollipop", ("lollipop",)),
        (
            "candy",
            (
                "candy",
                "caramel",
                "taffy",
                "fudge",
                "toffee",
                "gum",
                "jelly",
                "marshmallow",
                "meringue",
                "popcorn",
                "fizz",
                "sugar",
                "ice_cream",
                "sundae",
                "gingerbread",
                "sweetish",
            ),
        ),
        (
            "fish",
            (
                "fish",
                "salmon",
                "cod",
                "trilocaris",
                "bayad",
                "boulti",
                "capitaine",
                "synodontis",
                "halibut",
                "grouper",
                "tuna",
                "trout",
                "perch",
                "bass",
                "gar",
                "carp",
                "arapaima",
                "tambaqui",
                "piranha",
                "pollock",
                "herring",
                "mackerel",
                "bluegill",
                "muskellunge",
                "sardine",
                "jellyfish",
                "puffer",
                "shrooma",
                "sushi",
                "fillet",
                "lobster",
                "shrimp",
                "crab",
                "mussel",
                "squid",
                "tentacle",
                "radgill",
                "catfish",
                "flounder",
            ),
        ),
        (
            "meat",
            (
                "meat",
                "steak",
                "beef",
                "pork",
                "mutton",
                "chicken",
                "rabbit",
                "turkey",
                "venison",
                "rib",
                "bacon",
                "sausage",
                "nugget",
                "tail",
                "morsel",
                "flesh",
                "wing",
                "kangaroo",
                "emu",
                "fat",
                "drumstick",
                "duck",
                "egg",
                "eye",
                "maggot",
            ),
        ),
        ("leaf", ("kelp", "algae", "lettuce", "cabbage", "herb", "spinach", "gongylidia")),
        ("root", ("carrot", "potato", "turnip", "radish", "beetroot", "onion", "corn", "finger")),
        (
            "berry",
            (
                "berries",
                "berry",
                "grape",
                "peas",
                "nut",
                "pecan",
                "walnut",
                "almond",
                "acorn",
                "pinenut",
                "seed",
                "arils",
                "olives",
                "dates",
                "haws",
            ),
        ),
        (
            "fruit",
            (
                "apple",
                "pear",
                "peach",
                "plum",
                "cherry",
                "cherries",
                "orange",
                "lemon",
                "lime",
                "apricot",
                "mango",
                "banana",
                "coconut",
                "melon",
                "fruit",
                "pod",
                "pumpkin",
                "cucumber",
                "tomato",
                "avocado",
                "persimmon",
                "pepper",
                "zucchini",
                "chanterelles",
                "porcini",
                "puffball",
            ),
        ),
        ("cheese", ("cheese",)),
        ("pile", ("flour", "salt", "crumb", "dried", "chocolate", "cocoa")),
    ]
    for family, words in rules:
        if any(w in n for w in words):
            return family
    return None


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def replace_selected_rows(existing, generated, key, selected):
    """Replace selected rows in place, drop stale ones, and append new rows in catalog order."""
    pending = {row[key]: row for row in generated}
    result = []
    for row in existing:
        identifier = row.get(key)
        if identifier not in selected:
            result.append(row)
        elif identifier in pending:
            result.append(pending.pop(identifier))
    result.extend(pending.values())
    return result


def serving_names(lang, rows, only=None):
    for row in rows:
        if only is not None and row["id"] not in only:
            continue
        ns, n = row["id"].split(":")
        name = lang.get("item." + ns + "." + n, lang.get("block." + ns + "." + n, n.replace("_", " ").title()))
        lang["block.jugcraft.food_serving." + ns + "." + n] = "Placed " + name


def generate(writer=None, only=None):
    emit = writer or write
    catalog = ROOT / "tools/food_servings_catalog.json"
    if catalog.exists():
        rows = json.loads(catalog.read_text(encoding="utf-8"))
    else:
        audit = json.loads((ROOT / "build/food-placement-inventory.json").read_text())
        rows = []
        unknown = []
        for r in audit:
            if (
                r["menu_dish"]
                or r["id"] == "minecraft:pumpkin_pie"
                or r.get("block_class", "").endswith("HouseholdBlock")
            ):
                continue
            f = classify(r["id"].split(":")[1])
            if not f:
                unknown.append(r["id"])
            rows.append({"id": r["id"], "family": f})
        if unknown:
            raise ValueError("Unclassified: " + str(unknown))
        # Industrial mugs use their own drinking interaction, outside the normal food-component audit.
        known = {r["id"] for r in rows}
        rows.extend(
            {"id": "jugcraft:" + n, "family": "mug"} for n in tabletop_drinks.MUGS if "jugcraft:" + n not in known
        )
        # Mana cookies use a custom eating action and are absent from the food component audit.
        if "jugcraft:jugtania_mana_cookie" not in known:
            rows.append({"id": "jugcraft:jugtania_mana_cookie", "family": "cookie"})
        write(catalog, rows)
    manifest_path = RES / "jugcraft/food_servings.json"
    manifest = []
    aliases = []
    counts = {}
    atlaspath = RES / "assets/minecraft/atlases/blocks.json"
    atlas = json.loads(atlaspath.read_text(encoding="utf-8"))
    prefix = "jugcraft:block/food_serving_material/"
    if only is not None:
        only = set(only)
    for row in rows:
        if only is not None and row["id"] not in only:
            continue
        item = row["id"]
        family = row["family"]
        ref, d, tex = source(item)
        ns, n = item.split(":")
        path = "food_serving/" + ns + "/" + n
        sprite = "jugcraft:block/food_serving_material/" + ns + "/" + n
        row["native_geometry"] = False
        aliases.append({"type": "minecraft:single", "resource": tex, "sprite": sprite})
        if item in table_produce.COOKIES:
            import cookie_plate_art

            m = cookie_plate_art.single_cookie(table_produce.COOKIES[item], sprite)
            elems = m["elements"]
        elif item in table_produce.SWEETS:
            import christmas_candy_bowl

            m = christmas_candy_bowl.single_sweet(n, sprite)
            elems = m["elements"]
        elif item in table_produce.IDS:
            m = menu_meal_models.model(table_produce.IDS[item], sprite)
            elems = m["elements"]
        elif ns == "jugcraft" and n in menu_meal_models.MEALS:
            m = menu_meal_models.model(n, sprite)
            elems = m["elements"]
        elif ns == "jugcraft" and n == "cavern_hot_chocolate_bottle":
            m = orchard_table_drinks.model(n, sprite)
            elems = m["elements"]
        elif ns == "jugcraft" and n in cafe_drinks.SERVINGS:
            m = cafe_drinks.model(n, sprite)
            elems = m["elements"]
        elif family == "mug":
            m = tabletop_drinks.model(n, sprite)
            elems = m["elements"]
        elif (native := d.get("elements")) and all(
            all(e["to"][i] > e["from"][i] for i in range(3)) for e in native
        ):
            # Native solid source models retain their geometry, materials and UV mapping.
            lo = [min(e["from"][i] for e in native) for i in range(3)]
            hi = [max(e["to"][i] for e in native) for i in range(3)]
            scale = min(12 / (hi[0] - lo[0]), 12 / (hi[2] - lo[2]), 14 / (hi[1] - lo[1]), 1)
            shift = [8 - (lo[0] + hi[0]) * scale / 2, -lo[1] * scale, 8 - (lo[2] + hi[2]) * scale / 2]
            elems = copy.deepcopy(native)
            for e in elems:
                x, y, z = e["from"]
                X, Y, Z = e["to"]
                uv = {
                    "down": [x, 16 - Z, X, 16 - z],
                    "up": [x, z, X, Z],
                    "north": [16 - X, 16 - Y, 16 - x, 16 - y],
                    "south": [x, 16 - Y, X, 16 - y],
                    "west": [z, 16 - Y, Z, 16 - y],
                    "east": [16 - Z, 16 - Y, 16 - z, 16 - y],
                }
                for f, v in e["faces"].items():
                    v.setdefault("uv", uv[f])
                    v.pop("cullface", None)
                for k in ("from", "to"):
                    e[k] = [round(e[k][i] * scale + shift[i], 5) for i in range(3)]
                if "rotation" in e:
                    e["rotation"]["origin"] = [
                        round(e["rotation"]["origin"][i] * scale + shift[i], 5) for i in range(3)
                    ]
            m = {"textures": d["textures"], "elements": elems}
            row["native_geometry"] = True
        else:
            raise ValueError(f"{item} needs an authored serving in table_produce or a solid source model")
        row["source_model"] = ref
        row["source_texture"] = tex
        shape = "SERVING"
        manifest.append(
            {
                "id": item,
                "shape": shape,
                "bounds": [min(e["from"][i] for e in elems) for i in range(3)]
                + [max(e["to"][i] for e in elems) for i in range(3)],
            }
        )
        emit(RES / "assets/jugcraft/models/block" / f"{path}.json", m)
        emit(
            RES / "assets/jugcraft/blockstates" / f"{path}.json",
            {
                "variants": {
                    f"facing={f}": {"model": "jugcraft:block/" + path, "y": a}
                    for f, a in [("north", 0), ("east", 90), ("south", 180), ("west", 270)]
                }
            },
        )
        emit(RES / "data/jugcraft/loot_table/blocks" / f"{path}.json", {"type": "minecraft:block", "pools": []})
        counts[family] = counts.get(family, 0) + 1
    if only is None:
        atlas["sources"] = [
            row for row in atlas["sources"] if not row.get("sprite", "").startswith(prefix)
        ] + aliases
    else:
        existing = json.loads(manifest_path.read_text(encoding="utf-8"))
        manifest = replace_selected_rows(existing, manifest, "id", only)
        selected_sprites = {prefix + item.replace(":", "/") for item in only}
        atlas["sources"] = replace_selected_rows(atlas["sources"], aliases, "sprite", selected_sprites)
    write(catalog, rows)
    emit(manifest_path, manifest)
    langpath = RES / "assets/jugcraft/lang/en_us.json"
    lang = json.loads(langpath.read_text(encoding="utf-8"))
    serving_names(lang, rows, only)
    emit(langpath, lang)
    emit(atlaspath, atlas)
    print(len(rows), "servings", counts, "native", sum(r["native_geometry"] for r in rows))


if __name__ == "__main__":
    generate()
