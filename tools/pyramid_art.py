"""Martian sanctuaries. Original reliefs, celestial pavement and instruments.
OpenAI Codex (GPT-6). Generated with the rest of Mars by tools/mars.py.
"""
import math
import sys
import river_work_art as work
from random import Random
from PIL import Image, ImageDraw, ImageOps
from canal_art import box, paint
from martian_art import colors, store, GOLD, CREAM, BLUE, INK, RUBY
from zero_studio import ICE, VOID, stipple, border
from glass_cut import SEA, HONEY
from wayfarer import A, save
import lunar_groves as kit

NIGHT=colors("100f25 181730 242048 302958 47407a 675ca5 9b8fd0 dfcef9")
BRASS=colors("452436 733536 a9512c d07a31 efa93f f8ce66 ffea9b fff9df")
JADE=colors("0c1c32 113048 134558 176467 219584 57c5a1 99f5c7 ebffde")
GLYPHS=[
    "....55.. ....5777 .....5.. .5...5.. .75555.. .5555... ..5.5... ..5.5...",
    "....5... ...55... ..575... .5555... ....5... 7......7 .555555. ..5555..",
    "....5... .5.575.5 .5575755 .5555555 ..55555. ...555.. ....5... .5555555",
]
SIGNS=[
    "...77... ...77... ..7557.. .75..57. .75..57. ..7557.. ...77... ...77...",
    "..77.... .775.... 775..... 75...... 75...... 775....5 .775555. ..7777..",
    "7......7 57....75 .57..75. ..5775.. ..5775.. .57..75. 57....75 7......7"
]


def carved(im,x,y,shape,p):
    for dx,dy,n in [(0,1,0),(-1,0,2),(0,0,None)]:
        paint(im,x+dx,y+dy,shape,[p[n]]*8 if n is not None else p)


