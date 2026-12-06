"""Sculpted tabletop food for the menu and the food-serving catalog.

Each meal is its food built piece by piece on closed dishware:
- dishware: a wooden or glazed plate (a foot, a floor and a rim one pixel high with stepped corners), a wooden bowl
  (a foot, a body, walls lined inside, the contents filling it below the rim as its cap), the owner's Skillet or
  a folded paper carton painted together with its contents.
- food: PIECES below, each a box of one material (tools/menu_meal_textures.py MEALS). The meal's <dish>_top texture
  is the dish seen from above, drawn from these very pieces, so every upward face reads it by position (u = x, v = z,
  one texel a model pixel) and pieces at one height that overlap draw the same texels; a piece's sides read its
  material's rows in <dish>_side, top-aligned. A turned piece (bones, strands, the spoon) reads its material's rows on
  its sides and its material's swatch (or the top drawing) on top.

A model faces south (tools/menu_data.py: the blockstate turns it to face whoever set it down). Its pieces stay inside
the dish's outline (PlacedDishBlock.DishShape: PLATE 1..15 across and 5.5 high, BOWL 3..13 and 6.5). The writer closes
the models (model_writer.finish_closed), leaves out faces buried inside other boxes (drop_buried) and keeps faces off
each other's planes (finish_elements).
"""
import menu_kitchen
import table_produce
import model_writer
import menu_meal_textures as tex

SIDES = ("north", "south", "east", "west")
FACES = SIDES + ("up", "down")


def P(lo, hi, mat, **options):
    """A piece of food: a box from lo to hi of material `mat`. Options: rot=(axis, angle, origin) turns it (its sides
    then read its material's rows, and its top its material's swatch, or the top drawing by position with
    top="pos"); down=True draws its under face (it overhangs or arches); skip=faces left out (resting on or buried
    in something); faces_mat={face: material} for a side of another material."""
    return {"lo": lo, "hi": hi, "mat": mat, **options}


# ---------------------------------------------------------------- dishware

# Rows of the dishware side textures (tools/menu_meal_textures.py meal_wood_side and meal_glazed_side).
RIM_TOP, LIP, LINING, FOOT, UNDER = 0, 1, 6, 10, 12


def band(texture, row, lo, hi, face, rows=None):
    """The uv of a side or flat face reading `rows` (default: the face's height) of `texture` from `row`, along its
    position."""
    (x0, y0, z0), (x1, y1, z1) = lo, hi
    if face in ("north", "south"):
        return {"texture": texture, "uv": [x0, row, x1, row + (rows if rows is not None else y1 - y0)]}
    if face in ("east", "west"):
        return {"texture": texture, "uv": [z0, row, z1, row + (rows if rows is not None else y1 - y0)]}
    # up / down: a strip along the longer side; a strip running along z is turned to read the row along x
    if (z1 - z0) > (x1 - x0):
        return {"texture": texture, "uv": [z0, row, z1, row + min(rows or 1, x1 - x0)], "rotation": 90}
    return {"texture": texture, "uv": [x0, row, x1, row + min(rows or 1, z1 - z0)]}


def dish_box(lo, hi, side, faces, top=None, row=LIP, inner=()):
    """A box of dishware: its upward face by position on `top` (or the rim-top row), its sides `row` and on (the lip
    and wall rows, or the foot's), its `inner` faces (towards the food) the lining rows, its under face the
    underside rows."""
    e = {"from": list(lo), "to": list(hi), "faces": {}}
    for face in faces:
        if face == "up":
            e["faces"]["up"] = ({"texture": top, "uv": [lo[0], lo[2], hi[0], hi[2]]} if top
                                else band(side, RIM_TOP, lo, hi, "up"))
        elif face == "down":
            e["faces"]["down"] = band(side, UNDER, lo, hi, "down", rows=min(4, max(hi[0] - lo[0], hi[2] - lo[2])))
        else:
            e["faces"][face] = band(side, LINING if face in inner else row, lo, hi, face)
    return e


def plate(top="#plate", side="#plate_side"):
    """A plate 12 across: a foot, a floor with stepped corners and a rim one pixel high. The well is x and z 3..13 less
    its corner steps (rows 3 and 12 span x 4..12); food stands on the floor at y 1.5; the rim's top is at 2.5."""
    out = [dish_box((5, 0, 5), (11, 0.5, 11), side, SIDES + ("down",), row=FOOT),
           dish_box((3, 0.5, 3), (13, 1.5, 13), side, FACES, top=top, row=LIP + 1)]
    # the rim walls stand from the floor's foot to the rim's top: outer face lip over body, inner face lined
    for lo, hi, inner in (((4, 0.5, 2), (12, 2.5, 3), "south"), ((4, 0.5, 13), (12, 2.5, 14), "north"),
                          ((2, 0.5, 4), (3, 2.5, 12), "east"), ((13, 0.5, 4), (14, 2.5, 12), "west")):
        e = dish_box(lo, hi, side, FACES, inner=(inner,))
        face = e["faces"][inner]
        face["uv"][1], face["uv"][3] = LINING - 1, LINING + 1  # the floor hides its lower half
        out.append(e)
    # the stepped corners of the rim, on the floor's corners
    for x, z in ((3, 3), (12, 3), (3, 12), (12, 12)):
        out.append(dish_box((x, 1.5, z), (x + 1, 2.5, z + 1), side, ("up",) + SIDES))
    return out


