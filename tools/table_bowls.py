"""Soups, salad bowls, feast portions and pantry tins.

See the owner's farming soups, feast tops, ecology coconut stew, beast rice
and cave rations. The wooden bowl's fill surface is at 4.35. Larger pieces
break the rim, with broth or rice still visible between them.
"""

from functools import partial
from table_shapes import b, bead, disc, oval

Y = 4.35


def chunks(groups):
    return [bead(mat, x, z, Y, w, h) for mat, x, z, w, h in groups]


def garnish(out, mat, x, z, y=Y):
    out.extend(
        [
            b(mat, x - 0.74, z - 0.42, x + 0.03, z + 0.07, y, y + 0.24),
            b("sprout", x + 0.03, z - 0.08, x + 0.66, z + 0.54, y, y + 0.32),
        ]
    )


def cream(out):
    for x, z, X, Z in [
        (5.33, 7.34, 6.13, 9.43),
        (6.13, 8.81, 8.61, 9.43),
        (8.61, 7.33, 9.32, 9.43),
        (7.14, 7.33, 8.61, 7.94),
        (7.14, 7.94, 7.73, 8.32),
    ]:
        out.append(b("cream", x, z, X, Z, Y, Y + 0.18))


def puree(kind):
    out = []
    if kind == "pea":
        for i, (x, z) in enumerate(
            [(5.62, 7.33), (6.64, 5.84), (8, 8.42), (9.61, 6.35), (10.23, 9.41), (6.37, 10.26)]
        ):
            out.append(bead("sprout" if i % 2 else "pear", x, z, Y, 0.98, 0.61))
        out.append(bead("butter", 8.21, 6.19, Y, 1.14, 0.42))
        return out
    cream(out)
    if kind == "tomato":
        garnish(out, "fern", 8.21, 6.16)
        out.extend(chunks([("toast", 10.43, 8.42, 1, 0.59), ("toast", 6.27, 6.26, 0.94, 0.43)]))
    elif kind == "custard":
        out.extend(
            [b("ganache", 5.54, 6.17, 9.64, 6.53, Y, Y + 0.26), b("mocha", 8.24, 5.59, 10.51, 5.96, Y, Y + 0.31)]
        )
        for x, z in [(7.09, 10.2), (9.48, 10.47), (10.67, 8.42)]:
            out.append(bead("pip", x, z, Y, 0.32, 0.13))
    else:
        mat = "blush" if kind == "kuri" else "butter"
        out.extend(chunks([(mat, 6.39, 5.93, 1.24, 0.58), (mat, 10.49, 8.38, 1.06, 0.52)]))
        garnish(out, "herb", 8.79, 6.18)
        if kind == "kuri":
            for x in (7.21, 8.59, 9.97):
                out.append(bead("kernel", x, 10.54, Y, 0.56, 0.17))
    return out


