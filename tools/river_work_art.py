"""Work at the old Martian ports. Pixel maps and models by OpenAI Codex (GPT-6)."""
from PIL import Image, ImageDraw
from canal_art import box,paint
from martian_art import colors,store
import lunar_groves as kit

PINK=colors("472038 792944 ab4054 d45666 ed7980 ffa391 ffd4b3 fff2de")
NAMES=dict(salt_pan="Rose Salt Pan",ferry_bale="Stranded Ferry Bale",quay_fringe="Quay Awning Fringe",
           theatre_horn="Copper Theatre Horn",ferry_bow="Painted Ferry Bow",
           ferry_deck="Lashed Ferry Deck",torn_pennant="Torn Ferry Pennant")
TEXT=dict(
    jobs="Port survey  •  Distance in blocks  •  X, Z",
    no_jobs="No new ports on this sheet. Try farther from the old towns.",
    job_0="Water Stair  •  Salt  •  %s %s  •  %s, %s",
    job_1="Twin Sails  •  Silk  •  %s %s  •  %s, %s",
    job_2="Wind Harp  •  Duet  •  %s %s  •  %s, %s",
    bearing_here="Here",
    bearing_0="N",
    bearing_1="NE",
    bearing_2="E",
    bearing_3="SE",
    bearing_4="S",
    bearing_5="SW",
    bearing_6="W",
    bearing_7="NW",
    portrait_0="The boatwright in gold. The walls below show the first visitors who brought cattle across the sky.",
    portrait_1="The ferryman faces the setting sun. His crew once carried dyed silk between the two towers.",
    portrait_2="A singer stands over the old theatre. From the west aisle you can still hear her duet.",
    portrait_3="A lunar rancher in a broad hat. Salt from these baths once went all the way to the Moon to cure cheese.",
    portrait_4="A Moon cow on the wall of a Martian boat hall. Look closely at the cargo the old ferries carried.",
    portrait_5="A silverbee in flight. The singer learned the low part of her duet from the hum of a lunar hive.",
    work_room="Make room in your pack and try again.",
    work_0="The grower buys rose salt. Follow the pale waterline down into the baths on the west side at %s, %s, %s.",
    work_1="The shade over the west stalls is in tatters. Salvage silk from the stranded ferries. The slipway starts between the towers at %s, %s, %s.",
    work_2="There is still music under the old stage. Take the west aisle down from %s, %s, %s and try the big copper horn.",
    salt_wait="Salt is crystallizing. Pick it when the pink flowers stand above the rim.",
    salt_bed="Set the pan on High Water Saltstone to grow more salt.",
    salt_take="The grower at %s, %s, %s preserves fruit with this salt. Hand over one rose for the town miniature. Further roses earn four lamps each.",
    salt_paid="That will keep a barrel of figs through the crossing. Bring another rose any time for four tide lamps.",
    bale_taken="You have your share of this bale. Try another berth. Leave the rest for other crews.",
    bale_home="A display bale. Look for the wrecks under Twin Sails to salvage silk.",
    bale_take="Two rolls of ferry silk. Use one on the fringe at %s, %s, %s to patch the market shade. The crew also takes spare rolls.",
    fringe_spare="This length is sound. The crew pays the same for a spare roll of ferry silk.",
    fringe_torn="Patch this fringe with a roll of ferry silk. Look for bales in the boat hall below the east tower.",
    fringe_stored="A spare for the next storm. Further rolls earn six bridge sails each.",
    fringe_mended="The new hem holds. Further rolls earn six bridge sails each.",
    encore="The horn carries a duet between the old singer and the river flute.",
    orrery_gift="You have this port’s orrery. Set it down and touch it to hear Mars. Sneak to hear the Moon.",
    orrery_moon="The lunar phrase. The moon travels back across the little sky.",
    orrery_mars="The river phrase. The moon travels over the temple.",
)


