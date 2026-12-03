"""Build the photo-referenced Highland Yak, fitted tack, calf, and creative egg."""
from copy import deepcopy
import json
from math import cos, sin
from pathlib import Path
from random import Random

from PIL import Image, ImageDraw


ID = "mount_highland_yak"
ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/jugcraft"
SKIN = "menagerie/mount/model/entity/highland_yak"
CLIPS = ["animation.mount." + name for name in ("idle", "walk", "sit")]


def species():
    return dict(source="highland_yak", id=ID, name="Highland Yak", shape="yak",
                movement="land", habitat="mountain", mood="neutral", width=1.6,
                height=2.35, health=44, feed="minecraft:wheat", mount=True, model=ID,
                variants=[dict(name="silver", texture=SKIN, babyTexture=SKIN,
                               babyModel=ID + "_calf", weight=1)],
                clips=CLIPS, armorTextures={})


# Each material owns a 32-square panel. Fur strokes and the textile design follow
# the vertical UV axis on both flanks, independently of the size of each cube.
MATERIALS = {
    "silver": (218, 217, 207), "ivory": (232, 229, 215), "mane": (198, 198, 191),
    "blanket": (156, 41, 49), "horn": (49, 46, 45), "hoof": (91, 77, 64),
    "leather": (92, 43, 41), "muzzle": (178, 151, 139), "gold": (231, 163, 43),
    "sea": (43, 135, 141), "red": (179, 46, 60), "green": (81, 126, 79),
    "blue": (57, 88, 148), "cream": (232, 195, 128), "dark": (39, 36, 39),
    "rope": (231, 182, 93),
}


def tile(material):
    i = list(MATERIALS).index(material)
    return i % 4 * 32, i // 4 * 32


def shade(rgb, change):
    return tuple(max(0, min(255, round(c + change))) for c in rgb)


