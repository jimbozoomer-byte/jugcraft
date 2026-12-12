"""The far-side photographic survey. Original Jugcraft maps and models
by OpenAI Codex (GPT-6). Warm brass and a cool objective follow the owner's
Airships and Planes telescope. All pixel maps below are drawn for the Moon.
"""
import math
from PIL import Image,ImageDraw
from canal_art import box,paint
from martian_art import colors,store
from wayfarer import A,D,J,M,save,read,recipe,discovery
import lunar_groves as kit

SKY=colors("0c1128 191937 29284d 444679 686b99 929dc2 c3d9e0 fff3d8")
BRASS=colors("371e2b 692d1e 94421c bd5b1b e48320 fbb840 ffdd77 fff4b0")
OAK=colors("211622 43232c 613033 854131 a75d33 c57c43 e6ad62 ffd890")
ICE=colors("131c36 163758 145675 147f94 24abb0 69d6c6 b1f3d6 eeffdd")
PLUM=colors("260f34 461842 71245a 9c396f c55b80 f58f96 ffc285 fff1b2")
KEYS=("earthrise","groundfall","silk_cave")
LABELS=("Earthrise","Groundfall","Silk Cave")
WORDS=dict(
    moon="The survey bearings are measured on the Moon.",
    bearing="Survey %s/%s (X, Z). Old terrain or obstacles can leave a site empty. Sneak and read again for farther sites. Read standing for the nearest. Bring paper.",
    where_0="Open observatory     %s, %s",
    where_1="Stranded survey cabin     %s, %s",
    where_2="Glass moth nursery     %s, %s",
    caption_0="Earthrise. “Our whole night shift stopped to watch that little blue crescent.”",
    caption_1="Groundfall. “Lost a runner on the ridge. We carried the plates out in our coats.”",
    caption_2="Silk Cave. “The little lamps in the tube folded their wings at dawn.”",
    copy="Use a sheet of paper on a camera or a framed print for a copy to hang at home.",
    harvest="Four silk threads and a glass moth cocoon. The parent moths stay in the roost. Raise another family under glass.",
    leaves="Put leaves from a lunar tree against any side of the roost. The moths need them to spin.",
    spinning="The moths are spinning. Collect silk when two pale cocoons hang beneath the wings."
)


def texture(key,im):
    store("survey_"+key,im)


