"""The travelling paper theatre. Cut each marionette at the same two brass pivots.

A single paper pattern supplies the freestanding prop, lit print and animated scene.
All coordinates are authored on the proscenium grid, origin at upper left.
"""
from itertools import product
from math import hypot, sin, cos, pi
from PIL import Image, ImageDraw
from asset_png import save_rgba
from home_art import box, model

CAST=(("fox","hare","heron"),("moth","whale","house"),("comet","fern","key"))
NAMES=list(sum(CAST,()))
PLAYS=list(product(*CAST))
INK="#21162d"
VELVET="#542948"
EMBER="#bd4542"
GOLD="#ffbd58"
LIGHT="#fff5b3"
TEAL="#42b2a0"
SIZE=(128,96)
def title(parts):
    a,b,c=parts
    return f"{a.title()} {b.title()} · {c.title()} Lantern"

def key(parts):
    return "_".join(parts)+"_silk"

LABELS={"shadow_theatre":"Shadow Theatre",**{i+"_puppet":i.title()+" Shadow Puppet" for i in NAMES},
        **{key(p):title(p) for p in PLAYS}}
RECIPES={"shadow_theatre":(["RGR","PAP","SSS"],dict(R="red_wool",G="gold_nugget",P="paper",A="lantern",S="spruce_slab"))}
# The dye picks the column, the paper moves from left to right with the part.
for n,name in enumerate(NAMES):
    RECIPES[name+"_puppet"]=([" "* (n//3)+"P"+" "*(2-n//3)," D "," S "],
            dict(P="paper",D=("orange","cyan","yellow")[n%3]+"_dye",S="stick"))
MESSAGES=dict(next_section="More studies  >",previous_section="<  First studies",tab_3="Shadow plays",
    part_0="1   Face",part_1="2   Body",part_2="3   Tail",next_play="Find a missing print",
    all_plays="All plays printed",cast_help="Face the stage. Set this row behind it at stage height. Bring Dream Sight and this book. Try empty-handed or print with a canvas.",
    cast_row="Left to right",shadow_theatre="With Dream Sight and a folio, line up a face, a body and a tail behind the theatre. Try it empty-handed. Print with a canvas.",
    silk="Use to show or close your private shadow play. Works without a vision.",
    cast="Stand in front. Set three puppets in the row just behind the theatre, at the same height. Left to right, use a face, a body and a tail.",
    puppet_0="Face puppet · Left behind a Shadow Theatre.",
    puppet_1="Body puppet · Centre behind a Shadow Theatre.",
    puppet_2="Tail puppet · Right behind a Shadow Theatre.")

for k in NAMES:MESSAGES["actor_"+k]=k.title()

def star(d,x,y,r,color):
    d.polygon([(x,y-r),(x+1,y-1),(x+r,y),(x+1,y+1),(x,y+r),(x-1,y+1),(x-r,y),(x-1,y-1)],fill=color)

def paper(name):
    im=Image.new("RGBA",SIZE)
    d=ImageDraw.Draw(im)
    def p(c,*a): d.polygon(a,fill=c)
    def e(c,*a): d.ellipse(a,fill=c)
    def l(c,w,*a): d.line(a,fill=c,width=w)
    def pin(x,y):
        e(INK,x-4,y-4,x+4,y+4)
        e(GOLD,x-2,y-2,x+2,y+2)
        d.point((x,y),INK)
    if name=="fox":
        p(INK,49,52,39,51,31,45,19,45,10,38,23,34,26,28,24,13,35,23,49,13,45,31,50,41,45,40)
        p(EMBER,38,25,46,18,42,30)
        p(GOLD,15,39,30,38,35,34,32,40,22,43)
        p(TEAL,37,38,45,34,41,41,43,44)
        p(GOLD,24,33,32,29,30,33)
        e(INK,10,37,14,40)
    if name=="hare":
        p(INK,44,53,32,46,19,44,17,39,25,28,31,26,28,14,32,7,38,24,47,9,53,7,50,20,41,30,43,38,49,49)
        l(EMBER,2,40,26,48,14)
        l(GOLD,1,34,24,31,14)
        p(TEAL,29,44,39,37,37,44)
        e(GOLD,24,32,30,38)
        e(INK,26,33,29,36)
        l(INK,1,23,41,12,39);l(INK,1,23,41,12,43)
    if name=="heron":
        p(INK,46,54,31,52,25,45,26,39,35,29,32,26,6,29,28,20,35,18,53,24,41,24,51,29,41,27,42,31,32,43,47,46)
        p(GOLD,12,27,29,22,28,24)
        p(EMBER,33,19,42,22,32,21)
        e(LIGHT,31,21,34,24);d.point((32,23),INK)
        l(TEAL,2,38,32,29,43,34,48)
    if name=="moth":
        p(INK,46,53,48,26,59,14,75,9,80,16,73,35,91,24,95,33,88,48,89,58,79,65,62,72,66,65,45,61,39,55)
        p(VELVET,50,47,51,27,68,16,61,35)
        p(EMBER,53,43,58,23,72,14,64,32)
        p(TEAL,69,46,89,30,84,42)
        e(GOLD,62,33,72,43);e(INK,64,35,70,41);e(LIGHT,66,36,68,38)
        for x in (51,59,68):
            l(INK,2,x,58,x-4,70,x-10,76)
            l(GOLD,1,x,53,x-3,60)
        for x,y in [(54,28),(59,22),(75,49),(80,46),(84,43),(78,57)]:e(GOLD,x,y,x+1,y+1)
    if name=="whale":
        e(INK,37,40,81,68)
        p(INK,59,45,75,46,88,51,87,57,62,68)
        p(INK,52,59,70,57,65,72,51,78,56,67)
        p(TEAL,54,61,65,60,60,69)
        for x in range(43,54,3):l(GOLD,1,x,56,x+4,63)
        for x in range(52,75,5):l(TEAL,1,x,48,x+2,50,x+4,48)
        l(INK,2,60,42,58,31,51,27,48,29);l(INK,2,60,40,65,29,71,27,74,30)
        for x,y in [(46,33),(75,34),(64,19),(56,22),(61,15)]:star(d,x,y,2,INK)
        star(d,59,29,3,EMBER)
    if name=="house":
        p(INK,36,44,64,22,89,45,83,45,86,62,44,62,43,45)
        d.rectangle((73,26,78,39),INK);d.rectangle((72,25,79,27),INK)
        for x,s in ((51,-1),(58,1),(72,-1),(79,1)):
            l(INK,3,x,59,x+4*s,70,x,79,x-4,79)
            e(GOLD,x+4*s-1,69,x+4*s+1,71)
        for x in (51,68):
            d.rectangle((x,46,x+7,55),GOLD)
            l(INK,1,x+3,46,x+3,55);l(INK,1,x,50,x+7,50)
        l(EMBER,2,47,40,64,27,80,41)
        star(d,63,38,4,TEAL)
        for x,y in [(76,20),(81,15),(78,10)]:e(INK,x,y,x+2,y+2)
    if name=="comet":
        p(INK,83,55,96,44,101,33,98,23,105,27,111,19,112,29,121,33,113,37,115,46,107,41,98,52,88,57)
        star(d,107,33,7,GOLD)
        l(EMBER,2,91,52,100,44)
        l(INK,2,95,56,107,50,111,47)
        star(d,118,53,3,INK);star(d,101,59,2,INK)
    if name=="fern":
        l(INK,4,85,55,98,51,110,29,109,22,105,19,101,21,101,25,104,25)
        p(INK,98,51,91,41,94,30,100,42,104,31,119,23,114,36,106,39,116,38,120,40,110,47,104,46,116,51,106,55)
        l(TEAL,1,91,54,99,49,108,32,114,29)
        for x,y in [(94,38),(109,43),(108,51),(105,19)]:e(GOLD,x,y,x+1,y+1)
    if name=="key":
        l(INK,7,86,54,108,32)
        l(INK,4,94,48,99,53,103,49)
        for x,y in [(103,27),(114,37),(115,24)]:
            e(INK,x-7,y-7,x+7,y+7)
            e((0,0,0,0),x-3,y-3,x+3,y+3)
        l(GOLD,1,91,49,106,34)
        star(d,109,31,3,EMBER)
    if name in CAST[0]:pin(45,49)
    elif name in CAST[1]:
        pin(45,49);pin(86,54)
    else:pin(86,54)
    return im

def scenery():
    # A pierced arch, a rising moon behind the actors and a separate row of footlights.
    sky=Image.new("RGBA",SIZE)
    d=ImageDraw.Draw(sky)
    for y in range(90):
        for x in range(128):
            if abs(x-63.5)>62 or y<2+max(0,abs(x-63.5)-34)*.5:continue
            r=hypot(x-61,y-44)
            grain=((x*43+y*139+x*y*11)%13)-6
            c=(255,244,179) if r<39 else (255,206,115) if r<41 else (250,169+min(39,y//2),93) if r<52 else (227,114+y,71)
            d.point((x,y),tuple(min(255,max(0,v+grain)) for v in c))
    for i in range(31):
        x=6+i*53%116;y=14+i*41%66
        star(d,x,y,i%3+1,LIGHT if hypot(x-61,y-44)>39 else "#e9a555")
    trim=Image.new("RGBA",SIZE);d=ImageDraw.Draw(trim)
    for x in range(128):
        y=80+round(4*sin(x*.19))
        d.line((x,y,x,90),fill=VELVET)
        d.line((x,y+4,x,93),fill=INK)
        d.point((x,y),GOLD)
    for x in range(4,128,12):star(d,x,88,3,GOLD)
    for flip in (False,True):
        edge=Image.new("RGBA",SIZE);d=ImageDraw.Draw(edge)
        d.polygon([(0,92),(0,15),(29,0),(64,0),(64,3),(31,4),(4,18),(4,92)],INK)
        d.line((3,16,30,2,62,2),GOLD)
        for y in range(22,85,9):d.point((2,y),GOLD)
        d.polygon([(4,16),(29,4),(24,13),(13,18),(4,31)],VELVET)
        d.line((5,22,19,13,25,8),EMBER,2)
        trim.alpha_composite(edge.transpose(Image.Transpose.FLIP_LEFT_RIGHT) if flip else edge)
    return sky,trim

def print_art(layers,parts):
    im=layers["screen"].copy()
    for k in (parts[1],parts[2],parts[0],"footlights"):im.alpha_composite(layers[k])
    return im

def textures(block,stage):
    sky,trim=scenery()
    layers={k:paper(k) for k in NAMES}
    layers.update(screen=sky,footlights=trim)
    for k,im in layers.items():save_rgba(im,stage/f"paper_{k}.png")
    for k in NAMES:
        im=layers[k]
        # Center on the silhouette rather than the joint when displayed on its own.
        im=im.crop(im.getbbox())
        plate=Image.new("RGBA",(64,64))
        scale=60/max(im.size)
        im=im.resize(tuple(round(v*scale) for v in im.size),Image.Resampling.NEAREST)
        x,y=(64-im.width)//2,(64-im.height)//2
        # A thin copper edge keeps the dark cutout visible against timber at night.
        for dx,dy in ((1,0),(-1,0),(0,1),(0,-1)):
            plate.paste("#e8a74d",(x+dx,y+dy,x+dx+im.width,y+dy+im.height),im.getchannel("A"))
        plate.alpha_composite(im,(x,y))
        save_rgba(plate,block/f"actor_{k}.png")
    empty=sky.copy();empty.alpha_composite(trim)
    for name,im in [("blank",empty)]+[(key(p),print_art(layers,p)) for p in PLAYS]:
        # Continuous backing behind the cut arch makes the lantern opaque on all sides.
        plate=Image.new("RGBA",(128,128),INK)
        plate.alpha_composite(im,(0,16))
        d=ImageDraw.Draw(plate)
        for y in (7,119):
            d.line((0,y,127,y),VELVET,3)
            for x in range(7,128,16):star(d,x,y,4,GOLD)
        save_rgba(plate,block/f"{name}.png")

W,G,D,R="walnut","gilt","ebony","wine"
def cast_stand(n,k):
    p=[box(4,0,5,12,1,11,W),box(5,1,6,11,1.4,10,G),box(6,1.4,7,10,2,9,D),
       box(7.6,2,8,8.4,8.8,8.6,W),box(7.4,3,7.8,8.6,3.6,8.8,G)]
    # One, two or three brass studs on the near edge echo the slots on stage.
    for i in range(n+1):
        x=8-n+2*i
        p.append(box(x-.42,.2,4.9,x+.42,.85,5.1,G))
    face="rv_actor_"+k+"!"
    p.append(box(2,3.5,7.7,14,15.5,7.99,dict(north=face,south=face),glow=4))
    return p

def theatre():
    p=[box(0,0,2,16,1,14,W),box(.5,1,2.5,15.5,2,13.5,R),box(0,2,2,16,2.4,14,G),
       box(1,2.4,7,15,13,8,{"*":D,"north":"rv_blank!","south":"rv_blank!"},glow=10),
       box(.5,12.5,4,15.5,13.5,10,R),box(0,13.5,3.8,16,14,10.2,G),
       box(4,14,5,12,14.6,9,R),box(6,14.6,5,10,15.2,9,G),
       box(7.25,14.4,4.4,8.75,15.9,5.9,"ruby",turn=("z",45,(8,15,5)))]
    for side in (0,1):
        x=1+14*side
        p.extend([box(x-.65,2.4,4,x+.65,12.5,9,W),box(x-.8,7,3.6,x+.8,7.7,5,G),
                  box(x-.65,3,3.7,x+.65,6.9,4.2,R),box(x-.3,14,6,x+.3,15.5,7,G)])
        for i in range(3):
            a=x+(1-2*side)*(.8+i)
            p.append(box(a-.52,7.7+i*1.6,4.2+i*.35,a+.52,12.5,6,"ruby" if i==1 else R))
    for n in range(3):
        for j in range(n+1):
            x=13-5*n-n*.72+j*1.44
            p.append(box(x-.42,2.4,2.9,x+.42,2.92,3.8,G,glow=12))
    return p

def lamp(parts):
    face="rv_"+key(parts)+"!"
    p=[box(2,0,2,14,.7,14,D),box(2.5,.7,2.5,13.5,1.1,13.5,G),
       box(3,1.1,3,13,11.1,13,{"*":R,**dict.fromkeys(("north","south","west","east"),face)},glow=14),
       box(2,11.1,2,14,11.6,14,G),box(2.4,11.6,2.4,13.6,12.35,13.6,R),
       box(3.6,12.35,3.6,12.4,12.8,12.4,D),box(6,12.8,6,10,13.25,10,G),
       box(6.4,13.25,7.75,6.9,15.4,8.25,G),box(9.1,13.25,7.75,9.6,15.4,8.25,G),
       box(6.4,15.4,7.75,9.6,15.9,8.25,G)]
    for x,z in product((3,13),repeat=2):
        p.append(box(x-.42,1.1,z-.42,x+.42,11.1,z+.42,W))
        for y in (1.1,10.4):p.append(box(x-.53,y,z-.53,x+.53,y+.7,z+.53,G))
    return p

def models():
    yield "shadow_theatre",model(theatre(),W)
    for i,k in enumerate(NAMES):yield k+"_puppet",model(cast_stand(i//3,k),W,gui=1.22)
    for parts in PLAYS:yield key(parts),model(lamp(parts),W,gui=1.1)
