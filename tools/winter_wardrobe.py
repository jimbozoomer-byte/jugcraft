"""Winter Needlework's inventory and original stitch charts. Worn UVs and icons share their yarns."""
from pathlib import Path
import json

from PIL import Image, ImageDraw, ImageColor

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/jugcraft"
FUR = ROOT / "art/owner-library/originals/Edited-2026-10-18-Part2/jims mobs/textures/block/bison_fur.png"
SWEATERS = {
    "snowstar": ("8a293a", "ffecd0", ["...x...", "x..x..x", ".x.x.x.", "..xxx..", "xxxxxxx", "..xxx..", ".x.x.x."]),
    "fir_bough": ("225549", "dbdb9a", ["...x...", "..xxx..", ".xxxxx.", "...x...", "..xxx..", ".xxxxx.", "xxxxxxx"]),
    "cable_knit": ("d2b998", "78654e", [".xx..", "..xx.", "...xx", "..xx.", ".xx..", "xx..."]),
    "argyle": ("385476", "d5b27e", ["...x...", "..xxx..", ".xxxxx.", "xxxxxxx", ".xxxxx.", "..xxx..", "...x..."]),
    "candy_stripe": ("9e323a", "ffead5", ["xxx...", ".xxx..", "..xxx.", "...xxx", "x...xx", "xx...x"]),
    "snowflake": ("366e87", "e4f3ef", ["x..x..x", ".x.x.x.", "..xxx..", "xx.x.xx", "..xxx..", ".x.x.x.", "x..x..x"]),
    "hearth_plaid": ("753747", "d89c63", ["x..x...", "xxxxxxx", "x..x...", "x..x...", "xxxxxxx", "x..x..."]),
    "holly": ("28715a", "cede89", ["x.....x", "xx...xx", ".xx.xx.", "..xxx..", "...x...", "..x.x..", ".x...x."]),
    "herringbone": ("515f59", "d8cfad", ["x...x.", ".x.x..", "..x...", "x...x.", ".x.x..", "..x..."]),
    "nordic_wave": ("35435f", "d4b0ba", ["...xx...", "..x..x..", ".x....x.", "x......x", ".x....x.", "..x..x.."]),
}
# Display name, base, trim. Fur cap and parka use the owner's bison fur tile in their cuffs.
GARMENTS = {
    "black_watch_cap": ("Black Wool Watch Cap", "292e39", "68727c"),
    "brown_cable_cap": ("Brown Cable-Knit Wool Cap", "684631", "aa8254"),
    "cranberry_pom_hat": ("Cranberry Wool Pom Hat", "973044", "f6dfc4"),
    "cream_fur_cap": ("Cream Wool and Fur Cap", "af8d71", "ebe2c8"),
    "black_peacoat": ("Black Wool Peacoat", "292e39", "68727c"),
    "brown_duffle_coat": ("Brown Wool Duffle Coat", "684631", "aa8254"),
    "spruce_travel_coat": ("Spruce Travel Coat", "365849", "b6a475"),
    "fur_lined_parka": ("Fur-Lined Parka", "805e4b", "e7d4b3"),
    "black_snow_boots": ("Black Snow Boots", "292e39", "68727c"),
    "brown_snow_boots": ("Brown Snow Boots", "684631", "aa8254"),
    "black_snow_pants": ("Black Snow Pants", "303644", "5f6979"),
    "white_snow_pants": ("White Snow Pants", "e1ded2", "9cabb5"),
}
COSTUMES = {
    "candy_cane_scarf": ("Candy-Cane Scarf", "b43a43", "fff1d9"),
    "nutcracker_costume": ("Nutcracker Costume", "9d323b", "e7bf65"),
    "snowman_costume": ("Snowman Costume", "ebe8da", "4c6871"),
    "santa_outfit": ("Santa's Outfit", "a93843", "f4e6cf"),
}
STOCK = {**{f"{key}_sweater": (key.replace("_", " ").title() + " Sweater", a, b)
            for key, (a,b,_) in SWEATERS.items()}, **GARMENTS, **COSTUMES}
SHOPS = {"western_tailor": "Winter Needlework", "square_haberdasher": "The Ribbon Stall"}


def category(key):
    if key in COSTUMES:
        return "costume"
    if key.endswith("_sweater"):
        return "sweater"
    if key.endswith("_cap") or key.endswith("_hat"):
        return "hat"
    if key.endswith("_boots"):
        return "boots"
    if key.endswith("_pants"):
        return "pants"
    return "coat"


def price(key):
    return {"sweater": 18, "coat": 32, "hat": 12, "pants": 16, "boots": 14,
            "costume": 12 if key == "candy_cane_scarf" else 38}[category(key)]


