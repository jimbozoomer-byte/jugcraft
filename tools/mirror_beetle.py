"""Martian furrow mirrors and sunwheel pastry. Original art by OpenAI Codex (GPT-6).

A dark lapis beetle with a pair of polished sky mirrors. Each reflects a
cream sun and a line of ochre hills. The two halves meet on the resting
animal and part like shutters over transparent flight wings.
"""
from PIL import Image, ImageDraw
from canal_art import box, icon, paint, WHEAT
from lunar_residents import Atlas, bitmap
from martian_art import colors, store
from wayfarer import A, D, J, M, save, read, discovery
import lunar_groves as kit

SHELL=colors("161632 262049 353572 355898 2694ac 4ed2cd bbf9ea fffad9")
HONEY=colors("451c39 7d2736 b54428 eb6926 f7a026 ffd44b ffef9e ffffec")
CLAY=colors("381d36 642737 8c3332 b7492b d66731 e68e4b f4b970 fff0bd")
BLUE=colors("17162b 27254b 2b4162 236779 23999a 66c6af cfe9b1 fff1ca")
BASE="mirror_beetle_basin"
POD="mirror_beetle_pod"
TART="sunwheel_tart"
FIG="glass_fig"

# Reflection on one half. Warm digits are encoded as letters.
MIRROR=["112211","2d4442","d56753","d67343","d73ff3","d35hh4",
        "d45ff4","c54445","c44cd5","cdebc4","2cbb32","122221"]
FACE=["..233332..",".34744743.","23b6666b32","1h012210h1","1601ff1061","1223443221"]
BAND=["222334433222","33344bb44333","444bbffbb444","2bbbb44bbbb2","112234432211"]
PAL={str(i):v for i,v in enumerate(SHELL)}|dict(zip("abcdefgh",HONEY))
INK={k:tuple(v)+(255,) for k,v in PAL.items()}


def rows(im,x,y,pattern,pal=PAL):
    for j,row in enumerate(pattern):
        for i,k in enumerate(row):
            if k!=".":im.putpixel((x+i,y+j),pal[k]+(255,))


def flight():
    a=Atlas(128)

    def head(d,f,w,h):
        if f=="front":bitmap(d,FACE,INK)
        if f=="top":bitmap(d,["2344444432","3b444444b3","23bf44fb32","123bbbb321"],INK)
        if f in ("left","right"):bitmap(d,["2343","3453","b343","h023","6112","1232"],INK)

    def back(d,f,w,h):
        if f=="top":bitmap(d,["22344322","34b66b43","2b4554b2","b3f44f3b","b344443b",
            "234bb432","234ee432","12344321","11233211","11122111"],INK)
        if f in ("left","right"):bitmap(d,["4444554433","2bbb33bbb2","2233443321","1111221111"],INK)

    a.bone("thorax")
    a.part((-4,-1,-3),(8,4,10),"indigo",back,2)
    a.part((-5,-2,-7),(10,6,4),"indigo",head)
    a.bone("fruit","thorax",(0,4,0))
    def fruit(d,f,w,h):
        bitmap(d,["bcfc","efed","dgcd","cefb"] if h==4 else ["bcbc","dgfd","ehde","decd","bcdb"],INK)
    a.part((-2,-1,-2),(4,5,4),"gold",fruit)
    for sign,name in [(-1,"right"),(1,"left")]:
        def side(pattern):
            return pattern if sign<0 else [row[::-1] for row in pattern]
        def shell_panel(start):
            def mirror(d,f,w,h):
                if f in ("top","bottom"):
                    panel=[row[6-w:] for row in MIRROR[start:start+h]]
                    bitmap(d,side(panel if f=="top" else panel[::-1]),INK)
                elif w>3:
                    bitmap(d,["234555554432"[start:start+w],"2bbccddccbb2"[start:start+w]],INK)
            return mirror
        def silk(d,f,w,h):
            d.rectangle((0,0,w,h),fill=(0,0,0,0))
            if f not in ("top","bottom"):return
            pattern=[".........665",".....6655564","..6654..564.",".654...54...",
                     "65...554....","6..54.5.....","6.5..5......","65554.......",".44........."]
            bitmap(d,side(pattern if f=="top" else pattern[::-1]),INK)
        a.bone(name+"_mirror","thorax",(sign*2,-1.7,-3))
        # The outer rim narrows at both ends. Keep a single reflection
        # running from the hinge all the way to the tip.
        for start,width,length in [(0,4,2),(2,6,7),(9,5,2),(11,3,1)]:
            a.part((min(0,width*sign),-1,start),(width,2,length),"indigo",shell_panel(start))
        a.bone(name+"_silk","thorax",(sign*3,0,-2))
        a.part((min(0,12*sign),-.5,0),(12,1,9),"ice",silk)
        a.bone(name+"_legs","thorax",(sign*3,2,0))
        for z in (-3,0,4):
            a.part((-.5,0,z),(1,3,1),"indigo",level=1)
            a.part((-.5,3,z-.5),(1,1,2),"gold")
        a.bone("pollen",name+"_legs",(0,2,3))
        a.part((-1,0,-.5),(2,2,2),"gold",level=5)
        a.bone(name+"_feelers","thorax",(sign*3,-1,-6),(0,-sign*20,0))
        a.part((-.5,-1,-4),(1,1,4),"indigo")
        a.part((-.5,-2,-4),(1,1,1),"gold",level=6)
    a.finish("mirror_beetle")


