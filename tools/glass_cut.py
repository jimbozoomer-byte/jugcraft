"""The Singing Cut. Original led glass, kiln ceramics and wind sheets.
OpenAI Codex (GPT-6). Run through tools/mars.py.
"""
import math
from random import Random
from PIL import Image, ImageDraw
import lunar_groves as kit
from canal_art import box, paint, icon
from martian_art import colors, store, GOLD, BROWN, CREAM, BLUE, INK, CLAY
from wayfarer import A, save
from zero_studio import border, prop, stipple

SEA=colors("132635 134049 105457 147072 269397 46b3ab 8ae2cb d6ffed")
FIRE=colors("4b2230 733331 aa4622 d5621e f89623 ffc746 ffe675 fff9cd")
HONEY=colors("512a30 733e32 95532e b96c33 cf8939 e9a353 f7c171 ffdf93")


def wind():
    # Long, broken streamers skimming below a softer head of dust.
    # Keep the edges empty where a billboard turns across the camera.
    for n in range(3):
        im=Image.new("RGBA",(32,32))
        r=Random(571+n)
        for y in range(4,28):
            for x in range(1,31):
                u=(x-15.5)/15
                v=(y-16+math.sin(x*.26+n)*1.35)/(7+2*u)
                density=max(0,1-u*u-v*v)
                if density<=0:continue
                band=math.sin(y*2.4+.45*math.cos(x*.6+n)+u*1.7)
                k=int(224+15*band+14*r.random()-10*v)
                alpha=int(225*density**.56*(.87+.12*band))
                im.putpixel((x,y),(min(k,255),min(k,255),min(k,255),alpha))
        d=ImageDraw.Draw(im)
        for _ in range(15):
            x,y=r.randrange(3,25),r.choice((10,11,19,20,21,22,23))
            d.line((x,y,x+r.randrange(1,6),y),(255,250,232,r.randrange(80,180)))
        store("martian_drift_"+str(n),im,"particle")
    save(A/"particles/martian_drift.json",{"textures":["jugcraft:martian_drift_"+str(i) for i in range(3)]})


def glazing(fan):
    im=Image.new("RGBA",(16,16),SEA[5]+(17,))
    d=ImageDraw.Draw(im)
    for i in (-9,4,7,20):
        d.line((i,0,i-15,15),SEA[7]+(84,),width=1 if i!=4 else 2)
    for a,b in [(2,5),(7,12),(12,3)]:
        d.line((a,b,a+1,b-1),SEA[7]+(144,))
    if fan:
        # A fan of amber petals springs from the sill. Alternate pale sky
        # glass with darker peacock panes set into a continuous lead came.
        for x in range(16):
            for y in range(16):
                dx=abs(x-7.5)
                r=math.hypot(dx,15-y)
                a=math.atan2(dx,15-y)
                tip=math.cos(6*a)
                if r<12+tip:
                    col=SEA[5 if tip>0 else 3]+(119,)
                    if r>11+tip or tip<-.91:col=SEA[0]+(255,)
                    if r<8+2*tip:col=GOLD[4 if (x+y)%6 else 6]+(211,)
                    if abs(r-(8+2*tip))<.6:col=HONEY[0]+(255,)
                    if r<4:col=GOLD[6]+(249,)
                    im.putpixel((x,y),col)
    d.rectangle((0,0,15,15),outline=SEA[3]+(205,))
    for i in (1,2,6,11,12,13):
        d.point((i,0),SEA[6]);d.point((0,i),SEA[5]);d.point((i,15),SEA[2])
    for x in (0,15):
        for y in (0,15):d.point((x,y),GOLD[5])
    return im


def ceramics():
    im=stipple(SEA,3,17)
    border(im,SEA,2)
    # Molded glazed lozenges reflect light along the northwest facets.
    for y in range(1,15):
        for x in range(1,15):
            r=abs(x-7.5)+abs(y-7.5)
            if r in (2,3,6,7,9):
                k={2:6,3:4,6:2,7:5,9:2}[r]
                im.putpixel((x,y),SEA[k+(1 if x+y<15 else -1)])
    paint(im,7,7,"75 52",GOLD)
    store("verdigris_faience",im)

    im=Image.new("RGBA",(16,16),HONEY[1])
    r=Random(324)
    for y in range(0,16,4):
        for x in range((y%8)-4,16,8):
            base=r.choice((3,4,4,5))
            for u in range(7):
                for v in range(3):
                    k=base+(v==0)-(v==2 and u>1)-(u==6)+r.choice((0,0,0,0,1,-1))
                    im.putpixel(((x+u)%16,y+v),HONEY[min(7,max(1,k))])
    store("honey_kiln_bricks",im)

    im=Image.new("RGBA",(16,16),FIRE[2])
    for y in range(16):
        for x in range(16):
            v=math.sin(x*.8+y*.6)+math.sin(x*.4-y*1.3)+math.sin(x*1.4+y*.3)
            im.putpixel((x,y),FIRE[min(7,max(0,round(4+v*1.55+r.random())))])
    border(im,HONEY,2)
    store("glassworks_embers",im)


