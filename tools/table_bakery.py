"""The pastry case. A cut face shows the recipe even from the far side of a table.

The owner's farming slices, mooncakes and buns guide the icing, fillings and
garnishes. Build the cross sections independently of the inventory sprites.
"""

from functools import partial
from table_shapes import b, bead, disc, oval

COLORS = {
    "pastry": "b76a29 d58936 f0ae51 ffd781",
    "short": "ad753a deaa61 f1c577 ffe5ac",
    "icing": "cebbab e9d6c1 fff0de fffffb",
    "sponge": "a25523 c97835 e79947 fcd17d",
    "velvet": "89152a b61a2d d93137 fa5756",
    "ganache": "441e19 592722 7d3927 9e5242",
    "mocha": "65361e 89532c ac7041 d99864",
    "buttermilk": "d29d59 e6bc7a f6d394 ffeabc",
    "blue": "312055 4a398b 6152b5 9692e1",
    "lemon": "cc8819 ecb51f ffd940 fff48c",
    "rose": "c86284 e998b3 ffbed4 ffe4e6",
    "ice": "73b9db 9fd7f1 c5eafa eaffff",
    "apricot": "be5e2d e88637 f9a848 ffc974",
    "currant": "701221 95152c b61c39 e84148",
    "bean": "652433 852a32 a33833 c65141",
    "source": "7123a1 9429c0 c034df fa83ff",
}
# Each strip runs from the tip toward the back of a generous slice.
CUT = ((3.45, 5, 1), (5, 6.7, 1.72), (6.7, 8.45, 2.42), (8.45, 10.26, 3.15), (10.26, 12, 3.65))


def wedge(mat, lo, hi, *, end=12, solid=False):
    return [b(mat, x, 8 - r, min(X, end), 8 + r, lo, hi, solid=solid) for x, X, r in CUT if x < end]


def swirl(out, x, z, y, mat="icing", size=1):
    out.extend(
        [
            bead(mat, x, z, y, 1.82 * size, 0.47),
            bead(mat, x + 0.12, z, y + 0.47, 1.21 * size, 0.52),
            bead(mat, x - 0.04, z + 0.12, y + 0.99, 0.61 * size, 0.42),
        ]
    )


def lattice(out, y):
    # Raised cross strips stop short of the crimped back. Break at each crossing.
    for x, r in [(5.76, 1.64), (8, 2.36), (10, 3.02)]:
        out.append(b("pastry", x - 0.3, 8 - r, x + 0.3, 8 + r, y, y + 0.26, solid=True))
    for z, start in [(6.5, 5.2), (8, 3.55), (9.5, 5.2)]:
        out.append(b("short", start, z - 0.27, 10.96, z + 0.27, y + 0.26, y + 0.48, solid=True))


PIES = {
    "apple_pie": ("apricot", "lattice"),
    "pumpkin_cream_pie": ("pumpkin", "cream"),
    "cranberry_pie": ("currant", "berries"),
    "sweet_potato_pie": ("carrot", "pecan"),
    "chestnut_pie": ("mocha", "nuts"),
    "chocolate_pie": ("ganache", "chocolate"),
    "peach_pie": ("apricot", "fan"),
    "lemon_meringue_pie": ("lemon", "peaks"),
    "strawberry_pie": ("berry", "lattice"),
    "blueberry_tart": ("blue", "berries"),
    "plum_pie": ("plum", "fan"),
    "banoffee_pie": ("maple", "banana"),
    "sweet_berry_tart": ("currant", "mixed"),
    "lemon_tart": ("lemon", "zest"),
    "whipped_pumpkin_pie": ("pumpkin", "ribbon"),
    "pork_pie": ("ham", "lid"),
    "strawberry_tart": ("rose", "strawberry"),
    "coffee_tart": ("mocha", "beans"),
    "persimmon_pie": ("blush", "fan"),
    "pumpkin_pie": ("pumpkin", "plain"),
    "ecology_maple_pie": ("maple", "leaf"),
}