def paint_atlas():
    atlas = Image.new("RGB", (128, 128))
    rng = Random(261122)
    for name, rgb in MATERIALS.items():
        panel = Image.new("RGB", (32, 32))
        draw = ImageDraw.Draw(panel)
        for y in range(32):
            for x in range(32):
                if name in ("silver", "ivory", "mane"):
                    # Long locks catch light along one edge and darken toward the belly.
                    mottling = 6 * cos(x * .43 + y * .11) + 7 * sin(x * 1.13 - y * .10)
                    light = mottling + 7 - y * .46 + rng.choice((-2, 0, 0, 1, 2))
                elif name == "horn":
                    light = 6 * cos(y * .72 + x * .14) + 2 * cos(x * .9)
                elif name == "gold":
                    light = 16 - .75 * x - .55 * y + rng.randrange(-10, 14)
                else:
                    light = 6 * cos(x * .30 - y * .22) + rng.randrange(-5, 6)
                panel.putpixel((x, y), shade(rgb, light))
        if name == "blanket":
            for y in (1, 3, 12, 14, 24, 26, 30):
                col = {"ochre": (225, 168, 76), "jade": (45, 115, 101)}
                draw.line((0, y, 31, y), col["jade" if y in (1, 14, 26) else "ochre"])
            for y in (8, 20):
                for x in range(-1, 35, 8):
                    draw.polygon([(x-4,y),(x,y-3),(x+4,y),(x,y+3)], fill=(97, 42, 52))
                    draw.line([(x-3,y),(x,y-2),(x+3,y),(x,y+2),(x-3,y)], fill=(229, 170, 84))
                    draw.point((x, y), (83, 164, 145))
        elif name == "rope":
            for y in range(32):
                for x in range(32):
                    stripe = ("gold", "sea", "red", "green")[(y + (x % 4)) // 2 % 4]
                    panel.putpixel((x, y), MATERIALS[stripe])
        atlas.paste(panel, tile(name))
    return atlas


class YakModel:
    def __init__(self):
        self.bones = {}

    def bone(self, name, parent=None, pivot=(0, 0, 0)):
        bone = {"name": name, "pivot": list(pivot)}
        if parent:
            bone["parent"] = parent
        self.bones[name] = bone
        return name

    def box(self, bone, center, size, material, *, angle=None, pivot=None):
        origin = [round(c - d/2, 3) for c, d in zip(center, size)]
        x, y, z = size
        u, v = tile(material)
        faces = {}
        # Per-face UVs keep tilted hairs, leg cuffs and ribbons at one texel per pixel.
        for face, width, height in (("east", z, y), ("west", z, y), ("north", x, y),
                                    ("south", x, y), ("up", x, z), ("down", x, z)):
            w, h = min(32, max(1, round(width))), min(32, max(1, round(height)))
            dx = abs(round(center[2] + center[0])) % (33 - w)
            dy = abs(round(30 - center[1])) % (33 - h)
            if material == "blanket" and face in ("east", "west"):
                dy = 1
            faces[face] = {"uv": [u + dx, v + dy], "uv_size": [w, h]}
        cube = {"origin": origin, "size": list(size), "uv": faces}
        if angle:
            cube.update(rotation=list(angle), pivot=list(pivot or center))
        self.bones[bone].setdefault("cubes", []).append(cube)

    def document(self, calf=False):
        bones = []
        for name, source in self.bones.items():
            bone = deepcopy(source)
            if calf:
                if name in ("saddle", "bridle", "chests") or name.startswith("ribbon"):
                    bone.pop("cubes", None)
                bone["pivot"] = [round(n * .52, 3) for n in bone["pivot"]]
                if name.startswith("horn"):
                    bone["cubes"] = bone["cubes"][:1]
                for cube in bone.get("cubes", []):
                    for key in ("origin", "size", "pivot"):
                        if key in cube:
                            cube[key] = [round(n * .52, 3) for n in cube[key]]
            bones.append(bone)
        name = ID + ("_calf" if calf else "")
        info = dict(identifier="geometry." + name, texture_width=128, texture_height=128,
                    visible_bounds_width=4, visible_bounds_height=4, visible_bounds_offset=[0, 1.1, 0])
        return {"format_version": "1.12.0", "minecraft:geometry": [{"description": info, "bones": bones}]}


def model():
    m = YakModel()
    m.bone("root")
    body = m.bone("body", "root", (0, 18, 0))
    m.box(body, (0, 16.4, 1.4), (15, 15, 25), "silver")
    m.box(body, (0, 19.3, 8.2), (15.6, 11.3, 13), "silver", angle=(-5, 0, 0))
    m.box(body, (0, 21.0, -7.0), (15.6, 12.8, 12), "ivory", angle=(-10, 0, 0))
    m.box(body, (0, 23, -9), (13, 10, 10), "ivory")
    m.box(body, (0, 16, -11.7), (13.6, 15, 8), "mane", angle=(-8, 0, 0))
    m.box(body, (0, 12, -12.5), (10.5, 13, 6), "ivory", angle=(-10, 0, 0))

    # Uneven overlapping locks make the long skirt break into separate points.
    for side in (-1, 1):
        for j, length in enumerate((11, 12.3, 14, 15.3, 14.3, 13.4, 12, 11.4)):
            z = -11.6 + j * 3.4
            m.box(body, (side * 6.8, 18 - length/2, z), (3.0, length, 4.6),
                  "ivory" if j in (0, 1, 6) else "silver",
                  angle=(-7 + j, 0, side * (4 - j % 3)))
            m.box(body, (side * 6.5, 18.5 - length, z + .4), (2, 3.1, 2.3), "silver",
                  angle=(-9 + j, 0, side * 5))
        for j in range(3):
            m.box(body, (side*(2+j*2.2), 10.4+j, -13.5), (3.5, 8.2, 3.8), "ivory",
                  angle=(-13+j*3, 0, side*6))
    for leg, x, z in (("front_l", 5.2, -9), ("front_r", -5.2, -9),
                      ("hind_l", 5.2, 10), ("hind_r", -5.2, 10)):
        m.bone(leg, body, (x, 14, z))
        m.box(leg, (x, 9.5, z), (4.8, 10, 5), "silver")
        m.box(leg, (x, 4.3, z-.3), (3.6, 6, 3.9), "ivory")
        for toe in (-.93, .93):
            m.box(leg, (x+toe, 1.2, z-.85), (1.75, 2.4, 4.4), "hoof")
    tail = m.bone("tail", body, (0, 22, 13))
    m.box(tail, (0, 16.7, 15.2), (3.4, 11, 3.4), "silver", angle=(-13, 0, 0))
    m.box(tail, (0, 10.5, 16.8), (5, 9.5, 5.4), "ivory", angle=(-7, 0, 0))
    m.box(tail, (0, 5.7, 17.2), (3.1, 3.8, 3.6), "silver")
    head = m.bone("head", body, (0, 22, -13))
    m.box(head, (0, 21.8, -16.7), (11.8, 10.4, 9), "ivory")
    m.box(head, (0, 18.4, -20), (8.8, 8.3, 6.7), "silver", angle=(10, 0, 0))
    m.box(head, (0, 15.7, -23), (7.5, 4.3, 4.4), "muzzle")
    m.box(head, (0, 14.0, -22), (5.4, 2.8, 4.4), "ivory")
    m.box(head, (0, 25.2, -18.1), (10.3, 5.8, 8), "ivory")
    for j, length in enumerate((3.4, 4.8, 4, 3.2, 3.8)):
        m.box(head, ((j-2)*1.9, 25.8-length/2, -21.7), (2.4, length, 2.2), "ivory",
              angle=(7, 0, 8-j*4))
    bridle = m.bone("bridle", head, (0, 20, -18))
    for side in (-1, 1):
        m.box(head, (side*6.2, 22.3, -15.5), (4, 2.6, 3.3), "mane", angle=(0, side*20, -side*11))
        m.box(head, (side*4.6, 20.8, -21.4), (1.25, 1.4, 1.65), "dark")
        m.box(head, (side*2.1, 16.2, -25.15), (1.4, 1.0, .65), "dark")
        horn = m.bone("horn_" + str(side).replace("-", "minus"), head, (side*4.6, 24, -16.2))
        # Continuous arc from the brow out to a fine upturned black tip.
        for x, y, z, size, tilt in [
                (6.8,24.2,-16.3,(5.8,2.9,3),4), (10.8,25,-16.8,(4.5,2.35,2.6),21),
                (13.3,26.8,-17.3,(3.9,2,2.3),48), (14.7,29,-17.8,(3.6,1.5,1.8),68),
                (15.4,31.1,-18.0,(2.8,.85,1.05),83)]:
            m.box(horn, (side*x,y,z), size, "horn", angle=(0,0,side*tilt))
        m.box(bridle, (side*15.1,30,-17.9), (2.8,2.9,2.8), "gold", angle=(0,18,12))
        m.box(bridle, (side*15.1,30,-17.9), (3.15,1.8,1.8), "gold")
        m.box(bridle, (side*5,20.5,-19.2), (.8,.8,7.4), "leather", angle=(25,0,0))
        ribbon = m.bone("ribbon_l" if side==1 else "ribbon_r", bridle, (side*11.3,25,-16.8))
        m.box(ribbon, (side*11.3,22.8,-16.8), (1.4,4.8,1.3), "rope")
        for k, mat in enumerate(("red","cream","green","sea","blue")):
            length = (6.6,7.8,6.8,7.6,6.3)[k]
            m.box(ribbon, (side*(11.3+(k-2)*.55),20.8-length/2,-16.6+(k%2)*.48),
                  (.82,length,.8), mat, angle=((-1)**k*5,0,-side*(k-2)*7))
    saddle = m.bone("saddle", body, (0, 24, 1.8))
    m.box(saddle, (0,25.1,1.9), (15.8,1.6,14.4), "blanket")
    m.box(saddle, (0,25.95,1), (10.6,1.7,8.6), "leather")
    m.box(saddle, (0,27,-3), (11.4,3.8,2.45), "leather", angle=(-14,0,0))
    m.box(saddle, (0,27,5.1), (11.2,3.6,2.6), "leather", angle=(14,0,0))
    chest = m.bone("chests", body, (0, 19, 8))
    for side in (-1, 1):
        m.box(saddle, (side*7.9,21.1,1.9), (1.1,8.3,14.4), "blanket", angle=(0,0,-side*3))
        for k, mat in enumerate(("red","blue","gold","green","red","sea","cream","red")):
            m.box(saddle, (side*8.13,16.5, -4.2+k*1.7), (1,2.2,1.3), mat)
        m.box(saddle, (side*8.7,19.7,-.6), (.65,10.8,.95), "leather")
        m.box(saddle, (side*8.8,14.1,-.6), (.75,1.3,2.7), "gold")
        m.box(chest, (side*8.55,19.3,9), (3.6,6.6,7.6), "leather")
        m.box(chest, (side*9.0,22.3,9), (3.5,1.6,8), "blanket")
    return m


def animations():
    def wave(amp, phase=0, speed=360):
        return f"math.sin(query.anim_time * {speed} + {phase}) * {amp}"

    idle = {"head": {"rotation":[wave(2, 0, 60),wave(2.5,90,50),0]},
            "tail":{"rotation":[0,0,wave(5,0,85)]}}
    walk = {leg: {"rotation":[wave(24, phase),0,0]} for leg, phase in
            (("front_l",0),("front_r",180),("hind_l",180),("hind_r",0))}
    walk.update(head={"rotation":[wave(3,90,720),0,0]},
                tail={"rotation":[0,0,wave(8)]},
                ribbon_l={"rotation":[wave(12,70),0,0]}, ribbon_r={"rotation":[wave(12,110),0,0]})
    sit = {"body":{"position":[0,"query.is_baby ? -3.12 : -6",0]}, "head":{"rotation":[-7,0,0]}}
    for leg in ("front_l","front_r","hind_l","hind_r"):
        sit[leg] = {"rotation":[-69 if leg.startswith("front") else 69,0,0]}
    return {"format_version":"1.8.0","animations":{
        clip:{"loop":True,"animation_length":length,"bones":bones}
        for clip, bones, length in zip(CLIPS, (idle,walk,sit), (36,1,1))}}


def paint_egg():
    # Silver spotted egg, with gold and oxblood from the fitted tack.
    rows = ["................","......oooo......",".....ohhhho.....","....ohhhhWWo....",
            "....ohhWWWWo....","...ohhWWddWWo...","...ohWWddWWWo...","..ohhWWWWWgWWo..",
            "..ohWWggWggWso..","..oWWWrgWWWWso..","..oWrrrWWWssso..","..osrrWWssggso..",
            "...osssWWsggo...","...oossssssoo...",".....oooooo.....","................"]
    colors = dict(o="#594d48",h="#f4f0e0",W="#dedbd0",s="#a7a6a0",d="#716863",
                  g="#d6a044",r="#9e3d44")
    im = Image.new("RGBA",(16,16))
    for y,row in enumerate(rows):
        for x,c in enumerate(row):
            if c in colors:
                ImageDraw.Draw(im).point((x,y),fill=colors[c])
    return im


def generate_assets():
    def write(path, data):
        target = ASSETS / path
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")

    yak = model()
    for calf in (False, True):
        name = ID + ("_calf" if calf else "")
        write(f"geckolib/models/entity/menagerie/{name}.geo.json", yak.document(calf))
    write(f"geckolib/animations/entity/menagerie/{ID}.animation.json", animations())
    egg = ID + "_spawn_egg"
    write(f"items/{egg}.json", {"model":{"type":"minecraft:model","model":"jugcraft:item/"+egg}})
    write(f"models/item/{egg}.json", {"parent":"minecraft:item/generated","textures":{"layer0":"jugcraft:item/"+egg}})
    for path, im in ((SKIN,paint_atlas()), ("item/"+egg,paint_egg())):
        target = ASSETS / "textures" / (path + ".png")
        target.parent.mkdir(parents=True, exist_ok=True)
        im.save(target)


if __name__ == "__main__":
    generate_assets()
