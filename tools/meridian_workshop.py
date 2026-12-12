"""Iona's Infinite Workshop. Native block meshes, enamel textures and the celestial gallery."""
from math import cos, sin, pi, hypot, atan2
import workshop_cathedral
from random import Random
from PIL import Image, ImageDraw

GIFTS = dict(tide_world="Nella’s Moonpool", ember_world="Brindle’s Ring Furnace",
             orchard_world="Pip’s Sunrise Orchard", impossible_clock="Iona’s Thirteen-Hand Clock")
TILES = dict(tide_mosaic="Twin Tide Mosaic", ember_mosaic="Orbit Mosaic",
             orchard_mosaic="Sun Orchard Mosaic", hour_mosaic="Thirteen Rays Mosaic")
WORDS = dict(
    enter="Dial to market   •   Sneak + use for the Infinite Workshop",
    title="IONA    /    Infinite Workshop    %s of 3",
    welcome="Iona cups a tiny world in her hands. “%s. A new apprentice! Will you finish my little worlds? Turn I and III. Press II to close the case.”",
    again="“%s! Visit %s. I left your work just as it was.”",
    master="“My fellow clockmaker, %s. I have kept your bench warm. Try the little worlds at home with a redstone pulse.”",
    core0="Water",core1="Ember",core2="Seed",sky0="Sun",sky1="Twin moons",sky2="Rings",
    pair="%s beneath %s", controls="I   %s      II   Assemble      III   %s",
    order0="Nella wants an ocean pulled by two tides.",
    order1="Brindle wants a furnace inside a golden hoop.",
    order2="Pip wants an orchard at daybreak.",
    order3="All three delivered. Iona has signed your clock.",
    pending="Make room and use /meridian gifts.",
    gift="Received %s. Click or pulse it at home. Keep it as a pattern for the Clockmaker’s Press.",
    stamp="Keep the miniature in your off hand. Press one Dream Bearing for a copy or eight Midnight Enamel for eight mosaic tiles.",
    miss0="“A single tide would tip the bowl. Give the water two moons.”",
    miss1="“The coals are spilling. Fit a ring around the ember.”",
    miss2="“That seed has slept long enough. Give it a sun.”",
    known="“We already sent that one upstairs. Try another heart.”",
    story0="“Nella wanted to see the sea again. Now she can keep it on her desk.”",
    story1="“Brindle will use this little sun to heat his tea. Please don't tell him how stars are made.”",
    story2="“Pip asked for a blossom that never falls. I gave her a tree that always grows another.”",
)
WORDS["return"]="Dial to market   •   Sneak reverses a key   •   /meridian leave"
# Dark, midtone and specular colors. Slot order matches WorkshopStage.
COLORS = [
    ("09091b","18152b","393047"),("5b2928","a85828","e49843"),("b45b2d","f4b44d","fff0ad"),
    ("967184","e1bba2","ffebce"),("cebbc8","f6e7d9","fffff7"),("082d42","087178","39ac9c"),
    ("19aca8","79fff0","dcffff"),("151b63","2756a2","67bdea"),("531730","b62935","f75e39"),
    ("b22d62","fc6290","ffd5df"),("de4223","ff9523","fff182"),("ffb242","fff29a","ffffff"),
    ("291035","50245f","914395"),("612c9e","af72ef","f6bcff"),("242132","625576","b79db6"),
    ("582031","c36240","ffbb75")]
def rgb(h):
    return tuple(bytes.fromhex(h))
