"""Hand-built menu servings. Coordinates face south. The common writer supplies the dish,
paints the top by height, closes the undersides and removes buried faces.

Colors follow the matching menu drawings in Blocks/farming and food textures. Each ramp
runs from shadow to highlight. Side patterns read left to right, then down the cut face.
The same ingredient keeps its colors across recipes.
"""
from functools import partial

# hamburger, bacon_sandwich, chicken_sandwich, egg_sandwich, tortilla, mutton_wrap,
# stuffed_potato, cooked_bacon, beef_patty, cabbage_leaf, onion, tomato and fried_egg.
COLORS = {
    "bun": "744311 a96517 d99a35 f3c563",
    "toast": "795120 b17a31 e0ae55 f4d78f",
    "crumb": "ac733b d3a564 e9cf95 f8dfad",
    "seed": "b08247 dbb56a f4d898 fff0bf",
    "patty": "392119 55302a 784132 9c6145",
    "bacon": "74202a b73342 e55557 f8a480",
    "leaf": "174622 347327 77b535 b4dc61",
    "herb": "153f27 206637 419344 79bd4d",
    "tomato": "8e1828 c22524 ee4330 ff8860",
    "onion": "9a6e7b b992a3 e4ccd0 f5e7dc",
    "carrot": "ae3b0d e36311 f5911a ffc442",
    "chicken": "924325 b96a37 e79b57 f6c484",
    "white": "b29979 d4c2a0 e9e1c9 fbf0da",
    "yolk": "bd6306 eb9612 ffc529 ffe76a",
    "masa": "a36c1d d58613 f1bf20 ffe868",
    "lamb": "512623 7a3430 ad5341 da8052",
    "potato": "764419 a46322 d5943c f2bb55",
    "mash": "be8751 d7b775 ebd99d fce9b6",
    # ham, smoked_ham, grilled_salmon, pasta_with_mutton_chop and ratatouille.
    "ham": "922730 b63e43 e45b63 ff9793",
    "smoke": "571e15 893019 b14a1c d87327",
    "pink": "b24849 d4625e f38a82 ffb6a1",
    "bone": "85765a b2aa8b ddd6b6 f0ead0",
    "salmon": "a73725 e34e28 fc7c42 ffb17c",
    "cod": "987047 c09a6e e9c48e ffdfac",
    "skin": "334041 495453 748584 a4b2aa",
    "sauce": "8b2316 b93217 de481d ff772e",
    "pasta": "b36d1d d99b34 f0c246 ffe384",
    "aubergine": "382035 573259 874276 b77099",
    "squash": "31602b 619337 b4c95c e7da86",
    "pepper": "cb5916 ec861a f6b823 ffdf4c",
    # beef_stew, chicken_soup, fish_stew, baked_cod_stew, bone_broth, corn_soup,
    # onion_soup, vegetable_soup, pumpkin_soup, noodle_soup and the two salads.
    "gravy": "692b1d 8c411f b86027 e0984e",
    "stock": "915120 c08330 e6af48 fbd778",
    "broth": "a96729 d1963c eabe68 f3d693",
    "cream": "c08b44 dca752 f3cc7c ffe5ae",
    "pumpkin": "af4213 d96a13 f29728 ffc54b",
    "corn": "ce8306 f5ae0a ffd633 fff28c",
    "mushroom": "67412e 97674a bf916b e4c493",
    "apple": "822425 b42b23 e6412e ff8762",
    "berry": "7c2036 ae2342 d73c52 f87a89",
    "melon": "b02635 e13b3b fa6554 ff9980",
    "rind": "297331 559830 a2c953 d3e886",
    "wart": "561924 85172b b72739 e84c49",
    "warped": "07555a 09847d 1cbba3 55e2c6",
    "crimson": "5d182b 92213b c23a43 e86053",
    # cooked_rice, fried_rice, mushroom_rice, kelp_roll, cabbage_rolls, horse_feed,
    # dog_food, glow_berry_custard and the pale blue highlights on the owner's glass.
    "rice": "b19070 d0b99b e9dcca f6edd8",
    "fried": "a66423 d9973a f1c55c ffe39b",
    "kelp": "101916 1e3021 32452d 50613b",
    "cabbage": "3a772e 70aa3b 98ca55 c8ed88",
    "hay": "886424 ae8c35 d8b654 e9db82",
    "glass": "5086a0 74a9c5 aed5df e1f1eb",
    "custard": "d48730 e6ad51 f4d481 ffe5ae",
    "glow": "d3520c f57a0c ffad16 ffe164",
}