def grains(kind):
    out = []
    color = {"oats": "kernel", "rice": "gold", "shrimp": "rice", "stuffing": "toast", "barley": "kernel"}[kind]
    for i, (x, z) in enumerate(
        [
            (5.56, 6.44),
            (7.24, 5.42),
            (9.12, 5.61),
            (10.54, 6.53),
            (5.21, 8.52),
            (6.64, 10.24),
            (8.54, 10.56),
            (10.58, 9.33),
            (8.01, 7.98),
        ]
    ):
        mat = "short" if i % 4 == 1 else color
        out.append(b(mat, x - 0.52, z - 0.31, x + 0.53, z + 0.31, Y, Y + 0.25 + 0.12 * (i % 3)))
    if kind == "barley":
        for x, z in [(6.72, 7.56), (9.52, 8.25)]:
            out.append(b("mushroom", x - 0.34, z - 0.12, x + 0.34, z + 0.84, Y, Y + 0.61))
            out.append(b("cap", x - 0.96, z - 0.91, x + 0.96, z - 0.12, Y, Y + 0.88))
    elif kind == "shrimp":
        for x, z in [(6.61, 7.68), (9.39, 8.01)]:
            out.extend(
                [
                    b("salmon", x - 0.84, z - 0.61, x + 0.84, z - 0.01, Y, Y + 0.83),
                    b("peach", x + 0.24, z - 0.01, x + 0.84, z + 1, Y, Y + 0.61),
                    bead("suet", x - 0.12, z - 0.31, Y + 0.83, 0.43, 0.16),
                ]
            )
        garnish(out, "fern", 7.63, 9.46)
    elif kind == "stuffing":
        out += chunks(
            [
                ("toast", 6.4, 7.63, 1.47, 0.98),
                ("onion", 9.74, 7.79, 1.19, 0.62),
                ("toast", 7.12, 9.04, 1.21, 1.17),
            ]
        )
        garnish(out, "herb", 6.4, 7.63, Y + 0.98)
    elif kind == "oats":
        out += chunks([("butter", 6.62, 7.49, 1.38, 0.57)])
        for x, z in [(8.82, 6.66), (9.53, 7.7), (9.06, 8.99), (7.12, 9.14)]:
            out.append(bead("stem", x, z, Y, 0.41, 0.18))
    else:
        for x, z in [(6.3, 7.5), (7.7, 6.23), (9.43, 8.42), (7.31, 9.17)]:
            out.append(b("blush", x - 0.47, z - 0.13, x + 0.47, z + 0.13, Y, Y + 0.26))
        garnish(out, "herb", 9.42, 7.26)
    return out


# Each stew has a separate arrangement. Keep recognisable ingredients large.
STEW = {
    "three_sisters_stew": (
        "broth",
        [
            ("squash", 6.07, 6.54, 1.84, 0.97),
            ("squash", 9.47, 9.42, 1.62, 0.72),
            ("bean", 8.21, 6.01, 0.94, 0.58),
            ("bean", 6.26, 9.07, 1.04, 0.62),
            ("corn", 10.31, 6.95, 0.79, 0.54),
            ("corn", 9.31, 7.41, 0.72, 0.43),
            ("corn", 7.69, 8.38, 0.81, 0.61),
        ],
    ),
    "chili": (
        "sauce",
        [
            ("bean", 5.64, 7.33, 1.17, 0.42),
            ("bean", 8.89, 9.13, 0.99, 0.51),
            ("tomato", 9.91, 6.47, 1.36, 0.71),
            ("patty", 6.39, 9.76, 1.54, 0.62),
            ("patty", 7.15, 5.94, 1.13, 0.69),
            ("cream", 7.74, 7.57, 1.43, 0.42),
        ],
    ),
    "harvest_stew": (
        "stew",
        [
            ("potato", 6.12, 6.59, 1.84, 0.81),
            ("carrot", 9.52, 9.44, 1.53, 0.67),
            ("lamb", 9.44, 6.37, 1.73, 0.91),
            ("onion", 5.8, 9.28, 1.01, 0.66),
            ("corn", 7.52, 10.21, 0.81, 0.39),
        ],
    ),
    "garden_herb_soup": (
        "sprout",
        [
            ("leaf", 6.38, 6.14, 1.55, 0.65),
            ("fern", 8.61, 6.93, 1.12, 0.48),
            ("leaf", 8.53, 9.04, 1.43, 0.51),
            ("onion", 10.29, 8.13, 0.87, 0.46),
            ("cream", 6.32, 9.63, 1.28, 0.3),
        ],
    ),
    "chicken_curry": (
        "broth",
        [
            ("chicken", 6.48, 6.49, 2.12, 1.29),
            ("chicken", 9.88, 8.64, 1.86, 1.06),
            ("potato", 9.7, 6.41, 1.38, 0.79),
            ("carrot", 6.47, 9.69, 1.33, 0.74),
            ("rice", 8.16, 10.12, 1.12, 0.54),
        ],
    ),
    "foragers_stew": (
        "stock",
        [
            ("cap", 6.26, 6.48, 1.91, 0.84),
            ("mushroom", 8.23, 5.76, 0.94, 0.48),
            ("potato", 9.78, 8.41, 1.72, 0.78),
            ("apricot", 6.23, 9.36, 1.47, 0.87),
            ("cap", 8.53, 10.28, 1.28, 0.68),
        ],
    ),
    "trench_stew": (
        "dark_broth",
        [
            ("cod", 6.14, 7.09, 1.79, 0.91),
            ("kelp", 8.48, 6.12, 1.08, 0.73),
            ("salmon", 9.54, 8.97, 1.57, 0.89),
            ("rice", 6.86, 10.02, 1.42, 0.64),
            ("carrot", 10.47, 6.61, 0.73, 0.39),
        ],
    ),
    "aquatic_turtle_soup": (
        "moss",
        [
            ("peel", 6.19, 7.01, 1.58, 0.72),
            ("kernel", 8.69, 6.14, 1.43, 0.61),
            ("peel", 9.76, 8.73, 1.57, 0.84),
            ("onion", 6.23, 9.68, 1.31, 0.53),
            ("rice", 8.39, 10.41, 0.87, 0.42),
        ],
    ),
    "cavern_alex_meal": (
        "gravy",
        [
            ("roast", 6.54, 6.63, 2.21, 1.34),
            ("potato", 9.76, 6.57, 1.53, 1.04),
            ("carrot", 9.4, 9.25, 1.92, 1.22),
            ("potato", 6.41, 9.67, 1.48, 0.91),
        ],
    ),
    "cavern_primordial_soup": (
        "stew",
        [
            ("blush", 6.03, 7.31, 1.54, 0.81),
            ("fern", 8.61, 6.21, 1.42, 1.37),
            ("moss", 9.78, 9.08, 1.52, 0.64),
            ("apple", 7.06, 10.04, 1.49, 0.72),
        ],
    ),
    "beast_mosquito_repellent_stew": (
        "moss",
        [
            ("plum", 6.28, 6.81, 1.83, 1.37),
            ("currant", 8.68, 6.23, 1.41, 1.03),
            ("aub", 9.49, 9.13, 1.85, 1.48),
            ("peel", 6.19, 9.59, 1.42, 0.51),
        ],
    ),
}


