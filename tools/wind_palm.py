"""Wind dates. Paint the palm scars, folded fronds and clusters on a
one-texel grid. Only the trunk joints and fans need depth. OpenAI Codex (GPT-6).
"""
from PIL import Image,ImageDraw
from random import Random
from canal_art import box,paint,icon
from martian_art import colors,store,CREAM,BROWN,GOLD,CLAY
from wayfarer import A,save
import lunar_groves as kit
from model_writer import separate_coplanar

LEAF=colors("152840 17404a 15615c 21816b 43a578 83c960 b8dd66 fff19a")
BARK=colors("392037 592a36 753e38 945132 a96736 c97e38 e7ad57 f7d07c")
BERRY=colors("501632 8f1930 b8282f dd4233 f36c21 ff9f23 ffdb52 fff8a6")


def maps():
    im=Image.new("RGBA",(16,16),BARK[2])
    r=Random(764)
    for x in range(16):
        for y in range(16):
            i=(y+min(x%6,5-x%6))%5
            k=[1,5,4,3,2][i]+r.choice((0,0,0,1,-1))
            if x%6==0:k-=1
            im.putpixel((x,y),BARK[max(0,k)])
    store("date_bark",im)
    im=Image.new("RGBA",(16,16))
    # The midrib is pale where the blade folds toward the light.
    paint(im,0,0,"""
      ..43.. ..54.. .6532. .5632. 356432 435432 346432 435432
      .36321 435432 346321 235321 .4532. .2431. ..32.. ..2...
    """,LEAF)
    paint(im,7,0,"""
      ..65.. .7764. .5673. 467643 356632 467642 346531 .56532
      356431 245431 .4532. .3432. .2321. ..32.. ..21.. ......
    """,LEAF)
    store("date_fans",im)
    im=Image.new("RGBA",(16,16))
    paint(im,0,0,"3473 5321 7674 5432 3210 6753 5432 4210 6532 4321 3210",BERRY)
    paint(im,5,0,"4444 3433 2332 1221",LEAF)
    store("date_bunch",im)


def fan(axis,sign,high,small=False):
    # The blade tapers in the alpha mask. Reverse the grain at the far
    # edge so the tips point away from the heart on all four sides.
    reach=6 if small else 12
    width=4 if small else 6
    y=3 if small else 6 if high else 4
    start=8 if sign==1 else 8-reach
    across=8-width//2
    lo,hi=((across,y,start),(across+width,y+1,start+reach)) if axis=="x" else (
        (start,y,across),(start+reach,y+1,across+width))
    b=box(lo,hi,("bark",0,0))
    u=7 if high else 0
    for face in ("up","down"):
        rot=(0 if sign==1 else 180) if axis=="x" else (270 if sign==1 else 90)
        if face=="down" and axis=="x":rot=(rot+180)%360
        b["faces"][face]=dict(texture="#fans",uv=[u,0,u+6,16],rotation=rot)
    for f in ("north","east","south","west"):
        b["faces"][f]=dict(texture="#bunch",uv=[5,2,9,3])
    tilt=(-45 if high else 22.5)*sign*(1 if axis=="x" else -1)
    b["rotation"]=dict(origin=[8,y,8],axis=axis,angle=tilt)
    return b


def generate():
    maps()
    bark=("bark",0,0)
    parts=[[box((5,0,5),(11,4,11),bark)],
           [box((4,0,4),(12,5,12),bark),box((5,5,5),(11,16,11),bark)],
           [box((5,0,5),(11,16,11),bark)],
           [box((5,0,5),(11,8,11),bark)]]
    for axis in ("x","z"):
        for sign in (-1,1):
            parts[0].append(fan(axis,sign,True,True))
            for high in (False,True):parts[3].append(fan(axis,sign,high))
    parts.append(list(parts[3]))
    for x,z,h in [(2,6,10),(11,5,12),(6,2,11),(7,11,9)]:
        parts[4].append(box((x,4-h,z),(x+3,4,z+3),("bunch",0,0)))
    variants={}
    for i,pieces in enumerate(parts):
        name="wind_date_"+str(i)
        import json
        pieces=json.loads(json.dumps(pieces))
        separate_coplanar(pieces)
        save(A/f"models/block/{name}.json",dict(parent="minecraft:block/block",textures=dict(
             particle="jugcraft:block/date_bark",bark="jugcraft:block/date_bark",
             fans="jugcraft:block/date_fans",bunch="jugcraft:block/date_bunch"),elements=pieces))
        variants["part="+str(i)]=kit.ref(name)
    kit.state("wind_date",variants)
    kit.loot("wind_date",*[kit.drop("wind_date",dict(type="minecraft:match_block",blocks="jugcraft:wind_date",
                                                   state=dict(part=str(i)))) for i in (0,1)])
    kit.item("wind_date",flat=True)
    kit.tags("block",["wind_date"],"mineable/axe")
    icon("wind_date",[
      "................","..........kkk...",".....kkk.kggk...","....klllkbgk....",
      ".....kllbgk.....","...kkkkkbkkkk...","..khhggkkhggrk..","..khggrkkhgrsk..",
      "..kggrskkgrrsk..","...krskhgkssk...","....kkhhgrkk....",".....khgrsk.....",
      ".....kgrrsk.....","......krsk......",".......kk.......","................"],
      dict(k=BROWN[0],b=BARK[3],l=LEAF[5],h=BERRY[6],g=BERRY[5],r=BERRY[3],s=BERRY[1]))
    return {
        "mars.jugcraft.palm_space":"Leave two clear blocks above the shoot on ochre or saltstone.",
        "mars.jugcraft.palm_edge":"Run a glazed watercourse beside the roots, level with the soil.",
        "mars.jugcraft.palm_flood":"Flood the channel and touch the palm to set fruit.",
        "mars.jugcraft.palm_drain":"Drain the channel, then pick the dates from any part of the palm.",
        "mars.jugcraft.palm_light":"Bring more light to the roots.",
        "mars.jugcraft.palm_picked":"Three Wind Dates. Eat them or plant one on ochre or saltstone."
    }
