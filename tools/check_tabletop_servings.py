"""Verify the committed tabletop catalog without a Minecraft installation.

Run directly or through check_mod_data. A garnish must touch something that
leads to the table. Face and volume contact count, a shared edge does not.
"""

import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src/main/resources"
ASSETS = RES / "assets/jugcraft"
EPS = 1e-5


def touches(a, b):
    overlap = [min(x, y) - max(u, v) for x, y, u, v in zip(a["to"], b["to"], a["from"], b["from"])]
    return min(overlap) >= -EPS and sum(d > EPS for d in overlap) >= 2


def floating(elements):
    pending = {i for i, e in enumerate(elements) if abs(e["from"][1]) > EPS}
    stack = list(set(range(len(elements))) - pending)
    while stack and pending:
        box = elements[stack.pop()]
        near = {i for i in pending if touches(box, elements[i])}
        pending -= near
        stack.extend(near)
    return sorted(pending)


def indexed(path, err):
    rows = json.loads(path.read_bytes())
    result = {r["id"]: r for r in rows}
    if len(result) != len(rows):
        err(f"{path.name} contains duplicate serving IDs")
    return result


def check(err):
    import menu_meal_models
    import table_produce as art

    # This gap between the pie plate and rim falls between all the points
    # on the old sampling grid. Check both a visible slit and a sealed join.
    buried = menu_meal_models._buried
    left = ([0, 1, 0], [0.499, 2, 1])
    for edge, expected in ((0.501, False), (0.499, True)):
        if buried("up", [0, 0, 0], [1, 1, 1], [left, ([edge, 1, 0], [1, 2, 1])]) != expected:
            err("Meal face removal lost a narrow gap or kept a fully covered face")

    catalog = indexed(ROOT / "tools/food_servings_catalog.json", err)
    manifest = indexed(RES / "jugcraft/food_servings.json", err)
    if catalog.keys() != manifest.keys():
        err(f"Serving catalog and hitboxes differ for {sorted(catalog.keys() ^ manifest.keys())}")
    sculptures = art.IDS.keys() | art.COOKIES.keys() | art.SWEETS
    if len(sculptures) != len(art.IDS) + len(art.COOKIES) + len(art.SWEETS):
        err("A serving has multiple model definitions")
    if sculptures - catalog.keys():
        err(f"Unregistered tabletop art {sorted(sculptures - catalog.keys())}")

    for name in sorted(catalog.keys() & manifest.keys()):
        path = "food_serving/" + name.replace(":", "/") + ".json"
        try:
            model = json.loads((ASSETS / "models/block" / path).read_bytes())
            states = json.loads((ASSETS / "blockstates" / path).read_bytes())["variants"]
            for i, facing in enumerate(("north", "east", "south", "west")):
                variant = states["facing=" + facing]
                if variant["model"] != "jugcraft:block/" + path[:-5] or variant.get("y", 0) != 90 * i:
                    err(f"{name} has the wrong model or turn for {facing}")
            elements = model["elements"]
            low = [min(e["from"][i] for e in elements) for i in range(3)]
            high = [max(e["to"][i] for e in elements) for i in range(3)]
            if (
                low + high != manifest[name]["bounds"]
                or min(low) < -EPS
                or max(high) > 16 + EPS
                or abs(low[1]) > EPS
            ):
                err(f"{name} has inconsistent tabletop selection bounds")
            if name in art.IDS:
                expected = "jugcraft:block/" + art.IDS[name] + "_top"
                if model["textures"].get("food") != expected:
                    err(f"{name} should use its painted serving texture")
            # The contact test uses axis-aligned solids. The general art audit
            # handles rotated models and checks the UVs of all models.
            if name in sculptures and not any(e.get("rotation", {}).get("angle") for e in elements):
                loose = floating(elements)
                if loose:
                    err(f"{name} has disconnected serving parts {loose}")
        except (OSError, KeyError, ValueError, TypeError) as exc:
            err(f"{name} could not be checked ({exc})")
    return len(catalog)


if __name__ == "__main__":
    errors = []
    count = check(errors.append)
    if errors:
        raise SystemExit("\n".join(errors))
    print(f"Checked {count} tabletop servings")
