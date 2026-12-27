"""Lunaryan listening courts and the first Bellmarket dairy. OpenAI Codex (GPT-6).

All drawings use the same 16 texels per metre. The carving on each playable
stone repeats on its cap so it can be read from the ground or from above.
"""
import random
from PIL import Image, ImageDraw
from wayfarer import A, D, J, M, read, save, tag, recipe, discovery
from menu_meal_models import plate

STONE = dict(choir_ashlar="Choir Midnight Ashlar", choir_pavers="Choir Mosaic Pavers",
             lunaryan_ivory="Lunaryan Ivory Stone", choir_inlay="Choir Gold Inlay",
             choir_fresco="Lunaryan Heartbeat Fresco", bellmarket_star_glass="Bellmarket Star Glass")
KEYS = dict(choir_tide="Lunar Tide Chime", choir_star="Star Chime", choir_crescent="Crescent Chime",
            choir_cantor="Cantor’s Stone")
GIFT = "bellmarket_reliquary"
FRESH, AGED = "crescent_cream_wheel", "sunward_gold_wheel"
CURD, CREAM, GOLD = "moon_curd", "crescent_cream_wedge", "sunward_gold_wedge"
FOOD = {CURD:"Moon Curd", CREAM:"Crescent Cream Wedge", GOLD:"Sunward Gold Wedge",
        FRESH:"Crescent Cream Wheel", AGED:"Sunward Gold Wheel"}
NAMES = STONE | KEYS | {GIFT:"Bellmarket Reliquary","curd_cap":"Curd Cap Cutting"} | FOOD
TEXT = {
    "bearing":"The crystal sings toward X %1$s, Z %2$s, about %3$s blocks away. Look for a split crown. Old ground or steep slopes may leave a gap.",
    "farther":"You have heard every nearby bearing. Travel farther and listen again.",
    "listen":"The first heartbeat",
    "repeat":"Play the three chimes in the four-note order above. Use the Cantor’s Stone to listen again.",
    "try":"%s   /   Listen at the Cantor’s Stone first.",
    "step":"%1$s / 4    %2$s",
    "restore":"At a lunar bearing, set Star on the marked X and Z. Put Tide three blocks west, Crescent three east and the Cantor two south, all level.",
    "again":"The echo breaks. Start again with %s, or listen at the Cantor.",
    "space":"Make room for the reliquary, then play %s once more.",
    "heard":"The second heartbeat answers. You already have this court’s gift. Sneak and use the Cantor with both hands empty to descend.",
    "answer":"A second heartbeat answers from below. A voice whispers, “Bellmarket still listens.” Sneak and use the Cantor with both hands empty to descend. Craft the reliquary for two curd caps.",
    "gift":"Bellmarket’s seal hums softly. Craft this reliquary into two curd cap cuttings to start a lunar dairy.",
    "cap_lamp":"Away from the Moon, put Bellmarket Star Glass beside the crop.",
    "cap_dark":"Curd caps need light level 8 or more.",
    "cap_growing":"Growing. Pick the full blue caps for curd, or break them for cuttings.",
    "picked":"Press four curds in a square for a Crescent Cream wheel.",
    "aged":"Sunward Gold • Ready to serve",
    "cut":"Cut wheels stay fresh. Use to serve another wedge.",
    "aging":"The rind is ripening into Sunward Gold. Leave the wheel whole.",
    "wheel_lamp":"Age the whole wheel under lunar sky or next to Bellmarket Star Glass.",
    "hint_crystal":"Use in open air on the Moon for a court. Sneak to find Bellmarket.",
    "hint_gift":"Display it, or craft it into two curd cap cuttings.",
    "hint_crop":"Plant on lunar rock or dust. See /flightguide for growing conditions.",
    "hint_food":"Sneak and use on a surface to set down a plate.",
    "hint_wheel":"Use to serve. Sneak with an empty hand and use to check the rind.",
}
RAMPS = {
 "night":"0c1021 16182b 222238 2e304c 3c4362 556283 858eac",
 "ivory":"4b4466 786d86 a396a2 c9bbb3 e6d6bf f7ecd5 fff9df",
 "gold":"39233c 703942 aa562c d88634 f3b640 ffdf75 fff6c0",
 "ice":"092438 0b4863 137c9a 2cc1cf 78efea cdfffa ffffff",
 "iris":"38205c 61308a 8e56ca b689ef d9b5ff f9dcff ffffff",
 "milk":"754154 ab6660 d49064 f0bd79 f9da90 ffeab6 fff9db",
 "cream":"955441 b3784c d79c5e f2c580 fbe1a0 fff2c8 fffff0",
 "herb":"183339 265745 49804c 75a653 a6cd65 d8e991 fff4ab",
 "blue":"172642 1b3959 24557a 3884aa 65bfd1 b6e5e6 f6fded",
 "oak":"392039 5f3040 854331 a7633c c3834d e6a962 f6d78c"
}
P={k:["#"+v for v in colors.split()] for k,colors in RAMPS.items()}
T=A/"textures/block"
SIDES=("north","east","south","west")
GLYPHS={
 "tide":("...........","...........",".##.....##.","####...####","..#######..","....###....","...........",".##.....##.","####...####","..#######..","....###...."),
 "star":(".....#.....",".....#.....","....###....","..#.###.#..","..#######..","###########","..#######..","..#.###.#..","....###....",".....#.....",".....#....."),
 "crescent":("....###....","..####.....",".####......",".###....#..","###....###.","###.....#..","####.......",".####.....#",".######..##","..########.","....####..."),
 "cantor":(".....#.....","..#..#..#..",".##..#..##.","##..###..##","#..#####..#","#.#..#..#.#","#..#####..#","##..###..##",".##..#..##.","..#######..",".....#.....")
}
TONES=dict(tide="ice",star="gold",crescent="iris",cantor="gold")


