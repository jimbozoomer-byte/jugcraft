"""Holiday outfits attached to the same animated humanoid parts as the bat and werewolf costumes."""
from PIL import Image
from asset_png import save_rgba
from winter_wardrobe import COSTUMES, rgb, shade

DETAILS = {"cranberry_pom_hat"}

COLOURS = {
    "crimson":"a7333b", "gold":"d8aa52", "navy":"2d3a50", "wood":"d6aa79",
    "coal":"362f33", "snow":"eaece9", "nose":"d9843f", "winter_blue":"4c7580",
    "fur":"efe3c9", "leather":"443936", "bark":"6d5036", "peppermint":"bf3445",
    "mouth":"894941", "beard":"eee3cb", "shako":"303348", "snow_face":"eef0eb",
}


def pieces(key):
    from decor14_data import b, piece, torso
    if key == "cranberry_pom_hat":
        # The knitted cap is a vanilla helmet layer. Add its crown and pom just above that surface.
        return [piece("head",[b(-3.75,-10.5,-3.75,3.75,-9,3.75,"crimson"),
                              b(-1.15,-12.5,-1.15,1.15,-10.5,1.15,"fur")])]
    if key == "candy_cane_scarf":
        return [piece("body",[b(-4.65,-.55,-2.65,4.65,1.3,2.65,"peppermint"),
                              b(-3.7,1.3,-2.83,-1.4,8,-2.25,"peppermint"),
                              b(1.25,1.3,-2.8,3.1,5.8,-2.3,"peppermint")])]
    if key == "nutcracker_costume":
        head = [b(-4.7,-8.8,-4.7,4.7,.6,4.7,"wood"),
                b(-4.85,-14.1,-4.85,4.85,-8.8,4.85,"shako"),
                b(-4.96,-9.65,-4.96,4.96,-8.8,4.96,"gold"),
                b(-.95,-12.75,-5.05,.95,-10.75,-4.85,"gold"),
                b(-3.1,-2.7,-5.02,3.1,-.4,-4.7,"mouth"),
                b(-.65,-4.45,-5.7,.65,-2.75,-4.7,"wood")]
        out = [piece("head",head),torso("crimson",.58)]
        for x in (-2.7,1.6):
            out.append(piece("head",[b(x,-5.7,-4.9,x+1,-4.7,-4.7,"coal")]))
        out.append(piece("body", [b(-3.3,y,-2.8,3.3,y+.42,-2.58,"gold") for y in (2,4,6)]
                         +[b(-4.65,8,-2.69,4.65,9.45,2.69,"leather")]))
    elif key == "snowman_costume":
        head=[b(-4.7,-8.75,-4.7,4.7,.2,4.7,"snow_face"),b(-5.8,-9.35,-5.8,5.8,-8.75,5.8,"coal"),
              b(-3.45,-13.25,-3.45,3.45,-9.35,3.45,"coal"), b(-3.52,-10.45,-3.52,3.52,-9.45,3.52,"winter_blue"),
              b(-.8,-4.2,-6.4,.8,-2.9,-4.7,"nose"),b(-.45,-3.95,-7.6,.45,-3.15,-6.4,"nose")]
        out=[piece("head",head),piece("body",[b(-4.65,-.35,-2.65,4.65,2.3,2.65,"snow"),
             b(-5.45,2.3,-3.45,5.45,8.8,3.45,"snow"),b(-4.75,8.8,-2.8,4.75,12.6,2.8,"snow"),
             b(-4.8,-.4,-2.8,4.8,1.3,2.8,"winter_blue"),b(-3.35,1.3,-3.6,-1.65,6.2,-2.65,"winter_blue"),
             b(-.55,3.5,-3.65,.55,4.5,-3.45,"coal"),b(-.55,6.7,-3.65,.55,7.7,-3.45,"coal")])]
    else:
        head=[b(-4.68,-9.1,-4.68,4.68,-7.75,4.68,"fur"),b(-4.25,-11.3,-4.2,4.25,-9.1,4.2,"crimson"),
              b(-2.3,-13.1,-2.85,3.35,-11.3,2.85,"crimson"),b(1.4,-13.6,-1.8,4.35,-12,1.8,"crimson"),
              b(3.5,-13,-1.1,5.55,-10.95,1.1,"fur"),b(-3.5,-2.7,-4.65,3.5,.6,-4.08,"beard"),
              b(-2.1,.6,-4.5,2.1,1.8,-4.1,"beard")]
        out=[piece("head",head),torso("crimson",.56),piece("body",[
            b(-.65,-.2,-2.67,.65,11.75,-2.56,"fur"),b(-4.63,7.15,-2.72,4.63,8.7,2.72,"leather"),
            b(-1.1,7.05,-2.86,1.1,8.81,-2.72,"gold"),b(-4.67,10.9,-2.77,4.67,12.5,2.77,"fur")])]
    for part,left in (("right_arm",-3),("left_arm",-1)):
        if key == "snowman_costume":
            boxes=[b(left-.4,-2.4,-2.4,left+4.4,6,2.4,"snow"),b(left-.33,6,-2.33,left+4.33,10.35,2.33,"bark")]
        else:
            boxes=[b(left-.52,-2.52,-2.52,left+4.52,7.6,2.52,"crimson"),
                   b(left-.62,6.7,-2.62,left+4.62,8.6,2.62,"fur" if key=="santa_outfit" else "gold")]
            if key=="nutcracker_costume":
                boxes.append(b(left-.7,-2.78,-2.7,left+4.7,-1.5,2.7,"gold"))
        out.append(piece(part,boxes))
    for leg in ("left_leg","right_leg"):
        if key=="snowman_costume":
            boxes=[b(-2.35,-.35,-2.35,2.35,12.35,2.35,"snow")]
        else:
            boxes=[b(-2.45,-.45,-2.45,2.45,6.6,2.45,"navy" if key=="nutcracker_costume" else "crimson"),
                   b(-2.57,6.6,-2.85,2.57,12.35,2.57,"leather"),b(-2.63,6.5,-2.69,2.63,7.25,2.69,"gold" if key=="nutcracker_costume" else "fur")]
        out.append(piece(leg,boxes))
    return out


