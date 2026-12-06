"""Scrapwater quay and auction scenery. Default fronts face north, wall backs touch z=16."""
import json

from PIL import Image, ImageDraw

from asset_png import save_rgba
from model_writer import element, finish_elements, texture_names, unpack
from scrapwater_cargo_art import ASSETS, PREFIX as CARGO, EXISTING, box


QUAY = "jugcraft:block/scrapwater_quay/"
LOCAL = set()


def write_model(name, model):
    path = ASSETS / "models/block" / (name + ".json")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(model, separators=(",", ":")) + "\n", encoding="utf-8")


def paint(name, image):
    LOCAL.add(name)
    save_rgba(image, ASSETS / "textures/block/scrapwater_quay" / (name + ".png"))


def tile(color):
    image = Image.new("RGB", (16, 16), color)
    return image, ImageDraw.Draw(image)


def hull_textures():
    im, p = tile("#888575")
    # Three courses, with old nail lines offset at the only butt joint.
    for y, end, base, edge, shade in (
        (0, 5, "#898878", "#aba998", "#697268"),
        (6, 10, "#97927f", "#bab09b", "#757b70"),
        (11, 15, "#808278", "#a7a699", "#6e746a"),
    ):
        p.rectangle((0, y, 15, end - 1), fill=base)
        p.line((0, y, 15, y), fill=edge)
        p.line((0, end, 15, end), fill="#4e5854")
        p.line((y % 7, y + 2, y % 7 + 4, y + 2), fill=shade)
        for x in (2, 13):
            p.point((x, y + 2), fill="#514d45")
            p.point((x + 1, y + 2), fill="#b4a28b")
    p.line((8, 6, 8, 10), fill="#62665e")
    p.line((9, 7, 9, 9), fill="#aca38e")
    p.line([(5, 4), (7, 4), (8, 3), (11, 3)], fill="#b0aa95")
    paint("hull", im)
    end = im.transpose(Image.Transpose.ROTATE_90)
    paint("deck", end)
    port = im.copy()
    p = ImageDraw.Draw(port)
    outline = [(5, 2), (10, 2), (13, 5), (13, 10), (10, 13), (5, 13), (2, 10), (2, 5)]
    p.polygon(outline, fill="#5d594b", outline="#464d47")
    p.line(outline[:3], fill="#bba36e")
    p.polygon([(5, 4), (10, 4), (11, 5), (11, 10), (10, 11), (5, 11), (4, 10), (4, 5)], fill="#8c7055")
    p.line((5, 7, 10, 7), fill="#5f5145")
    p.line((5, 8, 10, 8), fill="#ae9170")
    for x, y in ((7, 3), (12, 7), (8, 12), (3, 8)):
        p.point((x, y), fill="#ddbc7b")
    paint("plug", port)


def soft_materials():
    sail, p = tile("#c5b68e")
    p.rectangle((1, 1, 14, 14), fill="#d0c29b")
    p.line([(1, 9), (4, 8), (9, 8), (12, 6), (15, 6)], fill="#beb18c")
    for x, y in ((3, 3), (5, 12), (9, 4), (12, 10)):
        p.line((x, y, x+2, y), fill="#ddcda4")
    p.polygon([(7, 15), (15, 6), (15, 15)], fill="#9c5c4b")
    for x, y in ((8, 14), (10, 12), (12, 10), (14, 8)):
        p.line((x, y, x+1, y), fill="#ead0a0")
    paint("patched_sail", sail)

    for name, base, fold, trim in (
        ("oat_sacking", "#b99d6f", "#9c8059", "#cbb487"),
        ("flour_sacking", "#d1b994", "#b19877", "#deccaa"),
    ):
        im, p = tile(base)
        p.line([(0, 2), (3, 2), (5, 4), (8, 4)], fill=fold)
        p.line([(9, 1), (9, 3), (11, 5), (11, 8)], fill=fold)
        p.line([(2, 14), (5, 12), (6, 12)], fill=fold)
        for x, y in ((1, 5), (5, 8), (12, 11), (8, 14), (13, 2)):
            p.line((x, y, x+1, y), fill=trim)
        paint(name, im)
    # Very small floats need bright caps and a deep water-coloured base.
    for name, shade, base, lit in (
        ("float_teal", "#246567", "#429a94", "#b3dfbf"),
        ("float_blue", "#394e74", "#597b9a", "#abccce"),
        ("float_coral", "#924c40", "#c56c51", "#f2b080"),
        ("pane_honey", "#9e552c", "#dc8a35", "#f7c06b"),
        ("pane_pale", "#b36d37", "#e3a34f", "#ffe09b"),
    ):
        im, p = tile(base)
        p.polygon([(0, 9), (5, 14), (15, 11), (15, 15), (0, 15)], fill=shade)
        p.line([(2, 7), (3, 4), (6, 3)], fill=lit, width=2)
        if name.startswith("pane"):
            p.line((10, 4, 13, 1), fill=lit, width=2)
            p.line((5, 6, 9, 2), fill=lit)
        paint(name, im)


