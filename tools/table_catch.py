"""Whole fish on wooden boards. See the owner's aquatic, wildlife, beasts and
caves item sheets for the species markings. Each profile faces the same way
as the vanilla fish so a mixed catch can be displayed together.
"""

from functools import partial
from table_shapes import b, bead, disc, oval

COLORS = {
    "slate": "34415b 525f79 768da8 a6c4da",
    "troutband": "993f55 c66071 df8490 f3ae98",
    "reed": "566129 7a8334 a1aa55 c5c877",
    "reef": "935231 bc753b df9842 f2bc6b",
    "pearl": "8a9186 b1baab d0d5c5 f2f0df",
    "deep": "091724 102c39 1a4656 286679",
    "ray": "336166 459599 67c2c7 9df5f4",
    "hide": "60463e 805e4b a57e61 c39c79",
}

# body profile, flank, back, fins, identifying mark
MARINE = {
    "atlantic_cod": ("long", "pearl", "reed", "pearl", "dapple"),
    "blackfish": ("deep", "skin", "coal", "skin", "bars"),
    "pacific_halibut": ("flat", "hide", "bark", "hide", "sand"),
    "atlantic_halibut": ("flat", "skin", "coal", "reef", "sand"),
    "atlantic_herring": ("slim", "pearl", "slate", "slate", "silver"),
    "pink_salmon": ("long", "reed", "moss", "pearl", "pink"),
    "pollock": ("long", "pearl", "skin", "hide", "dashes"),
    "rainbow_trout": ("long", "reed", "moss", "fin", "rainbow"),
    "bayad": ("cat", "pearl", "slate", "pearl", "spots"),
    "boulti": ("deep", "hide", "plum", "troutband", "bars"),
    "capitaine": ("long", "pearl", "reed", "fin", "gold"),
    "synodontis": ("cat", "reef", "bark", "reef", "spots"),
    "smallmouth_bass": ("bass", "sprout", "fern", "peel", "bars"),
    "largemouth_bass": ("jaw", "reed", "fern", "sprout", "stripe"),
    "bluegill": ("deep", "jade", "fern", "pearl", "gill"),
    "brown_trout": ("long", "hide", "bark", "fin", "rainbow"),
    "carp": ("bass", "hide", "mocha", "stone", "scales"),
    "catfish": ("cat", "slate", "skin", "pearl", "silver"),
    "gar": ("needle", "reed", "moss", "reed", "spots"),
    "muskellunge": ("needle", "pearl", "hide", "reef", "bars"),
    "perch": ("bass", "sprout", "moss", "reed", "bars"),
    "arapaima": ("needle", "pearl", "fern", "peel", "scales"),
    "piranha": ("teeth", "slate", "pearl", "reef", "silver"),
    "tambaqui": ("deep", "kernel", "hide", "bark", "gold"),
    "brown_shrooma": ("mushroom", "hide", "pearl", "hide", "dapple"),
    "red_shrooma": ("mushroom", "apple", "berry", "rose", "dapple"),
    "red_grouper": ("jaw", "cran", "currant", "peach", "dashes"),
    "tuna": ("tuna", "slate", "navy", "reef", "silver"),
}
OTHER = {
    "wildlife_bass": ("bass", "reed", "moss", "moss", "stripe"),
    "wildlife_catfish": ("cat", "moss", "bark", "moss", "gold"),
    "wildlife_piranha": ("teeth", "skin", "deep", "blush", "orange"),
    "wildlife_anglerfish": ("angler", "jade", "deep", "mint", "light"),
    "companion_koi_fish": ("long", "icing", "pearl", "icing", "koi"),
    "beast_cosmic_cod": ("long", "slate", "navy", "blue", "stars"),
    "beast_flying_fish": ("wing", "slate", "navy", "ice", "silver"),
    "cavern_radgill": ("rad", "moss", "coal", "reed", "toxic"),
    "cavern_lanternfish": ("lamp", "deep", "coal", "deep", "light"),
    "cavern_tripodfish": ("tripod", "ray", "deep", "ice", "silver"),
    "cavern_stinky_fish": ("spiny", "ice", "aqua", "aqua", "spots"),
}


def flank(out, mat, x, X, y, Y, r, depth=0.14):
    for z in (8 - r - depth, 8 + r):
        out.append(b(mat, x, z, X, z + depth, y, Y, solid=True))


