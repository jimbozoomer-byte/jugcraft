"""Quarter patches for the driver's rug. All quarters read the same world-aligned, repeating weave."""
from PIL import Image, ImageDraw

PATCHES = ("outer", "edge_x", "edge_z", "field", "inner")
BINDING = ("#621e2e", "#c99d50", "#94363c", "#30524a", "#e7cb93")


def field():
    weave = ("#942b36", "#9a3039", "#a1343c", "#962d37")
    img = Image.new("RGB", (32, 32))
    for z in range(32):
        for x in range(32):
            img.putpixel((x, z), tuple(bytes.fromhex(weave[(3*x + z + (x//4 % 2)) % 4][1:])))
    draw = ImageDraw.Draw(img)
    for cy in (-1, 15, 31):
        for cx in (-1, 15, 31):
            # A muted diamond trellis crosses the joins. The larger four-tile knot is split over four corners.
            draw.line([(cx, cy-15), (cx+15, cy), (cx, cy+15), (cx-15, cy), (cx, cy-15)], fill="#b7554e")
            if (cx - cy) % 32:
                draw.rectangle((cx, cy, cx+1, cy+1), fill="#d08462")
            elif cx % 32 == 15:
                for dx, dz in ((0,-2), (2,0), (0,2), (-2,0)):
                    draw.rectangle((cx+dx,cy+dz,cx+dx+1,cy+dz+1), fill="#c99064")
                draw.rectangle((cx,cy,cx+1,cy+1), fill="#dfb87f")
            else:
                draw.polygon([(cx,cy-5),(cx+5,cy),(cx,cy+5),(cx-5,cy)], fill="#793441")
                for dx, dz in ((0,-3), (3,0), (0,3), (-3,0)):
                    draw.rectangle((cx+dx,cy+dz,cx+dx+1,cy+dz+1), fill="#d0a46f")
                draw.rectangle((cx,cy,cx+1,cy+1),fill="#e8c78a")
    return img


def textures(save):
    base = field()
    for kind in PATCHES:
        img = base.copy()
        draw = ImageDraw.Draw(img)
        for z in range(32):
            for x in range(32):
                # Distances from both outer edges of the quarter, measured in pixels of the full weave.
                a, b = min(x, 31-x), min(z, 31-z)
                if kind == "outer":
                    distance = min(a, b)
                elif kind == "edge_x":
                    distance = a
                elif kind == "edge_z":
                    distance = b
                elif kind == "inner":
                    # Both sides continue but the diagonal is bare floor. The braid turns around its corner.
                    distance = max(a, b)
                else:
                    continue
                if distance < len(BINDING):
                    draw.point((x,z), fill=BINDING[distance])
                    if distance == 2 and ((x if a > b else z) % 8 in (3,4)):
                        draw.point((x,z), fill="#c18a53")
        if kind == "outer":
            for x in (7,24):
                for z in (7,24):
                    draw.polygon([(x,z-2),(x+2,z),(x,z+2),(x-2,z)],fill="#d3a858")
        save("rug_" + kind, img)


def generate(model, box, save):
    textures(save)
    quarters(model, box)


def quarters(model, box):
    for quarter, west, north in (("nw",True,True), ("ne",False,True), ("se",False,False), ("sw",True,False)):
        x0, x1 = (0,8) if west else (8,16)
        z0, z1 = (0,8) if north else (8,16)
        for kind in PATCHES:
            exposed_x = kind in ("outer", "edge_x")
            exposed_z = kind in ("outer", "edge_z")
            # Binding on an exposed end sits behind the fringe. Joined ends extend right to the adjacent weave.
            start_z = z0 + (.55 if exposed_z and north else 0)
            end_z = z1 - (.55 if exposed_z and not north else 0)
            textile = box(x0,.04,start_z,x1,1,end_z,"lacquer")
            faces = textile["faces"]
            faces["up"] = {"texture":"#rug_" + kind, "uv":[x0,z0,x1,z1]}
            faces["down"]["cullface"] = "down"
            # Internal quarter seams can be exposed on a standalone model. The
            # reverse-wound face in the adjacent quarter stays inside the weave.
            exposed = {"east" if west else "west", "south" if north else "north"}
            if exposed_x:
                exposed.add("west" if west else "east")
            if exposed_z:
                exposed.add("north" if north else "south")
            for side in ("north","east","south","west"):
                if side not in exposed:
                    del faces[side]
            parts = [textile]
            if exposed_z:
                z = 0 if north else 15.45
                for x in range(x0+1, x1, 2):
                    tassel = box(x-.48,0,z,x+.48,.45,round(z+.55,2),"ivory")
                    tassel["faces"]["down"]["cullface"] = "down"
                    parts.append(tassel)
            model(f"rug_{quarter}_{kind}", parts, "rug")
