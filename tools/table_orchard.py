"""Orchard, garden and forest produce. Match the owner's farming fruit, the
four archfruit pods, cave seeds, coastal algae and wildlife orchard artwork.
"""

from functools import partial
from table_shapes import b, bead, disc, oval

COLORS = {
    "pear": "809523 afbe2b ccd846 e6ef79",
    "peach": "c64f33 e17849 f39b64 ffc28a",
    "aub": "39194b 57235e 78367d 99589b",
    "fern": "155121 226831 439138 75bc41",
    "moss": "393e0e 586317 838b27 a5aa37",
    "cran": "8b1120 b51a2b e03739 ff6662",
    "navy": "182245 26386d 425793 7888bc",
    "stone": "7d3921 a75525 c8763a ef9c52",
    "bark": "452511 68371c 8e5023 b7793d",
    "kernel": "bb8a52 d8ad72 f3cf8e ffe9b8",
    "purple": "472451 602856 873065 b24972",
    "frost": "363388 5256bc 7b95df b8e7ff",
}


def stalk(out, y, leaves="fern", length=1.43):
    out.extend(
        [
            b("stem", 7.71, 7.7, 8.29, 8.3, y, y + length),
            b(leaves, 8.29, 7.41, 10.02, 8.58, y + length - 0.7, y + length - 0.26),
        ]
    )
    return out


def fruit(name):
    mat = {
        "mango": "apricot",
        "pear": "pear",
        "peach": "peach",
        "orange": "blush",
        "lemon": "lemon",
        "plum": "aub",
        "persimmon": "blush",
        "tomato": "apple",
        "baobab_fruit": "moss",
        "cavern_darkened_apple": "coal",
    }[name]
    if name == "lemon":
        out = oval(mat, 4.4, 5, 11.6, 11, 1.5, 5.54, 1.18)
        out += oval(mat, 5.4, 5.82, 10.6, 10.18, 5.54, 6.42, 0.79)
        for x in (3.58, 11.6):
            out.append(b(mat, x, 7.16, x + 0.82, 8.84, 2.88, 4.23))
        return out
    if name == "baobab_fruit":
        out = oval(mat, 5.81, 5.95, 10.19, 10.05, 1.5, 7.63, 0.68)
        out += [b("moss", 6.65, 6.49, 9.35, 9.51, 7.63, 8.53), b("stem", 7.7, 7.71, 8.3, 8.29, 8.53, 10.28)]
        for x in (6.51, 8.91):
            out.append(b("kernel", x, 10.05, x + 0.38, 10.16, 2.42, 6.91))
        return out
    if name == "mango":
        out = disc(mat, 7.18, 8, 2.1, 1.5, 2.43) + disc(mat, 7.69, 8, 3.08, 2.43, 4.38)
        out += disc("blush", 8.3, 8, 3.21, 4.38, 6.12) + disc(mat, 8.44, 8, 2.22, 6.12, 6.93)
        return stalk(out, 6.93)
    if name == "peach":
        out = disc(mat, 8, 8, 2.76, 1.5, 2.29) + disc(mat, 8, 8, 3.57, 2.29, 3.79)
        for x, X, tone in [(4.5, 7.87, "peach"), (8.13, 11.5, "blush")]:
            out += oval(tone, x, 4.89, X, 11.11, 3.79, 6.11, 0.57)
            out.append(b(tone, x + 0.53, 6.1, X - 0.53, 9.9, 6.11, 6.76))
        return out
    r = {"pear": 3.14, "plum": 2.94, "tomato": 3.8}.get(name, 3.56)
    top = {"tomato": 4.36, "persimmon": 4.74, "plum": 5.74}.get(name, 5.31)
    out = disc(mat, 8, 8, r * 0.74, 1.5, 2.28) + disc(mat, 8, 8, r, 2.28, top)
    out += disc(mat, 8, 8, r * 0.78, top, top + 0.83)
    y = top + 0.83
    if name == "pear":
        out += disc(mat, 8, 8, 1.82, y, y + 1.57) + disc(mat, 8, 8, 1.28, y + 1.57, y + 2.21)
        return stalk(out, y + 2.21, "moss")
    if name in ("tomato", "persimmon"):
        out.append(b("fern", 5.7, 7.46, 10.3, 8.54, y, y + 0.32))
        for z in (5.77, 8.54):
            out.append(b("sprout", 7.45, z, 8.55, z + 1.69, y, y + 0.32))
        out.append(bead("fern", 8, 8, y + 0.32, 0.66, 0.72))
        if name == "tomato":
            out.append(b("peach", 6.27, 11.8, 7.11, 11.92, 3.55, 4.04))
        return out
    if name == "cavern_darkened_apple":
        for x, z, Y in [(6.74, 11.56, 3.32), (8.95, 11.56, 4.13), (7, 4.31, 4.23)]:
            out.append(b("wax", x, z, x + 0.61, z + 0.13, Y, Y + 0.62))
        return stalk(out, y, "coal")
    if name == "orange":
        return out + [bead("moss", 8, 8, y, 0.82, 0.35)]
    return stalk(out, y)


