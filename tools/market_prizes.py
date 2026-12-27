"""Working souvenirs, robe weaving and the collector's shelf at the Cut."""
import json
from PIL import Image,ImageDraw
import lunar_groves as kit
from canal_art import paint,box,icon
from martian_art import store,GOLD,CREAM,BROWN
from red_archive import INK,RED,SALT
from zero_studio import stipple,border
from wayfarer import A,save
from model_writer import separate_coplanar,fit_uvs

g=("gold",0,0)
b=("blue",0,0)
r=("red",0,0)
p=("pearl",0,0)
w=("wood",0,0)
light=("blue",0,12)
maps=dict(gold="market_brass",blue="market_cobalt",red="sounding_lacquer",pearl="market_ivory",wood="market_walnut")


def textures():
    for i,(name,pal) in enumerate([("brass",GOLD),("cobalt",INK),("ivory",SALT),("walnut",BROWN)]):
        im=stipple(pal,[4,2,5,3][i],780+i)
        if i==3:
            for y in (0,4,8,12):paint(im,0,y,"5544455554544555 3344433334333433 2333223232333332 1112112111121121",pal)
        elif i==1:
            paint(im,0,0,"4454444454444454 3323322333223332 2121122122122121 1221222122212221",pal)
            for x in (0,4,8,12):paint(im,x,4,"2452 4774 2552 1221",pal)
            paint(im,0,12,"6765676567656765 5654565456545654 3443344334433443 1121112111211121",pal)
        elif i==0:
            paint(im,0,0,"6766556776556676 5453434554345445 3323233433233233 2212221222212122",pal)
            for x in (0,4,8,12):paint(im,x,4,"6654 5232 4543 3322 4343 5433 4322 2111",pal)
        else:
            paint(im,0,0,"7676666766667676 6555554555655555 5445545544455454 3334433344333443",pal)
        store("market_"+name,im)
    for name,pal in [("horizon_day",GOLD),("horizon_night",INK)]:
        im=stipple(pal,3,642)
        border(im,pal,4)
        for x in range(16):
            k=abs(x%8-4)
            paint(im,x,1,"6 5 3",pal)
            paint(im,x,3+k,"6 5 2",pal)
        # A rising sun and a waning crescent set into the sloping courses.
        # Each course samples its own band of weathered mosaic.
        for y in (3,7,11,15):
            paint(im,0,y,"2133221322233221",pal)
        for x in (1,11):
            paint(im,x,4,".6. 656 .4.",pal)
        paint(im,4,0,".4.66.4. 4.6776.4 .677776. 67777776" if name.endswith("day")
              else "..76.... .76....6 676...56 .677776.",SALT if name.endswith("day") else INK)
        paint(im,3,8,"2345665432 3454334543 4553223554",pal)
        store(name,im)


def models(key,frames,tag="pickaxe"):
    variants={}
    paths={k:"jugcraft:block/"+v for k,v in maps.items()}
    for i,parts in enumerate(frames):
        name=key+"_"+str(i)
        parts=json.loads(json.dumps(parts))
        fit_uvs(parts)
        separate_coplanar(parts)
        save(A/f"models/block/{name}.json",dict(parent="minecraft:block/block",
             textures=dict(paths,particle=paths["gold"]),elements=parts))
        variants["motion="+str(i)]=kit.ref(name)
    for i in range(len(frames),7):variants["motion="+str(i)]=kit.ref(key+"_"+str(i%len(frames)))
    kit.state(key,variants)
    kit.item(key,model=key+"_0")
    kit.loot(key)
    kit.tags("block",[key],"mineable/"+tag)


def mechanism(i):
    h=[0,1,2,1,0,1,1][i]
    parts=[box((2,0,2),(14,2,14),b,p),box((3,2,3),(9,3,13),g),
           box((4,3,5),(8,10,11),("gold",0,4),g),
           box((3,9,4),(9,11,12),b,g),box((8,6,7),(13,8,9),g),
           box((11,5,7),(13,6,9),b),box((5,11,7),(7,14,9),g),
           box((9,2,5),(14,3,11),p,light)]
    arm=box((5,13,7),(15,14,9),w,g)
    arm["rotation"]=dict(origin=[6,13,8],axis="z",angle=[0,-22.5,-45,-22.5,0,-22.5,-22.5][i])
    parts.append(arm)
    # A painted enamel flywheel with a raised brass hub on the pump.
    wheel=box((3,5,4.5),(9,11,5),g)
    wheel["faces"]["north"]=dict(texture="#blue",uv=[1,3,7,9])
    parts.extend([wheel,box((5,7,4),(7,9,4.5),g)])
    if h:parts.append(box((11.5,3,7.5),(12.5,5,8.5),light))
    return parts


def saucer(i,real):
    # One has a walnut cam and a lifting rod. The other leaves the
    # plinth entirely, flashing a ring of running turquoise windows.
    y=4+[0,1,3,5,4,2,1][i]
    trim=p if real else w
    parts=[box((2,0,2),(14,2,14),b if real else w,g),
           box((4,2,4),(12,3,12),g,light if real else r)]
    if not real:parts.append(box((7,3,7),(9,y+1,9),("gold",0,4)))
    else:parts.append(box((6,y-1,6),(10,y,10),light))
    parts.extend([box((4,y,4),(12,y+1,12),g),
                  box((2,y+1,3),(14,y+3,13),("blue",i%4,4) if real else r,trim),
                  box((3,y+1,2),(13,y+3,3),g,trim),box((3,y+1,13),(13,y+3,14),g,trim),
                  box((4,y+3,4),(12,y+4,12),trim,g),
                  box((5,y+4,5),(11,y+6,11),b if real else r),
                  box((6,y+6,6),(10,y+7,10),light if real else g)])
    for z in (1.8,13.2):
        parts.append(box((6,y+2,z),(10,y+3,z+1),("blue",i%4,4) if real else r))
    for x in (1,14):parts.append(box((x,y+1,4),(x+1,y+3,12),g,trim))
    for x in (4,7,10):
        for z in (1.95,13.05):parts.append(box((x,y+1,z),(x+2,y+2,z+1),light if real else b))
    return parts