def ferry(a):
    """A river ferry cut into reusable lengths. The raised ends carry
    painted eyes. Vary the grain along each strake and wrap the metal
    straps across the rail. The rope is painted directly onto the deck."""
    wood=colors("291826 49222a 6e2e24 923e23 b65b27 d27d36 e6a652 f7cf82")
    red=colors("301830 521729 7a1e26 a42927 ce3829 ec5a33 ff9340 ffd16a")
    gold=a.BRASS
    plank=Image.new("RGB",(16,16))
    for j,row in enumerate([
        "6666655555566555","4544445555444444","4344334444444333","3222222333322222",
        "4544455555444454","3333443333343333","2333333444433332","1112222222222111",
        "5555555444444555","4344443344444444","3333333322223333","2221111111222222",
        "4445554444444444","3334333334433333","3232223333322232","1111110111111111"]):
        paint(plank,0,j,row,wood)
    for x,y in [(1,1),(10,5),(6,12)]:
        paint(plank,x,y,"3334 2123",wood)
    def store_map(k,im):store("sunwell_"+k,im)
    store_map("boards",plank)
    floor=plank.transpose(Image.Transpose.TRANSPOSE)
    store_map("deck",floor)
    side=plank.copy()
    for y,tone in enumerate([6,3,2,4,3,2,1]):
        for x in range(16):
            p=gold if y<2 else a.JADE
            side.putpixel((x,y),p[tone+(1 if (x*3+y)%7<2 else 0)])
    for x in (0,8):
        paint(side,x,2,"....6... ...535.. ..5...4. .4.....4",gold)
    for x,y in [(1,3),(3,5),(12,4),(15,2)]:paint(side,x,y,"2 4",wood)
    for x in (3,12):paint(side,x,8,"5 1",gold)
    store_map("strake",side)
    eye=side.copy()
    paint(eye,2,2,"..44444444.. .5600000065. 577777777774 .5655555564. ..44444443.. ...222223...",gold)
    paint(eye,6,3,"0000 0700 0000 1001",a.NIGHT)
    store_map("bow_eye",eye)
    rope=floor.copy()
    for x,y,rows in [(2,3,"...23332... .23455432.. 2342222342. 342.343.32. 23.42342.32 34.32.32.42 23.42342.32 342.232.342 .342222342. ..4354432.. ...22222..."),
                     (11,10,".42 .32 42. 32. 42. 32.")]:
        paint(rope,x,y,rows,gold)
    store_map("coil",rope)
    # Both sides of the rag have painted folds. Two tapering tails
    # leave a deep fork visible even with mipmaps.
    rag=Image.new("RGBA",(16,16))
    for x in range(16):
        sag=[0,0,1,1,2,2,2,2,2,1,1,1,0,0,0,0][x]
        for y in range(11):
            if x>6+abs(5-y)*2 or (x,y) in ((9,9),(10,9),(13,1)):continue
            n=[2,4,5,4,4,3,2,2,3,4,5,4,4,3,3,2][x]
            v=red[n+(y==0)-(y>7)]
            if y in (1,9) or x==1:v=gold[n]
            rag.putpixel((x,y+sag),v)
    paint(rag,2,4,"..6.. .575. 57075 .575. ..5..",gold)
    store_map("rag",rag)
    def timber(lo,hi,side="boards",top="deck",v=0):
        return box(lo,hi,(side,0,v),(top,0,0))
    def make(key,parts):
        a.instrument(key,parts)
        kit.state(key,{"facing="+f:kit.ref(key,i*90) for i,f in enumerate(("north","east","south","west"))})
        kit.item(key)
    deck=[timber([3,0,0],[13,4,16],v=8),timber([1,4,0],[15,14,16],"boards","coil"),
          timber([1,14,0],[15,16,2]),timber([1,14,14],[15,16,16])]
    for x in (-2,15):
        deck.append(timber([x,5,0],[x+3,16,16],"strake"))
        deck.append(a.metal([x-.25,4,7],[x+3.25,16.25,9],"patina"))
    make("ferry_deck",deck)
    bow=[timber([3,0,6],[13,5,16],v=8),timber([1,4,6],[15,14,16]),
         timber([5,6,1],[11,17,7]),timber([3,13,5],[13,16,9])]
    for x in (-2,15):
        bow.append(timber([x,5,10],[x+3,16,16],"strake"))
        part=timber([x,6,0],[x+3,18,11],"bow_eye")
        for face in ("east","west"):part["faces"][face]["uv"]=[1,0,15,12]
        bow.append(a.tilt(part,"y",-22.5 if x<0 else 22.5,[x+1.5,11,10]))
    for piece in [timber([5,8,0],[11,24,5]),a.metal([4.75,18,-.25],[11.25,20,5.25]),
                  a.metal([4,23,-1],[12,25,6],"patina"),a.metal([6,25,1],[10,28,5])]:
        bow.append(a.tilt(piece,"x",-22.5,[8,9,3]))
    make("ferry_bow",bow)
    mast=[timber([4,0,4],[12,3,12]),a.metal([5,3,5],[11,5,11],"patina")]
    pieces=[timber([6.5,3,6.5],[9.5,18,9.5]),timber([6.5,18,6.5],[9.5,29,9.5],v=3),
            timber([6.5,29,6.5],[8,31,8]),a.metal([6,16,6],[10,18,10]),a.metal([6,26,6],[10,28,10])]
    flag=timber([9.45,12,7.8],[25.45,28,8.2],"rag")
    flag["faces"]={k:v for k,v in flag["faces"].items() if k in ("north","south")}
    flag["faces"]["north"]["uv"]=[16,0,0,16]
    for part in pieces+[flag]:mast.append(a.tilt(part,"x",15,[8,4,8]))
    make("torn_pennant",mast)
    kit.tags("block",["ferry_bow","ferry_deck","torn_pennant"],"mineable/axe")