def banana(kind):
    out = []
    for x, X, lo, hi in [
        (3.57, 5.29, 2.39, 3.99),
        (5.29, 7.15, 1.64, 3.46),
        (7.15, 9.46, 1.5, 3.21),
        (9.46, 10.94, 1.89, 3.75),
        (10.94, 12.11, 2.82, 4.61),
    ]:
        out.append(b("lemon", x, 6.81, X, 9.19, lo, hi))
        out.append(b("butter", x, 7.2, X, 8.8, hi, hi + 0.28))
    out.extend([b("stem", 3.21, 7.54, 3.57, 8.46, 3.1, 3.73), bead("stem", 11.61, 8, 4.89, 0.64, 1.18)])
    if kind == "pocket":
        for x in (7.51, 8.63):
            out.append(b("pip", x, 9.19, x + 0.45, 9.3, 2.27, 2.78))
    if kind == "beast":
        out.append(b("sprout", 11.26, 7.65, 11.96, 8.35, 6.07, 6.42))
        for x, y in [(5.71, 1.99), (6.49, 2.45), (10, 2.85)]:
            out.append(b("cap", x, 9.19, x + 0.3, 9.33, y, y + 0.3))
    return out


def pod(name):
    if name == "bastion":
        out = disc("purple", 8, 8, 1.64, 1.5, 2.54) + disc("plum", 8, 8, 2.76, 2.54, 4.08)
        for x in (4.92, 8.14):
            out += oval("purple", x, 5.12, x + 2.94, 10.88, 4.08, 6.45, 0.62)
        out.append(b("rose", 6.26, 10.88, 6.82, 11, 4.87, 5.98))
        return out
    if name == "frostaya":
        out = disc("frost", 8, 8, 2, 1.5, 2.39) + disc("frost", 8, 8, 3.42, 2.39, 4.87)
        for x, z, h in [(6, 8, 2.71), (8, 6.44, 4.76), (9.97, 8, 3.41), (8, 9.17, 2.23)]:
            out.extend([bead("ice", x, z, 4.87, 1.23, h), bead("fizz", x, z, 4.87 + h, 0.53, 0.82)])
        return out
    hot = name == "bombegranate"
    out = disc("gold" if hot else "lime", 8, 8, 2.68, 1.5, 2.39)
    out += disc("apple" if hot else "sprout", 8, 8, 3.58, 2.39, 5.33)
    out += disc("blush" if hot else "currant", 8, 8, 2.71, 5.33, 6.02)
    for x, z in [(6.76, 7.32), (9.21, 7.32), (8, 9.27)]:
        out.append(bead("gold" if hot else "currant", x, z, 6.02, 0.86, 1.55 if hot else 0.69))
    return out


def prickly(done):
    out = disc("moss" if done else "purple", 8, 8, 3.21, 1.5, 3.1)
    out += disc("beet", 8, 8, 2.78, 3.1, 3.48 if done else 5.31)
    for i, (x, z) in enumerate([(6.41, 7), (7.06, 9.12), (8.34, 7.64), (9.59, 6.97), (9.24, 9.44)]):
        out.append(bead("pip" if done else "kernel", x, z, 3.48 if done else 5.31, 0.43, 0.21 + i * 0.04))
    return out


