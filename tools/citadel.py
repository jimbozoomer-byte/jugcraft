"""The Three Banners. Hand-cut stone profiles, heraldry, joinery and great hall furnishings.
North is the front, so larger X is on the viewer's left. All measurements are model pixels.
"""
from PIL import Image,ImageDraw
from home_art import box as q, panel, octagon, stamp
from blush_art import bar as b, disk
from tideworks import beam
from builders_yard import Piece as Piece, oriented, page
from yard_surfaces import flat,rgb,tint

PREFIX="citadel_"
FEATURE="agriculture"
COUNT=80
CUSTOM=()
STONE={
    "ashlar":("Highkeep Ashlar","a39f94","ashlar","stone_bricks calcite stone",True),
    "honey":("Abbey Limestone","d8b987","stone","smooth_sandstone sandstone calcite",True),
    "basalt":("Storm Basalt","525563","ashlar","polished_basalt blackstone polished_andesite",True),
    "flint":("Mortared Flint","666370","flint","flint cobblestone clay_ball",True),
    "slate":("Blue Tower Shingles","3b5d79","slate","deepslate_tiles blue_dye clay_ball",False),
    "pantile":("Wine Tower Pantiles","a3443a","tile","bricks red_dye clay_ball",False),
}
S,E,C,F,O,W,D,T,I,G,B,P,H,R,L="citadel_dress citadel_edge citadel_shadow citadel_flint oak walnut ebony honey iron gilt bronze cream citadel_ember wine linen".split()
HOUSES={
    "stag":("Hart","80203b","ffce62","red"),
    "swan":("Swan","25467e","f5eee0","blue"),
    "sun":("Sun","15615a","ffcf4a","green"),
}
# The same silhouettes are readable from the courtyard and in the inventory.
MARKS={
    "stag":[
        ".#.......#.",".#.#...#.#.","##.#...#.##",".###...###.","..##...##..",
        "...#####...","##..###..##",".####.####.","...#####...","...#.#.#...",
        "....###....","....###....","....#.#...."],
    "swan":[
        "......###..",".....##.##.", ".....#...##",".....##....",".#....##...",
        ".##....##..","..###...#..","##.###..#..",".########..","..######...",
        "...####....",".###..####.","....###...."],
    "sun":[
        ".....#.....",".#...#...#.","..#..#..#..","....###....","...#####...",
        "..#######..","##.#####.##","..#######..","...#####...","....###....",
        "..#..#..#..",".#...#...#.",".....#....."]
}

def herald(k,glass=False):
    _,base,bright,_=HOUSES[k]
    c,a=rgb(base),rgb(bright)
    im=Image.new("RGB",(32,32),c)
    d=ImageDraw.Draw(im)
    rim=rgb("241e31")
    for x in range(32):
        d.line((x,0,x,31),fill=tint(c,[0,3,8,8,0,-7,-13,-5][x%8]))
    if glass:
        for n in range(-32,65,8):
            d.line((n,0,n+32,32),fill=rim)
            d.line((n,0,n-32,32),fill=rim)
            d.line((n+1,0,n+33,32),fill=tint(c,42))
        d.polygon([(16,1),(29,10),(29,20),(16,31),(2,20),(2,10)],fill=tint(c,-22),outline=a)
    else:
        for x in (1,3,28,30):d.line((x,0,x,31),fill=a if x in (1,30) else tint(c,46))
        for x,y in ((5,2),(25,2),(5,29),(25,29)):
            d.line((x-1,y,x+1,y),fill=a)
            d.line((x,y-1,x,y+1),fill=a)
    for dx,dy,ink in ((1,1,rim),(0,0,a)):
        for y,row in enumerate(MARKS[k]):
            for x,ch in enumerate(row):
                if ch=="#":
                    u,v=5+2*x+dx,3+2*y+dy
                    d.rectangle((u,v,u+1,v+1),fill=ink)
                    if not dx:d.point((u,v),fill=tint(a,24))
    return im

def chart():
    im=Image.new("RGB",(32,32),"#d6ab68")
    d=ImageDraw.Draw(im)
    d.rectangle((1,1,30,30),outline="#71553b")
    d.polygon([(2,22),(8,20),(10,24),(17,22),(18,18),(26,16),(29,12),(29,29),(2,29)],fill="#508792",outline="#523e37")
    d.line([(12,2),(12,8),(18,11),(16,14),(21,18)],fill="#43747c",width=2)
    for x,y in ((4,8),(6,6),(8,8),(21,6),(24,5),(26,8),(4,16),(7,15)):
        d.polygon([(x-2,y+2),(x,y-2),(x+2,y+2)],fill="#88654a",outline="#513c32")
    for x,y in ((10,13),(15,19),(23,13)):
        d.rectangle((x-2,y-1,x+2,y+2),fill="#993736",outline="#4d3330")
        for a in (-2,0,2):d.point((x+a,y-2),fill="#4d3330")
    d.line((23,20,23,28),fill="#ffdc89")
    d.line((20,24,26,24),fill="#ffdc89")
    d.polygon([(23,21),(25,24),(23,26),(22,24)],fill="#a33439")
    return im