def small_faces():
    # Trade pictograms are painted onto the same framed signboard used by the key.
    key = Image.open(ASSETS / "textures/block/scrapwater_cargo/tar_cross.png").convert("RGB")
    for emblem in ("bottle", "wrench", "spool"):
        im = key.copy()
        p = ImageDraw.Draw(im)
        p.rectangle((0, 0, 15, 15), outline="#856439")
        for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
            p.point((x, y), fill="#d9ab62")
        if emblem == "bottle":
            p.polygon([(6, 2), (9, 2), (9, 6), (12, 9), (12, 12), (10, 14),
                       (5, 14), (3, 12), (3, 9), (6, 6)], fill="#93b9a2", outline="#c6dac0")
            p.rectangle((5, 10, 10, 12), fill="#4a8772")
            p.line((6, 2, 9, 2), fill="#e8b564")
        elif emblem == "wrench":
            p.line((4, 12, 11, 5), fill="#dcc079", width=3)
            p.polygon([(7, 4), (9, 2), (10, 2), (9, 5), (11, 6), (14, 4),
                       (13, 8), (11, 9), (8, 7)], fill="#d8c795")
            p.point((4, 12), fill="#805535")
        else:
            p.rectangle((5, 4, 10, 11), fill="#779491")
            for y in (5, 7, 9):
                p.line((5, y + 1, 10, y), fill="#c6cead")
            for y in (3, 12):
                p.rectangle((3, y, 12, y+1), fill="#d5aa65")
            p.line([(10, 10), (12, 10), (13, 9), (13, 7)], fill="#d1c79e")
        paint("sign_" + emblem, im)
    for freight in ("wheat", "fish", "cog"):
        im, p = tile("#69726b")
        p.rectangle((0, 0, 15, 15), outline="#464f4c")
        p.line((1, 1, 14, 1), fill="#9ba394")
        for x, y in ((1, 2), (14, 13)):
            p.point((x, y), fill="#d1bc8c")
        ink = "#e8d29b"
        if freight == "wheat":
            p.line((6, 13, 10, 3), fill=ink)
            for x, y in ((6, 11), (7, 8), (9, 6)):
                p.line((x-3, y-2, x-1, y), fill=ink, width=2)
                p.line((x+1, y, x+3, y-2), fill=ink, width=2)
        elif freight == "fish":
            p.polygon([(2, 7), (5, 5), (8, 5), (11, 7), (13, 5), (13, 11),
                       (10, 9), (8, 11), (5, 11), (2, 9)], fill=ink)
            p.point((4, 7), fill="#485958")
        else:
            p.rectangle((5, 5, 10, 10), fill=ink)
            for x, y in ((6, 3), (9, 3), (11, 6), (11, 9), (7, 11), (3, 6)):
                p.rectangle((x, y, x+1, y+1), fill=ink)
            p.rectangle((7, 7, 8, 8), fill="#53615d")
            p.line([(9, 10), (8, 9), (8, 8)], fill="#53615d")
        paint("stencil_" + freight, im)

    im, p = tile("#424947")
    p.line((1, 2, 14, 2), fill="#69716c")
    for x, y in ((2, 5), (4, 9), (10, 12), (12, 6)):
        p.line((x, y, x+2, y), fill="#616761")
    paint("ballast_iron", im)
    im, p = tile("#414c4b")
    for x, rows in ((2, ("11010", "10110", "10010", "11111", "00010", "00010")),
                    (9, ("01110", "10001", "01110", "10001", "10001", "01110"))):
        for row, dots in enumerate(rows):
            for col, dot in enumerate(dots):
                if dot == "1":
                    p.point((x+col, 4+row), fill="#e8d5b5")
    paint("weight_chalk", im)
    im, p = tile("#b44d36")
    # Stencilled lot 4 with an interrupted crossbar.
    for x, y, X, Y in ((4, 4, 5, 8), (4, 8, 10, 9), (9, 3, 10, 12)):
        p.rectangle((x, y, X, Y), fill="#ffdf9c")
    paint("lot_4", im)
    ice, p = tile("#acc9c8")
    for x, y, X, Y, fill in ((0, 2, 4, 4, "#d2dad0"), (3, 7, 8, 9, "#829fa4"),
                           (9, 12, 13, 15, "#e1e2d2"), (10, 4, 13, 6, "#91b3b9"),
                           (3, 13, 6, 14, "#c8d8d0")):
        p.rectangle((x, y, X, Y), fill=fill)
    paint("chipped_ice", ice)
    fish, p = tile("#aabdb5")
    p.rectangle((0, 0, 15, 5), fill="#64898a")
    p.line([(0, 6), (5, 6), (6, 5), (15, 5)], fill="#52817f")
    p.line((0, 12, 15, 12), fill="#d5d4ba")
    for x in (3, 7, 11):
        p.line((x, 7, x+1, 9), fill="#819c94")
    paint("silver_fish", fish)


