"""Six exterior game models for the December photo references. Original pixel art by OpenAI Codex (GPT-6)."""
import copy
import json
import math
from dataclasses import dataclass
from PIL import Image, ImageDraw
from field_rifle_finishes import mix, rgb


@dataclass(frozen=True)
class Edition:
    name: str
    donor: str
    dye: str
    grip: tuple
    metal: tuple
    note: str


EDITIONS = {
    "burgundy_brigadier": Edition("Burgundy Brigadier", "warden_pistol", "red_dye",
        ("351921","854337","bc7860"), ("181d26","4e5158","ada696"), "Oxblood checkering and a gold roundel."),
    "silvercrest_revolver": Edition("Silvercrest Revolver", "goshawk_revolver", "light_gray_dye",
        ("64442b","a8794e","dbb582"), ("404958","8e969a","eadfd0"), "Warm wood under a raised silver crest."),
    "graphite_survey_rifle": Edition("Graphite Survey Rifle", "longhorn_rifle", "black_dye",
        ("252932","454952","646570"), ("414552","8c929e","dfdbd6"), "Graphite panels, a pale field optic and a leather sling."),
    "duneshade_shotgun": Edition("Duneshade Shotgun", "impetus_shotgun", "yellow_dye",
        ("675241","aa9372","d8c09b"), ("171e28","37444e","8799a1"), "Sand-colored furniture with midnight insets."),
    "mirrorback_revolver": Edition("Mirrorback Revolver", "sapper_revolver", "white_dye",
        ("171a22","353b43","596570"), ("333d4c","9aa6b2","f5f1df"), "A polished rib above a charcoal grip."),
    "satinwood_revolver": Edition("Satinwood Revolver", "marshal_revolver", "brown_dye",
        ("462825","87523c","c08e66"), ("4e5158","98999b","d7cfc3"), "A figured wood heel against satin silver.")
}
TILES=("metal","flats","grip","side","trim","recess","leather","glass")
GRIPS={"burgundy_brigadier":{1}, "silvercrest_revolver":{3,4,5,6}, "graphite_survey_rifle":{0,5},
       "mirrorback_revolver":{0,1,2}, "satinwood_revolver":{0,1,2,3}, "duneshade_shotgun":{4,5,6}}


def atlas_size(width,height):
    return 1 << (width+127).bit_length(), max(128,height)


def tiles(key,e):
    dark,mid,light=map(rgb,e.metal)
    deep,wood,edge=map(rgb,e.grip)
    gold=(216,175,101)
    out={}
    for mat in TILES:
        image=Image.new("RGB",(30,14))
        pen=ImageDraw.Draw(image)
        for y in range(14):
            for x in range(30):
                grain=(y+1.6*math.sin(x*.19)+.9*math.sin((x+y)*.28))%4.7
                if mat in ("grip","side"):
                    color=mix(deep,wood,.45+.45*(1-y/16))
                    if key not in ("graphite_survey_rifle","mirrorback_revolver","duneshade_shotgun"):
                        if grain<1:color=mix(deep,wood,.29)
                        if 1.1<grain<1.9:color=mix(wood,edge,.59)
                    if key in ("burgundy_brigadier","mirrorback_revolver"):
                        cell=min((x+y)%5,(x-y)%5)
                        if 1<x<28 and 1<y<12:color=mix(deep,edge,.18 if cell==0 else .55 if cell==1 else .32)
                    if key=="duneshade_shotgun" and mat=="side" and (x-12)**2/155+(y-7)**2/29<1:color=mix(dark,mid,.35+grain*.05)
                    if y==0:color=mix(wood,edge,.8)
                elif mat=="leather":
                    color=(100+int(grain)*3,66+int(grain)*2,53+int(grain))
                    if y in (1,12) and x%5<3:color=(173,128,84)
                elif mat=="trim":color=mix((86,56,41),gold,.87 if y<4 else .60 if y<9 else .38)
                elif mat=="glass":color=mix((27,44,53),(142,188,177),max(.10,1-abs(x*.3+y-7)/5))
                else:
                    stripe=[.85,.98,.67,.43,.33,.58,.50,.38,.30,.22,.13,.23,.41,.14][y]
                    if key=="mirrorback_revolver" and 3<y<8:stripe=.20 if y==4 else .9 if y==6 else .68
                    if mat=="flats":stripe=.56+.10*math.sin(x*.13+y*.2)-y*.018
                    if mat=="recess":stripe*=.35
                    color=mix(dark,light,stripe)
                pen.point((x,y),color)
        if mat=="side" and key=="burgundy_brigadier":
            pen.ellipse((8,2,19,12),fill=(88,62,38),outline=gold)
            pen.arc((10,4,17,10),70,315,fill=(251,215,130),width=2)
            pen.point((15,7),gold)
        if mat=="side" and key in ("mirrorback_revolver","duneshade_shotgun","silvercrest_revolver"):
            for x in (5,23):
                pen.rectangle((x,7,x+2,9),fill=deep);pen.point((x,7),light)
        if mat=="flats" and key in ("burgundy_brigadier","silvercrest_revolver"):
            tint=gold if key=="burgundy_brigadier" else mix(mid,light,.6)
            pen.line([(6,8),(8,6),(12,6),(14,7),(18,5),(22,5)],fill=tint)
            pen.line([(10,8),(13,8),(16,6)],fill=tint)
        out[mat]=image
    return out