# Rows of marbling, cut crusts, char, folded leaf edges and rice grains.
SIDES = {
    "bun": ("22232221", "11221121", "00110011"),
    "toast": ("21122112", "10011101"),
    "crumb": ("22212232", "12122122"),
    "patty": ("11201120", "00110010"),
    "bacon": ("32213321", "11221121"),
    "leaf": ("23212322", "10121011"),
    "chicken": ("22321232", "11210112"),
    "masa": ("22231222", "12121121", "10111011"),
    "lamb": ("21123212", "01101110"),
    "potato": ("21221121", "11102110", "00011001"),
    "ham": ("23212232", "11122112", "10111011"),
    "smoke": ("12211221", "10111011", "01000100"),
    "pink": ("33323332", "22212212", "12121121"),
    "salmon": ("23223223", "32132132", "21321321"),
    "cod": ("32322322", "22122112"),
    "pasta": ("23211232", "12122111"),
    "rice": ("23222322", "21212212"),
    "fried": ("23213222", "12122121"),
    "kelp": ("21121221", "11210112", "01110111"),
    "cabbage": ("23222321", "21321231", "12111121"),
    "hay": ("23121312", "12213121"),
    "glass": ("32322232", "21112212", "11221121"),
}


def box(m, x, z, X, Z, bottom, high, angle=0, axis="y", **opts):
    """Rectangle on the plate, with optional turn about its own centre."""
    if angle:
        opts["rot"] = (axis, angle, ((x + X) / 2, (bottom + high) / 2, (z + Z) / 2))
    return dict(lo=(x, bottom, z), hi=(X, high, Z), mat=m, down=True, **opts)


def oval(m, x, z, X, Z, bottom, high, cut=1, **opts):
    """Stepped corners. Both halves read the same painting across the join."""
    return [box(m, x + cut, z, X - cut, Z, bottom, high, **opts),
            box(m, x, z + cut, X, Z - cut, bottom, high, **opts)]


def ribbon(m, x, z, y, length, angle, width=.75, rise=.4):
    return box(m, x-length/2, z-width/2, x+length/2, z+width/2, y, y+rise, angle)


# Each recipe has its own 16x16 pair. Put its materials into consecutive rows in the
# side texture. Digits refer to the four written colors above. Keep tiny motifs tied
# to the corresponding geometry via explicit coordinates on the top painting.
MODELS, PAINT = {}, {}


def register(name, cook, dish="glazed_plate", *, fill=None, marks=(), turn=None, patterns=None, collection=None):
    models, paint, colors, sides = MODELS, PAINT, COLORS, SIDES
    if collection is not None:
        models, paint, extra_colors, extra_sides = collection
        colors, sides = COLORS | extra_colors, SIDES | extra_sides
    meal = {"dish": dish, "food": cook}
    parts = cook()
    if fill:
        meal.update(dish="bowl", bowl=(3, 13, 5, 4.35, fill))
        parts = [dict(mat=fill)] + parts
    if turn:
        meal["turn"] = turn
    models[name] = meal
    names = dict.fromkeys(m for p in parts for m in (p["mat"], *p.get("faces_mat", {}).values()))
    # Four adjacent letters per material keep the existing palette-grid writer usable.
    keys = {m: "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"[4*i:4*i+4]
            for i, m in enumerate(names)}
    palette = {key: color for m in names for key, color in zip(keys[m], colors[m].split())}
    materials = {}
    for m in names:
        k = keys[m]
        stripes = sides.get(m, ("2112",))
        info = dict(base=k[2], lit=k[3], shade=k[1],
                    side=["".join(k[int(d)] for d in (s * 16)[:16]) for s in stripes])
        if patterns and m in patterns:
            rows = patterns[m]
            info["tile"] = lambda x, z, k=k, r=rows: k[int(r[z % len(r)][x % len(r[0])])]
        materials[m] = info
    detail = [[" "] * 16 for _ in range(16)]
    for m, tone, coords in marks:
        for x, z in coords:
            detail[z][x] = keys[m][tone]
    paint[name] = dict(palette=palette, materials=materials, details=["".join(row) for row in detail])


# Lunch counter. Lower layers use their own top strip where a bun overhangs them.
def hamburger():
    return [
        *oval("bun", 4, 4, 12, 12, 1.5, 2.55, top="band"),
        *oval("patty", 3.75, 3.75, 12.25, 12.25, 2.55, 4, top="band"),
        box("tomato", 4, 5, 8, 12, 4, 4.6, top="band"),
        box("tomato", 8, 4, 12, 11.5, 4, 4.6, top="band"),
        box("onion", 5, 10, 10, 12.25, 4.6, 5, top="band"),
        box("onion", 6, 4, 11, 6, 4.6, 5, top="band"),
        box("leaf", 4, 4, 12, 12, 5, 5.55),
        box("leaf", 3, 6, 5, 9, 4.9, 5.65),
        box("leaf", 9, 11, 11, 13, 4.85, 5.65),
        box("leaf", 11, 5, 13, 7, 5.1, 5.8),
        *oval("bun", 4, 4, 12, 12, 5.55, 7),
        *oval("bun", 5, 5, 11, 11, 7, 7.75),
        box("seed", 6, 6, 7, 6.55, 7.75, 8),
        box("seed", 9, 7, 10, 7.55, 7.75, 8),
        box("seed", 7, 9, 8, 9.55, 7.75, 8),
    ]