def flat(flank_color, back, fin):
    out = oval(fin, 5.06, 4.79, 12.28, 11.21, 1.5, 2.06, 1.23)
    out += oval(flank_color, 5.19, 5.16, 12.31, 10.84, 2.06, 2.98, 1.02)
    out.extend([b(back, 3.43, 6.53, 4.39, 9.47, 1.5, 2.34), b(back, 4.39, 7.41, 5.06, 8.59, 1.5, 2.12)])
    for z in (7.04, 8.61):
        out.append(bead("pearl", 10.93, z, 2.98, 0.85, 0.17))
        out.append(bead("coal", 11.06, z, 3.15, 0.48, 0.16))
    for x, z in [(6.42, 7.4), (7.39, 9.82), (8, 6.43), (9, 8.32), (9.4, 9.63)]:
        out.append(bead(back, x, z, 2.98, 0.47, 0.11))
    return out


def whole(profile, body, back, fin, mark, done=False):
    if profile == "flat":
        return flat(body, back, fin)
    large = profile in ("teeth", "angler", "rad", "spiny", "deep", "mushroom", "jaw")
    thin = profile in ("slim", "needle", "tripod", "wing")
    r = 1.51 if large else 1 if thin else 1.27
    y = 5.28 if large else 4.08 if thin else 4.69
    nose = 10.09 if profile == "needle" else 10.92
    left = 6.14 if large else 5.04 if profile == "needle" else 5.58
    if done:
        body, back, fin = "roast", "sear", "cap"
    belly = (
        "kernel"
        if done
        else {"pink": "troutband", "orange": "blush", "toxic": "deep", "light": "deep"}.get(mark, "pearl")
    )
    # Round the belly, narrow the back and step up to the dorsal ridge.
    # Leave the tail peduncle slender, with a distinct shoulder behind the head.
    out = [
        b(belly, left + 0.32, 8 - r + 0.26, nose - 0.16, 8 + r - 0.26, 1.5, 1.84),
        b(belly, left, 8 - r, nose, 8 + r, 1.84, 2.12),
        b(body, left, 8 - r, nose, 8 + r, 2.12, y),
        b(back, left + 0.33, 8 - r + 0.26, nose - 0.18, 8 + r - 0.26, y, y + 0.27),
        b(back, max(6.02, left + 0.55), 7.45, min(nose - 0.22, 10.1), 8.55, y + 0.27, y + 0.48),
    ]
    # Deep bodies have a short broad tail. A tuna has two long, narrow tips.
    fork = 1.7 if profile == "tuna" else 1.09
    mid = (y + 1.5) / 2
    out.extend(
        [
            b(body, 4.52, 7.47, left, 8.53, mid - 0.61, mid + 0.63),
            b(fin, 3.74, 7.63, 4.52, 8.37, mid - 0.93, mid + 0.93),
            b(fin, 3.21, 7.7, 3.74, 8.3, mid + 0.21, mid + 0.93 + fork * 0.59),
            b(fin, 3.21, 7.7, 3.74, 8.3, mid - 0.93 - fork * 0.22, mid - 0.12),
        ]
    )
    if profile in ("jaw", "teeth", "angler", "rad"):
        out.extend(
            [
                b(body, nose, 6.96, 12.3, 9.04, mid + 0.29, y - 0.16),
                b(belly, nose, 6.99, 12.52, 9.01, 2.06, mid - 0.47),
            ]
        )
        if profile != "jaw":
            for x in (11.17, 11.96):
                out.append(b("kernel", x, 7.04, x + 0.34, 8.96, mid - 0.14, mid + 0.29))
    elif profile == "needle":
        out.append(b(body, nose, 7.52, 12.76, 8.48, mid - 0.39, mid + 0.39))
    else:
        out.append(b(body, nose, 7.25, 12.11, 8.75, 2.21, y - 0.38))
    # The visible eye and pectoral fin appear on both sides.
    eye = nose - 0.93
    if done:
        flank(out, "pip", eye - 0.42, eye + 0.42, y - 0.91, y - 0.67, r)
    else:
        flank(
            out,
            "magic" if mark == "stars" else "gold" if mark == "light" else "icing",
            eye - 0.47,
            eye + 0.47,
            y - 1.17,
            y - 0.21,
            r,
        )
        flank(out, "coal", eye - 0.08, eye + 0.4, y - 0.88, y - 0.34, r + 0.14)
    if profile == "cat":
        # Long barbels below the mouth and a short upper pair.
        for z in (5.44, 9.74):
            out.append(b(back, 10.12, z, 11.72, z + 0.26, 2.36, 2.57))
        for z in (6.33, 8.75):
            out.append(b(fin, 11.87, z, 12.09, z + 0.92, 2.83, 3.04))
    if profile == "wing":
        for z in (4, 9):
            out.extend(
                [
                    b("ice", 6.16, z, 8.9, z + 3, mid, mid + 0.36),
                    b("slate", 5.36, z + 0.27, 6.16, z + 2.73, mid, mid + 0.36),
                ]
            )
    elif profile == "tripod":
        for x, z in [(6, 4.9), (8, 4.9), (7.54, 9)]:
            out.append(b(fin, x, z, x + 0.39, z + 2.1, 1.61, 2.01))
    else:
        flank(out, fin, 8.02, 9, 2.19, 2.68, r, 0.31)
    if profile == "cat":
        for z, end in ((5.7, 7.25), (8.75, 9.74)):
            out.append(b(back, 11.48, z, 11.72, end, 2.36, 2.57))
    if profile in ("angler", "lamp"):
        out.extend(
            [
                b(back, 9.32, 7.81, 9.68, 8.19, y + 0.48, y + 2.11),
                b(back, 9.32, 7.81, 11.84, 8.19, y + 2.11, y + 2.42),
                bead("gold" if done else "aqua", 11.56, 8, y + 1.15, 1.06, 0.96),
            ]
        )
    elif profile == "mushroom":
        out += [bead("pearl", 7.41, 8, y + 0.48, 0.74, 0.76)]
        out += disc(body, 7.41, 8, 1.38, y + 1.24, y + 1.97)
        out.append(bead("icing", 7.18, 8, y + 1.97, 0.49, 0.14))
    elif profile == "spiny":
        for x in (6.9, 8.27, 9.64):
            out.append(bead(fin, x, 8, y + 0.48, 0.56, 0.81))
    else:
        length = 2.09 if profile in ("bass", "tuna", "deep", "rad") else 1.26
        out.append(b(fin, 6.56, 7.71, 6.56 + length, 8.29, y + 0.48, y + 1.06))
        out.append(b(fin, 6.56, 7.78, 6.56 + length * 0.46, 8.22, y + 1.06, y + 1.52))
        if profile == "tuna":
            for x in (6.32, 8.98, 9.65):
                out.append(bead("reef", x, 8, y + 0.48, 0.32, 0.38))
    if done:
        for x in (6.54, 7.32, 8.1):
            flank(out, "sear", x, x + 0.31, 2.83, y - 0.21, r)
    elif mark in ("bars", "koi", "dashes", "scales"):
        for i, x in enumerate((6.54, 7.41, 8.41, 9.12)):
            mat = ("blush", "coal", "blush", "blush")[i] if mark == "koi" else back
            flank(
                out,
                mat,
                x,
                x + (0.49 if mark != "dashes" else 0.31),
                2.81 + i % 2 * 0.34,
                y - 0.17 if mark == "bars" else 3.59,
                r,
            )
            if mark in ("scales", "koi"):
                flank(out, mat, x, x + 0.42, 3.79, 4.03, r)
    elif mark in ("spots", "rainbow", "light", "stars", "toxic", "dapple"):
        if mark == "rainbow":
            flank(out, "troutband", 6.26, 9.39, 2.77, 3.19, r)
        spot = {"light": "aqua", "stars": "magic", "toxic": "lime", "dapple": "pearl"}.get(mark, back)
        for i, x in enumerate((6.51, 7.33, 8.18, 8.97)):
            h = y - 0.57 - (i % 2) * 0.55
            flank(out, spot, x, x + 0.33, h, h + 0.31, r)
    else:
        stripe = {"gold": "kernel", "stripe": "fern", "gill": "navy", "pink": "troutband", "orange": "blush"}.get(
            mark, "pearl"
        )
        flank(out, stripe, 6.46, 9.11, 2.85, 3.24, r)
    if profile in ("bass", "jaw", "deep"):
        # A short pelvic fin and paired dorsal points distinguish the stockier fish.
        flank(out, fin, 7.04, 7.61, 1.91, 2.27, r, 0.39)
        out.append(bead(fin, 7.69, 8, y + 1.06, 0.29, 0.36))
    return out