def robes():
    # Vanilla equipment UV islands. The stepped lapels meet across the
    # chest. Leave the neck, hands, calves and the back tank visible.
    for layer in ("humanoid","humanoid_leggings"):
        im=Image.new("RGBA",(64,32))
        d=ImageDraw.Draw(im)
        def weave(x,y,w,h,sleeve=False):
            for j in range(h):
                for i in range(w):
                    tone=2+((i//2+j//3)%3==0)-(i==w-1)
                    col=INK[tone]
                    if j==0:col=INK[4]
                    if j in (h-1,h-2):col=GOLD[4+j%2]
                    if j==h-3-abs((i+1)%4-2):col=INK[5]
                    if sleeve and j<3:col=RED[5-j]
                    d.point((x+i,y+j),col)
        if layer=="humanoid":
            weave(20,16,8,4)
            weave(16,20,16,12)
            weave(32,20,8,4)
            weave(44,16,4,4,True)
            weave(40,20,16,9,True)
            paint(im,20,20,"44....44 345..543 23455432 .234432. ..2332.. ...22...",RED)
            paint(im,20,20,"..4..4.. ...44... ...55... ...66... ...44... ...33...",GOLD)
            paint(im,16,27,"2323232222232323 1111221111221111",BROWN)
            paint(im,22,27,"6554 5224 4333",GOLD)
            for x in (32,38):weave(x,24,2,7)
        else:
            weave(16,20,24,1)
            weave(4,16,4,4)
            weave(0,20,16,8)
            for x in (0,8):
                paint(im,x,20,"43 44 33 44 34 55",RED)
                paint(im,x+2,20,"5 4 5 4 4 6",GOLD)
        path=A/f"textures/entity/equipment/{layer}/surveyor.png"
        path.parent.mkdir(parents=True,exist_ok=True)
        im.save(path)
    for key,layers in [("surveyor",["surveyor"]),("eva_surveyor",["eva","surveyor"])]:
        save(A/f"equipment/{key}.json",dict(layers={kind:[dict(texture="jugcraft:"+v) for v in layers]
             for kind in ("humanoid","humanoid_leggings")}))
    palette=dict(k=INK[0],b=INK[2],t=INK[4],a=INK[6],r=RED[4],m=RED[2],g=GOLD[5],d=GOLD[2])
    for key,rows in [
        ("surveyor_mantle",[".....kkkkkk.....","...kkrm..mrkk...","..krrgrmmrgrrk..",".kttbrggggrbttk.",
         ".kbbtbkggkbttbk.",".ktktbbaabbbkbk.",".kbkbbkttkbbkgk.",".kgkbbkggkbbkdk.",
         ".kdkkddggddkkk..","..kktbbttbbtk...","...kbtakktabk...","...katbkkbtak...",
         "...kgggkkgggk...","...kdddkkdddk...","....kkk..kkk....","................"]),
        ("surveyor_wrap",["................","....kkkkkkkk....","...kddggggddk...","...krgtbbtgrk...",
         "...kmgtbbtgrk...","...krgbkkbgrk...","..ktrgbkkbgrtk..","..kbrgbkkbgrbk..",
         "..kbagbkkbgabk..",".kbatabkkbatabk.",".katbttkkttbtak.",".kgggggkkgggggk.",
         ".kdddddkkdddddk.","..kkkkk..kkkkk..","................","................"])]:
        icon(key,rows,palette)
        kit.item(key,flat=True,standalone=True)


def generate():
    textures()
    robes()
    models("miniature_canal_pump",[mechanism(i) for i in range(7)])
    for key,real in (("stage_saucer",False),("returning_saucer",True)):
        models(key,[saucer(i,real) for i in range(7)])
    maps.update(day="horizon_day",night="horizon_night")
    frames=[]
    for mode in ("day","night"):
        side=(mode,1,4)
        frames.append([box((0,0,0),(16,3,16),b,g),box((1,3,1),(15,6,15),side,g),
                       box((3,6,3),(13,9,13),(mode,3,8),g),box((5,9,5),(11,12,11),(mode,5,0),g),
                       box((7,12,7),(9,15,9),light if mode=="night" else p)])
    models("horizon_capstone",frames)
    maps.pop("day")
    maps.pop("night")
    return {
        "mars.jugcraft.pump_over":"Set the pump directly on a canal sluice. Use the pump to flood or drain stacked channels.",
        "mars.jugcraft.pump_source":"Use a normal sluice source or run pressure glass straight down to a spring or Martian saltstone within 12 blocks of the sluice.",
        "mars.jugcraft.prop_show":"First Step • A painted disc rides a brass rod. Look underneath as it rises.",
        "mars.jugcraft.ship_show":"Last Arrival • The disc clears the plinth. There is nothing underneath.",
        "mars.jugcraft.robe_suit":"Wear this piece on its own in air. Sneak and use it to copy the pattern onto the corresponding EVA piece while wearing the suit.",
        "mars.jugcraft.robe_on":"Survey colors fitted. Sneak and use the garment again to restore the plain suit.",
        "mars.jugcraft.robe_off":"Plain suit restored."
    }
