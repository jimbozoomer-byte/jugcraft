"""Build the owner's Christmas tabletop railway, enamelled rolling stock and snow-roofed candy cottage."""
import json
import math
from pathlib import Path

from PIL import Image, ImageDraw
from asset_png import save_rgba
from model_writer import finish_elements

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources"
ASSETS = ROOT / "assets/jugcraft"
DATA = ROOT / "data/jugcraft"
TRAIN = "christmas_toy_railway"
HOUSE = "snow_roofed_candy_house"
CARS = ("engine", "tender", "cream_coach", "tree_wagon", "coal_wagon", "red_coach")
CONSIST = (0, 1, 2, 3, 4, 5, 5)
GAPS = (0, 11, 21, 31.3, 41.1, 51.4, 62)
COLORS = {"brass":(212,157,68), "green":(19,89,68), "scarlet":(158,42,43), "iron":(41,43,48),
          "wheel":(125,39,42), "ivory":(235,211,164), "glass":(246,188,94), "wood":(112,70,48),
          "coal":(45,45,49), "needle":(35,96,65), "pine":(24,74,50), "rail":(209,213,196),
          "ribbon":(174,42,48), "icing":(251,241,220), "ginger":(181,116,69), "mint":(33,135,95),
          "berry":(194,50,57), "lemon":(250,195,76), "blue":(68,143,169), "chocolate":(105,64,43)}
DIRS = ("up","down","east","west","north","south")
RADIUS = 8.25
STRAIGHT = 24
TURN = math.pi*RADIUS
LENGTH = 2*(STRAIGHT+TURN)


def write(path, data):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(data,separators=(",",":"))+"\n",encoding="utf8")