def bowl(a, b, wall_top, fill_top, side="#bowl_side", contents=None):
    """A wooden bowl from a to b across that flares as it rises: a foot, a body two pixels in, a lower ring of walls
    one pixel in and the upper ring out to its full width with corners stepped twice, each ring overhanging the one
    below; the walls are lined inside. `contents` (a material) fills it to `fill_top` (below the rim), closing it.
    Returns the dish's elements and the contents' pieces."""
    m, mid = (a + b) / 2, round(1.5 + (wall_top - 1.5) * 0.4, 2)
    # the body is solid wood up to the lower ring's top (the contents start there); its sides show below that ring
    out = [dish_box((m - 3, 0, m - 3), (m + 3, 0.5, m + 3), side, SIDES + ("down",), row=FOOT),
           dish_box((a + 2, 0.5, a + 2), (b - 2, mid, b - 2), side, SIDES + ("down",), row=FOOT - (mid - 0.5))]
    lo_row = LIP + round(wall_top - mid)
    for y0, y1, k, row in ((1.5, mid, 1, lo_row), (mid, wall_top, 0, LIP)):
        i0, i1 = a + 2, b - 2  # the walls run between the stepped corners
        for lo, hi, inner in (((i0, y0, a + k), (i1, y1, a + k + 1), "south"), ((i0, y0, b - k - 1), (i1, y1, b - k), "north"),
                              ((a + k, y0, i0), (a + k + 1, y1, i1), "east"), ((b - k - 1, y0, i0), (b - k, y1, i1), "west")):
            out.append(dish_box(lo, hi, side, FACES, inner=(inner,), row=row))
    for x, z in ((a + 1, a + 1), (b - 2, a + 1), (a + 1, b - 2), (b - 2, b - 2)):
        out.append(dish_box((x, mid, z), (x + 1, wall_top, z + 1), side, FACES, row=LIP,
                            inner=("east" if x == a + 1 else "west", "south" if z == a + 1 else "north")))
    fill = []
    if contents:
        fill = [P((a + 1, mid, a + 2), (b - 1, fill_top, b - 2), contents), P((a + 2, mid, a + 1), (b - 2, fill_top, b - 1), contents)]
    return out, fill


def skillet():
    """The owner's Skillet (tools/kitchen_data.py skillet_model, its textures unchanged): a cast-iron pan 10 by 10 with
    walls two pixels high and its wooden handle to the back (north), here shortened to stay inside the dish's outline.
    The pan's floor has no top face: the stuffing's bed covers it."""
    def face(texture, uv):
        return {"texture": texture, "uv": list(uv)}
    s, b = "#pan_side", "#pan_bottom"
    out = [{"from": [3, 0, 4], "to": [13, 1, 14], "faces": {
        "down": face(b, (1, 1, 15, 15)), "north": face(s, (0, 2, 10, 3)), "south": face(s, (0, 2, 10, 3)),
        "east": face(s, (0, 2, 10, 3)), "west": face(s, (0, 2, 10, 3))}}]
    for lo, hi, sides in (((3, 1, 4), (13, 3, 5), (10, 1)), ((3, 1, 13), (13, 3, 14), (10, 1)),
                          ((3, 1, 5), (4, 3, 13), (1, 8)), ((12, 1, 5), (13, 3, 13), (1, 8))):
        wide, deep = sides
        out.append({"from": list(lo), "to": list(hi), "faces": {
            "north": face(s, (0, 0, wide, 2)), "south": face(s, (0, 0, wide, 2)),
            "east": face(s, (0, 0, deep, 2)), "west": face(s, (0, 0, deep, 2)), "up": face(s, (0, 0, 1, 1))}})
    out.append({"from": [7, 1.5, 1], "to": [9, 2.5, 4], "faces": {
        "north": face(s, (7, 7, 9, 8)), "east": face(s, (6, 7, 9, 8)), "west": face(s, (6, 7, 9, 8)),
        "up": face(s, (7, 6, 9, 9)), "down": face(s, (7, 6, 9, 9))}})
    return out


# ---------------------------------------------------------------- the meals' food

def meatball(x, z, y, mat="meatball"):
    """A meatball two and a half pixels across and under two high, rounded: two crossed boxes and a cap."""
    return [P((x, y, z + 0.5), (x + 2.5, y + 1.3, z + 2), mat), P((x + 0.5, y, z), (x + 2, y + 1.3, z + 2.5), mat),
            P((x + 0.5, y + 1.3, z + 0.5), (x + 2, y + 1.75, z + 2), mat)]


def strand(x0, x1, z, y, angle, mat, width=0.6, height=0.3):
    """A loose strand (a noodle, a julienned vegetable) lying across x0..x1 at z, turned `angle` about its middle."""
    return P((x0, y, z), (x1, y + height, z + width), mat, rot=("y", angle, ((x0 + x1) / 2, y, z + width / 2)),
             skip=("down",))


def cornbread():
    # The cut faces point towards the diner. Two halves of the domed top
    # separate slightly at the front, showing yellow crumb in the crack.
    return [
        P((4.5, 1.5, 4), (11.5, 1.9, 9), "crust"),
        P((4.5, 1.9, 4), (11.5, 4.2, 9), "crust", faces_mat={"south": "crumb"}),
        P((4.5, 4.2, 4), (11.5, 4.48, 9), "crumb"),
        P((4.5, 4.48, 4), (7, 4.85, 9), "baked"),
        P((5, 4.85, 4.5), (7, 5.12, 8.5), "baked"),
        P((8, 4.48, 4), (11.5, 4.9, 9), "baked"),
        P((8.5, 4.9, 4.5), (11, 5.28, 8.5), "baked"),
        P((7, 4.48, 4), (8, 4.88, 6), "baked"),
        # A thick torn corner on its side, with its crust still attached.
        P((4, 1.5, 9.75), (7.25, 1.88, 12), "crust"),
        P((4, 1.88, 9.75), (7.25, 3, 12), "crumb", faces_mat={"west": "crust"}),
        P((4, 3, 10), (6.75, 3.36, 12), "baked"),
        P((7.25, 1.5, 10), (7.9, 2.43, 11.5), "crumb"),
        P((9.4, 1.5, 10.1), (10.9, 2.32, 11.4), "crumb"),
        P((9.4, 2.32, 10.1), (10.45, 2.56, 11.1), "baked"),
        P((8.35, 1.5, 11.65), (9.07, 1.95, 12.25), "crumb"),
    ]