register("hamburger", hamburger, marks=[("seed", 2, [(5, 8), (8, 5), (10, 9), (8, 8)])])


def bacon_sandwich():
    return [
        *oval("toast", 4, 5, 12, 11, 1.5, 2.5, top="band"),
        box("leaf", 4, 5, 12, 11.5, 2.5, 3.1, top="band"),
        box("leaf", 3, 6, 5, 8, 2.4, 3.3), box("leaf", 10, 10, 12, 12, 2.45, 3.25),
        box("tomato", 4, 5, 8, 11, 3.1, 3.7, top="band"),
        box("tomato", 8, 6, 12.3, 11.6, 3.1, 3.7, top="band"),
        # Two rashers curl down at opposite ends of the sandwich.
        box("bacon", 4, 5, 6, 12, 3.7, 4.5, top="band"),
        box("bacon", 4, 11.8, 6, 13, 3.1, 4.45),
        box("bacon", 7, 4, 9, 12.5, 3.7, 4.5, top="band"),
        box("bacon", 10, 5, 12, 11.5, 3.7, 4.5, top="band"),
        box("bacon", 7, 3, 9, 4.2, 3.3, 4.4),
        *oval("toast", 4, 4, 12, 11, 4.5, 5.9),
        box("crumb", 5, 5, 11, 10, 5.9, 6.12),
    ]


register("bacon_sandwich", bacon_sandwich, marks=[
    ("toast", 1, [(6, 5), (7, 6), (8, 7), (9, 8), (10, 9), (5, 7), (6, 8), (7, 9)]),
    ("crumb", 3, [(9, 5), (10, 6), (5, 8)])])


def chicken_sandwich():
    return [
        *oval("bun", 3, 6, 13, 11, 1.5, 2.55, top="band"),
        box("chicken", 4, 6, 8, 11.5, 2.55, 4.2, faces_mat={"south": "crumb"}, top="band"),
        box("chicken", 7.75, 6.4, 11, 12, 2.55, 4.1, top="band"),
        box("chicken", 10.5, 6, 12.5, 10, 2.6, 4.25, top="band"),
        box("leaf", 4, 5, 12, 10, 4.1, 4.7),
        box("leaf", 3, 7, 5, 10, 3.9, 4.8), box("leaf", 9, 9, 12, 12, 4, 4.85),
        ribbon("carrot", 6, 10.7, 4.15, 4, -22.5), ribbon("carrot", 8, 10.8, 4.2, 3, 22.5),
        ribbon("carrot", 11, 10.4, 4.78, 2.8, -45),
        *oval("bun", 3, 5, 13, 10, 4.7, 6),
        box("bun", 4, 6, 12, 9, 6, 6.6),
    ]


register("chicken_sandwich", chicken_sandwich, marks=[
    ("crumb", 2, [(x+i, 6+i) for x in (4, 7, 9) for i in range(3)]),
    ("bun", 1, [(x+i, 6+i) for x in (5, 8, 10) for i in range(2)])])


def egg_sandwich():
    # A split breakfast roll with both yolks peeking out at the open edge.
    return [
        *oval("toast", 3, 5, 13, 11, 1.5, 2.55, top="band"),
        *oval("white", 3, 6, 8.5, 12, 2.55, 3.35),
        *oval("white", 7.5, 5, 13, 11.5, 2.55, 3.45),
        box("yolk", 5, 9, 7, 11, 3.35, 4.1), box("yolk", 9, 9, 11, 11, 3.45, 4.2),
        box("white", 4, 6, 12, 9, 3.3, 4.3),
        *oval("toast", 3, 4, 13, 9, 4.3, 5.6),
        box("bun", 4, 5, 12, 8, 5.6, 6.15),
    ]


register("egg_sandwich", egg_sandwich, marks=[
    ("toast", 0, [(6, 5), (6, 6), (7, 7), (9, 5), (9, 6), (10, 7)]),
    ("yolk", 3, [(5, 9), (9, 9)])])


def wrap():
    # A folded flatbread lies seam up, open at the near end.
    return [
        box("crumb", 5, 4, 11, 11, 1.5, 2.3),
        box("crumb", 5, 4, 6, 11, 2.3, 4.9),
        box("crumb", 10, 4, 11, 11, 2.3, 4.9),
        box("crumb", 6, 4, 10, 5, 2.3, 5.1),
        box("leaf", 6, 5, 10, 12, 2.3, 3),
        box("lamb", 6, 5, 8, 12, 3, 4.7), box("lamb", 8, 5, 10, 11.5, 3, 4.4),
        box("onion", 7, 9, 8, 12, 4.7, 5), box("onion", 9, 10, 10, 12, 4.4, 4.9),
        box("leaf", 6, 9, 7, 12, 4.7, 5.4), box("leaf", 8, 10, 9, 11.8, 4.4, 5.2),
        box("crumb", 5.7, 4, 10.3, 9, 4.4, 5.25),
        box("crumb", 6, 5, 8, 10, 5.25, 5.5),
        box("crumb", 8, 5, 9, 9, 5.25, 5.4),
    ]


