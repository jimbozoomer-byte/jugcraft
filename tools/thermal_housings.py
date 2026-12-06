"""Fourteen brass workshop housings. Compass arrow on top points to the working front.

The raised octagonal collars meet at block boundaries. Hot faces use copper,
shaft ends have a square key, and liquid connections have blue enamel rims.
No tickers or transparent layers. The classic pack keeps the owner's face atlases.
"""
import math
from PIL import Image, ImageDraw
from asset_png import save_rgba
from model_writer import DEFAULT_STYLE, PACK_ID, FACING_Y

# Face appliance, side enamel, rear socket, family marker on the inspection cover.
DEVICES = {
    "solid_heat_generator": ("grate", "a6472b", "vents", "flame"),
    "electric_heat_generator": ("coil", "ad5032", "power", "bolt"),
    "fluid_heat_generator": ("burner", "923b31", "water", "drop"),
    "radioisotope_heat_generator": ("stack", "a95d31", "vents", "cell"),
    "liquid_heat_exchanger": ("exchanger", "33767a", "water", "waves"),
    "stirling_generator": ("pistons", "456369", "power", "bolt"),
    "stirling_kinetic_generator": ("pistons", "54776a", "shaft", "key"),
    "steam_generator": ("boiler", "336770", "water", "cloud"),
    "steam_kinetic_generator": ("turbine", "327082", "water", "cloud"),
    "electric_kinetic_generator": ("motor", "385762", "power", "bolt"),
    "manual_kinetic_generator": ("crank", "744831", "vents", "hand"),
    "wind_kinetic_generator": ("wind", "55716a", "shaft", "wind"),
    "water_kinetic_generator": ("mill", "325476", "shaft", "waves"),
    "radioisotope_generator": ("cells", "676a40", "power", "cell"),
}
DARK="#16191e"
IRON="#444953"
STEEL="#879199"
LIGHT="#dcdac3"
BRASS="#b77836"
GOLD="#f6c669"
RUST="#833c27"
COPPER="#dc7942"
BLUE="#52b0ca"
MARKS={
    "flame":["   x ","  xx ","x xxx","xxxxx"," xx  "],
    "bolt":["  xxx"," xx  ","xxxx ","  x  "," x   "],
    "drop":["  x  ","  x  "," xxx ","xxxxx"," xxx "],
    "cell":[" xxx ","x   x","x x x","x   x"," xxx "],
    "waves":[" x x ","x x x","     "," x x ","x x x"],
    "cloud":[" x x ","x x  "," xxx ","xxxxx","     "],
    "key":[" xx  ","x  x "," xx  ","   x ","    x"],
    "hand":[" x x "," xxxx","xxxxx"," xxxx","  xx "],
    "wind":["   xx","xxxxx","     ","xxxx ","  xx "],
}


def shade(hex_color,delta):
    return tuple(max(0,min(255,c+delta)) for c in bytes.fromhex(hex_color.lstrip("#")))+(255,)