def flashing():
    mesh = []
    box(mesh, 0, 0, 14.7, 16, 7, 16, "steel")
    box(mesh, 0, .45, 3.3, 16, 1.25, 15.6, "steel")
    box(mesh, 0, .1, 2.75, 16, 1.55, 3.85, "hoop")
    box(mesh, 10.9, 1.15, 3.2, 12.5, 1.64, 15.05, "red")
    box(mesh, 10.9, 1.4, 14.44, 12.5, 6.3, 15, "red")
    for x in (2.2, 11.3):
        box(mesh, x, 4.8, 14.35, x + .85, 5.55, 14.85, "brass")
    return mesh


def awning():
    mesh = []
    pivot = ("x", -22.5, [8, 10.4, 8.0])
    box(mesh, 0, 10.2, .65, 16, 11.1, 15.7,
        {"*": "oat_sacking", "up": "patched_sail!", "down": "patched_sail!"}, pivot)
    box(mesh, .02, 6.89, .70, 15.98, 8.13, 1.65, "tar_cross")
    for x, bottom in ((.05, 5.9), (4.02, 6.25), (8.03, 5.75), (12.04, 6.2)):
        box(mesh, x, bottom, .87, x + 3.88, 7.6, 1.46, "flour_sacking" if x < 12 else "red")
    box(mesh, .05, 12.35, 14.45, 15.95, 14.7, 16, "tar_cross")
    for x in (1.4, 13.5):
        box(mesh, x, 7.0, 14.4, x+1.15, 13.2, 16, "iron")
        box(mesh, x, 9.47, 1.6, x+1.0, 10.46, 15.0, "oak_cross", pivot)
    return mesh


def sash():
    mesh = []
    # Set four lights behind a skewed mullion and two offset meeting rails.
    for x, X, mid, lower, upper in ((1.8, 7.4, 8, "pane_pale", "pane_honey"),
                                    (7.3, 14.15, 9.4, "pane_honey", "pane_pale")):
        box(mesh, x, 2.2, 14.2, X, mid, 15.75, {"*": lower + "!"})
        box(mesh, x, mid, 14.2, X, 14.1, 15.75, {"*": upper + "!"})
        box(mesh, x-.3, mid-.5, 13.6, X+.1, mid+.55, 15.05, "tar_cross")
    box(mesh, 6.8, 1.95, 13.4, 7.8, 8.0, 15.3, "oak")
    box(mesh, 7.17, 7.9, 13.45, 8.16, 14.2, 15.31, "oak")
    for x in (.55, 13.75):
        box(mesh, x, .8, 12.7, x+1.7, 15.0, 16, "tar")
    box(mesh, .25, 13.85, 12.49, 15.72, 15.53, 16, "tar_cross")
    box(mesh, .12, .55, 11.85, 15.86, 2.35, 16, "oak_cross")
    box(mesh, 11.2, 3.0, 13.4, 12.9, 3.6, 14.55, "brass")
    return mesh