def sprites():
    icon(POD,["................",".......22.......","......2dc2......",".....24ff42.....",
        "....25d44bc2....","...26e3444bd2...","...25d46654d2...","..13634hh64cc1..",
        "..14d46hgf42c1..","..14c456643bd1..","..13dc4443bd21..","...13dddddc21...",
        "....12344321....",".....122221.....",".......11......."],PAL)
    icon(FIG,["..........23....",".....34..24.....","....2564.3......",".....244d.......",
        "......1cec1.....",".....1dgfed1....","....1efhfded1...","...1dfhgccfed1..",
        "..1cfhgfefcgfc1.",".1cdfgfgecfbec1.",".1dfecedhfdcdb1.",".1cddfgffcegcb1.",
        "..1cedecdffcb1..","...1bcdffdcc1...","....11cddc11....","......1111......"],PAL)
    for k in (POD,FIG):kit.item(k,flat=True,standalone=True)


def model(key,maps,parts,scale=1.06,lift=3):
    textures={k:J+"block/"+v for k,v in maps.items()}
    textures["particle"]=next(iter(textures.values()))
    import json
    from model_writer import separate_coplanar
    parts=json.loads(json.dumps(parts))
    separate_coplanar(parts)
    save(A/f"models/block/{key}.json",dict(parent=M+"block/block",textures=textures,elements=parts,
         display=dict(gui=dict(rotation=[47,212,0],translation=[0,lift,0],scale=[scale]*3))))