def blob(beast, done=False):
    mat = "cap" if done else "raw_bird" if beast else "rose"
    out = oval(mat, 4.36, 5.18, 11.64, 9.91, 1.5, 4.44, 1)
    out += oval(mat, 5.28, 5.82, 10.72, 9.37, 4.44, 5.16, 0.62)
    out.extend(
        [
            b(mat, 7.24, 9.91, 8.76, 11.32, 2.86, 3.99),
            b("pip", 6.33, 9.91, 9.67, 10.07, 2.44, 2.68),
            b(mat, 7.1, 3.79, 8.9, 5.18, 1.5, 2.72),
            b(mat, 6.42, 3.31, 9.58, 3.79, 1.5, 2.84),
        ]
    )
    for x in (5.88, 9.59):
        out.append(b("pip", x, 9.91, x + 0.53, 10.08, 3.34, 3.91))
        out.append(b("pip", x + 0.15, 9.91, x + 0.47, 10.07, 2.18, 2.46))
    return out


def cat_cut(done):
    out = []
    for x, z, s in [(6.34, 7.31, 1), (10.12, 8.85, 0.81)]:
        out += oval(
            "roast" if done else "raw_bird", x - 1.67 * s, z - 3 * s, x + 1.67 * s, z + 3 * s, 1.5, 3.21, 0.73
        )
        for dz in (-1.24, 0.56):
            out.append(
                b("kernel" if done else "suet", x - 1.1 * s, z + dz, x + 1.1 * s, z + dz + 0.39, 3.21, 3.36)
            )
    return out


