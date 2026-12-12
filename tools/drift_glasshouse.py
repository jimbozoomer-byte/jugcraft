"""Mineral mushroom trays and a digging burrowbee. Original Minecraft art by OpenAI Codex (GPT-6)."""
import math
from random import Random
from PIL import Image, ImageDraw
from bellwater_art import model, part
from canal_art import icon
from drift_animals import swatches
from drift_art import ROCK, ICE, GLOW, SHELL
from lunar_residents import Atlas, P
from martian_art import colors, store
from wayfarer import A, D, J, M, save, read, recipe, discovery
from lunaryan import loot

MICA=colors("30273a 46364f 604964 805b79 9f7794 b59baa cdb7bd f4dbd4")
AMBER=colors("2d2530 433039 664545 945a43 bb834e dda663 edc882 fbe3ad")
WING=colors("293d46 38505b 466773 69878c 94a6a2 adc1b7 c4d1bf e4e7c5")


def materials():
    stone=Image.new("RGB",(16,16))
    pore=ImageDraw.Draw(stone)
    rng=Random(86)
    for y in range(16):
        for x in range(16):
            seam=(x//3+y//2)%7
            pore.point((x,y),ROCK[2+(seam>3)+(seam==2)])
    for x,y in [(2,3),(6,13),(12,8),(3,9),(11,2),(14,12)]:
        pore.line((x-1,y+1,x+2,y-1),fill=ICE[4]);pore.point((x+1,y-1),fill=ICE[6])
    for _ in range(20):
        x,y=rng.randrange(16),rng.randrange(16)
        pore.line((x,y,x+1,y),fill=ROCK[1])
    store("mica_substrate",stone)
    skin=Image.new("RGB",(16,16))
    gills=Image.new("RGB",(16,16))
    stem=Image.new("RGB",(16,16))
    for y in range(16):
        for x in range(16):
            dist=math.hypot((x-6)*.82,y-14)
            sector=math.atan2(x-6,15-y)
            k=int(dist+.7*math.sin(sector*7))%5
            n=int((sector+2)*18)
            skin.putpixel((x,y),MICA[[3,4,4,6,5][k]-(n%6==0)])
            gills.putpixel((x,y),MICA[1+(n%4==0)*3+(n%4==1)])
            stem.putpixel((x,y),MICA[3+(x+y//5)%4-(y//4==3)])
    store("mica_fan_cap",skin);store("mica_fan_gills",gills);store("mica_fan_stem",stem)


def beds():
    for stage in range(4):
        pieces=[part([1,0,1],[15,2.8,15],"mica_substrate",1,1)]
        for x,z,w in [(2,3,4),(10,10,3),(7,1,3)]:
            pieces.append(part([x,2.8,z],[x+w,3.6,z+2],"mica_substrate",x,z))
        def cluster(x,z,height,wide,angle):
            neck=1.5 if wide<4 else 2
            pieces.append(part([x-neck/2,2.8,z-neck/2],[x+neck/2,height,z+neck/2],"mica_fan_stem",5,5))
            # Four chords form one painted shelf. Continuous cap UVs carry the mineral rings across the edges.
            depth=wide*.76
            for band,(width,lift) in enumerate(((.52,-.5),(.91,0),(1,.4),(.72,.75))):
                w=wide*width;near=z-depth*.72+band*depth/4
                v=2+band*2
                slab=part([x-w/2,height+lift,near],[x+w/2,height+lift+1,near+depth/4+.04],
                          "mica_fan_gills",3,v,("mica_fan_cap",6-w/2,v))
                slab["faces"]["down"]["texture"]="#mica_fan_gills"
                if angle:slab["rotation"]={"origin":[x,height,z],"axis":"y","angle":angle}
                pieces.append(slab)
        if stage:
            cluster(5.5,8,3.5+stage*1.65,2+stage*1.75,-22.5)
            cluster(10.5,10,3.2+stage,2+stage*.95,22.5)
        if stage>=2:cluster(8.5,4.7,4+stage*.6,1+stage*1.1,0)
        model("mica_fan_bed_"+str(stage),pieces,"mica_substrate")
    save(A/"blockstates/mica_fan_bed.json",dict(variants={"crop="+str(i):dict(model=J+"block/mica_fan_bed_"+str(i)) for i in range(4)}))
    save(A/"items/mica_fan_bed.json",dict(model=dict(type=M+"model",model=J+"block/mica_fan_bed_0")))
    loot("mica_fan_bed")


def griddle():
    # A shallow hot shell, four grilled fan halves and a row of chopped tether root.
    pan=[part([3,1,3],[13,2.5,13],"drift_mica_pan",3,3),
         part([1.5,1.5,5],[14.5,3,11],"drift_mica_pan",1,5),
         part([5,1.7,1.5],[11,3,14.5],"drift_mica_pan",5,1)]
    surface=Image.new("RGB",(16,16),ROCK[2])
    d=ImageDraw.Draw(surface)
    for radius in range(7,0,-1):
        d.ellipse((8-radius,8-radius,8+radius,8+radius),outline=ROCK[4 if radius%3==1 else 3])
    d.arc((1,1,14,14),195,315,fill=SHELL[5]);store("drift_mica_pan",surface)
    cooked=Image.new("RGB",(16,16))
    for y in range(16):
        for x in range(16):
            rib=(int(math.atan2(x-5,16-y)*15)+x//5)%4
            cooked.putpixel((x,y),AMBER[1 if (x+y)%9==0 else 3+rib])
    store("griddled_mica",cooked)
    for x,z,angle in [(5,5,-22.5),(10,6,22.5),(6,10,22.5),(11,10,-22.5)]:
        for j,width in enumerate([2.8,4.2,3.4]):
            f=part([x-width/2,2.8,z+j-1],[x+width/2,3.7+j*.12,z+j],
                   "griddled_mica",4,j*2)
            f["rotation"]=dict(origin=[x,3,z],axis="y",angle=angle)
            pan.append(f)
    for x,z in [(7,6),(8,8),(5,9),(10,10),(8,4)]:
        pan.append(part([x,3.55,z],[x+1.5,4.25,z+1],"drift_tuber_flesh",3,4))
    model("mica_fan_griddle",pan,"griddled_mica")
    save(A/"blockstates/mica_fan_griddle.json",dict(variants={"":dict(model=J+"block/mica_fan_griddle")}))
    save(A/"items/mica_fan_griddle.json",dict(model=dict(type=M+"model",model=J+"block/mica_fan_griddle")))
    loot("mica_fan_griddle")
    save(D/"recipe/mica_fan_griddle.json",dict(type=M+"crafting_shapeless",category="misc",
         ingredients=[J+"mica_fan",J+"mica_fan",J+"tether_root",J+"grazer_molt"],result=dict(id=J+"mica_fan_griddle")))
    discovery("mica_fan","mica_fan_griddle")


def worker():
    swatches()
    for key,tones in [("bee_fur",AMBER),("bee_wing",WING),("bee_spores",MICA)]:
        P[key]=["#%02x%02x%02x"%col for col in tones[:7]]
    a=Atlas(128)
    def stripes(d,f,w,h):
        for y in range(h):
            for x in range(w):
                long=x if f in ("left","right") else y if f in ("top","bottom") else 5
                k=(long+int((x+y)%7==0))%5
                d.point((x,y),AMBER[[2,2,4,6,5][k]-(f=="bottom")])
    def veins(d,f,w,h):
        if f not in ("top","bottom"):return
        d.line((0,0,w-1,h-1),fill=WING[6])
        for z in (2,5):d.line((w//2,z,w-1,max(0,z-2)),fill=WING[2])
    def face(d,f,w,h):
        if f=="front":
            for x in [0,w-2]:
                d.rectangle((x,1,x+1,h-2),fill=ROCK[0]);d.point((x,1),ICE[6])
            d.line((2,h-1,w-3,h-1),fill=AMBER[6])
    a.bone("thorax").part((-2.5,18,-2),(5,4,5),"bee_fur")
    a.bone("head",pos=(0,20,-2)).part((-3,-2.5,-3),(6,4,4),"bee_fur",face)
    for side in (-1,1):
        a.bone("feeler"+str(side),"head",(side*1.7,-2,-2),(25,side*15,side*20))
        a.part((-.5,-2,-.5),(1,3,1),"drift_molt",level=4)
    a.bone("abdomen",pos=(0,19,2),rot=(-8,0,0)).part((-3,-1,0),(6,4,6),"bee_fur",stripes)
    a.part((-2,0,5),(4,3,2),"bee_fur",stripes)
    a.bone("dust","abdomen").part((-3.4,1.5,1),(2,2,3),"bee_spores",level=5)
    a.part((1.4,1.5,1),(2,2,3),"bee_spores",level=5)
    for i,side in enumerate((-1,1)):
        a.bone(("left_wing","right_wing")[i],pos=(side*1.7,17.8,-1),rot=(-6,side*18,side*12))
        a.part((-2,0,0),(4,1,6),"bee_wing",veins)
        a.part((-1,0,5),(2,1,2),"bee_wing",veins)
        for j in range(3):
            a.bone("leg"+str(j*2+i),pos=(side*2,21,j*2-2),rot=(0,side*(j-1)*14,-side*24))
            a.part((-.5,0,-.5),(1,3,1),"bee_fur",level=2)
            a.part((-1,2,-2 if j==0 else -1),(2,1,3 if j==0 else 2),"drift_molt",level=4)
    a.finish("burrowbee")


def generate():
    materials();beds();worker();griddle()
    pal={str(i):p for i,p in enumerate(MICA)}|dict(zip("abcdefgh",AMBER))
    icon("mica_fan",["................",".......1223.....","....23455453....","..24555565553...",
        ".2453434545652..","145655545345651.",".12445665544542.","..123434555432..",
        "...1234565431...","....212334211...","......bcd.......","......bde.......",
        ".....bcdd.......","....bcdeb.......","....bbba........","................"],pal)
    icon("burrowbee_spawn_egg",["................",".......cdb......",".....cdffdb.....","....cefggedb....",
        "...bcddedfeda...","...bcb1bededb...","..bcd24edb4eba..","..bce35fcb5eca..",
        "..bcdefgcb4edb..","..bcdddedcbedb..","...bcdccddbda...","...abdedcccba...",
        "....abddcdda....",".....abccba.....","......abba......","................"],pal)
    for key in ("mica_fan","burrowbee_spawn_egg"):
        save(A/f"models/item/{key}.json",dict(parent=M+"item/generated",textures=dict(layer0=J+"item/"+key)))
        save(A/f"items/{key}.json",dict(model=dict(type=M+"model",model=J+"item/"+key)))
    recipe("mica_fan_bed",["SBS"],dict(S="drift_breccia",B="ice_seamed_breccia"),2)
    discovery("ice_seamed_breccia","mica_fan_bed")
    lang=read(A/"lang/en_us.json")
    lang.update({"block.jugcraft.mica_fan_griddle":"Mica Fan Griddle","block.jugcraft.mica_fan_bed":"Mica Fan Bed","item.jugcraft.mica_fan":"Mica Fan",
        "item.jugcraft.burrowbee_spawn_egg":"Burrowbee Brood Cell","entity.jugcraft.burrowbee":"Burrowbee",
        "drift.jugcraft.fan_dry":"Set the bed on brine ice or ice-seamed breccia to feed the fungus.",
        "drift.jugcraft.fan_buds":"The ridged fans are still growing.",
        "drift.jugcraft.fan_empty":"Plant a Mica Fan or let a burrowbee carry spores here from a mature bed."})
    save(A/"lang/en_us.json",dict(sorted(lang.items())))


if __name__=="__main__":
    generate()
