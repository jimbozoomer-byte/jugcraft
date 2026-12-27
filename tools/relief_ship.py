"""Seven Sails. Pleiadian building, lighting and horticulture art. OpenAI Codex (GPT-6)."""
import json
from pathlib import Path
from PIL import Image, ImageDraw
from wayfarer import A, D, J, M, save, read, recipe, discovery
from lunaryan import store, loot, model, box as panel


def box(lo,hi,*args,**kw):
    return panel(list(lo),list(hi),*args,**kw)


CUBES=("sail_pearl","gilded_sail_pearl","starlit_canvas","sounder_tile","deep_sky_glass","sisters_lamp")
SHAPES=("sail_pearl_slab","sail_pearl_stairs")
FIXED=("relief_hatch","relief_helm","seven_star_lift","seven_star_dock")
POTS=("ship_orchard","pendant_orchard")
HIDDEN=(*FIXED,"ship_orchard")
BUILD=(*CUBES,*SHAPES,"pendant_orchard","seven_sails")
B=J+"block/"
Z=Path(__file__).parent/"data"
FACETS=("north","south","east","west","up","down")


def ramp(colors):return ["#"+c for c in colors.split()]


IV=ramp("655778 83768d 9d94a5 b3b3bc cbc8c8 dcd9d4 e9e6de f6f3e7 fff9e8")
SKY=ramp("11233c 192f4c 1d405a 28526c 306781 408297 62abba 8aded4 c2fafe")
G=ramp("592c36 844441 ab5e39 c9823f e7a74d fac967 ffdd80 ffe6a3 fff9d8")
W=ramp("645985 847cab 9898bf b8c9da cddde7 e5ecf2 f2f4ef fffbf0 fffff8")
LEAF=ramp("163349 205266 276c71 29897f 49ac88 88cb83 c2df80 f2e489 fff7c1")


def glint(d,x,y,p=G):
    d.line((x-1,y,x+1,y),p[6])
    d.line((x,y-1,x,y+1),p[7])
    d.point((x,y),p[8])


def stamp(d,x,y,pattern,p):
    for j,row in enumerate(pattern):
        for i,c in enumerate(row):
            if c!='.':d.point((x+i,y+j),p[int(c)])


def tile(p,mid):
    im=Image.new("RGBA",(16,16),p[mid])
    d=ImageDraw.Draw(im)
    for x,y,w,bias in [(0,1,5,1),(2,2,5,1),(7,3,3,1),(5,12,5,-1),(10,11,3,-1),
                         (12,10,5,-1),(0,13,3,-1),(11,4,4,1),(1,9,3,1),(7,8,2,-1)]:
        d.line((x,y,x+w-1,y),p[mid+bias])
    return im,d


def frame(d,p,i=0,k=4):
    side=15-i
    d.line((i,side,i,i,side,i),p[k+1])
    d.line((side,i,side,side,i,side),p[k-1])
    d.point((i,i),p[k+2])


