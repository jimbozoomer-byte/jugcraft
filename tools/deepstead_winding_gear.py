"""Bake the winding house's two spoked sheaves, cable drum and bearing stands."""
import json
import math
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/jugcraft"
NAME = "deepstead_winding_gear"


def model():
    elements = []
    textures = {"iron":"polished_deepslate", "copper":"copper_block", "wood":"stripped_spruce_log",
                "brass":"raw_gold_block", "cable":"gray_wool", "steel":"iron_block"}

    def part(center, size, material, angle=0):
        cx,cy,cz = center
        elem = {"from":[round(v-d/2,3) for v,d in zip(center,size)],
                "to":[round(v+d/2,3) for v,d in zip(center,size)],
                "faces":{f:{"texture":"#"+material,"uv":[1,1,15,15]}
                         for f in ("east","west","up","down","north","south")}}
        if angle:
            elem["rotation"] = {"origin":[round(v,3) for v in (cx,cy,cz)],"axis":"x","angle":angle}
        elements.append(elem)

    def beam(x,y,z,depth,length,width,angle,material):
        # Switch the long axis at a quarter turn. Vanilla can then bake every
        # tangent using only 0, 22.5 and 45 degree rotations and their mirrors.
        quarter = math.floor((angle+45)/90)
        dy,dz = (width,length) if quarter%2 else (length,width)
        part((x,y,z),(depth,dy,dz),material,angle-90*quarter)

    def hoop(x,radius,depth,width,material):
        for i in range(16):
            a = 22.5*i
            rad = math.radians(a)
            beam(x,8+radius*math.cos(rad),8+radius*math.sin(rad),depth,
                 2*(radius+width/2)*math.tan(math.pi/16),width,a+90,material)

    for x,outer in ((-3,-1),(19,1)):
        hoop(x,20.5,3.6,3.4,"iron")
        hoop(x+outer*1.9,20.5,.7,1.8,"copper")
        for i in range(8):
            angle = 45*i
            rad = math.radians(angle)
            beam(x,8+11*math.cos(rad),8+11*math.sin(rad),2.9,16,2.1,angle,"wood")
            part((x+outer*2.35,8+20.5*math.cos(rad),8+20.5*math.sin(rad)),(.65,1.3,1.3),"brass")
        part((x,8,8),(4.8,7,7),"copper")
        part((x+outer*2.7,8,8),(1,3.5,3.5),"steel")
    part((8,8,8),(25,3.5,3.5),"iron")
    for x in (2,14):
        for direction in (-1,1):
            beam(x,-3.3,8+direction*4.5,2.7,24,2.8,direction*22.5,"iron")
        part((x,-15,8),(4.5,2,22),"copper")
        part((x,7,8),(3.5,5,5),"brass")
    for x in (4,6,8,10,12):
        part((x,8,8),(1.9,9,9),"cable")
    for x,z in ((5,3.8),(11,12.2)):
        part((x,-3,z),(1.2,25,1.2),"cable")
    return {"parent":"minecraft:block/block","ambientocclusion":False,
            "textures":{"particle":"#iron",**{k:"minecraft:block/"+v for k,v in textures.items()}},
            "elements":elements}


def write():
    for folder,asset in (("models/block",model()),("blockstates",{"variants":{"":{"model":"jugcraft:block/"+NAME}}})):
        (ROOT/folder/(NAME+".json")).write_text(json.dumps(asset,separators=(",",":"))+"\n",encoding="utf-8")


if __name__ == "__main__":
    write()
