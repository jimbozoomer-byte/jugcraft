"""Cut fish, sushi and shellfish. See the farming slices, ecology claws,
wildlife clam and crab, aquatic rolls, beast lobster and cave mussel artwork."""

from functools import partial
from table_shapes import b, bead, disc, oval


def slices(red, done):
    mat = ("salmon" if red else "pastry") if done else ("salmon" if red else "cod")
    seam = "blush" if red and done else "icing"
    out = []
    for x, z in [(5.63, 7.31), (10.09, 8.74)]:
        out += oval("skin" if red else "fin", x - 1.8, z - 2.97, x + 1.8, z + 2.97, 1.5, 1.85, 0.57)
        out += oval(mat, x - 1.81, z - 2.97, x + 1.81, z + 2.97, 1.85, 3.37, 0.57)
        for dz in (-1.71, 0, 1.71):
            out.extend(
                [
                    b(seam, x - 1.35, z + dz - 0.28, x, z + dz + 0.1, 3.37, 3.51),
                    b(seam, x, z + dz + 0.04, x + 1.35, z + dz + 0.42, 3.37, 3.51),
                ]
            )
    return out


def fillet(kind):
    mat, seam = {"raw": ("suet", "icing"), "cooked": ("kernel", "roast"), "wild": ("pastry", "short")}[kind]
    out = []
    for x, X, r in [(3.71, 5, 1.08), (5, 6.49, 2.17), (6.49, 10.71, 3.07), (10.71, 12.28, 2.11)]:
        out.append(b(mat, x, 8 - r, X, 8 + r, 1.5, 3.12))
    for x, r in [(5.22, 1.57), (6.97, 2.36), (8.72, 2.36), (10.47, 1.7)]:
        out.extend([b(seam, x, 8 - r, x + 0.39, 8, 3.12, 3.29), b(seam, x + 0.32, 8, x + 0.71, 8 + r, 3.12, 3.29)])
    return out


def claws():
    return [
        b("cran", 4, 6.73, 6.32, 10.01, 1.5, 3.47),
        b("apple", 6.32, 5.39, 9.71, 10.61, 1.5, 4.19),
        b("salmon", 9.71, 5.48, 12.33, 6.91, 1.5, 3.92),
        b("apple", 9.71, 8.91, 11.93, 10.48, 1.5, 3.28),
        b("icing", 10.39, 6.91, 11.17, 7.37, 2.09, 3.39),
        b("peach", 6.72, 7, 7.49, 8.71, 4.19, 4.33),
    ]


def crab(kind):
    out = []
    shell = {"raw": "salmon", "done": "apple", "pale": "fin"}[kind]
    for x, z, h in [(5.88, 6.41, 1.57), (9.91, 6.89, 1.93), (7.82, 10.21, 1.46)]:
        out += oval("icing", x - 1.68, z - 1.18, x + 1.68, z + 1.18, 1.5, 1.5 + h, 0.42)
        out.append(b(shell, x - 1.21, z - 0.98, x + 1.21, z + 0.42, 1.5 + h, 1.85 + h))
        out.append(b("kernel", x - 0.69, z + 1.18, x + 0.61, z + 1.39, 1.89, 2.49))
    return out


def clam(done):
    out = []
    for x, z in [(5.9, 6.96), (10, 9.05)]:
        out += oval("kernel" if done else "suet", x - 1.86, z - 2.24, x + 1.86, z + 2.24, 1.5, 2.77, 0.71)
        out += disc("pastry" if done else "raw_bird", x, z - 0.51, 1.35, 2.77, 3.49)
        out.append(bead("short" if done else "icing", x, z + 0.93, 2.77, 0.66, 0.27))
    return out


def mussel():
    out = oval("deep", 4.26, 5.34, 11.81, 10.66, 1.5, 2.37, 1.21)
    out += oval("ray", 4.62, 5.72, 11.43, 10.28, 2.37, 2.62, 0.93)
    out += oval("apricot", 5.61, 6.47, 10.73, 9.53, 2.62, 3.67, 0.72)
    out.extend(
        [
            b("deep", 5.48, 5.08, 10.62, 5.34, 1.77, 5.46),
            b("jade", 5.84, 5.34, 10.26, 5.58, 2.87, 5.14),
            b("kernel", 7, 7.46, 8.3, 8.14, 3.67, 3.83),
        ]
    )
    return out