class Artist:
    def __init__(self,key,assets):
        self.e=EDITIONS[key]
        self.key=key
        base=self.e.donor
        self.geo=json.loads((assets/f"geckolib/models/item/{base}.geo.json").read_text())
        model=self.geo["minecraft:geometry"][0];desc=model["description"]
        self.start=desc["texture_width"]
        size=atlas_size(self.start,desc["texture_height"])
        desc.update(identifier="geometry.jugcraft."+key,texture_width=size[0],texture_height=size[1])
        self.bones={b["name"]:b for b in model["bones"]}
        self.image=Image.new("RGBA",size)
        with Image.open(assets/f"textures/item/guns/{base}.png") as donor:self.image.paste(donor,(0,0))
        for material,img in tiles(key,self.e).items():self.image.paste(img,self.tile(material))
    def tile(self,mat):
        i=TILES.index(mat)
        return self.start+1+i%4*32,1+i//4*16
    def paint(self,cube,mat):
        # The donor's pivots and animated bones are preserved. New panel space starts beyond its original atlas.
        uv={}
        for face in ("east","west","north","south","up","down"):
            tile=mat
            if mat=="grip" and face in ("east","west"):tile="side"
            u,v=self.tile(tile)
            scale=[30,14] if face in ("east","west") else [10,12]
            uv[face]=dict(uv=[u,v],uv_size=scale)
        cube["uv"]=uv
        return cube
    def box(self,bone,origin,size,mat,tilt=0):
        q=dict(origin=list(origin),size=list(size))
        if tilt:
            q.update(pivot=[round(a+b/2,4) for a,b in zip(origin,size)],rotation=[tilt,0,0])
        self.bones[bone].setdefault("cubes",[]).append(self.paint(q,mat))
    def complete(self):
        key=self.key
        for name in ("gun_body","std_barrel","std_stock","bolt","hammer","cylinder_magazine","magazine","lever"):
            for i,cube in enumerate(self.bones.get(name,{}).get("cubes",[])):
                if name=="gun_body" and i in GRIPS[key] or name=="std_stock":material="grip"
                elif name=="gun_body" and i in (2,4,8,12,17):material="flats"
                else:material="metal"
                if min(cube["size"])>0:self.paint(cube,material)
        body="gun_body"
        if key=="burgundy_brigadier":
            self.box(body,(-.70,3.20,-2.0),(1.40,1.01,3.55),"flats")
            self.box("bolt",(-.64,4.34,-1.88),(1.28,1.41,6.05),"flats")
            self.box(body,(-.72,3.92,1.5),(.10,.28,1.2),"trim")
            self.box(body,(.62,3.92,1.5),(.10,.28,1.2),"trim")
        elif key in ("silvercrest_revolver","mirrorback_revolver"):
            long=key=="silvercrest_revolver"
            front=-9.55 if long else -7.20
            roof=6.45 if long else 5.94
            name=body if long else "std_barrel"
            self.box(name,(-.77,roof,front),(1.54,.40,-front+1.04),"metal")
            for z in [front,front+2.4,front+4.9,.45]:
                self.box(name,(-.70,roof-1.05,z),(1.4,1.05,.46),"flats")
            if not long:
                self.box(name,(-.68,3.58,front),(1.36,1.32,-front+1.05),"metal")
                self.box(name,(-.62,2.82,front),(1.24,.78,-front+1.05),"flats")
            self.box(body,(-.78,-.61,6.12) if long else (-.75,-.58,6.16),(1.52,1.47,1.87),"grip",-13)
        elif key=="satinwood_revolver":
            self.box(body,(-.60,4.25,-6.3),(1.20,1.21,2.24),"metal")
            self.box(body,(-.59,4.17,-6.5),(1.18,1.34,.31),"flats")
            self.box(body,(-.64,-.43,5.95),(1.28,1.45,2.07),"grip",-19)
            self.box(body,(-.65,3.54,-4.48),(.61,.65,3.3),"flats")
        elif key=="graphite_survey_rifle":
            self.box(body,(-.85,2.10,-6.15),(1.70,1.34,8.12),"grip")
            self.box(body,(-.78,1.32,7.52),(1.56,1.74,3.66),"grip",-9)
            self.box(body,(-.65,1.26,2.07),(1.30,1.05,1.86),"flats")
            for z in (.05,3.4):self.box("std_optic",(-.38,4.42,z),(.76,.93,.52),"flats")
            self.box("std_optic",(-.52,5.18,-1.35),(1.04,1.04,6.60),"metal")
            self.box("std_optic",(-.65,5.08,-2.25),(1.30,1.28,1.15),"metal")
            self.box("std_optic",(-.47,5.25,-2.29),(.94,.90,.07),"glass")
            self.box(body,(.62,-.07,7.43),(.29,.29,3.7),"leather",-35)
            self.box(body,(.62,-1.09,-3.65),(.29,.29,11.78),"leather",-2)
            self.box(body,(.63,.36,-6.22),(.29,.29,3.75),"leather",48)
        else:
            self.box("std_stock",(-.84,1.08,8.72),(1.68,1.56,2.51),"grip",-8)
            self.box("std_stock",(-.75,2.57,8.04),(1.50,.62,2.94),"recess",-8)
            self.box(body,(-.82,2.99,-8.35),(1.64,1.29,7.85),"grip")
            self.box("std_barrel",(-.31,6.40,-13.52),(.62,.25,13.17),"metal")
            for z in (-13.3,-11.0,-8.7,-6.4,-4.1,-1.8):
                self.box("std_barrel",(-.24,6.00,z),(.48,.45,.47),"recess")
        return self


