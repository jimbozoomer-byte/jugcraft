"""The butcher's board. Cut faces and fat seams follow the owner's farming,
wildlife, fauna, beasts and cave foods. Different cuts keep their own profiles.
"""

from functools import partial
from table_shapes import b, bead, disc, oval


def rashers(done):
    out = []
    for i, z in enumerate((5.53, 8, 10.47)):
        for j, (x, X) in enumerate([(3.88, 6.4), (6.4, 9.21), (9.21, 12.07)]):
            dz = 0.32 if (i + j) % 2 else 0
            y = 1.5 + (0.32 if j == 1 else 0)
            for mat, a, c in [
                (("bacon" if done else "ham"), -0.79, -0.04),
                (("kernel" if done else "suet"), -0.04, 0.34),
                (("sear" if done else "beef"), 0.34, 0.79),
            ]:
                out.append(b(mat, x, z + dz + a, X, z + dz + c, y, y + 0.56))
    return out


def chop(done):
    out = []
    for x, z, h in [(6.21, 5.91, 1.93), (7.82, 10.06, 2.39)]:
        out += oval("lamb" if done else "beef", x - 2.28, z - 1.86, x + 1.96, z + 1.86, 1.5, 1.5 + h, 0.64)
        out.extend(
            [
                b("bone", x + 1.96, z - 0.38, x + 4.01, z + 0.38, 2, 2.83),
                bead("bone", x + 4.12, z, 1.86, 1.05, 1.19),
                bead("bone", x + 0.88, z, 1.5 + h, 0.83, 0.17),
                b("sear" if done else "suet", x - 1.31, z - 1.21, x - 0.91, z + 1.21, 1.5 + h, 1.69 + h),
            ]
        )
    return out


def bird(turkey, done):
    mat = "chicken" if done else "raw_bird"
    out = oval(mat, 4.83, 4.16, 11.17, 10.09, 1.5, 4.29, 1.08)
    out += oval(mat, 5.45, 4.71, 10.55, 9.31, 4.29, 6.17 if turkey else 5.24, 0.86)
    for x in (5.42, 10.58):
        out += oval(mat, x - 1.31, 8.41, x + 1.31, 11.36, 1.5, 3.66, 0.58)
        out.extend(
            [b("bone", x - 0.34, 11.36, x + 0.34, 12.08, 2.31, 3.04), bead("bone", x, 12.29, 2.14, 1.09, 1.11)]
        )
    for x in (3.88, 11.17):
        out.append(b(mat, x, 5.76, x + 0.95, 8.04, 2.27, 3.77))
    if turkey:
        out.append(b("suet", 7.61, 5.34, 8.39, 8.28, 6.17, 6.31))
    elif done:
        for x in (6.31, 7.81, 9.31):
            out.append(b("roast", x, 5.93, x + 0.43, 8.31, 5.24, 5.38))
    return out


def leg(big, done):
    mat = "roast" if done else "raw_bird"
    r = 3.12 if big else 2.49
    out = oval(mat, 4, 8 - r, 9.65, 8 + r, 1.5, 4.11, 1)
    out += oval(mat, 4.64, 8 - r + 0.59, 8.89, 8 + r - 0.59, 4.11, 5.32 if big else 4.79, 0.67)
    out.extend([b(mat, 9.65, 6.99, 10.46, 9.01, 1.91, 3.57), b("bone", 10.46, 7.56, 12.03, 8.44, 2.36, 3.21)])
    for z in (7.49, 8.51):
        out.append(bead("bone", 12.15, z, 2.14, 0.99, 1.27))
    y = 5.32 if big else 4.79
    out.append(b("cap" if done else "suet", 5.4, 7.07, 6.14, 8.93, y, y + 0.18))
    return out


def mince():
    out = []
    for i, (x, z, y) in enumerate(
        [
            (5.6, 6.31, 1.5),
            (8, 6, 1.5),
            (10.4, 6.79, 1.5),
            (6.2, 9.37, 1.5),
            (8.62, 9, 1.5),
            (10.96, 9.52, 1.5),
            (7, 7.4, 2.76),
            (9.38, 8.07, 2.76),
        ]
    ):
        out.append(bead("beef", x, z, y, 2.21, 1.26))
        if i in (5, 6, 7):
            out.extend(
                [
                    bead("ham", x - 0.54, z, y + 1.26, 0.64, 0.27),
                    bead("suet", x + 0.39, z + 0.38, y + 1.26, 0.41, 0.19),
                ]
            )
    return out


def patty():
    out = disc("patty", 8, 8, 4, 1.5, 2.89)
    for x, r in [(5.34, 1.49), (6.97, 2.89), (8.64, 2.89), (10.33, 1.71)]:
        out.append(b("sear", x, 8 - r, x + 0.37, 8 + r, 2.89, 3.04))
    return out