def finishes():
    for name,p,mid in (("sail_pearl",IV,5),("sounder_tile",SKY,3)):
        im,d=tile(p,mid)
        frame(d,p,0,mid-1)
        for x,y in [(1,1),(14,14),(1,14),(14,1)]:d.point((x,y),p[mid-1])
        store(name,im)
    im,d=tile(IV,5)
    frame(d,IV)
    for i in range(2):
        d.line((0,5+i,4,5+i,9,10+i,15,10+i),G[5-i*2])
        d.line((0,10+i,4,10+i,9,5+i,15,5+i),G[6-i*3])
    d.polygon(((7,4),(10,8),(7,11),(4,8)),SKY[3])
    glint(d,7,8)
    store("gilded_sail_pearl",im)
    im,d=tile(W,6)
    for i in range(-16,17,16):
        for x in range(16):
            y=(i+15-x)
            for shift,k in [(-3,5),(-2,5),(-1,4),(0,3),(1,8)]:
                if 0<=y+shift<16:d.point((x,y+shift),W[k])
    d.line((1,14,14,1),G[6])
    glint(d,8,7)
    store("starlit_canvas",im)
    im=Image.new("RGBA",(16,16))
    d=ImageDraw.Draw(im)
    frame(d,SKY,0,3)
    for a in [(2,5,5,2),(3,6,4,5),(9,13,13,9),(12,12,13,11)]:d.line(a,SKY[6])
    for xy in [(0,0),(15,0),(0,15),(15,15)]:d.point(xy,G[5])
    store("deep_sky_glass",im)
    im,d=tile(G,6)
    frame(d,SKY,0,2);frame(d,G,1,3)
    d.polygon(((7,1),(10,5),(14,7),(10,10),(8,14),(5,10),(1,8),(5,5)),G[8])
    for x in (2,13):
        for y in (2,13):d.point((x,y),SKY[4])
    store("sisters_lamp",im)
    for name in FIXED:
        im,d=tile(SKY,2)
        frame(d,IV,0,4);frame(d,G,1,4)
        if name=="relief_hatch":
            d.rectangle((3,3,12,12),SKY[0])
            d.rectangle((4,4,11,11),G[3])
            for x in (5,10):d.line((x,5,x,10),G[5])
            d.polygon(((8,3),(10,6),(7,8),(9,10),(6,13),(7,10),(5,7),(8,6)),G[0])
            for xy in [(4,4),(11,4),(4,11),(11,11)]:d.point(xy,G[8])
        elif name=="relief_helm":
            d.ellipse((3,3,12,12),SKY[1],SKY[6])
            for i,j in [(4,4),(6,6),(8,8),(10,8),(11,9),(6,9),(5,11)]:d.point((i,j),G[7])
        else:
            for x,y in [(4,5),(8,4),(11,6),(4,9),(10,10),(7,12)]:d.point((x,y),W[8])
            glint(d,7,8)
            for i in (0,1):
                y=2 if name=="seven_star_lift" else 13
                d.line((5,y,10,y),SKY[6+2*i])
                for x in (2,13):d.line((x,6,x,9),SKY[6])
        store(name,im)

def fruit():
    im=Image.new("RGBA",(16,16))
    d=ImageDraw.Draw(im)
    stamp(d,4,0,("....01..","...0361.","...031..",".0130011","13454410","024320.."),LEAF)
    stamp(d,2,4,(".....01.....","...024421...","..04677641..",".0488765541.","048887665431",
        "048776665431","046665554431","035655544421",".0355544321.",".0234443210.","..01222210..","....0000...."),G)
    glint(d,6,8,W)
    im.save(A/"textures/item/dawn_drop.png")
    save(A/"models/item/dawn_drop.json",dict(parent=M+"item/generated",textures=dict(layer0=J+"item/dawn_drop")))
    save(A/"items/dawn_drop.json",dict(model=dict(type=M+"model",model=J+"item/dawn_drop")))


def vessel():
    im,d=tile(SKY,3)
    d.line((0,10,15,10),G[4]);d.line((0,11,15,11),SKY[1])
    d.line((0,15,15,15),SKY[1]);d.line((0,13,15,13),SKY[4])
    for x in (1,7,13):
        d.point((x,13),G[6]);d.point((x+1,14),G[3])
    store("skiff_enamel",im)
    im,d=tile(G,3)
    for x in (2,6,10,14):
        d.line((x,0,x,15),G[5])
        d.line((x+1,0,x+1,15),G[2])
    store("gilt_stem",im)
    for stage in range(4):
        key="star_leaves_"+str(stage)
        im=Image.new("RGBA",(16,16))
        d=ImageDraw.Draw(im)
        # A pair of curled, gold-tipped fronds around the espalier. Bare shoots
        # become dense before the drops light up below them.
        def fan(x,y,flip):
            for j,line in enumerate(("..14762","1365432","013432.","..210..")):
                for i,k in enumerate(line):
                    if k!='.':d.point((x+flip*i,y+j),LEAF[int(k)])
        if stage==0:
            fan(8,7,-1);fan(7,5,1)
        if stage>=1:
            fan(7,3,-1);fan(8,5,1)
            if stage>=2:
                fan(10,0,-1);fan(5,1,1);fan(6,5,-1);fan(9,3,1)
                for x in (3,8,12):
                    d.line((x,6,x,8),LEAF[3]);d.point((x,7),G[5])
        store(key,im)
        parts=[box((4,0,4),(12,5,12),"skiff_enamel",top="sounder_tile"),
               box((3,5,3),(13,6,13),"gilded_sail_pearl",top="sounder_tile"),
               box((7,6,7),(9,8+stage*2,9),"gilt_stem")]
        # Pairs of double-sided faces cross behind the hanging seed pods.
        for lo,hi,faces in [((0,0,8),(16,16,8),("north","south")),
                            ((8,0,0),(8,16,16),("west","east"))]:
            parts.append(box(lo,hi,key,skip=set(FACETS)-set(faces)))
        if stage==3:
            for x,z,h in ((3,7,8),(11,8,7),(7,4,8),(8,11,7)):
                parts.append(box((x,h,z),(x+2,h+3,z+2),"sisters_lamp",glow=9))
        model("pendant_orchard_"+str(stage),parts,"skiff_enamel")
    for name in POTS:
        save(A/f"blockstates/{name}.json",dict(variants={
            f"age={v}":dict(model=B+"pendant_orchard_"+str(v))for v in range(4)}))
    item("pendant_orchard","pendant_orchard_3")
    loot("pendant_orchard")


