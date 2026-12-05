"""Millworks. Patterned stone courses, board-formed cement, kiln brick and structural steel.
The hardware shares the steel, enamel and ochre trim of the machine meters.
"""
from PIL import Image, ImageDraw
from home_art import box as q, panel
from blush_art import bar as b, disk
from tideworks import beam
from railway_station import letters
from yard_surfaces import flat, rgb, tint
from builders_yard import Piece, oriented, page

PREFIX="millworks_"
FEATURE="machines"
COUNT=120
CUSTOM={"cast","ties","aggregate","flute","steel","rib","tread","glazed"}
STONE={
    "granite":("Mill Granite Setts","a06f64","paver","polished_granite gravel andesite",True),
    "greenstone":("Mill Greenstone","668076","stone","tuff moss_block polished_andesite",True),
    "gneiss":("Quarry Gneiss","54535d","flint","deepslate cobblestone tuff",True),
    "chalkstone":("Quarry White Ashlar","c9c4ae","ashlar","calcite diorite stone",True),
    "board_cast":("Board Formed Cement","969389","cast","@cement gravel spruce_planks",True),
    "tie_cast":("Tie Hole Concrete","aca99f","ties","@concrete @concrete iron_nugget",True),
    "aggregate":("Exposed Aggregate","87877f","aggregate","@cement gravel flint",True),
    "fluted":("Fluted Precast Cement","c6bbab","flute","@cement sand quartz",True),
    "paving":("Yard Concrete Pavers","85868a","paver","@concrete stone_slab gravel",True),
    "kiln":("Kiln Red Brick","a54d38","brick","bricks brick red_dye",True),
    "buff":("Buff Mill Brick","c49960","brick","bricks sandstone yellow_dye",True),
    "clinker":("Black Clinker Brick","463740","brick","bricks charcoal black_dye",True),
    "ivory":("Ivory Glazed Brick","dbd5be","glazed","bricks glass white_dye",True),
    "jade":("Bottle Green Glazed Brick","31766c","glazed","bricks glass green_dye",True),
    "tread":("Steel Diamond Tread","535e64","tread","@steel_plate iron_nugget gravel",True),
    "plate":("Riveted Boiler Plate","656f76","steel","@steel_plate iron_nugget stone",True),
    "siding":("Corrugated Steel","557386","rib","@steel_plate light_blue_dye iron_nugget",True),
    "oxide":("Oxide Primer Steel","994634","steel","@steel_plate red_dye iron_nugget",True),
}
I,N,U,V,O,Y,R,B,G,J,M,L,P,K,W,H=[PREFIX+t for t in
    "iron night edge steel orange ochre red blue green jade mint light pearl black worktop paper".split()]
PAINT="414d58 243038 a1b0ac 64717a df6733 f3b63f c54031 37648a 46ad74 246360 8cae9c fff2bc e1dbbd 151d25 ad7544 f8eacb".split()

