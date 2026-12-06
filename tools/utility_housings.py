"""Shared valve markings. Baked housings, one animated port tile per working style.

The tube model keeps its original extending intake. Classic uses the original cubes.
Run this file directly to regenerate these three devices without touching other assets.
"""
from pathlib import Path
import math
from PIL import Image, ImageDraw
from asset_png import save_rgba
from model_writer import DEFAULT_STYLE, PACK_ID, StyleWriter, write

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT/"src/main/resources/assets/jugcraft"
NAMES = ("electric_pump", "heavy_pump", "jimta_factory_pump")
FACES = ("north", "east", "south", "west", "up", "down")
DARK = "#141a20"
STEEL = "#72828a"
LIGHT = "#bbc9c5"
RIM = "#475562"
BRASS = "#b87938"
GOLD = "#ffcd74"
COPPER = "#cd7044"
BLUE = "#56cef1"
WHITE = "#edf7e7"


def shade(col, delta):
    return tuple(max(0,min(255,c+delta)) for c in bytes.fromhex(col[1:])) + (255,)


def stamp(pen, x, y, lines, col):
    for j,row in enumerate(lines):
        for i,bit in enumerate(row):
            if bit == "#":
                pen.point((x+i,y+j),col)


def panel(kind, tile):
    """A 16 px strip of enamel, stamped louvres, turned fittings and a ceramic flow dial."""
    paint,trim = (("#30627b",BRASS),("#747951",STEEL),("#c2bca5","#867047"))[kind]
    col = dict(body=paint, vent=paint, iron=RIM, silver=STEEL, copper=COPPER, trim=trim,
               rubber="#242a31", shoe=RIM, dial=RIM, cap=paint, wire="#94643d")[tile]
    im=Image.new("RGBA",(16,16),DARK)
    d=ImageDraw.Draw(im)
    for y in range(1,15):
        for x in range(1,15):
            shine=[-20,15,32,20,6,0,-3,-7,-10,-12,-8,-3,6,-8][x-1]
            if tile in ("body","vent","shoe","cap"):
                shine=12-y*2
            d.point((x,y),shade(col,shine+((x*7+y*23+x*y*3)%9)-4))
    d.line((1,1,14,1),shade(col,43))
    d.line((1,2,1,14),shade(col,18))
    d.line((14,2,14,14),shade(col,-21))
    d.line((1,14,13,14),shade(col,-35))
    if tile in ("shoe","body","vent","cap"):
        for x in (2,12):
            for y in (2,12):
                d.rectangle((x,y,x+1,y+1),DARK)
                d.point((x,y),LIGHT)
    if tile=="body":
        d.line((1,11,14,11),shade(paint,-25))
        d.line((1,10,14,10),shade(paint,25))
        for x in range(4,13,4):
            d.line((x,2,x,8),shade(paint,-17))
            d.line((x+1,2,x+1,8),shade(paint,12))
    if tile=="vent":
        for y in range(4,13,3):
            d.rectangle((4,y,11,y+1),DARK)
            d.line((4,y-1,11,y-1),shade(paint,44))
    if tile=="shoe":
        for x in range(4,12):
            for y in range(3,13):
                d.point((x,y), (GOLD if y<6 else BRASS) if (x+y//2)%6<3 else DARK)
    if tile=="dial":
        d.rounded_rectangle((1,1,14,14),radius=5,fill=DARK,outline=GOLD)
        d.ellipse((3,3,12,12),fill="#efe3b8")
        for p in [(4,8),(5,5),(7,4),(10,5),(11,8)]:
            d.point(p,DARK)
        d.line((7,9,10,5),"#b0371c",width=2)
        d.rectangle((7,8,8,9),DARK)
    if tile=="wire":
        stamp(d,5,2,["   ###","  ### "," ###  ","######","##### ","   #  ","  #   "," #    "],GOLD)
    if tile=="cap":
        d.rectangle((4,4,11,11),DARK)
        stamp(d,5,5,["  ##  "," #### ","######","######"," #### ","  ##  "],BLUE)
        d.point((6,8),WHITE)
    return im


def collar(inlet, phase=None):
    """Viewer-facing arrow points into the blue intake, away from each brass outlet.
    A small spinning four-vane rotor is visible in the opening after real transfers.
    """
    im=Image.new("RGBA",(32,32),DARK)
    d=ImageDraw.Draw(im)
    accent=BLUE if inlet else GOLD
    for pad,col in enumerate((RIM,LIGHT,STEEL,RIM,DARK)):
        d.rectangle((pad,pad,31-pad,31-pad),fill=col)
    for x in (3,25):
        for y in (3,25):
            d.rectangle((x,y,x+3,y+3),DARK)
            d.rectangle((x,y,x+2,y+2),LIGHT)
            d.line((x+1,y+2,x+2,y+1),RIM)
    for r,col in [(12,accent),(11,"#277299" if inlet else BRASS),(10,DARK),(9,RIM),(8,DARK)]:
        d.ellipse((16-r,16-r,15+r,15+r),fill=col)
    for x in range(12,20):
        for y in range(0,8):
            if abs(x-15.5)+y<=4:
                d.point((x,y+1 if inlet else 7-y),WHITE)
    # Second chevron, matching direction, readable beside a pipe.
    for x in range(12,20):
        off=int(abs(x-15.5))
        y=24+off if inlet else 27-off
        d.line((x,y,x,y+2),accent)
    for i in range(4):
        theta=i*math.pi/2+(phase or 0)*math.pi/16
        def xy(u,v):
            return round(15.5+u*math.cos(theta)-v*math.sin(theta)),round(15.5+u*math.sin(theta)+v*math.cos(theta))
        d.polygon([xy(1,-1),xy(7,-2),xy(6,1),xy(2,2)],fill=STEEL if phase is None else "#52b992")
        d.line([xy(2,-1),xy(6,-2)],fill=LIGHT if phase is None else WHITE)
    d.rectangle((13,13,18,18),DARK)
    d.rectangle((14,14,17,17),BRASS if phase is None else GOLD)
    d.line((14,14,17,14),WHITE)
    return im


def textures(base,kind,model):
    path=base/"textures/block/pump"
    for tile in ("body","vent","iron","silver","trim","rubber","shoe","dial","wire","cap","copper"):
        if tile not in model["textures"]:
            continue
        save_rgba(panel(kind,tile),path/f"{kind}_{tile}.png")
    for inlet,key in ((False,"send"),(True,"draw")):
        save_rgba(collar(inlet),path/f"{key}.png")
        strip=Image.new("RGBA",(32,256))
        for i in range(8):
            strip.paste(collar(inlet,i),(0,i*32))
        save_rgba(strip,path/f"{key}_on.png")
        write(path/f"{key}_on.png.mcmeta",{"animation":{"frametime":2}})


def housing(kind):
    parts=[]
    def box(a,b,t,**over):
        assert all(0<=x<y<=16 for x,y in zip(a,b))
        faces={}
        for i,f in enumerate(FACES):
            tex=over.get(f,t)
            if tex is None:
                continue
            face={"texture":"#"+tex,"uv":[0,0,16,16]}
            if (a[2],b[0],b[2],a[0],b[1],a[1])[i]==(0,16,16,0,16,0)[i]:
                face["cullface"]=f
            faces[f]=face
        parts.append({"from":list(a),"to":list(b),"faces":faces})

    def ring(y,h,r,t,**over):
        box((8-r,y,8-r),(8+r,y+h,8+r),t,**over)

    # A distinct suction bell sits below the skid. No flat base hiding the underside.
    ring(0,1,4.25,"silver",down="draw",up=None)
    ring(1,1,3.25,"copper",down=None,up=None)
    if kind==0:
        # Cast blue upright, wraparound brass bands and two vertical copper return lines.
        ring(2,1.4,6.5,"iron")
        ring(3.4,8.6,4.45,"body",down=None,up=None)
        for y in (3.7,10.8):
            ring(y,.7,4.7,"trim")
        ring(12,1.6,4.8,"vent",down=None,up="cap")
        for x,z in ((2.4,2.4),(12.3,12.3)):
            box((x,3.4,z),(x+1.3,12.7,z+1.3),"copper",down=None)
            box((x-.18,4,z-.18),(x+1.48,5,z+1.48),"trim")
            box((min(x,8),11.65,z),(max(x+1.3,8),12.65,z+1.3),"trim")
        box((10.25,9.85,2.35),(13.45,13.05,3.7),"iron",north="dial")
        box((2.55,9.85,12.3),(5.75,13.05,13.65),"iron",south="wire")
    elif kind==1:
        # Industrial twin compressor heads, hazard feet and a heavy cast waist.
        ring(2,1.5,7.25,"iron",north="shoe",south="shoe")
        ring(3.5,7.9,5.6,"body",down=None)
        for y in (4,10.55):
            ring(y,.55,5.82,"rubber")
        for x in (1.15,11.65):
            box((x,10.8,2),(x+3.2,14.25,14),"vent",up="silver")
            for z in (3.2,7.45,11.7):
                box((x-.1,11.2,z),(x+3.3,14.4,z+1.1),"iron")
            box((x,11,1.4),(x+3.2,14.2,2),"iron",north="dial" if x<8 else "wire",south=None)
        for x in (1,13):
            for z in (1,13):
                box((x,3.5,z),(x+2,10.75,z+2),"silver",down=None)
        ring(11.4,1.6,3,"trim",down=None)
    else:
        # Ivory workshop winch. Retain the owner panel and the moving tube beneath.
        ring(2,1.35,7,"iron")
        ring(3.35,9.65,5.6,"original",up="original_top",down=None)
        for x in (1.35,13.15):
            for z in (1.35,13.15):
                box((x,3.35,z),(x+1.5,13.25,z+1.5),"trim",down=None)
        ring(12.85,.75,6,"silver",up="original_top")
        for x in (3,11):
            box((x,13.6,4),(x+2,14.7,12),"wire",down=None)
        box((10.4,9.5,1.25),(13.5,12.6,2.6),"trim",north="dial")
    # All five outlets terminate exactly on the neighbour's pipe axis.
    r=3.15 if kind!=1 else 3.5
    wall=3.55 if not kind else 2.4
    for start,end,w,t,opening in ((1,wall,1.92,"copper",False),(0,1,r,"trim",True)):
        for d in ("north","south","west","east"):
            lo,hi=(start,end) if d in ("north","west") else (16-end,16-start)
            a,b=((8-w,8-w,lo),(8+w,8+w,hi)) if d in ("north","south") else ((lo,8-w,8-w),(hi,8+w,8+w))
            opp=dict(north="south",south="north",west="east",east="west")[d]
            box(a,b,t,**({d:"send"} if opening else {d:None,opp:None}))
    ring(13 if kind==1 else 13.6,2 if kind==1 else 1.4,2,"rubber",up=None,down=None)
    ring(15,1,r,"trim",up="send")
    used={face["texture"][1:] for e in parts for face in e["faces"].values()}
    special=dict(send="pump/send",draw="pump/draw",original="jimtafacts/factory/pump/side",original_top="jimtafacts/factory/pump/top")
    tex={key:"jugcraft:block/"+special.get(key,f"pump/{kind}_{key}") for key in sorted(used)}
    tex["particle"]="#body" if kind!=2 else "#original"
    return dict(parent="minecraft:block/block",textures=tex,elements=parts)


def detailed(base, names):
    out=StyleWriter(base)
    for name in names:
        index=NAMES.index(name)
        data=housing(index)
        textures(base,index,data)
        model="pump/"+name if index==2 else name
        ref="jugcraft:block/"+model
        out.model(model,data)
        out.model(model+"_on",dict(parent=ref,textures=dict(send="jugcraft:block/pump/send_on",draw="jugcraft:block/pump/draw_on")))
        out.blockstate(name,dict(variants={"lit=false":dict(model=ref),"lit=true":dict(model=ref+"_on")}))
        out.item(name,ref)


def workshop(resources):
    default=resources/"assets/jugcraft"
    other=resources/"resourcepacks"/PACK_ID/"assets/jugcraft"
    decor,classic=(default,other) if DEFAULT_STYLE=="steampunk" else (other,default)
    detailed(decor,NAMES[2:])
    old=StyleWriter(classic)
    old.single_variant(NAMES[2],"jugcraft:block/jimtafacts/factory/pump")
    old.item(NAMES[2],"jugcraft:block/jimtafacts/factory/pump")


if __name__=="__main__":
    base=ASSETS if DEFAULT_STYLE=="steampunk" else ASSETS.parents[1]/"resourcepacks"/PACK_ID/"assets/jugcraft"
    detailed(base,NAMES[:2])
    workshop(ASSETS.parents[1])