def cut(name):
    if name == "pumpkin_slice":
        out = []
        for x, X, lo in [
            (3.61, 5.22, 3.12),
            (5.22, 6.66, 2.21),
            (6.66, 9.56, 1.5),
            (9.56, 11.19, 2.21),
            (11.19, 12.48, 3.12),
        ]:
            out.extend(
                [b("blush", x, 6, X, 10, lo, lo + 0.62), b("pumpkin", x, 6.1, X, 9.9, lo + 0.62, lo + 1.74)]
            )
        return out
    if name == "ecology_coconut_slice":
        out = oval("bark", 4, 5.23, 12, 10.77, 1.5, 3.22)
        out += oval("icing", 4.39, 5.61, 11.61, 10.39, 3.22, 3.85)
        out += oval("glass", 5.59, 6.68, 10.41, 9.32, 3.85, 4.01, 0.48)
        return out
    out = []
    for i, z in enumerate((5.21, 8.58)):
        x = 4.26 + i * 0.6
        out += oval("apple", x, z, x + 6.71, z + 2.49, 1.5, 2.04, 0.69)
        out += oval("buttermilk", x + 0.16, z + 0.16, x + 6.55, z + 2.33, 2.04, 2.93, 0.64)
        out.append(bead("pip", x + 3.54, z + 1.17, 2.93, 0.51, 0.19))
    return out


def garden(name):
    if name in ("turnip", "radish"):
        mat = "sugar" if name == "turnip" else "cran"
        out = (
            [bead(mat, 8, 8, 1.5, 1.3, 0.97)]
            + disc(mat, 8, 8, 2.36, 2.47, 3.49)
            + disc(mat, 8, 8, 3.09, 3.49, 5.62)
        )
        out += disc("violet" if name == "turnip" else "berry", 8, 8, 2.43, 5.62, 6.34)
        for x, z, h in [(6.61, 8, 2.07), (8, 7.42, 3.15), (9.36, 8, 1.71)]:
            out.append(bead("fern", x, z, 6.34, 0.58, h))
            out.append(bead("sprout", x, z, 6.34 + h, 1.14, 0.66))
        return out
    if name == "corn":
        out = oval("sprout", 3.4, 6, 12.61, 10, 1.5, 2.57, 0.82)
        for i in range(7):
            x = 4.43 + i * 1.06
            for j in range(3):
                out.append(
                    bead(
                        "gold" if (i + 2 * j) % 4 else "butter",
                        x,
                        6.94 + j * 1.06,
                        2.57,
                        0.97,
                        1.08 if j == 1 else 0.71,
                    )
                )
        for z in (5.91, 9.6):
            out.append(b("fern", 3.77, z, 7.39, z + 0.49, 2.57, 3.77))
        return out
    if name == "baked_acorn_squash":
        out = disc("fern", 8, 8, 3.17, 1.5, 2.27) + disc("moss", 8, 8, 4.06, 2.27, 3.76)
        out += disc("pumpkin", 8, 8, 3.47, 3.76, 4.08) + disc("stone", 8, 8, 1.79, 4.08, 4.22)
        return out + [bead("butter", 8, 8, 4.22, 1.47, 0.49)]
    if name == "pepper":
        out = []
        for x, X, z, Z, h in [
            (3.74, 6.8, 5.91, 9.29, 2.89),
            (6.8, 9.31, 6.56, 9.3, 2.25),
            (9.31, 11.14, 7.42, 9.34, 1.57),
            (11.14, 12.56, 8.64, 9.74, 0.89),
        ]:
            out.append(b("apple", x, z, X, Z, 1.5, 1.5 + h))
        return out + [b("fern", 3.4, 6.61, 3.74, 8.74, 2.19, 3.91), bead("fern", 4.26, 7.44, 4.39, 0.65, 0.97)]
    if name == "witch_finger":
        out = [
            b("fern", 3.66, 6.82, 7.84, 9.18, 1.5, 3.66),
            b("sprout", 7.84, 7, 11.56, 9, 1.5, 3.31),
            b("kernel", 10.39, 7.51, 12.39, 8.49, 3.31, 3.61),
        ]
        return out + [bead("moss", 6.26, 8, 3.66, 0.62, 0.51)]
    egg = "eggplant" in name
    baked = name.startswith(("roasted", "grilled", "baked"))
    sweet = "potato" in name
    mat = (
        ("purple" if baked else "aub")
        if egg
        else "stone" if sweet else "peel" if name == "cucumber" else "moss" if baked else "fern"
    )
    r = 2.71 if egg else 2.05 if sweet else 1.53
    out = oval(mat, 3.89, 8 - r, 10.14, 8 + r, 1.5, 2.4 + r, 0.76)
    out.extend(
        [
            b(mat, 10.14, 6.82, 11.64, 9.18, 1.69, 3.67),
            b("bark" if sweet else "moss", 11.64, 7.58, 12.53, 8.42, 2.32, 3.09),
        ]
    )
    if baked and sweet:
        out.append(b("pumpkin", 4.79, 7.13, 9.54, 8.87, 2.4 + r, 2.73 + r))
        out.append(bead("butter", 7.46, 8, 2.73 + r, 1.22, 0.37))
    elif baked:
        for x in (5.26, 6.96, 8.66):
            out.append(b("sear", x, 8 - r + 0.42, x + 0.45, 8 + r - 0.42, 2.4 + r, 2.55 + r))
    elif not sweet:
        out.append(b("violet" if egg else "sprout", 5, 7.16, 8.48, 7.64, 2.4 + r, 2.54 + r))
    return out