def textures():
    out={S:flat("a69f8f"),E:flat("d7c9ac"),C:flat("69646a"),H:flat("ffbb48"),"citadel_map":chart()}
    for k,(_,base,_,_) in HOUSES.items():
        out[PREFIX+k]=flat(base,True)
        out[PREFIX+k+"_arms"]=herald(k)
        out[PREFIX+k+"_glass"]=herald(k,True)
    return out

def stud(x,y,z,mat=G,r=.5):
    return b(x,y-r,z,2*r,2*r,.5,mat)

def pillar(part):
    levels={
        "foot":[(0,3,16,C),(3,1,16,E),(4,2,14,S),(6,2,12,E),(8,6,10,S),(14,1,11,C),(15,1,11,E)],
        "shaft":[(0,16,10,S)],
        "crown":[(0,2,10,S),(2,2,12,C),(4,1,12,E),(5,4,13,S),(9,3,14,E),(12,1,15,C),(13,3,16,S)]
    }[part]
    p=sum((octagon(8,y,8,w/2,h,t) for y,h,w,t in levels),[])
    if part=="shaft":
        for x,z in ((3,8),(13,8),(8,3),(8,13)):p.append(b(x,0,z,2,16,2,E))
    if part=="crown":
        for x in (3.3,12.7):
            for z in (3.3,12.7):p.append(b(x,6,z,3,4,3,E))
    return p

def arch(left):
    # A springer over each jamb. The central cell stays open until the crown.
    out=[]
    for j,(w,h,y) in enumerate([(3,4,0),(5,4,4),(8,3,8),(12,3,11),(16,2,14)]):
        x=16-w if left else 0
        out.append(q(x,y,.9,x+w,y+h,16,S if j%2==0 else E))
        edge=x if left else x+w-2
        out.append(q(edge,y,0,edge+2,y+h,.9,E if j%2==0 else S))
    return out

def key():
    out=[q(0,14,1,16,16,16,S),q(0,13,0,16,14,16,E)]
    for y,h,w in ((6,3,4),(9,3,6),(12,4,8)):
        out.append(b(8,y,8,w,h,16,C))
        out.append(b(8,y,.4,w-.8,h,.55,E))
    return out+[stud(8,12,.22,B,1.2)]

def corbel():
    return [q(2,0,12,14,14,16,S),q(1,13,0,15,16,16,E),q(2,10,2,14,13,16,C),
            q(3,7,5,13,10,14,S),q(4,4,8,12,7,14,E),q(5,1,10,11,4,14,S)]

def merlon():
    return [b(8,0,8,16,3,12,C),b(8,3,8,14,10,10,PREFIX+"ashlar"),
            b(8,13,8,16,2,12,E),b(8,15,8,14,1,10,S)]

def slit():
    return [q(0,0,0,16,2,16,E),q(0,14,0,16,16,16,E)]+[
        q(a,2,z,c,14,Z,t) for a,c,z,Z,t in ((0,7,0,4,S),(9,16,0,4,S),(0,6,4,9,C),
                                               (10,16,4,9,C),(0,4,9,16,F),(12,16,9,16,F))]

def glazing(k):
    pic=PREFIX+k+"_glass!"
    p=[b(8,1,8,12,12,1,{"*":I,"north":pic,"south":pic},glow=5),
       b(8,0,8,16,1.5,6,E),b(8,12.8,8,16,3.2,5,S)]
    for s in (-1,1):
        p.extend([b(8+7*s,1.5,8,2,11.3,5,S),b(8+5.2*s,11,8,1.7,2,4,E),
                  b(8+3.5*s,12,8,2,2,4,E),b(8+6.9*s,1.5,8,2.2,1,5.7,E)])
    return p

def rose():
    p=[b(8,0,8,16,16,4,S)]
    for z in (5.4,10.6):
        p.extend([b(8,2,z,10,12,1.2,C),b(8,3,z,12,10,1.2,C),b(8,1,z,6,14,1.2,C),
                  b(8,5,z,14,6,1.2,C)])
        for dx,dy,mat in [(0,0,H),(0,4,R),(0,-4,R),(4,0,R),(-4,0,R),(-3,3,PREFIX+"swan"),
                           (3,3,PREFIX+"swan"),(-3,-3,PREFIX+"swan"),(3,-3,PREFIX+"swan")]:
            zz=z+(.78 if z>8 else -.78)
            p.append(b(8+dx,6.55+dy,zz,2.9,2.9,.5,mat,glow=7))
        for dx in (-6.7,6.7):
            for y in (1,14):p.append(stud(8+dx,y,z,E))
    return p

