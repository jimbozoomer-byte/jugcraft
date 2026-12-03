"""Bakery counter staples from the owner's household, farming and cave foods."""

from functools import partial
from table_shapes import b, bead, disc, oval
from table_bakery import wedge


def pizza(meat, raw, slice_only):
    crust = "buttermilk" if raw else "pastry"
    cheese = "butter" if raw else "gold"
    if slice_only:
        out = wedge(crust, 1.5, 2.17) + wedge("sauce", 2.17, 2.43, end=11) + wedge(cheese, 2.43, 2.69, end=11)
        out.append(b(crust, 11, 4.35, 12, 11.65, 2.17, 3.24))
        spots = [(5.34, 8), (7.06, 7), (7.15, 9.33), (9.29, 5.96), (9.18, 8.08), (9.52, 10.06)]
    else:
        out = disc(crust, 8, 8, 4.73, 1.5, 2.17, 1.56)
        out += disc("sauce", 8, 8, 4.37, 2.17, 2.43, 1.59) + disc(cheese, 8, 8, 4.06, 2.43, 2.69, 1.41)
        for x, z, X, Z in [(3.27, 5, 3.63, 11), (12.37, 5, 12.73, 11), (5, 3.27, 11, 3.63), (5, 12.37, 11, 12.73)]:
            out.append(b(crust, x, z, X, Z, 2.17, 2.87))
        spots = [
            (5.43, 6.43),
            (7.3, 5.36),
            (9.71, 5.64),
            (8, 7.83),
            (10.58, 7.56),
            (5.53, 8.98),
            (10.11, 9.73),
            (7, 10.42),
            (8.87, 10.82),
        ]
    for i, (x, z) in enumerate(spots):
        if i % 3 == 0:
            out += disc("apple" if raw or not meat else "currant", x, z, 0.82, 2.69, 3.02, 0.25, solid=True)
            out.append(bead("suet" if meat else "butter", x - 0.21, z, 3.02, 0.34, 0.11))
        elif meat:
            out.append(b("ham" if raw else "bacon", x - 0.68, z - 0.39, x + 0.68, z + 0.39, 2.69, 3.08))
            out.append(bead("beef" if raw else "patty", x + 0.21, z + 0.75, 2.69, 0.62, 0.37))
        elif i % 3 == 1:
            out.extend(
                [
                    b("fern", x - 0.63, z - 0.66, x + 0.63, z - 0.26, 2.69, 2.96),
                    b("sprout", x + 0.23, z - 0.26, x + 0.63, z + 0.56, 2.69, 2.96),
                ]
            )
        else:
            out.extend(
                [bead("mushroom", x, z, 2.69, 1.12, 0.32), bead("onion", x + 0.41, z + 0.89, 2.69, 0.43, 0.25)]
            )
    return out


def bread(out, y, toasted):
    out += oval("crust" if toasted else "pastry", 4.27, 4.26, 11.73, 11.74, y, y + 0.86, 0.7, solid=True)
    out += oval("toast" if toasted else "buttermilk", 4.72, 4.69, 11.28, 11.31, y + 0.86, y + 1.04, 0.52)
    # The two shoulders flare beyond the straight sides of the tin.
    for x in (3.84, 11.73):
        out.append(b("pastry", x, 5, x + 0.43, 6.81, y, y + 0.81))


def sandwich(kind):
    out = []
    toasted = kind not in ("bread_slice", "cheese_sandwich")
    bread(out, 1.5, toasted)
    if kind in ("cheese_sandwich", "cheese_toastie"):
        out.extend(
            [b("gold", 4.37, 4.43, 11.63, 11.57, 2.54, 3.08), b("butter", 5.6, 11.57, 8.41, 11.96, 2.66, 2.97)]
        )
        bread(out, 3.08, toasted)
        if toasted:
            for x in (5.91, 7.76, 9.61):
                out.append(b("mocha", x, 5.7, x + 0.38, 10.3, 4.12, 4.26))
    elif "jam" in kind:
        glow = kind.startswith("glow")
        out += oval("jam" if glow else "currant", 5.14, 5.19, 10.86, 10.81, 2.54, 2.81, 0.78)
        for i, (x, z) in enumerate(
            [(6.37, 6.63), (8.24, 6.11), (9.61, 7.91), (7.28, 8.3), (8.73, 9.75), (6.12, 9.64)]
        ):
            out.append(
                bead(
                    ("gold" if i % 2 else "apricot") if glow else ("berry" if i % 2 else "cran"),
                    x,
                    z,
                    2.81,
                    0.96,
                    0.32,
                )
            )
    else:
        for x, z in [(5.5, 6.52), (7.77, 9.4), (9.6, 7.1)]:
            out.append(bead("mocha" if toasted else "short", x, z, 2.54, 0.5, 0.09))
    return out


def cheese():
    out = wedge("gold", 1.5, 4.61)
    for x, z, w in [(5.27, 8, 0.64), (7.43, 7, 1.16), (9.5, 9.37, 0.97), (10.91, 6.57, 0.81)]:
        out.append(bead("apricot", x, z, 4.61, w, 0.09))
    for x, z in [(7.28, 10.42), (9.4, 11.15), (11.07, 11.65)]:
        out.append(b("apricot", x, z, x + 0.67, z + 0.11, 2.67, 3.44))
    return out


