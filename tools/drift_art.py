"""Native belt stone, salvaged plate, hanging tubers, folded pastry and the belt sky.
Original pixel art by OpenAI Codex (GPT-6).
"""
import math
from random import Random
from PIL import Image, ImageDraw
from bellwater_art import part, model
from canal_art import icon
from martian_art import colors, store
from wayfarer import A

ROCK=colors("211e2a 302b36 3f3742 50454c 625458 776966 8b7974 a99583")
ICE=colors("243046 33455b 465e72 5c7b8b 779ba8 9abcc3 c1d9d3 e4efde")
SHELL=colors("382d32 503c3e 6e4e44 8c654e b1835f cfa578 e5c18d fae2ad")
IRON=colors("22232e 30313d 41414c 53505a 67616c 847683 a18d91 c6a997")
GLOW=colors("4b3434 76463a a5633c c38040 df9b49 efbb60 f8d887 fff0b5")
ROOT=colors("392c43 50344e 703c55 924d5b af6265 cc7f72 e49d82 f1bc92")
GREEN=colors("24323c 30434b 405758 547068 748b78 97a288 b9bd9b d7d6ae")

def tile(name,rows,pal):
    image=Image.new("RGB",(16,16))
    for y,row in enumerate(rows.split()):
        assert len(row)==16,(name,row)
        for x,k in enumerate(row):image.putpixel((x,y),pal[int(k)])
    store(name,image)
    return image

def rocks():
    rock=tile("drift_breccia","""2233443333221222 2345544333222332 2356544323323442 1235543223344542
1234432223445432 2223221234433222 3422222333222343 4543234432223454
6543445432234554 5543454322345543 4432343223344322 3322232223433223
2223322233322233 2234422332223442 2344322322234542 2333222222344322""",ROCK)
    # Broad quiet planes between the broken inclusions keep a whole cavern
    # wall readable. Alternate their silhouettes over several neighboring faces.
    calm=[ROCK[0],ROCK[1],ROCK[2],(70,61,70),(78,67,74),(89,77,81),(104,89,91),ROCK[7]]
    for y in range(16):
        for x in range(16):
            rock.putpixel((x,y),calm[ROCK.index(rock.getpixel((x,y)))])
    store("drift_breccia",rock)
    for name,facets in [("ledge",[(1,9),(4,6),(10,5),(14,7),(10,9),(4,10)]),
                        ("cleft",[(0,3),(4,4),(7,8),(13,10),(11,12),(5,9),(2,6)])]:
        variant=Image.new("RGB",(16,16),calm[3])
        pen=ImageDraw.Draw(variant)
        pen.polygon(facets,fill=calm[4]);pen.line(facets[:4],fill=calm[5])
        pen.line(facets[-3:],fill=calm[2])
        pen.line([(1,14),(5,12),(8,12)],fill=calm[2]);pen.line([(10,1),(14,2)],fill=calm[4])
        store("drift_breccia_"+name,variant)
    seam=rock.copy()
    v=(2,2,3,4,5,5,6,6,6,7,8,9,9,10,11,12)
    for x,h in enumerate(v):
        for n in range(-1,2):seam.putpixel((x,h+n),ICE[(5,6,3)[n+1]-(x%4==0)])
        if 5<x<12:seam.putpixel((x,h+3+(x%4==0)),ICE[3])
    store("ice_seamed_breccia",seam)
    tile("drift_brine_ice","""4333444556655444 4323445666654433 3223456655543334 2334566555433344
2345666654333443 3456555544334333 4566554333443334 5666543234443345
6655432345433455 6554433454334566 5443334543345666 4433345434456655
4333444334566554 3334443345555444 3344433455444433 3444334544443334""",ICE)
    deck=Image.new("RGB",(16,16),IRON[3]);pen=ImageDraw.Draw(deck)
    # Broad tread plates are quiet at walking distance. Staggered wear and
    # two inset fasteners survive inventory scale without a ladder of stripes.
    pen.line((0,0,15,0),fill=IRON[2]);pen.line((0,1,14,1),fill=IRON[4])
    pen.line((0,14,0,2),fill=IRON[2])
    for x,y in ((2,3),(12,12)):
        pen.point((x,y),fill=IRON[5]);pen.point((x+1,y+1),fill=IRON[1])
    for x,y in ((3,11),(9,8)):
        pen.line((x,y,x+2,y-1),fill=IRON[4])
    side=Image.new("RGB",(16,16),IRON[2]);sd=ImageDraw.Draw(side)
    for y in (2,12):
        sd.line((0,y,15,y),fill=IRON[4]);sd.line((0,y+1,15,y+1),fill=IRON[1])
    for x in (3,12):sd.point((x,7),fill=IRON[4]);sd.point((x,8),fill=IRON[1])
    store("salvager_walkplate_edge",side)
    store("salvager_walkplate",deck)
    im=Image.new("RGB",(16,16),SHELL[2]);pen=ImageDraw.Draw(im)
    for y in (-4,2,8,14):
        for x in range(-8+(y%4)*2,17,8):
            pen.polygon([(x,y),(x+7,y),(x+7,y+3),(x+4,y+6),(x+2,y+6),(x,y+4)],fill=SHELL[4])
            pen.line([(x,y+2),(x+2,y+4),(x+4,y+4),(x+6,y+2)],fill=SHELL[5])
            pen.line([(x,y+4),(x+2,y+6),(x+5,y+5)],fill=SHELL[1])
    store("harbor_shell_shingles",im)
    lamp=deck.copy();pen=ImageDraw.Draw(lamp)
    pen.rounded_rectangle((2,2,13,13),radius=3,fill=SHELL[1],outline=SHELL[5])
    pen.rounded_rectangle((4,3,11,12),radius=2,fill=GLOW[3])
    for x in (5,8,10):pen.line((x,4,x,10),fill=GLOW[6 if x!=10 else 5])
    for y in (5,10):pen.line((3,y,12,y),fill=IRON[2])
    store("amber_mooring_lamp",lamp)