def stew(name):
    out = chunks(STEW[name][1])
    if name == "chili":
        garnish(out, "herb", 7.74, 7.57, Y + 0.42)
    elif name == "three_sisters_stew":
        garnish(out, "herb", 6.07, 6.54, Y + 0.97)
    elif name == "garden_herb_soup":
        garnish(out, "fern", 6.14, 8)
    elif name == "aquatic_turtle_soup":
        out.extend(
            [
                b("stem", 10.12, 5.19, 10.71, 5.83, Y, 7.29),
                b("cap", 10.12, 4.48, 10.71, 5.83, 7.29, 7.69),
                b("cap", 10.12, 3.49, 10.71, 4.69, 7.69, 8.12),
            ]
        )
    elif name == "cavern_alex_meal":
        garnish(out, "fern", 9.4, 9.25, Y + 1.22)
    else:
        garnish(out, "herb", 7.87, 8.12)
    return out


def salad(kind):
    colors = {
        "garden": ["fern", "tomato", "leaf", "onion", "tomato"],
        "green": ["peel", "pith", "sprout", "leaf", "pear"],
        "gleaming": ["berry", "gold", "melon", "magic", "lemon"],
        "serene": ["fern", "lime", "peel", "moss", "sprout"],
        "cranberry": ["cran", "currant", "berry", "cran", "currant"],
    }[kind]
    out = []
    for i, (x, z) in enumerate([(5.87, 6.78), (8.14, 5.97), (10.21, 7.29), (6.52, 9.59), (9.16, 10.06)]):
        h = 0.69 + 0.23 * (i % 3)
        out.append(bead(colors[i], x, z, Y, 1.78, h))
        out.append(bead(colors[i], x + 0.11, z - 0.19, Y + h, 1.1, 0.42 if kind != "cranberry" else 0.17))
        if kind == "cranberry":
            out.append(bead("rose", x - 0.17, z - 0.21, Y + h + 0.17, 0.33, 0.11))
    if kind == "cranberry":
        return out + [bead("berry", 8, 8, Y, 1.59, 1.3)]
    if kind == "garden":
        # Open tomato slices show the two pale seed chambers.
        for x, z, h in [(8.14, 5.97, 0.92), (9.16, 10.06, 0.92)]:
            for dx in (-0.28, 0.28):
                out.append(bead("kernel", x + dx, z, Y + h + 0.42, 0.24, 0.13))
    elif kind == "gleaming":
        for x, z, h in [(5.87, 6.78, 0.69), (10.21, 7.29, 1.15), (6.52, 9.59, 0.69)]:
            out.append(bead("icing", x, z, Y + h + 0.42, 0.54, 0.21))
            out.append(bead("lemon", x, z, Y + h + 0.63, 0.3, 0.24))
    elif kind == "serene":
        for x, z, h in [(5.87, 6.78, 0.69), (8.14, 5.97, 0.92), (10.21, 7.29, 1.15)]:
            out.append(b("fern", x - 0.56, z - 0.31, x + 0.56, z + 0.31, Y + h + 0.42, Y + h + 1.31))
            out.append(bead("lime", x + 0.31, z, Y + h + 1.31, 0.54, 0.56))
    else:
        for x, z in [(5.81, 8.42), (10.5, 8.95)]:
            out.append(bead("currant", x, z, Y, 0.66, 0.46))
    out.append(bead("gold" if kind == "gleaming" else "leaf", 8.03, 8.03, Y, 1.29, 1.57))
    garnish(out, "fern", 8.03, 8.03, Y + 1.57)
    return out