def pie(fill, style):
    y = 3.26 if style not in ("mixed", "zest", "strawberry", "beans", "berries") else 2.89
    out = wedge("short", 1.5, 1.94, solid=True) + wedge(fill, 1.94, y, end=11.02)
    out.append(b("pastry", 11.02, 4.35, 12, 11.65, 1.94, y + 0.35))
    for i in range(5):
        z = 4.5 + 1.47 * i
        out.append(b("short", 10.86, z, 12.25, z + 0.91, y + 0.35, y + 0.63, solid=True))
    if style == "lattice":
        lattice(out, y)
    elif style in ("cream", "ribbon", "chocolate", "banana", "beans", "zest"):
        if style != "zest":
            out += wedge("icing" if style != "beans" else "buttermilk", y, y + 0.37, end=11.02)
            y += 0.37
        if style == "ribbon":
            for x, z, s in [(5.1, 8, 0.57), (6.8, 8, 0.8), (8.8, 8, 1.06)]:
                swirl(out, x, z, y, size=s)
        elif style == "banana":
            for x, z in [(5.5, 8), (7.6, 7.16), (8, 9.16), (9.74, 7.95)]:
                out += disc("buttermilk", x, z, 0.86, y, y + 0.31, solid=True)
                out.append(bead("mocha", x, z, y + 0.31, 0.36, 0.12))
        elif style == "beans":
            for x, z in [(5.6, 8), (8, 6.8), (9.3, 9.1)]:
                for dx in (-0.52, 0.08):
                    out.append(b("ganache", x + dx, z - 0.65, x + dx + 0.43, z + 0.65, y, y + 0.42))
        else:
            swirl(out, 9, 8, y)
            for x, z in [(5.2, 8), (6.8, 7.35), (7.16, 8.86)]:
                out.append(
                    bead({"cream": "mocha", "chocolate": "ganache", "zest": "gold"}[style], x, z, y, 0.68, 0.25)
                )
    elif style == "peaks":
        for x, z, s in [
            (4.8, 8, 0.68),
            (6.55, 7.39, 0.82),
            (6.55, 8.99, 0.78),
            (8.64, 6, 0.94),
            (8.77, 8, 1.11),
            (8.64, 10, 0.94),
            (10.38, 7, 0.64),
            (10.38, 9, 0.64),
        ]:
            swirl(out, x, z, y, size=s)
    elif style in ("berries", "mixed", "strawberry", "nuts"):
        for i, (x, z) in enumerate(
            [
                (5.16, 8),
                (6.81, 7.1),
                (7.06, 9),
                (8.61, 6),
                (8.62, 8.08),
                (8.8, 10.13),
                (10.09, 7.06),
                (10.09, 9.21),
            ]
        ):
            fruit = {"strawberry": "berry", "mixed": ("berry", "blue", "currant")[i % 3], "nuts": "cap"}.get(
                style, fill
            )
            h = 0.61 + 0.16 * (i % 3)
            out.append(bead(fruit, x, z, y, 1.35, h))
            out.append(
                bead(
                    (
                        "sprout"
                        if style == "strawberry" and i % 2
                        else "short" if style == "nuts" else "icing" if i % 3 == 0 else fruit
                    ),
                    x - 0.16,
                    z,
                    y + h,
                    0.46,
                    0.18,
                )
            )
    elif style == "fan":
        for i, (x, r) in enumerate([(5.2, 0.9), (6.54, 1.57), (7.88, 2.14), (9.22, 2.78)]):
            out.append(b(fill, x, 8 - r, x + 1.09, 8 + r, y, y + 0.43 + i * 0.09, solid=True))
            out.append(
                b(
                    "plum" if fill == "plum" else "short",
                    x,
                    8 - r,
                    x + 0.25,
                    8 + r,
                    y + 0.43 + i * 0.09,
                    y + 0.59 + i * 0.09,
                )
            )
        out.append(bead("sprout", 9.66, 8, y + 0.7, 0.72, 0.35))
    elif style == "pecan":
        for x, z in [(5.5, 8), (7.7, 7), (7.7, 9), (9.71, 6.5), (9.71, 8), (9.71, 9.5)]:
            out.append(b("cap", x - 0.7, z - 0.45, x + 0.7, z + 0.45, y, y + 0.4))
            out.append(b("short", x - 0.46, z - 0.12, x + 0.39, z + 0.12, y + 0.4, y + 0.55))
    elif style == "lid":
        out += wedge("pastry", y, y + 0.5, end=11.02)
        for z in (7, 8, 9):
            out.append(b("stem", 7.5, z, 9.1, z + 0.25, y + 0.5, y + 0.61))
    elif style == "leaf":
        out.extend(
            [
                b("apricot", 6, 7.4, 10, 8.6, y, y + 0.21),
                b("apricot", 7, 6.2, 9.2, 7.4, y, y + 0.21),
                b("apricot", 7, 8.6, 9.2, 9.8, y, y + 0.21),
                b("stem", 5.17, 7.82, 6, 8.18, y, y + 0.18),
            ]
        )
    elif style == "plain":
        swirl(out, 9, 8, y, size=0.85)
    return out


