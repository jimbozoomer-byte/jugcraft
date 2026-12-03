"""The rest of the bottled pantry, including syrups and preserves.

The owner's jims mobs bottles, jims caves purple soda, jimbologics maple
syrup and furniture jam inform the glass, liquid and lids. The three ciders
share an orchard bottle with different seals and ages.
"""

from functools import partial
from table_shapes import b, bead, disc, oval

COLORS = {
    "steel": "4e545f 808694 b4bac4 e2e5e6",
    "tin": "68646c 9896a2 dad6cf f7f0df",
    "cola": "361419 592121 862f20 be532f",
    "label": "901b22 ba2029 e62e33 fc6250",
    "fizz": "8361cb b8a9ee e2d0ff f6efff",
    "soda": "36126b 541798 7521dc be6aef",
    "punch": "238735 52c638 7ee940 c5ff71",
    "juice": "b05d17 df912c fac24e ffee94",
    "sparkling": "b27612 d79a19 f6d33e fff88a",
    "aged": "874017 a65418 ca7724 f2a443",
    "slime": "685237 938041 b0a554 e1cf76",
    "seafoam": "168b84 36cbb2 96efbf dbfff1",
    "maple": "71280d 9f3910 c45c13 f69b24",
    "oil": "d29748 efc779 f6d994 fff1bd",
    "jam": "a7410c d26113 f09a25 fdd957",
    "jade": "286364 53978a 82bda5 c4e7cc",
    "indigo": "343359 525288 767bba c8c7f1",
    "wax": "6f141e a02029 cc3341 f76c58",
}


def shine(out, r, lo, hi):
    for z in (8 - r - 0.08, 8 + r):
        out += [
            b("sugar", 7.08, z, 7.45, z + 0.08, hi - 1.45, hi),
            b("sugar", 7.08, z, 7.42, z + 0.08, lo, lo + 0.35),
        ]


def cider(drink):
    # Shoulder, belly, foot and stopper. The green glass shows above the fill.
    out = disc("jade", 8, 8, 2.05, 0, 0.44, solid=True)
    out += disc(drink, 8, 8, 2.7, 0.44, 1.13, solid=True)
    out += disc(drink, 8, 8, 3.27, 1.13, 5.48)
    out += disc("jade", 8, 8, 2.77, 5.48, 6.18)
    out += disc("jade", 8, 8, 1.93, 6.18, 6.89)
    out += [b("jade", 7, 7, 9, 9, 6.89, 8.48), b("jade", 6.58, 6.58, 9.42, 9.42, 8.48, 9)]
    cap = {"punch": "cork", "juice": "cork", "sparkling": "gold", "aged": "stem"}[drink]
    out += [b(cap, 7.05, 7.05, 8.95, 8.95, 9, 9.94)]
    shine(out, 3.27, 1.85, 4.8)
    if drink in ("sparkling", "punch"):
        for x, y in [(8.8, 2.1), (8.25, 3.3), (9.52, 4.38), (7.92, 5.03)]:
            out.append(b("sugar", x, 4.64, x + 0.4, 4.73, y, y + 0.37))
    if drink == "aged":
        out += [b("wax", 6.92, 6.92, 9.08, 7, 7.27, 8.44), b("wax", 7.57, 6.77, 8.41, 6.92, 6.61, 7.69)]
    return out


def longneck(purple):
    liquid, wall, cap = ("soda", "indigo", "fizz") if purple else ("cola", "glass", "label")
    out = disc(wall, 8, 8, 1.77, 0, 0.32, solid=True)
    out += disc(liquid, 8, 8, 2, 0.32, 7, 0.7)
    out += disc(liquid, 8, 8, 1.68, 7, 7.89, 0.58)
    out += [
        b(wall, 6.94, 6.94, 9.06, 9.06, 7.89, 10.06),
        b(wall, 6.73, 6.73, 9.27, 9.27, 10.06, 10.49),
        b(cap, 6.59, 6.59, 9.41, 9.41, 10.49, 11.15),
    ]
    if purple:
        for x, y, w in [(7.23, 1.9, 0.66), (8.39, 3.23, 0.74), (7.67, 4.86, 0.48), (8.56, 6.1, 0.41)]:
            out.append(b("fizz", x, 5.94, x + w, 6, y, y + w))
        out.append(b("sugar", 7.06, 6.87, 7.32, 6.94, 8.18, 9.64))
    else:
        for z in (5.89, 10):
            out.append(b("label", 6.72, z, 9.28, z + 0.11, 2.36, 5.61))
        for x in (5.89, 10):
            out.append(b("label", x, 6.71, x + 0.11, 9.29, 2.36, 5.61))
        for i in range(3):
            out.append(b("sugar", 6.91 + i * 0.72, 5.81, 7.63 + i * 0.72, 5.89, 3.41 + i * 0.26, 3.92 + i * 0.26))
        out.append(b("sugar", 7, 5.92, 7.34, 6, 5.85, 6.86))
    return out