def carillon():
    # Each flute has an open dark lip, a bright brass rim, an individually
    # shaded cane and a cut window. One carved walnut resonator joins them.
    wood=stipple(BROWN,4,7)
    for y in (0,2,4,6,8):
        paint(wood,0,y,"6654545556654455",HONEY)
    paint(wood,0,1,"1312321421323132",BROWN)
    paint(wood,0,3,"4565456545654565",SEA)
    paint(wood,0,5,"2532253225322532",GOLD)
    store("carillon_chest",wood)
    reeds=Image.new("RGBA",(16,16),HONEY[3])
    for i in range(5):
        x=3*i
        paint(reeds,x,0,"676 431 520 663 251 673 562 573 563 462 572 462 451 341 231 121",GOLD)
        paint(reeds,x,0,"765 601 432",GOLD)
        paint(reeds,x,1,"615",BROWN)
        paint(reeds,x,4,"201",BROWN)
        if i%2:paint(reeds,x,7,"663 241",SEA)
    store("carillon_reeds",reeds)
    w=("wood",0,0)
    pieces=[box((1,0,3),(15,2,13),w),
            box((2,2,4),(14,6,12),("wood",0,2),w),
            box((3,6,6),(13,7,10),w)]
    for i,h in enumerate((9,11,14,12,8)):
        x=3+2*i
        pieces.append(box((x,7,7),(x+2,h+2,9),("reeds",3*i,2),("reeds",3*i,0)))
    # A bellows behind the pipes and two feet under the carved keyboard.
    pieces.append(box((4,6,10),(12,9,12),("wood",0,4)))
    pieces.append(box((3,6,4),(13,7,6),("wood",0,2),("wood",1,4)))
    prop("reed_carillon",dict(wood="carillon_chest",reeds="carillon_reeds"),pieces)


def burrow():
    # A pale seam of disturbed scree. The black crescent under the lip
    # stays in place as the adult rises. Paint the shell's split highlights
    # and gold chevrons into its back so it reads even from the stair.
    shale=colors("281e32 3b2936 573845 70474b 955848 b8704c d99155 f3bb72")
    opal=colors("14192c 203354 1f536e 168792 29bda5 65e8c3 b0fff1 ffffff")
    dirt=stipple(shale,4,1093)
    paint(dirt,1,1,"....45543..... ..464332254... .45321111246.. 3531000000125. 44100000000254 32100000000245 53100000000133 64210000001354 36532111123564 .554354353543. ..345646554...",shale)
    store("shell_mound",dirt)
    beetle=Image.new("RGBA",(16,16),opal[0]+(255,))
    paint(beetle,0,0,"02466420 16755461 32122123 45711754 37611653 25511542 23233232 12244221 01122110",opal)
    paint(beetle,0,4,"6..66..6 .5....5.",GOLD)
    paint(beetle,8,0,"013310 233432 167761 021120",opal)
    paint(beetle,8,4,"166661 710017 520025",opal)
    paint(beetle,0,10,"32433243 13544531 01122110 00000000",opal)
    paint(beetle,9,10,"463 213 110",GOLD)
    store("burrow_shell",beetle)
    variants={}
    for n in range(4):
        pieces=[box((0,0,0),(16,2,16),("earth",0,14),("earth",0,0)),
                box((2,2,2),(14,4,13),("earth",1,12),("earth",2,1)),
                box((1,2,6),(2,4,10),("earth",1,12)),
                box((9,2,13),(13,3,15),("earth",5,12))]
        if n==2:
            pieces.append(box((4,5,5),(12,9,14),("bug",0,10),("bug",0,0)))
            for x in (2,11):
                for i,z in enumerate((5,9,12)):
                    pieces.append(box((x,3,z),(x+3,6,z+1),("bug",9,10)))
        if n in (1,2):
            y=5 if n==2 else 3
            pieces.append(box((5,y,2),(11,y+3,6),("bug",8,4),("bug",8,0)))
            for x in (5,10):
                pieces.append(box((x,y+3,2),(x+1,y+5,3),("bug",9,10)))
        if n==3:pieces.append(box((4,4,4),(12,5,10),("earth",0,9),("earth",0,10)))
        import json
        from model_writer import separate_coplanar
        pieces=json.loads(json.dumps(pieces))
        separate_coplanar(pieces)
        name="mirror_burrow_"+str(n)
        save(A/f"models/block/{name}.json",dict(parent="minecraft:block/block",textures=dict(
            particle="jugcraft:block/shell_mound",earth="jugcraft:block/shell_mound",
            bug="jugcraft:block/burrow_shell"),elements=pieces))
        variants["shell="+str(n)]=kit.ref(name)
    kit.state("mirror_burrow",variants)
    kit.item("mirror_burrow",model="mirror_burrow_2")
    kit.recipe("mirror_burrow","mirror_burrow",1,[" S ","SPS"," S "],
               S="jugcraft:martian_shale",P="jugcraft:mirror_beetle_pod")
    kit.loot("mirror_burrow",kit.drop("martian_shale"))
    kit.tags("block",["mirror_burrow"],"mineable/shovel")
    return {
        "mars.jugcraft.shell_wait":"A glint under the scree. Stand back or tread softly. Have Reed Grain ready.",
        "mars.jugcraft.shell_grain":"The parent is out. Offer one Reed Grain for a Mirror Beetle Pod.",
        "mars.jugcraft.shell_shy":"The beetle ducked underground. Crouch when crossing a burrow.",
        "mars.jugcraft.shell_pod":"Raise the pod in a Mirror Beetle Basin. The parent burrows back under the stones.",
        "mars.jugcraft.shell_rest":"Loose earth fills the hole. Try again in a few seconds.",
        "mars.jugcraft.shell_space":"Clear the space above the burrow."
    }


