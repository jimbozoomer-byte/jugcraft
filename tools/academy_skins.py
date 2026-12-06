"""Arctus Vale: reuse Jugcraft's classic townsfolk UV and robe helper, never a new rig.

Library magic robe item textures and shady_wizard villager UV were inspected;
neither fits the existing classic player model. Original town helper supplies this skin.
"""
import argparse
from pathlib import Path
from town_skins import OUT, person, dress, faces, OVERLAY


def robes(skin, rng, tone, hair):
    ivory, blue, gold = (231, 226, 207), (56, 92, 158), (183, 147, 65)
    dress(ivory, gold)(skin, rng, tone, hair)
    for part in ("right_pants", "left_pants"):
        skin.fill(part, blue, sides=["front", "back", "left", "right"], rows=(8, 11))
        skin.fill(part, gold, sides=["front", "back", "left", "right"], rows=(11, 12))
    for part in ("right_arm", "left_arm"):
        skin.fill(part, blue, sides=["front", "back", "left", "right"], rows=(7, 9))
    for x in (2, 5):
        for y in range(1, 6):
            skin.dot("jacket", "front", x, y, blue)
    skin.dot("jacket", "front", 3, 3, gold)
    skin.dot("jacket", "front", 4, 3, gold)


def preview(image, destination):
    """Flat front/back UV projection of the actual texture; deliberately not a Minecraft screenshot."""
    from PIL import Image, ImageDraw, ImageFont
    canvas = Image.new("RGB", (720, 500), (21, 29, 44))
    draw = ImageDraw.Draw(canvas)
    title = ImageFont.load_default(size=23)
    body = ImageFont.load_default(size=15)
    draw.text((28, 22), "PROFESSOR ARCTUS VALE", font=title, fill=(235, 228, 207))
    draw.text((28, 55), "Master of Radiance / existing townsfolk model", font=body, fill=(163, 184, 219))
    for direction, origin in (("front", 135), ("back", 440)):
        view = Image.new("RGBA", (24, 32))
        parts = [("head", 8, 0), ("body", 8, 8), ("right_arm", 4, 8), ("left_arm", 16, 8),
                 ("right_leg", 8, 20), ("left_leg", 12, 20)]
        for part, x, y in parts:
            if direction == "back":
                if "arm" in part: x = 20-x
                if "leg" in part: x = 20-x
            for layer in (part, OVERLAY[part]):
                u, v, w, h = faces(layer)[direction]
                view.alpha_composite(image.crop((u, v, u+w, v+h)), (x, y))
        view = view.resize((168, 224), Image.Resampling.NEAREST)
        canvas.paste(view, (origin, 108), view)
        draw.text((origin+57, 350), direction.upper(), font=body, fill=(198, 208, 224))
    draw.text((28, 411), "Actual 64 x 64 skin / ivory robe, blue hem, gold trim", font=body, fill=(222, 225, 231))
    draw.text((28, 439), "Flat UV preview. Runtime lighting and 3D fit remain to verify.", font=body, fill=(147, 167, 194))
    destination.parent.mkdir(parents=True, exist_ok=True)
    canvas.save(destination)


# Each robe carries a personal device, visible on the back at classroom distance.
STAFF = {
    "student": (451,"354f93","9ccfd7","bc7739",["...x...","..xxx..",".x.x.x.","x..x..x",".x.x.x.","..xxx..","...x..."]),
    "verdance":(452,"355540","c6d995","d8ac49",["....xx.","...xxx.","..x.x..","xxx.x..",".xxx.xx","...xxx.","...x..."]),
    "kitchen": (453,"894634","f2dfba","df9d45",["...x...",".x.x.x.",".xxxxx.","...x...",".x.x.x.","..xxx..","...x..."]),
    "archive": (454,"493455","c88d56","ebc875",[".......","xxx.xxx","x..x..x","x..x..x","x..x..x","xxx.xxx","...x..."]),
    "tempest": (456,"233c73","bbcddf","6ebee5",["....xx.","...xx..","..xx...",".xxxxx.","...xx..","..xx...",".xx...."]),
    "magister":(457,"222340","e0b44e","ae88de",["...x...",".x.x.x.","..xxx..","xxxxxxx","..xxx..",".x.x.x.","...x..."]),
}


def uniform(role,base,trim,accent,mark):
    def draw(s,rng,tone,hair):
        dress(base,trim)(s,rng,tone,hair)
        sides=["front","back","left","right"]
        for side in ("left","right"):
            s.fill(side+"_sleeve",trim,sides=sides,rows=(7,8))
            s.fill(side+"_sleeve",accent,sides=sides,rows=(8,9))
            s.fill(side+"_pants",trim,sides=sides,rows=(9,10))
        for i in range(8):
            s.dot("jacket","front",i,8,(77,47,31))
            s.dot("jacket","front",i,min(i,7-i),trim)
        for i in (3,4):
            s.dot("jacket","front",i,8,accent)
            s.dot("jacket","front",i,4,accent)
        for y,row in enumerate(mark,2):
            for x,v in enumerate(row):
                if v=="x":s.dot("jacket","back",x,y,trim)
        if role=="kitchen":
            s.fill("hat",trim,sides=["top"])
            s.fill("hat",trim,sides=sides,rows=(0,2))
            for y in range(3,12):
                for x in range(1,7):s.dot("jacket","front",x,y,trim if y!=8 else accent)
            for side in ("left","right"):s.fill(side+"_pants",trim,sides=["front"],rows=(0,5))
        elif role=="archive":
            for x in range(1,7):s.dot("hat","front",x,4,(92,54,29))
            for x in (1,3,4,6):s.dot("hat","front",x,3,trim)
            for i in range(8):s.dot("jacket","front",i,7-i,accent)
        elif role=="magister":
            s.fill("hat",trim,sides=sides,rows=(1,2))
            for i in (0,3,4,7):s.dot("hat","front",i,0,trim)
            for i in (3,4):s.dot("hat","front",i,2,accent)
            for side in ("left","right"):s.fill(side+"_sleeve",accent,sides=sides,rows=(0,2))
        elif role=="verdance":
            for x in range(8):s.dot("hat","front",x,1+x%2,(74,111,53))
            for x in (1,4,6):s.dot("hat","front",x,1,accent)
        elif role=="tempest":
            s.fill("hat",base,sides=["top","back"])
            for face in ("left","right"):s.fill("hat",base,sides=[face],rows=(0,6))
            for x in range(8):s.dot("hat","front",x,abs(x-3)//2,trim)
        else:
            for x in range(8):
                s.dot("jacket","front",x,2+x,(107,63,36))
                s.dot("jacket","front",x,3+x,accent)
            for x in range(5,8):
                for y in range(8,12):s.dot("jacket","front",x,y,accent if y<10 else (112,62,29))
    return draw


def faculty():
    for role,(seed,*data) in STAFF.items():
        colours=[tuple(bytes.fromhex(h)) for h in data[:3]]
        person(seed,uniform(role,*colours,data[3]),clean=True).save(OUT / ("academy_"+role+".png"))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--preview-only", type=Path, help="render the existing runtime skin without rewriting it")
    args = parser.parse_args()
    if args.preview_only:
        from PIL import Image
        preview(Image.open(OUT / "academy_radiance.png").convert("RGBA"), args.preview_only)
        raise SystemExit(0)
    OUT.mkdir(parents=True, exist_ok=True)
    person(441, robes, clean=True).save(OUT / "academy_radiance.png")
    faculty()