def surface(k,col,style):
    from yard_surfaces import masonry
    c=rgb(col)
    if style=="glazed":
        im=masonry(k,col,"brick")
        for y in range(32):
            for x in range(32):
                v=im.getpixel((x,y))
                if v==tint(c,25):im.putpixel((x,y),tint(c,-44))
                elif y%4==1 and (x+y//4*3)%11 in (2,3):im.putpixel((x,y),tint(c,35))
        return im
    im=Image.new("RGB",(32,32),c)
    d=ImageDraw.Draw(im)
    if style in ("rib","flute"):
        for x in range(32):
            t=([14,29,5,0,-11,-34,-19,3] if style=="rib" else [10,18,-8,-29])[x%(8 if style=="rib" else 4)]
            d.line((x,0,x,31),fill=tint(c,t))
        if style=="rib":
            for y in (0,16):
                d.line((0,y,31,y),fill=tint(c,-30))
                for x in range(1,32,8):d.point((x,y),fill=tint(c,29))
    if style=="cast":
        for j in range(4):
            y=8*j
            d.rectangle((0,y,31,y+7),fill=tint(c,[-3,6,0,-6][j]))
            d.line((0,y,31,y),fill=tint(c,-20))
            x=[5,24,12,30][j]
            d.line((x,y,x,y+7),fill=tint(c,-18))
            for dy,w in ((1,6),(4,11),(6,3)):
                for i in range(w):im.putpixel(((x+6+dy+i)%32,y+dy),tint(c,8 if dy!=4 else -9))
    if style in ("ties","steel"):
        for x in (0,16):
            for y in (0,16):
                d.rectangle((x,y,x+15,y+15),fill=tint(c,(x-y)//3))
                d.line((x,y+15,x+15,y+15,x+15,y),fill=tint(c,-37))
                d.line((x,y+14,x,y,x+14,y),fill=tint(c,16))
                for a,b0 in ((3,3),(11,11),(11,3),(3,11)):
                    if style=="ties" and (a+b0)%3==1:continue
                    u,v=x+a,y+b0
                    d.rectangle((u,v,u+1,v+1),fill=tint(c,28 if style=="steel" else -44))
                    d.line((u+1,v,u+1,v+1,u,v+1),fill=tint(c,-36 if style=="steel" else 17))
                d.line((x+5,y+6,x+7,y+6),fill=tint(c,8))
    if style=="aggregate":
        for x,y,w,a in [(1,2,2,13),(8,4,3,-12),(13,0,1,24),(14,10,1,-20),(2,11,3,19),(7,8,1,25),
                         (4,6,1,-21),(11,14,2,-13),(9,10,2,11),(4,14,1,-9)]:
            for u,v in ((0,0),(16,0),(0,16),(16,16)):
                d.rectangle((x+u,y+v,x+u+w-1,y+v+(w==3)),fill=tint(c,a))
    if style=="tread":
        for y in range(0,32,4):
            for x in range(0,32,4):
                a=1 if (x+y)%8==0 else -1
                d.line((x+1-a,y+2,x+1+a,y),fill=tint(c,33))
                d.line((x+1-a,y+3,x+1+a,y+1),fill=tint(c,-29))
    return im

def plan():
    im=Image.new("RGB",(32,32),"#305578")
    d=ImageDraw.Draw(im)
    for i in range(2,31,4):
        d.line((i,1,i,30),fill="#3a6886")
        d.line((1,i,30,i),fill="#3a6886")
    t="#e0e8d9"
    d.rectangle((1,1,30,30),outline=t)
    d.line([(5,20),(5,11),(11,7),(11,11),(17,7),(17,11),(23,7),(23,20),(5,20)],fill=t)
    for x in (7,13,19):d.rectangle((x,14,x+2,17),outline=t)
    d.line((4,23,25,23),fill=t)
    d.line((5,22,5,24),fill=t)
    d.line((24,22,24,24),fill=t)
    d.rectangle((17,26,30,30),outline=t)
    return im

def dial(n):
    import math
    im=Image.new("RGB",(32,32),"#f4ead1")
    d=ImageDraw.Draw(im)
    for i in range(11):
        a=math.pi*i/10
        x,y=16-13*math.cos(a),20-13*math.sin(a)
        d.line((x,y,16-10*math.cos(a),20-10*math.sin(a)),fill="#243038" if i<9 else "#bd3526",width=2)
    if n<0:
        d.line((10,16,21,16),fill="#4e5052",width=2)
    else:
        a=math.pi*n/15
        d.line((16,20,16-11*math.cos(a),20-11*math.sin(a)),fill="#c52a25",width=2)
        d.rectangle((15,19,17,21),fill="#243038")
    return im

def textures():
    out={k:flat(v) for k,v in zip((I,N,U,V,O,Y,R,B,G,J,M,L,P,K,W,H),PAINT,strict=True)}
    out[PREFIX+"plan"]=plan()
    for n in range(-1,16):out[PREFIX+"meter_"+str(n)]=dial(n)
    for name,txt in (("clock","TIME"),("energy","JE"),("tank","MB"),("stock","STOCK"),("shift","SHIFT")):
        im=Image.new("RGB",(32,32),"#243038")
        letters(ImageDraw.Draw(im),16,8,txt,rgb("fff2bc"),2 if len(txt)<4 else 1)
        out[PREFIX+"legend_"+name]=im.crop((0,6,32,20)) .resize((32,32),Image.Resampling.NEAREST)
    for s,k in ((1,"left"),(-1,"right")):
        im=Image.new("RGB",(16,16))
        for x in range(16):
            for y in range(16):im.putpixel((x,y),rgb("e6a62c" if (x+s*y)%16<8 else "2b3032"))
        out[PREFIX+k+"_stripe"]=im
    im=Image.new("RGB",(32,32),"#e9dfbe")
    d=ImageDraw.Draw(im)
    for x,y in ((15,2),(15,28),(2,15),(28,15),(6,6),(6,24),(24,6),(24,24)):
        d.rectangle((x,y,x+1,y+1),fill="#243038")
    d.line((10,10,16,16,25,10),fill="#243038",width=2)
    d.line((16,16,16,25),fill="#a52e2a")
    out[PREFIX+"clock_face"]=im
    return out

def bolt(x,y,z):
    return b(x,y-.44,z,.88,.88,.36,U)

def girder(vertical):
    if vertical:
        return [q(2,0,2,14,16,4,I),q(2,0,12,14,16,14,I),q(7,0,4,9,16,12,V),
                q(2,0,1.8,3,16,2,U),q(13,0,14,14,16,14.2,U)]
    return [q(0,1,2,16,3,14,I),q(0,13,2,16,15,14,I),q(0,3,7,16,13,9,V),
            q(0,14,1.8,16,15,2,U),q(0,2,14,16,3,14.2,U)]

def shoe():
    p=[b(8,0,8,16,2,16,V),b(8,2,8,13,5,12,I),b(8,7,8,13,1,13,U)]
    for x in (3,13):
        for z in (4,12):p.append(b(x,8,z,1,1,1,U))
    for x in (3,13):
        for z in (1.9,14.1):p.append(bolt(x,4,z))
    return p+[dict(part,**{"from":[part["from"][0],8,part["from"][2]]}) for part in girder(True)]

def truss(a):
    p=[b(8,y,8,16,1.5,4,I) for y in (0,14.5)]
    for sign in ((-1,1) if a==0 else (a,)):
        p.append(beam(8,8,8,1.45,19.6,2,V,"z",45*sign))
    for x in (1.2,14.8):
        for y in (1.2,14.8):
            p.extend([b(x,y-1.2,8,2.4,2.4,4.3,I),bolt(x,y,5.78),bolt(x,y,10.22)])
    if a==0:p.extend([b(8,6.5,8,3,3,2.6,I),bolt(8,8,6.6),bolt(8,8,9.4)])
    return p

def knee(s):
    p=[b(8+7*s,0,8,2,14,5,I),b(8,14,8,16,2,6,I),beam(8,8,8,1.8,18,3,V,"z",45*s)]
    for x,y in ((8+7*s,2),(8+7*s,11),(8-5*s,15)):
        for side in (-1,1):p.append(bolt(x,y,8+side*(3 if y==15 else 2.55)))
    return p

def pier(k):
    c=PREFIX+"board_cast"
    if k=="base":return [b(8,0,8,16,4,16,PREFIX+"tie_cast"),b(8,4,8,14,3,14,c),b(8,7,8,12,9,12,c)]
    if k=="cap":return [b(8,0,8,12,8,12,c),b(8,8,8,14,4,14,c),b(8,12,8,16,4,16,PREFIX+"tie_cast")]
    if k=="pier":return [b(8,0,8,14,16,14,PREFIX+"kiln"),b(8,0,8,11,16,16,PREFIX+"kiln")]
    return [b(8,0,8,12,16,12,c)]

def brick_arch(s):
    t=PREFIX+"kiln"
    if s==0:return [b(8,12,8,16,4,16,t),b(8,8,8,5,8,16,PREFIX+"chalkstone"),b(8,9,8,5.4,6,16,P)]
    p=[]
    for y,h,w in ((0,4,2),(4,3,4),(7,2,6),(9,2,10),(11,1,14),(12,4,16)):
        p.append(b(8+s*(8-w/2),y,8,w,h,16,t))
        x=8+s*(8-w+1)
        p.append(b(x,y,.2,2,h,.4,PREFIX+"buff"))
    return p

def cornice():
    return [q(0,0,8,16,9,16,PREFIX+"kiln"),q(0,9,4,16,13,16,PREFIX+"buff"),
            q(0,13,2,16,16,16,PREFIX+"chalkstone")]+[b(x,6,6,2,3,4,PREFIX+"buff") for x in (2,6,10,14)]

def pane(k):
    # Thin reflections leave the bays actually see-through. The continuous glass collision is separate.
    t={"sash":N,"verdigris":J,"cream":P}[k]
    p=[b(8,0,8,1,16,1.5,t),b(8,7.5,8,16,1,1.65,t)]
    for x,y in ((4.6,10.5),(11,3)):
        for i in range(3):p.append(b(x-i*.6,y+i*.6,8,.64,.64,.14,U if k!="cream" else P))
    return p

def edge(k,d):
    t={"sash":N,"verdigris":J,"cream":P}[k]
    if d in ("up","down"):return [b(8,14.75 if d=="up" else 0,8,16,1.25,3,t)]
    return [b(15.37 if d=="clockwise" else .63,0,8,1.25,16,2.9,t)]

def vent(tilt=False):
    p=[b(8,y,8,16,1.3,5,I) for y in (0,14.7)]+[b(x,1.3,8,1.3,13.4,5,I) for x in (.65,15.35)]
    if tilt:
        for x in (1.8,8,14.2):p.append(beam(x,8,5.5,1,13.6,1,J,"x",22.5))
        return p+[b(8,1.3,3.1,13,1,1,J),b(8,7.6,5.5,13,.8,1,J),
                  b(8,14,8,13,1,1,J)]
    return p+[beam(8,y,8,13.5,.7,5,V,"x",22.5) for y in (3,6.25,9.5,12.75)]

def fan():
    p=[b(8,0,9,16,16,3,I),b(8,1,7,14,14,1,K),b(8,6,5,4,4,3,Y)]
    for a in (0,45,90,135):p.append(beam(8,8,5.9,1.55,12,.8,V,"z",a))
    for x in range(2,16,3):p.append(b(x,.5,3.45,.35,15,.35,U))
    for y in (.5,15):p.append(b(8,y,5,16,.5,4,I))
    return p

def saw():
    p=[b(8,0,8,16,1,16,I),b(8,1,14.8,16,14,1.3,N)]
    for i in range(7):p.append(b(8,1+2*i,1+i*2,16,2,2.1,PREFIX+"siding"))
    for x in (1,8,15):p.append(b(x,1,14,1,14,2,V))
    return p+[b(8,15,14.5,16,1,3,U)]

def gutter():
    return [q(0,5,8,16,6,16,V),q(0,6,8,16,10,9,I),q(0,6,15,16,10,16,I),
            b(8,4,12,1,1,8,B),b(8,5,7.8,1,5,.5,B)]

def deck():
    p=[b(8,13,z,16,3,1.2,I) for z in (.6,15.4)]
    return p+[b(x,14.6,8,1,1.4,13.6,V) for x in range(1,16,2)]+[b(8,13.6,8,16,1,1,N)]

def handrail(l=False,r=False):
    p=[b(8,0,8,16,2,1.1,Y),b(8,7,8,16,.8,1,I),b(8,14.7,8,16,1.3,1.4,Y)]
    for x in ([15.25] if l else [] )+([.75] if r else [])+[8]:
        p.extend([b(x,0,8,1,15,1,I),b(x,0,8,1.5,1,3,V)])
    return p

def shutter(top,opened):
    if opened:return [b(8,14,8,16,2,5,I),b(8,14,8,16,.45,5.3,Y)] if top else []
    p=[b(8,0,8,16,16,2,V)]
    for y in range(0,16,4):p.extend([b(8,y,8,16,.7,2.75,I),b(8,y+.7,8,16,.25,2.85,U)])
    if top:p.extend([b(8,13,8,16,3,4,I),b(8,13,8,16,.5,4.2,Y)])
    return p

def bollard():
    return disk(8,0,8,4.5,1,I)+sum((disk(8,y,8,2.4,h,t) for y,h,t in
        [(1,5,Y),(6,2,I),(8,2,Y),(10,2,I),(12,2,Y)]),[])+disk(8,14,8,1.9,.5,Y)

def stripe(s):
    return [q(0,0,0,16,16,16,PREFIX+("left_stripe" if s>0 else "right_stripe"),cull=True)]

def drain():
    return [q(0,0,0,16,14,16,N),b(8,14,8,16,.7,16,K)]+[b(x,14.7,8,1,1.3,16,V) for x in range(1,16,2)]+[
        b(8,14.7,z,16,1.3,1,I) for z in (.5,15.5)]

def lamp(pendant):
    p=[b(8,12,8,8,1.2,8,I),b(8,11,8,9,1,9,J),b(8,4,8,5.5,7,5.5,L,glow=15),
       b(8,3.4,8,6.7,.6,6.7,N)]
    if pendant:p.extend([b(8,13.2,8,.8,2.3,.8,I),b(8,15.5,8,4,.5,4,V)])
    else:p.extend([b(8,7,15,4,8,2,J),b(8,13.2,11,1.5,1.5,7,I)])
    for dx in (-3,3):
        for dz in (-3,3):p.append(b(8+dx,4,8+dz,.4,7,.4,N))
    return p

def beacon(k,on):
    t={"red":R,"amber":Y,"green":G}[k]
    p=disk(8,0,8,5,1,V)+disk(8,1,8,4,2,I)
    for part in disk(8,3,8,3.25,5,t)+disk(8,8,8,2.3,1,t):
        if on:part["light_emission"]=15
        p.append(part)
    if on:
        for z in (5.98,10.02):p.append(b(8,5,z,4,2,2.6,L,glow=15))
    else:
        for y in (3.6,6.6):p+=disk(8,y,8,3.3,.5,N)
    return p

def meter(k,n):
    face=PREFIX+"meter_"+str(n)
    p=[b(8,1,13.5,14,14,5,I),b(8,4,10.8,12,10,1,N),b(8,4.6,10.18,11,8.8,.4,panel(P,"north",face)),
       b(8,1.4,10.8,7,2.45,.45,panel(N,"north",PREFIX+"legend_"+k)),
       b(3,2,10.8,1.3,1.3,.42,R if n<0 else G,glow=6)]
    return p+[bolt(x,y,10.91) for x in (1.8,14.2) for y in (2,14)]

def locker(drawers,opened=False):
    t=I if drawers else J
    p=[q(.4,0,1,15.6,16,16,t),q(1,1,.89,15,15,1,K)]
    if opened:
        return p+[b(8,y,.72,13,.45,.5,U) for y in (4,8,12)]+[
            b(8,2,.54,9,1,.42,O),b(6,9,.54,4,2,.42,M),b(9,5,.54,6,1.2,.42,W)]
    if drawers:
        for y in (1,4.5,8,11.5):
            p.extend([b(8,y,.75,13.6,3.2,.32,V),b(8,y+1.7,.36,5,.5,.55,U)])
    else:
        for x in (4.5,11.5):
            p.append(b(x,1,.73,6.6,14,.35,J))
            for y in (11,12,13):p.append(b(x,y,.52,4,.35,.15,K))
            p.append(b(x,9.4,.52,3,1,.15,P))
            p.append(b(8+(1 if x>8 else -1),6,.36,.6,2,.54,U))
    return p

def bench(l=False,r=False):
    p=[b(8,14,8,16,2,16,W),b(8,12.5,8,16,1.5,13,J),b(8,3,14,16,1,1,V)]
    for x,skip in ((15,l),(1,r)):
        if skip:continue
        for z in (2,14):p.append(b(x,0,z,1.65,13,1.65,J))
        p.append(b(x,3,8,1.7,1,12,V))
    return p

def drawing():
    return [b(8,0,8,15,.7,12,W),b(8,.7,8,12,.22,10,panel(B,"up",PREFIX+"plan")),
            b(14.7,.7,8,.4,.45,9,Y),b(3,.7,14,.8,1,2,N)]

def clock():
    return [b(8,0,13,12,15,6,J),b(8,5,9.7,10,9,.75,panel(P,"north",PREFIX+"clock_face")),
            b(8,1.8,9.7,8,2,.7,panel(I,"north",PREFIX+"legend_clock")),b(8,0,8,11,1,5,I),b(8,1,8,5,1,.4,H)]

def shift():
    return [b(8,2,15,10,12,2,I),b(8,3,12,10,10,4,R),b(8,2,12,6,12,4,R),
            b(8,5,9.7,6,5,.7,panel(N,"north",PREFIX+"legend_shift")),b(8,1,10,1.8,1.8,2,U),b(8,1,12,.6,.6,4,I)]

def clipboard():
    p=[b(8,1,15.3,10,14,1,W),b(8,2,14.7,8,11,.22,H),b(8,12,14.5,4,2,.38,V)]
    for i in range(4):p.extend([b(8.6,10-i*2,14.53,4,.2,.15,I),b(5.5,9.8-i*2,14.53,.7,.7,.15,G if i<3 else O)])
    return p

def spool():
    p=[b(8,0,8,5,5,6,W)]
    for x in (3.2,12.8):
        p.extend([b(x,1,8,1,12,9,W),b(x,2.5,8,1,9,12,W),b(x,6,8,1.3,2,2,K)])
    p.append(b(8,3,8,9,8,8,I))
    for i in range(7):
        x=4.1+1.3*i
        p.extend([b(x,3.8,8,.97,6.4,9,"bronze"),b(x,2.5,8,.97,9,6.4,"bronze")])
    return p

def pieces():
    for k,title,recipe,make,boxes in [
        ("column","Steel H Column","$plate iron_bars",lambda:girder(True),((2,0,2,14,16,4),(2,0,12,14,16,14),(7,0,4,9,16,12))),
        ("beam","Steel I Beam","$plate iron_nugget",lambda:girder(False),((0,1,2,16,3,14),(0,13,2,16,15,14),(0,3,7,16,13,9))),
        ("shoe","Bolted Column Shoe","$column iron_nugget",shoe,()),
        ("truss","Cross Braced Truss","$beam iron_bars",lambda:truss(0),()),
        ("rising","Rising Steel Truss","$beam stick",lambda:truss(-1),()),
        ("falling","Falling Steel Truss","$beam iron_nugget",lambda:truss(1),()),
        ("left_knee","Left Beam Bracket","$column stick",lambda:knee(1),()),
        ("right_knee","Right Beam Bracket","$column flint",lambda:knee(-1),()),
    ]:yield Piece(k,title,recipe,"prop",make,"metal",2 if k in ("column","beam") else 1,boxes)
    for k,title,extra in [("base","Footing","gravel"),("post","Column","stone"),("cap","Capital","stone_slab")]:
        yield Piece(k,"Cast Concrete "+title,"$board_cast "+extra,"prop",lambda k=k:pier(k))
    yield Piece("pier","Mill Brick Pier","$kiln brick","prop",lambda:pier("pier"))
    for s,k,title,extra in ((1,"left","Left Spring","brick_slab"),(-1,"right","Right Spring","brick_stairs"),(0,"centre","Crown","$chalkstone")):
        boxes=((0,12,0,16,16,16),(5,8,0,11,12,16)) if s==0 else tuple(
            (16-w if s>0 else 0,y,0,16 if s>0 else w,y+h,16)
            for y,h,w in ((0,4,2),(4,3,4),(7,2,6),(9,2,10),(11,1,14),(12,4,16)))
        yield Piece("arch_"+k,"Mill Arch · "+title,"$kiln "+extra,"prop",lambda s=s:brick_arch(s),boxes=boxes)
    yield Piece("cornice","Dentil Brick Cornice","$kiln $buff $chalkstone","prop",cornice,count=3)
    for k,title,dye in (("sash","Iron","black"),("verdigris","Green","green"),("cream","Cream","white")):
        yield Piece(k,title+" Factory Sash","$plate glass_pane "+dye+"_dye","window",lambda k=k:window(k),"metal",4,
                    ((0,0,6.5,16,16,9.5),))
    for k,title,recipe,make in [
        ("transom","Tilted Clerestory","$verdigris iron_nugget",lambda:vent(True)),
        ("vent","Steel Louver","$siding iron_ingot",vent),
        ("extractor","Extractor Grille","$vent iron_bars yellow_dye",fan),
        ("saw","Sawtooth Roof Monitor","$siding glass_pane",saw),
        ("gutter","Steel Rain Gutter","$siding iron_nugget",gutter)
    ]:yield Piece(k,title,recipe,"prop",make,"metal",2 if k in ("saw","gutter") else 1)
    yield Piece("deck","Open Steel Catwalk","$tread iron_bars","prop",deck,"metal",3,((0,13,0,16,16,16),))
    yield Piece("rail","Yellow Safety Rail","$beam yellow_dye","row",lambda:handrail(True,True),"metal",3)
    yield Piece("ladder","Service Ladder","$beam ladder","ladder",lambda:
                [b(x,0,15,1,16,2,Y) for x in (2,14)]+[b(8,y,15,11,1,1.6,V) for y in (1,5,9,13)],"metal",4)
    yield Piece("shutter","Steel Roller Shutter","$siding $beam iron_chain","shutter",lambda:shutter(True,False),"metal")
    yield Piece("bollard","Hazard Bollard","$plate yellow_dye black_dye","prop",bollard,"metal",3)
    for s,k in ((1,"left"),(-1,"right")):
        yield Piece(k+"_stripe",k.title()+" Hazard Stripe","$tread yellow_dye "+("black_dye" if s>0 else "gray_dye"),
                    "stripe",lambda s=s:stripe(s),"metal",2)
    yield Piece("drain","Channel Drain","$paving iron_bars","prop",drain,"metal",2)
    for k,title in (("wall","Caged Wall Light"),("drop","Enamel Pendant Light")):
        yield Piece(k+"_light",title,"$plate lantern "+("iron_nugget" if k=="wall" else "iron_chain"),
                    "prop",lambda k=k:lamp(k=="drop"),"metal",light=15)
    for k,dye in (("red","red"),("amber","yellow"),("green","green")):
        yield Piece(k+"_beacon",k.title()+" Shift Beacon","$plate redstone_lamp "+dye+"_dye","beacon",lambda k=k:beacon(k,False),"metal")
    for k,title,extra in (("energy","Energy","redstone"),("tank","Fluid","bucket"),("stock","Stock","chest")):
        yield Piece(k+"_meter","Analog "+title+" Meter","$plate comparator "+extra,k,lambda k=k:meter(k,-1),"metal")
    for k,title,recipe,kind,make,mat in [
        ("locker","Bottle Green Lockers","$plate chest green_dye","coffer",lambda:locker(False),"metal"),
        ("cabinet","Steel Parts Drawers","$plate chest iron_nugget","coffer",lambda:locker(True),"metal"),
        ("bench","Joining Workshop Bench","$beam stripped_oak_log","row",bench,"wood"),
        ("drawing","Mill Roof Drawings","$bench paper blue_dye","prop",drawing,"wood"),
        ("clock","Factory Time Clock","$plate clock paper","clock",clock,"metal"),
        ("shift","Shift Bell","$plate bell redstone","shift",shift,"metal"),
        ("clipboard","Inspection Clipboard","$bench paper feather","cloth",clipboard,"wood"),
        ("spool","Copper Cable Drum","$bench copper_ingot string","prop",spool,"wood")
    ]:yield Piece(k,title,recipe,kind,make,mat)

def window(k):
    return pane(k)+sum((edge(k,d) for d in ("up","down","clockwise","counterclockwise")),[])

def states(p,loc,save):
    v={}
    if p.kind=="window":
        pieces=[]
        for key,parts in [("",pane(p.key))]+[(d,edge(p.key,d)) for d in ("up","down","clockwise","counterclockwise")]:
            ref=save("_"+(key or "grid"),parts)
            for i,d in enumerate(("north","east","south","west")):
                when={"facing":d}
                if key:when[key]="false"
                pieces.append(dict(when=when,apply=dict(model=ref,y=i*90)))
        return {"multipart":pieces}
    if p.kind=="row":
        for l in (False,True):
            for r in (False,True):
                parts=bench(l,r) if p.key=="bench" else handrail(not l,not r)
                ref=loc if not (l or r) else save("_"+str(int(l))+str(int(r)),parts)
                oriented(v,ref,",clockwise="+str(l).lower()+",counterclockwise="+str(r).lower())
    elif p.kind=="shutter":
        for top,part in ((True,"top"),(False,"middle")):
            for opened in (False,True):
                ref=loc if top and not opened else save("_"+part+str(int(opened)),shutter(top,opened))
                for i,d in enumerate(("north","east","south","west")):
                    v["facing="+d+",part="+part+",open="+str(opened).lower()]=dict(model=ref,y=(i+1)%4*90)
    elif p.kind=="coffer":
        oriented(v,loc,",open=false")
        oriented(v,save("_open",locker(p.key=="cabinet",True)),",open=true")
    elif p.kind=="beacon":
        oriented(v,loc,",lit=false")
        oriented(v,save("_lit",beacon(p.key.split("_")[0],True)),",lit=true")
    elif p.kind in ("energy","tank","stock"):
        for n in range(-1,16):oriented(v,loc if n<0 else save("_"+str(n),meter(p.kind,n)),",reading="+str(n+1))
    else:return None
    return {"variants":v}

def chapter():
    import sys
    kit=sys.modules[__name__]
    def pg(title,icon,keys,*lines):return page(kit,title,icon,lines,keys)
    return dict(title="Millworks and Factory Building",icon="jugcraft:millworks_column",pages=[
        pg("Set out a mill","kiln","granite greenstone gneiss chalkstone kiln buff clinker ivory jade",
           "Space brick piers four blocks apart, leaving three clear blocks for a window or arch. Use clinker for the damp course, red brick up to the sill and buff brick above. Glazed brick makes a washable looking interior.",
           "Every main material has stairs, slabs and a wall. Cut them on a stonecutter or use ordinary crafting patterns."),
        pg("Cast the foundations","board_cast","board_cast tie_cast aggregate fluted paving base post cap pier arch_left arch_centre arch_right cornice",
           "Use existing cement and concrete for new finishes. Stand a cast column between a footing and a capital. Spring brick arches from the piers with a crown in the centre. Face all three the same way."),
        pg("Raise the steel frame","truss","plate tread siding oxide column beam shoe truss rising falling left_knee right_knee",
           "Start each column on a bolted shoe. Rotate the I beams to span between columns. Combine rising and falling braces below the roof. The frame is architectural and needs no power."),
        pg("Glaze and roof","verdigris","sash verdigris cream transom vent extractor saw gutter wall_light drop_light",
           "Place matching sashes facing the same way. Thick outside frames disappear along shared edges. Mix in a tilted vent, a grille or a row of sawtooth roof pieces for the high wall. Ventilation and guttering are decorative."),
        pg("Open a loading bay","shutter","shutter deck rail ladder bollard left_stripe right_stripe drain",
           "Leave solid flooring under the opening. Attach a roller shutter at the top of each empty column, up to sixteen high. Use by hand to open adjoining columns facing the same way. Run power to each column for automatic operation.",
           "Break the top to recover the shutter. Add safety rails on the catwalk and service ladders against a solid wall."),
        pg("Read a production line","energy_meter","energy_meter tank_meter stock_meter red_beacon amber_beacon green_beacon shift",
           "Place meters facing out from a machine port, tank or container. A dash means no readable connection. Use a dial for details. A comparator reads fullness from zero to fifteen.",
           "Wire the comparator to a shift beacon for a light, or to a shift bell for a single ring when power comes on. The meters never transfer contents."),
        pg("Fit out the shop","bench","locker cabinet bench drawing clock clipboard spool",
           "Lockers and parts drawers hold items. Join benches side by side. The drawings, clipboard and cable drum are scenery. Use the time clock to read the Overworld workday.")])
