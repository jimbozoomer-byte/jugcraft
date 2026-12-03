"""Confections, sold individually. Use the owner's seasonal and cave sweet
colours and shapes. The Christmas bowl provides its own pinwheel and canes.
"""

from functools import partial
from table_shapes import b, bead, disc, oval

COLORS = {
    "taffy": "c73367 e5487b fc6d95 ffabb3",
    "lime": "479723 72c72a b1ef3a ecff8b",
    "mint": "10877e 19b99c 42e3ba baffed",
    "aqua": "0077ab 049cd9 3cd2ff a8f6ff",
    "coal": "180e14 28171c 382321 554033",
    "caramel": "9a490f c47013 f39f23 ffcb54",
    "mallow": "d6c3bb e9ddcb f7f3e5 ffffff",
    "sherbet": "d06488 ed8faa ffa9c0 ffe3df",
}


def bonbon(mat, wrapper, ghost=False):
    out = oval(mat, 5.65, 6.2, 10.35, 9.8, 1.5, 4.45, 0.62)
    for x, X, u, U in [(4.72, 5.65, 3.57, 4.72), (10.35, 11.28, 11.28, 12.43)]:
        out.append(b(wrapper, x, 7.46, X, 8.54, 2.39, 3.47))
        out.append(b(wrapper, u, 6.6, U, 9.4, 1.91, 3.94))
        out.append(b("short" if ghost else "icing", u, 7.64, U, 8.23, 3.94, 4.16))
    if ghost:
        for x in (6.7, 8.79):
            out.append(b("coal", x, 9.8, x + 0.51, 9.91, 3.03, 3.72))
        out.append(b("coal", 7.68, 9.8, 8.32, 9.91, 2.19, 2.75))
    else:
        for x in (6.51, 8.89):
            out.extend(
                [b("icing", x, 6.2, x + 0.54, 9.8, 4.45, 4.62), b("icing", x, 9.8, x + 0.54, 9.94, 1.52, 4.62)]
            )
    return out


def sweets(name):
    if name == "candy_corn":
        out = []
        for x, z, s in [(6, 6.78, 1.1), (9.96, 7, 0.91), (8.1, 10.34, 0.8)]:
            for mat, r, lo, hi in [
                ("lemon", 1.66, 0, 1.12),
                ("blush", 1.21, 1.12, 2.55),
                ("mallow", 0.65, 2.55, 3.42),
            ]:
                out += disc(mat, x, z, r * s, 1.5 + lo * s, 1.5 + hi * s, 0.34 * s)
        return out
    if name in ("glow_gum", "hard_candy", "fizz_rocks", "cavern_jelly_bean"):
        colors = {
            "glow_gum": ["lime", "mint", "lemon"],
            "hard_candy": ["berry", "lemon", "aqua"],
            "fizz_rocks": ["rose", "blue", "aqua", "magic"],
            "cavern_jelly_bean": ["taffy", "lime", "blush"],
        }[name]
        out = []
        if name == "fizz_rocks":
            for i, (x, z, y) in enumerate(
                [
                    (5, 7, 1.5),
                    (7, 6, 1.5),
                    (9, 6, 1.5),
                    (11, 7, 1.5),
                    (6, 9, 1.5),
                    (8, 8, 1.5),
                    (10, 9, 1.5),
                    (8, 10.35, 1.5),
                    (6.23, 7, 3.08),
                    (8.14, 7, 3.08),
                    (9.37, 8.9, 3.08),
                    (7.38, 8.95, 3.08),
                    (8, 8, 4.66),
                ]
            ):
                out.append(bead(colors[i % 4], x, z, y, 1.78, 1.58))
                if i >= 9:
                    out.append(bead("ice", x - 0.3, z + 0.19, y + 1.58, 0.59, 0.18))
        else:
            for i, (x, z) in enumerate([(5.85, 6.71), (10.08, 6.86), (8.52, 10.21)]):
                mat = colors[i]
                if name == "cavern_jelly_bean":
                    out += oval(mat, x - 1.84, z - 1.07, x + 1.84, z + 0.62, 1.5, 3.11, 0.39)
                    for dx in (-1.02, 1.02):
                        out.append(bead(mat, x + dx, z + 1, 1.5, 0.76, 1.61))
                else:
                    out += disc(mat, x, z, 1.49, 1.5, 3.11)
                    if name == "glow_gum":
                        out.append(bead(mat, x, z, 3.11, 1.71, 0.45))
                out.append(bead("mallow", x - 0.44, z - 0.19, 3.56 if name == "glow_gum" else 3.11, 0.53, 0.2))
        return out
    mat = {"fudge": "ganache", "burnt_sugar": "coal", "cream_caramel": "buttermilk"}.get(name, "caramel")
    out = []
    for x, z, y in [(5.91, 7, 1.5), (9.83, 7.24, 1.5), (7.67, 10.36, 1.5), (8, 8, 3.37)]:
        out.append(b(mat, x - 1.54, z - 1.39, x + 1.54, z + 1.39, y, y + 1.87))
    if name == "cavern_caramel":
        for x in (7.37, 8.63):
            for z in (7.42, 8.58):
                out.append(bead("short", x, z, 5.24, 0.98, 0.26))
    elif name == "fudge":
        for x, z in [(7.12, 8), (8.62, 7.3), (8.43, 8.81)]:
            out.append(bead("short", x, z, 5.24, 0.64, 0.24))
    else:
        out.append(b("mocha" if mat == "coal" else "short", 6.91, 7, 7.56, 8.22, 5.24, 5.39))
    return out