def pasta():
    out = []
    for i, (x, z, w) in enumerate(
        [(5.36, 6.11, 4.81), (6.32, 7, 4.43), (5.29, 8.01, 3.21), (6, 9.23, 4.37), (6.81, 10.16, 3.13)]
    ):
        out.append(b("pasta" if i % 2 else "pear", x, z, x + w, z + 0.57, Y, Y + 0.52))
    for x, z in [(6.42, 6.39), (9.31, 7.26), (7.72, 9.41)]:
        garnish(out, "fern", x, z, Y + 0.52)
    return out


def feast(kind):
    out = []
    if kind == "nachos":
        for i, (x, z) in enumerate([(6, 6.68), (8.23, 6.11), (10.17, 7.49), (6.67, 9.69), (9.32, 9.91)]):
            out.extend([bead("gold", x, z, Y, 1.74, 1.12), bead("corn", x, z, Y + 1.12, 0.96, 0.61)])
        return out + chunks([("tomato", 8, 8, 1.37, 1.35)]) + [bead("fern", 8, 8, Y + 1.35, 0.71, 0.31)]
    if kind == "pumpkin":
        out = chunks(
            [
                ("pumpkin", 6.31, 7.37, 2.21, 1.36),
                ("pumpkin", 9.64, 7.37, 2.21, 1.36),
                ("tomato", 7.94, 6.91, 0.99, 0.93),
                ("rice", 8.01, 9.74, 1.81, 0.81),
            ]
        )
        garnish(out, "fern", 8, 9.74, Y + 0.81)
        return out
    if kind == "pie":
        out.extend(
            [
                b("lamb", 5.33, 5.47, 10.67, 9.64, Y, Y + 0.79),
                b("mash", 5.33, 5.47, 10.67, 9.64, Y + 0.79, Y + 1.45),
            ]
        )
        for x in (5.51, 6.91, 8.31, 9.71):
            out.append(b("butter", x, 5.68, x + 0.69, 9.38, Y + 1.45, Y + 1.82))
        return out + [bead("carrot", 7.39, 10.33, Y, 0.71, 0.47)]
    ham = kind == "ham"
    out += oval("maple" if ham else "chicken", 5.26, 5.37, 10.63, 8.81, Y, Y + 1.96, 0.62)
    out.extend(
        [
            b("ham" if ham else "rice", 5.97, 8.81, 9.92, 9.46, Y, Y + 1.79),
            bead("potato", 6.36, 10.29, Y, 1.22, 0.63),
            bead("carrot", 9.64, 10.31, Y, 1.16, 0.61),
        ]
    )
    if ham:
        for x in (6.21, 7.83, 9.45):
            out.append(b("honey", x, 5.81, x + 0.29, 8.47, Y + 1.96, Y + 2.18))
    else:
        out.append(b("bone", 9.41, 6.91, 11.61, 7.68, Y + 1.96, Y + 2.57))
    return out