def tile(name,mat,level=3):
    rng=random.Random(name)
    image=Image.new("RGB",(16,16),P[mat][level])
    draw=ImageDraw.Draw(image)
    for _ in range(46):
        x,y=rng.randrange(16),rng.randrange(16)
        draw.line((x,y,x+rng.choice([0,1,1,2,3]),y),rng.choice(P[mat][level-1:level+2]))
    return image,draw


def store(name,im):
    im.save(T/(name+".png"))


def bevel(d,x,y,u,v,mat,level):
    p=P[mat]
    d.line((x,v,x,y,u,y),p[level+1])
    d.line((u,y,u,v,x,v),p[level-1])


def glyph(d,k):
    p=P[TONES[k]]
    for dx,dy,layer in [(0,1,0),(0,0,1)]:
        for y,row in enumerate(GLYPHS[k]):
            for x,c in enumerate(row):
                if c=="#":
                    d.point((x+2+dx,y+2+dy),p[5-(y//4)+int((x+y)%5==0)] if layer else P["night"][0])


def stone_art():
    for name,mat,level in [("choir_ashlar","night",2),("lunaryan_ivory","ivory",4),
                           ("choir_pavers","night",3),("choir_inlay","night",2),
                           ("choir_fresco","night",2),("bellmarket_star_glass","gold",4)]:
        im,d=tile(name,mat,level)
        bevel(d,0,0,15,15,mat,level)
        if name in ("choir_ashlar","lunaryan_ivory"):
            # A second, broken bevel around weathered carved stone.
            d.line((2,12,2,2,10,2),P[mat][level-1])
            d.line((3,10,3,3,8,3),P[mat][level+1])
            d.line((13,5,13,13,6,13),P[mat][level+1])
            d.line((12,9,12,12,7,12),P[mat][level-1])
        if name=="choir_ashlar":
            d.line((0,10,15,10),P[mat][0])
            for x,y,h in [(5,0,10),(12,11,5)]:
                d.line((x,y,x,y+h-1),P[mat][0])
                d.line((x+1,y,x+1,y+h-2),P[mat][3])
        if name=="lunaryan_ivory":
            d.line((1,14,4,10,4,9,10,5,11,2,14,0),P[mat][3])
            d.line((4,11,5,9,10,6),P[mat][5])
            d.point((6,9),P["gold"][4])
        if name=="choir_pavers":
            for x in [0,8]:
                for y in [0,8]:
                    bevel(d,x,y,x+7,y+7,mat,3)
            d.polygon([(7,4),(10,7),(7,10),(4,7)],fill=P[mat][1])
            d.rectangle((7,7,8,8),P["gold"][3])
        if name=="choir_inlay":
            # The rim is a continuous rail across courses. An inset diamond
            # and a few chips distinguish it from the bright star at the crown.
            for x in (3,6,9,12):
                d.line((x,0,x,15),P["gold"][4 if x<8 else 2])
            d.polygon([(7,2),(13,7),(7,13),(2,7)],fill=P[mat][1],outline=P["gold"][4])
            d.rectangle((6,6,9,9),P["gold"][3])
            d.rectangle((7,7,8,8),P["gold"][6])
        if name=="choir_fresco":
            for i in (1,3): bevel(d,i,i,15-i,15-i,"gold",3)
            glyph(d,"cantor")
        if name=="bellmarket_star_glass":
            d.polygon([(7,0),(15,7),(7,15),(0,7)],fill=P[mat][5],outline=P[mat][3])
            d.polygon([(7,1),(9,5),(14,7),(9,9),(7,14),(5,9),(1,7),(5,5)],fill=P[mat][6])
            for x,y in [(1,1),(1,14),(14,1),(14,14)]: d.point((x,y),P[mat][6])
        store(name,im)
    for k in GLYPHS:
        im,d=tile(k,"night",2)
        bevel(d,0,0,15,15,"gold",3)
        for x in (1,14):
            for y in (1,14): d.point((x,y),P[TONES[k]][5])
        glyph(d,k)
        store("choir_face_"+k,im)
    for mat in RAMPS:
        im,d=tile(mat,mat,4 if mat not in ("night","oak") else 2)
        store("luna_"+mat,im)

def box(lo,hi,material,*,top=None,bottom=None,sides=None,full=(),glow=0,skip=()):
    x,y,z=lo
    u,v,w=hi
    faces={}
    for f,uv in dict(north=[16-u,16-v,16-x,16-y],south=[x,16-v,u,16-y],
                     west=[z,16-v,w,16-y],east=[16-w,16-v,16-z,16-y],
                     up=[x,z,u,w],down=[x,16-w,u,16-z]).items():
        if f in skip: continue
        mat=(top if f=="up" else bottom if f=="down" else (sides or {}).get(f)) or material
        faces[f]=dict(texture="#"+mat,uv=[0,0,16,16] if f in full else uv)
    e={"from":lo,"to":hi,"faces":faces}
    if glow: e["light_emission"]=glow
    return e


def model(name,parts,particle):
    mats={f["texture"][1:] for part in parts for f in part["faces"].values()}|{particle}
    def texture(k):return J+"block/"+("luna_" if k in RAMPS else "")+k
    tex={k:texture(k) for k in sorted(mats)}
    tex["particle"]=texture(particle)
    save(A/"models/block"/(name+".json"),dict(parent=M+"block/block",textures=tex,elements=parts))


def instruments():
    for k in GLYPHS:
        face="choir_face_"+k
        # Cut lettering into four faces and the cap. Let the drawing do the work.
        parts=[box([0,0,0],[16,2,16],"choir_ashlar"),
               box([1,2,1],[15,3,15],"gold"),
               box([2,3,2],[14,13,14],face,full=SIDES,glow=5,skip=("up","down")),
               box([1,13,1],[15,14,15],TONES[k],glow=9),
               box([0,14,0],[16,16,16],"night",top=face,glow=6)]
        model("choir_"+k,parts,"choir_ashlar")
    # A pocket-sized version of the split crown. A luminous milk pearl hangs
    # between hand-cut gold tines above the blue enamel drawer.
    parts=[box([2,0,2],[14,1,14],"gold"),box([3,1,3],[13,4,13],"blue"),
           box([2,4,2],[14,5,14],"ivory"),box([7,2,2],[9,4,3],"gold"),
           box([5,5,6],[11,6,10],"gold"),box([6,9,6],[10,12,10],"cream",glow=15),
           box([7,8,7],[9,9,9],"gold",glow=12),box([7,12,7],[9,13,9],"gold",glow=12)]
    for x,u,y,v in [(3,6,6,8),(2,4,8,13),(3,5,13,15),(5,6,15,16)]:
        for l,h in [(x,u),(16-u,16-x)]:
            parts.append(box([l,y,7],[h,v,9],"gold",glow=4))
    model(GIFT,parts,"blue")


def dairy_art():
    im,d=tile("china","cream",4)
    d.ellipse((2,2,13,13),outline=P["blue"][2])
    for x,z in [(5,4),(4,9),(10,11),(11,6)]:d.point((x,z),P["gold"][4])
    store("plate",im)
    im,d=tile("glaze","blue",3)
    for y,mat,i in [(0,"gold",5),(1,"blue",1),(2,"blue",3),(5,"cream",5),(6,"blue",4),
                    (7,"cream",5),(10,"gold",3),(12,"blue",1)]:
        d.line((0,y,15,y),P[mat][i])
    store("plate_side",im)
    im,d=tile("mooncap","blue",2)
    for x,z in [(2,4),(10,2),(6,6),(12,9),(3,11),(8,14)]:
        d.rectangle((x,z,x+1,z+1),P["ice"][4])
        d.point((x,z),P["cream"][6])
    store("curd_spots",im)
    im,d=tile("gills","iris",2)
    for x in range(0,16,2):d.line((x,0,x,15),P["iris"][4])
    store("curd_gills",im)
    for stage in range(4):
        mat=("cream","cream","milk","gold")[stage]
        im,d=tile("cheese"+str(stage),mat,4)
        for x,y in [(5,6),(9,3),(11,9),(5,10),(9,11),(12,6)]:
            d.point((x,y),P[mat][2])
            d.point((x,y+1),P[mat][5])
        # A crescent impressed in the uncut wheel, gold blooming outward as it ages.
        d.arc((4,3,11,11),62,258,fill=P["gold"][2+min(stage,2)],width=2)
        d.point((10,7),P["cream"][6])
        if stage==3:
            d.line((3,7,12,7),P[mat][3])
            d.line((7,3,7,12),P[mat][3])
        store("moon_top_"+str(stage),im)
        im,d=tile("rind"+str(stage),mat,3)
        for y in (4,9):d.line((0,y,15,y),P[mat][5])
        d.line((0,13,15,13),P[mat][1])
        for x in (0,4,9,14):d.point((x,11),P["cream"][5])
        store("moon_rind_"+str(stage),im)
    for mat in ("milk","cream"):
        im,d=tile(mat+"cut",mat,4)
        for x,y in [(2,12),(4,10),(7,12),(9,11),(12,13),(14,10)]:
            d.rectangle((x,y,x+1,y+1),P[mat][2])
            d.point((x,y+1),P[mat][5])
        store("moon_cut_"+mat,im)


def wheel_models(prefix,rind,top,cut):
    parts=[box([0,0,2],[16,1,14],"oak"),box([2,0,0],[14,1,2],"oak"),box([2,0,14],[14,1,16],"oak"),
           box([6,1,14],[10,1.25,15],"gold")]
    for i in range(4):
        west=i in (0,3)
        north=i<2
        inner={"east" if west else "west":cut,"south" if north else "north":cut}
        # Dividing planes carry a pale cut texture. Three strips per quadrant
        # keep the outer rind round and the missing wedges legible.
        for x0,x1,z0,z1 in [(0,6,0,3),(0,5,3,5),(0,3,5,6)]:
            x,u=(8-x1,8-x0) if west else (8+x0,8+x1)
            z,w=(8-z1,8-z0) if north else (8+z0,8+z1)
            faces={k:v for k,v in inner.items() if k in ("east","west") or z0==0}
            parts.append(box([x,1,z],[u,6,w],rind,top=top,sides=faces,skip=("down",)))
        if i==0:
            parts.extend([box([4,6,5],[8,6.5,6],"herb"),box([6,6.5,4],[7,7,6],"herb"),
                          box([5,6.5,5],[6,7.5,6],"gold")])
        model(prefix+str(i+1),parts,rind)

def farm_models():
    for age in range(4):
        parts=[]
        def mushroom(x,z,h,r,ripe):
            parts.append(box([x-1,0,z-1],[x+1,h-2,z+1],"cream"))
            parts.append(box([x-r+1,h-2,z-r+1],[x+r-1,h-1,z+r-1],"curd_gills",glow=2))
            # A stepped cap with one continuous drawing across all three strips.
            for x0,x1,z0,z1 in [(-r,r,1-r,r-1),(1-r,r-1,-r,1-r),(1-r,r-1,r-1,r)]:
                parts.append(box([x+x0,h-1,z+z0],[x+x1,h,z+z1],"blue",top="curd_spots",glow=2))
            parts.append(box([x-r+1,h,z-r+1],[x+r-1,h+1,z+r-1],"curd_spots",glow=4))
            if ripe:parts.append(box([x-1,h+1,z-1],[x+1,h+2,z+1],"cream",glow=8))
        mushroom(8 if age<2 else 6,8 if age<2 else 6,[3,6,9,11][age],2+age,age==3)
        if age>=2:mushroom(12,10,5+age-2,2+int(age==3),age==3)
        if age==3:mushroom(5,13,4,2,False)
        model("curd_cap_"+str(age),parts,"curd_spots")

    for stage in range(4):
        cut="moon_cut_"+("milk" if stage>=2 else "cream")
        rind="moon_rind_"+str(stage)
        top="moon_top_"+str(stage)
        wheel_models("moon_wheel_"+str(stage)+"_",rind,top,cut)
    parts=plate()
    for x,z,h in [(5,5,2),(8,6,3),(5,9,2),(9,10,2),(7,8,4)]:
        parts.append(box([x,1.5,z],[x+3,1.5+h,z+2],"cream"))
        parts.append(box([x+.5,1.5+h,z+.25],[x+2.5,2.5+h,z+1.75],"milk"))
    model(CURD,parts,"cream")
    for name,stage,mat in [(CREAM,0,"cream"),(GOLD,3,"milk")]:
        parts=plate()
        for i,w in enumerate([8,7,6,5,4,3,2]):
            parts.append(box([4,1.5,4+i],[4+w,5.5,5+i],"moon_cut_"+mat,
                    sides={"north":"moon_rind_"+str(stage)} if not i else None,
                    top="moon_top_"+str(stage)))
        parts.extend([box([5,5.5,6],[9,6,7],"herb"),box([6,6,5],[7,6.5,7],"herb"),
                      box([9,1.5,9],[11,2.5,11],mat),box([10,1.5,8],[11,2,9],mat)])
        model(name,parts,mat)

def loot(name,wedge=None):
    def drop(item,n=1,**state):
        e=dict(type=M+"item",name=J+item)
        if n>1:e["modifier"]=dict(type=M+"set_count",count=n)
        if state:e["condition"]=dict(type=M+"match_block",blocks=J+name,state={k:str(v) for k,v in state.items()})
        return e
    options=[drop(name)]
    if name=="curd_cap":options=[drop(name,2,growth=3),drop(name)]
    if name in (FRESH,AGED) or wedge is not None:
        wedge=wedge or (GOLD if name==AGED else CREAM)
        options=[drop(name,quarters=4)]+[drop(wedge,n,quarters=n) for n in range(1,4)]
    e=options[0] if len(options)==1 else dict(type=M+"alternatives",children=options)
    save(D/"loot_table/blocks"/(name+".json"),dict(type=M+"block",pools=[dict(rolls=1,entries=[e],
                                                    condition=dict(type=M+"survives_explosion"))]))


def resources():
    path=A/"lang/en_us.json"
    strings=read(path)
    strings.update({"block.jugcraft."+k:v for k,v in NAMES.items()})
    strings.update({"choir.jugcraft."+k:v for k,v in TEXT.items()})
    save(path,dict(sorted(strings.items())))
    for name in STONE:
        save(A/"models/block"/(name+".json"),dict(parent=M+"block/cube_all",textures=dict(all=J+"block/"+name)))
    for name in NAMES:
        def ref(n):return dict(model=J+"block/"+n)
        variants={"":ref(name)}
        item=name
        if name=="curd_cap":
            variants={"growth="+str(i):ref(name+"_"+str(i)) for i in range(4)}
            item=name+"_2"
        if name in (FRESH,AGED):
            variants={}
            for rind in range(3):
                stage=3 if name==AGED else rind
                for n in range(1,5):
                    variants[f"quarters={n},rind={rind}"]=ref(f"moon_wheel_{stage}_{n}")
            item="moon_wheel_3_4" if name==AGED else "moon_wheel_0_4"
        save(A/"blockstates"/(name+".json"),dict(variants=variants))
        save(A/"items"/(name+".json"),dict(model=dict(type=M+"model",**ref(item))))
        loot(name)
    tag("minecraft/tags/block/mineable/pickaxe",[*STONE,*KEYS,GIFT])
    tag("minecraft/tags/block/blocks_motion_no_leaves",[*STONE,*KEYS,GIFT,*FOOD])
    recipe("choir_ashlar",["BB","BB"],dict(B="lunar_basalt"),4)
    recipe("choir_pavers",["AA","AA"],dict(A="choir_ashlar"),4)
    recipe("lunaryan_ivory",["DD","DD"],dict(D="lunar_regolith"),4)
    recipe("choir_inlay",[" A ","AGA"," A "],dict(A="choir_ashlar",G="#minecraft:gold_nugget"),4)
    recipe("choir_fresco",[" I ","ISI"," I "],dict(I="choir_inlay",S="lunar_selenite"),4)
    recipe("bellmarket_star_glass",["GGG","GSG","GGG"],dict(G="#minecraft:glass",S="lunar_selenite"),8)
    for key,dye in zip(KEYS,["cyan","yellow","purple","white"]):
        recipe(key,[" D "," F "," A "],dict(D="#minecraft:"+dye+"_dye",F="choir_fresco",A="choir_ashlar"))
    save(D/"recipe/curd_cap.json",dict(type=M+"crafting_shapeless",category="misc",
            ingredients=[J+GIFT],result=dict(id=J+"curd_cap",count=2)))
    recipe(FRESH,["CC","CC"],dict(C=CURD))
    discovery("lunar_basalt","choir_ashlar","choir_pavers","choir_inlay")
    discovery("lunar_regolith","lunaryan_ivory")
    discovery("lunar_selenite","choir_fresco","bellmarket_star_glass",*KEYS)
    discovery(GIFT,"curd_cap")
    discovery(CURD,FRESH)


if __name__=="__main__":
    stone_art()
    instruments()
    dairy_art()
    farm_models()
    resources()