register("mutton_wrap", wrap, turn=-22.5, marks=[
    ("crumb", 1, [(6, 5), (7, 7), (8, 7), (9, 4), (5, 8), (10, 6)])])


def taco():
    # The near shell is lower so the filling reads even at table height.
    return [
        box("masa", 4, 6, 12, 10, 1.5, 2.5),
        box("masa", 4, 5, 12, 6.5, 2.35, 4.5), box("masa", 5, 5, 11, 6.5, 4.5, 5.7),
        box("masa", 6, 5, 10, 6.5, 5.7, 6.25),
        box("masa", 4, 9.5, 12, 11, 2.35, 3.7), box("masa", 5, 9.5, 11, 11, 3.7, 4.6),
        box("masa", 6, 9.5, 10, 11, 4.6, 5),
        box("patty", 4, 6.5, 12, 9.5, 2.5, 4.1),
        box("patty", 5, 7, 10, 9.5, 4.1, 4.95),
        box("leaf", 4, 7, 5, 9, 4.1, 5.3), box("leaf", 5, 7, 7, 8, 4.95, 5.9),
        box("leaf", 8, 8, 10, 9.5, 4.95, 5.55), box("leaf", 10, 7, 12, 9, 4.1, 4.95),
        box("tomato", 5, 8, 7, 9, 4.95, 5.6), box("tomato", 8, 7, 9, 8, 4.95, 6),
        box("tomato", 10, 8, 11, 9, 4.95, 5.65),
        box("patty", 7, 8, 8, 9, 4.95, 5.36),
        box("tomato", 10.5, 11, 11.5, 12, 1.5, 2.25), ribbon("leaf", 9.6, 12, 1.5, 1.6, 22.5),
    ]


register("taco", taco, turn=22.5, marks=[("masa", 1, [(5, 10), (8, 9), (9, 5), (11, 10)])])


def stuffed_potato():
    return [
        *oval("potato", 4, 5, 12, 11, 1.5, 3.2),
        box("potato", 5, 5, 11, 6, 3.2, 4.15), box("potato", 5, 10, 11, 11, 3.2, 4),
        box("potato", 4, 6, 5, 10, 3.2, 3.85), box("potato", 11, 6, 12, 10, 3.2, 3.85),
        *oval("mash", 4, 6, 12, 10, 3.2, 4.25),
        box("white", 6, 6, 10, 10, 4.25, 4.75),
        box("white", 7, 7, 9, 9, 4.75, 5.1),
        box("bacon", 5, 7, 6, 9, 4.25, 4.95), box("bacon", 9, 9, 10, 10, 4.75, 5.25),
        ribbon("leaf", 7, 7, 4.72, 2, -45), ribbon("leaf", 9.7, 7.45, 4.7, 1.6, 22.5),
        box("bacon", 10, 8, 11, 9, 4.25, 4.8),
    ]


register("stuffed_potato", stuffed_potato, "wood_plate", turn=22.5,
         marks=[("leaf", 1, [(7, 9), (8, 7), (6, 8)]), ("bacon", 3, [(9, 9)])])


def ham(smoked):
    rind = "smoke" if smoked else "ham"
    return [
        *oval(rind, 5, 4, 12, 10, 1.5, 4.6),
        box(rind, 6, 5, 11, 9, 4.6, 5.4),
        box(rind, 4, 5, 6, 9, 2, 4.35),
        box("bone", 2.5, 6.4, 5, 7.6, 2.6, 3.8),
        box("bone", 2, 6, 3, 8, 2.45, 4),
        box("pink", 11.9, 5, 12.1, 9, 1.9, 4.4),
        box("bone", 12.1, 6.5, 12.25, 7.5, 2.6, 3.5),
        *oval("pink", 6, 10, 11, 13, 1.5, 2.12, cut=.5),
        box("bone", 8, 11, 9, 12, 2.12, 2.22),
    ]


register("ham", partial(ham, False), marks=[("pink", 3, [(6, 6), (7, 6), (7, 7), (9, 8), (10, 8)])])
register("smoked_ham", partial(ham, True),
         patterns={"smoke": ("1221", "2112", "2112", "1221")},
         marks=[("smoke", 3, [(7, 5), (10, 6), (8, 8)])])


def grilled_salmon():
    return [
        *oval("leaf", 4, 4, 12, 11, 1.5, 2.15),
        box("leaf", 5, 10, 7, 12, 1.5, 2.55), box("leaf", 10, 9, 12, 11, 2.15, 2.6),
        box("skin", 4, 5, 11, 7, 2.15, 2.55),
        box("salmon", 4, 5, 11, 7, 2.55, 4.85),
        box("salmon", 11, 5, 12, 7, 2.15, 3.9),
        box("skin", 5, 8, 11, 10, 2.15, 2.55),
        box("salmon", 5, 8, 11, 10, 2.55, 4.25),
        box("salmon", 4, 8, 5, 10, 2.15, 3.5),
        box("berry", 8, 11, 9, 12, 1.5, 2.5), box("berry", 9, 10.8, 10, 12, 1.5, 2.85),
        box("berry", 10, 11, 11, 12, 1.5, 2.4), ribbon("herb", 9.6, 11, 2.75, 1.6, 22.5),
    ]