def field(w,h,p,k,seed):
    im=Image.new("RGB",(w,h),p[k])
    r=Random(seed)
    d=ImageDraw.Draw(im)
    for _ in range(w*h//13):
        x,y=r.randrange(w),r.randrange(h)
        d.line((x,y,x+r.randrange(4),y),p[k+r.choice((-1,1))])
    return im


def facet(d,points,p,k):
    d.polygon(points,p[k],outline=p[0])
    d.line(points[:2],p[min(7,k+2)])


def royal(frame):
    # Embossed solar death mask. Two flaring striped wings frame a face
    # carved mostly in profile planes. The lower register is a shadow play.
    im=field(48,48,NIGHT,2,20)
    d=ImageDraw.Draw(im)
    p=BRASS
    for x in range(2,47,4):
        d.line((x,1,x+1,1),p[4])
        d.point((x,2),p[2])
    for i in range(2):
        facet(d,[(1,8),(15,4),(21,14),(13,34),(2,34),(6,20)],p,4)
        for y in range(10,34,4):
            d.line((6,y,15,y-2),JADE[1],3)
            d.line((6,y,14,y-2),JADE[4 if i==0 else 3])
        d.line((2,9,13,6),p[6])
        d.line((5,21,2,33),p[6])
        d.rectangle((6,25,9,30),p[1])
        d.rectangle((7,25,8,28),JADE[6])
        im=ImageOps.mirror(im)
        d=ImageDraw.Draw(im)
    facet(d,[(10,10),(18,4),(30,4),(37,10),(35,23),(28,33),(20,33),(12,23)],p,4)
    d.polygon([(25,7),(36,11),(34,23),(27,32),(24,32)],p[3])
    d.line((12,14,19,9,27,9),p[6],2)
    for side in (-1,1):
        x=23 if side<0 else 24
        def pt(a,b):return x+side*a,b
        d.line([pt(1,17),pt(8,13),pt(12,13)],p[1],2)
        d.line([pt(2,15),pt(8,12),pt(11,12)],p[5])
        eye=[pt(2,20),pt(7,16),pt(12,16),pt(9,22),pt(4,22)]
        d.polygon(eye,VOID[0])
        d.line([pt(4,23),pt(9,23),pt(12,20)],p[6 if side<0 else 4])
        if frame!=1:
            d.line([pt(6,18),pt(6,21)],JADE[4],3)
            d.point(pt(6,18),JADE[7])
        d.line([pt(4,25),pt(9,24),pt(5,28)],p[5 if side<0 else 2])
    d.line((23,18,22,25,25,25),p[6])
    d.line((24,19,25,24),p[2])
    d.line((20,28,27,28),p[1])
    d.line((22,29,25,29),p[6])
    d.rectangle((22,31,25,35),JADE[2],p[1])
    d.line((23,31,23,35),JADE[6])
    d.polygon([(18,5),(29,5),(24,15)],JADE[1],outline=p[6])
    d.polygon([(21,7),(26,7),(24,12)],RUBY[5])
    d.point((23,7),p[7])
    d.rectangle((0,35,47,47),p[2])
    d.line((0,35,47,35),p[6])
    for i in range(3):
        x=i*16
        d.rectangle((x+1,36,x+14,46),p[4],p[1])
        d.line((x+2,37,x+13,37),p[5])
    for i,g in enumerate(GLYPHS):
        x=4+i*16
        if frame==0:carved(im,x,37,GLYPHS[1],JADE)
        else:paint(im,x,37,g,[NIGHT[2]]*8)
    return im


def singer(notes):
    # Silver reed crown, crescent ears, moving lids and three throat strings.
    im=field(48,48,VOID,2,31)
    d=ImageDraw.Draw(im)
    for x in range(3,47,4):
        y=2+abs(23-x)//2
        d.line((x,y,x,24),NIGHT[5],2)
        d.line((x,y,x,24),ICE[5])
        d.line((x,y,x+1,y),BRASS[6])
        d.point((x-1,y-2),ICE[6])
    d.ellipse((8,6,39,40),JADE[2],JADE[5],2)
    d.ellipse((11,9,36,37),NIGHT[0],NIGHT[4])
    for right in range(2):
        facet(d,[(2,16),(12,24),(16,24),(11,32),(5,29)],ICE,4)
        d.line((4,20,7,27,11,29),JADE[2],2)
        d.line((7,30,7,37),BRASS[5])
        d.rectangle((6,36,8,38),BRASS[4])
        d.point((6,36),BRASS[7])
        im=ImageOps.mirror(im)
        d=ImageDraw.Draw(im)
    facet(d,[(10,21),(16,14),(30,12),(38,20),(34,31),(24,39),(13,31)],ICE,4)
    d.polygon([(25,14),(36,20),(33,31),(24,37)],ICE[3])
    d.line((12,21,17,16,26,15),ICE[6],2)
    for i,x in enumerate((17,30)):
        h=notes+1
        d.ellipse((x-5,25-h,x+5,26+h),VOID[0])
        if notes:
            d.rectangle((x-1,26-notes,x+1,26+notes),JADE[5])
            d.point((x,26-notes),ICE[7])
        d.line((x-4,21,x+3,22),NIGHT[2],2)
        d.line((x-2,31,x+2,31),JADE[6])
    d.polygon([(20,16),(23,12),(27,16),(23,21)],BRASS[5])
    d.line((23,15,23,18),NIGHT[1],2)
    d.line((22,33,25,33),NIGHT[1],1+notes//2)
    for i,x in enumerate((15,23,31)):
        d.line((x,39,x,47),JADE[4],3)
        d.line((x,39,x,47),JADE[6])
        d.ellipse((x-3,39,x+3,45),BRASS[6] if i<notes else NIGHT[1],BRASS[4])
        if i<notes:d.point((x-1,41),BRASS[7])
    return im


def pavement():
    # A continuous map cut on the joints of the three movable courses.
    im=field(112,112,NIGHT,2,15)
    d=ImageDraw.Draw(im)
    for i in range(3):
        m=16*i
        end=111-m
        p=[ICE,JADE,BRASS][i]
        d.rectangle((m,m,end,end),outline=p[0],width=2)
        d.rectangle((m+2,m+2,end-2,end-2),outline=p[4])
        d.rectangle((m+13,m+13,end-13,end-13),outline=p[3])
        for step in range(4):
            y=m+7
            for x in range(m+8,end,16):
                if step==0 and x==56:continue
                if x==m+8:
                    paint(im,x-3,y-3,"...6... ...5... ..575.. 6577756 ..575.. ...5... ...6...",p)
                else:
                    paint(im,x-1,y-1,".5. 575 .5.",p)
                    if x<end-9:
                        d.line((x+3,y,x+6,y-2,x+10,y+2,x+13,y),p[3])
                        d.point((x+6,y-2),p[5])
                d.line((x-3,m+1,x+2,m+1),p[5])
            im=im.transpose(Image.Transpose.ROTATE_90)
            d=ImageDraw.Draw(im)
        d.rectangle((49,m+1,62,m+14),NIGHT[0],p[6])
        carved(im,52,m+4,SIGNS[2-i],p)
    d.ellipse((49,49,62,62),BRASS[4],BRASS[6])
    d.polygon([(55,49),(59,58),(55,56),(52,58)],VOID[0])
    d.line((55,50,55,55),BRASS[7])
    return im


def bearing(i,lit):
    im=stipple(NIGHT,2,113)
    border(im,BRASS,4)
    d=ImageDraw.Draw(im)
    if lit:
        border(im,BRASS,6)
        border(im,JADE,5,1)
        d.line((11,13,12,14,14,11),BRASS[7])
    d.point((7,1),ICE[7])
    d.line((6,2,8,2),ICE[6])
    p=[BRASS,JADE,ICE][i]
    carved(im,4,4,SIGNS[i],p)
    for j in range(i+1):d.point((2+j*2,13),p[7])
    if i==0:paint(im,12,5,"5.. 65. 765 65. 5..",p)
    if i==1:paint(im,1,5,"..5 .56 567 .56 ..5",p)
    if i==2:paint(im,6,12,"56765 .656. ..5..",p)
    return im


def tile(name,im,face):
    store(name,im)
    sides={k:"funerary_basalt" for k in ("north","south","east","west","up","down","particle")}
    sides[face]=name
    if face=="south":sides["north"]=name
    kit.parent(name,"cube",**sides)
    return kit.ref(name)


def mosaics():
    variants={}
    known={}
    for frame,im in enumerate([royal(0),royal(1),singer(3),*(cameo(i) for i in range(3))]):
        for i in range(9):
            x=16*(i%3)
            y=32-16*(i//3)
            part=im.crop((x,y,x+16,y+16))
            key=part.tobytes()
            if key not in known:known[key]=tile(f"watcher_{frame}_{i}",part,"south")
            variants[f"panel={i},portrait={frame}"]=known[key]
    kit.state("watcher_relief",variants)
    kit.item("watcher_relief","watcher_0_4")
    variants={}
    im=pavement()
    for i in range(49):
        x,y=16*(i%7),16*(i//7)
        tile(f"orbit_{i}",im.crop((x,y,x+16,y+16)),"up")
        for turn in range(4):variants[f"star={i},turn={turn}"]=kit.ref(f"orbit_{i}",90*turn)
    kit.state("star_pavement",variants)
    kit.item("star_pavement","orbit_17")
    bearings={}
    for i in range(3):
        for lit in (False,True):
            name=f"orbit_key_{i}"+("_bright" if lit else "")
            bearings[f"key={i},lit={str(lit).lower()}"]=tile(name,bearing(i,lit),"south")
    kit.state("harp_bearing",bearings)
    kit.item("harp_bearing","orbit_key_0")


def masonry():
    im=stipple(VOID,2,177)
    border(im,VOID,3)
    d=ImageDraw.Draw(im)
    for x,y in [(2,9),(4,8),(6,8),(10,4),(11,3),(11,12),(3,14)]:
        d.line((x,y,x+1,y-1),VOID[4])
    store("funerary_basalt",im)
    kit.cube("funerary_basalt")
    # The salt film dries unevenly up the once submerged wall.
    im=stipple(CREAM,5,122)
    d=ImageDraw.Draw(im)
    for x,h in enumerate([7,7,6,6,4,5,5,8,8,8,9,9,8,8,7,7]):
        d.line((x,h,x,15),SEA[3+x%3//2])
        d.line((x,h,x,h+1),ICE[6])
        d.point((x,h+2),SEA[6])
        d.point((x,15),SEA[1])
    paint(im,0,10,"..65.......5.... .5..65...65.5... 5.....555....555",SEA)
    store("flood_line",im)
    kit.cube("flood_line")
    im=stipple(INK,3,972)
    d=ImageDraw.Draw(im)
    d.line((0,1,15,1),NIGHT[6])
    for x in (0,8):
        paint(im,x,4,"..3..... .454.... 45.54... 5.6.54.4 .676.545 ..6...5.",BRASS)
        paint(im,x,12,"666..555 222..222",BRASS)
    d.line((0,15,15,15),INK[0])
    store("sail_selvedge",im)
    kit.cube("sail_selvedge")
    im=stipple(HONEY,3,177)
    border(im,HONEY,4)
    d=ImageDraw.Draw(im)
    for i in (3,6):
        d.rectangle((i,i,15-i,15-i),outline=BRASS[1])
        d.line((i,i,15-i,i),BRASS[6])
        d.line((i,i,i,15-i),BRASS[5])
    d.rectangle((7,7,8,8),BRASS[7])
    store("sun_channel",im)
    kit.cube("sun_channel")
    for name in ("funerary_basalt","flood_line","sail_selvedge","sun_channel"):kit.item(name)
    for i,name in enumerate(("ibis_carving","barque_carving","lotus_carving","hollow_bier")):
        im=stipple(JADE if i==3 else NIGHT,2,171+i)
        border(im,BRASS,4)
        border(im,BRASS,2,1)
        carved(im,4,4,GLYPHS[1 if i==3 else i],BRASS)
        for x in (2,12):
            paint(im,x,2,"65 21",BRASS)
            paint(im,x,12,"65 21",BRASS)
        store(name,im)
        kit.cube(name)
        kit.item(name)


def metals():
    # Separate exposed edges, dark returns, cast ribs and specular streaks.
    for name,p in [("rim",BRASS),("patina",JADE),("silver",ICE),("lapis",NIGHT)]:
        im=stipple(p,3,188)
        d=ImageDraw.Draw(im)
        for y,k in [(0,6),(1,4),(2,2),(3,1),(5,4),(8,2),(10,5),(11,3),(12,1),(14,5),(15,2)]:
            d.line((0,y,15,y),p[k])
        for x in (1,6,13):
            paint(im,x,0,"77 65 4. .. 21 65 54 43 32 .. 76 43",p)
        store("sunwell_"+name,im)
        im=stipple(p,3,151)
        border(im,p,5)
        border(im,p,2,1)
        d=ImageDraw.Draw(im)
        for i in (3,6,8,13):
            d.line((0,i,i,0),p[5 if i!=8 else 4])
        store("sunwell_"+name+"_cap",im)
    im=stipple(ICE,4,47)
    d=ImageDraw.Draw(im)
    for i,k in enumerate((3,4,5,6,7,6,4,3,3,4,6,7,5,4,4,3,2,2,3,4,5,4,3,2,3)):
        d.line((0,i,i,0),ICE[k])
    d.line((0,0,11,0),BRASS[6])
    d.line((0,1,0,9),BRASS[4])
    d.line((11,0,11,9,0,9),BRASS[2])
    paint(im,3,2,".7. 777 .7.",ICE)
    store("sunwell_glint",im)
    im=stipple(BRASS,5,256)
    paint(im,4,4,"...77... .7.77.7. ..7777.. 77777777 77777777 ..7777.. .7.77.7. ...77...",BRASS)
    store("sunwell_light",im)
    # The mirror's two ports are also readable from overhead.
    im=stipple(NIGHT,2,183)
    paint(im,3,0,"..77... .7777.. 7.77.7. ..77... ..77... ..77777 ..77777",BRASS)
    paint(im,9,3,"7.. 77. 777 777 77. 7..",BRASS)
    store("sunwell_angle",im)
    for hour in range(4):
        im=stipple(NIGHT,1,112)
        d=ImageDraw.Draw(im)
        d.arc((1,1,12,13),180,360,BRASS[4])
        d.line((0,9,13,9),JADE[5])
        x,y=[(2,8),(5,4),(8,3),(11,8)][hour]
        d.ellipse((x-2,y-2,x+2,y+2),BRASS[6],BRASS[4])
        d.point((x,y-1),BRASS[7])
        for j in range(hour+1):d.line((2+3*j,11,2+3*j,12),ICE[6])
        store("sunwell_hour_"+str(hour),im)


def metal(lo,hi,mat="rim",v=0,top=None):
    return box(lo,hi,(mat,0,v),(top or mat+"_cap",0,0))


def tilt(piece,axis,angle,at):
    piece["rotation"]=dict(axis=axis,angle=angle,origin=at)
    return piece


def instrument(key,pieces):
    used={f["texture"][1:] for piece in pieces for f in piece["faces"].values()}
    tex={k:"jugcraft:block/sunwell_"+k for k in sorted(used)}
    from model_writer import finish_elements
    finish_elements(pieces)
    save(A/f"models/block/{key}.json",dict(parent="minecraft:block/block",
         textures=dict(particle="jugcraft:block/funerary_basalt",**tex),elements=pieces))


def instruments():
    metals()
    foot=[metal([1,0,1],[15,2,15],"lapis"),metal([2,2,2],[14,3,14]),
          metal([4,3,4],[12,5,12],"patina",4),metal([5,5,5],[11,7,11],"rim",10)]
    # The two reflecting faces share a diagonal. Only the polished side catches light.
    plate=metal([2,5,7],[14,15,9],"patina")
    plate["faces"]["north"]=dict(texture="#glint",uv=[0,0,12,10])
    angled=[plate,metal([1,15,7],[15,16,9]),metal([1,4,7],[15,5,9])]
    for x in (1,14):angled.append(metal([x,5,7],[x+1,15,9]))
    instrument("cistern_mirror",foot[:2]+[metal([2,3,2],[14,4,14],"patina",0,"angle")]+
               [tilt(piece,"y",-45,[8,5,8]) for piece in angled])
    kit.state("cistern_mirror",{f"turn={i}":kit.ref("cistern_mirror",90*i) for i in range(4)})
    kit.item("cistern_mirror")
    # A gilded, open tuning fork holds a suspended square of sunlight.
    pieces=foot+[metal([3,7,6],[13,8,10])]
    for x in (2,12):
        pieces.extend([metal([x,7,7],[x+2,14,9],"patina"),metal([x,13,7],[x+2,15,9])])
    jewel=box([6,9,6],[10,13,10],("light",6,6))
    pieces.append(tilt(jewel,"z",45,[8,11,8]))
    instrument("well_of_light",pieces)
    kit.state("well_of_light",{"":kit.ref("well_of_light")})
    kit.item("well_of_light")
    for lit in (False,True):
        pieces=foot+[metal([4,7,4],[12,8,12]),metal([3,8,3],[13,9,13],"patina",0,"light" if lit else "lapis_cap")]
        for lo,hi in [([2,8,2],[14,11,3]),([2,8,13],[14,11,14]),([2,8,3],[3,11,13]),([13,8,3],[14,11,13])]:
            pieces.append(metal(lo,hi,"rim"))
        if lit:pieces.append(tilt(box([6,11,6],[10,15,10],("light",6,6)),"z",45,[8,13,8]))
        instrument("full_chalice" if lit else "dry_chalice",pieces)
    kit.state("dry_chalice",{"lit=false":kit.ref("dry_chalice"),"lit=true":kit.ref("full_chalice")})
    kit.item("dry_chalice")
    for i in range(4):
        top=metal([1,9,1],[15,11,15],"rim",0,"hour_"+str(i))
        pieces=foot+[metal([3,7,3],[13,9,13],"lapis"),top]
        # A narrow triangular finial leaves the four painted hours readable.
        for j in range(3):pieces.append(metal([7,11+j,6+j],[8,12+j,10],"patina"))
        instrument("bridge_hour_"+str(i),pieces)
    kit.state("shadow_clock",{f"turn={i}":kit.ref("bridge_hour_"+str(i)) for i in range(4)})
    kit.item("shadow_clock","bridge_hour_3")


NAMES={
    "suspended_sail":"Suspended Indigo Sail",
    "flood_line":"High Water Saltstone","sun_channel":"Sun Channel Tile",
    "funerary_basalt":"Funerary Basalt","sail_selvedge":"Gold-Hemmed Indigo Sail",
    "well_of_light":"Well of Light","cistern_mirror":"Cistern Mirror","dry_chalice":"Cistern Chalice",
    "hollow_bier":"Hollow Bier","shadow_clock":"Bridge Shadow Clock",
    "ibis_carving":"Ibis Carving","barque_carving":"Barque Carving","lotus_carving":"Lotus Carving",
    "watcher_relief":"Watcher Relief","star_pavement":"Star Pavement","harp_bearing":"Harp Bearing",
}
def canopy():
    # Paint the whole half-span at once. Diagonal gathers radiate from the
    # two lashings. The dye has bleached along the exposed ridges.
    im=Image.new("RGB",(144,80))
    r=Random(541)
    for x in range(144):
        for z in range(80):
            edge=min(z,79-z)
            t=max(0,(x-8)/136)
            fold=math.sin((edge+2)*(.31+.9*t**3)+2.8*t+math.sin(x*.09)*.25)
            fade=math.sin(x*.036+z*.12)+math.cos(x*.085-z*.13)
            k=round(3+1.15*fold+.48*fade+r.uniform(-.35,.35))
            color=NIGHT[max(1,min(6,k))]
            if edge in (0,6):color=BRASS[4 if edge else 6]
            if edge in (1,5,7):color=NIGHT[0]
            if 2<=edge<=4 and abs((x%8)-4)==edge-1:color=BRASS[5]
            if x%32 in (7,8) and edge>8:color=NIGHT[2 if x%32==7 else 5]
            if x>138 and edge<7:color=BRASS[3+(x+edge)%3]
            im.putpixel((x,z),color)
    variants={}
    rise=lambda n:.25+min(4,n)*math.tan(math.pi/8)+max(0,n-4)
    for i in range(9):
        a,b=rise(max(0,i-1)),rise(i)
        y=((a+b)/2%1)*16
        angle=(0 if not i else 22.5 if i<=4 else 45)
        half=8/math.cos(math.radians(angle))
        for j in range(5):
            name=f"bridge_silk_{i}_{j}"
            top=im.crop((i*16,j*16,i*16+16,j*16+16))
            store(name,top)
            piece=box([8-half,y-.65,0],[8+half,y+.65,16],("weft",0,0))
            for face,details in piece["faces"].items():
                details["uv"]=[0,0,16,16 if face in ("up","down") else 1]
            if angle:tilt(piece,"z",angle,[8,y,8])
            save(A/f"models/block/{name}.json",dict(parent="minecraft:block/block",ambientocclusion=False,
                 textures=dict(particle="jugcraft:block/sail_selvedge",weft="jugcraft:block/"+name),elements=[piece]))
            for facing,rotation in kit.FACING.items():
                variants[f"facing={facing},span={i},strip={j}"]=kit.ref(name,rotation)
    kit.state("suspended_sail",variants)
    kit.item("suspended_sail","bridge_silk_5_0")


STONE=colors("15142a 2c2841 47425a 615f77 828098 a6a6bb c9cbd7 f4ecde")
HIDE=colors("311b29 543031 764030 9b572e b7783f cf9350 efb966 f7da90")


def cameo(k):
    # Martian accounts of the first visitors. Saltstone for the herder,
    # ivory for the herd and honey glaze for the pollinator.
    im=field(48,48,VOID,2,415+k)
    d=ImageDraw.Draw(im)
    p=(JADE,BRASS,ICE)[k]
    d.ellipse((2,2,45,45),NIGHT[1],p[4],2)
    d.ellipse((5,5,42,42),outline=p[2])
    for x,y in [(3,4),(43,3),(6,39),(40,41),(8,15),(38,11),(6,29),(39,32)]:
        paint(im,x,y,".6. 575 .4.",p)
    d.line((0,46,47,46),p[4])
    d.line((0,1,47,1),p[3])
    if k==0:
        # A rancher with the familiar broad brim and bright neckerchief.
        facet(d,[(8,45),(11,39),(19,35),(29,35),(39,40),(40,45)],JADE,3)
        facet(d,[(13,36),(32,35),(27,45),(21,43)],RUBY,5)
        d.line((19,39,26,41,31,36),RUBY[2],2)
        facet(d,[(10,16),(37,16),(36,30),(29,37),(18,37),(11,31)],STONE,5)
        d.polygon([(29,17),(36,17),(35,30),(29,36),(24,36)],STONE[4])
        d.line((11,19,36,19),STONE[2],3)
        d.line((14,32,20,35,24,35),STONE[6])
        for x in (17,30):
            d.ellipse((x-4,21,x+3,31),VOID[0])
            d.line((x-2,23,x-2,26),ICE[3],2)
            d.point((x-1,23),ICE[7])
            d.point((x,24),ICE[5])
        d.line((22,27,22,31,24,31),STONE[7])
        facet(d,[(12,16),(15,5),(22,7),(30,4),(35,16)],HIDE,4)
        d.line((16,8,21,10,29,7),HIDE[2],2)
        d.line((14,13,32,13),RUBY[2],2)
        d.rectangle((22,12,25,14),BRASS[6])
        facet(d,[(2,12),(12,15),(34,15),(45,11),(42,17),(32,19),(11,19),(4,17)],HIDE,3)
        d.line((3,12,12,15,34,15,44,11),HIDE[6])
    elif k==1:
        for x,sign in [(11,-1),(36,1)]:
            pt=lambda a,b:(x+sign*a,b)
            facet(d,[pt(0,16),pt(5,12),pt(6,5),pt(9,12),pt(5,19),pt(0,20)],CREAM,5)
            facet(d,[pt(0,20),pt(9,19),pt(6,26),pt(0,25)],STONE,5)
            d.line([pt(2,22),pt(6,21)],RUBY[3],2)
        facet(d,[(10,15),(17,10),(31,10),(37,16),(34,35),(29,40),(18,40),(12,35)],CREAM,6)
        d.polygon([(11,16),(19,13),(23,19),(18,28),(12,27)],STONE[4])
        d.polygon([(29,11),(36,16),(35,23),(29,19)],STONE[5])
        d.line((23,19,23,27),CREAM[7],3)
        paint(im,20,11,"...7... ..767.. .76567. ..767.. ...7...",BRASS)
        for x in (16,31):
            d.rectangle((x-2,21,x+2,25),VOID[0])
            d.point((x-1,22),ICE[7])
        facet(d,[(13,30),(18,27),(30,27),(34,30),(32,36),(16,36)],STONE,5)
        for x in (18,29):d.rectangle((x-1,30,x+1,32),STONE[1])
        d.line((19,37,28,37),HIDE[1])
        d.rectangle((21,40,26,44),BRASS[5],BRASS[1])
        d.line((22,41,22,43),BRASS[7])
    else:
        for x,sign in [(18,-1),(29,1)]:
            pt=lambda a,b:(x+sign*a,b)
            facet(d,[pt(0,25),pt(9,9),pt(15,12),pt(15,20),pt(5,28)],ICE,5)
            d.line([pt(4,22),pt(11,14),pt(13,18)],JADE[2])
            d.line([pt(0,18),pt(2,9),pt(6,6)],HIDE[6],2)
            d.rectangle([pt(7 if sign<0 else 5,5),pt(5 if sign<0 else 7,7)],BRASS[5])
            d.line([pt(0,32),pt(7,35),pt(9,39)],HIDE[1],3)
        d.ellipse((13,17,34,41),HIDE[1],VOID[0])
        d.line((16,34,31,34),BRASS[5],3)
        d.line((20,39,27,39),BRASS[4],2)
        facet(d,[(11,20),(15,15),(32,15),(36,20),(34,31),(13,31)],BRASS,4)
        d.line((15,17,31,17),BRASS[6],2)
        for x in (17,30):
            d.rectangle((x-3,20,x+2,27),VOID[0])
            paint(im,x-2,21,"76 4.",ICE)
        d.line((21,28,24,29,26,28),HIDE[1])
        d.rectangle((22,20,25,24),HIDE[2])
        d.line((23,21,23,23),HIDE[6])
    # Worn glaze and short, directional facets. Leave the eye highlights clear.
    r=Random(909+k)
    shade={p[i]:p[i-1] for p in (STONE,CREAM,HIDE,BRASS,JADE,ICE) for i in range(3,7)}
    for _ in range(220):
        x,y=r.randrange(1,46),r.randrange(2,46)
        c=im.getpixel((x,y))
        if c in shade:
            d.point((x,y),shade[c])
            if im.getpixel((x+1,y))==c:d.point((x+1,y),shade[c])
    return im


GIFTS=("cistern_orrery","tomb_orrery","harp_orrery")


def orreries():
    # Wound brass instruments. A pale moon on a pivot traces a short arc
    # over a relief of the town. The star map is enamel inlaid in the base.
    # A cratered pearl. The inlay reads on all six sides even at arm's length.
    im=stipple(STONE,5,55)
    paint(im,0,0,".666666. 67556554 76664554 66555444 65654343 66544333 55433323 .443322.",STONE)
    store("sunwell_luna",im)
    im=stipple(NIGHT,1,87)
    d=ImageDraw.Draw(im)
    d.ellipse((0,0,11,11),outline=BRASS[4])
    d.ellipse((2,2,9,9),outline=JADE[4])
    for x,y in [(2,2),(9,2),(1,8),(9,9),(6,1),(5,10)]:d.point((x,y),BRASS[7])
    store("sunwell_map",im)
    # Individual masonry courses, striped lintels, indigo canvas and a
    # fluted door on a shared sheet. Keep the pixel scale even on thin edges.
    im=stipple(HONEY,4,74)
    paint(im,0,0,"6656454566555466 4324343234343243 2122212221221222 6545654565456545 3333433433434334",HONEY)
    paint(im,0,5,"6775667566556655 5564556455445544 3443333433333334",CREAM)
    paint(im,0,8,"6764567467645674 3424342434243424 1121112111211121",JADE)
    paint(im,0,11,"3454565434545654 1232343212323432",NIGHT)
    paint(im,0,13,"6565456565654565 2121112121211121 5543435555434355",BRASS)
    store("sunwell_town",im)
    def course(lo,hi,v=0):
        part=box(lo,hi,("town",0,v))
        for face,details in part["faces"].items():
            u,_,w,h=details["uv"]
            details["uv"]=[0,v,min(16,(w-u)*2),min(16,v+max(1,min(3,(h-v)*2)))]
        return part
    for k,name in enumerate(GIFTS):
        variants={}
        base=[metal([1,1,1],[15,1.6,15]),metal([1.4,1.6,1.4],[14.6,2.2,14.6],"patina"),
              metal([1.8,2.2,1.8],[14.2,3.7,14.2],"lapis",3,"map"),
              metal([7.5,3.6,2.5],[8.5,6,3.5],"rim"),metal([7,5,2.25],[9,7,3.75],"patina")]
        for x in (2,12):
            for z in (2,12):base.append(metal([x,0,z],[x+2,1,z+2],"rim",10))
        for x in (2,4,6,9,11,13):base.append(course([x,2.2,14.2],[x+.5,3.3,14.45],13))
        if k==0:
            for i in range(3):
                for x in (4.5-i,10.5+i):
                    base.extend([course([x,3.7,5],[x+1,5+i,12-i],5),
                                 course([x,5+i,5],[x+1,5.45+i,12-i],8)])
            for x in (5,10):base.append(course([x,3.7,6],[x+1,8.1,7],5))
            base.extend([course([4.5,8,5.8],[11.5,8.6,7.2],8),
                         course([5,8.6,6],[11,9,7],5),
                         course([7.65,3.7,6],[8.35,3.85,12],13),
                         tilt(box([7.45,5,9],[8.55,6.1,10.1],("light",6,6)),"z",45,[8,5.55,9.5])])
        elif k==1:
            for x,h in [(2.6,10.5),(10.4,9)]:
                base.extend([course([x-.4,3.7,6],[x+3.4,5,11]),course([x,5,6.4],[x+3,6.5,10.6]),
                             course([x,6.5,6.5],[x+3,h-1,7],11),
                             course([x-.3,h-1,6.1],[x+3.3,h-.45,10.9],8),
                             course([x,h-.45,6.4],[x+3,h,10.6],13),
                             course([x+.7,h,7.1],[x+2.3,h+.6,9.9])])
                for dx in (0,2.5):base.append(course([x+dx,6.5,10],[x+dx+.5,h-1,10.5],5))
            base.append(course([5.6,5.5,7.5],[10.4,6,10]))
            for x,angle in [(6.7,-22.5),(9.3,22.5)]:
                base.append(tilt(course([x-1.5,7.2,8],[x+1.5,7.5,10],11),"z",angle,[x,7.35,9]))
        else:
            for i in range(3):
                base.append(course([2.7+i,3.7+i*.48,5+i],[13.3-i,4.18+i*.48,12-i],8 if i!=1 else 5))
            for x,h in [(3,8.7),(4.3,8),(11,6.9),(12.3,6.5)]:
                base.append(course([x,4,7],[x+.7,h,7.8],5))
                base.append(course([x-.1,h,6.9],[x+.8,h+.4,7.9],13))
            base.append(course([6.3,5,7],[9.7,9,7.7],11))
            base.append(course([6,9,6.9],[10,9.4,7.8],8))
            for x in (7,8.5):base.append(box([x,7.6,7.7],[x+.45,8.1,7.8],("light",6,6)))
        for index,angle in enumerate((0,45,22.5,-22.5,-45)):
            pearl=box([6.55,12.55,1.55],[9.45,15.45,4.45],("luna",0,0))
            for f in pearl["faces"].values():f["uv"]=[0,0,8,8]
            arm=[metal([7.78,6,2.78],[8.22,14,3.22]),pearl,course([7.1,12,2.1],[8.9,12.55,3.9],13)]
            parts=base+[tilt(piece,"z",angle,[8,6,3]) for piece in arm]
            instrument(name+"_"+str(index),parts)
        for rev in (False,True):
            for beat in range(5):
                frame=5-beat if rev and beat else beat
                variants[f"beat={beat},returning={str(rev).lower()}"]=kit.ref(name+"_"+str(frame))
        kit.state(name,variants)
        kit.item(name,name+"_1")
        kit.loot(name)
    kit.tags("block",list(GIFTS),"mineable/pickaxe")


def generate():
    canopy()
    masonry()
    mosaics()
    instruments()
    items=work.generate(sys.modules[__name__])
    orreries()
    for key in NAMES|work.NAMES:kit.loot(key)
    kit.tags("block",[k for k in NAMES if k not in ("sail_selvedge","suspended_sail")],"mineable/pickaxe")

    names=NAMES|work.NAMES|dict(zip(GIFTS,("Water Stair Orrery","Twin Sails Orrery","Wind Harp Orrery")))
    return items | {"block.jugcraft."+k:v for k,v in names.items()} | {"mars.jugcraft."+k:v for k,v in work.TEXT.items()}
