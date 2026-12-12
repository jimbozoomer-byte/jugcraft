"""Station Zero's two builders. Original Jugcraft pixel art by OpenAI Codex (GPT-6).

The film unit uses chipped warm enamel, pumpkin safety paint and navy canvas.
The older harbor has cold silver bands, dark volcanic glass and luminous script.
"""
from random import Random
from PIL import Image,ImageDraw
from canal_art import box, paint, JADE
from martian_art import BLUE, GOLD, CREAM, BROWN, CLAY, INK, RUBY, store, colors
from shore_reply import LIGHT, MOON
from wayfarer import A, save
import lunar_groves as kit

IV=colors("202330 394051 636575 89868a aca79f cbc4b6 e5decb fff1d6")
IRON=colors("10131e 191f2d 252e40 354154 46576a 627688 91a6ad c9d5c7")
ORANGE=colors("412132 6e2b2a 9c3923 c85221 eb7124 ff9935 ffc458 ffe6a2")
VOID=colors("0b1020 12182a 19243b 202e4a 2b425d 41617e 708aa1 afc5da")
ICE=colors("142041 253055 444f7a 6274a1 829aca a6c5eb cbe5ff f0fcff")
TAKES=("first_step","empty_stage","last_arrival")


def blank(p,k=2):
    return Image.new("RGBA",(16,16),p[k])


def stipple(p,k,seed):
    im=blank(p,k)
    r=Random(seed)
    for _ in range(21):
        x,y=r.randrange(16),r.randrange(16)
        ImageDraw.Draw(im).line((x,y,min(x+r.randrange(3),15),y),p[k+r.choice((-1,1))])
    return im


def border(im,p,k,margin=0):
    d=ImageDraw.Draw(im)
    a,b=margin,15-margin
    d.line((a,b,a,a,b,a),p[k+1])
    d.line((b,a,b,b,a,b),p[k-1])


def studs(im,m=2):
    for x in (m,14-m):
        for y in (m,14-m):paint(im,x,y,"62 21",IRON)


