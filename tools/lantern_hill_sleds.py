"""The sledwright's three rideable models and inventory renders, in 16-pixel rig units."""
import math
from pathlib import Path

from PIL import Image, ImageColor

import geo_preview
from winter_vehicles import Vehicle, write_json

ROOT = Path(__file__).resolve().parents[1]
ART = ROOT / "src/main/resources/assets/jugcraft"
DATA = ROOT / "src/main/resources/data/jugcraft"
COLORS = {
    "ash": "#dba868", "spruce": "#92532e", "rawhide": "#aa7750", "scarlet": "#b83432",
    "darkred": "#793139", "iron": "#484b4b", "edge": "#a4b0af", "brass": "#d6a34f",
    "cream": "#f0dcad", "green": "#386454", "plaid": "#9c4842", "leather": "#503a34",
}
SLOTS = {name: ((i % 4)*128, (i//4)*64) for i, name in enumerate(COLORS)}


class Sled:
    # The winter vehicle builder's rod routine also keeps curved runners continuous at each joint.
    rod = Vehicle.rod

    def __init__(self, name):
        self.name = name
        self.bones = {"root": {"name": "root", "pivot": [0, 0, 0]}}
        self.used = set()

    def box(self, bone, mat, centre, size, rotation=(0, 0, 0)):
        self.used.add(mat)
        u, v = SLOTS[mat]
        cubes = self.bones[bone].setdefault("cubes", [])
        p = lambda numbers: [round(float(n), 3) for n in numbers]
        cube = {"origin": p([c-s/2 for c, s in zip(centre, size)]), "size": p(size),
                "uv": [u + 2 + len(cubes)%6, v + 2 + len(cubes)%5]}
        if any(rotation):
            cube.update(pivot=p(centre), rotation=p(rotation))
        cubes.append(cube)

    def beam(self, material, position, size, bone="root"):
        self.box(bone, material, position, size)

    def curved(self, x, yz, material, width, depth, bone="root"):
        for (y0, z0), (y1, z1) in zip(yz, yz[1:]):
            self.rod(bone, material, (x, y0, z0), (x, y1, z1), width, depth)


def runner():
    s = Sled("red_runner_sled")
    s.bones["bow"] = {"name": "bow", "parent": "root", "pivot": [0, 2, -6]}
    for x in (-4.65, 4.65):
        s.curved(x, [(.46, 12.6), (.46, -6.6)], "edge", .82, .79)
        s.curved(x, [(.46,-6.55), (.7,-9.2), (1.55,-11.7), (3.8,-13.1), (4.15,-12.1)],
                 "scarlet", 1.0, 1.04, "bow")
        for z in (-5.7, 5.8):
            s.curved(x, [(.87, z+1.7), (4.3,z), (4.65,z-1.7)], "scarlet", 1.0, .92)
            s.beam("brass", (x, 2.0, z+1.2), (1.16,.58,.61))
        s.beam("darkred", (x, 4, 1.6), (1.2,.95,20.7))
    for z in (-5.7, 4.9):
        s.beam("iron", (0,4.2,z), (10.55,1.0,1.15))
    for i,x in enumerate((-3.84,-1.92,0,1.92,3.84)):
        s.beam("ash" if i%2==0 else "spruce", (x,5.05,2.15), (1.62,1.48,17.4))
        for z in (-5.35, 5.25):
            s.beam("brass", (x,5.81,z), (.42,.14,.42))
    s.beam("scarlet", (0,4.4,-10.5), (12.8,1.1,2.25), "bow")
    s.beam("cream", (0,4.98,-10.5), (4.0,.15,.46), "bow")
    for x in (-5.2,5.2):
        s.rod("bow","rawhide",(x,4.55,-11.2),(x*.61,5.58,-13.65),.43)
    s.beam("rawhide",(0,5.58,-13.65),(6.45,.43,.42),"bow")
    return s


def toboggan():
    s = Sled("wooden_toboggan")
    # Continuous steam-bent ash strips curl back toward the blanket over the bow.
    for i, x in enumerate((-5.2,-2.6,0,2.6,5.2)):
        s.curved(x, [(.70,19),(.70,-12.9),(1.6,-15.8),(3.35,-18.0),(5.7,-19.0),
                     (7.8,-18.35),(8.85,-16.7),(8.8,-14.8)], "spruce" if i in (0,4) else "ash", 2.48,1.18)
    for z in (-10.7,.4,14.8):
        s.beam("rawhide",(0,1.65,z),(12.9,.62,1.05))
    for z in (-4.3,10.2):
        s.beam("green",(0,2.45,z),(11.4,1.55,10.4))
        s.beam("plaid",(0,3.32,z),(10.9,.41,8.7))
        for dx in (-3.5,.45):
            s.beam("darkred",(dx,3.54,z),(.69,.12,8.64))
        for dz in (-2.4,2.35):
            s.beam("cream",(0,3.62,z+dz),(10.88,.13,.46))
    for x in (-5.9,5.9):
        s.curved(x, [(7.95,-16.1),(4.2,-12.5),(2.7,-8.75)], "rawhide",.5,.53)
        s.curved(x, [(1.95,-7.2),(4.1,-3.5),(2.1,0),(4.2,6),(2.1,12.8)], "rawhide",.5,.58)
    s.beam("scarlet",(0,8.95,-15.1),(12.9,.48,1.12))
    return s


def kicksled():
    s = Sled("standing_kicksled")
    for x in (-4.3,4.3):
        s.curved(x, [(.45,17.0),(.40,-7.8),(.66,-12.2),(1.5,-14.0),(3.1,-14.95)],
                 "edge",1.15,.74)
        s.beam("leather",(x,1.1,9.6),(1.75,.85,9.1))
        for dz in (-3,-1,1,3):
            s.beam("iron",(x,1.58,9.6+dz),(1.69,.16,.38))
        s.curved(x, [(.82,6.35),(6.1,3.2),(11.2,2.85),(16.9,3.5)], "green",1.12,1.1)
        s.curved(x, [(.80,-9.25),(6.2,-6.7),(7.3,2.9)], "ash",1.15,1.2)
        s.rod("root","brass",(x,1.35,-8.8),(x,8.3,2.6),.55)
        s.beam("green",(x,2.1,5.8),(1.37,.74,1.45))
    for z in (-7.2,-4.7,-2.2,.3):
        s.beam("ash",(0,7.35,z),(10.0,1.15,1.83))
    for y in (9.0,11.1):
        s.beam("green",(0,y,1.7),(9.9,1.32,.97))
    s.beam("brass",(0,16.95,3.5),(11.7,1.03,1.13))
    for x in (-4.65,4.65):
        s.beam("leather",(x,17.2,3.55),(3.65,1.5,1.44))
        s.beam("brass",(x*1.33,17.2,3.55),(.42,1.54,1.46))
    return s


def texture(sled):
    texture = Image.new("RGBA",(512,256))
    for mat in sled.used:
        u, v = SLOTS[mat]
        rgb = ImageColor.getrgb(COLORS[mat])
        for y in range(64):
            for x in range(128):
                grain = ((x*67 + y*19 + x*y*31)%17-8)*.006
                if mat in ("ash", "spruce"):
                    grain += ((x//2 + y*3 + int(2*math.sin(x*.16)))%13 < 2)*-.12
                    grain += (y%8==0)*.06
                elif mat in ("green", "scarlet"):
                    grain += ((x*5 + y*43)%131<2)*.19
                elif mat == "rawhide":
                    grain += ((x+y)%5<2)*.13
                elif mat in ("leather","plaid"):
                    grain += ((x%3==0) != (y%3==0))*.065
                else:
                    grain += ((x-y//3)%11==0)*.12
                texture.putpixel((u+x,v+y),tuple(max(0,min(255,round(c*(1+grain)))) for c in rgb)+(255,))
    return texture


def shelf_model(sled):
    # The shelves hold the sleds upright on their tails. Use stepped joinery at this scale.
    boxes = []
    def box(material, a, b):
        u, v = SLOTS[material]
        faces = {face: {"texture":"#atlas","uv":[(u+4)/32,(v+5)/16,(u+16)/32,(v+18)/16]}
                 for face in ("up","down","north","south","west","east")}
        boxes.append({"from":a,"to":b,"faces":faces})
    if sled.name == "red_runner_sled":
        for x in (3.2,11.8):
            box("scarlet",[x,.2,8],[x+1,14.2,9.5])
            box("edge",[x,.3,9.5],[x+1,12,10])
        for y in (3,9):
            box("scarlet",[3.1,y,6.3],[12.9,y+1.2,9])
        for x in (4.1,6.8,9.5):
            box("ash",[x,1.5,4.8],[x+2.2,11.6,6.4])
        box("scarlet",[2.1,12.8,6.5],[13.9,14.2,9.4])
        box("cream",[5.7,13.3,6.45],[10.3,13.7,6.7])
    elif sled.name == "wooden_toboggan":
        for i,x in enumerate((4,6,8,10)):
            mat="spruce" if i in (0,3) else "ash"
            box(mat,[x,.2,8.7],[x+1.85,14.1,9.8])
            box(mat,[x,13.2,6.9],[x+1.85,15.3,9.5])
            box(mat,[x,14.8,5],[x+1.85,15.9,7.1])
        for y in (2,7.5):
            box("plaid",[4.5,y,7.2],[11.5,y+3.6,8.8])
            box("cream",[4.6,y+1.1,7.1],[11.4,y+1.4,7.4])
    else:
        for x in (3.8,11.3):
            box("edge",[x,.2,8.3],[x+.85,15.4,9.2])
            box("green",[x,4.2,5],[x+1,11.4,6.1])
            box("green",[x,10.2,5.3],[x+1,11.4,9.1])
        for y in (7,9):
            box("ash",[4.6,y,5.4],[11.5,y+1.45,8.7])
        box("brass",[2.8,3.6,4.7],[13.2,4.7,6])
        for x in (2.6,10.5):
            box("leather",[x,3.5,4.5],[x+2.9,4.9,6.1])
    return {"textures":{"atlas":"jugcraft:item/"+sled.name+"_shelf","particle":"jugcraft:item/"+sled.name+"_shelf"},
            "elements":boxes,"gui_light":"side"}


def generate(sled, pattern, ingredients):
    name = sled.name
    sled.used.update(("rawhide","brass","iron"))
    texture_map = texture(sled)
    geo = {"format_version":"1.12.0","minecraft:geometry":[{"description":{
        "identifier":"geometry."+name,"texture_width":512,"texture_height":256,
        "visible_bounds_width":4,"visible_bounds_height":3,"visible_bounds_offset":[0,.8,0]},
        "bones":list(sled.bones.values())}]}
    # Only the root has a rest track. Steering and tow visibility are set during rendering.
    rest = {"loop": True, "animation_length": 1.0, "bones": {"root": {"position": [0, 0, 0]}}}
    write_json(ART/"geckolib/animations/entity"/(name+".animation.json"),
               {"format_version": "1.8.0", "animations": {"rest": rest}})
    texture_map.save(ART/"textures/entity"/(name+".png"),optimize=True)
    texture_map.save(ART/"textures/item"/(name+"_shelf.png"),optimize=True)
    frame = geo_preview.render(geo, texture_map, yaw=-54,pitch=22,size=(420,320),scale=126,centre=(0,.38,0))
    icon = frame.crop(frame.getbbox())
    icon.thumbnail((30,29),Image.Resampling.LANCZOS)
    # Riders lift the near hand to a T handle while the overhead line pulls the sled.
    # Keep the retracted assembly out of the folded item and independent of the flexible bow.
    hip_y, seat_z = {"red_runner_sled":(5.76,1.12), "wooden_toboggan":(4.16,-5.12),
                     "standing_kicksled":(13.28,9.92)}[name]
    grip_y, grip_z = hip_y+12.5, seat_z-4.5
    sled.bones["tow_grip"]={"name":"tow_grip","parent":"root","pivot":[0,70,0]}
    sled.rod("tow_grip","rawhide",(0,70,0),(-.8,grip_y+1,grip_z),.5)
    sled.beam("brass",(-.8,grip_y,grip_z),(6.4,.92,.94),"tow_grip")
    sled.beam("iron",(0,69.8,0),(1.5,1.75,2.5),"tow_grip")
    entity_geo = geo["minecraft:geometry"][0]
    entity_geo["bones"]=list(sled.bones.values())
    entity_geo["description"].update(visible_bounds_height=5.0, visible_bounds_offset=[0,2.35,0])
    write_json(ART/"geckolib/models/entity"/(name+".geo.json"),geo)
    inv = Image.new("RGBA",(32,32))
    inv.alpha_composite(icon,((32-icon.width)//2,(32-icon.height)//2))
    inv.save(ART/"textures/item"/(name+".png"),optimize=True)
    def model(suffix=""):
        return {"type":"minecraft:model","model":"jugcraft:item/"+name+suffix}
    write_json(ART/"items"/(name+".json"),{"model":{"type":"minecraft:select","property":"minecraft:display_context",
               "cases":[{"when":"on_shelf","model":model("_shelf")}],"fallback":model()}})
    write_json(ART/"models/item"/(name+"_shelf.json"),shelf_model(sled))
    write_json(ART/"models/item"/(name+".json"),{"parent":"minecraft:item/generated","textures":{"layer0":"jugcraft:item/"+name}})
    write_json(DATA/"recipe"/(name+".json"),{"type":"minecraft:crafting_shaped","category":"equipment",
               "pattern":pattern,"key":{k:"minecraft:"+v for k,v in ingredients.items()},
               "result":{"id":"jugcraft:"+name,"count":1}})
    write_json(DATA/"advancement/recipes/transport"/(name+".json"),{"parent":"minecraft:recipes/root","criteria":{
        "has_slabs":{"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":"minecraft:spruce_slab"}]}},
        "has_recipe":{"trigger":"minecraft:recipe_unlocked","conditions":{"recipes":["jugcraft:"+name]}}},
        "requirements":[["has_slabs","has_recipe"]],"rewards":{"recipes":["jugcraft:"+name]}})


if __name__ == "__main__":
    generate(runner(),["R S","PPP","I I"],{"R":"red_dye","S":"string","P":"spruce_slab","I":"iron_ingot"})
    generate(toboggan(),["S L","W W","PPP"],{"S":"string","L":"leather","W":"red_wool","P":"spruce_slab"})
    generate(kicksled(),["T T","PPT","I I"],{"T":"stick","P":"spruce_slab","I":"iron_ingot"})

