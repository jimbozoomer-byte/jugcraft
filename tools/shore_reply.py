"""An inlaid sounding table and the five tides of its relief. OpenAI Codex (GPT-6)."""
from PIL import Image, ImageDraw
from canal_art import box, paint, icon
from martian_art import BLUE, GOLD, CREAM, BROWN, CLAY, INK, RUBY, store, colors
from wayfarer import A, save, recipe, discovery
import lunar_groves as kit

LIGHT=colors("1c3452 24557a 28729f 329ab7 41c3d6 78ece0 adfff2 effff3")
MOON=colors("252138 423356 534c77 746f99 9999ba b8b9d7 d4def0 f6faff")
# Soundings, north at top. A channel curves in from the west, forks around
# a high island and meets the sea on the far side of the survey cross.
DEPTH=[
    "77766665554443",
    "77666554444332",
    "76555443333321",
    "76543332111210",
    "65432111000100",
    "54321000321000",
    "43210034432100",
    "21000245642110",
    "00011234431001",
    "22210012110012",
    "34431000001223",
    "45544321122334",
    "56665443334445",
    "67766554455556",
]


def cabinet():
    im=Image.new("RGBA",(16,16),BROWN[1])
    # Top lip, gold sound holes, two silver moons on a field of lapis.
    paint(im,0,0,"6555655565556555 4233323434333234 2111111212111112",GOLD)
    paint(im,0,3,"4566543334566543 3323322123323322 2112111012112111",CLAY)
    paint(im,0,6,"5566666655 4232332324 5323443235 5323443235 4232332324 3222222223",BLUE)
    paint(im,1,7,".6....7. 67.44.67 54.33.55 .4....4.",MOON)
    paint(im,4,7,"55 76 65 32",GOLD)
    paint(im,10,6,"543234 653356 532235 432234 432234 321123",GOLD)
    paint(im,0,12,"4566554345665543 2332322223323222 4554544345545443 2111111121111111",GOLD)
    store("sounding_case",im)
    top=Image.new("RGBA",(16,16),INK[1])
    draw=ImageDraw.Draw(top)
    for i,p in enumerate([GOLD[4],BROWN[2],BLUE[6],INK[2],INK[1]]):
        draw.rectangle((i,i,15-i,15-i),outline=p)
    for x in (1,14):
        for y in (1,14):top.putpixel((x,y),CREAM[7])
    store("sounding_rim",top)


def relief(stage):
    img=Image.new("RGBA",(16,16),LIGHT[2])
    height=stage-1
    for y,row in enumerate(DEPTH):
        for x,c in enumerate(row):
            n=int(c)
            if n<=height:
                near=any(0<=x+i<14 and 0<=y+j<14 and int(DEPTH[y+j][x+i])>height
                         for i,j in [(0,1),(1,0),(0,-1),(-1,0)])
                color=LIGHT[6 if near else 1+n+int((x+3*y)%6==1)]
            else:
                color=CLAY[n] if stage==0 else MOON[min(7,n+1)]
            img.putpixel((x,y),color)
    if stage==4:
        paint(img,9,2,"..6.. ..4.. 64746 ..4.. ..6..",GOLD)
    store("soundings_"+str(stage),img)