def generate(a):
    ferry(a)
    # Share the same cast brass, worn blue glaze and pale green patina as
    # the rest of the pyramid. The silk gets a woven end and its own hem.
    night,gold,jade=a.NIGHT,a.BRASS,a.JADE
    def texture(k,im):store("sunwell_"+k,im)
    def icon(name,rows,p):
        im=Image.new("RGBA",(16,16))
        paint(im,0,0," ".join(rows),p)
        store(name,im,"item")
        kit.item(name,flat=True,standalone=True)
    icon("rose_salt",[
        "................","........77......",".......756......","...76..7563.....",
        "..7543.6543.76..","...643254327542.","...53262436532..","..7.247752532...",
        ".76523674332476.","..6543653245643.","...54342354332..",
        "..76533243221...","...432214321....",".....211121.....",".......11......."],PINK)
    silk=[night[0],night[1],night[3],night[4],night[6],gold[4],gold[6],gold[7]]
    icon("ferry_silk",[
        "................","..........4441..",".........432341.","........6432131.",
        ".......46632121.","......43256211..",".....43213521...","....64321311.51.",
        "...446632113251.","..432356132251..",".432213112351...",".314321.2351....",
        ".132321..51.....","..1211.........."],silk)
    gem=Image.new("RGB",(16,16),PINK[2])
    top=gem.copy()
    for x in (0,8):
        for y in (0,8):
            paint(gem,x,y,"77776665 65444332 65444332 75344332 64333221 64233221 53322110 32211100",PINK)
            paint(top,x,y,"56676654 56765443 57654443 65466543 65455432 54443332 43333221 33222111",PINK)
    texture("salt",gem)
    texture("salt_cap",top)
    brine=a.stipple(jade,2,137)
    d=ImageDraw.Draw(brine)
    for x,y,n in [(1,3,4),(3,9,5),(10,5,3),(11,12,2)]:
        d.line((x,y,x+n,y),jade[4])
        d.point((x+1,y),jade[6])
    texture("brine",brine)
    bloom=brine.copy()
    for x,y in [(3,3),(9,6),(5,11),(11,2),(2,8)]:
        paint(bloom,x,y,".7. 654 .32",PINK)
    texture("crust",bloom)
    for n in range(3):
        tray=[a.metal([0,0,0],[16,3,16],"patina",0,"crust" if n else "brine")]
        for lo,hi in [([0,3,0],[16,5,1]),([0,3,15],[16,5,16]),([0,3,1],[1,5,15]),([15,3,1],[16,5,15])]:
            tray.append(a.metal(lo,hi))
        if n==2:
            for x,z,w,h,angle in [(8,8,4,8,0),(5,7,3,5,22.5),(11,9,3,6,-22.5),(8,11,3,4,0),(4,12,2,2,0),(12,4,2,3,-22.5)]:
                lo=[x-w/2,3,z-w/2]
                prism=a.metal(lo,[x+w/2,3+h,z+w/2],"salt")
                tip=a.metal([lo[0]+.5,3+h,lo[2]+.5],[x+w/2-.5,4+h,z+w/2-.5],"salt")
                for part in (prism,tip):tray.append(a.tilt(part,"z",angle,[x,3,z]) if angle else part)
        a.instrument("salt_pan_"+str(n),tray)
    kit.state("salt_pan",{f"crust={n}":kit.ref("salt_pan_"+str(n)) for n in range(3)})
    kit.item("salt_pan","salt_pan_2")

    # Fold lines bend under the rope. Small nested bands on the cut end
    # make the cargo read as rolled cloth even from the opposite berth.
    cloth=Image.new("RGB",(16,16))
    for y in range(16):
        for x in range(16):
            tone=[5,4,3,3,4,2,1,3][(y+(x//6 if x>5 else 0))%8]
            v=night[tone]
            if x in (3,11):v=gold[5+y%2]
            if x in (4,12):v=gold[2]
            if x in (5,13):v=night[1]
            cloth.putpixel((x,y),v)
    texture("silk",cloth)
    end=Image.new("RGB",(16,16),night[1])
    for x in (0,6,12):
        if x+5<16:paint(end,x,0,"45543 32213 31413 33211 21111",night)
    texture("spool",end)
    bale=[a.metal([0,0,1],[16,2,15],"patina")]
    for y,z in [(2,2),(2,9),(7,5.5)]:
        roll=box([1,y,z],[15,y+5,z+5],("silk",0,0))
        for f in ("east","west"):roll["faces"][f]=dict(texture="#spool",uv=[0,0,5,5])
        bale.append(roll)
    a.instrument("ferry_bale",bale)
    kit.state("ferry_bale",{"":kit.ref("ferry_bale")})
    kit.item("ferry_bale")
    for fixed in (False,True):
        key="fringe_"+("whole" if fixed else "torn")
        im=Image.new("RGBA",(16,16))
        for x,h in enumerate(([12,13,14,14,13,12,11,11]*2 if fixed else [13,12,9,10,8,6,5,7,4,4,6,7,6,8,11,12])):
            for y in range(h):
                fold=[3,4,5,4,3,2,2,1][(x+(y//7 if x<8 else -y//7))%8]
                col=night[fold]
                if y==0:col=gold[2]
                if y==1:col=gold[5]
                if fixed and h-y in (1,3):col=gold[fold+1]
                if not fixed and h-y==1:col=night[5]
                if fixed and y==5+abs(x%8-3):col=jade[6]
                im.putpixel((x,y),col)
            if fixed and x in (2,3,10,11):
                im.putpixel((x,14),gold[4])
                im.putpixel((x,15),gold[6])
        texture(key,im)
        a.instrument(key,[box([0,0,7],[16,16,9],(key,0,0),("rim",0,0))])
    kit.state("quay_fringe",{"mended=false":kit.ref("fringe_torn"),"mended=true":kit.ref("fringe_whole")})
    kit.item("quay_fringe","fringe_whole")

    # A cutaway bell faces the audience. Its throat is recessed, with a
    # hot inner reflection only while the cylinder is turning.
    for playing in (False,True):
        key="horn_"+("song" if playing else "quiet")
        bell=Image.new("RGB",(16,16),gold[1])
        for y in range(12):
            for x in range(12):
                r=max(abs(x-5.5),abs(y-5.5))
                v=int(r)+(x<y)
                bell.putpixel((x,y),gold[min(7,v)] if r>=2 else (jade[6] if playing else night[0]))
        paint(bell,1,6,"77. .76 ..5",gold)
        texture(key,bell)
        pieces=[a.metal([1,0,1],[15,2,15],"lapis"),a.metal([2,2,2],[14,4,14],"rim"),
                a.metal([4,4,3],[7,10,6],"patina"),a.metal([5,9,3],[9,11,7]),
                a.metal([5,7,5],[11,13,8],"patina"),a.metal([3,5,8],[13,15,10])]
        pieces[-1]["faces"]["south"]=dict(texture="#"+key,uv=[1,1,11,11])
        for lo,hi in [([2,5,10],[3,15,12]),([13,5,10],[14,15,12]),([3,15,10],[13,16,12]),([3,4,10],[13,5,12])]:
            pieces.append(a.metal(lo,hi))
        pieces.extend([a.metal([8,4,2],[13,6,5],"silver"),a.metal([14,2,7],[16,3,8]),a.metal([15,2,7],[16,5,8],"patina")])
        a.instrument(key,pieces)
    kit.state("theatre_horn",{f"bar={i}":kit.ref("horn_song" if i else "horn_quiet") for i in range(13)})
    kit.item("theatre_horn","horn_quiet")
    return {"item.jugcraft.rose_salt":"Rose Salt","item.jugcraft.ferry_silk":"Salvaged Ferry Silk"}