def offers(shop):
    keys = COSTUMES if shop == "square_haberdasher" else (k for k in STOCK if k != "santa_outfit")
    return [["jugcraft:" + key, 1, price(key)] for key in keys]


def shade(colour, amount):
    return tuple(max(0, min(255, int(c * amount))) for c in colour)


def rgb(code):
    return ImageColor.getrgb("#" + code)


def fabric(key, face, x, y, w, h, fur=None):
    _, primary, trim = STOCK[key]
    base, accent = rgb(primary), rgb(trim)
    kind = category(key)
    top = face == "up"
    bottom = face == "down"
    if kind == "sweater":
        chart = SWEATERS[key.removesuffix("_sweater")][2]
        if not (top or bottom) and (y in (1,h-2) or 2 <= y < h-2 and chart[(y-2) % len(chart)][x % len(chart[0])] == "x"):
            base = accent
    elif kind == "coat":
        if not (top or bottom) and (y < 2 or y >= h-1):
            base = accent
        if face == "north" and y in (3,6,9) and x in (2,w-3):
            base = (210,172,99)
        if face == "north" and x == w // 2 and y > 2:
            base = shade(base,.7)
    elif kind == "hat":
        if not top and not bottom and (y >= 3 or x % 3 == 0):
            base = accent if y == 3 else shade(base,.78)
    elif kind == "boots":
        if not top and (bottom or y > h-2):
            base = (49,38,35)
        elif y in (h-5,h-3) and face == "north" and x in (1,2):
            base = accent
    elif kind == "pants" and not top and not bottom and (x == w-1 or y in (6,7,11)):
        base = accent
    if fur is not None and (("parka" in key and y < 2) or ("fur_cap" in key and y >= 3)):
        r,g,b = fur.getpixel((x % fur.width, y % fur.height))[:3]
        return shade(accent, .67 + (r+g+b) / (3*255) * .5)
    side = {"up": 1.07, "down": .70, "east": .86, "south": .90}.get(face,1)
    return shade(base, side * (1.04 if (x+y) % 3 == 0 else .97))


def equipment(key, fur):
    from decor14_textures import faces
    image = Image.new("RGBA", (64,32))
    kind = category(key)
    # Vanilla equipment bakes both mirrored limbs from the same classic-arm/leg UVs.
    boxes = {"hat": [(0,0,8,8,8)], "coat": [(16,16,8,12,4),(40,16,4,12,4)],
             "sweater": [(16,16,8,12,4),(40,16,4,12,4)], "pants": [(0,16,4,12,4),(16,16,8,12,4)],
             "boots": [(0,16,4,12,4)]}
    for u,v,w,h,d in boxes[kind]:
        for face,ox,oy,fw,fh in faces((u,v,w,h,d)):
            for y in range(fh):
                for x in range(fw):
                    if kind == "hat" and (face == "down" or face != "up" and y >= 4):
                        continue
                    if kind == "boots" and (face == "up" or face != "down" and y < 6):
                        continue
                    if kind == "pants" and u == 16 and (face == "up" or face != "down" and y < 9):
                        continue
                    if kind in ("coat","sweater") and u == 40 and (face == "down" or face != "up" and y >= 10):
                        continue
                    image.putpixel((ox+x,oy+y), (*fabric(key,face,x,y,fw,fh,fur),255))
    return image


