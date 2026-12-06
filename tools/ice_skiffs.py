"""Numbered racing skiffs. All geometry, number plates and paint are generated together."""
from asset_png import save_rgba
import json
import random

from PIL import Image, ImageDraw

import geo_preview
from winter_vehicles import Vehicle, inventory_sprite


RACES = {
    50: ("Lagoon", "cyan", "18a597", "075765", "ffe087"),
    100: ("Citrus", "orange", "ed8423", "a33620", "fff4bd"),
    150: ("Comet", "purple", "964bbe", "452063", "f95986"),
}
INK = {
    "cream": "f6ecd3", "navy": "182539", "iron": "414c60", "steel": "a6c4d1",
    "cedar": "b97743", "teak": "744126", "gold": "f5b43e", "seat": "49322d",
    "glass": "70cada", "red": "fa4837", "lamp": "fff6ad",
}
NUMBERS = {"0": ("111","101","101","101","111"),
           "1": ("010","110","010","010","111"),
           "5": ("111","100","111","001","111")}


class Hull:
    rod = Vehicle.rod

    def __init__(self, cc):
        self.cc = cc
        self.bones = {"root": {"name": "root", "pivot": [0,0,0]}}
        self.atlas = Image.new("RGB", (512,256), "#182539")
        paint, shade, stripe = RACES[cc][2:]
        self.swatches = {}
        rng = random.Random(406)
        for i, (name, color) in enumerate(dict(INK, paint=paint, shade=shade, stripe=stripe).items()):
            x, y = self.swatches[name] = (i % 4 * 128, i // 4 * 64)
            base = bytes.fromhex(color)
            draw = ImageDraw.Draw(self.atlas)
            draw.rectangle((x,y,x+127,y+63),fill=tuple(base))
            wood = name in ("cedar","teak","seat")
            for _ in range(480):
                u,v = rng.randrange(119),rng.randrange(64)
                delta = rng.choice((-19,-11,13,20)) if wood else rng.choice((-6,-3,4,8))
                tint = tuple(min(255,max(0,c+delta)) for c in base)
                draw.line((x+u,y+v,x+u+(rng.randrange(2,9) if wood else 0),y+v),fill=tint)

    def box(self, bone, mat, centre, size, rotation=(0,0,0)):
        cubes = self.bones[bone].setdefault("cubes", [])
        x,y = self.swatches[mat]
        cube = {"origin":[round(c-s/2,4) for c,s in zip(centre,size)], "size":[round(s,4) for s in size],
                "uv":[x+len(cubes)%8,y+len(cubes)%6]}
        if any(rotation):
            cube.update(pivot=[round(c,4) for c in centre],rotation=[round(a,4) for a in rotation])
        cubes.append(cube)
        return cube

    def number(self, centre, side):
        # Both side plates and the transom read from outside the boat.
        w,h,d = (1,7,13) if side else (13,7,1)
        u,v = (256,192) if side else (384,192)
        self.box("root","navy",centre,(w,h,d))["uv"] = [u,v]
        draw = ImageDraw.Draw(self.atlas)
        for start in ([u,u+d+w] if side else [u+d,u+d+w+d]):
            digits = str(self.cc)
            left = start + (13-(len(digits)*4-1))//2
            for i,ch in enumerate(digits):
                for row,line in enumerate(NUMBERS[ch]):
                    for col,bit in enumerate(line):
                        if bit=="1": draw.point((left+4*i+col,v+d+1+row),fill="#fff6d6")

    def build(self):
        cc = self.cc
        def b(mat,x,y,z,w,h,d,rot=(0,0,0)):
            self.box("root",mat,(x,y,z),(w,h,d),rot)
        # Stepped clinker hull with a swept bow, inlaid deck and a recessed cockpit.
        b("shade",0,3.35,1,16,2.7,24)
        b("teak",0,4.65,1,17,.8,24)
        for x in range(-7,8,2): b("cedar",x,5.06,1,1.92,.22,23)
        for z,w,y in [(-11,17,0),(-13,14,.75),(-15,10,1.6),(-17,6,2.5),(-18.5,3,3.1)]:
            b("shade",0,4.8+y,z,w,3,2.06)
            b("cream",0,6.52+y,z,w+.24,.6,2.09)
            b("paint",0,7.5+y,z,w+.35,1.38,2.1)
            b("stripe",0,8.24+y,z,2,.2,2.12)
        for sign in (-1,1):
            x=sign*8.55
            b("shade",x,4.9,1.5,2.3,3,24)
            b("cream",x,6.4,1.5,2.45,.72,24.2)
            b("paint",x,7.75,1.5,2.5,2.0,24.4)
            b("cedar",x,8.85,1.5,2.57,.48,24.5)
            for z in (-9,11):
                b("gold",x,9.19,z,2.7,.28,1.35)
                b("iron",x,9.57,z,.82,.64,.82)
                b("steel",x,9.93,z,.95,.18,1.96)
            # Two sprung skate rails with an upturned toe and exposed steel edge.
            rx=sign*7
            for z in (-7,8): b("iron",rx,1.8,z,1.6,2.7,2.6)
            b("iron",rx,.91,1,1.44,.88,26)
            b("steel",rx,.29,1,.78,.58,26)
            self.rod("root","steel",(rx,.35,-12),(rx,2.9,-15),.8,.65)
            self.rod("root","iron",(rx,.96,-12),(rx,3.42,-15),1.42,.85)
            b("stripe",sign*9.92,6.9,2,1,7.7,13.72)
            self.number((sign*10.12,6.9,2), True)
            # One, two or three pennant stripes are readable even at a distance.
            for i in range(cc//50):
                b("stripe",sign*9.87,7.75,-6-i*1.45,.23,1.95,.78,(-18,0,0))
            b("red",sign*7.7,6.8,13.74,1.7,1,1)
        b("paint",0,6.6,12.8,16.9,4.7,1.55)
        b("stripe",0,6.3,13.65,13.7,7.7,1)
        self.number((0,6.3,13.9),False)
        b("seat",0,5.64,2.5,12,1,8)
        b("seat",0,8,7.5,12,5.4,1.5,(-10,0,0))
        b("cream",0,10.7,8,12,.56,1.58)
        b("paint",0,7.2,-8.9,15.6,2.1,3.2)
        b("stripe",0,8.29,-8.9,2,.18,3.22)
        b("iron",0,9.2,-8,1.05,3.8,1.05)
        self.bones["helm"] = dict(name="helm",parent="root",pivot=[0,11,-8])
        self.box("helm","gold",(0,11,-8),(9,.72,.72))
        for x in (-4.5,4.5): self.box("helm","seat",(x,11,-7.4),(.95,.97,2.15))
        self.bones["rudder"] = dict(name="rudder",parent="root",pivot=[0,2,14])
        self.box("rudder","iron",(0,1.94,14.9),(.75,3.3,3))
        self.box("rudder","steel",(0,.5,14.9),(.8,.62,3))
        if cc == 50:
            # Harbor launch with a brass bow lantern and a ring buoy on the aft deck.
            b("gold",0,10.62,-16,2.55,.6,2.55)
            b("lamp",0,11.84,-16,1.85,2,1.85)
            b("gold",0,12.98,-16,2.4,.55,2.4)
            for sign in (-1,1):
                b("red",sign*3,9.33,11,1.45,1,4.7)
                b("cream",sign*3,9.34,11,1.47,1.04,1)
                b("red",0,9.33,11+sign*2.3,5.75,1,1.28)
                b("cream",0,9.34,11+sign*2.3,1.4,1.04,1.32)
        elif cc == 100:
            # Rally windscreen and twin hood lamps.
            b("glass",0,9.58,-10.6,12,2.85,.53,(-17,0,0))
            b("iron",0,11,-10.2,12.1,.36,.64)
            for sign in (-1,1):
                b("iron",sign*4,9.28,-13,2.8,2.3,2.2)
                b("lamp",sign*4,9.28,-14.2,2.1,1.55,.3)
                b("shade",sign*6.8,10.1,11,1.02,3.6,4.7,(-17,0,0))
        else:
            # Split racing fairing and a high, two-tone rear wing.
            for sign in (-1,1):
                self.rod("root","stripe",(sign*7,8.84,-9),(sign*2,11,-17),1.42,.74)
                b("shade",sign*6,11,11,1.2,6,1.38,(14,0,0))
                b("paint",sign*9.6,14,12,1,3.6,5.2)
            b("paint",0,14,12,19,.85,4.4)
            b("stripe",0,14.02,13.92,19,.88,.66)
        return {"format_version":"1.12.0","minecraft:geometry":[{"description":{
            "identifier":f"geometry.ice_racing_boat_{cc}cc","texture_width":512,"texture_height":256,
            "visible_bounds_width":4,"visible_bounds_height":3,"visible_bounds_offset":[0,.75,0]},
            "bones":list(self.bones.values())}]}


def generate(write,assets,data):
    path=assets/"lang/en_us.json"
    lang=json.loads(path.read_bytes())
    lang["hint.jugcraft.ice_skiff"]="%s cc   /   %s blocks per second on ice   /   Jump to brake"
    for directory in ("textures/entity", "textures/item"):
        (assets/directory).mkdir(parents=True, exist_ok=True)
    for cc,(name,dye,*_) in RACES.items():
        key=f"ice_racing_boat_{cc}cc"
        rid="jugcraft:"+key
        hull=Hull(cc)
        geo=hull.build()
        write(assets/f"geckolib/models/entity/{key}.geo.json",geo)
        write(assets/f"geckolib/animations/entity/{key}.animation.json",{"format_version":"1.8.0",
            "animations":{"rest":{"loop":True,"animation_length":1,"bones":{"root":{"position":[0,0,0]}}}}})
        save_rgba(hull.atlas, assets/f"textures/entity/{key}.png")
        image=geo_preview.render(geo,hull.atlas.convert("RGBA"),yaw=-48,pitch=21,size=(460,340),scale=140,centre=(0,.46,0))
        save_rgba(inventory_sprite(image), assets/f"textures/item/{key}.png")
        write(assets/f"models/item/{key}.json",dict(parent="minecraft:item/generated",textures={"layer0":"jugcraft:item/"+key}))
        write(assets/f"items/{key}.json",{"model":{"type":"minecraft:model","model":"jugcraft:item/"+key}})
        title=f"{name} Ice Racing Boat ({cc} cc)"
        for prefix in ("item","entity"): lang[f"{prefix}.jugcraft.{key}"]=title
        write(data/f"recipe/{key}.json",dict(type="minecraft:crafting_shaped",category="equipment",
            pattern=[" D ","IBI"," P "],key={"D":f"minecraft:{dye}_dye","I":"minecraft:iron_ingot",
            "B":"minecraft:oak_boat","P":"minecraft:packed_ice"},result={"id":rid}))
        write(data/f"advancement/recipes/transport/{key}.json",{"parent":"minecraft:recipes/root",
            "criteria":{"ice":{"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":"minecraft:packed_ice"}]}},
            "recipe":{"trigger":"minecraft:recipe_unlocked","conditions":{"recipes":[rid]}}},
            "requirements":[["ice","recipe"]],"rewards":{"recipes":[rid]}})
    write(path,lang)
    path.write_text(json.dumps(lang,ensure_ascii=False,indent=2)+"\n",encoding="utf8")