def gardens():
    tile("drift_tuber_flesh","""2222333444332222 2234445555433222 2345556665543322 3456655555554432
3445554544554432 3445443444454432 2344344434444322 2344443443444322
2344454444444322 2345555544454432 3455555555554432 3455454555454432
2344444444444322 2234433444433222 2223333344332222 2222233333322222""",ROOT)
    tile("drift_pastry","""2333333344433332 3444544445544443 3455655456655543 2344544344544432
1233322333333321 2345544444455432 3456655455566543 2345544334455432
2333333344433332 3444544445544443 3455655456655543 2344544344544432
1233322333333321 2345544444455432 3456655455566543 2345544334455432""",SHELL)
    edge="harbor_shell_shingles"; cord="salvager_walkplate"; bulb="drift_tuber_flesh"
    for age in range(4):
        parts=[]
        for x in (3,11):
            for z in (3,11):
                parts.append(part([x+1,12,z+1],[x+2,16,z+2],cord,3,0))
        for z in (3,12):parts.append(part([3,9,z],[13,12,z+1],edge,1,2))
        for x in (3,12):parts.append(part([x,9,4],[x+1,12,12],edge,0,2))
        parts.append(part([4,9,4],[12,11,12], "drift_breccia",2,3))
        for j,(x,z) in enumerate(((5,5),(9,7),(6,10))):
            length=1+max(0,age-(j%2))*1.6
            parts.append(part([x,9-length,z],[x+2,9,z+2],bulb,5,4))
            if age>=2:
                parts.append(part([x-.5,8-length,z-.5],[x+2.5,10-length,z+2.5],bulb,3,2))
                parts.append(part([x,7-length,z],[x+1,8-length,z+1],bulb,5,6))
        model("hanging_root_sling_"+str(age),parts,edge)
    # A folded half-moon turnover on a native shell plate. The lobed
    # edge is broad enough to read when the serving sits on a counter.
    parts=[part([3,0,4],[13,1,12],edge),part([2,0,6],[14,1,10],edge)]
    for x,z,w,l,h in ((4,5,7,6,2),(3,6,9,4,2),(5,6,5,4,3),(11,6,1.5,3,1.5)):
        parts.append(part([x,1,z],[x+w,1+h,z+l],"drift_pastry",x-2,z-2))
    parts.append(part([10.5,1.5,6.2],[12,2.3,8.2],bulb,4,3))
    model("drift_root_pasty",parts,"drift_pastry")
    icon("tether_root",["..........bb....",".......c.be.....",".....debfe......",".....cefc.......",
        "......bb43......",".....245543.....","....24665531....","...245655432....",
        "...345544432....","..235443332.....","..23443332......","..1233332.......",
        "...12222........","...121..........","..12............","..1............."],
        dict(zip("01234567",ROOT))|dict(zip("abcdefgh",GREEN)))
    icon("grazer_molt",["................",".........32.....",".......35542....",".....35665542...",
        "...35666555542..","..256654455542..",".25654434455432.",".24543344444332.",
        ".13433455433332.","..122344332332..","...1233334432...","....12334432....",
        ".....123332.....","......1221......",".......11.......","................"],dict(zip("01234567",SHELL)))