def tortilla():
    # A soft round with its back edge curling away from the griddle.
    # Shallow domes sit over the larger toasted air pockets.
    return [
        P((5, 1.5, 5), (11, 2.12, 11), "masa"),
        P((3.65, 1.5, 6), (5, 2.12, 10), "masa"),
        P((11, 1.5, 6), (12.28, 2.12, 10), "masa"),
        P((6, 1.5, 11), (10, 2.12, 12.15), "masa"),
        P((5.8, 1.59, 3.45), (10.4, 2.21, 5.18), "lip",
          rot=("x", 22.5, (8, 1.59, 5.1))),
        P((6, 2.12, 6), (8, 2.38, 8), "puff"),
        P((6, 2.38, 6), (7, 2.58, 7), "toast"),
        P((9, 2.12, 8), (11, 2.46, 9), "puff"),
        P((9, 2.46, 8), (10, 2.64, 9), "toast"),
        P((6, 2.12, 10), (7, 2.36, 11), "toast"),
    ]


def tortilla_chip():
    # The two crisp triangles in the item drawing point in opposite
    # directions. The broader chip curls up along its long back edge.
    return [
        P((6.2, 1.62, 3.62), (12, 2.25, 6.18), "curl",
          rot=("x", 22.5, (9, 1.62, 6.12))),
        P((7, 1.5, 6), (11.75, 2.14, 7.45), "fried"),
        P((7.5, 1.5, 7.45), (11.22, 2.14, 8.8), "fried"),
        P((8.23, 1.5, 8.8), (10.68, 2.14, 10), "fried"),
        P((9, 1.5, 10), (10.16, 2.14, 11.45), "fried"),
        P((8, 2.14, 7), (9, 2.4, 8), "bubble"),
        P((4, 1.5, 10.5), (8.5, 2.1, 12), "fried"),
        P((4.15, 1.5, 9), (7.6, 2.1, 10.5), "fried"),
        P((4.48, 1.65, 7.7), (6.9, 2.27, 9), "fried", down=True),
        P((5, 1.98, 6.48), (6.18, 2.62, 7.7), "fried", down=True),
        P((6, 2.1, 10), (7, 2.37, 11), "bubble"),
    ]


def apple_cider_donut():
    # Each layer has four broad arcs joined by shorter corner pieces. Both
    # edges of the ring roll inward toward the crown and the toasted base.
    pieces = []
    for bottom, top, outer, inner, material in (
            (1.5, 2.0, 4, 1.75, "crust"),
            (2.0, 3.5, 4.5, 1.25, "cake"),
            (3.5, 4.25, 4, 1.75, "cinnamon")):
        for lo, hi in ((8 - outer, 8 - inner), (8 + inner, 8 + outer)):
            pieces.append(P((6, bottom, lo), (10, top, hi), material, down=True))
            pieces.append(P((lo, bottom, 6), (hi, top, 10), material, down=True))
        # The corners reach partway into the hole, leaving the plate visible.
        corner_outer = outer - 1
        corner_inner = inner - 0.5
        corners = ((8 - corner_outer, 8 - corner_inner), (8 + corner_inner, 8 + corner_outer))
        for x0, x1 in corners:
            for z0, z1 in corners:
                pieces.append(P((x0, bottom, z0), (x1, top, z1), material, down=True))

    # Two clumps catch the light above the finer cinnamon sugar on the crust.
    pieces.append(P((6, 4.25, 5), (7, 4.48, 6), "sugar"))
    pieces.append(P((10, 4.25, 9), (11, 4.4, 10), "sugar"))
    return pieces


def ice_pop_stick():
    # The paddle clears the plate lip and narrows at the exposed end.
    return [P((1.5, 2.7, 7.5), (2, 3.3, 8.5), "stick"),
            P((2, 2.7, 7.25), (5, 3.3, 8.75), "stick")]


def corn_popsicle():
    """Two molded ridges of sweet corn ice, with the green husk flaring back over the paddle."""
    return ice_pop_stick() + [
        P((5, 1.5, 6.5), (12, 2, 9.5), "ice"),
        P((5, 2, 6), (12, 3.55, 10), "ice"),
        P((12, 2.15, 7), (12.85, 3.55, 9), "ice"),
        P((6, 3.55, 6.4), (11.75, 4.18, 7.6), "ridge"),
        P((6, 3.55, 8.4), (11.75, 4.05, 9.6), "ridge"),
        P((4.5, 2.2, 6), (5, 3.55, 10), "husk"),
        P((4.5, 3.55, 6), (6, 3.9, 10), "husk"),
        P((5, 3.9, 6), (6, 4.15, 7), "leaf"),
        P((4, 2.8, 5), (5.5, 3.72, 6), "leaf"),
        P((3, 3, 4.5), (4, 3.55, 5.5), "leaf"),
        P((4.25, 2.5, 10), (5.25, 3.38, 11), "husk"),
        P((3.5, 2.65, 10.5), (4.25, 3.2, 11.5), "leaf"),
    ]


def melon_popsicle():
    """A watermelon ice with rind and pith bands all the way around the bar."""
    pieces = ice_pop_stick()
    for start, end, material in ((5, 6, "rind"), (6, 7, "pith"), (7, 12, "melon")):
        pieces.extend([
            P((start, 1.5, 6), (end, 2, 10), material),
            P((start, 2, 5.5), (end, 3.75, 10.5), material),
            P((start, 3.75, 6), (end, 4, 10), material),
        ])
    pieces.append(P((12, 2.25, 6.5), (12.75, 3.75, 9.5), "melon"))
    for x, z in ((8, 7), (9, 9), (10, 6), (11, 8)):
        pieces.append(P((x + .12, 4, z + .18), (x + .9, 4.15, z + .82), "seed"))
    return pieces


def bacon_and_eggs():
    """Two strips of bacon across the back, each in three pieces that rise and dip (a raised piece arches clear of the
    plate), and two fried eggs in front: round whites (two crossed thin boxes) and raised yolks."""
    out = []
    for z0, start, xs in ((3, 0, (4, 6, 9, 12)), (5, 1, (3, 6, 9, 13))):
        for i in range(3):
            high = (i + start) % 2 == 1
            y0 = 1.8 if high else 1.5
            out.append(P((xs[i], y0, z0), (xs[i + 1], y0 + 0.5, z0 + 2), "bacon_high" if high else "bacon", down=high))
    for x0, (yx, yz) in ((3, (5, 9)), (8, (9, 8))):
        out += [P((x0, 1.5, 8), (x0 + 5, 1.9, 11), "white"), P((x0 + 1, 1.5, 7), (x0 + 4, 1.9, 12), "white"),
                P((yx, 1.9, yz), (yx + 2, 2.5, yz + 2), "yolk")]
    return out


