"""Shared joinery, ironwork and small pixel paintings for the December interiors.

One unit is a Minecraft model pixel. North is the front. The wood uses long runs of
related colors and occasional grain lines so a drawer reads from across the room.
"""
from math import ceil
from PIL import Image, ImageColor

FACES = ("north", "south", "west", "east", "up", "down")
ROOT = "jugcraft:block/home/"
SWATCHES = {
    "walnut": "422625 512e29 5d362c 69402e 794833",
    "mahogany": "56291f 703823 80412b 914f30 a85f38",
    "oak": "905331 a56939 b77740 c5874b d49759",
    "honey": "ad7346 bf8754 cf9764 d9a370 e6b983",
    "ebony": "24191d 2d1d22 372328 41292b 4b2e2e",
    "gilt": "a7682c c58c38 e3ad45 f5ca67 ffe499",
    "butter": "dca14a eeb953 f5ce70 ffdf89 fff0b5",
    "bronze": "65351f 844822 a85e26 b97530 d19640",
    "iron": "19161d 211e26 292630 35323c 433e45",
    "coal": "151116 20191c 2a2123 322627 423029",
    "cream": "d4c6ad e5d8c1 f1e6d2 f6ecda fff7e4",
    "linen": "af9e87 c0b197 d2c3a8 dbceb8 e5dbc3",
    "chalk": "ede1cd f4ead8 faf4e9 fdf7ed fffaf2",
    "reed": "795332 95673e ae7e49 c29156 d8a564",
    "coffee": "453226 583e2a 704e30 886136 9b7344",
    "rose": "a63c3b bd4845 d2574e dc6457 ec7868",
    "ruby": "801f2a 9c2330 bb303a d74442 ed5847",
    "pine": "16382b 1e4933 2f6138 46763b 64853f",
    "leaf": "31512d 4b6d31 6b8a38 83a440 a9bc58",
    "jade": "628275 81a394 9abbaa b6ceba d4dfc7",
    "clay": "924633 a3543e b66145 c5724d d78358",
    "wine": "432028 571e2b 752735 963542 aa4348",
    "slate": "34313a 464350 535560 666670 848491",
}


def color(value):
    return ImageColor.getrgb("#" + value.lstrip("#"))


def palette(name):
    return [color(c) for c in SWATCHES[name].split()]


def noise(x, y, salt=0):
    v = (x*1597334677 ^ y*3812015801 ^ salt*2798796415) & 0xffffffff
    v = ((v ^ (v >> 16))*0x45d9f3b) & 0xffffffff
    return (v ^ (v >> 16)) % 101


def paint(size, fn):
    img = Image.new("RGB", (size, size))
    img.putdata([fn(x,y) for y in range(size) for x in range(size)])
    return img


def materials():
    out = {}
    for name in SWATCHES:
        p = palette(name)
        wood = name in ("walnut", "mahogany", "oak", "honey", "ebony", "reed", "coffee")
        def shade(x,y):
            if wood:
                v = noise((x + 3*y)//6, y)*.68 + noise(x,y)*.32
                if y in (3,10) and 3 <= x <= 9:
                    v -= 24
            else:
                v = .62*noise(x//3,y//3) + .38*noise(x,y)
            return p[sum(v >= k for k in (15,36,65,89))]
        out[name] = paint(16, shade)
    return out


def box(x,y,z,X,Y,Z, mat, *, turn=None, glow=0, cull=False):
    """A name paints all faces. A dict overrides individual faces. Append ! to fit a painting."""
    assert x<X and y<Y and z<Z, (mat,x,y,z,X,Y,Z)
    sides = mat if isinstance(mat,dict) else {"*":mat}
    e = {"from":[round(a,4) for a in (x,y,z)], "to":[round(a,4) for a in (X,Y,Z)], "faces":{}}
    if turn:
        axis,angle,origin = turn
        # Trigonometric pivots can differ by a final bit between Windows and Linux.
        e["rotation"] = {"axis":axis,"angle":angle,"origin":[round(v, 9) for v in origin]}
    if glow:
        e["light_emission"] = glow
    for side in FACES:
        tex = sides.get(side, sides.get("*"))
        if not tex:
            continue
        u,v,w,h = {
            "north":(-X,-Y,X-x,Y-y),"south":(x,-Y,X-x,Y-y),
            "east":(-Z,-Y,Z-z,Y-y),"west":(z,-Y,Z-z,Y-y),
            "up":(x,z,X-x,Z-z),"down":(x,-Z,X-x,Z-z)
        }[side]
        w,h = min(16,w),min(16,h)
        u,v = min(u%16,16-w),min(v%16,16-h)
        uv = [0,0,16,16] if tex.endswith("!") else [round(a,4) for a in (u,v,u+w,v+h)]
        face = {"texture":"#"+tex.rstrip("!"),"uv":uv}
        if cull:
            face["cullface"] = side
        e["faces"][side] = face
    return e


def panel(mat, face, picture):
    return {"*":mat,face:picture+"!"}


def octagon(x,y,z,r,h,mat,cut=None):
    """Stepped bevels with continuous world-aligned grain across the top."""
    d = cut or round(r*.32,2)
    steps = max(1,ceil(d/.8))
    out = [box(x-r,y,z-r+d,x+r,y+h,z+r-d,mat)]
    for i in range(steps):
        a,b = i*d/steps,(i+1)*d/steps
        w = r-d+a
        out += [box(x-w,y,z-r+a,x+w,y+h,z-r+b,mat),
                box(x-w,y,z+r-b,x+w,y+h,z+r-a,mat)]
    return out


def stamp(rows, x, y, z, unit, depth, ink):
    """Read a front elevation from the player's left. Merge runs into solid rails."""
    for j,row in enumerate(rows):
        i = 0
        while i < len(row):
            k = i+1
            while k < len(row) and row[k] == row[i]:
                k += 1
            if row[i] in ink:
                yield box(x-k*unit,y-(j+1)*unit,z,x-i*unit,y-j*unit,z+depth,ink[row[i]])
            i = k


def model(parts, particle, *, gui=1):
    names = {f["texture"][1:] for p in parts for f in p["faces"].values()}
    textures = {n:("minecraft:block/"+n[3:] if n.startswith("mc_") else ROOT+n) for n in sorted(names)}
    textures["particle"] = ROOT+particle
    out = {"parent":"minecraft:block/block","textures":textures,"elements":parts}
    if gui != 1:
        out["display"] = {"gui":{"rotation":[30,225,0],"translation":[0,0,0],"scale":[gui]*3}}
    return out