def basin():
    # A turned clay lip surrounds a turquoise pool. Four compass marks
    # line up with the possible flight paths. Water brightens the inlay.
    for full in (False,True):
        im=Image.new("RGBA",(16,16),CLAY[2])
        d=ImageDraw.Draw(im)
        for i,k in enumerate([2,6,3,1]):d.rectangle((i,i,15-i,15-i),outline=CLAY[k])
        for y in range(4,12):
            for x in range(4,12):
                im.putpixel((x,y),BLUE[(4 if full else 2)+int((x+2*y)%7<2)])
        for angle in range(4):
            paint(im,5,0,".2332. 235532 .2552. ..55..",HONEY)
            im=im.transpose(Image.Transpose.ROTATE_90)
        store(BASE+("_wet" if full else ""),im)
    trim=Image.new("RGBA",(16,16),CLAY[1])
    paint(trim,0,0,"5565555555556555 3334323333234333 1111111111111111",CLAY)
    paint(trim,0,3,"3455434554345543 5444454444544445 2222222222222222",BLUE)
    paint(trim,0,6,"2333323333323332 4443434443434444 2221222221222222",CLAY)
    store("mirror_glaze",trim)
    rest=Image.new("RGBA",(16,16),SHELL[1])
    rows(rest,0,0,MIRROR)
    rows(rest,6,0,[line[::-1] for line in MIRROR])
    rows(rest,0,12,["234555555432","2bbccddccbb2","223334433322","111222222111"])
    store("mirror_sky",rest)
    im=Image.new("RGBA",(16,16),SHELL[2])
    rows(im,0,0,FACE)
    rows(im,0,6,BAND)
    rows(im,0,11,["23bbbb32","344ff443","24344342","12344321"])
    rows(im,12,0,["bcdc","egfd","fhec","deeb"])
    rows(im,12,5,["ddfd","dgfe","fced","cefb"])
    store("mirror_face",im)
    grub=Image.new("RGBA",(16,16),HONEY[2])
    paint(grub,0,0,"23332 35553 24542 36663 25552 36763 24542 35453 23332",HONEY)
    rows(grub,5,0,["23332","4h3h4","12321"])
    paint(grub,0,9,"345345345 234234234 121121121",HONEY)
    rows(grub,0,12,["234ffff432","2c455554c2","2344444432","1223333221"])
    store("mirror_grub",grub)
    states={}
    for n in range(7):
        name=BASE if n==0 else BASE+"_"+str(n)
        maps=dict(b=BASE+("_wet" if n in (4,5) else ""),t="mirror_glaze",s="mirror_sky",
                  h="mirror_face",g="mirror_grub")
        parts=[box((3,0,3),(13,2,13),("t",0,6),("b",3,3)),
               box((2,2,2),(14,4,14),("t",0,3),("b",2,2)),
               box((1,4,1),(15,5,15),("t",1,0),("b",1,1))]
        if n in (1,2):
            body=box((5.5,5,4),(10.5,8,13),("g",0,9),("g",0,0))
            head=box((5.5,5,2),(10.5,8,4),("g",5,0),("g",5,0))
            parts.extend([body,head])
            if n==2:
                husk=box((5,8,3),(11,9,13),("t",0,3),("g",0,12),("t",0,3))
                husk["faces"]["up"]=dict(texture="#g",uv=[0,12,10,16],rotation=90)
                parts.append(husk)
        if n in (3,4,6):
            head=box((4,6,2),(12,10,5),("h",0,0),("h",0,11))
            head["faces"]["north"]=dict(texture="#h",uv=[0,0,10,6])
            parts.extend([head,box((5,6,5),(11,8,13),("s",0,14),("s",0,0))])
            for side,x in enumerate((3,8)):
                # Short gold-tipped feelers frame the three lenses. Leave
                # daylight between the body and the bowl on the six feet.
                u=5 if not side else 10
                parts.append(box((u,9,1),(u+1,11,2),("h",2,6)))
                parts.append(box((u,11,1),(u+1,12,2),("h",13,1)))
                for z,width,length,v,v2 in [(5,4,1,0,2),(6,5,6,2,9),(12,4,1,9,11),(13,3,1,11,12)]:
                    start=8 if side else 8-width
                    rim=box((start,8,z),(start+width,10,z+length),("s",0,12),("s",0,0))
                    u=6 if side else 5-width
                    rim["faces"]["up"]=dict(texture="#s",uv=[u,v,u+width+1,v2])
                    rim["rotation"]=dict(origin=[8,8,5],axis="z",angle=(-1 if side==0 else 1)*(45 if n==4 else -22.5))
                    if n==4:rim["light_emission"]=6
                    parts.append(rim)
                for z in (5,8,11):
                    u=3 if not side else 11
                    parts.append(box((u,5,z),(u+2,7,z+1),("h",0,6)))
                    parts.append(box((u-1 if not side else u+1,5,z),(u+1 if not side else u+3,6,z+1),("h",13,2)))
            if n==6:
                for x,z in ((2,4),(10,9)):
                    parts.append(box((x,8,z),(x+4,12,z+4),("h",12,5),("h",12,0)))
                    parts.append(box((x+1,12,z+1),(x+3,13,z+3),("h",2,6)))
        model(name,maps,parts)
        states["brood="+str(n)]=kit.ref(name)
    kit.state(BASE,states)
    kit.item(BASE)
    # A portable pod always starts young. No state-bearing basin can be
    # copied through the tablet. The ripe pair is paid only once.
    kit.loot(BASE,kit.drop(BASE),*[kit.drop(POD,kit.match(BASE,brood=str(n))) for n in range(1,7)],
             kit.drop(FIG,kit.match(BASE,brood="6"),dict(type=M+"set_count",count=2)))
    kit.tags("block",[BASE],"mineable/pickaxe")