def flask(fill):
    out = disc("glass", 8, 8, 2.1, 0, 0.45, solid=True)
    out += disc(fill, 8, 8, 2.95, 0.45, 4.84)
    out += disc("glass", 8, 8, 2.75, 4.84, 5.24)
    out += disc("glass", 8, 8, 1.87, 5.24, 6.1)
    out += [
        b("glass", 7, 7, 9, 9, 6.1, 7.57),
        b("glass", 6.48, 6.48, 9.52, 9.52, 7.57, 8.34),
        b("cork", 7.01, 7.01, 8.99, 8.99, 8.34, 9.18),
    ]
    shine(out, 2.95, 1.02, 4.28)
    if fill == "maple":
        # Squared jug handle and a tiny maple stamp.
        out += [
            b("glass", 9, 7.53, 11.95, 8.47, 6.45, 7.11),
            b("glass", 11.31, 7.53, 11.95, 8.47, 4.29, 6.45),
            b("glass", 10.95, 7.53, 11.31, 8.47, 4.29, 4.81),
        ]
        for x, y, h in [(7.68, 2.12, 1.13), (8.27, 1.49, 2.53), (8.86, 2.12, 1.13)]:
            out.append(b("gold", x, 4.98, x + 0.59, 5.05, y, y + h))
    elif fill == "oil":
        out += [b("honey", 7.82, 4.98, 8.98, 5.05, 2.36, 3.13), b("honey", 8.98, 4.98, 9.42, 5.05, 2.11, 3.38)]
    else:
        for x, y in [(8.09, 2.55), (9.12, 3.65), (8.86, 1.29)]:
            out.append(b("jade" if fill == "seafoam" else "butter", x, 4.98, x + 0.55, 5.05, y, y + 0.54))
    return out


def preserve():
    out = disc("glass", 8, 8, 2.76, 0, 0.41, 1, solid=True)
    out += disc("jam", 8, 8, 3, 0.41, 4.61, 1)
    out += disc("glass", 8, 8, 2.62, 4.61, 5.13, 1)
    out += disc("stem", 8, 8, 2.81, 5.13, 5.84, 1)
    out += disc("butter", 8, 8, 2.42, 5.84, 6, 0.82)
    shine(out, 3, 1.3, 4.15)
    for x, y in [(8, 1.47), (8.84, 2.28), (7.9, 3.12)]:
        out.append(b("sugar", x, 4.9, x + 0.7, 5, y, y + 0.62))
    out.extend([bead("jam", 7.6, 8, 6), bead("jam", 8.7, 8.5, 6), bead("sprout", 8.47, 7.46, 6, 0.72, 0.37)])
    return out


def tin():
    out = []
    for mat, lo, hi, r in [
        ("steel", 0, 0.46, 2.6),
        ("steel", 0.46, 1.68, 2.46),
        ("tin", 1.68, 4.35, 2.46),
        ("steel", 4.35, 5.63, 2.46),
        ("tin", 5.63, 6.01, 2.6),
        ("stew", 6.01, 6.09, 2.16),
    ]:
        out += disc(mat, 8, 8, r, lo, hi, 0.93, solid=hi < 6)
    out += [
        bead("carrot", 7, 7.7, 6.09),
        bead("potato", 8.6, 8.5, 6.09, 1.23, 0.43),
        bead("herb", 8.6, 7.26, 6.09, 0.8, 0.28),
    ]
    return out


def install(serve, colors, sides):
    colors.update(COLORS)
    sides.update(
        {
            m: ("32322112", "21212221", "11211011")
            for m in (
                "slime",
                "seafoam",
                "maple",
                "oil",
                "jam",
                "punch",
                "juice",
                "sparkling",
                "aged",
                "cola",
                "soda",
            )
        }
    )
    for name, fill in [
        ("witchs_brew_punch", "punch"),
        ("sweet_cider", "juice"),
        ("sparkling_cider", "sparkling"),
        ("aged_cider", "aged"),
    ]:
        serve("jugcraft:" + name, partial(cider, fill), "stand")
    for name, fill in [
        ("companion_snail_slime_bottle", "slime"),
        ("companion_sea_bunny_slime_bottle", "seafoam"),
        ("ecology_maple_syrup_bottle", "maple"),
        ("beast_fish_oil", "oil"),
    ]:
        serve("jugcraft:" + name, partial(flask, fill), "stand")
    serve("jugcraft:household_glow_berry_jam", preserve, "stand")
    serve("jugcraft:cola", partial(longneck, False), "stand")
    serve("jugcraft:cavern_purple_soda_bottle", partial(longneck, True), "stand")
    serve("jugcraft:jimta_filled_tin_can", tin, "stand")