def burger():
    out = []
    for mat, r, lo, hi in [
        ("bun", 3.53, 1.5, 2.45),
        ("patty", 3.88, 2.45, 3.38),
        ("leaf", 4.12, 3.38, 3.69),
        ("tomato", 3.43, 3.69, 4.04),
        ("bun", 3.85, 4.04, 5.27),
        ("pastry", 2.92, 5.27, 6.14),
    ]:
        out += disc(mat, 8, 8, r, lo, hi)
    for x, z in [(6.21, 7.22), (7.46, 9.54), (8.1, 6.28), (9.64, 8.59), (8.25, 8.04)]:
        out.append(b("kernel", x, z, x + 0.56, z + 0.24, 6.14, 6.28))
    return out


def egg(kind):
    if kind == "beast_boiled_emu_egg":
        return (
            disc("jade", 8, 8, 2.68, 1.5, 2.56)
            + disc("seafoam", 8, 8, 3.39, 2.56, 4.66)
            + disc("icing", 8, 8, 3.03, 4.66, 4.86)
            + disc("yolk", 8, 8, 1.66, 4.86, 5.27)
        )
    if kind == "wildlife_cooked_egg":
        out = []
        for x, z in [(5.74, 7.36), (10.24, 8.68)]:
            out += oval("sugar", x - 1.94, z - 2.63, x + 1.94, z + 2.63, 1.5, 2.79, 0.76)
            out += disc("yolk", x, z + 0.34, 1.21, 2.79, 3.06)
        return out
    out = oval("icing", 3.61, 4.63, 12.39, 11.37, 1.5, 1.98, 1.51)
    out += disc("yolk", 8.64, 7.86, 2.07, 1.98, 2.84) + disc("gold", 8.64, 7.86, 1.32, 2.84, 3.3)
    return out + [bead("buttermilk", 8.19, 8, 3.3, 0.51, 0.13)]


def ring():
    out = []
    for x, z, y, s in [(7.21, 7.24, 1.5, 1), (8.86, 8.74, 2.43, 0.89)]:
        for dx, dz, X, Z in [
            (-1.9, -3.33, 1.9, -2.11),
            (-1.9, 2.11, 1.9, 3.33),
            (-3.33, -1.9, -2.11, 1.9),
            (2.11, -1.9, 3.33, 1.9),
        ]:
            out.append(b("pastry", x + dx * s, z + dz * s, x + X * s, z + Z * s, y, y + 0.93))
        for dx in (-1.91, 1.91):
            for dz in (-1.91, 1.91):
                out.append(bead("crust", x + dx * s, z + dz * s, y, 1.21 * s, 0.93))
    return out


def spelunkie():
    out = oval("pastry", 3.6, 6.16, 12.43, 9.84, 1.5, 3.72, 0.63)
    out += [b("icing", 3.47, 6.92, 3.6, 9.08, 2.02, 3.21)]
    for x in (5.14, 7.62, 10.1):
        out.append(b("short", x, 6.54, x + 0.85, 9.46, 3.72, 4.12))
    return out


def pile(name):
    mat = {
        "household_sea_salt": "mallow",
        "household_wheat_flour": "buttermilk",
        "cavern_gingerbread_crumbs": "stone",
    }[name]
    out = disc(mat, 8.36, 7.24, 2.86, 1.5, 2.22) + disc(mat, 8.36, 7.24, 1.86, 2.22, 2.97)
    out.append(bead(mat, 8.36, 7.24, 2.97, 1.57, 0.57))
    for x, z, w in [
        (5, 9.4, 0.91),
        (6.28, 10.55, 1.08),
        (8.1, 11, 0.66),
        (10.68, 10.48, 0.76),
        (11.79, 8.43, 0.51),
    ]:
        out.append(bead(mat, x, z, 1.5, w, w * 0.57))
    return out


def install(serve, colors, sides):
    for style in ("meatlovers", "vegetable"):
        meat = style == "meatlovers"
        for stage in ("raw", "cooked"):
            serve(
                "jugcraft:household_" + stage + "_" + style + "_pizza",
                partial(pizza, meat, stage == "raw", False),
                "wood_plate",
            )
        serve("jugcraft:household_" + style + "_pizza_slice", partial(pizza, meat, False, True))
    for name in (
        "bread_slice",
        "toast",
        "cheese_sandwich",
        "cheese_toastie",
        "glow_berry_jam_toast",
        "sweet_berry_jam_toast",
    ):
        serve("jugcraft:household_" + name, partial(sandwich, name))
    for name in ("fried_egg", "wildlife_cooked_egg", "beast_boiled_emu_egg"):
        serve("jugcraft:" + name, partial(egg, name))
    for name in ("household_sea_salt", "household_wheat_flour", "cavern_gingerbread_crumbs"):
        serve("jugcraft:" + name, partial(pile, name))
    for name, func in [
        ("household_cheese", cheese),
        ("beast_kangaroo_burger", burger),
        ("jimta_onion_ring", ring),
        ("cavern_spelunkie", spelunkie),
    ]:
        serve("jugcraft:" + name, func)