def salvage():
    im=Image.open(A/"textures/block/salvager_walkplate.png").convert("RGB")
    d=ImageDraw.Draw(im)
    d.rectangle((1,2,14,13),fill=GREEN[2],outline=IRON[5]);d.rectangle((3,3,12,7),fill=GREEN[4]);d.line((2,8,13,8),fill=IRON[1]);d.line((2,9,13,9),fill=GREEN[5])
    d.rectangle((6,7,9,11),fill=SHELL[4],outline=SHELL[2]);d.point((7,8),fill=GLOW[7]);d.point((8,10),fill=IRON[1]);store("salvage_cache",im)
    for name,mark in (("drift_harbor_chart",True),("wreck_tally",False)):
        tile=Image.new("RGBA",(16,16));d=ImageDraw.Draw(tile)
        d.polygon([(2,4),(5,2),(8,3),(13,1),(14,12),(10,14),(7,13),(3,15)],fill=SHELL[4],outline=ROCK[1]);d.line((6,3,7,12),fill=SHELL[2]);d.line((9,3,10,12),fill=SHELL[6]);d.line((3,5,4,13),fill=SHELL[5]);
        if mark:
            d.line([(4,10),(6,7),(9,8),(12,5)],fill=GREEN[2]);d.point((11,6),fill=ICE[7]);d.point((6,7),fill=ROOT[4])
        else:
            for y in (5,7,9):d.line((5,y,10,y-1),fill=ROCK[3]);d.rectangle((10,9,12,11),fill=ROOT[3]);d.point((11,10),fill=ROOT[6])
        store(name,tile,"item")
    for name,ground,spot in (("harbor_salvager",ROOT,GREEN),("stone_grazer",ROCK,SHELL)):
        icon(name+"_spawn_egg",["................","......2211......",".....344321.....","....34664321....",
            "....34ab4321....","...345bb54321...","...3455454a21...","..3455444bb321..",
            "..345a44444421..","..234bb4444321..","..234444a44321..","...2344bb4311...",
            "...1234443211...","....12233211....",".....111111.....","................"],dict(zip("01234567",ground))|dict(a=spot[3],b=spot[5]))


def skies():
    # Project a sparse belt of distant, faceted rocks into each cube face.
    # Spherical directions keep the dust lane continuous as the player turns.
    import numpy as np
    from wayfarer_sky import terrain, unit, clip, layer
    n=256
    a=(np.arange(n)+.5)*2/n-1
    u,v=np.meshgrid(a,a);one=np.ones_like(u)
    dirs=[(u,-one,v),(u,-v,-one),(u,v,one),(u,one,-v),(one,u,v),(-one,-u,v)]
    atlas=Image.new("RGB",(n*3,n*2));rng=Random(6124)
    boulders=[]
    for i in range(90):
        phi=rng.uniform(0,2*math.pi);h=.24*math.sin(phi)+rng.uniform(-.14,.14)
        boulders.append((unit((math.cos(phi),h,math.sin(phi))),rng.uniform(.003,.027),rng.randrange(100)))
    for i,coords in enumerate(dirs):
        ray=np.stack(coords,axis=-1);ray/=np.linalg.norm(ray,axis=2)[...,None]
        x,y,z=np.moveaxis(ray,-1,0);cloud=terrain(4*x+3*z,6*y-z)
        ribbon=np.exp(-((y-.24*z+.08*cloud)*7)**2)
        pix=np.zeros_like(ray)+[6,7,18]+(ribbon*(.6+.25*cloud))[...,None]*[51,31,39]
        for _ in range(390):
            p,q=rng.randrange(n),rng.randrange(n);pix[p,q]=rng.choice(((104,103,130),(146,152,169),(189,170,149)))
        for axis,r,k in boulders:
            face=ray@axis
            if face.max()<1-r*r:continue
            side=unit(np.cross((0,1,0),axis));up=np.cross(axis,side)
            xx,yy=(ray@side)/r,(ray@up)/(r*.7)
            mask=(face>0)&(abs(xx)*.70+abs(yy)*.83<1.16)&(abs(xx)<.96)&(abs(yy)<.92)
            for lit,color in ((mask,ROCK[2]),(mask&(xx-yy*.5<-.10),ROCK[4]),(mask&(yy+.4*xx>.65),ROCK[6])):
                pix[lit]=color
        sun=np.linalg.norm(ray-unit((-.71,.33,.62)),axis=2)
        pix=layer(pix,[234,170,113],.34*np.exp(-sun*21))
        pix=layer(pix,[255,234,185],sun<.023)
        atlas.paste(Image.fromarray(np.uint8(np.clip(pix,0,255))),(i%3*n,i//3*n))
    store("wayfarer_belt",atlas,"environment")
    card=Image.new("RGB",(108,33),(16,17,29));p=ImageDraw.Draw(card)
    for i in range(70):
        x,y=rng.randrange(108),rng.randrange(33);p.point((x,y),fill=rng.choice(ICE[3:6]))
    for x,y,w in ((12,23,6),(28,15,3),(44,20,10),(60,10,6),(79,8,14),(98,6,4)):
        p.polygon([(x-w,y),(x-w+2,y-3),(x+2,y-w//2),(x+w,y-1),(x+w-2,y+3),(x-1,y+w//2)],fill=ROCK[3])
        p.polygon([(x-w,y),(x-w+2,y-3),(x+2,y-w//2),(x+w,y-1),(x,y-1)],fill=ROCK[6])
    store("wayfarer_belt",card,"gui")

def generate():
    rocks()
    gardens()
    salvage()
    skies()
