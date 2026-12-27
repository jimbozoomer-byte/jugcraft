"""Painted enamel, camping cots and the miniature film lander. OpenAI Codex (GPT-6)."""
from random import Random
from PIL import ImageDraw
from canal_art import paint,box
from martian_art import GOLD,BLUE,CREAM,store
from zero_studio import IV,IRON,ORANGE,VOID,ICE,blank,border,stipple,prop
from wayfarer import A,save
import lunar_groves as kit


def vary(key,images):
    models=[]
    for i,im in enumerate(images):
        name=key if not i else key+"_"+str(i)
        store(name,im)
        save(A/f"models/block/{name}.json",dict(parent="minecraft:block/cube_all",
             textures=dict(all="jugcraft:block/"+name)))
        models.append(kit.ref(name))
    kit.state(key,{"":models})
    kit.item(key)
    kit.loot(key)


def finishes():
    enamel=[]
    skies=[]
    foil=[]
    for i in range(7):
        r=Random(237+i)
        im=blank(IV,5)
        d=ImageDraw.Draw(im)
        # Keep large areas quiet. Chips collect by seams and fasteners.
        d.line((0,15,15,15),IV[3])
        d.line((15,0,15,14),IV[4])
        d.line((0,0,14,0),IV[6])
        for x in (1,13):im.putpixel((x,1),IV[3])
        for _ in range(3):
            x,y=r.randint(0,11),r.randint(1,14)
            d.line((x,y,x+r.randint(1,3),y),IV[r.choice((4,6))])
        if i==1:paint(im,0,11,"4... 33.. 212. 3223",ORANGE)
        if i==5:paint(im,9,13,"..34.. 332231",IV)
        enamel.append(im)
        im=blank(VOID,1)
        for _ in range(i%4+1):im.putpixel((r.randrange(16),r.randrange(16)),ICE[r.randrange(3,7)])
        if i==4:paint(im,5,9,".4. 575 .4.",ICE)
        skies.append(im)
        # Crinkled reflective gold sheets. Hand-set angular folds and a
        # stitched edge separate these from the flat safety orange nearby.
        im=blank(GOLD,4)
        d=ImageDraw.Draw(im)
        for _ in range(19):
            x,y=r.randint(-5,14),r.randint(-4,14)
            w,h=r.randint(3,10),r.randint(2,8)
            n=r.randint(-2,w+1)
            d.polygon([(x,y),(x+w,y+1),(x+n,y+h)],fill=GOLD[r.choice((2,3,4,5))])
            d.line((x+1,y+1,x+n,y+h-1),GOLD[r.choice((4,5,6,7))])
        border(im,GOLD,3)
        for y in (0,15):d.line((0,y,15,y),IRON[3])
        for x in (1,14):im.putpixel((x,1),IV[7])
        foil.append(im)
    vary("expedition_enamel",enamel)
    vary("studio_sky",skies)
    vary("stage_foil",foil)
    im=stipple(ORANGE,4,7)
    for y,k in [(0,6),(1,5),(12,2),(13,5),(14,5),(15,2)]:
        ImageDraw.Draw(im).line((0,y,15,y),ORANGE[k])
    vary("expedition_orange",[im])


def cabin():
    im=blank(IRON)
    paint(im,0,0,"5666666555655665 4334444433444443 2222222222222222",IRON)
    paint(im,0,3,"4555555545555554 5323233333232323 4323233333232323 4323233333232323 3222222222222222",BLUE)
    paint(im,0,8,"6556555555556556 5444444444444445 4333333333333334 3222222222222223",ORANGE)
    paint(im,0,12,"3444444444444443 4333333333333334 4333333333333334 2111111111111112",IRON)
    for x in (2,12):paint(im,x,9,"65 43 52 32",IV)
    paint(im,6,11,"5555 4224",IRON)
    store("cabin_edges",im)
    top=blank(IV,6)
    for y in range(16):
        for x in range(16):
            k=5-int(y in (0,14))-int(x in (0,12))-int(x+y in (2,19,20))
            if x>11:k=3 if x==14 else 6
            top.putpixel((x,y),IV[k])
    store("cabin_linen",top)
    maps=dict(c="cabin_edges",q="cabin_quilt",p="cabin_linen",s="expedition_enamel",r="expedition_rib")
    for pillow in (False,True):
        parts=[box((0,3,0),(16,5,16),("c",0,0),("r",0,0)),
               box((0,5,0),(16,7,16),("c",0,3),("p" if pillow else "q",0,0))]
        for x in (0,14):
            for z in (0,14):parts.append(box((x,0,z),(x+2,3,z+2),("c",0,0)))
        if pillow:
            parts.append(box((1,7,2),(10,9,14),("s",1,2),("p",0,0)))
        else:
            parts.append(box((0,7,0),(16,8,16),("c",0,3),("q",0,0)))
        prop("expedition_pillow" if pillow else "expedition_bunk",maps,parts)
    # The tin has two brass clasps, a black handle and a paper leader label.
    im=stipple(ORANGE,4,9)
    border(im,ORANGE,3)
    paint(im,3,3,"666666 633636 633336 666666",IV)
    store("film_lid",im)
    prop("film_case",dict(maps,l="film_lid"),[
        box((1,0,2),(15,8,14),("c",1,8),("l",1,2)),
        box((5,8,7),(11,9,9),("c",0,12),("r",1,0))])