def alloys():
    im=Image.new("RGB",(64,64))
    rng=Random(736)
    for k,(dark,mid,edge) in enumerate(COLORS):
        for y in range(16):
            for x in range(16):
                h=dark if x==15 or y==15 else edge if x==0 or y==0 else mid
                if 2<=x<=13 and 2<=y<=13 and k in (1,2,14,15):
                    if x+y in (7,8,9,18):h=edge
                    if x+y==22:h=dark
                v=rng.randrange(-5,6)+4-y//2
                im.putpixel((k%4*16+x,k//4*16+y),tuple(max(0,min(255,b+v)) for b in rgb(h)))
    return im

def mosaic(k):
    im=Image.new("RGB",(32,32))
    shades=[(7,5,6),(8,15,10),(5,9,11),(12,13,2)][k]
    for x in range(32):
        for y in range(32):
            u,v=x-15.5,y-15.5
            r,a=hypot(u,v),atan2(v,u)
            edge=min(x,y,31-x,31-y)
            mat=0
            if edge==1 or 12<r<13:mat=1
            if 13.4<r<14.4 or (edge==2 and max(abs(u),abs(v))>11):mat=2
            if r<11.8:
                mat=shades[0]
                if k==0:
                    if v>1+2*sin(u*.55):mat=shades[1]
                    if abs(v-4-2*sin(u*.55))<.9 or hypot(abs(u)-4,v+5)<2.9:mat=6
                elif k==1:
                    if r<6:mat=10
                    if abs(hypot(u,(v+.36*u)*3)-10)<1.6:mat=2
                elif k==2:
                    if abs(u)<1.3 and v>0:mat=1
                    if hypot(abs(u)-4,v+1)<3.8:mat=9
                    if hypot(u,v+6)<3.1:mat=11
                    if abs(v-6+.5*abs(u))<1 and abs(u)<7:mat=2
                elif r<3 or (r<10 and cos(13*a)>.26):mat=2
                elif 5<r<7:mat=13
            im.putpixel((x,y),rgb(COLORS[mat][2 if (x+y)%13<2 else 1]))
    return im

def miniature(k,open_case):
    parts=[]
    def box(col,x,y,z,w,h,d):
        u,v=col%4*4,col//4*4
        face={"texture":"#metal","uv":[u+.05,v+.05,u+3.95,v+3.95]}
        parts.append({"from":[round(p-d/2,3) for p,d in zip((x,y,z),(w,h,d))],
                      "to":[round(p+d/2,3) for p,d in zip((x,y,z),(w,h,d))],
                      "faces":dict.fromkeys(("north","south","east","west","up","down"),face)})
    light=(6,10,9,13)[k]
    box(0,8,.6,8,12,1.2,10)
    box(2,8,1.35,8,12.5,.3,10.5)
    box(1,8,2,8,11,1,9)
    box(0,8,2.7,8,11.6,.4,9.6)
    box(2,8,1.9,3.4,4.2,.88,.22)
    box(light,8,1.9,3.24,2.6,.54,.13)
    for s in (-1,1):
        box(2,8+s*4.9,1.8,3.4,.54,.95,.31)
        for j in range(3):
            box(light if open_case else 1,8+s*(2.8+j*1.18),2.96,4.45,.48,.12,.48)
    if k==3:
        box(12,8,7.8,8,9,10,4)
        box(1,8,9,8,11,8,3.5)
        for s in (-1,1):
            box(2,8+s*5.28,8,8,.49,10,4)
            box(13,8+s*5.28,13.5,8,.55,1,.55)
        for i in range(13):
            a=i*2*pi/13
            x,y=sin(a),cos(a)
            box(2,8+x*5.13,9+y*5.13,6,.94,1,.42)
            angle=a+(.23 if open_case else 0)
            for j in range(1,7 if i%3==0 else 5):
                box(11 if open_case else 13,8+sin(angle)*.64*j,9+cos(angle)*.64*j,5.64,.43,.43,.26)
        box(2,8,9,5.43,1.28,1.28,.34)
        box(6 if open_case else 0,8,9,5.2,.65,.65,.18)
        box(2,8,14.73,8,3,.47,.68)
        box(2,8,15.35,8,.54,1.3,.54)
    else:
        box(2,8,4.7,8,1.2,3.6,1.2)
        box(1,8,3.3,8,4,.73,4)
        base=(7,8,5)[k]
        for y,w in ((6,4),(7,6),(8,7),(9,7),(10,6),(11,4)):
            box(base,8,y,8,w,1,w)
            if y in (8,9):box(light if open_case else 1,8,y,8,w+.17,.43,w+.17)
        if k==0:
            for s in (-1,1):
                x=8+s*5.6
                top=13 if (s>0)==open_case else 10
                box(2,x,(top+3)/2,8,.39,top-3,.39)
                box(11 if open_case else 4,x,top,8,2.1,2.1,2.1)
                box(4,x,top,8,1.4,2.7,1.4)
                for j in range(4):
                    box(6,8+s*(j+.45),7+j*.45,4.39,.94,.81,.32)
        if k==1:
            for j in range(32):
                a=j*pi/16
                box(11 if open_case and j%3 else 2,8+6.3*cos(a),8.3+(2 if open_case else -2)*cos(a)+sin(a),8+5.1*sin(a),1.33,.43,1.34)
            for x,h in ((-1,2),(0,4),(1,1)):
                box(10 if open_case else 1,8+x,11.5+h/2,8,.75,h,.75)
        if k==2:
            box(1,8,12.3,8,1,2.7,1)
            for x,h in ((-2,13),(0,14.6),(2,13)):
                box(5,8+x,h,8,2.65,2,2.65)
                if open_case:
                    box(9,8+x,h+.5,6.65,1.9,1.6,.86)
                    box(11,8+x,h+.5,6.12,.72,.72,.32)
            for s in (-1,1):
                box(2,8+s*5,7,8,.38,8,.38)
                box(11 if open_case else 13,8+s*5,11,8,1.42,1.42,1.42)
    return dict(parent="minecraft:block/block",textures=dict(metal="jugcraft:block/meridian/workshop_alloys",
                particle="jugcraft:block/meridian/"+list(TILES)[k]),elements=parts)

def textures(assets):
    sky=assets/"textures/misc/workshop"
    root=assets/"textures/block/meridian"
    for f in (sky,root):f.mkdir(parents=True,exist_ok=True)
    atlas=alloys()
    atlas.save(root/"workshop_alloys.png")
    for k,key in enumerate(TILES):mosaic(k).save(root/(key+".png"))
    workshop_cathedral.generate(sky)

def generate(write,assets,data,lang,pick):
    for key,label in (GIFTS|TILES).items():
        name="meridian_"+key
        ident="jugcraft:"+name
        model="jugcraft:block/meridian/"+key
        lang["block.jugcraft."+name]=label
        if ident not in pick["values"]:pick["values"].append(ident)
        variants={}
        if key in GIFTS:
            for lit in (False,True):
                suffix="_open" if lit else ""
                write(assets/f"models/block/meridian/{key}{suffix}.json",miniature(list(GIFTS).index(key),lit))
                for face,y in zip(("north","east","south","west"),range(0,360,90)):
                    variants[f"facing={face},lit={str(lit).lower()}"]=dict(model=model+suffix,y=y)
        else:
            write(assets/f"models/block/meridian/{key}.json",dict(parent="minecraft:block/cube_all",textures=dict(all=model)))
            variants[""]=dict(model=model)
        write(assets/f"items/{name}.json",{"model":{"type":"minecraft:model","model":model}})
        write(assets/f"blockstates/{name}.json",dict(variants=variants))
        write(data/f"loot_table/blocks/{name}.json",dict(type="minecraft:block",pools=[
            dict(rolls=1,entries=[dict(type="minecraft:item",name=ident)],condition=dict(type="minecraft:survives_explosion"))]))
    lang.update({"message.jugcraft.workshop."+k:v for k,v in WORDS.items()})