def curtain():
    mesh = []
    box(mesh, .48, 14.15, 6.7, 15.52, 15.3, 9.1, "tar_cross")
    for x in (1.0, 13.8):
        box(mesh, x, 15.05, 7.02, x+1.12, 16, 8.83, "brass")
    for x, end, colors in ((2.18, 2.0, ("float_teal", "float_blue", "float_coral")),
                          (4.88, 7.65, ("float_coral", "float_teal")),
                          (13.37, 3.95, ("float_blue", "float_coral", "float_teal"))):
        box(mesh, x-.21, end, 7.68, x+.21, 14.26, 8.15, "rope")
        for i, color in enumerate(colors):
            y = 12.4 - (12.4-end-.95) * i/(len(colors)-1)
            box(mesh, x-.72, y-.88, 7.24, x+.72, y+.82, 8.65, color)
            box(mesh, x-1.0, y-.53, 6.94, x+1.0, y+.5, 8.95, color)
            box(mesh, x-.39, y+.79, 7.53, x+.39, y+1.12, 8.35, "brass")
    return mesh


def forwarding_box():
    mesh = []
    box(mesh, 2.1, 2.65, 8.8, 13.4, 12.2, 15.8, "tar")
    box(mesh, 1.65, 11.85, 8.35, 13.85, 13.45, 16.0, "red")
    box(mesh, 2.16, 2.21, 8.52, 13.35, 3.15, 16.0, "hoop")
    box(mesh, 3.1, 7.42, 8.13, 12.2, 10.86, 9.11, "steel")
    box(mesh, 3.78, 8.23, 7.98, 11.55, 9.58, 8.38, "iron")
    box(mesh, 3.0, 10.02, 7.36, 12.38, 11.14, 8.87, "hoop")
    for x in (3.4, 11.7):
        box(mesh, x, 4.35, 8.3, x+.66, 5.07, 8.88, "brass")
    box(mesh, 13.35, 6.2, 10.75, 14.12, 7.62, 12.03, "brass")
    flag = ("x", -22.5, [13.83, 6.9, 11.4])
    box(mesh, 13.58, 6.8, 11.04, 14.01, 14.78, 11.8, "brass", flag)
    box(mesh, 13.53, 12.6, 11.38, 14.16, 14.8, 14.65, "red", flag)
    return mesh


def stencil(mark):
    mesh = []
    box(mesh, 2.3, 3.2, 15.1, 13.7, 12.8, 16, {"*": "hoop", "north": "stencil_" + mark + "!"})
    return mesh


def ballast():
    mesh = []
    for x in (1.25, 11.95):
        box(mesh, x, 0, 1, x+2.8, 1.5, 14.75, "tar")
    box(mesh, .65, 1.3, 1.2, 15.35, 2.9, 14.8, "oak_cross")
    for x in (.4, 14.3):
        box(mesh, x, 2.24, .9, x+1.28, 7.75, 15.1, "oak")
    for z in (.6, 13.92):
        box(mesh, .65, 2.3, z, 15.35, 7.6, z+1.43, "oak_cross")
    for x in (1.35, 13.25):
        box(mesh, x, 2.15, .35, x+1.2, 7.8, 1.6, "hoop")
    box(mesh, 4.75, 3.15, .35, 11.05, 6.55, .74, {"*": "tar", "north": "weight_chalk!"})
    # Thick bars with offset ends are visibly separated from one another.
    for x, z in ((2.1, 2.28), (6.1, 3.4), (10.1, 2.65)):
        box(mesh, x, 2.87, z, x+3.45, 5.25, z+9.25, "ballast_iron")
        box(mesh, x+.33, 5.25, z+.32, x+3.12, 5.66, z+8.9, "hoop")
    for x, z in ((3.1, 3.0), (3.7, 7.15), (2.65, 10.15)):
        box(mesh, x, 5.6, z, x+9.25, 7.86, z+2.35, "ballast_iron")
        box(mesh, x+.22, 7.86, z+.22, x+9.03, 8.23, z+2.13, "hoop")
    return mesh


def sacks():
    mesh = []
    for x,z,w,d,h,mat in ((.37, 6.0, 7.6, 8.6, 9.4, "oat_sacking"),
                          (6.5, 1.0, 9.0, 8.6, 6.3, "flour_sacking"),
                          (8.4, 8.85, 6.7, 6.6, 8.4, "oat_sacking")):
        # Five creased courses taper from a settled base into a gathered, knotted throat.
        for inset, low, high in ((.73, 0, .12), (.25, .12, .34), (0, .34, .60),
                                 (.38, .60, .78), (1.0, .78, .90), (1.75, .90, 1)):
            box(mesh, x+inset, h*low, z+inset, x+w-inset, h*high, z+d-inset, mat)
        cx, cz = x+w/2, z+d/2
        box(mesh, cx-1.03, h, cz-.87, cx+1.14, h+.98, cz+.85, mat)
        box(mesh, cx-1.21, h+.74, cz-1.03, cx+1.28, h+1.35, cz+.98, "rope")
        box(mesh, cx-1.51, h+1.32, cz-1.11, cx+1.49, h+2.28, cz+1.15, mat)
        box(mesh, cx+1.15, h+.12, cz-.64, cx+1.93, h+1.23, cz+.10, "rope")
    return mesh