def capsule():
    im=blank(IV,5)
    # Thermal seams lead to two black triangular viewing ports. Brass studs,
    # a dark hatch and a red flight number stay on the skins.
    paint(im,0,0,"4445555555555444 5666666666666665 5244444444444425 5211114554111125 5521114554111255 5552114554112555 5555214554125555 5555524554255555 4444444444444444 5656555555556565 5555433333345555 5555435555345555 5555435544345555 5555435555345555 4444433333344444 3333333333333333",IV)
    for x in (3,10):paint(im,x,3,"56. .3.",BLUE)
    paint(im,2,10,"33 33",ORANGE)
    store("capsule_ports",im)
    maps=dict(p="capsule_ports",s="expedition_enamel",r="expedition_rib",g="stage_foil",l="cabin_edges")
    iron=("r",0,0)
    sheet=("s",0,0)
    parts=[box((1,0,2),(15,2,14),("g",0,0),sheet),
           box((2,2,1),(14,14,15),sheet),box((1,2,3),(2,14,13),sheet),
           box((14,2,3),(15,14,13),sheet),
           box((3,14,3),(13,16,13),iron,sheet)]
    for f in ("north","south"):parts[1]["faces"][f]=dict(texture="#p",uv=[0,0,16,16])
    prop("stage_capsule",maps,parts)
    parts=[box((2,0,2),(14,2,14),iron,sheet),box((6,2,6),(10,6,10),("g",0,0)),
           box((1,14,1),(15,16,15),iron,sheet)]
    for x,angle in [(6,-22.5),(8,22.5)]:
        leg=box((x,4,7),(x+2,16,9),("g",2,1),iron)
        leg["rotation"]=dict(origin=[x+1,4,8],axis="z",angle=-angle)
        parts.append(leg)
    for z,angle in [(6,-22.5),(8,22.5)]:
        leg=box((7,4,z),(9,16,z+2),iron)
        leg["rotation"]=dict(origin=[8,4,z+1],axis="x",angle=angle)
        parts.append(leg)
    prop("stage_landing_foot",maps,parts)
    parts=[box((4,0,4),(12,2,12),iron),box((7,2,7),(9,9,9),iron)]
    dish=[box((2,5,7),(4,12,8),sheet),box((12,5,7),(14,12,8),sheet),box((4,3,7),(12,14,8),sheet),
          box((7,8,8),(9,9,13),iron),box((7,8,13),(9,10,14),("g",0,0))]
    for part in dish:part["rotation"]=dict(origin=[8,8,8],axis="x",angle=-22.5)
    prop("stage_aerial",maps,parts+dish)


def ladder():
    # Rails sit against the backing. Mark the outside edges with a thin
    # highlight and leave the actual rung faces scuffed and dark in the middle.
    im=blank(IRON)
    paint(im,0,0,"764554445467 443332233344 222122221222",IV)
    for y in range(16):
        for x,k in enumerate([4,7,5,2]):im.putpixel((12+x,y),IV[k if y%7 else max(1,k-1)])
    for y in (3,11):
        paint(im,12,y,"2332 6753",ORANGE)
    key="expedition_ladder"
    store(key,im)
    parts=[]
    for x in (2,12):
        rail=box((x,0,14),(x+2,16,16),("m",12,0))
        for side in ("north","south"):rail["faces"][side]=dict(texture="#m",uv=[12,0,16,16])
        parts.append(rail)
    for y in (0,4,8,12):
        rung=box((4,y+1,14),(12,y+2,16),("m",0,0))
        for side in ("north","south"):rung["faces"][side]=dict(texture="#m",uv=[0,0,12,3])
        parts.append(rung)
    prop(key,dict(m=key),parts,{"facing="+d:kit.ref(key,90*j)
            for j,d in enumerate(("north","east","south","west"))})
    kit.tags("block",[key],"climbable")


def generate():
    finishes()
    cabin()
    capsule()
    ladder()
    keys=["expedition_ladder","stage_foil","expedition_orange","stage_landing_foot","stage_capsule","stage_aerial",
          "expedition_pillow","expedition_bunk","film_case"]
    kit.tags("block",keys,"mineable/pickaxe")
    return {"block.jugcraft."+key:key.replace("_"," ").title() for key in keys}