def dipped(red):
    skin = "apple" if red else "caramel"
    out = disc(skin, 8, 8, 2.63, 1.5, 2.47) + disc(skin, 8, 8, 3.47, 2.47, 5.71)
    out += disc("caramel", 8, 8, 3.47, 5.71, 6.36) + disc("caramel", 8, 8, 2.52, 6.36, 6.94)
    for x, y in [(6.37, 4.29), (8.68, 5.1)]:
        out.append(b("caramel", x, 11.47, x + 0.89, 11.66, y, 6.26))
    out.append(b("short", 7.63, 7.63, 8.37, 8.37, 6.94, 12.01))
    return out


def cloud(name):
    if name == "ghost_meringue":
        out = disc("mallow", 8, 8, 3.48, 1.5, 2.71) + disc("mallow", 8, 8, 2.56, 2.71, 4.91)
        out += disc("mallow", 8, 8, 1.89, 4.91, 5.92)
        out += [bead("mallow", 7.52, 8, 5.92, 1.86, 0.9), bead("mallow", 6.87, 8, 6.82, 0.8, 0.81)]
        for x in (6.79, 8.68):
            out.append(b("coal", x, 10.56, x + 0.56, 10.69, 3.82, 4.56))
        out.append(b("ganache", 7.73, 10.56, 8.27, 10.69, 3.04, 3.54))
        return out
    mat = "sherbet" if name == "cotton_candy" else "mallow"
    out = []
    if name == "cotton_candy":
        out.extend(
            [b("short", 3.28, 7.6, 5.54, 8.4, 1.5, 2.3), b("buttermilk", 5.54, 6.89, 6.41, 9.11, 1.5, 3.45)]
        )
        x = 9
    else:
        x = 8
    out += disc(mat, x, 8, 2.52, 1.5, 5.85)
    for i, (dx, dz, y, w, h) in enumerate(
        [
            (0, 0, 5.85, 3, 1.08),
            (-0.42, 0.63, 6.93, 1.42, 0.46),
            (2.76, 0, 2.09, 1.67, 3.17),
            (-2.76, 0, 3.49, 1.62, 2.29),
            (0, 2.64, 2.31, 2.01, 2.63),
            (0, -2.64, 2.03, 1.81, 2.97),
            (1.74, 1.93, 4.11, 1.41, 1.67),
            (-1.67, -1.77, 4, 1.4, 2.06),
        ]
    ):
        # The uneven lobes sink into the core to form one puff.
        out.append(
            bead(
                ("rose" if i % 2 else "sherbet") if mat == "sherbet" else ("buttermilk" if i in (2, 6) else mat),
                x + dx,
                8 + dz,
                y,
                w,
                h,
            )
        )
    return out