register("grilled_salmon", grilled_salmon, "wood_plate", turn=22.5, marks=[
    ("salmon", 0, [(x+i, z+i) for x, z in ((5, 5), (8, 5), (6, 8), (9, 8)) for i in range(2)]),
    ("salmon", 3, [(7, 5), (10, 5), (5, 9), (8, 9)])])


def ratatouille():
    # A fan of overlapping slices on a low oval of red sauce.
    out = oval("sauce", 4, 4, 12, 12, 1.5, 2.2)
    for i, (x, z, m) in enumerate(((4, 6, "aubergine"), (5, 5, "squash"), (6, 5, "tomato"),
                                    (7, 5, "pepper"), (8, 5, "aubergine"), (9, 6, "squash"),
                                    (9, 8, "tomato"), (8, 9, "aubergine"), (7, 9, "squash"),
                                    (6, 9, "tomato"), (5, 8, "onion"))):
        h = 2.9 + .13 * i
        out.append(box(m, x, z, x+2, z+3, 2.2, h))
        out.append(box(m, x, z+1, x+2, z+2, h, h+.35))
    return out + [ribbon("herb", 7, 9, 3.98, 2.25, -45), ribbon("herb", 8, 9, 3.98, 1.8, 22.5)]


register("ratatouille", ratatouille, marks=[("squash", 3, [(7, 10), (10, 7)]), ("tomato", 3, [(6, 6), (9, 9)])])


def chop_pasta():
    return [
        *oval("pasta", 4, 4, 12, 12, 1.5, 2.6),
        *oval("pasta", 5, 5, 11, 11, 2.6, 3.15),
        *oval("sauce", 5, 5, 11, 10, 3.15, 3.45),
        *oval("lamb", 5, 5, 10, 10, 3.45, 4.7),
        box("bone", 9, 5, 12.2, 6, 4, 4.85, -22.5, "z"),
        box("bone", 11.3, 4.7, 12.4, 6.3, 3.6, 4.85),
        ribbon("pasta", 7, 10.8, 2.93, 3.6, -22.5), ribbon("pasta", 10.6, 9, 3, 3, 45),
        ribbon("pasta", 5, 10, 2.48, 2.8, 45),
        box("herb", 7, 7, 8, 8, 4.7, 5.05), ribbon("herb", 8, 7.7, 4.68, 1.5, 45),
    ]


register("pasta_with_mutton_chop", chop_pasta, patterns={"pasta": ("2123", "1232", "2321")},
         marks=[("lamb", 1, [(5, 6), (6, 7), (7, 8), (8, 9), (8, 6), (9, 7)])])


# The broth sits at 4.35 in the shared wooden bowl. Each ingredient breaks that surface.
# Hand-place the large cuts first. Short diagonal strokes are noodles, greens or spoons.
def chunk(m, x, z, w, d, h):
    return box(m, x, z, x+w, z+d, 4.25, h)


def spoon():
    return [box("toast", 4.7, 5.5, 7, 7, 4.2, 4.65),
            box("toast", 3.45, 5.7, 5.9, 6.6, 4.93, 5.68, -45, "z")]


def soup(name, liquid, cuts, extra=(), marks=()):
    def cook():
        return [chunk(*c) for c in cuts] + list(extra)
    register(name, cook, fill=liquid, marks=marks,
             patterns={liquid: ("221222", "212233", "222322", "332221", "221212")})


soup("beef_stew", "gravy", [
    ("patty", 5, 6, 3, 2, 5.75), ("patty", 7, 5, 1, 2, 5.35), ("patty", 9, 8, 2, 2, 5.25),
    ("potato", 8, 5, 2, 2, 5.25), ("mash", 6, 9, 2, 2, 4.95),
    ("carrot", 5, 8, 1, 1, 5), ("carrot", 10, 6, 1, 2, 4.8), ("onion", 8, 9, 1, 1, 4.7)],
    [ribbon("herb", 7, 7, 5.72, 1.7, 45)], [("patty", 1, [(6, 7), (10, 8)])])

soup("chicken_soup", "stock", [
    ("chicken", 5, 6, 3, 2, 5.65), ("chicken", 8, 8, 2, 2, 5.3),
    ("carrot", 5, 9, 2, 1, 5), ("carrot", 9, 5, 1, 2, 5.25),
    ("leaf", 7, 10, 2, 1, 4.7), ("leaf", 10, 7, 1, 2, 4.9), ("onion", 7, 8, 1, 1, 4.65)],
    [ribbon("leaf", 8, 5.75, 4.3, 2, 45)], [("chicken", 3, [(6, 6), (7, 7), (9, 9)])])