def souvenir():
    for on in (False,True):
        flag="starlit_canvas" if on else "sail_pearl"
        parts=[box((2,0,3),(14,2,13),"skiff_enamel",top="gilded_sail_pearl"),
               box((7,2,7),(9,5,9),"gilt_stem"),
               box((4,5,5),(12,7,11),"sounder_tile",top="sail_pearl"),
               box((2,6,6),(4,8,10),"gilded_sail_pearl"),
               box((12,6,6),(14,8,10),"gilded_sail_pearl"),
               box((5,7,6),(11,9,10),"sisters_lamp" if on else "deep_sky_glass",glow=9 if on else 0)]
        for i in range(-3,4):
            x,z=7.5+i*1.97,9-abs(i)*.7
            v=15-abs(i)*1.5
            y=8 if abs(i)==3 else 7
            parts.append(box((x,y,z),(x+1,v,z+1),flag,top="gilt_stem",glow=12 if on else 0))
        model("seven_sails"+("" if on else "_dim"),parts,"skiff_enamel")
    save(A/"blockstates/seven_sails.json",dict(variants={
        "lit=false":dict(model=B+"seven_sails_dim"),"lit=true":dict(model=B+"seven_sails")}))
    item("seven_sails","seven_sails")
    loot("seven_sails")


def item(key,model):
    save(A/f"items/{key}.json",dict(model=dict(type=M+"model",model=B+model)))


def resources():
    finishes()
    fruit()
    vessel()
    souvenir()
    for name in CUBES+FIXED:
        save(A/f"models/block/{name}.json",dict(parent=M+"block/cube_all",textures=dict(all=B+name)))
        save(A/f"blockstates/{name}.json",dict(variants={"":dict(model=B+name)}))
        if name in CUBES:
            item(name,name)
            loot(name)
    # Standard slab waterlogging, double drops, stairs and corners share the lunar cut.
    for directory,stem in ((A/"models/block","moon_chalk_*"),(A/"items","moon_chalk_*"),
                           (A/"blockstates","moon_chalk_*"),(D/"loot_table/blocks","moon_chalk_*")):
        for f in directory.glob(stem+".json"):
            if f.stem.split("_")[2] not in ("stairs","slab"):continue
            target=f.with_name(f.name.replace("moon_chalk","sail_pearl"))
            save(target,json.loads(f.read_text(encoding="utf8").replace("moon_chalk","sail_pearl")))
    for name,base,core in (
        ("sail_pearl","moon_chalk","dawn_drop"),("sounder_tile","lunar_basalt","dawn_drop"),
        ("deep_sky_glass","lagoon_star_glass","dawn_drop"),("starlit_canvas","sail_pearl","dawn_drop"),
        ("gilded_sail_pearl","sail_pearl","lunar_selenite"),("sisters_lamp","sounder_tile","lunar_selenite")):
        recipe(name,[" B ","BCB"," B "],dict(B=base,C=core),4)
    recipe("sail_pearl_stairs",["B  ","BB ","BBB"],dict(B="sail_pearl"),4)
    recipe("sail_pearl_slab",["BBB"],dict(B="sail_pearl"),6)
    recipe("pendant_orchard",["DDD"," C "],dict(D="dawn_drop",C="moon_chalk"))
    discovery("dawn_drop",*CUBES,*SHAPES,"pendant_orchard")


if __name__=="__main__":resources()