def stick(name):
    if name == "marshmallow":
        return disc("mallow", 8, 8, 2.65, 1.5, 5.63)
    if name == "witchs_licorice":
        out = []
        for i in range(9):
            x = 3.55 + i * 0.98
            out.append(b("coal", x, 7.18, x + 0.98, 8.82, 1.5, 2.94))
            z = 7.18 + (i % 2) * 0.79
            out.append(b("violet", x, z, x + 0.98, z + 0.84, 2.94, 3.15))
        return out
    out = [b("short", 3.36, 7.66, 7, 8.34, 1.5, 2.18)]
    if name == "lollipop":
        out += disc("taffy", 9.4, 8, 3.19, 2.18, 3.23)
        out += disc("mallow", 9.4, 8, 2.17, 3.23, 3.38)
        out += disc("taffy", 9.4, 8, 1.37, 3.38, 3.54)
        out.append(bead("mallow", 9.4, 8, 3.54, 0.94, 0.17))
        out.append(bead("taffy", 9.4, 8, 1.5, 2.2, 0.68))
    else:
        mat = "coal" if name == "burnt_marshmallow" else "pastry"
        out.extend([b(mat, 7, 6, 11.7, 10, 1.5, 4.67), b(mat, 7, 6.61, 11.7, 9.39, 4.67, 5.31)])
        for x, z in [(7.6, 7.4), (9, 8.6), (10.55, 7.61)]:
            out.append(bead("ganache" if mat == "coal" else "mocha", x, z, 5.31, 0.83, 0.13))
        out.append(b("mocha" if mat == "coal" else "mallow", 11.7, 6.6, 11.9, 9.4, 2, 4.5))
    return out


def rock(teal):
    out = []
    for x, z, w, h, mat in [
        (6, 7, 2.2, 3, "ice"),
        (8.5, 6.21, 2.49, 4.1, "aqua"),
        (10.6, 8.65, 1.6, 2.8, "mint"),
        (7.98, 8.85, 2.88, 5.43, "mint"),
        (5.36, 10, 1.28, 1.92, "ice"),
    ]:
        out += [
            bead(mat if teal else "ice", x, z, 1.5, w, h),
            bead("seafoam" if teal else "fizz", x, z, 1.5 + h, w * 0.65, 0.52),
            bead("mallow", x, z, 2.02 + h, w * 0.31, 0.4),
        ]
    return out


def bar():
    out = [
        b("wax", 3.45, 5.76, 8.21, 10.24, 1.5, 3.02),
        b("lemon", 7.81, 5.76, 8.21, 10.24, 3.02, 3.22),
        b("ganache", 8.21, 5.92, 12.55, 10.08, 1.5, 2.41),
    ]
    for x in (8.38, 10.49):
        for z in (6.12, 8.1):
            out.append(b("ganache", x, z, x + 1.83, z + 1.77, 2.41, 3))
    out.append(b("gold", 4.33, 7.51, 6.98, 8.49, 3.02, 3.17))
    return out


def jelly(kind):
    layers = {
        "eyeball_jelly": ["apple", "berry", "apple"],
        "beast_rainbow_jelly": ["magic", "ice", "rose"],
        "wilds_glowing_jelly": ["peel", "lime", "sprout"],
    }[kind]
    out = disc(layers[0], 8, 8, 4, 1.5, 2.22) + disc(layers[1], 8, 8, 3.38, 2.22, 4.31)
    out += disc(layers[2], 8, 8, 2.68, 4.31, 5.19)
    if kind == "eyeball_jelly":
        out += disc("mallow", 8, 8, 1.89, 5.19, 6.14)
        out += [
            bead("aqua", 8, 8, 6.14, 1.97, 0.29),
            bead("coal", 8, 8, 6.43, 0.96, 0.18),
            bead("icing", 7.61, 8, 6.61, 0.33, 0.14),
        ]
    else:
        out += disc("lemon" if kind.startswith("wilds") else "mint", 8, 8, 1.58, 5.19, 5.51)
        out.append(bead("icing", 7.61, 8, 5.51, 0.68, 0.17))
    return out