soup("baked_cod_stew", "cream", [
    ("cod", 5, 6, 4, 2, 5.8), ("cod", 6, 5, 2, 1, 5.35), ("cod", 8, 9, 2, 2, 5.1),
    ("potato", 9, 6, 2, 2, 5.15), ("potato", 5, 9, 2, 1, 5),
    ("tomato", 7, 8, 1, 1, 4.85), ("tomato", 10, 9, 1, 1, 4.9)],
    marks=[("cod", 1, [(6, 6), (7, 7), (8, 6)]), ("cod", 3, [(5, 6), (7, 6)])])

soup("fish_stew", "sauce", [
    ("salmon", 5, 7, 3, 2, 5.35), ("salmon", 8, 5, 2, 2, 5.1),
    ("tomato", 7, 9, 2, 2, 4.95), ("tomato", 10, 7, 1, 2, 4.9),
    ("onion", 5, 9, 1, 1, 4.9), ("white", 9, 9, 1, 1, 4.8)],
    [box("skin", 5.8, 4.75, 6.7, 7.4, 4.6, 5.4, 45, "x"),
     box("skin", 5, 4.85, 6, 6.1, 5, 6.15, -22.5, "z"),
     box("skin", 6.2, 4.85, 7.3, 6.1, 5, 6.25, -22.5, "z")],
    [("salmon", 3, [(5, 7), (6, 8), (8, 5), (9, 6)])])

soup("bone_broth", "broth", [
    ("mushroom", 5, 8, 2, 2, 4.95), ("mushroom", 9, 6, 2, 1, 4.85),
    ("onion", 8, 10, 1, 1, 4.8), ("carrot", 5, 6, 1, 1, 5), ("carrot", 10, 8, 1, 2, 5)],
    [box("bone", 6, 7, 10, 8, 4.4, 5.45, 22.5, "z"),
     box("bone", 9, 6.4, 10.4, 7.55, 5.15, 6.35),
     box("bone", 9, 7.55, 10.4, 8.7, 5.1, 6.1)])

soup("corn_soup", "cream", [
    ("corn", 6, 7, 1, 1, 5.15), ("corn", 7, 7, 1, 1, 4.95), ("corn", 7, 8, 1, 1, 5.2),
    ("corn", 9, 6, 1, 1, 4.85), ("corn", 9, 9, 1, 1, 5), ("corn", 5, 9, 1, 1, 4.8)],
    spoon()+[ribbon("leaf", 9.25, 7.5, 4.26, 2.6, -45), ribbon("leaf", 8.6, 7.2, 4.27, 1.8, 45)],
    [("corn", 1, [(6, 10), (8, 5), (10, 8)])])

soup("noodle_soup", "stock", [
    ("chicken", 5, 5, 2, 2, 5.3), ("carrot", 10, 7, 1, 2, 4.9), ("onion", 6, 10, 1, 1, 4.8),
    ("pasta", 6, 7, 4, 2, 5), ("pasta", 7, 6, 2, 4, 4.9)],
    [ribbon("pasta", 7.4, 7.6, 4.96, 4.9, 22.5), ribbon("pasta", 8, 8.6, 4.96, 4, -22.5),
     ribbon("pasta", 9, 7, 4.92, 3.75, 45), ribbon("pasta", 6, 9.3, 4.3, 2.7, -45),
     ribbon("herb", 8, 8, 5.3, 1.8, 45)])

soup("onion_soup", "gravy", [
    ("toast", 5, 7, 4, 3, 5), ("white", 5, 7, 3, 2, 5.35),
    ("toast", 8, 5, 2, 2, 5.1), ("onion", 9, 8, 2, 1, 4.9)],
    [ribbon("onion", 9, 9.6, 4.32, 2.6, -22.5), ribbon("onion", 6, 6, 4.3, 2.4, -22.5),
     ribbon("herb", 6.6, 8, 5.32, 1.8, 45)],
    [("toast", 2, [(5, 7), (7, 8)])])

soup("vegetable_soup", "stock", [
    ("carrot", 6, 6, 2, 2, 5.25), ("carrot", 9, 9, 1, 1, 5), ("potato", 5, 8, 2, 2, 4.95),
    ("onion", 7, 9, 1, 2, 4.8), ("leaf", 8, 5, 2, 2, 5.45), ("leaf", 9, 7, 2, 1, 4.85),
    ("leaf", 8, 8, 1, 1, 5.1)],
    [ribbon("leaf", 5.4, 6.7, 4.27, 2.1, 45), ribbon("leaf", 8.4, 6.1, 5.4, 2, -22.5)])

soup("pumpkin_soup", "pumpkin", [("cream", 7, 7, 2, 2, 4.56)],
     spoon()+[ribbon("herb", 9.2, 7.4, 4.48, 2.3, -45), ribbon("herb", 8.5, 7.4, 4.49, 1.5, 22.5)],
     [("cream", 3, [(6, 6), (7, 6), (9, 7), (9, 8), (8, 9), (7, 9), (6, 8)]),
      ("pumpkin", 1, [(5, 8), (6, 10), (9, 10), (10, 8)])])