def greens(name):
    if name == "beast_gongylidia":
        out = disc("kernel", 8, 8, 2.5, 1.5, 2.21)
        for x, z, h in [(6.53, 8, 2.25), (8, 6.65, 3.46), (9.48, 8, 1.61), (8, 9.35, 2.87)]:
            out.extend([bead("sugar", x, z, 2.21, 0.52, h), bead("icing", x, z, 2.21 + h, 1.21, 0.67)])
        return out
    if name in ("cabbage", "lettuce"):
        mat = "pear" if name == "lettuce" else "sprout"
        out = disc("pith", 8, 8, 2.7, 1.5, 2.33) + disc(mat, 8, 8, 3.61, 2.33, 5.19)
        out += disc("pith", 8, 8, 2.41, 5.19, 6.04)
        for x, z, X, Z, h in [
            (4, 6.01, 4.39, 9.99, 4.97),
            (11.61, 6.01, 12, 9.99, 5.88),
            (6.01, 3.91, 9.99, 4.39, 5.64),
            (6.01, 11.61, 9.99, 12.09, 4.43),
        ]:
            out.append(b("peel", x, z, X, Z, 2.53, h))
        out.extend([b(mat, 6.25, 6.59, 7.66, 9.48, 6.04, 6.41), b(mat, 8.02, 6.21, 9.65, 8.95, 6.04, 6.58)])
        return out
    if name == "cabbage_leaf":
        return oval("sprout", 5.42, 4.9, 12.17, 11.1, 1.5, 2.09, 1.13) + [
            b("pith", 3.74, 7.54, 10.31, 8.46, 2.09, 2.42),
            b("pear", 6.81, 5.48, 10.71, 6.51, 2.09, 2.62),
            b("pear", 6.81, 9.49, 10.71, 10.52, 2.09, 2.62),
        ]
    out = []
    for i, (x, z, y) in enumerate([(6.11, 6.33, 1.5), (9.7, 7.31, 1.5), (7.21, 9.45, 2.13)]):
        mat = ("moss", "fern", "peel")[i] if name == "aquatic_algae" else ("fern", "peel", "fern")[i]
        out += oval(mat, x - 1.58, z - 1.71, x + 1.58, z + 1.72, y, y + 0.63, 0.62)
        out.append(b("sprout", x - 0.25, z - 0.91, x + 0.25, z + 2.36, y + 0.63, y + 0.88))
    return out