def oriel():
    p=[b(8,0,13,10,2,6,C),b(8,2,11,13,2,10,S),b(8,4,10,16,1,12,E),
       b(8,5,10,13,9,10,PREFIX+"sun_glass!",glow=3),b(8,14,10,16,2,12,E)]
    for x in (1.5,5.8,10.2,14.5):p.append(b(x,5,5,1.1,9,1.5,W))
    for x in (1.4,14.6):p.append(b(x,5,15,1,9,1.5,W))
    return p+[b(8,11,10,14.6,1,11.2,W)]

def timber(cross):
    p=[q(.8,.8,1,15.2,15.2,15,P),q(0,0,0,16,1.5,16,W),q(0,14.5,0,16,16,16,W)]
    for x in (.8,15.2):p.append(b(x,1.5,8,1.6,13,16,W))
    if cross:
        for a in (-45,45):p.append(beam(8,8,8,1.5,17.4,15.8,W,"z",a))
    else:p.append(b(8,1.5,8,1.6,13,16,W))
    return p

def ridge(k):
    return [b(8,y,8,w,h,16,PREFIX+k) for y,h,w in [(0,3,16),(3,3,12),(6,3,8),(9,2,4)]]+[b(8,11,8,2,1,16,B)]

def gate(upper,opened):
    if opened and not upper:return []
    start=13.1 if opened else 0
    p=[b(x,start,8,1.6,16-start,2,I) for x in (2,6,10,14)]
    for y in ([14] if opened else [3,11]):
        p.append(b(8,y,8,16,1.65,3,I))
        for x in (2,6,10,14):
            for z in (6.4,9.6):p.append(stud(x,y+.8,z,B,.42))
    if upper:p.append(b(8,15.65,8,16,.35,4,B))
    return p

def gate_item():
    # Show the entire portcullis in the inventory. Keep its rivets visible at hotbar size.
    parts=[]
    for upper in (False,True):
        for piece in gate(upper,False):
            for key in ("from","to"):
                piece[key][0]=4.0+piece[key][0]/2
                piece[key][1]=8*int(upper)+piece[key][1]/2
            parts.append(piece)
    return parts

def bell():
    return [b(8,14,8,16,2,5,W),b(8,11,8,2,3,2,I),b(8,.9,8,2,3,2,B)]+sum(
        (disk(8,y,8,r,h,t) for y,h,r,t in [(2.5,1,6,G),(3.5,1,5.5,B),(4.5,5,4.5,G),
                                             (9.5,1,3.5,B),(10.5,1,2,G)]),[])

def cloth(k,kind):
    m=PREFIX+k
    pic=m+"_arms"
    if kind=="runner":
        return [q(0,0,0,16,.45,16,panel(m,"up",pic))]
    if kind=="pennon":
        return [b(8,14.8,8,15.5,1,1.4,B),b(8,4,8,10,10.8,.7,{"*":m,"north":pic+"!","south":pic+"!"}),
                b(8,2,8,7,2,.7,m),b(8,1,8,4,1,.7,m),b(8,0,8,2,1,.7,G),
                b(8,15.6,8,1,.4,1,I)]
    return [b(8,14,13,16,1,1.3,T),b(8,3,13,12,11,.6,panel(m,"north",pic)),
            b(8,2.4,13,12,.6,.7,G)]+[b(x,.5,13,1.8,1.9,.6,m) for x in (3,5.5,8,10.5,13)]+[
            b(x,14,14.65,1,2,2.7,B) for x in (3,13)]

def seat(royal=False,bench=False):
    t=D if royal else W
    p=[b(8,6.5,8,16 if bench else 14,1.5,11,t)]
    for x in (2.7,13.3):
        for z in (3.8,12.2):
            p.extend([b(x,0,z,1.8,6.5,1.8,t),b(x,1,z,2.1,.6,2.1,G if royal else O)])
        if not bench:p.append(b(x,8,12.2,2,8,2,t))
        if royal:p.extend([b(x,8,4,1.7,3,1.7,t),b(x,11,8,2.5,1,10,G),stud(x,11.5,3.0,R)])
    if not bench:
        p.extend([b(8,9,12,9,7,1.6,R if royal else O),b(8,8,7,9,1,8.3,R if royal else L)])
        if royal:p.append(stud(8,13,11,G,1))
    return p

def crest():
    p=[b(8,0,12,11,11,1.6,panel(R,"north",PREFIX+"stag_arms")),
       b(8,11,12,13,1,2.3,G),b(8,12,12,7,1.5,2,D)]
    for x,h in ((2.7,12),(8,15),(13.3,12)):
        p.append(b(x,13.5 if x==8 else 0,12,2,h-(13.5 if x==8 else 0),2,D))
        p.append(b(x,h,12,1,1,1,G))
    return p

def table(left=False,right=False):
    p=[q(0,13.8,0,16,16,16,{"*":O,"up":W}),q(0,12.5,1,16,13.8,15,W),
       b(8,4,8,16 if left and right else 10,1.6,2,W)]
    for s,joined in ((1,left),(-1,right)):
        if joined:
            if not (left and right):p.append(b(8+6.5*s,4,8,3,1.6,2,W))
        else:
            x=8+4.7*s
            p.extend([b(x,0,8,2.6,2,13,W),b(x,2,8,2.2,9,5,O),b(x,11,8,3,1.5,12,W)])
    return p