def tart():
    # Inlaid blue serving tile. A wedge cut from the near corner sits
    # forward, exposing the dark skin, amber jelly and pale baked grain.
    tile=Image.new("RGBA",(16,16),BLUE[3])
    d=ImageDraw.Draw(tile)
    for i,k in enumerate([1,5,2,4,3]):d.rectangle((i,i,15-i,15-i),outline=BLUE[k])
    for _ in range(4):
        paint(tile,6,1,"5665 .55. .44.",HONEY)
        paint(tile,2,2,"76 6.",BLUE)
        tile=tile.transpose(Image.Transpose.ROTATE_90)
    store(TART+"_tile",tile)
    skin=Image.new("RGBA",(16,16),WHEAT[2])
    paint(skin,0,0,"3454565435 5643434654 4532323346 6432222234 5322222235 4322222236 6422222234 4533333345 3644435464 2456545432",WHEAT)
    # Six radial halves, dark skin and dotted seed centers.
    paint(skin,3,1,".22. 2752 2562 .41.",HONEY)
    paint(skin,1,2,"32. 675 352",HONEY)
    paint(skin,6,2,".23 576 253",HONEY)
    paint(skin,1,5,"242 765 22.",HONEY)
    paint(skin,6,5,"242 567 .22",HONEY)
    paint(skin,3,6,".42. 2672 2572 .22.",HONEY)
    paint(skin,4,4,"76 57",HONEY)
    paint(skin,0,10,"3434545343 5343334534 2333233322",WHEAT)
    paint(skin,0,13,"4654365453 1221212212",HONEY)
    paint(skin,0,15,"5544455454",WHEAT)
    paint(skin,11,0,".342. 36752 25642 .351.",HONEY)
    paint(skin,11,5,"44554 22332",HONEY)
    paint(skin,11,8,".566. 65445 .433.",BLUE)
    store(TART+"_cut",skin)
    parts=[box((2,0,2),(14,1,14),("p",2,0),("p",2,2))]
    for x,z,w,h,dx,dz in [(0,0,10,1,0,0),(0,1,10,5,0,0),(0,6,6,4,0,0),(6,6,4,4,1,1)]:
        u,v=3+x+dx,3+z+dz
        pastry=box((u,1,v),(u+w,4,v+h),("f",0,10),("f",x,z),("f",0,0))
        if z==6:pastry["faces"]["west" if x else "east"]=dict(texture="#f",uv=[0,13,h,16])
        if z==1:pastry["faces"]["south"]=dict(texture="#f",uv=[0,13,10,16])
        if x:pastry["faces"]["north"]=dict(texture="#f",uv=[0,13,4,16])
        parts.append(pastry)
    for x,z,turn in [(6,4,0),(4,7,90),(8,6,270),(6,9,180),(10,10,180)]:
        piece=box((x,4,z),(x+3,5,z+2),("f",11,5))
        piece["faces"]["up"]=dict(texture="#f",uv=[11,0,16,4],rotation=turn)
        parts.append(piece)
    parts.append(box((7,4,7),(9,5,9),("f",11,9),("f",12,8)))
    model(TART,dict(p=TART+"_tile",f=TART+"_cut"),parts,1.17)
    kit.state(TART,{"":kit.ref(TART)})
    kit.item(TART)
    kit.loot(TART)
    save(D/f"recipe/{TART}.json",dict(type=M+"crafting_shapeless",category="misc",
         ingredients=[J+FIG,J+FIG,J+"reed_grain",J+"delta_egg"],result=dict(id=J+TART,count=1)))
    discovery(FIG,TART)


def generate():
    flight()
    sprites()
    basin()
    tart()
    names={"entity.jugcraft.mirror_beetle":"Mirror Beetle",
           "block.jugcraft."+BASE:"Mirror Beetle Basin","block.jugcraft."+TART:"Sunwheel Tart",
           "item.jugcraft."+POD:"Mirror Beetle Pod","item.jugcraft."+FIG:"Glass Fig"}
    return names|{"mars.jugcraft.beetle_"+k:v for k,v in {
        "empty":"Set this basin on a glazed watercourse. Canal growers sell beetle pods.",
        "feed":"Feed the striped grub one Helix Fig.",
        "molt":"A mirror is forming under the husk. Keep it lit for eight seconds.",
        "light":"Light the basin to level 9 or higher.",
        "bed":"Set the basin directly on a Glazed Watercourse or Canal Sluice.",
        "flood":"Flood the channel under the basin to charge the mirror.",
        "drain":"The mirrors are raised. Drain the channel with ripe reed and cactus on opposite sides.",
        "roof":"Clear the block of air above the basin and the row.",
        "reed":"Line up a ripe Singing Reed within five blocks, level with the dish. Light the plant and leave air above the row.",
        "cactus":"Grow a ripe Spiral Cactus opposite the reed, in the same line within five blocks. Keep it lit and clear overhead.",
        "away":"Watch the beetle carry pollen across the furrow. Leave both plants ripe and the channel dry.",
        "retry":"The mirror is still charged. Check the row and try again.",
        "ready":"Pick two Glass Figs by hand or offer one Reed Grain for a new beetle pod.",
        "bred":"You collected a Mirror Beetle Pod. The parent stays in the basin.",
        "picked":"Two Glass Figs. Bake with one Reed Grain and a canal chicken egg, or trade them to the grower.",
    }.items()}