soup("fruit_salad", "melon", [
    ("rind", 5, 5, 5, 1, 5.45), ("melon", 5, 6, 5, 1, 6.1),
    ("berry", 9, 7, 2, 2, 5.25), ("berry", 8, 8, 1, 1, 5.6),
    ("berry", 9, 9, 1, 1, 5.55), ("berry", 6, 9, 1, 1, 4.95),
    ("apple", 5, 7, 3, 1, 5.55), ("mash", 5, 8, 3, 1, 5.45),
    ("mash", 7, 9, 2, 2, 5), ("apple", 7, 10, 2, 1, 5.1)],
    marks=[("berry", 0, [(6, 6), (8, 6)]), ("berry", 3, [(9, 7), (8, 8)])])

soup("nether_salad", "wart", [
    ("crimson", 5, 6, 2, 2, 5.2), ("crimson", 8, 8, 2, 2, 5.25),
    ("warped", 7, 5, 2, 2, 5.45), ("warped", 6, 9, 2, 1, 5.1),
    ("wart", 10, 7, 1, 2, 5.5), ("wart", 5, 8, 1, 1, 5)],
    [box("crimson", 4.8, 6, 7.2, 8, 5.2, 5.9), box("warped", 7, 5, 10, 7, 5.45, 6.15)],
    [("crimson", 3, [(5, 6), (6, 7), (9, 9)]), ("warped", 3, [(8, 5), (9, 6)])])


# Rice, rolls and pet servings. Two offset tiers make a mound with distinct grains.
def rice_heap(fried):
    grain = "fried" if fried else "rice"
    out = [*oval(grain, 5, 5, 11, 11, 4.35, 5.1), *oval(grain, 6, 6, 10, 10, 5.1, 5.85)]
    for x, z, y, angle in ((6.8, 6.8, 5.82, 22.5), (8.7, 7.2, 5.82, -45),
                            (8, 9, 5.82, 22.5), (5.5, 8, 5.05, 45), (10.2, 9, 5.06, -45)):
        out.append(ribbon(grain, x, z, y, 1.2, angle, .65, .42))
    if fried:
        out.extend([chunk("carrot", 5, 6, 1, 1, 5.48), chunk("carrot", 9, 8, 1, 1, 6.16),
                    chunk("yolk", 7, 7, 1, 1, 6.28), chunk("white", 9, 5, 1, 1, 5.55),
                    chunk("onion", 7, 10, 1, 1, 5.43)])
    return out


GRAINS = ("2321", "1223", "3212", "2232")
register("cooked_rice", partial(rice_heap, False), fill="rice", patterns={"rice": GRAINS})
register("fried_rice", partial(rice_heap, True), fill="fried", patterns={"fried": GRAINS},
         marks=[("carrot", 2, [(8, 5), (6, 9)]), ("white", 2, [(8, 8), (10, 7)]),
                ("onion", 1, [(5, 7), (7, 6)])])


def mushroom_rice():
    return [
        *oval("rice", 4, 4, 12, 12, 1.5, 2.65), *oval("rice", 5, 5, 11, 11, 2.65, 3.45),
        box("white", 8, 6, 10, 8, 3.45, 4.35), *oval("berry", 7, 5, 11, 9, 4.35, 4.95),
        box("berry", 8, 6, 10, 8, 4.95, 5.45),
        box("white", 6, 7, 7, 9, 3.45, 4), box("mushroom", 5, 7, 8, 9, 4, 4.65),
        box("mushroom", 6, 7, 7, 9, 4.65, 4.95),
        box("mushroom", 9, 9, 11, 10, 3.45, 3.94),
        box("carrot", 5, 10, 6, 11, 2.6, 3.73), box("carrot", 10, 8, 11, 9, 3.45, 3.83),
        ribbon("rice", 7, 10.2, 3.4, 1.8, 22.5),
    ]


register("mushroom_rice", mushroom_rice, "wood_plate", patterns={"rice": GRAINS},
         marks=[("white", 3, [(8, 6), (9, 7), (10, 6)])])


def nigiri(fish):
    out = []
    for x, z in ((4, 4), (9, 6)):
        out.extend([*oval("rice", x, z, x+3, z+6, 1.5, 3.25, cut=.5),
                    box(fish, x, z-.35, x+3, z+6.35, 3.25, 4.2),
                    box(fish, x, z+1, x+3, z+5, 4.2, 4.6),
                    box(fish, x, z+6, x+3, z+6.35, 2.8, 3.25)])
    return out


for fish in ("salmon", "cod"):
    register(fish+"_roll", partial(nigiri, fish), "wood_plate", turn=22.5,
             patterns={"rice": GRAINS}, marks=[
                 (fish, 3, [(x+i, z+j+i) for x, z in ((4, 4), (9, 6)) for j in (0, 3) for i in range(3)])])