def specialty(kind):
    if kind == "sopa":
        out = oval("kernel", 5.76, 5.86, 10.24, 10.14, Y, Y + 2.39, 0.69)
        for x in (5.22, 9.97):
            out.append(bead("cap", x + 0.38, 8, Y + 0.68, 1.11, 1.21))
        for x in (6.91, 8.73):
            out.append(b("pip", x, 10.14, x + 0.38, 10.27, Y + 1.29, Y + 1.79))
        return out + [b("peach", 7.31, 10.14, 8.69, 10.82, Y + 0.41, Y + 1.07)]
    if kind == "seething":
        out = disc("gold", 8, 8, 2.53, Y, Y + 0.71) + disc("blush", 8, 8, 1.67, Y + 0.71, Y + 2.33)
        return out + [bead("icing", 8, 8, Y + 2.33, 1.31, 0.38), bead("lemon", 7.84, 8, Y + 2.71, 0.62, 0.92)]
    out = chunks([("plum" if kind == "vesper" else "bark", 8, 8, 2.48, 1.37), ("carrot", 7.12, 10.24, 0.91, 0.47)])
    for x in (5.49, 9.24):
        out.extend(
            [
                b("aub" if kind == "vesper" else "mocha", x, 6.42, x + 1.27, 8.41, Y, Y + 1.83),
                b("plum" if kind == "vesper" else "bark", x, 6.42, x + 0.59, 8.41, Y + 1.83, Y + 2.63),
            ]
        )
    return out


def jar():
    out = disc("glass", 8, 8, 2.79, 0, 0.41) + disc("pith", 8, 8, 2.79, 0.41, 5.64)
    out += disc("glass", 8, 8, 2.79, 5.64, 6.16) + disc("moss", 8, 8, 2.96, 6.16, 6.79)
    for x, y in [(6.79, 1.21), (7.63, 2.1), (8.47, 2.93), (6.98, 4.31)]:
        out.append(b("icing", x, 10.79, x + 0.59, 10.93, y, y + 0.67))
    return out


def tin(green):
    out = []
    for mat, r, lo, hi in [
        ("steel", 3.04, 0, 0.41),
        ("icing" if green else "blue", 2.9, 0.41, 4.21),
        ("steel", 3.04, 4.21, 4.57),
        ("lime" if green else "ham", 2.66, 4.57, 4.89),
    ]:
        out += disc(mat, 8, 8, r, lo, hi)
    for z in (4.96, 10.9):
        out.append(b("fern" if green else "gold", 6.32, z, 9.68, z + 0.14, 1.49, 3.12))
    if green:
        out.append(bead("peel", 8, 8, 4.89, 1.74, 0.33))
    else:
        out.extend([b("ham", 6.12, 6.53, 9.88, 9.47, 4.89, 6.21), bead("suet", 7.29, 7.48, 6.21, 0.57, 0.16)])
    return out


def tempura():
    out = []
    for x, z in [(5.9, 7.22), (10.07, 8.61)]:
        out += oval("pastry", x - 1.77, z - 3, x + 1.77, z + 3, 1.5, 2.57, 0.77)
        out.extend(
            [
                b("moss", x - 1.42, z - 1.91, x - 0.96, z + 1.91, 2.57, 2.96),
                b("pumpkin", x - 0.96, z - 1.91, x + 1.12, z + 1.91, 2.57, 2.87),
            ]
        )
        for dz in (-1.12, 0.63):
            out.append(bead("short", x + 0.52, z + dz, 2.87, 0.59, 0.25))
    return out