def cup(x,z,y=0):
    return [b(x,y,z,2.2,.5,2.2,G),b(x,y+.5,z,.8,1.9,.8,B),
            b(x,y+2.4,z,2.3,.8,2.3,G),b(x,y+3.2,z,3,2,3,panel(G,"up","wine"))]

def plate():
    return disk(8,0,8,5,.65,I)+disk(8,.65,8,4.7,.4,L)+disk(8,1.05,8,3.8,.2,P)
def setting():
    return plate()+[b(1.4,0,7,1,1,6,T),b(1.4,.35,11,1.8,.7,2,I),
                    b(14.5,0,8,1,.4,9,G),b(14.5,.25,12,1.6,.4,1.5,G)]+cup(12,14)

def loaf():
    p=disk(8,0,8,7,1,O)+disk(8,1,8,6,.8,T)
    for x,z in ((5,6),(10,6),(8,11)):
        p+=disk(x,1.8,z,2.6,1.6,B)+disk(x,3.4,z,2.1,.85,T)
        for dz in (-.8,.7):p.append(b(x,4.25,z,2.6,.16,.46,P))
    return p

def supper():
    p=disk(8,0,8,7,1,I)+disk(8,1,8,6,.5,L)+octagon(8,1.5,8,4,3,B)+octagon(8,4.5,8,3,.9,O)
    for s in (-1,1):
        p.extend([b(8+3.6*s,2,6,2.6,2,3,B),b(8+3.6*s,2.3,3.8,.8,.8,1.8,P),
                  b(8+3.6*s,2.1,3,1.45,1.2,.8,P)])
        for x,z,t in ((5,1,"leaf"),(2,4.8,"leaf"),(4,3,T),(1,-5,"ruby")):
            p.append(b(8+x*s,1.5,8+z,1.6,1.2,1.4,t))
    return p

def jug():
    return disk(7,0,8,3,.8,B)+disk(7,.8,8,3.6,5,G)+disk(7,5.8,8,2.5,1,B)+[
        b(7,6.8,8,3,3,3,G),b(7,9.8,8,4,.6,4,panel(G,"up","walnut")),
        b(4.7,9.4,8,2,.8,1.5,G),b(10,8,8,3,1,1,G),b(12,4,8,1,5,1,G),b(11,4,8,1,.9,1,G)]

def candle(x,y,z):
    return disk(x,y,z,1.65,.5,G)+[b(x,y+.5,z,1.6,3.3,1.6,P),b(x,y+3.8,z,.42,.5,.42,D),
        b(x,y+4.2,z,.8,1.2,.8,H,glow=15),b(x,y+5.4,z,.35,.5,.35,"butter",glow=15)]

def branches():
    out=disk(8,0,8,3.1,.9,B)+[b(8,.9,8,1.2,9,1.2,G),b(8,5.2,8,10,1,1,B)]+candle(8,9.9,8)
    for x in (3,13):out+=[b(x,5.2,8,1,2.2,1,G)]+candle(x,7.4,8)
    return out

def chandelier():
    out=[b(8,14,8,2,2,2,I),b(8,3,8,.8,11,.8,B)]
    for s in (-1,1):
        out.extend([b(8,2,8+s*5.3,12,1.8,1.2,I),b(8+s*5.3,2,8,1.2,1.8,9.4,I),
                    beam(8+s*2.64,6.1,8,.62,7.8,.62,B,"z",45*s)])
        for t in (-1,1):out+=candle(8+s*5.3,3.8,8+t*5.3)
    return out

def flames(x,y,z,w,h):
    return [q(x-w/2,y,z-.03,x+w/2,y+h,z+.03,{"north":"mc_fire_0!","south":"mc_fire_0!"},
              turn=("y",a,(x,y,z)),glow=15) for a in (-45,45)]

def brazier():
    p=disk(8,5,8,5,2,I)+disk(8,7,8,6,1.4,B)+disk(8,8.4,8,5.3,.6,H)
    for x in (4,12):
        for z in (5,11):p.append(b(x,0,z,1.5,5.2,1.5,I))
    return p+flames(8,8.95,8,10,7)+[b(8,9,z,7,.7,1.3,D) for z in (6,10)]

def hearth():
    p=[q(0,0,12,16,16,16,C),q(0,0,0,16,2,12,S),q(0,13,0,16,16,12,E),
       q(2,2,11,14,13,12,I),q(0,2,1,2,13,12,F),q(14,2,1,16,13,12,F)]
    p+=flames(8,2.1,7.2,10.5,10.7)
    for x in (4,6,8,10,12):p.append(b(x,2,3,.6,3,.6,I))
    return p+[b(8,2,4.6,11,1.7,1.6,W),b(8,4,3,12,.6,.7,I)]