def steak_and_potatoes():
    """A thick steak at the back with its fat cap, crowned with grill marks and cut across its front (the cut shows
    pink), a slice of it lying in front; a mound of mashed potato with a pat of butter, two golden roast potatoes and a
    sprig of parsley (the sides of the owner's icon)."""
    return [
        P((5, 1.5, 4), (12, 2.6, 7), "steak", faces_mat={"south": "steak_cut"}),
        P((6, 1.5, 3), (11, 2.6, 8), "steak", faces_mat={"south": "steak_cut"}),
        P((6, 2.6, 4), (11, 2.9, 7), "steak_crown"),
        P((7, 1.5, 8), (11, 1.9, 10), "slice"),
        P((3, 1.5, 9), (7, 2.3, 11), "mash"), P((4, 1.5, 8), (6, 2.3, 12), "mash"), P((4, 2.3, 9), (6, 2.8, 11), "mash"),
        P((4, 2.8, 9), (5, 3.1, 10), "butter"),
        P((7, 1.5, 10), (9, 2.6, 12), "potato"), P((9, 1.5, 10), (11, 2.4, 12), "potato"),
        P((11, 1.5, 9), (12, 1.8, 11), "parsley"), P((12, 1.5, 8), (13, 1.9, 10), "parsley"),
    ]


def chop(x, z, h, bone_x):
    """A mutton chop: the round eye of meat (two crossed boxes), its tail curling forward, and its bone running back
    and up off the plate, knuckle at the end."""
    origin = (bone_x + 0.5, 1.9, z + 1)
    tilt = ("x", 22.5, origin)
    return [P((x, 1.5, z + 0.5), (x + 3, 1.5 + h, z + 2.5), "chop"), P((x + 0.5, 1.5, z), (x + 2.5, 1.5 + h, z + 3), "chop"),
            P((x + 1, 1.5, z + 3), (x + 3, 1.5 + h * 0.6, z + 4), "chop_tail"),
            P((bone_x, 1.6, z - 2.5), (bone_x + 1, 2.4, z + 1), "bone", rot=tilt),
            P((bone_x - 0.25, 1.5, z - 3.5), (bone_x + 1.25, 2.5, z - 2.5), "knuckle", rot=tilt)]


def roasted_mutton_chops():
    """Three roast chops side by side, the middle one standing proud, their bones rising over the back of the plate;
    roast potatoes, red onion and a sprig of rosemary in front."""
    return (chop(3, 6, 1.1, 4) + chop(6, 5, 1.4, 7) + chop(9, 6, 1.1, 10) + [
        P((3, 1.5, 10), (5, 2.6, 12), "roast_potato"), P((5, 1.5, 10), (7, 2.4, 12), "roast_potato"),
        P((7.5, 1.5, 10), (9, 2.5, 12), "roast_potato"),
        P((10, 1.5, 10), (12, 2.0, 11), "onion"), P((9, 1.5, 11), (11, 2.2, 12), "onion"),
        P((4, 1.5, 9), (10, 1.75, 10), "rosemary", down=False),
    ])


def nest(steps, mat):
    """A nest of pasta: stacked rounds, each `inset` in from the one below and `height` high (a stack of crossed
    boxes)."""
    out = []
    for inset, top in steps:
        lo, hi = 3 + inset, 13 - inset
        if inset == 0:
            out += [P((3, 1.5, 5), (13, top, 11), mat), P((4, 1.5, 4), (12, top, 12), mat)]
        else:
            out.append(P((lo, 1.5, lo), (hi, top, hi), mat))
    return out


def pasta_with_meatballs():
    """A mound of spaghetti with loose strands draped over it, sauce pooled on its top and three meatballs nestled in
    it; a leaf of basil."""
    return (nest([(0, 2.2), (2, 2.9)], "spaghetti") + [
        P((6, 2.9, 6), (10, 3.3, 10), "spaghetti"),
        strand(3.5, 12.5, 6.7, 2.2, 22.5, "strand"), strand(3.5, 12.5, 9.3, 2.2, -22.5, "strand"),
        strand(4, 9, 11.4, 1.5, 22.5, "strand"),
        P((6, 3.3, 7), (10, 3.5, 9), "sauce"), P((7, 3.3, 6), (9, 3.5, 10), "sauce"),
    ] + meatball(4.5, 4.5, 2.4) + meatball(9, 5, 2.4) + meatball(6.5, 9, 2.3) + [
        P((7, 3.5, 7), (8, 3.7, 8), "basil"), P((8, 3.5, 8), (9, 3.7, 9), "basil"),
    ])


def squid_ink_pasta():
    """Squid-ink spaghetti twirled into a tall nest (each round turned further than the one below), loose strands on the
    plate; cherry tomato halves, curls of squid and parsley on top."""
    twirl = []
    for half, y0, top, angle in ((3, 2.0, 2.9, 22.5), (2.25, 2.7, 3.5, 45), (1.5, 3.3, 4.0, -22.5)):
        twirl.append(P((8 - half, y0, 8 - half), (8 + half, top, 8 + half), "ink", rot=("y", angle, (8, y0, 8)),
                       top="pos", skip=("down",)))
    return ([P((4, 1.5, 5), (12, 2.2, 11), "ink"), P((5, 1.5, 4), (11, 2.2, 12), "ink")] + twirl + [
        strand(3.2, 7, 11.8, 1.5, -22.5, "ink_strand"), strand(9.5, 12.8, 3.5, 1.5, 22.5, "ink_strand"),
        P((3, 1.5, 6), (3.6, 1.75, 9), "ink_strand"),
        strand(4.4, 11.6, 7.7, 2.2, 45, "ink_strand", height=0.35), strand(5.2, 10.8, 8.3, 2.9, -45, "ink_strand", height=0.35),
        P((4, 2.2, 8), (6, 2.9, 10), "tomato"), P((10, 2.2, 5), (12, 2.9, 7), "tomato"),
        P((9, 2.9, 9), (11, 3.3, 10), "squid"), P((5, 2.9, 6), (6, 3.3, 8), "squid"), P((10, 2.2, 10), (12, 2.6, 11), "squid"),
        P((7, 4.0, 7), (8, 4.2, 8), "parsley"), P((8, 4.0, 8), (9, 4.2, 9), "parsley"),
    ])