def atlas(name,on):
    shape,enamel,rear,mark=DEVICES[name]
    hot="#ffce56" if on else "#9e5538"
    lamp="#94ffbf" if on else "#4b3124"
    glow="#fff2b8" if on else "#655047"
    im=Image.new("RGBA",(128,128),DARK)
    draw=ImageDraw.Draw(im)
    def r(a,b,c,d,col):
        draw.rectangle((u+a,v+b,u+c,v+d),col)
    def bevel(a,b,c,d,col):
        r(a,b,c,d,shade(col,-37))
        r(a,b,c-1,d-1,shade(col,38))
        if c-a>=2 and d-b>=2:r(a+1,b+1,c-1,d-1,col)
    def ring(x,y,radius,col):
        for dy in range(-radius,radius+1):
            width=min(radius,int(radius*1.42+.15)-abs(dy))
            r(x-width,y+dy,x+width,y+dy,col)
    def bolt(x,y):
        r(x-1,y-1,x+1,y+1,DARK)
        r(x-1,y-1,x,y,STEEL)
        r(x-1,y-1,x-1,y-1,LIGHT)
    def glyph(x,y,pattern,col):
        for j,row in enumerate(MARKS[pattern]):
            for i,k in enumerate(row):
                if k=='x':r(x+i,y+j,x+i,y+j,col)
    def panel(col):
        bevel(0,0,31,31,IRON)
        bevel(2,2,29,29,col)
        for x in (3,28):
            for y in (3,28):bolt(x,y)
    def port(what):
        if what=="vents":
            for y in range(8,26,4):
                r(6,y,25,y+2,DARK)
                r(6,y,25,y,STEEL)
        elif what=="power":
            bevel(8,8,23,23,BRASS)
            bevel(10,10,21,21,IRON)
            glyph(13,13,"bolt",GOLD)
        else:
            ring(16,16,11,DARK)
            ring(16,16,10,BLUE if what=="water" else STEEL)
            ring(16,16,8,IRON)
            ring(16,16,6,DARK)
            if what=="shaft":bevel(13,13,18,18,BRASS)
            else:glyph(14,14,"drop",BLUE)
            for x,y in ((7,16),(16,7),(25,16),(16,25)):bolt(x,y)
    for tile in range(16):
        u,v=tile%4*32,tile//4*32
        if tile<6:panel("#"+enamel)
        if tile==0: # front recess
            bevel(3,4,28,27,IRON)
            r(5,6,26,25,DARK)
            for x in range(6,27,3):r(x,7,x,24,"#292931")
        if tile==1: # removable side cheek with service mark and inspection slots
            bevel(5,6,26,24,IRON)
            for y in range(9,23,3):
                r(7,y,14,y+1,DARK);r(7,y,14,y,STEEL)
            bevel(17,8,24,15,DARK)
            glyph(19,10,mark,GOLD)
            for x in (18,21,24):r(x,19,x+1,21,lamp if x==18 else BRASS)
            for x in (6,25):bolt(x,24)
        if tile==2:port(rear)
        if tile==3:
            for x in (6,9,22,25):
                r(x,11,x+1,26,DARK);r(x,11,x,25,STEEL)
            for i in range(5):r(15-i,4+i,16+i,4+i,GOLD)
            r(14,9,17,12,GOLD)
            bevel(11,15,20,24,IRON)
            glyph(14,18,mark,LIGHT)
        if tile==4:
            port("water" if shape in ("exchanger","boiler","turbine") else "vents")
        if tile==5: # pressure dial
            ring(16,16,15,DARK);ring(16,16,14,BRASS);ring(16,16,12,LIGHT)
            for i in range(9):
                a=math.radians(190+i*22)
                x,y=round(16+10*math.cos(a)),round(16+10*math.sin(a))
                r(x-1,y-1,x,y,RUST if i>5 else DARK)
            draw.line((u+16,v+18,u+(21 if on else 8),v+(10 if on else 15)),RUST,2)
            ring(16,18,2,DARK)
            r(13,23,19,24,IRON)
        if tile==6: # keyed socket or furnace center
            panel(IRON)
            ring(16,16,14,DARK);ring(16,16,12,COPPER);ring(16,16,10,RUST)
            ring(16,16,9,DARK)
            if shape in ("wind","mill","turbine","motor","crank"):
                for i in range(8):
                    a=i*math.tau/8
                    x,y=round(16+8*math.cos(a)),round(16+8*math.sin(a))
                    r(x-1,y-1,x+1,y+1,STEEL if not on else GOLD)
                bevel(11,11,21,21,STEEL)
                bevel(13,13,19,19,DARK)
            elif shape in ("grate","burner"):
                for x in range(10,23):
                    h=3+(x*7)%8
                    r(x,21-h,x,21,hot if on else RUST)
                    r(x,21-h//2,x,21,glow if on else DARK)
            else:
                for radius in (8,5,2):
                    ring(16,16,radius,hot);ring(16,16,radius-1,DARK)
        if tile==7: # riveted status light
            bevel(0,0,31,31,BRASS);bevel(4,5,27,26,DARK)
            r(7,8,24,23,lamp);r(9,10,22,11,glow)
        if tile>=8:
            col=(IRON,STEEL,BRASS,COPPER,DARK,"#"+enamel,hot,BLUE)[tile-8]
            bevel(0,0,31,31,col)
            for y in range(2,30):
                for x in range(2,30):
                    n=((x//5+y//3*13+x*y//43)%7)-3
                    im.putpixel((u+x,v+y),shade(col,n*2+(8 if y<7 else -9 if y>25 else 0)))
    return im

def geometry(name):
    shape,enamel,rear,mark=DEVICES[name]
    parts=[]
    def box(a,b,tile,front=None,omit=(),special=None):
        faces={}
        for face,index in zip(("west","down","north","east","up","south"),range(6)):
            if face in omit:continue
            n=(special or {}).get(face,front if face=="north" and front is not None else tile)
            x,y=n%4*4,n//4*4
            f={"texture":"#panel","uv":[x,y,x+4,y+4]}
            if (a+b)[index]==(0 if index<3 else 16):f["cullface"]=face
            faces[face]=f
        parts.append(dict(**{"from":a,"to":b},faces=faces))
    def raised(x,y,w,h,z,mat,front=None,back=4):
        box([x,y,z],[x+w,y+h,back],mat,front,("south",))
    def collar(metal=10):
        # Clipped corners keep the central port visible between the four frame uprights.
        raised(4,2.25,8,11,2.6,metal)
        raised(2.5,4,11,7.5,2.4,metal)
        raised(3.5,3.25,9,9,1.5,8,6,2.4)
    def dial(x,y,size=3.5):
        raised(x,y,size,size,.35,10,5)
    def tubes(xs,y,h,z,mat,back=4):
        for x in xs:raised(x,y,.8,h,z,mat,back=back)
    def flywheel():
        collar(9)
        raised(6.4,6.4,3.2,3.2,.65,9,8,1.5)
        raised(7.15,7.15,1.7,1.7,0,10,back=.65)
    box([0,0,4],[16,16,16],1,0,special={"up":3,"down":4,"south":2})
    # Four-sided frame around the sunken service bay. Leave room for adjacent blocks.
    box([0,0,0],[16,1.5,4],8,9,("south",))
    box([0,14,0],[16,16,4],8,13,("south",))
    for x in (0,14.5):
        box([x,1.5,0],[x+1.5,14,4],8,10,("south","up","down"))
    # Work light in the lintel, recessed below its lip.
    raised(11.7,12.4,1.9,1.35,.1,10,7)
    if shape in ("grate","burner"):
        collar(11)
        if shape=="grate":
            tubes((5,6.7,8.45,10.2),4.4,6.7,.6,8,1.5)
            raised(3.1,6.9,1.2,1.7,.5,9)
            raised(11.6,6.8,1.8,1.8,.45,10)
        else:
            for y in (5.1,7.35,9.6):raised(4.4,y,7.2,.7,.7,11,back=1.5)
            raised(7,1.6,2,2.8,1,15)
    elif shape=="coil":
        for i in range(5):
            y=3.1+2*i
            raised(3.1,y,9.8,1.25,1.85,11)
            raised(4,y+.28,8,.69,.75,14,back=1.85)
            raised(11.96 if i%2==0 else 2.94,y+.16,.79,2.21 if i<4 else .93,1.57,10)
        dial(8.4,10.4,3)
    elif shape in ("stack","cells"):
        for x in (3,6.7,10.4):
            raised(x,3,2.55,8.8,2,8)
            raised(x+.55,3.2,1.45,8.4,1.3,14 if shape=="stack" else 15,back=2)
            for y in (2.7,10.6):raised(x-.22,y,3,1.4,.8,9)
        raised(2.25,6.1,11.5,1,.45,10)
        if shape=="cells":dial(6.5,5,3)
    elif shape=="pistons":
        for x,stroke in ((3,2),(9.6,4)):
            raised(x,8.9,3.4,3.45,1.5,11)
            raised(x+1.1,stroke+1,1.2,8-stroke,2,9)
            raised(x,2,3.4,stroke,1.6,13)
            raised(x-.25,stroke+1.2,3.9,1,.7,10)
        raised(6.45,3.6,3.1,5,2.2,8)
        dial(6.25,8.65,3.5)
        raised(6.85,4.9,2.3,2.3,.5,11)
    elif shape in ("boiler","exchanger"):
        if shape=="boiler":
            raised(4.15,2.4,7.7,10.2,2,11)
            raised(5,2,6,11,1.85,13)
            for y in (3,10.8):raised(3.9,y,8.2,1,1,10)
            dial(5.65,7.4,4.7)
            raised(6,3.4,4,3.6,.65,8,6)
            raised(12.4,3.1,.95,7.8,1.8,15)
            for y in (4,6,8):raised(12,y,1.1,.28,1.5,9)
        else:
            for i in range(5):
                raised(2.8,3.2+i*2,10.4,.86,1.6,11 if i%2==0 else 15)
            for x,col in ((2.4,11),(12.27,15)):
                raised(x,2.7,1.5,9.8,.85,col)
                for y in (3,10.2):raised(x-.25,y,2,1.2,.45,10)
            dial(6,6.15,4)
    else:
        flywheel()
        if shape=="crank":
            box([7.4,7.4,.35],[13.3,8.6,.77],10)
            box([11.8,5.6,.12],[13.05,7.9,.94],13)
        elif shape=="motor":
            for x in (2,12.9):
                for y in (5,7,9):raised(x,y,1.1,1.55,.9,11)
        elif shape=="turbine":dial(2,10.2,3.5)
        elif shape=="wind":
            for y in (3,11.75):raised(5,y,5.8,.68,.85,9)
        elif shape=="mill":
            for x in (2.35,12.6):raised(x,3.1,1,8,.7,15)
    return parts


def install(write,resources,names):
    assert set(names)==set(DEVICES)
    base=resources/"assets/jugcraft"
    pack=resources/"resourcepacks"/PACK_ID/"assets/jugcraft"
    for name in DEVICES:
        ident="jimta_"+name
        model="thermal/"+name
        for on in (False,True):
            suffix="_active" if on else ""
            texture="block/"+model+suffix
            save_rgba(atlas(name,on),base/"textures"/(texture+".png"))
            data=dict(parent="jugcraft:block/"+model if on else "minecraft:block/block",
                      textures=dict(panel="jugcraft:"+texture,particle="#panel"))
            if not on:data["elements"]=geometry(name)
            write(base/"models/block"/(model+suffix+".json"),data)
        for target,detailed in ((base,DEFAULT_STYLE=="steampunk"),(pack,DEFAULT_STYLE!="steampunk")):
            path="jugcraft:block/"+(model if detailed else ident)
            variants={f"facing={face},lit={str(on).lower()}":dict(model=path+("_active" if on else ""),y=rot)
                      for face,rot in FACING_Y.items() for on in (False,True)}
            write(target/"blockstates"/(ident+".json"),dict(variants=variants))
            write(target/"items"/(ident+".json"),dict(model=dict(type="minecraft:model",model=path)))