def generate():
    wind()
    ceramics()
    for key in ("pressure_glass","sunburst_glass","verdigris_faience","honey_kiln_bricks","glassworks_embers"):
        kit.cube(key)
        kit.item(key)
        kit.loot(key)
        if key.endswith("_glass"):
            store(key,glazing(key=="sunburst_glass"))
            save(A/f"models/block/{key}.json",dict(parent="minecraft:block/cube_all",
                 textures=dict(all=dict(sprite="jugcraft:block/"+key,force_translucent=True))))
    carillon()
    gate=stipple(HONEY,3,801)
    for y in range(0,16,4):
        paint(gate,0,y,"5654555455545545 3433234334433433 2223232232323222 1011101110111011",HONEY)
    for x in (0,12):
        paint(gate,x,2,"6764 5242 2311",SEA)
        paint(gate,x,11,"6764 5242 2311",SEA)
    store("glassyard_bands",gate)
    kit.fence_gate("glassyard_gate","glassyard_bands")
    kit.item("glassyard_gate")
    kit.loot("glassyard_gate")
    for kind in ("block","item"):kit.tags(kind,["glassyard_gate"],"fence_gates")
    kit.tags("block",["glassyard_gate"],"mineable/pickaxe")
    kit.recipe("glassyard_gate","glassyard_gate",2,["KRK","KRK"],
               K="jugcraft:honey_kiln_bricks",R="jugcraft:verdigris_faience")
    kit.tags("block",["pressure_glass","sunburst_glass","verdigris_faience","honey_kiln_bricks","glassworks_embers"],"mineable/pickaxe")
    kit.tags("block",["reed_carillon"],"mineable/axe")
    icon("glassway_chart",[
        ".........kkk....",".....kkkkwwgk...","..kkkwwggwgk....",".kwgggggggwk....",
        ".kgttggggggk....","..kwtbbbttwgk...","..kgbwwwwbtgk...","..kgbwtgwbggk...",
        "..kgbttttbggk...","...kwgggggwwgk..","...kgggwwgggkk..","...kwwgggkkk.k..",
        "..kwgkkkkgggkk..","..kkkgggkkkk....","...kkkkk........","................"],
        dict(k=BROWN[0],w=CREAM[7],g=HONEY[5],t=SEA[4],b=BLUE[2]))
    kit.item("glassway_chart",flat=True,standalone=True)
    kit.recipe("reed_carillon","reed_carillon",1,["RRR"," G ","FFF"],
               R="jugcraft:singing_reed",G="jugcraft:pressure_glass",F="jugcraft:verdigris_faience")
    kit.recipe("sunburst_glass","sunburst_glass",8,["GGG","GSG","GGG"],
               G="jugcraft:pressure_glass",S="jugcraft:martian_sun_tile")
    import date_squares, sailback, wind_palm, red_archive, market_prizes, freight_cart, sky_post
    return {
        "mars.jugcraft.orbital_eye":"Cydonia survey • The eastern eye is at X %s, Y %s, Z %s on Mars. Turn its glass to sunset.",
        "survey.jugcraft.title":"Cydonia   /   Orbital survey",
        "survey.jugcraft.north":"NORTH",
        "survey.jugcraft.district":"Water Stair   /   X, Z",
        "survey.jugcraft.key":"Original relief under three sun angles.",
        "survey.jugcraft.sun0":"Sunrise",
        "survey.jugcraft.sun1":"Noon",
        "survey.jugcraft.sun2":"Sunset",
        "survey.jugcraft.find":"Mark the eye",
        "survey.jugcraft.hide":"Hide marker",
        "survey.jugcraft.close":"Close survey",
        "survey.jugcraft.hover":"Point at the relief for XYZ",
        "survey.jugcraft.eye":"Eye",
        **sky_post.generate(),
        **freight_cart.generate(),
        **market_prizes.generate(),
        **red_archive.generate(),
        **burrow(),
        **sailback.generate(),
        **wind_palm.generate(),
        **date_squares.generate(),
        "entity.jugcraft.martian_glazier":"Martian Glazier",
        "mars.jugcraft.cut_bearing":"The Singing Cut • X %s, Z %s. Go %s %s and %s %s to the glass market.",
        "mars.jugcraft.glazier":"We fire the glass here. Cross the high tube for singing reeds. Tap the scree below the broken span. The shell stair east of here leads to the Red Archivists. Read the gold marks and turn the wheels."
    }