def book(y=0):
    p=[b(8,y,8,13,.65,8.8,R),b(8,y+.65,8,.8,.9,9,B)]
    for s in (-1,1):
        p.append(b(8+3.2*s,y+.65,8,5.5,.8,8,P))
        for i in range(5):p.append(b(8+3.2*s,y+1.45,10-i,3.7-(i%3)*.6,.1,.18,R if i==0 else W))
    return p+[b(8.7,y+.75,3.2,.52,.24,1.2,G)]

def desk():
    out=[b(8,13,9,16,1.6,13,W),b(8,14.6,11,9,.22,6,P),
         b(14,14.6,12,1.6,1.4,1.6,I),b(8,10,9,13,3,11,O),stud(8,11.5,3.4)]
    for x in (2,14):
        for z in (4,14):out.append(b(x,0,z,1.5,13,1.5,W))
    return out+[b(7,14.83,11,4,.09,.2,I),b(7.4,14.83,10,3,.09,.2,I),
                b(2.4,14.6,9,.5,.4,5,T)]

def scrolls():
    p=[b(8,0,8,15,1,11,W),b(8,15,8,15,1,11,W),b(1,1,8,1,14,11,O),b(15,1,8,1,14,11,O),
       b(8,1,13,13,14,1,W),b(8,7.5,8,13,1,11,O)]
    for y,n in ((1,4),(8.5,3)):
        for i in range(n):
            x=3.4+3*i
            p.extend([b(x,y,7.8,2.6,2.6,9,P),b(x,y+1,3.2,1,.7,.25,B),
                      b(x,y-.01,7,2.78,2.7,1,R)])
    return p

def shrine():
    p=[b(8,0,8,13,1,9,B),b(8,1,8,12,1,8,G),b(8,2,8,10,6,6,PREFIX+"swan"),
       b(8,8,8,12,.8,8,G),b(8,8.8,8,10,1.4,6,B),b(8,10.2,8,7,1.3,4,G),
       b(8,11.5,8,1.4,2,1.4,B),b(8,13.5,8,2,1.2,2,H,glow=10)]
    for x in (3,8,13):
        for z in (5,11):p.append(b(x,2,z,1,6,1,G))
    for x in (5.4,10.6):p.append(stud(x,5,4.94,"ruby",.8))
    return p

def coffer():
    p=[b(8,0,8,14,7,10,W),b(8,7,8,14,2,10,O),b(8,9,8,14,1.4,8,O),b(8,10.4,8,14,1,5,O)]
    for x in (3,13):
        p.extend([b(x,0,8,1,9.1,10.3,I),b(x,9.1,8,1,1.45,8.2,I),b(x,10.55,8,1,1,5.2,I)])
        for y in (1,6,8):p.append(stud(x,y,2.85,B,.32))
    return p+[b(8,4.5,2.8,2.4,3.5,.5,G),stud(8,5.8,2.44,I,.4)]

def lute():
    p=[b(8,0,8,8,1,5,D),b(8,1,9,.9,9,.9,D),b(8,1,8,5,5,2.5,O),
       b(8,2,8,7,3,2,T),b(8,6,8,3,1.4,2,O),b(8,7.4,8,1.4,6.1,1.4,W),
       b(8,13.5,8,2,1.7,1.8,O),b(8,4.5,6.64,1.5,1.5,.25,I),b(8,2,6.6,3,.55,.5,D)]
    for x in (7.65,8.35):p.append(b(x,2.4,6.55,.13,11.3,.14,G))
    return p+[b(8,14,8,3,.45,.55,G)]

def harp():
    p=[b(8,0,8,14,1,5,O),b(13,1,8,1.5,13,2,T),b(8,13,8,11.5,1.8,2,T),
       beam(5.25,7.4,8,2,13.6,3,W,"z",22.5),b(13,14,8,2,1.7,2,G)]
    for i in range(6):p.append(b(4.6+i*1.35,12.95-min(12,2.3+i*3.2),8,.16,min(12,2.3+i*3.2)+.2,.16,G))
    return p

def loom():
    p=[b(8,1,8,13,1.5,2,O),b(8,14,8,15,1.4,2,T),b(8,2.5,8,10,7,.7,panel(R,"north",PREFIX+"sun_arms")),
       b(8,9,7,14,.6,.8,B)]
    for x in (1.5,14.5):p.extend([b(x,0,8,2,1,9,W),b(x,1,8,1.5,13,2,O)])
    for x in range(4,13):p.append(b(x,9.5,8,.18,4.5,.18,L))
    return p

def wheel():
    p=[b(8,1,8,15,1.4,5,O),b(5.5,2.4,9,1,6,1,W),b(5.5,7.5,8,1.6,1.6,4,B),
       b(14,2.4,8,1,9,1,T),b(14,8,8,2,3,2,P),b(12,8,8,4,.25,.25,L)]
    for x in (2,14):p.append(b(x,0,8,1.4,1,4,W))
    for a in (0,45,90,135):p.append(beam(5.5,8.3,7,.38,9,.45,T,"z",a))
    for dx,dy,a in ((0,4.7,0),(0,-4.7,0),(4.7,0,90),(-4.7,0,90),
                    (3.32,3.32,-45),(-3.32,3.32,45),(3.32,-3.32,45),(-3.32,-3.32,-45)):
        p.append(beam(5.5+dx,8.3+dy,7,4.2,.8,1,W,"z",a))
    return p