def pail(kind):
    # The bail rests on the front. A rolled lip surrounds the water.
    out = disc("steel", 8, 8, 3.22, 0, 1.01)
    out += disc("tin", 8, 8, 3.6, 1.01, 5.78)
    out += disc("steel", 8, 8, 3.91, 5.78, 6.31)
    out += disc("ocean", 8, 8, 3.39, 6.31, 6.41)
    for x, z, X, Z in [
        (5.7, 4.09, 10.3, 4.61),
        (5.7, 11.39, 10.3, 11.91),
        (4.09, 5.7, 4.61, 10.3),
        (11.39, 5.7, 11.91, 10.3),
    ]:
        out.append(b("tin", x, z, X, Z, 6.31, 6.65))
    for x in (5.92, 9.71):
        out.append(b("skin", x, 11.6, x + 0.37, 11.92, 3.08, 5.71))
        out.append(b("steel", x - 0.18, 11.92, x + 0.55, 12.09, 5.03, 5.67))
    out.append(b("skin", 5.92, 11.6, 10.08, 11.92, 2.71, 3.08))
    mat = {"cod": "fin", "pufferfish": "gold", "salmon": "trout", "tropical_fish": "carrot"}[kind]
    if kind == "pufferfish":
        out += disc(mat, 8, 8, 2.03, 6.41, 8.59)
        for x in (6.72, 8.78):
            out.extend(
                [
                    b("icing", x, 10.03, x + 0.56, 10.15, 7.56, 8.13),
                    b("coal", x + 0.13, 10.15, x + 0.45, 10.26, 7.76, 8.08),
                ]
            )
        for x, z in [(7, 7.34), (9, 7.34), (8, 8.82)]:
            out.append(bead("short", x, z, 8.59, 0.45, 0.63))
        return out
    out.extend(
        [
            b(mat, 6.38, 7.14, 10.61, 8.86, 6.41, 8.32),
            b(mat, 5.69, 7.62, 6.38, 8.38, 6.41, 7.63),
            b(mat, 5.11, 7.71, 5.69, 8.29, 6.41, 8.14),
            b("skin" if kind != "tropical_fish" else mat, 7.31, 7.79, 8.31, 8.21, 8.32, 8.91),
        ]
    )
    flank(out, "icing", 9.43, 10.12, 7.29, 7.98, 0.86)
    flank(out, "coal", 9.61, 10.04, 7.5, 7.92, 1)
    if kind == "tropical_fish":
        for x in (6.84, 8.42):
            flank(out, "icing", x, x + 0.45, 6.41, 8.32, 0.86)
            out.append(b("icing", x, 7.14, x + 0.45, 8.86, 8.32, 8.45))
    return out


def install(serve, colors, sides):
    colors.update(COLORS)
    for kind in ("cod", "salmon", "tropical_fish", "pufferfish"):
        serve(kind + "_bucket", partial(pail, kind), "stand")
    for name, args in MARINE.items():
        serve("jugcraft:aquatic_" + name, partial(whole, *args), "wood_plate")
    cooked = {
        "wildlife_bass",
        "wildlife_catfish",
        "wildlife_piranha",
        "wildlife_anglerfish",
        "cavern_radgill",
        "cavern_lanternfish",
        "cavern_tripodfish",
    }
    for name, args in OTHER.items():
        serve("jugcraft:" + name, partial(whole, *args), "wood_plate")
        if name in cooked:
            family, fish = name.split("_", 1)
            serve("jugcraft:" + family + "_cooked_" + fish, partial(whole, *args, done=True))
    serve("jugcraft:wildlife_blobfish", partial(blob, False), "wood_plate")
    serve("jugcraft:wildlife_cooked_blobfish", partial(blob, False, True))
    serve("jugcraft:beast_blobfish", partial(blob, True), "wood_plate")
    for stage in ("raw", "cooked"):
        serve("jugcraft:beast_" + stage + "_catfish", partial(cat_cut, stage == "cooked"))