def icon(key, fur):
    image = Image.new("RGBA",(16,16))
    draw = ImageDraw.Draw(image)
    kind = category(key)
    _,a,b = STOCK[key]
    base, trim = rgb(a), rgb(b)
    edge = shade(base,.53)
    if kind in ("sweater","coat"):
        draw.polygon([(5,2),(7,3),(9,3),(11,2),(13,4),(15,9),(12,11),(11,9),(11,14),(4,14),(4,9),(3,11),(0,9),(3,4)],fill=edge)
        for y in range(3,14):
            for x in range(1,15):
                if image.getpixel((x,y))[3] and all(image.getpixel((x+dx,y+dy))[3] for dx,dy in ((-1,0),(1,0),(0,-1),(0,1))):
                    image.putpixel((x,y),(*fabric(key,"north",x-4,y-2,8,12,fur),255))
        draw.line([(5,3),(7,5),(9,5),(11,3)],fill=trim)
        draw.line((1,9,3,10),fill=shade(trim,.86))
        draw.line((12,10,14,9),fill=shade(trim,.86))
        draw.line((5,13,10,13),fill=shade(base,1.28))
        if kind == "coat":
            draw.rectangle((4,13,11,15),fill=edge)
            draw.rectangle((5,13,10,14),fill=base)
            draw.line((7,6,7,14),fill=shade(base,.67))
            for y in (7,10,13):
                draw.point((8,y),fill=rgb("dbb975"))
                if key=="brown_duffle_coat":
                    draw.line((7,y,9,y),fill=trim)
            if "parka" in key:
                draw.line([(4,3),(5,5),(7,6)],fill=trim)
                draw.line([(11,3),(10,5),(8,6)],fill=trim)
    elif kind == "hat":
        draw.polygon([(2,13),(2,9),(4,5),(7,3),(10,3),(13,6),(14,9),(14,13)],fill=edge)
        draw.pieslice((3,4,13,14),180,360,fill=base)
        for x in (5,8,11):draw.line([(8,5),(x,9)],fill=shade(base,1.22))
        draw.rectangle((2,10,14,12),fill=trim)
        if "pom" in key:draw.ellipse((6,1,10,5),fill=trim)
    elif kind == "pants":
        draw.polygon([(3,2),(12,2),(13,14),(9,14),(8,8),(7,8),(6,14),(2,14)],fill=base,outline=edge)
        draw.line((4,4,11,4),fill=trim); draw.line((4,8,3,13),fill=trim); draw.line((10,6,11,13),fill=trim)
    elif kind == "boots":
        for left,top in ((2,2),(8,5)):
            draw.polygon([(left,top),(left+4,top),(left+4,top+5),(left+6,top+6),(left+6,top+8),(left-1,top+8)],fill=base,outline=edge)
            draw.line((left,top+1,left+3,top+1),fill=trim);draw.point((left+2,top+4),fill=trim)
    elif key == "candy_cane_scarf":
        draw.arc((2,1,12,9),0,360,fill=base,width=3)
        draw.line((6,7,4,14),fill=base,width=3); draw.line((10,6,12,11),fill=trim,width=3)
        for x,y in ((4,5),(7,2),(5,9),(4,12),(11,8)):draw.line((x,y,x+2,y+1),fill=trim)
    elif key == "nutcracker_costume":
        draw.rectangle((4,1,11,4),fill=(39,47,59));draw.line((4,4,11,4),fill=trim)
        draw.rectangle((5,5,10,8),fill=(207,158,106));draw.point((6,6),fill=edge);draw.point((9,6),fill=edge)
        draw.line((6,8,9,8),fill=(60,39,32));draw.rectangle((3,9,12,13),fill=base)
        for y in (10,12):draw.line((6,y,9,y),fill=trim)
        draw.rectangle((4,14,6,15),fill=edge);draw.rectangle((9,14,11,15),fill=edge)
    elif key == "snowman_costume":
        draw.ellipse((2,7,13,15),fill=base);draw.ellipse((4,3,11,10),fill=base)
        draw.rectangle((5,0,10,3),fill=(51,59,69));draw.line((3,3,12,3),fill=edge)
        draw.point((6,5),fill=(45,48,55));draw.point((9,5),fill=(45,48,55));draw.line((7,6,10,7),fill=(215,117,55))
        draw.line((4,9,11,9),fill=trim);draw.line((10,9,11,12),fill=trim)
    else:
        draw.polygon([(3,8),(6,2),(10,1),(13,6),(12,8),(9,5),(9,8)],fill=base)
        draw.rectangle((3,7,10,8),fill=trim);draw.ellipse((11,6,14,9),fill=trim)
        draw.polygon([(5,9),(11,9),(14,13),(12,14),(11,12),(11,15),(4,15),(4,12),(2,14),(1,12)],fill=base)
        draw.line((4,13,11,13),fill=edge);draw.point((8,13),fill=(233,194,96))
    return image


def write_json(path, obj):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(obj,indent=2,ensure_ascii=False)+"\n",encoding="utf8")


def assets(root=ASSETS):
    with Image.open(FUR) as fur:
        for key in STOCK:
            loc = "jugcraft:"+key
            write_json(root/"items"/(key+".json"), {"model":{"type":"minecraft:model","model":"jugcraft:item/"+key}})
            write_json(root/"models/item"/(key+".json"), {"parent":"minecraft:item/generated","textures":{"layer0":"jugcraft:item/"+key}})
            path = root/"textures/item"/(key+".png")
            path.parent.mkdir(parents=True,exist_ok=True)
            icon(key,fur).save(path)
            if key in COSTUMES:
                continue
            layer = "humanoid_leggings" if category(key) == "pants" else "humanoid"
            write_json(root/"equipment"/(key+".json"),{"layers":{layer:[{"texture":loc}]}})
            path = root/"textures/entity/equipment"/layer/(key+".png")
            path.parent.mkdir(parents=True,exist_ok=True)
            equipment(key,fur).save(path)


if __name__ == "__main__":
    assets()