CAKES = {
    "sweet_berry_cheesecake": ("buttermilk", "currant", "berry"),
    "carrot_cake": ("sponge", "icing", "carrot"),
    "birthday_cake": ("rose", "ice", "sprinkles"),
    "ice_cream_cake": ("ganache", "rose", "scoop"),
    "red_velvet_cake": ("velvet", "icing", "crumbs"),
    "cheesecake": ("buttermilk", "icing", "lemon"),
    "coffee_cake": ("mocha", "short", "streusel"),
    "apple_cake": ("sponge", "icing", "apple"),
    "pumpkin_layer_cake": ("pumpkin", "ganache", "seed"),
    "cake": ("sponge", "icing", "cherry"),
}


def cake(sponge, icing, top):
    if sponge == "buttermilk":
        out = wedge("short", 1.5, 1.92, solid=True) + wedge(sponge, 1.92, 4.08)
        y = 4.08
    else:
        out = wedge(sponge, 1.5, 2.81) + wedge(icing, 2.81, 3.31) + wedge(sponge, 3.31, 4.62)
        y = 4.62
    out += wedge(icing, y, y + 0.52)
    out.append(b(icing, 12, 4.35, 12.38, 11.65, 1.72, y + 0.52))
    y += 0.52
    if top in ("cherry", "berry", "apple", "lemon", "scoop"):
        swirl(out, 9.3, 8, y, "mocha" if top == "scoop" else "icing", 1.28)
        if top == "apple":
            out += [b("peel", 5.6, 7, 6.1, 9, y, y + 0.8), b("pith", 6.1, 7, 7.43, 9, y, y + 0.8)]
        elif top == "lemon":
            out += [b("lemon", 5.3, 7, 7.21, 9, y, y + 0.27), bead("buttermilk", 6.26, 8, y + 0.27, 1.26, 0.16)]
        else:
            for x, z in [(5.48, 8), (7.16, 7.12), (7.16, 9.13), (10.59, 6), (10.57, 10)]:
                out.append(
                    bead("ganache" if top == "scoop" else "berry", x, z, y, 1.1, 0.64 if top == "berry" else 0.29)
                )
    elif top == "carrot":
        out += [
            b("carrot", 6, 7.6, 7.5, 8.4, y, y + 0.32),
            b("carrot", 7.5, 7.13, 9.5, 8.87, y, y + 0.67),
            b("sprout", 9.5, 7, 10.9, 7.76, y, y + 0.45),
            b("herb", 9.5, 8.24, 11, 9.16, y, y + 0.42),
        ]
    else:
        for i, (x, z) in enumerate(
            [
                (4.8, 8),
                (6.33, 7.2),
                (6.52, 8.95),
                (8, 6.4),
                (8, 8.6),
                (10, 5.7),
                (10, 10.16),
                (11.33, 7.55),
                (9.84, 8.19),
            ]
        ):
            mat = {
                "sprinkles": ("berry", "rose", "lemon", "blue")[i % 4],
                "seed": "sprout",
                "streusel": ("pastry", "mocha")[i % 2],
                "crumbs": "velvet",
            }[top]
            w = 0.63 if top == "sprinkles" else 0.77 + 0.22 * (i % 2)
            out.append(
                b(mat, x - w / 2, z - 0.23, x + w / 2, z + 0.23 + (i % 2) * 0.25, y, y + 0.18 + (i % 3) * 0.12)
            )
    return out


# Five fillings are visible through the cut, with a different relief on each lid.
STAMPS = {
    "osmanthus": ("lemon", (".#.", "#.#", ".#.")),
    "red_bean": ("bean", ("##.", "#.#", ".##")),
    "walnut": ("mocha", ("#.#", "###", "#.#")),
    "chestnut": ("stem", (".#.", "###", "...")),
    "pumpkin": ("pumpkin", ("..#", "###", "###")),
}