def vegetable_noodles():
    """A wooden bowl filled with noodles, heaped in the middle with strands draped over the heap; carrot batons, strips of
    red pepper, cabbage, onion and rings of green onion on top."""
    return [
        P((4, 3.4, 4), (12, 3.8, 12), "noodles"), P((5, 3.8, 5), (11, 4.2, 11), "noodles"),
        strand(3.5, 12.5, 7, 3.8, 22.5, "noodle_strand", height=0.4), strand(4, 12, 9.5, 3.8, -22.5, "noodle_strand", height=0.4),
        strand(4.5, 11.5, 5.2, 3.8, 45, "noodle_strand", height=0.5), strand(4.5, 11.5, 10.6, 3.8, -45, "noodle_strand", height=0.5),
        strand(5, 9, 5.5, 4.2, -22.5, "carrot", width=0.8, height=0.6), strand(8, 12, 9, 4.2, 45, "carrot", width=0.8, height=0.6),
        strand(4, 7.5, 9.6, 3.8, 22.5, "carrot", width=0.8, height=0.6),
        strand(6, 10, 7.6, 4.2, 45, "pepper", width=0.8, height=0.5), strand(9, 12, 5.3, 4.0, -45, "pepper", width=0.8, height=0.5),
        P((7, 4.2, 9), (9, 4.5, 11), "cabbage"), P((8, 3.8, 10), (10, 4.3, 12), "cabbage"),
        P((5, 4.2, 7), (6, 4.5, 8), "onion"), P((10, 4.2, 10), (11, 4.5, 11), "scallion"), P((6, 4.2, 10), (7, 4.5, 11), "scallion"),
        P((9, 4.2, 6), (10, 4.5, 7), "scallion"),
    ]


def tomato_sauce():
    """A wooden bowl of tomato sauce, two leaves of basil on it and a wooden spoon standing in it, its handle leaning on
    the rim (tilted 22.5 degrees from under the sauce so its underside meets the rim's inner edge, y 5 at z 4)."""
    lean = ("x", 22.5, (8.5, 1.69, 12))
    return [
        P((5, 4.3, 5), (7, 4.5, 6), "basil"), P((6, 4.3, 6), (8, 4.5, 7), "basil"),
        P((9, 4.3, 10), (10, 4.5, 12), "basil"), P((10, 4.3, 9), (11, 4.5, 11), "basil"),
        P((8, 1.69, 2.5), (9, 2.19, 10.5), "spoon", rot=lean),
    ]


def dumpling(x, z, floor, crown):
    """A filled crescent with tucked tips and a pressed seam rising to one high pinch."""
    return [
        P((x + 1, floor, z), (x + 4, crown - .85, z + 3), "wrapper"),
        P((x, floor, z + 1), (x + 5, crown - 1.25, z + 3), "wrapper"),
        P((x, floor, z + 3), (x + 1, floor + .95, z + 4), "wrapper"),
        P((x + 4, floor, z + 3), (x + 5, floor + 1.1, z + 4), "wrapper"),
        P((x, crown - 1.25, z + 2), (x + 1, crown - .7, z + 3), "fold"),
        P((x + 4, crown - 1.25, z + 2), (x + 5, crown - .85, z + 3), "fold"),
        P((x + 1, crown - .85, z + 1), (x + 4, crown - .32, z + 2), "fold"),
        P((x + 2, crown - .32, z + 1), (x + 3, crown, z + 2), "pinch"),
    ]


def dumplings():
    """Two hand-folded dumplings, the taller one at the back, each resting on its own cabbage leaf."""
    leaves = [
        P((3, 1.5, 4), (10, 1.85, 7), "leaf"), P((4, 1.5, 3), (9, 1.85, 8), "leaf"),
        P((6, 1.5, 9), (13, 1.75, 12), "leaf"), P((7, 1.5, 8), (12, 1.75, 13), "leaf"),
    ]
    return leaves + dumpling(4, 4, 1.85, 5.05) + dumpling(7, 9, 1.75, 4.45)


def battered_corn_dog():
    return [
        P((1.15, 2.8, 7.5), (4, 3.6, 8.5), "stick"),
        P((4, 2.15, 7), (5, 4.05, 9), "crust"),
        P((5, 1.5, 7), (12, 4.6, 9), "crust"),
        P((5, 2.05, 6), (12, 4, 7), "crust"),
        P((5, 2.05, 9), (12, 4, 10), "crust"),
        P((12, 2.55, 7), (13, 4.15, 9), "crust"),
        P((13, 2.75, 7.5), (13.5, 3.6, 8.5), "crust"),
    ]


def corn_dog():
    """Rounded fried batter with a raised ribbon of mustard across the crown."""
    pieces = battered_corn_dog()
    for x, near, far, height in ((5, 7, 8, 4.82), (6, 7, 9, 4.95), (7, 8, 9, 5),
                                 (8, 7, 9, 4.95), (9, 7, 8, 5), (10, 7, 9, 4.92), (11, 8, 9, 4.79)):
        pieces.append(P((x, 4.6, near), (x + 1, height, far), "mustard"))
    return pieces


def classic_corn_dog():
    """Alternating ribbons run over the crown and drip down the fried shell."""
    return battered_corn_dog() + [
        P((5, 4.6, 7), (6, 4.95, 8), "ketchup"),
        P((6, 4.6, 7), (7, 5.05, 9), "ketchup"),
        P((6, 4, 9), (7, 4.9, 9.7), "ketchup"),
        P((7, 4.6, 8), (8, 4.95, 9), "mustard"),
        P((8, 4.6, 7), (9, 5.1, 9), "mustard"),
        P((9, 4.6, 7), (10, 5, 9), "ketchup"),
        P((10, 4.6, 8), (11, 4.95, 9), "ketchup"),
        P((11, 4.6, 7), (12, 4.9, 9), "mustard"),
        P((9, 4, 6), (10, 4.9, 7), "leaf"),
        P((10, 4, 6), (11, 5.2, 7), "leaf"),
    ]