def cuts(kind, done):
    mat = {"chicken": "chicken" if done else "raw_bird", "kangaroo": "lamb" if done else "beef", "turkey": "rice"}[
        kind
    ]
    seam = "roast" if done else "suet"
    out = []
    for x, z, y in (
        [(7.43, 6.27, 1.5), (8.54, 9.76, 1.5), (8, 8.09, 2.69)]
        if kind == "turkey"
        else [(7.17, 6.24, 1.5), (8.89, 9.78, 1.5)]
    ):
        out += oval(mat, x - 3.21, z - 1.49, x + 3.21, z + 1.49, y, y + 1.19, 0.61)
        out.append(b(seam, x - 2.51, z - 1.49, x + 2.51, z - 1.08, y + 1.19, y + 1.32))
        if kind != "turkey":
            for dx in (-1.18, 0.71):
                out.append(b(seam, x + dx, z - 0.7, x + dx + 0.38, z + 0.88, y + 1.19, y + 1.34))
    return out


def slab(kind, done):
    mat = "roast" if done else ("cran" if kind == "bush" else "beef")
    if kind == "fat":
        mat = "kernel"
    out = oval(mat, 3.84, 5.1, 11.51, 10.9, 1.5, 3.41, 1.14)
    if kind == "mammoth":
        out += oval(mat, 4.11, 5.31, 11.26, 10.69, 3.41, 5.29, 1)
        out += disc("bone", 7.54, 8, 1.09, 5.29, 5.49)
        out.append(bead("cap" if done else "ham", 7.54, 8, 5.49, 0.83, 0.13))
    elif kind == "fat":
        out.extend([bead("buttermilk", 7, 8, 3.41, 3.11, 1.17), bead("icing", 9.74, 7.53, 3.41, 1.79, 0.7)])
    else:
        out.append(b("sear" if done else "suet", 5.31, 5.1, 10.14, 5.78, 3.41, 3.58))
        for x in (5.6, 7.3, 9):
            out.append(b("sear" if done else "ham", x, 6.47, x + 0.41, 9.61, 3.41, 3.57))
    if kind in ("venison", "wild"):
        out.extend([b(mat, 11.51, 7.04, 12.39, 8.96, 1.72, 3.12), bead("bone", 10.43, 8, 3.41, 0.87, 0.21)])
        if kind == "wild":
            out.append(b("bone", 12.39, 7.72, 12.83, 8.28, 2.04, 2.81))
    return out


def tail(done):
    out = []
    mat = "cap" if done else "moss"
    for x, z, X, Z, h in [
        (3.87, 6, 6.58, 9.72, 3.77),
        (6.58, 7, 9, 10, 3.47),
        (9, 7.59, 11.18, 9.74, 3.11),
        (10.14, 6.01, 11.63, 7.59, 2.78),
        (9.41, 5.16, 10.74, 6.01, 2.41),
    ]:
        out.append(b(mat, x, z, X, Z, 1.5, h))
        out.append(bead("stone" if done else "pear", (x + X) / 2, (z + Z) / 2, h, 0.64, 0.23))
    out.append(b("kernel", 3.68, 6.72, 3.87, 9.08, 1.94, 3.21))
    return out


def ribs(done):
    mat = "roast" if done else "currant"
    out = oval(mat, 4.17, 5.36, 11.83, 10.64, 1.5, 3.92, 0.65)
    for i, x in enumerate((5.38, 7.11, 8.84, 10.57)):
        y = 2.42 + i * 0.13
        out.extend(
            [
                b("bone", x - 0.31, 4.04, x + 0.31, 5.36, y, y + 0.67),
                b("bone", x - 0.31, 10.64, x + 0.31, 11.96, y, y + 0.67),
                b("sear" if done else "beef", x - 0.46, 6.02, x + 0.46, 9.98, 3.92, 4.29 + i * 0.08),
            ]
        )
    return out


def mummy():
    out = oval("bacon", 3.47, 6.34, 12.53, 9.66, 1.5, 3.89, 0.77)
    for x in (4.4, 6, 7.58, 11):
        out.extend(
            [
                b("kernel", x, 6.21, x + 0.87, 9.79, 3.89, 4.16),
                b("kernel", x, 6.21, x + 0.87, 6.34, 1.55, 3.89),
                b("kernel", x, 9.66, x + 0.87, 9.79, 1.55, 3.89),
            ]
        )
    for z in (7.29, 8.71):
        out.extend([bead("icing", 9.73, z, 3.89, 0.81, 0.29), bead("pip", 9.84, z, 4.18, 0.37, 0.11)])
    return out


def morsel():
    return disc("beef", 9, 8, 2.28, 1.5, 3.58) + [
        b("bone", 5.37, 7.49, 6.72, 8.51, 2.03, 3.11),
        bead("bone", 5.1, 8, 1.86, 1.21, 1.42),
    ]