def mooncake(name):
    filling, stamp = STAMPS[name]
    # A quarter cut out and pulled toward the diner exposes both filling bands.
    out = []
    for x, z, X, Z, cut in [
        (3.7, 3.7, 11.65, 7.82, 0.53),
        (3.7, 7.82, 7.83, 11.65, 0.38),
        (8.83, 8.84, 12.61, 12, 0.33),
    ]:
        out += oval("pastry", x, z, X, Z, 1.5, 1.97, cut, solid=True)
        out += oval("sponge", x, z, X, Z, 3.72, 4.14, cut, solid=True)
        out.append(b(filling, x + 0.41, z + 0.25, X - 0.41, Z, 1.97, 3.72))
        out.append(b("pastry", x + 0.41, z, X - 0.41, z + 0.25, 1.97, 3.72))
        for side in (x, X - 0.41):
            out.append(b("pastry", side, z + 0.28, side + 0.41, Z - 0.28, 1.97, 3.72))
    for ix, row in enumerate(stamp):
        for iz, bit in enumerate(row):
            if bit == "#":
                out.append(bead(filling, 6.69 + ix * 1.04, 5.1 + iz * 0.98, 4.14, 0.81, 0.29))
    for x, z in [
        (4.42, 5),
        (4.42, 7),
        (4.42, 9),
        (4.42, 11),
        (6.24, 10.94),
        (10.92, 5),
        (10.92, 7),
        (9.48, 11.32),
        (11.1, 11.32),
        (11.95, 9.62),
    ]:
        out.append(bead("short", x, z, 4.14, 0.86, 0.35))
    return out


def bread(name):
    if name == "pumpkin_bread":
        out = [
            b("pastry", 4, 5.4, 12, 10.6, 1.5, 4.34),
            b("sponge", 4.27, 5.04, 12.29, 10.96, 4.34, 5.12),
            b("crust", 4.63, 5.74, 11.87, 10.26, 5.12, 5.58),
        ]
        for x, z in [(6, 7), (7.63, 8.74), (8.86, 7.65), (10.1, 9.14)]:
            out.append(bead("sprout", x, z, 5.58, 0.67, 0.19))
        for z, y in [(6.6, 2.3), (8.44, 3.1), (9.3, 2.1)]:
            out.append(b("cap", 3.89, z, 4, z + 0.46, y, y + 0.48))
        return out
    dough = name == "household_dough"
    mat = "buttermilk" if dough else "pastry"
    out = disc(mat, 8, 8, 3.48, 1.5, 2.14) + disc(mat, 8, 8, 4.19, 2.14, 3.5)
    out += disc(mat if dough else "sponge", 8, 8, 3.43, 3.5, 4.19)
    if name == "soul_cake":
        for x in (5.2, 8.25):
            for z in (5.2, 8.25):
                out.append(bead("short", x + 1.28, z + 1.28, 4.19, 2.56, 0.32))
                out.append(bead("currant", x + 1.28, z + 1.28, 4.51, 0.65, 0.32))
    elif name == "pan_de_muerto":
        for x, z, X, Z in [
            (4.8, 7.58, 7, 8.42),
            (9, 7.58, 11.2, 8.42),
            (7.58, 4.8, 8.42, 7),
            (7.58, 9, 8.42, 11.2),
        ]:
            out.append(b("short", x, z, X, Z, 4.19, 4.61))
            for dx, dz in ([(0, -0.37), (0, 0.37)] if X - x > Z - z else [(-0.37, 0), (0.37, 0)]):
                out.append(
                    bead(
                        "buttermilk",
                        8 + dx if dx else (5 if x < 7 else 11),
                        8 + dz if dz else (5 if z < 7 else 11),
                        4.61,
                        0.62,
                        0.43,
                    )
                )
        out += disc("pastry", 8, 8, 1, 4.19, 5.27)
    elif name == "barley_bread":
        for x in (5.2, 7.55, 9.9):
            out.extend(
                [b("short", x, 6, x + 0.63, 8, 4.19, 4.49), b("short", x + 0.5, 8, x + 1.13, 9.89, 4.19, 4.49)]
            )
    else:
        out += disc("buttermilk", 8, 8, 2.46, 4.19, 4.68)
        for x, z in [(7, 8), (8.2, 7), (9, 8.7)]:
            out.append(bead("icing", x, z, 4.68, 0.52, 0.11))
    return out