def popcorn_carton():
    """Folded striped paper, a rolled lip and loose clusters over a full carton."""
    pieces = [
        P((5, 0, 5), (11, 2.5, 11), "paper", down=True),
        P((4.25, 2.5, 4.25), (11.75, 6.5, 11.75), "paper", down=True),
        P((4, 6.5, 4), (12, 7.1, 5), "rim", down=True),
        P((4, 6.5, 11), (12, 7.1, 12), "rim", down=True),
        P((4, 6.5, 5), (5, 7.1, 11), "rim", down=True),
        P((11, 6.5, 5), (12, 7.1, 11), "rim", down=True),
        P((5, 6.5, 5), (11, 6.9, 11), "bed"),
    ]
    # A tall split kernel at the back, a softer mound below it and a few
    # loose lobes spilling out over the folded edge.
    pieces.extend([
        P((5, 6.9, 5), (7, 7.75, 7), "kernel"),
        P((4.6, 7.75, 6), (6, 8.1, 7), "puff", down=True),
        P((6, 7.75, 5), (7, 8.45, 6), "puff"),
        P((7, 6.9, 5), (9, 8.7, 8), "kernel"),
        P((7, 8.7, 5), (8, 9.3, 7), "puff"),
        P((8, 8.7, 6), (9, 9.05, 7), "puff"),
        P((9, 6.9, 6), (11, 8.05, 8), "kernel"),
        P((9, 8.05, 6), (10, 8.55, 7), "puff"),
        P((10, 8.05, 7), (11.45, 8.4, 8), "puff", down=True),
        P((10, 6.9, 5), (11, 7.6, 6), "puff"),
        P((5, 6.9, 7), (7, 7.55, 9), "kernel"),
        P((6, 7.55, 7), (7, 8.15, 8), "puff"),
        P((7, 6.9, 8), (10, 7.95, 10), "kernel"),
        P((7, 7.95, 8), (9, 8.35, 9), "puff"),
        P((9, 7.95, 9), (10, 8.5, 10), "puff"),
        P((5, 6.9, 9), (7, 7.7, 11), "kernel"),
        P((5, 7.7, 9), (6, 8.05, 10), "puff"),
        P((6, 7.7, 10), (7, 8.2, 11.45), "puff", down=True),
        P((8, 6.9, 10), (9, 7.4, 11), "puff"),
        P((10, 6.9, 8), (11, 7.5, 10), "puff"),
        P((9, 6.9, 10), (11, 7.3, 11), "kernel"),
    ])
    return pieces


def barbecue_stick():
    """A bent onion petal, two uneven pieces of grilled chicken and a folded strip of red pepper."""
    return [
        P((1.2, 2.85, 7.5), (14.6, 3.6, 8.5), "stick"),
        P((4, 1.95, 7), (5, 4.05, 9), "onion"),
        P((4, 2.55, 6), (5, 4.35, 7), "onion"),
        P((4, 2.35, 9), (5, 3.8, 10), "onion"),
        P((5, 1.5, 7), (8, 4.15, 9), "chicken"),
        P((5, 2.1, 6), (7, 3.95, 7), "chicken"),
        P((6, 1.95, 9), (8, 3.65, 10), "chicken"),
        P((6, 4.15, 7), (8, 4.55, 9), "chicken"),
        P((8, 1.85, 7), (9, 4.3, 10), "pepper"),
        P((8, 2.4, 6), (10, 4.65, 7), "pepper"),
        P((9, 2.3, 9), (10, 4.55, 10), "pepper"),
        P((9, 1.5, 7), (13, 4.25, 9), "seared"),
        P((10, 1.8, 6), (13, 4, 7), "seared"),
        P((10, 2, 9), (12, 4.45, 10), "seared"),
        P((10, 4.25, 7), (12, 4.95, 9), "seared"),
    ]


def corn_cob():
    """A shucked ear with a cut stem, a blunt heel and a tip that tapers in two steps."""
    pieces = [
        P((2, 2.8, 7.5), (3.25, 3.65, 8.5), "stem"),
        P((3.25, 2.1, 6.6), (4, 4.35, 9.4), "ear"),
        P((4, 1.5, 7), (11, 2.25, 9), "ear"),
        P((4, 2.25, 6.25), (11, 4.2, 9.75), "ear"),
        P((4, 4.2, 7), (11, 4.65, 9), "ear"),
        P((11, 2.15, 6.55), (12, 4.35, 9.45), "ear"),
        P((12, 2.55, 7), (13, 4, 9), "ear"),
    ]
    # The broad kernels bulge past the sides. The two top rows alternate which kernels stand proud.
    for x in (4, 6, 8, 10):
        pieces.append(P((x + .08, 2.55, 6), (x + .92, 3.9, 10), "ear"))
    for x, (z, height) in enumerate(((7, 4.91), (8, 5), (7, 5.12), (8, 5.04),
                                     (7, 5.09), (8, 4.96), (7, 4.88)), start=4):
        pieces.append(P((x + .07, 4.65, z + .05), (x + .93, height, z + .95), "kernel"))
    # A couple of loose kernels in the well of the plate.
    pieces.extend([P((5, 1.5, 10), (6, 2.15, 11), "kernel"),
                   P((7, 1.5, 11), (8, 2.3, 12), "kernel")])
    return pieces


def creamed_corn():
    """Soft folds in the cream rise above the back of the bowl, with whole kernels breaking the surface."""
    pieces = [
        P((5, 4.35, 6), (11, 4.86, 9), "cream"),
        P((6, 4.35, 5), (10, 4.86, 10), "cream"),
        P((7, 4.86, 6), (10, 5.37, 8), "cream"),
        P((7, 5.37, 6), (9, 5.65, 7), "swirl"),
    ]
    for x, z, base, top in ((5, 7, 4.86, 5.3), (6, 5, 4.86, 5.42), (9, 6, 5.37, 6.07),
                            (7, 7, 5.37, 5.8), (8, 8, 4.86, 5.45), (10, 8, 4.86, 5.18),
                            (6, 9, 4.86, 5.24), (9, 10, 4.35, 4.9), (4, 8, 4.35, 4.72)):
        pieces.append(P((x, base, z), (x + 1, top, z + 1), "kernel"))
    return pieces


