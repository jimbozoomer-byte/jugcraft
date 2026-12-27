"""Hand-authored pixel maps and UVs for Martian agriculture. OpenAI Codex (GPT-6)."""
from PIL import Image,ImageDraw
from martian_art import colors,store,BLUE,RED,CREAM,GOLD,BROWN,INK,swatch
from lunar_masonry import model

JADE=colors("132832 17403c 15564b 216f58 37875c 65aa5b a3cc5f e6ee85")
FIG=colors("501934 732343 9e2752 c63161 e84569 ff7075 ffab80 ffdd9d")
WHEAT=colors("532734 77402c 9e5429 c07632 d99748 f1b55d f8d78a fff0bd")
TAN=colors("48313a 614040 795344 a56e4c c88e60 d8ab72 ebc88f ffe7b4")


def paint(im,x,y,rows,p):
    for j,row in enumerate(rows.split()):
        for i,v in enumerate(row):
            if v!=".":im.putpixel((x+i,y+j),p[int(v)]+(255,))


def box(lo,hi,side,top=None,base=None):
    # Each binding names a map and pixel origin. Paint the end grain separately.
    x,y,z=lo
    a,b,c=hi
    faces={}
    for face,w,h,spec in [("up",a-x,c-z,top or side),("down",a-x,c-z,base or top or side),
                           ("north",a-x,b-y,side),("south",a-x,b-y,side),
                           ("east",c-z,b-y,side),("west",c-z,b-y,side)]:
        name,u,v=spec
        faces[face]=dict(texture="#"+name,uv=[u,v,u+w,v+h])
    return {"from":lo,"to":hi,"faces":faces}


def icon(key,rows,pal):
    im=Image.new("RGBA",(16,16))
    for y,row in enumerate(rows):
        for x,c in enumerate(row):
            if c!=".":im.putpixel((x,y),pal[c]+(255,))
    store(key,im,"item")


def icons():
    pal={str(i):v for i,v in enumerate(FIG)}|dict(zip("abcdefgh",JADE))
    icon("helix_fig",[
        ".........b......","......ce.eb.....",".....cefbdb.....","......bbdbbe....",
        "....112221bb....","...125654321....","..12576534321...",".1256543434321..",
        ".1465434344321..",".1454343443210..",".134343443210...",
        ".02343443210....","..012332110.....","...011210.......",".....000........"],pal)
    pal={str(i):v for i,v in enumerate(WHEAT)}|dict(zip("abcdefgh",JADE))
    icon("reed_grain",[
        "...........1....","...........51...","........1.1751..",".....1..511531..",
        ".....51.75131...","....17513511....","..1..35131.451..","..51...21.7631..",
        ".1751.41.431....","..351.3.e..1....","....1d3ef.451...","..c.ef31.7631...",
        "...dfc113431....","..cfb...11......",".bc............."],pal)


def channels():
    for wet in (False,True):
        k="wet" if wet else "dry"
        im=swatch(BLUE if wet else TAN,k,"plaster").convert("RGBA")
        if wet:
            for x,y in [(1,4),(8,10),(5,1),(0,14),(11,6)]:
                paint(im,x,y,".67. 65.6",BLUE)
        else:
            paint(im,3,3,"12... .12.. ..1.. .2.12 ..5..",TAN)
            paint(im,9,10,"..2. 2112 .2.. .15.",TAN)
        store("canal_bed_"+k,im)
        panel=swatch(BLUE,51,"rock").convert("RGBA")
        d=ImageDraw.Draw(panel)
        for n,c in enumerate((BROWN[1],GOLD[4],BLUE[1],BLUE[3])):
            d.rectangle((n,n,15-n,15-n),outline=c)
        paint(panel,4,4,"...77... ..7766.. .776655. 76655554 66555554 .555544. ..4443.. ...33...",BLUE if wet else TAN)
        store("sluice_face_"+k,panel)
        model("canal_sluice_"+k,dict(face="sluice_face_"+k,metal="sluice_bronze",particle="sluice_face_"+k),
            [box((0,0,0),(16,16,16),("face",0,0)),
             box((6,16,6),(10,17,10),("metal",0,7)),
             box((2,17,7),(14,18,9),("metal",0,0),("metal",0,3))] if not wet else
            [box((0,0,0),(16,16,16),("face",0,0)),
             box((6,16,6),(10,17,10),("metal",0,7)),
             box((7,17,2),(9,18,14),("metal",0,0),("metal",13,0))])
    im=swatch(GOLD,61,"salt").convert("RGBA")
    paint(im,0,0,"655443343456 233211112332 ... 766655555667 344433333444",GOLD)
    paint(im,0,7,"3243 2132",BROWN)
    store("sluice_bronze",im)