def gummy(mat):
    # A single translucent-looking confection, with forked tail and raised gill.
    out = oval(mat, 3.56, 6.04, 9.98, 9.96, 1.5, 2.87, 0.78)
    out.append(b(mat, 9.98, 7.21, 11, 8.79, 1.5, 2.53))
    for z in (6.12, 8.06):
        out.append(b(mat, 11, z, 12.47, z + 1.82, 1.5, 2.64))
    out.extend(
        [
            bead("icing", 5.1, 7.39, 2.87, 0.63, 0.23),
            b(mat, 6.31, 6.76, 6.94, 9.24, 2.87, 3.16),
            b(mat, 7.17, 7.83, 8.7, 8.61, 2.87, 3.1),
        ]
    )
    return out


def scoop(out, mat, x, z, y, r):
    out.extend(disc(mat, x, z, r, y, y + 0.77))
    out.extend(disc(mat, x, z, r * 0.89, y + 0.77, y + 2.13))
    out.extend(disc(mat, x, z, r * 0.59, y + 2.13, y + 2.96))
    for dx, dz in [(-0.83, 0), (0.25, 0.83), (0.8, -0.29)]:
        out.append(bead(mat, x + dx * r, z + dz * r, y, 0.66, 0.89))


def ice(mat):
    out = []
    scoop(out, mat, 8, 8, 1.5, 3.14)
    return out


def sundae():
    out = disc("glass", 8, 8, 2.55, 0, 0.44) + [bead("glass", 8, 8, 0.44, 1.52, 1.24)]
    for mat, r, lo, hi in [
        ("gold", 1.9, 1.68, 2.36),
        ("ganache", 2.81, 2.36, 3.31),
        ("glass", 3.91, 3.31, 3.74),
        ("sherbet", 3.64, 3.74, 4.22),
    ]:
        out += disc(mat, 8, 8, r, lo, hi)
    scoop(out, "mallow", 6.34, 8.76, 4.22, 1.71)
    scoop(out, "buttermilk", 10, 8.75, 4.22, 1.62)
    scoop(out, "ganache", 8.31, 5.98, 5.29, 1.62)
    out.append(bead("berry", 6.34, 8.76, 7.18, 1.29, 0.94))
    out.extend([b("wax", 10, 6.62, 10.53, 7.15, 4.22, 9.49), b("icing", 10, 6.62, 10.53, 7.15, 9.49, 10.23)])
    return out


def install(serve, colors, sides):
    colors.update(COLORS)
    for name in (
        "candy_corn",
        "glow_gum",
        "hard_candy",
        "fizz_rocks",
        "cavern_jelly_bean",
        "caramel",
        "cavern_caramel",
        "burnt_sugar",
        "cream_caramel",
        "fudge",
    ):
        serve("jugcraft:" + name, partial(sweets, name))
    for name, mat in [
        ("ghost_taffy", "mallow"),
        ("salt_water_taffy", "aqua"),
        ("toffee", "caramel"),
        ("supps_candy", "taffy"),
    ]:
        serve(
            "jugcraft:" + name,
            partial(bonbon, mat, "short" if name == "ghost_taffy" else "rose", name == "ghost_taffy"),
        )
    for name in ("ghost_meringue", "popcorn_ball", "cotton_candy"):
        serve("jugcraft:" + name, partial(cloud, name))
    for name in ("marshmallow", "toasted_marshmallow", "burnt_marshmallow", "lollipop", "witchs_licorice"):
        serve("jugcraft:" + name, partial(stick, name), "wood_plate")
    for name in ("eyeball_jelly", "beast_rainbow_jelly", "wilds_glowing_jelly"):
        serve("jugcraft:" + name, partial(jelly, name))
    for name, func in [
        ("caramel_apple", partial(dipped, False)),
        ("cavern_caramel_apple", partial(dipped, True)),
        ("rock_candy", partial(rock, False)),
        ("pocket_rock_candy", partial(rock, True)),
        ("king_size_candy_bar", bar),
    ]:
        serve("jugcraft:" + name, func)
    for color, mat in zip(("red", "green", "yellow", "blue", "pink"), ("berry", "lime", "lemon", "aqua", "taffy")):
        serve("jugcraft:cavern_sweetish_fish_" + color, partial(gummy, mat))
    for name, mat in [("vanilla", "icing"), ("chocolate", "mocha"), ("sweetberry", "sherbet")]:
        serve("jugcraft:cavern_" + name + "_ice_cream_scoop", partial(ice, mat))
    serve("jugcraft:cavern_sundae", sundae, "stand")