def cornbread_stuffing():
    """Cornbread stuffing baked in the skillet: a bed of crumbs with toasted cornbread cubes of every size heaped on it,
    some turned askew, cranberries, sage leaves and a slice of mushroom."""
    def askew(x, z, size, h, angle):
        c = (x + size / 2, 2.6, z + size / 2)
        return P((x, 2.6, z), (x + size, 2.6 + h, z + size), "crouton", rot=("y", angle, c), skip=("down",))
    return [
        P((4, 2.6, 5), (6, 3.8, 7), "cube"), P((7, 2.6, 5), (8, 3.4, 6), "cube"), P((9, 2.6, 6), (11, 3.9, 8), "cube"),
        P((5, 2.6, 8), (7, 3.6, 10), "cube"), P((8, 2.6, 9), (10, 4.0, 11), "cube"), P((10, 2.6, 11), (12, 3.4, 12), "cube"),
        P((4, 2.6, 11), (6, 3.5, 13), "cube"), P((7, 2.6, 12), (8, 3.2, 13), "cube"),
        askew(6.5, 6.5, 1.5, 1.1, 45), askew(10.5, 8.5, 1.5, 0.9, 22.5), askew(6.5, 10.5, 1.5, 0.9, -22.5),
        P((11, 2.6, 6), (12, 3.3, 7), "berry"), P((4, 2.6, 8), (5, 3.2, 9), "berry"), P((9, 2.6, 12), (10, 3.2, 13), "berry"),
        P((4, 2.6, 9), (5, 3.0, 11), "mushroom"),
        P((8, 4.0, 9), (9, 4.2, 10), "sage"), P((9, 4.0, 10), (10, 4.2, 11), "sage"), P((9, 3.9, 6), (11, 4.05, 7), "sage"),
    ]


MEALS = {
    "apple_cider_donut": {"dish": "glazed_plate", "food": apple_cider_donut},
    "cornbread": {"dish": "glazed_plate", "food": cornbread},
    "tortilla": {"dish": "wood_plate", "food": tortilla},
    "tortilla_chip": {"dish": "glazed_plate", "food": tortilla_chip},
    "cornbread_stuffing": {"dish": "skillet", "food": cornbread_stuffing, "bed": ((4, 1, 5), (12, 2.6, 13), "crumb")},
    "boiled_corn": {"dish": "glazed_plate", "food": corn_cob, "turn": 22.5},
    "roasted_corn": {"dish": "glazed_plate", "food": corn_cob, "turn": 45},
    "creamed_corn": {"dish": "bowl", "food": creamed_corn, "bowl": (3, 13, 5, 4.35, "cream")},
    "vegetable_noodles": {"dish": "bowl", "food": vegetable_noodles, "bowl": (2, 14, 4.0, 3.4, "noodles")},
    "squid_ink_pasta": {"dish": "glazed_plate", "food": squid_ink_pasta},
    "bacon_and_eggs": {"dish": "wood_plate", "food": bacon_and_eggs},
    "corn_popsicle": {"dish": "glazed_plate", "food": corn_popsicle, "turn": 22.5},
    "melon_popsicle": {"dish": "glazed_plate", "food": melon_popsicle, "turn": 45},
    "dumplings": {"dish": "wood_plate", "food": dumplings},
    "corn_dog": {"dish": "glazed_plate", "food": corn_dog, "turn": 22.5},
    "classic_corn_dog": {"dish": "glazed_plate", "food": classic_corn_dog, "turn": 22.5},
    "popcorn": {"dish": "carton", "food": popcorn_carton},
    "caramel_popcorn": {"dish": "carton", "food": popcorn_carton},
    "barbecue_stick": {"dish": "glazed_plate", "food": barbecue_stick, "turn": 45},
    "steak_and_potatoes": {"dish": "wood_plate", "food": steak_and_potatoes},
    "roasted_mutton_chops": {"dish": "wood_plate", "food": roasted_mutton_chops},
    "pasta_with_meatballs": {"dish": "glazed_plate", "food": pasta_with_meatballs},
    "tomato_sauce": {"dish": "bowl", "food": tomato_sauce, "bowl": (3, 13, 5.0, 4.3, "sauce")},
}


MEALS.update(menu_kitchen.MODELS)
MEALS.update(table_produce.MODELS)


# ---------------------------------------------------------------- writing

def side_rows(name):
    """The first row of each material in <name>_side (tools/menu_meal_textures.py draws them in this order)."""
    return tex.side_rows(name)


def food_elements(name, pieces):
    """The food's elements: upward faces read <name>_top by position, the rest their material's rows in <name>_side
    (a piece's `faces_mat` may give a side another material: a steak's cut face)."""
    rows = side_rows(name)
    swatches = tex.swatches(name)
    side_rows_of = {mat: len(tex.MEALS[name]["materials"][mat]["side"]) for mat in rows}
    out = []
    for p in pieces:
        (x0, y0, z0), (x1, y1, z1) = p["lo"], p["hi"]
        row, height = rows[p["mat"]], y1 - y0
        e = {"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": {}}
        turned = "rot" in p
        for face in FACES:
            if face in p.get("skip", ()):
                continue
            if face == "down" and not (p.get("down") or turned or MEALS[name].get("turn")):
                continue
            if face == "up" and p.get("top") == "band":
                # A lower layer seen under a projecting bun needs its own color.
                e["faces"][face] = band("#food_side", row, p["lo"], p["hi"], face)
            elif face == "up" and (not turned or p.get("top") == "pos"):
                e["faces"]["up"] = {"texture": "#food", "uv": [x0, z0, x1, z1]}
            elif face == "up" and swatches.get(p["mat"]):
                (u, v), (w, d) = swatches[p["mat"]]
                e["faces"]["up"] = {"texture": "#food_side", "uv": [u, v, u + min(w, x1 - x0), v + min(d, z1 - z0)]}
            elif face in ("up", "down"):
                e["faces"][face] = band("#food_side", row + (side_rows_of[p["mat"]] - 1 if face == "down" else 0),
                                        p["lo"], p["hi"], face)
            else:
                mat = p.get("faces_mat", {}).get(face, p["mat"])
                e["faces"][face] = band("#food_side", rows[mat], p["lo"], p["hi"], face)
                e["faces"][face]["uv"][3] = rows[mat] + min(height, side_rows_of[mat])
        if turned:
            axis, angle, origin = p["rot"]
            e["rotation"] = {"angle": angle, "axis": axis, "origin": list(origin)}
        out.append(e)
    return out