def tail(cave, done):
    out = []
    mat = ("apple" if done else "bark") if cave else ("salmon" if done else "stone")
    for i, (x, X, r, h) in enumerate(
        [(4.14, 5.78, 2.41, 3), (5.78, 7.48, 2.13, 2.86), (7.48, 9.09, 1.74, 2.53), (9.09, 10.31, 1.16, 2.31)]
    ):
        out.extend(
            [
                b(mat, x, 8 - r, X - 0.18, 8 + r, 1.5, h + 0.64),
                b("cran" if done else "mocha", X - 0.18, 8 - r + 0.21, X, 8 + r - 0.21, 1.5, h + 0.42),
            ]
        )
        if cave:
            for z in (8 - r - 0.64, 8 + r):
                out.append(b("stone" if done else "bark", x + 0.24, z, x + 0.64, z + 0.64, 1.63, 2.13))
    out.append(b("icing" if done else "suet", 3.76, 6.58, 4.14, 9.42, 1.88, 3.26))
    for i, z in enumerate((6.47, 7.49, 8.51)):
        out.append(b(mat, 10.31, z, 11.91 + (i % 2) * 0.59, z + 1.02, 1.5, 2.19))
    return out


def tentacle(done):
    out = []
    mat = "roast" if done else "deep"
    for x, z, X, Z, h in [
        (4.19, 5.18, 7.42, 8.31, 3.92),
        (7.42, 5.69, 10.52, 8.37, 3.62),
        (9.27, 8.37, 11.6, 10.58, 3.09),
        (7.49, 9.1, 9.27, 10.93, 2.68),
        (6.54, 8.93, 7.49, 10.16, 2.37),
    ]:
        out.append(b(mat, x, z, X, Z, 1.5, h))
        out.append(bead("kernel" if done else "slate", (x + X) / 2, (z + Z) / 2, h, 0.74, 0.22))
    return out


def rolls(cave):
    out = []
    for x, z in [(5.94, 7), (10.09, 9)]:
        out += disc("deep" if cave else "kelp", x, z, 1.94, 1.5, 4.27, 0.56)
        out += disc("rice", x, z, 1.58, 4.27, 4.43, 0.43)
        out.extend(
            [
                b("rose" if cave else "salmon", x - 0.87, z - 0.67, x + 0.23, z + 0.68, 4.43, 4.59),
                b("ray" if cave else "peel", x + 0.23, z - 0.67, x + 0.88, z + 0.68, 4.43, 4.59),
            ]
        )
    return out


def install(serve, colors, sides):
    for name in ("cod", "salmon"):
        for done in (False, True):
            serve(
                "jugcraft:" + ("cooked_" if done else "") + name + "_slice",
                partial(slices, name == "salmon", done),
            )
    for name, kind in [
        ("aquatic_fish_fillet_raw", "raw"),
        ("aquatic_fish_fillet_cooked", "cooked"),
        ("wildlife_cooked_fish_fillet", "wild"),
    ]:
        serve("jugcraft:" + name, partial(fillet, kind))
    for name, kind in [
        ("wildlife_crab_meat", "raw"),
        ("wildlife_cooked_crab_meat", "done"),
        ("ecology_crab_meat", "pale"),
    ]:
        serve("jugcraft:" + name, partial(crab, kind))
    serve("jugcraft:ecology_crab_claw", claws)
    serve("jugcraft:cavern_cooked_mussel", mussel)
    for done in (False, True):
        stage = "cooked_" if done else ""
        serve("jugcraft:wildlife_" + stage + "clam_meat", partial(clam, done))
        serve("jugcraft:beast_" + stage + "lobster_tail", partial(tail, False, done))
        serve("jugcraft:cavern_" + stage + "trilocaris_tail", partial(tail, True, done))
        serve("jugcraft:forbidden_" + stage + "tentacle", partial(tentacle, done))
    serve("jugcraft:aquatic_sushi", partial(rolls, False), "wood_plate")
    serve("jugcraft:cavern_deep_sea_sushi_roll", partial(rolls, True), "wood_plate")