def fungi(name):
    out = []
    for x, z, s in [(6.1, 6.54, 1.03), (10.01, 7.02, 0.91), (7.96, 10.14, 0.78)]:
        if name == "fried_puffball":
            out += disc("pastry", x, z, 1.72 * s, 1.5, 2.22) + disc("kernel", x, z, 1.39 * s, 2.22, 2.81)
            out.append(bead("herb", x - 0.19, z, 2.81, 0.51, 0.24))
        elif name == "herb_roasted_potatoes":
            out += disc("roast", x, z, 1.76 * s, 1.5, 2.16) + disc("potato", x, z, 1.71 * s, 2.16, 3.31)
            out += [
                bead("herb", x - 0.48, z, 3.31, 0.54, 0.23),
                bead("sprout", x + 0.45, z + 0.31, 3.31, 0.41, 0.17),
            ]
        else:
            orange = name == "sauteed_chanterelles"
            y = 1.5 + s * 1.48
            out.append(bead("buttermilk" if orange else "kernel", x, z, 1.5, 1.17 * s, y - 1.5))
            out += disc("apricot" if orange else "cap", x, z, 1.75 * s, y, y + 0.69)
            out += disc("crust" if orange else "mocha", x, z, 1.08 * s, y + 0.69, y + (0.82 if orange else 1.32))
    return out


def strawberry():
    out = disc("berry", 8, 8, 1.27, 1.5, 2.31) + disc("cran", 8, 8, 2.28, 2.31, 3.69)
    out += disc("berry", 8, 8, 3.02, 3.69, 5.46) + disc("cran", 8, 8, 2.43, 5.46, 6.06)
    for x, z, y in [
        (7, 10.28, 2.93),
        (8.72, 10.28, 2.59),
        (6.52, 11.02, 4.79),
        (7.82, 11.02, 4.09),
        (9.09, 11.02, 4.83),
    ]:
        out.append(b("butter", x, z, x + 0.31, z + 0.11, y, y + 0.36))
    out.extend(
        [
            b("fern", 5.53, 7.49, 10.47, 8.51, 6.06, 6.42),
            b("sprout", 7.51, 5.88, 8.49, 10.12, 6.42, 6.67),
            bead("fern", 8, 8, 6.67, 0.53, 0.84),
        ]
    )
    return out


BERRIES = {
    "yew_arils": "currant",
    "juniper_berries": "navy",
    "olives": "plum",
    "sea_grapes": "purple",
    "haws": "cran",
    "rowan_berries": "blush",
    "elderberries": "aub",
    "cranberries": "cran",
    "blueberries": "navy",
    "nouveau_sourceberry_bush": "source",
}


def cluster(name):
    mat = BERRIES[name]
    out = []
    branch = name in (
        "juniper_berries",
        "haws",
        "rowan_berries",
        "elderberries",
        "sea_grapes",
        "nouveau_sourceberry_bush",
    )
    positions = [(5.8, 7.42), (8.21, 6.85), (10.59, 7.54), (7.04, 9.79), (9.32, 10.03)]
    if name == "sea_grapes":
        positions += [(8.01, 11.97)]
    for i, (x, z) in enumerate(positions):
        y = 3.03 + 0.17 * (i % 3)
        out += disc(mat, x, z, 1.06, 1.5, y, 0.35)
        out.append(bead("pip" if name in ("yew_arils", "olives", "blueberries") else mat, x, z, y, 0.57, 0.16))
        if not branch:
            out.append(bead("ice" if mat == "navy" else "rose", x - 0.56, z - 0.34, y, 0.32, 0.11))
    if branch:
        out.extend([b("stem", 7.91, 4.31, 8.43, 6.02, 1.5, 2.22), b("stem", 6.12, 6.02, 10.42, 6.51, 1.5, 2.21)])
        if name not in ("juniper_berries", "haws"):
            out.extend(
                [b("fern", 5.94, 4.39, 7.91, 5.62, 1.64, 2.47), b("sprout", 8.43, 4.64, 10.61, 5.83, 1.64, 2.69)]
            )
    if name in ("blueberries", "nouveau_sourceberry_bush"):
        out += disc(mat, 8.21, 6.85, 1.02, 3.36, 4.89)
        out.append(bead("pip" if mat == "navy" else "magic", 8.21, 6.85, 4.89, 0.54, 0.19))
    return out