def textures():
    atlas=Image.new("RGB",(128,128))
    for idx,(kind,base) in enumerate(COLORS.items()):
        patch=Image.new("RGB",(16,16))
        donor=None
        if kind in ("brass","glass"):
            donor=Image.open(ASSETS/"textures/block/deepstead_hammered_brass.png").convert("RGB").resize((16,16))
        for y in range(16):
            for x in range(16):
                grain=((x*11+y*3+x*y*7)%13)-6
                if donor: grain+=(sum(donor.getpixel((x,y)))//3-110)*.2
                if kind in ("wood","ginger","chocolate"): grain+=(x%4==1)*7
                if kind in ("green","scarlet","glass","ivory","rail"):grain+=(y<2)*12-(y==14)*9
                if kind in ("pine","needle","coal"):grain+=((x*7+y*11)%9==1)*18
                patch.putpixel((x,y),tuple(round(min(255,max(0,v+grain))) for v in base))
        atlas.paste(patch,(idx%8*16,idx//8*16))
    save_rgba(atlas,ASSETS/"textures/block/christmas_railway_enamel.png")
    mat=Image.new("RGB",(128,128),(68,39,38));d=ImageDraw.Draw(mat)
    for y in range(64):
        for x in range(96):
            edge=min(x,95-x,y,63-y)
            base=((117,36,42) if edge<2 else (222,176,104) if edge<3 else (31,81,58) if edge<7
                  else (232,210,153) if edge==7 else (165,49,53))
            if edge in (4,5) and ((x+y)//3)%2:base=(205,165,103)
            if 17<x<78 and 21<y<43:
                base=(42,86,61) if ((x//4+y//4)%2==0) else (102,43,43)
            k=((x*5+y*7)%9)-4+(x%2-y%2)*2
            mat.putpixel((x,y),tuple(max(0,min(255,c+k)) for c in base))
    for cx in (26,47,68):
        cy=32
        for i in range(-5,6):
            d.line((cx+i,cy-(5-abs(i)),cx+i,cy+(5-abs(i))),fill=(207,163,87))
        d.line((cx-3,cy,cx+3,cy),fill=(243,216,154));d.line((cx,cy-3,cx,cy+3),fill=(243,216,154))
    save_rgba(mat,ASSETS/"textures/block/christmas_railway_mat.png")


def box(x,y,z,X,Y,Z,material):
    return (x,y,z,X,Y,Z,material)


def element(b):
    x,y,z,X,Y,Z,m=b
    idx=list(COLORS).index(m)
    u,v=idx%8*2,idx//8*2
    return {"from":[round(n,5) for n in (x,y,z)],"to":[round(n,5) for n in (X,Y,Z)],
            "faces":{side:{"texture":"#enamel","uv":[u,v,u+2,v+2]} for side in DIRS}}


def model(elems):
    return {"ambientocclusion":False,"textures":{"enamel":"jugcraft:block/christmas_railway_enamel",
            "mat":"jugcraft:block/christmas_railway_mat","particle":"jugcraft:block/christmas_railway_enamel"},
            "elements":elems}


def carriage(kind):
    parts=[]
    def b(*args):parts.append(box(*args))
    def wheels(xs):
        for x in xs:
            for z in (6.12,9.52):
                b(x-.88,.40,z,x+.88,1.65,z+.35,"iron")
                b(x-.57,.04,z-.015,x+.57,2.02,z+.36,"wheel")
                b(x-1.04,.69,z-.01,x+1.04,1.37,z+.358,"wheel")
                tip=z-.11 if z<8 else z+.35
                b(x-.31,.74,tip,x+.31,1.30,tip+.13,"brass")
    b(3.32,1.48,6.02,12.68,1.93,9.98,"iron")
    b(3.05,1.94,5.87,12.95,2.34,10.13,"brass")
    for x in (2.93,12.62): b(x,1.58,7.73,x+.53,1.85,8.27,"iron")
    wheels((4.77,7.3,10.0,11.7) if kind=="engine" else (4.8,11.2))
    if kind=="engine":
        b(3.5,2.35,6.04,6.8,5.70,9.96,"green")
        for z in (5.94,9.91):
            b(3.95,3.05,z,6.25,5.58,z+.16,"brass");b(4.25,3.38,z-.035 if z<8 else z+.15,5.96,5.29,z+.01 if z<8 else z+.20,"scarlet")
        for x in (3.55,6.28):
            for z in (6.0,9.56):b(x,5.42,z,x+.42,7.64,z+.42,"brass")
        b(3.32,7.45,5.92,6.93,7.82,10.08,"scarlet");b(3.08,7.84,5.70,7.12,8.38,10.30,"iron")
        b(6.63,2.72,6.23,12.33,5.18,9.77,"green");b(6.78,2.45,6.73,12.18,5.57,9.27,"green")
        for x in (7.05,9.55,11.85):b(x,2.62,6.15,x+.24,5.34,9.85,"brass")
        b(10.7,5.05,7.38,11.58,6.92,8.62,"iron");b(10.48,6.91,7.16,11.82,7.32,8.84,"brass")
        b(8.52,5.37,7.54,9.28,6.49,8.46,"brass");b(12.32,3.04,6.65,12.69,4.86,9.35,"iron")
        b(12.36,5.21,7.47,12.93,6.10,8.53,"brass");b(12.92,5.36,7.64,13.0,5.95,8.36,"glass")
        for z in (6.02,9.89):
            b(4.68,.99,z,11.95,1.19,z+.14,"brass")
            b(7.22,3.03,z-.02,11.62,3.22,z+.16,"ivory")
        b(12.66,3.25,6.82,12.87,4.62,9.18,"brass")
        b(12.86,3.46,7.09,12.97,4.43,8.91,"iron")
        b(12.98,3.69,7.76,13.07,4.20,8.24,"brass")
        for i in range(4):
            z=6.24+i*.9
            b(12.23,1.44,z,13.38-abs(1.5-i)*.18,1.64,z+.25,"brass")
    elif kind in ("tender","coal_wagon"):
        paint="green" if kind=="tender" else "iron"
        b(3.53,2.35,6.04,12.47,4.93,9.96,paint)
        for z in (5.93,9.91):b(3.50,4.66,z,12.50,5.03,z+.17,"brass")
        for z in (5.97,9.91):
            for x in (4.09,7.91,11.45):
                b(x,2.5,z-.045,x+.19,4.63,z+.18,"brass" if kind=="tender" else "wheel")
        for i,x in enumerate((4.05,5.33,6.75,8.19,9.62,10.71)):
            for j,z in enumerate((6.32,7.50,8.63)):
                b(x,4.89,z,x+1.13,5.32+(i*7+j*3)%5*.13,z+1.12,"coal")
    elif kind=="tree_wagon":
        b(3.42,2.35,5.94,12.55,2.87,10.06,"scarlet")
        for x in (3.54,12.04):
            for z in (5.96,9.57):b(x,2.74,z,x+.43,3.93,z+.40,"wood")
        b(7.30,2.86,7.4,8.48,4.55,8.6,"wood")
        for y,rx,rz,shade in ((3.85,3.55,2.22,"pine"),(4.72,3.05,1.97,"needle"),
                              (5.79,2.42,1.60,"pine"),(6.85,1.73,1.20,"needle"),(7.84,1.09,.83,"pine"),(8.78,.50,.49,"needle")):
            b(8-rx,y,8-rz*.62,8+rx,y+1.16,8+rz*.62,shade)
            b(8-rx*.66,y+.04,8-rz,8+rx*.66,y+1.11,8+rz,shade)
        for x,y,z in ((5.25,4.88,7.0),(9.69,5.89,9.55),(6.74,7.94,8.64),(7.87,9.93,7.77)):
            b(x,y,z,x+.47,y+.15,z+.36,"icing")
    else:
        cream=kind=="cream_coach"; wall="ivory" if cream else "scarlet"
        b(4.24,2.35,6.01,11.76,6.57,9.99,wall)
        for z in (5.90,9.97):
            for x in (4.84,7.24,9.62):
                b(x,3.75,z,x+1.39,5.88,z+.13,"brass")
                face=z-.055 if z<8 else z+.13
                b(x+.26,4.07,face,x+1.13,5.54,face+.05,"glass")
                bar=face-.018 if z<8 else face+.05
                b(x+.64,4.02,bar,x+.74,5.58,bar+.015,"wood")
            b(4.28,3.18,z,11.72,3.36,z+.13,"brass")
        for x in (3.31,12.39):
            for z in (5.99,9.74):b(x,2.32,z,x+.28,4.01,z+.27,"brass")
            b(x,3.81,6.00,x+.30,4.12,10.00,"brass")
        roof="ivory" if cream else "iron"
        b(3.84,6.57,5.68,12.16,7.13,10.32,roof);b(4.07,7.15,5.95,11.93,7.46,10.05,roof)
        b(5.83,7.45,6.64,10.17,8.43,9.36,wall)
        for z in (6.56,9.33):b(6.52,7.72,z,9.49,8.16,z+.11,"glass")
        b(5.57,8.44,6.40,10.43,8.87,9.60,roof)
    return parts


def cottage():
    parts=[]
    def b(*args):parts.append(box(*args))
    b(1,0,2,15,1,14,"berry");b(1.3,1,2.3,14.7,1.50,13.7,"icing")
    b(2.4,1.5,3.35,13.6,8.7,12.65,"ginger")
    for z in (3.16,12.58):
        for x in (2.48,12.85):
            b(x,1.54,z,x+.66,9.12,z+.33,"icing")
            for y in (2,4.1,6.2,8.3):b(x-.02,y,z-.05,x+.68,y+.64,z+.38,"berry")
        b(7.05,1.55,z-.02,9.06,6.0,z+.38,"chocolate")
        b(7.30,1.60,z-.09,8.84,5.69,z+.45,"mint")
        for x in (3.56,5.18,9.67,11.23):
            for row in range(3):
                y=2.23+row*1.74
                color=("lemon","mint","berry","blue")[(round(x)+2*row)%4]
                b(x,y,z-.06,x+1.17,y+1.23,z+.41,color)
        b(2.45,7.73,z-.10,13.55,8.13,z+.45,"icing")
    for side in (1.63,13.96):
        for i,z in enumerate((3.04,4.50,6.47,8.34,10.2,12.2)):
            b(side,8.18-(i%3)*.22,z,side+.40,8.69,z+.56,"icing")
    for x in (2.27,13.47):
        for z in (4.4,6.54,8.70,10.67):
            b(x,2.86,z,x+.28,6.16,z+1.01,"mint")
            b(x-.04,4.03,z-.03,x+.31,4.37,z+1.04,"icing")
    for row in range(6):
        x=1.58+row*1.02
        X=14.42-row*1.02
        y=8.55+row*.97
        b(x,y,2.72,X,y+.99,13.28,"icing")
        for side in (x,X-.55):
            b(side,y-.20,2.59,side+.53,y+.32,13.43,"icing")
    b(4.1,11.07,9.32,5.62,14.21,10.88,"ginger");b(3.98,14.20,9.18,5.75,14.64,11.02,"icing")
    for x,y,z,m in ((7.45,14.39,4.1,"berry"),(7.4,14.39,7.2,"mint"),(5.13,12.53,5.15,"lemon"),(10.60,12.5,8.2,"berry")):
        b(x,y-.14,z,x+.85,y+.36,z+.84,m)
    return parts


def position(distance):
    d=distance%LENGTH
    if d<STRAIGHT:return 12+d,16-RADIUS,0
    if d<STRAIGHT+TURN:
        a=(d-STRAIGHT)/RADIUS
        return 36+RADIUS*math.sin(a),16-RADIUS*math.cos(a),a
    if d<2*STRAIGHT+TURN:return 36-(d-STRAIGHT-TURN),16+RADIUS,math.pi
    a=math.pi+(d-2*STRAIGHT-TURN)/RADIUS
    return 12+RADIUS*math.sin(a),16-RADIUS*math.cos(a),a


def mat_tile(ix,iz):
    x0,z0=16*ix,16*iz
    x,X=max(x0,.25),min(x0+16,47.75)
    z,Z=max(z0,.25),min(z0+16,31.75)
    b=element(box(x-x0,0,z-z0,X-x0,.5,Z-z0,"ribbon"))
    for side in ("up","down"):
        b["faces"][side]={"texture":"#mat","uv":[x/4,z/4,X/4,Z/4]}
    return b


def tracked_rectangles(ix,iz):
    cells={}
    for xx in range(64):
        for zz in range(64):
            x,z=ix*16+(xx+.5)/4,iz*16+(zz+.5)/4
            cx=max(12,min(36,x))
            radius=math.hypot(x-cx,z-16)
            if abs(radius-RADIUS)>2.4:continue
            if x<=12:
                angle=math.atan2(12-x,z-16)
                d=2*STRAIGHT+TURN+angle*RADIUS
            elif x>=36:
                d=STRAIGHT+math.atan2(x-36,16-z)*RADIUS
            else:d=x-12 if z<16 else STRAIGHT+TURN+36-x
            if abs(abs(radius-RADIUS)-1.62)<.32:
                cells[xx,zz]="rail"
            elif abs(d/2.65-round(d/2.65))<.16:
                cells[xx,zz]="wood"
    rectangles=[]
    while cells:
        x,z=next(iter(cells));m=cells[x,z];X=x+1;Z=z+1
        while cells.get((X,z))==m:X+=1
        while all(cells.get((xx,Z))==m for xx in range(x,X)):Z+=1
        for xx in range(x,X):
            for zz in range(z,Z):del cells[xx,zz]
        rectangles.append(box(x/4,.5,z/4,X/4,1.32 if m=="rail" else .84,Z/4,m))
    return rectangles


def inventory_car(boxes, cx, cz, angle):
    # The turn can use one model rotation after quarter turns are baked into the boxes.
    degrees = round(math.degrees(angle) / 22.5) * 22.5
    quarter = round(degrees / 90) * 90
    sine = round(math.sin(math.radians(quarter)))
    cosine = round(math.cos(math.radians(quarter)))
    parts = []
    for x, y, z, X, Y, Z, paint in boxes:
        # Leave wheel and carriage clearance on the tight inner curve of the static display.
        corners = [(cx - 16 + (a-8)*.92*cosine - (c-8)*sine,
                    cz - 8 + (a-8)*.92*sine + (c-8)*cosine)
                   for a in (x,X) for c in (z,Z)]
        xs, zs = zip(*corners)
        parts.append(element(box(min(xs), y+1.32-16, min(zs), max(xs), Y+1.32-16, max(zs), paint)))
    finish_elements(parts)
    if degrees != quarter:
        for part in parts:
            part["rotation"] = {"axis":"y", "angle":quarter-degrees, "origin":[round(cx-16,5),0,round(cz-8,5)]}
    return parts


def drops(name,master=False):
    terms=[{"type":"minecraft:survives_explosion"}]
    if master:terms.append({"type":"minecraft:match_block","blocks":"jugcraft:"+name,"state":{"part":"0"}})
    return {"type":"minecraft:block","pools":[{"rolls":1,"condition":{"type":"minecraft:all_of","terms":terms},
            "entries":[{"type":"minecraft:item","name":"jugcraft:"+name}]}],"random_sequence":"jugcraft:blocks/"+name}


def generate():
    textures()
    all_cars=[carriage(n) for n in CARS]
    for name,boxes in zip(CARS,all_cars):
        parts = [element(b) for b in boxes]
        finish_elements(parts)
        write(ASSETS/f"models/block/christmas_railway/{name}.json",model(parts))
    variants={}
    inventory=[]
    for iz in range(2):
        for ix in range(3):
            part=2-ix+3*iz
            piece=mat_tile(ix,iz)
            elements=[piece]+[element(b) for b in tracked_rectangles(ix,iz)]
            for el in elements:
                small=dict(el)
                for key in ("from","to"):
                    x,y,z=el[key]
                    small[key]=[ix*16+x-16,y-16,iz*16+z-8]
                inventory.append(small)
            res=f"block/christmas_railway/track_{part}"
            write(ASSETS/f"models/{res}.json",model(elements))
            for rot,face in enumerate(("north","east","south","west")):
                variants[f"facing={face},part={part}"]={"model":"jugcraft:"+res,"y":90*rot}
    write(ASSETS/f"blockstates/{TRAIN}.json",{"variants":variants})
    # Keep the mesh at world precision. Apply the miniature scale in its display transforms.
    finish_elements(inventory)
    for idx,offset in zip(CONSIST,GAPS):
        cx,cz,angle=position(STRAIGHT+TURN+10-offset)
        inventory.extend(inventory_car(all_cars[idx],cx,cz,angle))
    item=model(inventory)
    item["display"]={context:{"scale":[1/3]*3} for context in
                     ("ground","fixed","head","on_shelf","firstperson_righthand","firstperson_lefthand",
                      "thirdperson_righthand","thirdperson_lefthand")}
    item["display"]["gui"]={"rotation":[29,221,0],"translation":[0,2,0],"scale":[1.03/3]*3}
    write(ASSETS/f"models/item/{TRAIN}.json",item)
    cottage_parts = [element(b) for b in cottage()]
    finish_elements(cottage_parts)
    write(ASSETS/f"models/block/{HOUSE}.json",model(cottage_parts))
    write(ASSETS/f"models/item/{HOUSE}.json",{"parent":"jugcraft:block/"+HOUSE,
          "display":{"gui":{"rotation":[24,209,0],"scale":[.9,.9,.9]}}})
    write(ASSETS/f"blockstates/{HOUSE}.json",{"variants":{f"facing={face}":{"model":"jugcraft:block/"+HOUSE,"y":i*90}
        for i,face in enumerate(("north","east","south","west"))}})
    for n,pattern,key,unlock in (
        (TRAIN,["GCG","RMR","WWW"],{"G":"minecraft:gold_nugget","C":"minecraft:copper_ingot","R":"minecraft:rail",
                "M":"minecraft:minecart","W":"minecraft:red_wool"},"rail"),
        (HOUSE,[" S ","CBC"," T "],{"S":"minecraft:snowball","C":"minecraft:sugar","B":"minecraft:cookie",
                "T":"minecraft:spruce_slab"},"cookie")):
        write(ASSETS/f"items/{n}.json",{"model":{"type":"minecraft:model","model":"jugcraft:item/"+n}})
        write(DATA/f"loot_table/blocks/{n}.json",drops(n,n==TRAIN))
        write(DATA/f"recipe/{n}.json",{"type":"minecraft:crafting_shaped","category":"building","pattern":pattern,
                "key":key,"result":{"id":"jugcraft:"+n,"count":1}})
        write(DATA/f"advancement/recipes/building/{n}.json",{"parent":"minecraft:recipes/root",
                "criteria":{"has_ingredient":{"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":"minecraft:"+unlock}]}}},
                "rewards":{"recipes":["jugcraft:"+n]}})


if __name__=="__main__":
    generate()