def pictures():
    # Thirty-two pixels leave room for a recognisable coastline and
    # silhouettes. Start each exposure with the same brass-bound frame.
    for i,key in enumerate(KEYS):
        im=Image.new("RGB",(32,32))
        d=ImageDraw.Draw(im)
        for y in range(32):
            for x in range(32):
                dist=min(x,y,31-x,31-y)
                if dist==0:p,n=OAK,1
                elif dist==1:p,n=OAK,4+(y<2)+(x==1)
                elif dist==2:p,n=BRASS,5-(y>25)
                elif dist==3:p,n=SKY,1
                else:p,n=SKY,0 if y<14 else 1
                im.putpixel((x,y),p[n])
        for x,y in [(1,1),(30,1),(1,30),(30,30)]:d.point((x,y),BRASS[7])
        for x,y in [(5,7),(8,12),(13,5),(20,9),(26,6),(24,15),(9,18),(14,16),(18,12)]:
            d.point((x,y),SKY[6])
        if i==0:
            # A bright ocean limb, green continents and two cloud bands.
            paint(im,10,5,".....4555.... ...45665553.. ..4565444442. .466546654322 .655456554222 5654555543221 6545554433211 6554444432111 5444433321111 .44433321111. .34332211111. ..332111111.. ....21111....",ICE)
            paint(im,11,7,"..6776... .66...66. 7......67 .....66.. ..677.... 76.......",SKY)
            paint(im,14,10,"43. 354 .53 .4.",ICE)
            paint(im,23,11,".5. 575 .5.",SKY)
            for x in range(4,28):
                h=[20,19,18,19,19,21,22,22,23,23,22,22,21,21,20,19,18,18,19,19,20,19,19,18][x-4]
                d.line((x,h,x,27),SKY[3])
                d.point((x,h),SKY[6])
                if x%4<2:d.point((x,h+1),SKY[5])
            paint(im,5,22,"...2.................. ..2211.......2233..... .22111122332222222333. 2211111111122111111222 1100111111111100011111 0000000000000000000000",SKY)
            paint(im,20,20,".6. .4. .2. 222",BRASS)
        elif i==1:
            for x in range(4,28):
                y=14+int(2*math.sin(x*.46))
                d.line((x,y,x,27),PLUM[2])
                d.point((x,y),PLUM[5])
                d.line((x,20+(x//4)%2,x,27),SKY[2])
            paint(im,18,7,"......6 ....65. ..655.. 7653...",BRASS)
            paint(im,8,12,"..566666665.... .65444444445... 6500000000065.. 5405550555044.. 5403330333044.. 5400000000044.. 4444444444444.. .33322222233... ..111111111.... ...2.....2..... .222...222.....",SKY)
            paint(im,9,13,"....54...... ....43...... ....43...... ....43...... ....43...... 555565555555 ....32......",BRASS)
            paint(im,8,22,"....33322211111111 ..332222211111.... 322221111......... 21111.............",PLUM)
            paint(im,23,17,".7. 656 .4. .2.",BRASS)
        else:
            for x in range(4,28):
                h=5+(x*7%4)+max(0,7-min(x-4,27-x))
                d.line((x,4,x,h),ICE[2])
                d.point((x,h),ICE[5])
                y=25-(x*7%3)-max(0,6-min(x-4,27-x))
                d.line((x,y,x,27),ICE[2])
                d.point((x,y),ICE[5])
            wing=["76......","6765....","567654..",".567654.",".4524654","..455443","...34432","..654432",".653443.",".54..4..",".3......"]
            paint(im,8,10," ".join(r+"."+r[::-1] for r in wing),PLUM)
            paint(im,14,11,"6...6 .5.5. ..7.. ..6.. ..5.. ..6.. ..4.. ..3..",BRASS)
            for x,y in [(6,16),(12,22),(23,9),(20,21)]:paint(im,x,y,".4. 575 .4.",ICE)
        texture(key,im)


def maps():
    for k,p in [("timber",OAK),("case",SKY),("brass",BRASS),("glass",ICE),("silk",SKY)]:
        im=Image.new("RGB",(16,16))
        for y in range(16):
            for x in range(16):
                n=([5,4,3,3,4,3,2,1] if k=="timber" else [6,5,4,3,2,3,4,1])[y%8]
                if (x*13+y*7)%23<4:n+=1
                if k=="silk":n=min(7,4+(x+y//2)%3+(y<3))
                im.putpixel((x,y),p[n])
        if k=="timber":
            for x,y in [(2,2),(9,10)]:paint(im,x,y,"3234 2123",OAK)
        if k=="brass":
            for x in (1,7,11):paint(im,x,1,"7 6 5",BRASS)
        if k=="glass":paint(im,0,0,"122221 235432 357532 345422 232262 122221",ICE)
        if k=="case":paint(im,0,0,"455555555554 532222222235 520000000025 521111111125 521344443125 521111111125 532222222235 433333333334",OAK)
        texture(k,im)
    im=Image.new("RGBA",(16,16))
    paint(im,0,0,".76...........67 66754......45766 567765....567765 .563765..567365. .455465..564554. ..34443..34443.. ...4343..3434... ..76543..34567.. ..6543....3456.. .54.4......4.45. .3............3.",PLUM)
    # A four-pose breathing cycle, with a longer pause at full extension.
    # The transparent margin stays clear even on the inward beat.
    strip=Image.new("RGBA",(16,64))
    for frame,w in enumerate((8,7,6,5)):
        for sign in (0,1):
            wing=im.crop((sign*8,0,sign*8+8,12)).resize((w,12-frame),Image.Resampling.NEAREST)
            strip.paste(wing,(8 if sign else 8-w,frame*16+frame//2))
    texture("wing",strip)
    save(A/"textures/block/survey_wing.png.mcmeta",dict(animation=dict(frametime=4,frames=[
        dict(index=0,time=32),1,2,3,2,1,0,1,2,1])))
    for k,rows,p in [
        ("glass_moth_cocoon",["........6.......","......46........",".....756........","....76665.......",
         "...7676565......","..766566554.....","..655665644.....",".7566565543.....",".6656554432.....",
         ".556654432......","..6544432.......","..544332........","...3322.........","....2..........."],SKY),
        ("lunar_field_book",["..........11....","........11651...","......11655531..","....1165544331..",
         "..116554444331..",".1655446744331..",".1444477574331..",".1444476674331..",".1444447744331..",
         ".1344444444311..",".1334444431161..",".133334311671...","..1333116711....","...1116711......",".....111........"],ICE)]:
        im=Image.new("RGBA",(16,16))
        paint(im,0,0," ".join(rows),p)
        store(k,im,"item")
        kit.item(k,flat=True,standalone=True)


def part(lo,hi,k,angle=0,axis="x",pivot=None,v=0):
    b=box(lo,hi,(k,0,v))
    if angle:b["rotation"]=dict(origin=pivot,axis=axis,angle=angle)
    return b


def model(name,parts,display=None):
    used={f["texture"][1:] for b in parts for f in b["faces"].values()}
    textures={k:J+"block/survey_"+k for k in sorted(used)}
    textures["particle"]=J+"block/survey_timber"
    from model_writer import finish_elements
    finish_elements(parts)
    save(A/f"models/block/{name}.json",dict(parent=M+"block/block",textures=textures,elements=parts,display=display or {}))


def facing(name,parts,display=None):
    model(name,parts,display)
    kit.state(name,{"facing="+f:kit.ref(name,i*90) for i,f in enumerate(("north","east","south","west"))})
    kit.item(name)
    kit.loot(name)


def camera(i):
    # Three splayed willow legs, a brass yoke, individual bellows and the
    # exposed plate in its oak slide on the back of the camera.
    parts=[part([5,8,5],[11,10,11],"brass"),part([7,9,7],[9,12,9],"case")]
    for x,angle in [(5,-22.5),(11,22.5)]:
        parts.append(part([x-1,-.6,4],[x+1,9,6],"timber",angle,"z",[x,9,5]))
    parts.append(part([7,-.4,10],[9,9,12],"timber",-22.5,"x",[8,9,11]))
    body=[part([2,10,7],[14,19,13],"timber"),part([1.75,10,11],[14.25,19,12],"brass"),
          part([3,10.5,13],[13,18.5,13.5],"case"),part([4,11,5],[12,18,7],"case")]
    body[2]["faces"]["south"]=dict(texture="#"+KEYS[i],uv=[0,0,16,16])
    for z in (4,5.5):body.append(part([3.75,10.75,z],[12.25,18.25,z+.65],"case"))
    body.append(part([4,11,3],[12,18,4],"brass"))
    if i==0:
        body.extend([part([6,12.5,-9],[10,16.5,4],"brass"),part([5,11.5,-10],[11,17.5,-5],"case"),
                     part([4.5,11,-11],[11.5,18,-10],"brass")])
    elif i==1:
        body.extend([part([0,14,8],[2,16,10],"brass"),part([-.5,16,6],[2.5,20,11],"case")])
    else:
        body.extend([part([6,19,9],[10,20,11],"brass"),part([7,20,9],[9,22,11],"glass")])
    z=-11 if i==0 else 3
    body.append(part([5,11.5,z-.25],[11,17.5,z],"glass"))
    for b in body:
        if i!=1:b["rotation"]=dict(origin=[8,13,8],axis="x",angle=22.5 if i==0 else -12)
    return parts+body


def roost(n):
    pieces=[part([1,0,2],[15,2,14],"timber"),part([2,2,3],[14,3,13],"glass")]
    for x in (2,12):
        pieces.extend([part([x,2,10],[x+2,13,12],"timber"),part([x,12,10],[x+2,13,12.25],"brass")])
    pieces.extend([part([1,13,9],[15,15,13],"timber"),part([7,12,6],[9,14,11],"timber"),part([7,8,6],[9,13,8],"brass")])
    wings=part([0,4,6],[16,16,6.35],"wing")
    wings["faces"]={f:s for f,s in wings["faces"].items() if f in ("north","south")}
    wings["faces"]["north"]["uv"]=[16,0,0,12]
    pieces.append(wings)
    pieces.append(part([7.5,8,5.9],[8.5,13,6.5],"brass"))
    for x in (4,10)[:n]:
        pieces.extend([part([x,8,9],[x+1,13,10],"silk"),part([x-1,4,8],[x+2,9,11],"silk"),
                       part([x-.5,3,8.5],[x+1.5,4,10.5],"silk")])
    return pieces


def generate():
    maps()
    pictures()
    names={"item.jugcraft.lunar_field_book":"Lunar Field Book","item.jugcraft.glass_moth_cocoon":"Glass Moth Cocoon",
           "block.jugcraft.glass_moth_roost":"Glass Moth Roost"}
    for i,k in enumerate(KEYS):
        frame=part([0,0,14],[16,16,16],"timber")
        for f in ("north","south"):frame["faces"][f]=dict(texture="#"+k,uv=[0,0,16,16])
        facing(k+"_print",[frame],dict(gui=dict(rotation=[0,180,0],translation=[0,0,0],scale=[.95]*3)))
        facing(k+"_camera",camera(i),dict(gui=dict(rotation=[23,211,0],translation=[0,-2,0],scale=[.55]*3)))
        names["block.jugcraft."+k+"_print"]=LABELS[i]+" Survey Print"
        names["block.jugcraft."+k+"_camera"]=LABELS[i]+" Survey Camera"
        recipe(k+"_camera",[" G ","BFB","S S"],dict(G="#minecraft:glass",B="lunar_selenite",F=k+"_print",S="#minecraft:stick"))
        discovery(k+"_print",k+"_camera")
    for n in range(3):model("glass_moth_roost_"+str(n),roost(n))
    kit.state("glass_moth_roost",{f"silk={n}":kit.ref("glass_moth_roost_"+str(n)) for n in range(3)})
    kit.item("glass_moth_roost","glass_moth_roost_2")
    kit.loot("glass_moth_roost")
    kit.tags("block",["glass_moth_roost"]+[k+suffix for k in KEYS for suffix in ("_camera","_print")],"mineable/axe")
    recipe("glass_moth_roost",[" G ","SCS"," S "],dict(G="#minecraft:glass",S="#minecraft:stick",C="glass_moth_cocoon"))
    recipe("lunar_field_book",["P","S"],dict(P="#minecraft:paper",S="lunar_selenite"))
    discovery("glass_moth_cocoon","glass_moth_roost")
    save(D/"advancement/recipes/wayfarer/lunar_field_book.json",dict(parent=M+"recipes/root",
         criteria=dict(sample=dict(trigger=M+"inventory_changed",conditions=dict(items=[dict(items=J+"lunar_selenite")]))),
         rewards=dict(recipes=[J+"lunar_field_book"])))
    # The shared grove helper also accumulates inferred names. Preserve
    # the survey titles when rebuilding all Moon packs in one interpreter.
    kit.NAMES.update(names)
    path=A/"lang/en_us.json"
    save(path,dict(sorted((read(path)|names|{"survey.jugcraft."+k:v for k,v in WORDS.items()}).items())))
    save(D/"worldgen/feature/lunar_survey.json",dict(type=J+"lunar_survey"))
    save(D/"worldgen/placed_feature/lunar_survey.json",dict(feature=J+"lunar_survey",placement=[dict(type=M+"biome")]))