def fish_tray():
    mesh = []
    box(mesh, .32, 0, .95, 15.68, 1.17, 15.05, "tar_cross")
    for x in (.22, 14.8):
        box(mesh, x, .72, .69, x+.98, 3.6, 15.28, "oak")
    for z in (.57, 14.21):
        box(mesh, .09, .68, z, 15.91, 3.45, z+1.12, "pale_cross")
    box(mesh, 1.19, 1.15, 1.7, 14.8, 2.74, 14.25, {"*": "chipped_ice"})
    # Three sided fish lie head to tail. Their eyes are on top, visible over the auction counter.
    for x,z,flip in ((3.2, 2.55, False), (7.62, 3.08, True), (12.05, 2.0, False)):
        def fish_part(left, low, front, right, high, back, mat):
            a,b = (10-back, 10-front) if flip else (front,back)
            box(mesh,x+left,low,z+a,x+right,high,z+b,mat)
        fish_part(-.64, 2.71, .5, .67, 3.46, 1.65, "steel")
        fish_part(-1.02, 2.71, 1.47, 1.07, 3.65, 3.1, "silver_fish")
        fish_part(-1.34, 2.71, 2.87, 1.29, 3.82, 6.5, "silver_fish")
        fish_part(-.81, 2.72, 6.4, .84, 3.54, 8.0, "silver_fish")
        fish_part(-.38, 2.75, 7.98, .45, 3.26, 9.35, "steel")
        fish_part(-1.02, 2.77, 8.92, 1.10, 3.28, 9.58, "steel")
        fish_part(-1.32, 2.77, 9.55, -.37, 3.28, 10, "steel")
        fish_part(.36, 2.77, 9.55, 1.37, 3.28, 10, "steel")
        fish_part(-.55, 3.64, 1.84, .05, 3.85, 2.46, "iron")
    box(mesh, 12.16, 2.72, 12.88, 13.22, 7.52, 13.87, "oak")
    box(mesh, 10.47, 5.39, 12.47, 14.89, 8.32, 13.36, {"*": "red", "north": "lot_4!"})
    return mesh


def output_mesh(name, mesh):
    elements = [element(a,b,mat,rotation=opts.get("rotation")) for a,b,mat,opts in map(unpack,mesh)]
    finish_elements(elements)
    textures = {m: (QUAY+m if m in LOCAL else EXISTING.get(m, CARGO+m)) for m in sorted(texture_names(mesh))}
    for part in elements:
        if all(f["texture"].startswith("#pane_") for f in part["faces"].values()):
            part["light_emission"] = 8
    particle = next((textures[m] for m in ("oak","tar","steel","hoop","pale","oat_sacking") if m in textures),
                    next(iter(textures.values())))
    write_model(name, {"parent":"minecraft:block/block", "textures":{"particle":particle, **textures}, "elements":elements})


def generate():
    hull_textures()
    soft_materials()
    small_faces()
    for model, face in (("salt_worn_hull_boards", "hull"), ("salt_worn_hull_boards_plugged", "plug")):
        textures = {side: QUAY+"hull" for side in ("north","east","south","west")}
        textures.update(north=QUAY+face, up=QUAY+"deck", down=QUAY+"deck", particle=QUAY+"hull")
        write_model(model, {"parent":"minecraft:block/cube", "textures":textures})
    for model, make_mesh in (
        ("scrap_flashing", flashing), ("spliced_sailcloth_awning", awning),
        ("crooked_amber_sash", sash), ("fishing_float_curtain", curtain), ("forwarding_box", forwarding_box),
        ("open_ballast_bin", ballast), ("tied_provision_sacks", sacks), ("fish_lot_tray", fish_tray),
    ):
        output_mesh(model, make_mesh())
    for mark in ("wheat", "fish", "cog"):
        output_mesh("freight_stencil_plate"+("" if mark == "wheat" else "_"+mark), stencil(mark))
    for emblem in ("bottle", "wrench", "spool"):
        write_model("hanging_"+emblem+"_sign", {"parent":"jugcraft:block/hanging_key_sign",
                                              "textures":{"key_face":QUAY+"sign_"+emblem}})


if __name__ == "__main__":
    generate()
