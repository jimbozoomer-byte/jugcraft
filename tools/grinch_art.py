"""The seasonal apparition's 2× pixel atlas; UV offsets match GrinchModel's boxes.

The crimson, warm fur, leather and gold are the same pigments as Jugcraft's
Santa outfit. The face, garment folds, tufts and silhouette are drawn for this mob.
"""
from PIL import Image, ImageDraw
from winter_costumes import COLOURS


def _rgb(value):
    return tuple(bytes.fromhex(value.lstrip("#")))


def _mix(a, b, fraction):
    return tuple(round(x + (y - x) * fraction) for x, y in zip(a, b))


def _fabric(image, box, base, shadow, highlight, fur=False):
    x0, y0, x1, y1 = [2 * n for n in box]
    for y in range(y0, y1):
        for x in range(x0, x1):
            # Long broken chevrons describe a nap even at a distance. Keep values close.
            fiber = (y + ((x // 3) % 5) * 2) % (9 if fur else 19)
            if fiber < 2 and (x + 2*y) % 11 < 7:
                color = _mix(base, highlight, .57 if fur else .23)
            elif fiber > (5 if fur else 13):
                color = _mix(base, shadow, .22 if fur else .15)
            else:
                color = base
            image.putpixel((x, y), (*color, 255))


def textures():
    skin = Image.new("RGBA", (192, 128))
    eyes = Image.new("RGBA", skin.size)
    leaf = _rgb("8ebf43")
    fur = _rgb(COLOURS["fur"])
    red = _rgb(COLOURS["crimson"])
    gold = _rgb(COLOURS["gold"])
    leather = _rgb(COLOURS["leather"])
    green_shadow, green_light = _rgb("41672e"), _rgb("c5dc66")
    wine, scarlet = _rgb("6b2230"), _rgb("de6051")
    _fabric(skin, (0, 0, 32, 16), leaf, green_shadow, green_light, True)
    for panel in ((0,18,24,35), (24,18,53,35), (54,18,67,35), (40,40,76,58)):
        _fabric(skin, panel, red, wine, scarlet)
    _fabric(skin, (68,18,80,34), _rgb("7da33b"), green_shadow, green_light, True)
    _fabric(skin, (80,18,96,29), _rgb("616b32"), _rgb("334323"), leaf)
    _fabric(skin, (0,40,39,57), fur, _rgb("ae9479"), _rgb("fff5df"), True)
    _fabric(skin, (77,40,95,52), leaf, green_shadow, green_light, True)
    _fabric(skin, (78,54,90,61), _rgb("45532b"), _rgb("252d22"), _rgb("758344"))

    paint = ImageDraw.Draw(skin)
    # The coat front begins at (4,22); its lower panel begins at (29,23).
    # Cream placket, stitched lapels, brass button, and a belt that wraps the hem.
    paint.polygon([(11,44),(15,45),(18,48),(21,45),(22,45),(19,51),(16,51)], fill=fur)
    paint.line([(17,50),(17,59)], fill=fur, width=2)
    paint.point([(16,54),(16,58)], fill=gold)
    paint.line([(57,47),(58,52),(59,53)], fill=wine)
    paint.line([(74,48),(72,54)], fill=wine)
    paint.rectangle((48,46,103,48), fill=leather)
    paint.rectangle((64,45,69,49), fill=gold)
    paint.rectangle((65,46,68,48), fill=leather)
    paint.line([(56,52),(58,52),(59,51)], fill=_rgb("d55c4f"))
    paint.line([(73,53),(75,53),(76,52)], fill=_rgb("d55c4f"))

    # Paint only the 16×16 front face. Pairs of pupils framed by downturned
    # eyebrows sit above the raised dark nose and a deep, asymmetrical smirk.
    face = Image.new("RGBA", (16, 16), (*leaf,255))
    f = ImageDraw.Draw(face)
    light, mid, deep, crease = map(_rgb, ("b7d75c","95c844","79a43b","445b26"))
    f.polygon([(0,0),(14,0),(11,2),(5,3),(0,2)],fill=mid)
    f.polygon([(0,6),(2,7),(4,9),(1,10),(0,9)],fill=light)
    f.polygon([(15,6),(12,8),(11,10),(15,9)],fill=light)
    f.polygon([(0,13),(4,14),(11,15),(15,13),(15,15),(0,15)],fill=deep)
    f.polygon([(4,9),(6,8),(10,8),(12,10),(10,12),(5,12)],fill=mid)
    f.line([(1,7),(3,8),(4,8)],fill=deep)
    f.line([(11,8),(13,7),(14,7)],fill=deep)
    amber=_rgb("f5d46b")
    umber=_rgb("573621")
    f.polygon([(1,4),(3,4),(6,5),(6,7),(3,7),(1,6)],fill=amber)
    f.polygon([(9,5),(13,3),(14,4),(14,5),(12,7),(9,7)],fill=amber)
    f.line([(4,5),(4,6)],fill=umber)
    f.line([(11,5),(11,6)],fill=umber)
    f.line([(0,2),(2,2),(5,4),(6,5)],fill=crease,width=2)
    f.line([(9,5),(12,3),(14,2),(15,1)],fill=crease,width=2)
    f.line([(0,9),(2,9),(4,11),(6,12),(9,12),(11,11),(13,9),(15,8)],fill=crease)
    f.line([(13,9),(14,9),(14,10)],fill=deep)
    f.line([(6,13),(9,13),(10,12)],fill=light)
    f.point([(1,8),(2,8),(13,8)],fill=light)
    skin.paste(face,(16,16))
    # Just the amber material catches the light. The eyelids and pupils stay dark.
    for y in range(16):
        for x in range(16):
            if face.getpixel((x,y))[:3] == amber:
                eyes.putpixel((16+x,16+y), (*_rgb("957d43"),255))
    return skin, eyes