def chess():
    p=[b(8,0,8,14,.7,14,W)]
    for i in range(8):
        for j in range(8):
            if (i+j)%2==0:p.append(b(2.75+1.5*i,.7,2.75+1.5*j,1.5,.15,1.5,L))
    for i,j,h,m in ((0,0,2,B),(4,1,3,B),(5,3,1,B),(3,4,1,P),(2,5,2,P),(6,6,3,P),(7,7,2,P)):
        x,z=2.75+1.5*i,2.75+1.5*j
        p.extend([b(x,.7,z,1.05,.45,1.05,m),b(x,1.15,z,.58,h,.58,m),b(x,1.15+h,z,.9,.65,.9,m)])
    return p

def guardian(winged):
    p=[b(8,0,8,13,1.5,13,C),b(8,1.5,8,12,.6,12,E),b(8,2.1,9,6,6,7,S),
       b(8,8.1,6,6,5,5,S),b(8,6,7,5,3,4,E),b(8,7.9,6,6.4,.7,5.4,B)]
    for s in (-1,1):
        x=8+2*s
        p.extend([b(x,2.1,6,1.6,4.4,2,S),b(x,2.1,4.6,2,1.3,2,E),
                  b(x,9,3.3,.8,1,.45,I),b(x,12,6,1.45,2.8,1.4,E)])
        if winged:
            for i in range(3):p.append(b(8+s*(3.35+i*.85),5+i,9+i,1.25,6+i,4.8-i,C if i%2 else E))
        else:p.append(b(8+3.1*s,2.1,10,1.9,3.1,4.4,S))
    if winged:p.extend([b(8,8.7,2.5,2.5,1.6,2.5,T),b(8,8,1.5,1.6,.8,1,G)])
    else:p.extend([b(8,8.2,2.6,3,1.9,2.8,E),b(8,9.1,1,1.6,.9,.55,C)])
    return p

