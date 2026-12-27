"""Canal textiles and a standing reed loom. Original pixel art by OpenAI Codex (GPT-6)."""
from PIL import Image
from canal_art import box, paint
from martian_art import BLUE, GOLD, RUBY, INK, CREAM, BROWN, CLAY, store
from quay_ware import finish
from wayfarer import A, read, save
import lunar_groves as kit


# The middle twelve picks carry a different story in each port. The outer
# selvedges and knotted fringe tie them together when hung side by side.
PATTERNS = {
    "Water Stair": (BLUE, GOLD, """
        ggwwggwwgg
        ...aa.....
        ..gaag....
        .g.aa.g...
        g..aa..g..
        .gg.aa.gg.
        ...gaa....
        ....aag...
        ww.aa...ww
        .wwaaaaww.
    """),
    "Twin Sails": (INK, RUBY, """
        ....w...g.
        ...ww....g
        ...ww.a...
        ..www.aa..
        ..www.aa..
        .wwww.aaa.
        wwwww.aaaa
        ..........
        .gggggggg.
        ww..ww..ww
    """),
    "Wind Harp": (INK, GOLD, """
        .aa....aa.
        a..a..a..a
        .aaaaaaaa.
        .aw.w.w.a.
        .aw.w.w.a.
        .aw.w.w.a.
        ..awwwwa..
        ...aaaa...
        ....aa....
        ..aaaaaa..
    """),
}


def tapestry(key, ground, thread, design):
    img=Image.new("RGBA",(16,16),ground[1])
    colors={".":(ground,2),"g":(GOLD,5),"w":(CREAM,6),
            "a":(BLUE if ground is BLUE else thread,6 if ground is BLUE else 5)}
    rows=["wawaggggawaw","g..........g"]
    rows.extend(("w" if i%3==1 else ".")+line+("w" if i%3==1 else ".")
                for i,line in enumerate(design.split()))
    rows+=["g..........g","wawaggggawaw"]
    for y,row in enumerate(rows):
        assert len(row)==12
        for x,mark in enumerate(row):
            p,k=colors[mark]
            # Alternate the raised thread on every other course. The dark
            # fold at the right edge runs continuously through the pattern.
            n=k+int((x+3*y)%5==1)-int((x+y)%4==2)-int(x in (8,11))
            img.putpixel((x,y),p[n]+(255,))
    for x in range(12):
        img.putpixel((x,14),thread[5 if x%3 else 1]+(255,))
        img.putpixel((x,15),CREAM[5 if x%3 else 2]+(255,))
    store(key,img)


def frame():
    img=Image.new("RGBA",(16,16),BROWN[2])
    # Long rails with wrapped ends, a pegged upright, and the little
    # alternating ivory/dark lines of the warp stretched above the last row.
    paint(img,0,0,"4566655445566554 2333344333334432 1222122223212221",CLAY)
    for x in (1,13):
        paint(img,x,0,"65 43 32",CREAM)
    paint(img,0,3,"65 42 53 53 43 42 52 42 43 53 42 42 31",CLAY)
    for y in (4,12):
        paint(img,0,y,"62 31",GOLD)
    paint(img,2,3,"655444565432 323345333232 112212211111",CLAY)
    for i in range(10):
        paint(img,3+i,7,"4 6 6 5 4",CREAM if i%2 else BROWN)
    paint(img,3,12,"45777653 23333321",GOLD)
    paint(img,5,12,"565 323",RUBY)
    paint(img,13,7,"65 43 54 43 32",BLUE)
    paint(img,13,12,"65 43 54 32",RUBY)
    store("canal_loom_frame",img)


def pieces(cloth):
    wood=lambda u=0,v=0:("wood",u,v)
    yarn=lambda u=0,v=0:("yarn",u,v)
    if cloth:
        parts=[box((0,14,14),(16,16,16),wood(),wood()),
               box((2,1,15),(14,14,16),yarn(0,1),yarn())]
        for x in (3,6,9,12):
            parts.append(box((x,0,15),(x+1,1,16),yarn(x-2,15)))
        return parts
    parts=[box((0,13,7),(16,15,9),wood()),
           box((2,2,7),(14,4,9),wood(2,3)),
           box((3,9,8),(13,13,9),wood(3,7)),
           box((3,3,7),(13,9,8),yarn(1,5)),
           box((4,8,6),(12,9,7),wood(3,12)),
           box((3,1,9),(13,2,10),wood(2,3))]
    for x,u,v in [(0,13,7),(14,13,12)]:
        parts.extend([box((x,0,4),(x+2,1,12),wood(2,3),wood(0,5)),
                      box((x,1,7),(x+2,13,9),wood(0,3)),
                      box((x,15,7),(x+2,16,9),wood(0,4)),
                      box((x,1,5),(x+2,5,7),wood(u,v),wood(1,0))])
    return parts


def generate():
    frame()
    names={"mars.jugcraft.weave":"Use indigo or madder sailcloth here to weave this town's wall hanging."}
    looms=[]
    for title,(ground,thread,design) in PATTERNS.items():
        town=title.lower().replace(" ","_")
        yarn=town+"_weave"
        tapestry(yarn,ground,thread,design)
        for hanging in (False,True):
            kind="Hanging" if hanging else "Loom"
            key=town+"_"+kind.lower()
            names["block.jugcraft."+key]=title+" "+kind
            finish(key,dict(yarn=yarn,wood="canal_loom_frame"),pieces(hanging))
            path=A/f"models/block/{key}.json"
            data=dict(parent="minecraft:block/block",**read(path))
            if hanging:
                data.update(gui_light="front",display=dict(gui=dict(rotation=[0,180,0],
                    translation=[0,0,0],scale=[.92,.92,.92])))
            else:
                looms.append(key)
                from model_writer import separate_coplanar
                separate_coplanar(data["elements"])
            save(path,data)
    kit.tags("block",looms,"mineable/axe")
    return names