def plants():
    im=Image.new("RGBA",(16,16),JADE[3]+(255,))
    for x in range(16):
        for y in range(16):
            i=[2,5,4,3,5,3][x%6]+(1 if y<2 else -1 if y>12 else 0)
            im.putpixel((x,y),JADE[i]+(255,))
            if (x+3*y)%11==0:im.putpixel((x,y),JADE[7 if y<8 else 6]+(255,))
    paint(im,7,0,"345543 456654 565565 565565 456654 345543",JADE)
    store("spiral_ribs",im)
    im=Image.new("RGBA",(16,16),FIG[3]+(255,))
    paint(im,0,0,"4765 6543 5432 4321",FIG)
    paint(im,5,0,"4554 5775 5765 4554",FIG)
    paint(im,0,6,"5654 4543 3322",GOLD)
    store("helix_blossom",im)
    for age in range(4):
        parts=[]
        def pad(x,y,z,a,b,c):
            parts.append(box((x,y,z),(a,b,c),("stem",0,14-b+y),("stem",7,0)))
        if age==0:
            pad(6,0,6,10,5,10)
            pad(9,2,7,12,6,10)
        elif age==1:
            pad(6,0,6,10,8,10)
            pad(3,5,7,6,11,10)
            pad(9,3,10,12,7,12)
        else:
            # A tall crook curls back in on itself. Keep the hole open in silhouette.
            pad(5,0,6,10,6,11)
            pad(2,3,6,5,12,10)
            pad(3,12,6,9,13,10)
            pad(9,10,6,12,13,10)
            pad(7,8,6,12,10,10)
            pad(10,2,8,14,7,11)
            pad(6,2,3,9,8,6)
            for x,y,z in [(10,7,8),(5,13,6),(6,8,3)]:
                h=3 if age==3 else 1
                parts.append(box((x,y,z),(x+3,y+h,z+3),("fruit",0,0 if age==3 else 6),
                                 ("fruit",5,0) if age==3 else ("fruit",0,6)))
        model("spiral_cactus_"+str(age),dict(stem="spiral_ribs",fruit="helix_blossom",particle="spiral_ribs"),parts)

    im=Image.new("RGBA",(16,16),JADE[2]+(255,))
    for y in range(16):
        paint(im,0,y,"65" if y in (3,9) else "13" if y in (4,10) else "54" if y<11 else "43",JADE)
    paint(im,2,0,"71 13",WHEAT)
    paint(im,4,0,"545 767 454 676 343",WHEAT)
    paint(im,8,0,"434 656 343 565 232",JADE)
    paint(im,12,0,"544 654 554 444 443 343 343 333",JADE)
    store("reed_pipes",im)
    for age in range(4):
        parts=[]
        for i,(x,z,h) in enumerate([(4,6,10),(7,9,12),(10,5,8),(9,11,9),(6,4,7)]):
            if age==0 and i>2:break
            y=max(2,h-(9,5,0,0)[age])
            parts.append(box((x,0,z),(x+2,y,z+2),("reed",0,16-y),("reed",2,0)))
            if age>=2 and i<3:
                parts.append(box((x-.5,y,z-.5),(x+2.5,y+4,z+2.5),("reed",4 if age==3 else 8,0)))
        if age:
            for x,z,h in [(3,9,6),(11,8,5),(7,3,4),(6,11,5)]:
                parts.append(box((x,0,z),(x+2,h,z+1),("reed",12,0)))
        model("singing_reed_"+str(age),dict(reed="reed_pipes",particle="reed_pipes"),parts)


def bread():
    # Indigo slipware, two offset flatbreads and a cut fig. The dark blisters,
    # toasted rim and sesame marks follow each loaf individually across the top.
    plate=swatch(BLUE,43,"salt").convert("RGBA")
    d=ImageDraw.Draw(plate)
    for inset,c in enumerate([BLUE[1],GOLD[5],CREAM[6],BLUE[2]]):
        d.rectangle((inset,inset,13-inset,13-inset),outline=c)
    paint(plate,0,14,"76667666766676 23222322232223",BLUE)
    store("canal_dish",plate)
    for i in range(2):
        im=swatch(WHEAT,241+i,"plaster").convert("RGBA")
        for y in range(9):
            for x in range(9):
                if min(x,8-x)+min(y,8-y)<=2 or min(x,y,8-x,8-y)==0:
                    im.putpixel((x,y),WHEAT[3+(x+y)%2]+(255,))
        for x,y in ([(1,3),(4,2),(5,6)] if i else [(3,1),(2,5),(6,4)]):
            paint(im,x,y,".23 216 55.",WHEAT)
        for x,y in [(2,2),(7,3),(4,5),(2,7),(6,1)]:paint(im,x,y,"7",WHEAT)
        paint(im,0,10,"544565455 332233232",WHEAT)
        if i:
            paint(im,1,10+3,"464 757 454",FIG)
            paint(im,5,13,"765 655 543",FIG)
            paint(im,9,13,"564 433 322",JADE)
        store("reed_loaf_"+str(i),im)
    parts=[]
    def roundish(x,y,z,w,h,cut,tex,v):
        for l,t,r,b in [(cut,0,w-cut,cut),(0,cut,w,w-cut),(cut,w-cut,w-cut,w)]:
            parts.append(box((x+l,y,z+t),(x+r,y+h,z+b),(tex,0,v),(tex,l,t)))
    roundish(1,0,1,14,2,2,"dish",14)
    roundish(2,2,3,9,1,2,"lower",10)
    roundish(5,3,4,9,2,2,"upper",10)
    parts.append(box((3,3,6),(5,5,9),("upper",5,13),("upper",1,13)))
    parts.append(box((6,5,8),(9,6,10),("upper",5,13),("upper",1,13)))
    parts.append(box((8,5,7),(10,6,8),("upper",9,13)))
    model("reed_flatbread",dict(dish="canal_dish",lower="reed_loaf_0",upper="reed_loaf_1",particle="reed_loaf_0"),parts)


def generate():
    icons()
    channels()
    plants()
    bread()