def tropical():
    out = disc("bark", 8, 8, 2.74, 0, 1.21) + disc("cap", 8, 8, 4.11, 1.21, 3.67)
    out += disc("icing", 8, 8, 3.79, 3.67, 4.06) + disc("peach", 8, 8, 3.27, 4.06, 4.17)
    out.extend(
        [
            bead("salmon", 7, 8, 4.17, 1.72, 0.91),
            bead("gold", 9.43, 7.44, 4.17, 1.27, 0.69),
            b("short", 6.17, 6, 6.57, 6.41, 4.17, 7.61),
            bead("berry", 6.37, 6.2, 7.61, 1.14, 0.86),
        ]
    )
    return out


def treat():
    return (
        [b("magic", 3.51, 7.61, 6.37, 8.39, 1.5, 2.28)]
        + oval("steel", 6.37, 6.39, 12.37, 9.61, 1.5, 3.94, 0.54)
        + [b("tin", x, 6.92, x + 0.69, 9.08, 3.94, 4.24) for x in (7.09, 8.94, 10.79)]
    )


def install(serve, colors, sides):
    def bowl(name, fill, fn, *args):
        serve(
            "jugcraft:" + name,
            partial(fn, *args),
            fill=fill,
            patterns={fill: ("212232", "222122", "232223", "212221", "222321")},
        )

    for name, (fill, _) in STEW.items():
        bowl(name, fill, stew, name)
    for name, fill, kind in [
        ("tomato_soup", "sauce", "tomato"),
        ("pea_soup", "pear", "pea"),
        ("red_kuri_soup", "blush", "kuri"),
        ("butternut_squash_soup", "pumpkin", "butternut"),
        ("vanilla_custard", "buttermilk", "custard"),
    ]:
        bowl(name, fill, puree, kind)
    for name, fill, kind in [
        ("mushroom_barley_soup", "broth", "barley"),
        ("oat_porridge", "cream", "oats"),
        ("saffron_rice", "butter", "rice"),
        ("beast_shrimp_fried_rice", "rice", "shrimp"),
        ("sage_and_onion_stuffing", "cap", "stuffing"),
    ]:
        bowl(name, fill, grains, kind)
    for name, fill, kind in [
        ("garden_salad", "leaf", "garden"),
        ("green_salad", "sprout", "green"),
        ("bowl_of_gleaming_salad", "berry", "gleaming"),
        ("cavern_serene_salad", "fern", "serene"),
        ("cranberry_sauce", "currant", "cranberry"),
    ]:
        bowl(name, fill, salad, kind)
    bowl("pesto_pasta", "sprout", pasta)
    for name, fill, kind in [
        ("nachos", "gold", "nachos"),
        ("shepherds_pie", "gravy", "pie"),
        ("stuffed_pumpkin", "pumpkin", "pumpkin"),
        ("roast_chicken", "gravy", "chicken"),
        ("honey_glazed_ham", "honey", "ham"),
    ]:
        bowl("bowl_of_" + name, fill, feast, kind)
    for name, fill, kind in [
        ("beast_sopa_de_macaco", "moss", "sopa"),
        ("cavern_seething_stew", "blush", "seething"),
        ("cavern_vesper_stew", "currant", "vesper"),
        ("forbidden_bat_soup", "stew", "bat"),
    ]:
        bowl(name, fill, specialty, kind)
    serve("jugcraft:sauerkraut", jar, "stand")
    serve("jugcraft:ecology_tropical_stew", tropical, "stand")
    serve("jugcraft:cavern_slam", partial(tin, False), "stand")
    serve("jugcraft:cavern_green_soylent", partial(tin, True), "stand")
    serve("jugcraft:kabocha_tempura", tempura)
    serve("jugcraft:cavern_biome_treat", treat, "wood_plate")