def art_files(assets):
    for key in EDITIONS:
        obj=Artist(key,assets).complete()
        yield assets/f"textures/item/guns/{key}.png",obj.image
        yield assets/f"geckolib/models/item/{key}.geo.json",obj.geo


def data_files(assets,data,condition):
    for name,e in EDITIONS.items():
        yield assets/f"models/item/{name}.json",{"parent":"jugcraft:item/"+e.donor,"textures":{"particle":"jugcraft:item/guns/"+name}}
        yield assets/f"items/{name}.json",{"model":{"type":"minecraft:special","base":"jugcraft:item/"+name,"model":{"type":"geckolib:geckolib"}}}
        yield data/f"recipe/{name}.json",{"type":"minecraft:crafting_transmute","fabric:load_conditions":condition("guns"),
            "category":"equipment","input":"jugcraft:"+e.donor,"material":"minecraft:"+e.dye,"result":{"id":"jugcraft:"+name}}
        yield data/f"advancement/recipes/equipment/{name}.json",{"parent":"minecraft:recipes/root","fabric:load_conditions":condition("guns"),
            "criteria":{"has_donor":{"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":"jugcraft:"+e.donor}]}}},
            "requirements":[["has_donor"]],"rewards":{"recipes":["jugcraft:"+name]}}


def write_data(write,assets,data,lang,condition):
    for p,v in data_files(assets,data,condition):write(p,v)
    for name,e in EDITIONS.items():
        lang["item.jugcraft."+name]=e.name
        lang["tooltip.jugcraft.guns."+name]=e.note+" "+lang["tooltip.jugcraft.guns."+e.donor]