def pieces():
    for k,title in (("slate","Blue Tower Ridge"),("pantile","Wine Tower Ridge")):
        yield Piece(k+"_ridge",title,"$"+k+" brick","prop",lambda k=k:ridge(k),count=2,
                    boxes=((0,0,0,16,3,16),(2,3,0,14,6,16),(4,6,0,12,9,16),(6,9,0,10,12,16)))
    for k in ("foot","shaft","crown"):
        yield Piece(k,"Abbey Column "+k.title(),"$honey $ashlar "+dict(foot="stone_slab",shaft="quartz",crown="chiseled_stone_bricks")[k],
                    "prop",lambda k=k:pillar(k),count=2)
    for left in (True,False):
        hand="left" if left else "right"
        boxes=tuple((16-w if left else 0,y,0,16 if left else w,y+h,16)
                    for y,h,w in ((0,4,3),(4,4,5),(8,3,8),(11,3,12),(14,2,16)))
        yield Piece("arch_"+hand,"Gate Arch · "+hand.title(),"$ashlar "+("stone_stairs" if left else "stone_brick_stairs"),
                    "prop",lambda left=left:arch(left),boxes=boxes)
    yield Piece("key","Gilt Arch Keystone","$ashlar gold_nugget","prop",key,boxes=((0,13,0,16,16,16),(5,6,0,11,13,16)))
    yield Piece("corbel","Abbey Corbel","$ashlar stone_slab","prop",corbel,count=2,
                boxes=((2,0,12,14,14,16),(1,13,0,15,16,16),(3,7,5,13,13,16)))
    yield Piece("merlon","Capped Battlement","$ashlar $ashlar_slab","prop",merlon)
    yield Piece("slit","Splayed Castle Window","$flint $ashlar_slab","prop",slit,
                boxes=((0,0,0,7,16,16),(9,0,0,16,16,16),(7,0,0,9,2,16),(7,14,0,9,16,16)))
    yield Piece("rose","Abbey Rose Window","$ashlar blue_stained_glass red_stained_glass glowstone_dust","prop",rose,light=7)
    yield Piece("oriel","Projecting Oriel Window","$honey spruce_planks green_stained_glass","prop",oriel,light=3)
    yield Piece("stud","Oak and Lime Studwork","oak_log calcite clay_ball","prop",lambda:timber(False),"wood",4)
    yield Piece("cross","Crossed Oak and Lime","$stud stick","prop",lambda:timber(True),"wood")
    yield Piece("spire","Gilded Spire Finial","$slate gold_ingot lightning_rod","prop",lambda:
                disk(8,0,8,6,2,C)+disk(8,2,8,4,2,S)+[b(8,4,8,2,5,2,B),b(8,11,8,1,5,1,G)]+disk(8,9,8,2.5,3,G))
    yield Piece("gate","Lifting Portcullis","iron_bars iron_bars iron_chain $ashlar","gate",gate_item,"metal")
    yield Piece("bell","Belfry Bell","bell stripped_spruce_log iron_nugget","bell",bell,"metal")
    for k,(house,_,_,dye) in HOUSES.items():
        for style,title,extra in (("banner","Wall Standard","stick"),("runner","Carpet","string"),
                                  ("pennon","Hanging Pennon","iron_nugget"),("glass","Lancet","glass")):
            yield Piece(k+"_"+style,house+" "+title,dye+"_wool gold_nugget $honey "+extra,
                        "prop" if style=="glass" else "standard" if style=="banner" else "cloth",lambda k=k,s=style:glazing(k) if s=="glass" else cloth(k,s),
                        "stone" if style=="glass" else "cloth",2,light=5 if style=="glass" else 0)
    chair=((1,0,2,15,8,14),(1,8,11,15,16,14))
    yield Piece("throne","Hart Throne","dark_oak_stairs gold_ingot red_wool $stag_banner","chair",lambda:seat(True),"wood",boxes=chair)
    yield Piece("crest","Hart Throne Crown","$stag_banner dark_oak_slab gold_nugget","prop",crest,"wood")
    yield Piece("chair","High Hall Chair","spruce_stairs white_carpet $stud","chair",seat,"wood",boxes=chair)
    yield Piece("bench","Feasting Bench","spruce_slab stick $stud","chair",lambda:seat(bench=True),"wood",2)
    yield Piece("table","Joining Trestle Table","$stud spruce_slab spruce_slab","table",table,"wood",2)
    for k,title,recipe,make,mat,kind,light in [
        ("place","Pewter Place Setting","iron_nugget bowl gold_nugget $stud",setting,"metal","prop",0),
        ("bread","Bread Trencher","bread bread oak_slab $stud",loaf,"wood","prop",0),
        ("roast","Great Hall Roast","cooked_chicken carrot $place",supper,"metal","prop",0),
        ("goblets","Pair of Gilt Goblets","gold_ingot sweet_berries $stud",lambda:cup(5,6)+cup(11,10),"metal","prop",0),
        ("ewer","Banquet Ewer","gold_ingot glass_bottle $stud",jug,"metal","prop",0),
        ("candles","Three Branch Candlestand","candle candle candle gold_nugget $stud",branches,"metal","prop",13),
        ("sconce","Abbey Candle Sconce","candle iron_nugget $honey",lambda:[b(8,3,15,4,8,2,B),b(8,5,11,1,1,7,G)]+candle(8,6,8),"metal","prop",12),
        ("chandelier","Great Hall Chandelier","iron_bars iron_chain $candles",chandelier,"metal","prop",15),
        ("brazier","Watchfire Brazier","campfire iron_bars $basalt",brazier,"metal","prop",15),
        ("hearth","Carved Abbey Hearth","campfire $ashlar iron_nugget",hearth,"stone","prop",14),
        ("desk","Illuminator's Desk","$table paper ink_sac",desk,"wood","prop",0),
        ("book","Illuminated Book of the Hart","book gold_nugget red_dye $stud",book,"wood","prop",0),
        ("scrolls","Chancery Scroll Rack","$stud paper paper string",scrolls,"wood","prop",0),
        ("shrine","Abbey Reliquary","$honey gold_ingot amethyst_shard lantern",shrine,"metal","prop",9),
        ("coffer","Banded Dowry Coffer","$stud chest iron_nugget",coffer,"wood","coffer",0),
        ("lute","Minstrel's Lute","$stud string stick",lute,"wood","lute",0),
        ("harp","Minstrel's Harp","$stud string gold_nugget",harp,"wood","harp",0),
        ("loom","Tapestry Frame","$sun_banner loom stick",loom,"wood","prop",0),
        ("wheel","Abbey Spinning Wheel","$stud white_wool string",wheel,"wood","prop",0),
        ("chess","Hall Chessboard","$stud bone charcoal",chess,"wood","prop",0),
        ("map","Map of the Three Keeps","$stud paper compass",lambda:[
            b(8,3,14,14,12,.45,panel(L,"north","citadel_map")),b(8,2,14,16,1,1.4,W),b(8,15,14,16,1,1.4,W),
            b(8,15,15,1,1,2,B)],"wood","cloth",0),
        ("griffin","Gilded Gate Griffin","$ashlar feather gold_nugget",lambda:guardian(True),"stone","prop",0),
        ("hound","Limestone Courtyard Hound","$honey bone gold_nugget",lambda:guardian(False),"stone","prop",0),
    ]:
        yield Piece(k,title,recipe,kind,make,mat,light=light)