def panels():
    maps={}
    im=blank(IRON)
    for x in (0,6,12):
        for y in range(16):paint(im,x,y,"3541" if y not in (2,13) else "4762",IRON)
    for y in (2,13):paint(im,0,y,"5655445655445655",IRON)
    maps["expedition_rib"]=im
    im=blank(IRON,1)
    for y in range(2,14,3):
        for x in range(2,14,4):paint(im,x,y,"4443 1012 2222",IRON)
    border(im,IRON,3)
    studs(im,0)
    maps["expedition_grating"]=im
    im=maps["expedition_grating"].copy()
    for y in range(16):
        paint(im,0,y,"1345433422344541",IRON)
        if y in (2,10):paint(im,5,y,"466664",ORANGE)
    # The tram travels east-west. Rotate both running strips with the guide.
    maps["tram_guide"]=im.transpose(Image.Transpose.ROTATE_90)
    im=stipple(IRON,2,97)
    for y in range(2,14):
        for x in range(16):
            if (x+abs(y-7))%8<4:im.putpixel((x,y),ORANGE[4+int(y in (2,7,8))])
    border(im,IRON,3)
    studs(im,0)
    maps["platform_chevron"]=im
    im=stipple(CLAY,3,864)
    d=ImageDraw.Draw(im)
    for y in (4,8,12):d.line((1,y,14,y),BROWN[2])
    for x in range(2,13):
        paint(im,x,13-x,"53 32",CREAM)
    for m in (0,1):border(im,BROWN,3+m,m)
    for x in (2,12):d.rectangle((x,0,x+1,15),fill=IRON[3],outline=IRON[2])
    studs(im)
    d.rectangle((5,6,10,10),fill=IV[6])
    paint(im,6,7,"1212 2212 ...1",IRON)
    maps["prop_crate"]=im
    im=blank(BLUE)
    for y in range(16):
        for x in range(16):
            u,v=(x+y)%8,(x-y)%8
            k=2 if u==0 or v==0 else 5 if u==1 or v==1 else 3+int(u+v<9)
            im.putpixel((x,y),BLUE[k])
    border(im,BLUE,3)
    maps["cabin_quilt"]=im
    im=stipple(VOID,2,199)
    border(im,VOID,2)
    paint(im,1,1,"33332........3 3............2",VOID)
    paint(im,9,13,"123332",VOID)
    maps["saucer_basalt"]=im
    im=blank(ICE)
    for y,k in enumerate([3,6,5,5,4,4,4,4,5,5,5,5,4,3,2,1]):
        for x in range(16):im.putpixel((x,y),ICE[k+int((x+y//3)%16 in (2,3,6))])
    paint(im,0,11,"2222222212222222 4444444434444444",ICE)
    maps["saucer_silver"]=im
    im=maps["saucer_basalt"].copy()
    paint(im,0,2,"6666666666666666 2222222222222222",LIGHT)
    paint(im,0,12,"3333333333333333 5555555555555555",LIGHT)
    paint(im,0,5,"..7...6..7...7.. .757..6.575.575. 75.57.6..7..5.5. .757..6777..575. ..7......7...7.. ..7777...7...777",LIGHT)
    maps["saucer_script"]=im
    im=blank(LIGHT)
    for y in range(16):
        for x in range(16):
            n=(x+y//2)%16
            im.putpixel((x,y),LIGHT[min(7,1+(15-y)//4+2*int(n in (1,2,5))+int(y in (1,13)))])
    border(im,ICE,3)
    maps["saucer_glass"]=im
    im=blank(IRON)
    for y in (2,8):
        for j,k in enumerate([4,6,7,7,5]):ImageDraw.Draw(im).line((1,y+j,14,y+j),GOLD[k])
    border(im,IRON,4)
    studs(im,0)
    maps["studio_strip_light"]=im
    im=stipple(CLAY,4,8)
    for x in range(16):
        y=(x//4+1)%4
        for j in (2,9):paint(im,x,j+y,"5 3",CLAY)
    maps["wind_packed_ochre"]=im
    for key,img in maps.items():
        store(key,img)
        save(A/f"models/block/{key}.json",dict(parent="minecraft:block/cube_all",textures=dict(all="jugcraft:block/"+key)))
        kit.state(key,{"":kit.ref(key)})
        kit.item(key)
        kit.loot(key)
    kit.tags("block",sorted(set(maps)-{"wind_packed_ochre","prop_crate","cabin_quilt"}),"mineable/pickaxe")
    kit.tags("block",["wind_packed_ochre"],"mineable/shovel")
    kit.tags("block",["prop_crate"],"mineable/axe")
    return list(maps)


def prop(key,maps,parts,variants=None):
    paths={k:"jugcraft:block/"+v for k,v in maps.items()}
    paths["particle"]=next(iter(paths.values()))
    import json
    from model_writer import separate_coplanar
    parts=json.loads(json.dumps(parts))
    separate_coplanar(parts)
    save(A/f"models/block/{key}.json",dict(parent="minecraft:block/block",textures=paths,elements=parts))
    kit.state(key,variants or {"":kit.ref(key)})
    kit.item(key)
    kit.loot(key)


def instruments():
    # Draw the same screws, reels, brass lens and orange instrument cases
    # wherever they recur. Texture origins are in native pixels.
    im=blank(IRON)
    paint(im,0,0,".5664. 510013 602603 603703 410013 .3221.",IV)
    paint(im,6,0,".4553. 522222 424762 423562 322222 .2111.",LIGHT)
    paint(im,0,6,"45555555555554 32333333333332 23322222222232 23333333333332 12222222222221",IRON)
    paint(im,1,8,"656 222",ORANGE)
    paint(im,5,8,"567654",LIGHT)
    paint(im,11,8,"67",RUBY)
    paint(im,0,11,"6556655665566556 4443344434443444 3322233222332233 2221222212221222 1111111111111111",IRON)
    store("studio_fittings",im)
    face=blank(ORANGE,3)
    paint(face,0,0,"5666666654 4333333332 4322222232 4321111232 4321111232 4322222232 4333333332 3222222221",ORANGE)
    paint(face,3,3,"5664 3232",GOLD)
    paint(face,0,8,"45566554 56677665 67777776 67777776 67777776 67777776 56677665 45566554",GOLD)
    paint(face,10,0,"55654 53543 42532 43532 43532 43532 43532 43532 42532 53543 55654",IRON)
    store("studio_instruments",face)
    maps=dict(f="studio_fittings",p="studio_instruments",s="expedition_enamel",b="expedition_rib",
              a="platform_chevron",l="studio_strip_light",g="saucer_glass")
    rim=("f",0,11)
    post=("p",10,0)
    case=("p",0,0)
    enamel=("s",0,0)
    wheel=("f",0,0)
    def lit(part):
        part["light_emission"]=13
        return part
    def leg(x,angle):
        part=box((x,0,7),(x+2,8,9),post)
        part["rotation"]=dict(origin=[x+1,8,8],axis="z",angle=angle)
        return part
    legs=[leg(6,-22.5),leg(8,22.5),box((7,0,9),(9,8,11),post)]
    parts=legs+[box((4,7,4),(12,12,12),("f",0,6),enamel),
                box((5,8,1),(11,11,4),rim),box((5,7,0),(11,13,1),("f",6,0),rim),
                box((6,12,4),(10,16,8),wheel),box((6,12,8),(10,16,12),wheel)]
    # The film spools are seen broadside, with a bright hub on each side.
    for part in parts[-2:]:
        for f in ("east","west"):part["faces"][f]=dict(texture="#f",uv=[0,0,6,6])
    prop("expedition_camera",maps,parts)
    parts=legs+[box((2,6,5),(14,8,11),rim,enamel),
                box((3,7,5),(13,15,11),case),
                lit(box((4,7,4),(12,15,5),("p",0,8),rim))]
    prop("studio_floodlight",maps,parts)
    # Resting polished prop on a little studio stand. The dark glass strip
    # below the rim is paint, unlike the luminous symbols in the harbor.
    parts=[box((4,0,4),(12,1,12),rim,enamel),box((7,1,7),(9,4,9),post),
           box((3,4,3),(13,6,13),("s",0,2),enamel),
           box((1,6,1),(15,8,15),("f",0,6),enamel),
           box((4,8,4),(12,9,12),rim,enamel),
           box((5,9,5),(11,11,11),("g",3,3))]
    prop("prop_saucer",maps,parts)
    parts=[box((2,0,2),(14,2,14),rim,enamel),box((4,2,4),(12,10,12),case),
           box((3,10,3),(13,12,13),rim,enamel),
           lit(box((5,12,5),(11,14,11),("l",1,3))),box((7,14,7),(9,15,9),rim)]
    prop("tram_bell",maps,parts)
    parts=[box((3,0,3),(13,2,13),rim,enamel),box((5,2,5),(11,8,11),case),
           box((7,8,7),(9,15,9),post),box((1,12,7),(15,13,9),rim),
           box((1,11,7),(5,15,9),("a",2,4)),box((12,12,7),(15,14,9),enamel),
           lit(box((7,15,7),(9,16,9),("l",2,4)))]
    prop("zero_wind_mast",maps,parts,{"gust="+str(n):kit.ref("zero_wind_mast",90*n) for n in range(9)})
    for i,take in enumerate(TAKES):
        parts=[box((1,0,4),(15,2,12),rim,enamel),box((2,2,5),(14,8,11),case,enamel),
               box((2,3,4),(14,8,5),("f",0,6),rim),
               box((2,3,11),(14,8,12),("f",0,6),rim),
               box((3,7,7),(13,11,9),("b",0,0)),
               box((1,8,5),(7,14,11),wheel,enamel),box((9,8,5),(15,14,11),wheel,enamel)]
        for z in (4,11):
            parts.append(lit(box((4,2,z),(12,3,z+1),[("a",2,4),("s",2,4),("g",3,3)][i])))
        prop(take+"_reel",maps,parts)
    kit.tags("block",["tram_bell","zero_wind_mast","expedition_camera","studio_floodlight","prop_saucer"],"mineable/pickaxe")


def earth():
    im=blank(BLUE,4)
    continents=[".....gg..ggg....","..ggggg...ggggg.",".ggggg...ggggggg",
                ".ggg......ggg.g.","..gg.....gg.....","...g....gggg....",
                "....gg..ggggg...","....ggg..ggg....","....ggg...gg....",
                "....gg....g.....","....g.......gg..","...g.......gggg.",
                "............g...","................"]
    for y,row in enumerate(continents):
        for x,ch in enumerate(row):
            k=max(1,6-(x+y)//6)
            im.putpixel((x,y),(JADE if ch=="g" else BLUE)[k])
    for x,y,n in [(0,3,3),(3,2,2),(7,5,4),(11,4,4),(1,9,6),(5,8,3),(10,11,4),(0,13,6),(4,12,4)]:
        for i in range(n):im.putpixel((x+i,y),IV[6 if i else 5])
    store("studio_globe",im)
    parts=[]
    for y,h,w in [(1,2,8),(3,2,12),(5,6,14),(11,2,12),(13,2,8)]:
        x=(16-w)//2
        parts.append(box((x,y,x),(16-x,y+h,16-x),("e",x,16-y-h),("e",x,x)))
    prop("studio_earth",dict(e="studio_globe"),parts)


def photograph(take,frame=None):
    # Three distinct contact prints. The first and second share a deliberately
    # identical cloud shape and star cluster. The wider shot shows the rig.
    img=Image.new("RGBA",(48,36),BROWN[1])
    d=ImageDraw.Draw(img)
    def rect(x,y,u,v,p):d.rectangle((x,y,u,v),fill=p)
    def line(points,p):d.line(points,fill=p)
    def disc(cx,cy,r,p):
        for j in range(-r,r+1):
            a=int((r*r-j*j)**.5+.25)
            rect(cx-a,cy+j,cx+a,cy+j,p)
    rect(1,1,46,34,IV[6])
    rect(3,3,44,30,VOID[0])
    if take<2:
        left,right=(3,44) if take==0 else (11,37)
        if take:
            for x in (6,16,26,36):rect(x,3,x+1,28,IRON[4])
            rect(3,5,44,6,IRON[5])
            rect(3,27,44,30,CLAY[2])
            rect(left,8,right,25,VOID[0])
        cx,cy=(34,10) if not take else (30,13)
        for x,y in [(-14,1),(-12,2),(-10,0),(-6,4),(5,3),(-8,7),(0,6)]:
            img.putpixel((cx+x,cy+y),IV[6])
        anchor=cx
        if take and frame is not None:
            cx+=[0,1,2,2,1,0,-1,-2,-1,0,1,0][frame]
            cy-=min(3,frame//2)
        disc(cx,cy,4,BLUE[5])
        paint(img,cx-3,cy-3,"..55... .555.53 55..553 .55..4. ..54... ...4...",JADE)
        paint(img,cx-3,cy-2,"....66. .667... 66..... ....76. ..77...",IV)
        if take:line([(cx,cy-4),(anchor,5)],GOLD[6])
        y=22 if not take else 21
        rect(left,y,right,30 if not take else 25,MOON[4])
        for x in range(left,right+1):
            h=abs((x+4)%13-6)//2
            rect(x,y-h,x,y,MOON[5])
            if x%4==0:rect(x,y+2,x+1,y+2,MOON[2])
        # Foil lander with two splayed feet and a small dark viewport.
        x,y=(17,20) if not take else (19,20)
        for side in (-1,1):
            line([(x+side*2,y),(x+side*6,y+5)],GOLD[4])
            rect(x+side*6-1,y+5,x+side*6+1,y+5,IRON[1])
        rect(x-5,y-1,x+5,y+1,GOLD[4])
        rect(x-3,y-6,x+3,y-2,IV[5])
        rect(x-1,y-5,x+2,y-4,BLUE[1])
        line([(x,y-7),(x,y-9)],GOLD[7])
        if not take:
            # A lone figure with a mirror visor and a long printed shadow.
            step=0 if frame is None else min(6,frame)-6
            x=27+step
            rect(x+1,28,x+13,29,MOON[2])
            if frame is not None:
                for j in range(0,step+6,2):rect(20+j,28+j%3,21+j,28+j%3,MOON[3])
            for foot in (0,4):
                lift=int(frame is not None and frame<6 and frame%2==foot//4)
                rect(x+foot,25,x+foot+1,28-lift,IV[7])
            rect(x,21,x+5,25,IV[5])
            rect(x+1,17,x+5,21,IV[7])
            rect(x+2,18,x+5,20,GOLD[2])
            rect(x+3,18,x+4,18,GOLD[6])
            hand=20 if frame is None else 24 if frame<6 else [22,20,18,20,18,20][frame-6]
            line([(x+5,22),(x+8,hand),(x+9,hand)],IV[7])
            rect(x-1,22,x,25,IV[7])
        else:
            # Scenery ends in midair. A work light and twin-spool camera
            # stay inside the uncropped negative.
            for x in (8,39):
                line([(x,17),(x,29)],IRON[6])
                rect(x-2,14,x+2,17,GOLD[6])
                rect(x-1,15,x+1,16,IV[7])
            for x in (25,29):disc(x,22,2,IRON[4])
            rect(24,24,30,25,IRON[1])
            for x in (23,31):line([(27,25),(x,30)],IRON[6])
    else:
        # The third photograph was taken from the tram balcony, looking
        # through a ring of pale script into the light beneath the hull.
        for x in (6,11,36,41):
            rect(x,5,x+1,29,VOID[4])
            for y in (9,14,20):rect(x,y,x+1,y+1,LIGHT[5])
        for y in (26,29):rect(12,y,35,y,ICE[3])
        drop=0 if frame is None else min(0,frame-7)
        for j,w in enumerate([4,7,8,9,11,14,17,18,16,12,8,5]):
            y=10+j+drop
            rect(24-w,y,24+w,y,ICE[[6,5,4,2,3,5,7,1,4,3,2,1][j]])
        rect(18,12+drop,30,13+drop,LIGHT[5])
        for x in (20,24,28):rect(x,12+drop,x,13+drop,VOID[2])
        for x in range(8,42,4):rect(x,17+drop,x+1,17+drop,LIGHT[6])
        if frame is None or frame>=8:
            for x in range(20,29,2):rect(x,22,x,min(26,22+2*(frame-8)) if frame is not None else 26,LIGHT[3])
        rect(19,21+drop,29,21+drop,LIGHT[7])
        rect(3,27,8,30,IRON[3])
        rect(4,26,6,28,ORANGE[4])
    for i in range(take+1):rect(40-i*3,32,41-i*3,32,ORANGE[3])
    rect(4,32,13,32,IV[3])
    # Pad to a square texture so one model UV unit is always three pixels.
    out=Image.new("RGBA",(48,48),BROWN[2])
    out.paste(img,(0,0))
    return out


def movies():
    # Keep the original print as the still. Only bake a new slide when
    # the drawing changes. The same projector body serves every exposure.
    from wayfarer import read
    for i,take in enumerate(TAKES):
        key=take+"_reel"
        body=read(A/f"models/block/{key}.json")
        for spool in body["elements"][-4:-2]:
            for side in ("north","south"):
                spool["faces"][side]["rotation"]=90
        save(A/f"models/block/{key}_turn.json",body)
        def part(frames,model):
            return dict(when=dict(frame="|".join(map(str,frames))),apply=kit.ref(model))
        parts=[part(range(0,13,2),key),part(range(1,13,2),key+"_turn")]
        exposures={}
        for n in range(12):
            im=photograph(i,n)
            pixels=im.tobytes()
            if pixels not in exposures:
                name=f"{key}_slide_{n}"
                exposures[pixels]=(name,[])
                store(name,im)
                # A thin luminous card, readable from either side. It stays
                # entirely inside the air space immediately over the machine.
                face=dict(texture="#slide",uv=[0,0,16,12])
                frame={"from":[0,17,7.875],"to":[16,29,8.125],"light_emission":15,
                       "shade":False,"faces":{"north":face,"south":face,
                           "up":dict(texture="#slide",uv=[0,0,16,.25]),
                           "down":dict(texture="#slide",uv=[0,11.75,16,12]),
                           "west":dict(texture="#slide",uv=[0,0,.25,12]),
                           "east":dict(texture="#slide",uv=[15.75,0,16,12])}}
                save(A/f"models/block/{name}.json",dict(parent="minecraft:block/block",
                     ambientocclusion=False,textures=dict(slide="jugcraft:block/"+name,
                     particle="jugcraft:block/expedition_rib"),elements=[frame]))
            exposures[pixels][1].append(n+1)
        parts.extend(part(frames,name) for name,frames in exposures.values())
        save(A/f"blockstates/{key}.json",dict(multipart=parts))


def prints():
    for i,take in enumerate(TAKES):
        key=take+"_print"
        store(key,photograph(i))
        frame=box((0,2,14),(16,14,16),("b",0,0))
        frame["faces"]["north"]=dict(texture="#photo",uv=[0,0,16,12])
        prop(key,dict(b="expedition_rib",photo=key),[frame],
             {"facing="+d:kit.ref(key,90*j) for j,d in enumerate(("north","east","south","west"))})
        path=A/f"models/block/{key}.json"
        from wayfarer import read
        save(path,dict(read(path),gui_light="front",display=dict(gui=dict(rotation=[0,180,0],translation=[0,0,0],scale=[.95]*3))))


def generate():
    keys=panels()+["expedition_enamel","studio_sky"]
    instruments()
    earth()
    prints()
    movies()
    keys+=["zero_wind_mast","tram_bell","prop_saucer","studio_earth","studio_floodlight","expedition_camera"]
    names={"block.jugcraft."+key:key.replace("_"," ").title() for key in keys}
    for take,title in zip(TAKES,["First Step","Empty Stage","Last Arrival"]):
        names["block.jugcraft."+take+"_print"]=title+" • Framed Print"
        names["block.jugcraft."+take+"_reel"]=title+" • Expedition Reel"
    names["entity.jugcraft.studio_tram"]="Station Zero Tram"
    names.update({"mars.jugcraft."+k:v for k,v in {
        "off_site":"This control belongs at Station Zero on Mars.",
        "sealed":"The doorway is unloaded or protected. Leave the crust in place.",
        "wind_due":"Dust in %s",
        "wind_left":"Dust clears in %s",
        "wind_open":"A gust tears the ochre away. Look beneath the glowing zero.",
        "uncovered":"The wind strips the crust off a studio door. Someone left the lamps on.",
        "studio":"Follow the camera into the set. There is a way behind the painted sky.",
        "take_0":"Landing broadcast • We came down alone. No one has walked here before. See Earth above my right shoulder?",
        "take_1":"Director's log • Take seven. Shorten the wire on Earth. Stop the tram until we finish filming. Its bell is on every take.",
        "take_2":"Night porter • I cut the power to their tram. The bell kept ringing from below. Another ship had come in, and its crew knew the song.",
        "developed":"A fresh print. Hang it on a wall.",
        "projection_space":"Leave one block of air above the reels to see the picture.",
        "print_hint":"Use paper on a reel for another framed print.",
        "line_asleep":"The far platform is asleep. Follow the footway beside the guide.",
        "line_blocked":"The guide is blocked. The footway runs beside the tram.",
        "line_busy":"The tram is in service. Ring again when it stops.",
        "called":"The tram is on its way.",
        "board":"Use the tram to board. It takes two passengers.",
        "riding":"The tram leaves shortly. Sneak to step off early.",
    }.items()})
    return names