def nuts(name):
    if name == "peas":
        out = oval("peel", 3.76, 6.27, 12.24, 9.73, 1.5, 2.22, 0.86)
        for i in range(4):
            out.append(bead("sprout", 5.21 + i * 1.86, 8, 2.22, 1.56, 1.26))
        return out + [b("fern", 4.87, 6.24, 11.13, 6.73, 2.22, 3.13)]
    out = []
    if name in (
        "roasted_sunflower_seeds",
        "roasted_pumpkin_seeds",
        "pine_nuts",
        "roasted_pine_nuts",
        "cavern_pine_nuts",
    ):
        mat = {
            "roasted_sunflower_seeds": "pip",
            "roasted_pumpkin_seeds": "kernel",
            "pine_nuts": "buttermilk",
            "roasted_pine_nuts": "mocha",
            "cavern_pine_nuts": "bark",
        }[name]
        for i, (x, z) in enumerate(
            [
                (5, 7),
                (6.87, 5.87),
                (8.83, 6.27),
                (10.97, 7.1),
                (6.18, 9.44),
                (8.02, 8.77),
                (10.06, 9.61),
                (8.57, 11.33),
            ]
        ):
            w = 1.31 if name == "roasted_pumpkin_seeds" else 0.87
            out += [
                b(mat, x - w / 2, z - 0.86, x + w / 2, z + 0.86, 1.5, 2.21),
                b("kernel" if i % 3 else "short", x - 0.16, z - 0.49, x + 0.16, z + 0.49, 2.21, 2.37),
            ]
        return out
    for i, (x, z) in enumerate([(5.91, 6.89), (10.08, 6.53), (8.29, 10.19)]):
        if name in ("roasted_walnuts", "ecology_walnut"):
            mat = "kernel" if name.startswith("roasted") else "bark"
            out += disc("mocha", x, z, 1.62, 1.5, 2.44)
            for dx in (-1.32, 0.15):
                out.append(b(mat, x + dx, z - 1.14, x + dx + 1.17, z + 1.14, 2.44, 3.46))
                out.append(bead(mat, x + dx + 0.58, z + (0.4 if i % 2 else -0.4), 3.46, 0.94, 0.31))
        elif name == "dates":
            out += oval("bark", x - 1.04, z - 1.61, x + 1.04, z + 1.61, 1.5, 3.28, 0.41)
            out.append(b("stone", x - 0.28, z - 0.94, x + 0.16, z + 0.97, 3.28, 3.46))
        else:
            out += disc("bark", x, z, 1.42, 1.5, 3)
            acorn = name == "roasted_acorns"
            out += disc("cap" if acorn else "kernel", x, z, 1.55 if acorn else 1.07, 3, 3.62)
            out.append(bead("stem" if acorn else "short", x, z, 3.62, 0.56, 0.57))
    return out


def install(serve, colors, sides):
    colors.update(COLORS)
    sides.update({m: ("22322121", "21212112") for m in ("pear", "fern", "moss", "navy", "purple", "cran", "aub")})

    def batch(func, names):
        for name in names.split():
            serve("jugcraft:" + name, partial(func, name), "wood_plate")

    batch(fruit, "mango pear peach orange lemon plum persimmon tomato baobab_fruit cavern_darkened_apple")
    batch(cut, "pumpkin_slice ecology_coconut_slice grove_apple_slice")
    batch(
        garden,
        "pepper turnip radish corn baked_acorn_squash cucumber zucchini eggplant roasted_eggplant "
        "grilled_zucchini sweet_potato baked_sweet_potato witch_finger",
    )
    batch(greens, "lettuce cabbage cabbage_leaf spinach aquatic_algae beast_gongylidia")
    batch(fungi, "roasted_porcini sauteed_chanterelles fried_puffball herb_roasted_potatoes")
    batch(cluster, " ".join(BERRIES))
    batch(
        nuts,
        "peas roasted_walnuts ecology_walnut roasted_acorns dates roasted_chestnuts roasted_sunflower_seeds "
        "roasted_pumpkin_seeds pine_nuts roasted_pine_nuts cavern_pine_nuts",
    )
    serve("jugcraft:strawberry", strawberry)
    for name in ("banana", "pocket_banana", "beast_banana"):
        serve("jugcraft:" + name, partial(banana, name.split("_")[0]))
    for name in ("bastion", "bombegranate", "frostaya", "mendosteen"):
        serve("jugcraft:nouveau_" + name + "_pod", partial(pod, name))
    for done in (False, True):
        serve("jugcraft:ecology_" + ("cooked_" if done else "") + "prickly_pear", partial(prickly, done))