def whole(source):
    out = disc("short", 8, 8, 4.07, 1.5, 2.06)
    out += disc("source" if source else "pumpkin", 8, 8, 4.48, 2.06, 3.08)
    for x, z, X, Z in [
        (3.38, 5.35, 4.42, 10.65),
        (11.58, 5.35, 12.62, 10.65),
        (5.35, 3.38, 10.65, 4.42),
        (5.35, 11.58, 10.65, 12.62),
    ]:
        out.append(b("pastry", x, z, X, Z, 3.08, 3.62))
    for x in (4.9, 11.1):
        for z in (4.9, 11.1):
            out.append(bead("short", x, z, 3.08, 1.41, 0.67))
    if source:
        for x, z in [(6, 6), (8.23, 5.59), (10, 7.01), (9.48, 9.17), (7.46, 10.04), (5.68, 8.5), (7.84, 7.68)]:
            out.append(bead("magic", x, z, 3.08, 1.33, 0.43))
            out.append(bead("source", x - 0.19, z, 3.51, 0.65, 0.29))
    else:
        swirl(out, 8, 8, 3.08, size=1.4)
        for x, z in [(6.2, 6.8), (9.9, 7.6), (7.6, 10.21)]:
            out.append(bead("butter", x, z, 3.08, 0.72, 0.17))
    return out


def roll():
    out = disc("pastry", 8, 8, 3.57, 1.5, 2.04) + disc("sponge", 8, 8, 3.97, 2.04, 3.92)
    for x, z, X, Z in [
        (5.4, 5.43, 10, 6.1),
        (10, 5.43, 10.63, 10.5),
        (6.12, 9.9, 10, 10.5),
        (5.48, 7.12, 6.12, 10.5),
        (6.12, 7.12, 8.97, 7.85),
        (8.34, 7.85, 8.97, 8.8),
    ]:
        out.append(b("source", x, z, X, Z, 3.92, 4.21))
    return out


def spiderweb():
    out = disc("pastry", 8, 8, 2.56, 1.5, 2.48) + disc("short", 8, 8, 3, 2.48, 4.2)
    for x in (6.5, 7.8, 9.1):
        for z in (4.87, 11):
            out.append(b("crust", x, z, x + 0.42, z + 0.13, 2.49, 4.18))
    out += disc("ganache", 8, 8, 3.35, 4.2, 5.1) + disc("icing", 8, 8, 2.71, 5.1, 5.34)
    out += disc("ganache", 8, 8, 2.27, 5.34, 5.99) + disc("icing", 8, 8, 1.56, 5.99, 6.21)
    out.append(bead("ganache", 8, 8, 6.21, 1.48, 0.59))
    for u in (-1, 1):
        out.extend(
            [
                bead("icing", 8 + u * 1.86, 8, 5.99, 0.52, 0.16),
                bead("icing", 8, 8 + u * 1.86, 5.99, 0.52, 0.16),
                bead("icing", 8 + u * 3, 8, 5.1, 0.44, 0.15),
                bead("icing", 8, 8 + u * 3, 5.1, 0.44, 0.15),
            ]
        )
    return out


def pancakes(maple):
    out = []
    for i, (r, x, z) in enumerate([(4, 8, 8), (3.94, 7.82, 8.18), (3.79, 8.16, 8.08)]):
        y = 1.5 + i * 0.93
        out += disc("short", x, z, r, y, y + 0.6, solid=True) + disc("pastry", x, z, r, y + 0.6, y + 0.93)
    out += disc("maple" if maple else "honey", 8.16, 8.08, 2.8, 4.29, 4.53)
    if maple:
        out.extend(
            [
                b("maple", 7, 10.88, 8.25, 11.87, 4.29, 4.53),
                b("maple", 7, 11.87, 8.25, 12.12, 3.39, 4.53),
                b("maple", 7.25, 12.12, 8.03, 12.34, 2.29, 3.65),
            ]
        )
    out.append(b("butter", 6.88, 6.71, 9.39, 8.92, 4.53, 5.05))
    return out


def install(serve, colors, sides):
    colors.update(COLORS)
    sides.update({m: ("23221221", "21212212") for m in ["sponge", "pastry", "velvet", "ganache", "short"]})
    for name, args in PIES.items():
        serve("jugcraft:" + name + "_slice", partial(pie, *args))
    for name, args in CAKES.items():
        serve("jugcraft:" + name + "_slice", partial(cake, *args))
    for name in STAMPS:
        serve("jugcraft:" + name + "_mooncake", partial(mooncake, name))
    for name in ("barley_bread", "pumpkin_bread", "household_dough", "soul_cake", "pan_de_muerto"):
        serve("jugcraft:" + name, partial(bread, name), "wood_plate")
    serve("jugcraft:spiderweb_cupcake", spiderweb)
    serve("jugcraft:squash_pie", partial(whole, False))
    serve("jugcraft:nouveau_source_berry_pie", partial(whole, True))
    serve("jugcraft:nouveau_source_berry_roll", roll)
    serve("jugcraft:pancakes", partial(pancakes, False))
    serve("jugcraft:ecology_maple_pancake", partial(pancakes, True))