def kelp_roll():
    return [
        box("kelp", 6, 4, 10, 12, 1.5, 5.45),
        box("kelp", 5.5, 4, 10.5, 12, 2.25, 4.75),
        box("rice", 6.25, 11.96, 9.75, 12.13, 2, 5),
        box("rice", 6.25, 3.87, 9.75, 4.04, 2, 5),
        *[box(m, x, z, x+1, z+.12, 3, 4.2) for z in (3.8, 12.08) for m, x in (("carrot", 7), ("leaf", 8))],
    ]


register("kelp_roll", kelp_roll, turn=45, patterns={"kelp": ("1212", "2112", "1121")})


def kelp_slice():
    return [*oval("kelp", 5, 5, 11, 11, 1.5, 4.45),
            *oval("rice", 6, 6, 10, 10, 4.45, 4.6, cut=.5),
            box("carrot", 7, 7, 8, 9, 4.6, 4.8), box("leaf", 8, 7, 9, 9, 4.6, 4.74)]


register("kelp_roll_slice", kelp_slice, patterns={"rice": GRAINS, "kelp": ("1212", "2112")})


def cabbage_rolls():
    out = []
    for x, z in ((4, 4), (8, 5)):
        out.extend([box("cabbage", x, z, x+3.75, z+7, 1.5, 4.6),
                    box("cabbage", x+.5, z, x+3.25, z+7, 4.6, 5.05),
                    box("leaf", x, z+3, x+3.75, z+4, 4.6, 5.18),
                    box("rice", x+.55, z+7, x+3.2, z+7.15, 2, 4.15),
                    box("patty", x+1, z+7.15, x+2, z+7.26, 2.4, 3.45),
                    box("carrot", x+2, z+7.15, x+2.75, z+7.26, 3.1, 3.9)])
    return out


register("cabbage_rolls", cabbage_rolls, turn=0, patterns={"cabbage": ("2123", "1232", "2321")})


soup("dog_food", "gravy", [
    ("patty", 5, 6, 2, 2, 5.5), ("chicken", 7, 5, 2, 2, 5.8),
    ("patty", 9, 8, 2, 2, 5.3), ("chicken", 5, 9, 2, 1, 5.15)],
    [ribbon("bone", 8, 8, 5.48, 5, 45, 1, .8),
     box("bone", 9, 5.4, 10, 7.5, 5.42, 6.4), box("bone", 10, 6, 11, 7.5, 5.45, 6.33),
     box("bone", 5, 8.7, 6, 10.3, 5.42, 6.3), box("bone", 6, 9, 7, 10.7, 5.42, 6.38)])

soup("horse_feed", "hay", [
    ("hay", 5, 5, 4, 3, 5), ("hay", 6, 8, 4, 2, 4.9),
    ("apple", 8, 6, 3, 2, 5.85), ("apple", 9, 5, 1, 1, 5.63),
    ("toast", 9, 6, 1, 1, 6.4), ("carrot", 6, 8, 4, 1, 5.5)],
    [ribbon("hay", 6, 6, 4.96, 3.3, 45), ribbon("hay", 6.6, 6.5, 4.98, 3.6, 22.5),
     ribbon("leaf", 9.9, 8.6, 5.2, 1.8, 45)], [("apple", 3, [(8, 6)])])


def custard():
    # Footed sundae glass. The rim projects past the custard, with the pale glass
    # catching light along the sides. Three glow berries and two leaves sit in cream.
    return [
        box("glass", 6, 5, 10, 11, 0, .75, top="band"),
        box("glass", 5, 6, 6, 10, .1, .75, top="band"),
        box("glass", 10, 6, 11, 10, .1, .75, top="band"),
        box("glass", 7, 7, 9, 9, .75, 3.2, top="band"),
        *oval("glass", 5, 5, 11, 11, 3.2, 4.3, top="band"),
        *oval("custard", 4.5, 4.5, 11.5, 11.5, 4.3, 7.8),
        box("glass", 5, 4.42, 5.7, 4.52, 4.3, 7.8), box("glass", 5, 11.48, 5.7, 11.58, 4.3, 7.8),
        *oval("glass", 4, 4, 12, 12, 7.8, 8.3, top="band"),
        *oval("custard", 5, 5, 11, 11, 8.3, 8.5),
        *oval("white", 6, 6, 10, 10, 8.5, 9.35),
        box("glow", 6, 7, 8, 9, 9.35, 10.9), box("glow", 8, 8, 10, 10, 9.35, 10.45),
        box("glow", 8, 6, 10, 8, 9.35, 11.35),
        box("leaf", 7, 5.5, 8, 7.4, 10.65, 11.8, 45, "z"),
        box("herb", 9, 5.6, 10, 7.7, 11.12, 12.45, 22.5, "z"),
    ]


register("glow_berry_custard", custard, "stand", marks=[
    ("glow", 3, [(6, 7), (8, 8), (8, 6)]), ("glass", 3, [(6, 4), (7, 4), (4, 7)])])