def hanging(k,above,below):
    m=PREFIX+k
    p=[]
    top=16 if above else 14
    bottom=0 if below else 4
    if above:
        p.append(b(8,bottom,13,12,top-bottom,.6,m))
        for x in (2.65,13.35):
            p.append(b(x,bottom,12.65,.42,top-bottom,.12,G))
        for x in (4,8,12):p.append(b(x,bottom,12.58,.5,top-bottom,.22,C if k=="swan" else m))
    else:
        p.extend(cloth(k,"banner")[-2:])
        p.extend([b(8,14,13,16,1,1.3,T),b(8,2,13,12,12,.6,panel(m,"north",m+"_arms")),
                  b(8,0,13,12,2,.6,m)])
        for x in (2.65,13.35):p.append(b(x,0,12.65,.42,2,.12,G))
    if not below:
        p.extend([b(8,3.5,13,12,.5,.72,G),b(8,2,13,12,1.5,.6,m)])
        for x in (3,5,8,11,13):p.append(b(x,0,13,1.4,2,.6,G if x==8 else m))
        p.append(beam(8,7,12.4,2,2,.25,G,"z",45))
    return p

def states(p,loc,save):
    v={}
    if p.kind=="gate":
        for upper,half in enumerate(("lower","upper")):
            for op in (False,True):
                suf="_"+half+("_raised" if op else "")
                if op and not upper:
                    # The completely retracted lower cell must draw nothing.
                    ref=save(suf,[])
                else:ref=save(suf,gate(upper,op))
                oriented(v,ref,",half="+half+",open="+str(op).lower())
    elif p.kind=="standard":
        for a in (False,True):
            for d in (False,True):
                ref=save("_"+str(int(a))+str(int(d)),hanging(p.key.split("_")[0],a,d)) if a or d else loc
                oriented(v,ref,",up="+str(a).lower()+",down="+str(d).lower())
    elif p.kind=="coffer":
        opened=[b(8,0,8,14,1,10,W),b(8,1,8,12,5,8,D),b(8,1,3.5,14,6,1,O),
                b(8,1,12.5,14,6,1,O),b(1.5,1,8,1,6,8,W),b(14.5,1,8,1,6,8,W),
                b(8,7,12.5,14,9,1.5,W),b(8,6,3,2.4,1,.55,G)]
        for x in (3,13):opened.extend([b(x,0,8,1,7.1,10.3,I),b(x,7.1,12.5,1,8.9,1.75,I)])
        oriented(v,loc,",open=false")
        oriented(v,save("_open",opened),",open=true")
    elif p.kind=="table":
        for l in (False,True):
            for r in (False,True):
                ref=save("_"+str(int(l))+str(int(r)),table(l,r)) if l or r else loc
                oriented(v,ref,",clockwise="+str(l).lower()+",counterclockwise="+str(r).lower())
    else:return None
    return {"variants":v}

def chapter():
    import sys
    kit=sys.modules[__name__]
    def pg(title,icon,keys,*lines):return page(kit,title,icon,lines,keys)
    return dict(title="Castles of the Three Banners",icon="jugcraft:citadel_griffin",pages=[
        pg("Lay the curtain wall","merlon","ashlar honey basalt flint merlon corbel slit rose oriel",
           "Start a tower seven blocks across. Leave a five-block room inside. Mix short runs of flint into grey ashlar. Put the narrow windows at eye height and leave the corners solid.",
           "Use a stonecutter for stairs, double yields of slabs and matching walls. Cap every other block with a merlon. Set corbels below a projecting wall walk."),
        pg("Build the gatehouse","gate","foot shaft crown arch_left key arch_right gate bell griffin hound",
           "Face the courtyard. Stand the columns three clear blocks apart. At least three blocks above the path, set the left arch, keystone and right arch across that gap while looking at the entrance.",
           "Place one two-high portcullis per lane. Use one to lift up to sixteen adjoining unpowered sections. Touch the rail overhead to lower it. For synchronized gates, run redstone to every section. Ring the bell by hand."),
        pg("Roof and upper rooms","spire","stud cross slate slate_ridge pantile pantile_ridge spire",
           "Build a lighter timber floor above the masonry. Run stair courses up both sides of an odd-width roof and aim the ridge pieces along the peak. Finish the tower with a gilt finial."),
        pg("Choose a house","swan_banner","stag_banner stag_runner stag_glass stag_pennon swan_banner swan_runner swan_glass swan_pennon sun_banner sun_runner sun_glass sun_pennon",
           "The Hart wears claret, the Swan wears blue and the Sun wears sea green. Stack matching standards vertically to hang one long banner. Match it to the lancets. Lay carpets down the aisle and hang pennons beneath the beam."),
        pg("Set the great hall","throne","throne crest chair bench table place bread roast goblets ewer candles sconce chandelier brazier hearth",
           "Place a crown directly above the matching throne, facing the same way. Use the seats with a free hand. Trestle tables join side by side. Set plates, bread and the roast on top as permanent decorations."),
        pg("Furnish the gallery","harp","desk book scrolls shrine coffer lute harp loom wheel chess map",
           "Store possessions in a coffer. Touch the strings of the harp or lute from left to right for higher notes. Set the manuscript on a desk. Frame a quiet wall with a map and scrolls, or arrange a weaving room around the tapestry.")])