def pieces(name):
    """The food's pieces (with a bowl's contents), for the meal's model and its top texture."""
    meal = MEALS[name]
    food = meal["food"]()
    if meal["dish"].startswith("bowl"):
        _, contents = dish_elements(name)
        food = contents + food
    if "bed" in meal:
        food = [P(*meal["bed"])] + food
    return food


def dish_elements(name):
    meal = MEALS[name]
    if meal["dish"] in ("carton", "stand"):
        # These servings include their own container in the painted geometry.
        return [], None
    if meal["dish"] in ("wood_plate", "glazed_plate"):
        return plate(), None
    if meal["dish"] == "skillet":
        return skillet(), None
    a, b, wall_top, fill_top, contents = meal["bowl"]
    return bowl(a, b, wall_top, fill_top, contents=contents)


DISH_TEXTURES = {
    "carton": {},
    "stand": {},
    "wood_plate": {"plate": "meal_wood_plate_top", "plate_side": "meal_wood_side"},
    "glazed_plate": {"plate": "meal_glazed_plate_top", "plate_side": "meal_glazed_side"},
    "bowl": {"bowl_side": "meal_wood_side"},
    "skillet": {"pan_side": "skillet_side", "pan_bottom": "skillet_bottom"},
}


_OUT = {"north": (2, -1), "south": (2, 1), "west": (0, -1), "east": (0, 1), "down": (1, -1), "up": (1, 1)}


def _covered(low, high, others):
    """Subtract solid boxes from a rectangle or volume. A thin exposed rim still needs a face."""
    eps = 1e-6
    remaining = [(list(low), list(high))]
    for start, end in others:
        visible = []
        for lo, hi in remaining:
            if any(min(h, b) <= max(l, a) + eps for l, h, a, b in zip(lo, hi, start, end)):
                visible.append((lo, hi))
                continue
            # Peel off the uncovered strips. The intersection left in the middle is hidden.
            for k in range(len(lo)):
                if start[k] > lo[k] + eps:
                    edge = hi.copy()
                    edge[k] = start[k]
                    visible.append((lo.copy(), edge))
                    lo[k] = start[k]
                if end[k] < hi[k] - eps:
                    edge = lo.copy()
                    edge[k] = end[k]
                    visible.append((edge, hi.copy()))
                    hi[k] = end[k]
        if not visible:
            return True
        remaining = visible
    return False


def _buried(face, f, t, others):
    axis, sign = _OUT[face]
    plane = t[axis] if sign > 0 else f[axis]
    a, b = [k for k in range(3) if k != axis]
    # A touching neighbour covers this face only when it extends outward.
    covers = (((lo[a], lo[b]), (hi[a], hi[b])) for lo, hi in others
              if lo[axis] <= plane + 1e-6 and hi[axis] >= plane - 1e-6
              and (hi[axis] > plane + 1e-6 if sign > 0 else lo[axis] < plane - 1e-6))
    return _covered((f[a], f[b]), (t[a], t[b]), covers)


def _filled(f, t, others):
    return _covered(f, t, others)


def drop_buried(elements):
    """Leaves out what nothing can see, so the model keeps no hidden waste: first every unrotated box lying wholly
    inside other boxes (its six sides and its inside, one box at a time, judged against the boxes still kept), then
    every face of a kept box that lies wholly inside other kept boxes. No hole opens: whatever buries a face is itself
    kept and closed. Returns (boxes removed, faces dropped)."""
    def boxes(skip=None):
        return [(e["from"], e["to"]) for j, e in enumerate(elements) if not e.get("rotation") and j != skip]
    removed = 0
    changed = True
    while changed:
        changed = False
        for i, e in enumerate(elements):
            if not e.get("rotation") and _filled(e["from"], e["to"], boxes(i)) \
                    and all(_buried(face, e["from"], e["to"], boxes(i)) for face in _OUT):
                del elements[i]
                removed += 1
                changed = True
                break
    dropped = 0
    for i, e in enumerate(elements):
        if e.get("rotation"):
            continue
        for face in list(e["faces"]):
            if _buried(face, e["from"], e["to"], boxes(i)):
                del e["faces"][face]
                dropped += 1
    assert all(e["faces"] for e in elements), "an element was left with no faces"
    return removed, dropped


def textures_and_elements(name):
    """(texture keys -> texture names under block/, the finished, closed elements) of a remodelled meal."""
    meal = MEALS[name]
    dish, _ = dish_elements(name)
    food = food_elements(name, pieces(name))
    if "turn" in meal:
        # Settle every seam in local coordinates while the closure pass can still see adjoining boxes.
        # The rigid turn carries the painted faces and their coverage together.
        model_writer.finish_closed(food)
        drop_buried(food)
        for piece in food:
            piece["rotation"] = {"angle": meal["turn"], "axis": "y", "origin": [8, 0, 8]}
    elements = dish + food
    model_writer.finish_closed(elements)
    drop_buried(elements)
    model_writer.finish_elements(elements)
    kind = "bowl" if meal["dish"].startswith("bowl") else meal["dish"]
    return {"food": f"{name}_top", "food_side": f"{name}_side", **DISH_TEXTURES[kind]}, elements


def model(name, particle):
    """Both placement systems use the same dishware and keep the item's own particle sprite."""
    textures, elements = textures_and_elements(name)
    return {"parent": "minecraft:block/block",
            "textures": {"particle": particle, "dish": particle,
                         **{key: f"jugcraft:block/{value}" for key, value in textures.items()}},
            "elements": elements}