def paint(material, face, x, y, w, h):
    colour = rgb(COLOURS[material])
    if material == "peppermint" and (x + y) % 6 < 3:
        colour = rgb("fff0d8")
    elif material == "shako" and face == "north" and 2 <= y < h-1 and (x+y) % 5 == 0:
        colour = rgb("d4ae64")
    elif material == "snow_face" and face == "north":
        if y == 3 and x in (2,w-3) or (y == h-3 and x in (2,w-3)) or (y == h-2 and 3 <= x < w-3):
            colour = rgb("383d44")
    elif material == "mouth" and face == "north" and y == 0 and x % 2 == 0:
        colour = rgb("f4e5c5")
    side = {"down":.76,"south":.88,"east":.92,"up":1.08}.get(face,1)
    grain = 1.035 if (x+2*y) % (3 if material in ("beard","fur") else 7) == 0 else .98
    return shade(colour,side*grain)


def outfit(key):
    from decor14_data import layout_pieces
    from decor14_textures import faces
    parts, size = layout_pieces(pieces(key))
    im = Image.new("RGBA",size)
    serialized=[]
    for part in parts:
        boxes=[]
        for box in part["boxes"]:
            boxes.append([*box["from"],*box["to"],*box["uv"]])
            for face,u,v,w,h in faces(box["uv"]):
                for x in range(w):
                    for y in range(h):
                        im.putpixel((u+x,v+y),(*paint(box["paint"],face,x,y,w,h),255))
        serialized.append({"part":part["part"],"joints":part["joints"],"boxes":boxes})
    return {"size":list(size),"texture":f"jugcraft:textures/entity/costume/{key}.png","pieces":serialized},im


def assets(root):
    folder = root / "textures/entity/costume"
    folder.mkdir(parents=True,exist_ok=True)
    for key in list(COSTUMES) + sorted(DETAILS):
        save_rgba(outfit(key)[1], folder / (key + ".png"))