def projector():
    cabinet()
    key="shore_projector"
    keys=[]
    for stage in range(5):
        relief(stage)
        name=key+("_"+str(stage) if stage else "")
        keys.append(name)
        textures={s:"jugcraft:block/"+t for s,t in dict(case="sounding_case",rim="sounding_rim",
                    map="soundings_"+str(stage),particle="sounding_case").items()}
        rim=("rim",0,0)
        parts=[box((1,0,1),(15,3,15),("case",0,3),rim),
               box((3,3,3),(13,9,13),("case",0,6),rim),
               box((0,9,0),(16,12,16),("case",0,0),rim)]
        for x in (2,12):
            for z in (2,12):
                parts.append(box((x,3,z),(x+2,9,z+2),("case",10,6),rim))
        h=12+min(3,stage)
        # A lifted chart and two stepped topographic shelves. Keep the map UV
        # continuous along the ridges, including the little island offshore.
        surface=[box((1,h,1),(15,h+1,15),("rim",1,2),("map",0,0))]
        for x,z,w,d in [(1,1,5,2),(1,3,2,2),(7,8,2,1),(1,13,7,2),(12,13,3,2)]:
            surface.append(box((x,h+1,z),(x+w,h+2,z+d),("map",x-1,z-1),("map",x-1,z-1)))
        if stage==4:
            surface.append(box((11,h+2,5),(12,h+3,6),("case",4,8)))
        for part in surface:
            if stage:part.update(light_emission=12,shade=False)
        import json
        from model_writer import separate_coplanar
        drawing=json.loads(json.dumps(parts+surface))
        separate_coplanar(drawing)
        save(A/f"models/block/{name}.json",dict(parent="minecraft:block/block",textures=textures,
             display=dict(gui=dict(rotation=[37,225,0],translation=[0,0,0],scale=[.65]*3)),elements=drawing))
    kit.state(key,{"beat="+str(i):kit.ref(keys[min(4,(i+2)//3)]) for i in range(17)})
    kit.item(key,keys[-1])
    kit.loot(key)
    kit.tags("block",[key],"mineable/pickaxe")
    recipe(key,[" S ","WTW","AAA"],dict(S="lunar_selenite",W="canal_wave_tile",T="tide_lamp",A="saltstone_ashlar"))
    discovery("memory_of_the_sea",key)


def generate():
    projector()
    icon("station_zero_chart",[
        "..........221...", "......2236672...", "..2236677b562...",
        ".276755bba462...", ".265bbba33462...", ".265ba33e4462...",
        ".265a33efe362...", ".2653343e3352...", ".2653a333a352...",
        ".265aa33aa352...", ".265a33aaa352...", ".265333a65562...",
        ".265556632232...", ".26763221.......", "..221...........", "................"],
        {str(i):v for i,v in enumerate(CREAM)}|dict(a=BLUE[4],b=LIGHT[5],e=RUBY[6],f=GOLD[7]))
    kit.item("station_zero_chart",flat=True,standalone=True)
    return {
        "block.jugcraft.shore_projector":"Lost Shore Projector",
        "item.jugcraft.station_zero_chart":"Station Zero Survey",
        **{"mars.jugcraft."+k:v for k,v in {
            "moon_reply":"The last bar waits for an answer. Use Memory of the Sea on this archive's Cantor or on a lunar music box.",
            "sea_reply":"A second melody fits the gaps. Use a lunar music box here, or bring Memory of the Sea to a lunar archive.",
            "recut":"The crystal holds another copy of Memory of the Sea.",
            "original":"Cut a fresh recording with selenite at the original instrument under an opened pyramid.",
            "translation_0":"The market ledger calls it a ferry toll. Each bell marked another boat crossing what is now dry land.",
            "translation_1":"The choir left rests for a second singer. The answering notes give the depth of the vanished sea.",
            "translation_2":"The warning ends with a call sign. Zero kept reporting arrivals long after the harbor dried up.",
            "paired":"You remember both melodies. Use a Lost Shore Projector to see where the boats went.",
            "need_songs":"Play Memory of the Sea and any lunar music box on the table, in either order. You keep both.",
            "need_sea":"The table remembers your lunar song. Bring Memory of the Sea from an opened Martian pyramid.",
            "need_moon":"The table remembers your sea song. Record a lunar archive's Cantor with selenite.",
            "projected":"The gold star marks a harbor above the old tide line. Read the Station Zero Survey on Mars. Use paper here for another chart.",
            "zero_bearing":"Station Zero wind mast near X %s, Z %s. Travel %s %s and %s %s. Use the mast to stir the dust. Sneak and read to plot another site.",
        }.items()}
    }