def grub():
    out = []
    for i, z in enumerate((7.4, 6.86, 6.76, 7.14, 7.69)):
        x = 4.48 + i * 1.41
        out.append(
            b(
                "kernel" if i == 4 else "buttermilk",
                x,
                z,
                x + 1.41,
                z + 1.97,
                1.5,
                2.48 + (0.51 if 0 < i < 4 else 0),
            )
        )
    return out


def nugget():
    # A breaded long-neck in profile with two short feet and an upturned tail.
    out = []
    for x, z, X, Z in [
        (5.63, 6.78, 10.44, 9.53),
        (9.12, 5.23, 10.44, 6.78),
        (9.12, 4.23, 12.22, 5.23),
        (5.72, 9.53, 7.17, 11.32),
        (8.89, 9.53, 10.33, 11.32),
        (4.17, 7.42, 5.63, 8.62),
        (3.51, 6.47, 4.17, 8.29),
    ]:
        out.append(b("pastry", x, z, X, Z, 1.5, 2.8))
    return out + [bead("cap", 10.88, 4.73, 2.8, 0.37, 0.13), bead("short", 7.33, 7.49, 2.8, 0.61, 0.14)]


def bat():
    out = [b("bark", 4.17, 5.38, 11.61, 6.62, 1.5, 2.87)]
    for i, h in enumerate((4, 2.68, 4.96, 2.47, 3.72)):
        x = 4.17 + i * 1.48
        out.append(b("mocha", x, 6.62, x + 1.48, 6.62 + h, 1.5, 2.47))
        if i % 2 == 0:
            out.append(b("bark", x + 0.19, 6.62, x + 0.58, 6.62 + h, 2.47, 2.77))
    return out


def spoiled(cold):
    mat, vein = ("deep", "ray") if cold else ("currant", "blush")
    out = oval(mat, 3.9, 5.36, 11.94, 10.64, 1.5, 3.37, 1.11)
    for i, x in enumerate((5.37, 7.61, 9.85)):
        out.append(b(vein, x, 6.17, x + 0.45, 9.28, 3.37, 3.57))
        out.append(bead("ice" if cold else "gold", x + 0.28, 8.03, 3.57, 0.57, 0.61 if cold else 0.15))
    return out


def eternal(done):
    out = oval("gold", 3.72, 5.11, 12.28, 10.89, 1.5, 2.91, 1.23)
    out += oval("lamb" if done else "beef", 4, 5.41, 12, 10.59, 2.91, 3.56, 1.18)
    for x in (5.72, 7.71, 9.7):
        out.append(b("sear" if done else "ham", x, 6.14, x + 0.41, 9.78, 3.56, 3.73))
    return out


def roast():
    out = oval("lamb", 4.06, 5.32, 10.67, 10.68, 1.5, 4.02, 1)
    out.append(b("bone", 10.67, 7.58, 12.29, 8.42, 2.29, 3.16))
    for x, z in [(5.36, 6.77), (7.08, 8.11), (8.95, 7.32), (8.54, 9.34)]:
        out.append(bead("herb", x, z, 4.02, 0.62, 0.27))
    for z in (6.13, 9.73):
        out.append(bead("potato", 11.47, z, 1.5, 1.61, 1.43))
    return out


def install(serve, colors, sides):
    def add(name, fn, *args):
        serve("jugcraft:" + name, partial(fn, *args), "wood_plate")

    for name, fn in [
        ("minced_beef", mince),
        ("beef_patty", patty),
        ("mummy_sausage", mummy),
        ("wildlife_morsel", morsel),
        ("beast_maggot", grub),
        ("cavern_dinosaur_nugget", nugget),
        ("forbidden_bat_wing", bat),
        ("herb_roasted_mutton", roast),
    ]:
        add(name, fn)
    add("raw_turkey", bird, True, False)
    add("turkey_slice", cuts, "turkey", True)
    add("wildlife_fat", slab, "fat", False)
    for done in (False, True):
        stage = "cooked_" if done else ""
        add(stage + "bacon", rashers, done)
        add(stage + "mutton_chops", chop, done)
        add("wildlife_" + stage + "lizard_tail", tail, done)
        add("beast_" + stage + "moose_ribs", ribs, done)
        add(stage + "chicken_cuts", cuts, "chicken", done)
        add("wildlife_" + stage + "duck", bird, False, done)
        add("wildlife_" + stage + "drumstick", leg, False, done)
        add("fauna_turkey_leg_" + ("cooked" if done else "raw"), leg, True, done)
        add("fauna_venison_" + ("cooked" if done else "raw"), slab, "venison", done)
        for name, kind in [("bushmeat", "bush"), ("mammoth_meat", "mammoth"), ("venison", "wild")]:
            add("wildlife_" + stage + name, slab, kind, done)
        add("beast_" + stage + "kangaroo_meat", cuts, "kangaroo", done)
    add("rotten_frozen_rotten_flesh", spoiled, True)
    add("rotten_magma_rotten_flesh", spoiled, False)
    add("jimta_eternal_steak", eternal, True)
    add("jimta_everlasting_beef", eternal, False)
