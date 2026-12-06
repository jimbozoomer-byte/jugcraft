"""Winter County Fair. Original north-facing joinery, felt animals and woven pictures in model pixels."""
from asset_png import save_rgba
import json
from home_art import model, box, noise, paint, color, palette, panel, octagon, stamp
from blush_art import bar as b, disk
from santa_table import LOAD_CONDITIONS
import lineage

W, O, D, H, B, G, I, L, P, T, R, V, S, J, C, A, F, K = (
    "walnut oak ebony honey bronze gilt iron linen cream chalk ruby wine pine jade coffee butter leaf clay").split()
INK = "fair_ink"
MINT = "fair_mint"
PINK = "fair_rose"
BLUE = "fair_lake"
PURPLE = "fair_heather"
LILAC = "fair_lilac"
GLOW = "fair_glow"
NAVY = "fair_navy"
DYES = {
    INK:"171724 222332 272a3a 333545 444357",
    MINT:"72ab9c 89c5ac 9edec0 acebd2 c5f7e4",
    PINK:"c35d77 d9778c eb93a0 f5a9b0 ffc2c4",
    BLUE:"183e49 215667 246574 30788a 368797",
    PURPLE:"493357 5b426d 715189 865e9e 976ead",
    LILAC:"a386c3 b698d3 c8b0e4 d9bff1 e7d4f9",
    GLOW:"ef9934 ffb945 ffd876 ffea95 fff5c7",
    NAVY:"172846 22335a 283d69 304979 465987",
}
# Material, woven collection, deep cloth, light trim, central animal, wool dye.
LINES = [
    ("winter_velvet","Northern Hart",BLUE,MINT,"hart","cyan"),
    ("hearth_fleece","Bramble",V,PINK,"hedgehog","red"),
    ("sunny_down","Buttercup",NAVY,A,"duck","yellow"),
    ("pearl_flake","Moon Garden",PURPLE,LILAC,"snail","purple"),
]
# 17-pixel counted-thread pictures. Ink, cream, gold and the lighter thread contrast with each ground.
PICTURES = {
    "hart":[
        "..c...........c..","..c.c.......c.c..",".cc.c.......c.cc.","..ccc.......ccc..",
        "....cc.....cc....",".aaa.c.....c.aaa.","..aahhhhhhhhhaa..","...ahhhhhhhhha...",
        "....hhahhhahh....","....hddhhhddh....","....hddhhhddh....","....hhccccchh....",
        ".....hcrrrch.....","......ccrcc......",".....aaacaaa.....","......aagaa......",".......aga......."],
    "hedgehog":[
        ".......r.r.......","......rrrrr......",".......rrr.......","........r........",
        ".....a.a.a.a.....","...aahhhhhhhha...","..ahhhahhahhhha..",".ahhahhhhhahhhha.",
        "..hhhhhccccchhh..",".hhahhccccccchha.","..hhhccdcccdcchh.",".ahhhccdcccdcccha",
        "..hhhcpccdcccpch.",".ahhhhcccccccchha","..hhhhhcccccchhh.","...aaahhhhhhhaa..","....hh.......hh.."],
    "duck":[
        ".......aaa.......","......agaga......","......aaaaa......",".....ccccccc.....",
        "....ccccccccc....","....ccdcccdcc....","....ccdcccdcc....","....cppgggppc....",
        ".....cgggggc.....","......ccgcc......",".a...ccccccc...a.",".ca.ccacccacc.ac.",
        "..ccccaaaaacccc..","...cccaagaaccc...","....ccccccccc....",".....gg...gg.....","....ggg...ggg...."],
    "snail":[
        ".............c.c.",".............d.d.","...aaaaa.....a.a.","..accccca....a.a.",
        ".acaaaacca..aaaaa","acacccaacca.aapap","acaacccaaca.aaaaa","acaaagcaaca.aaaa.",
        "acacccaaaca.aaaa.","acaaaacccca.aaaa.",".acaaaaaaa.aaaaa.",
        "..acccccc.aaaaaa.","...aaaaaaaaaaaa..",".aaaaaaaaaaaaa...","ccccccccccccc....",
        ".................","................."],
}
PRIZES = [
    ("yield","Golden Sheaf",S,MINT,["..g..",".ggg.","gagag",".gag.","gagag",".gag.","..g.."]),
    ("vigour","Swift Heart",V,PINK,[".gg.gg.","ggggggg","gaggggg",".ggggg.","..ggg..","...g..."]),
    ("fertility","Twin Leaves",BLUE,J,[".....gg","....ggg","gg..ag.", "ggg.g..",".gagg..","...g...","...g..."]),
    ("hardiness","Winter Star",NAVY,LILAC,["...g...",".g.g.g.","..ggg..","gggaggg","..ggg..",".g.g.g.","...g..."]),
]

def colors(name):
    return [color(s) for s in DYES[name].split()] if name in DYES else palette(name)


def cloth(name):
    p=colors(name)
    return paint(16,lambda x,y:p[1+(x+y)%2+(noise(x//3,y//3)>73)])


def embroidery(base,edge,animal,mask=None):
    # The border is woven only along exposed rug sides. Adjacent mats share an uninterrupted ground.
    inks={"b":base,"a":edge,"c":P,"g":G,"d":INK,"h":C,"p":PINK,"r":R}
    yarn={k:colors(v) for k,v in inks.items()}
    chart=PICTURES[animal]
    def thread(x,y):
        dx,dy=abs(2*x-31),abs(2*y-31)
        n,e,s,w=(True,)*4 if mask is None else tuple(not mask&(1<<i) for i in range(4))
        margin=min(y if n else 99,31-x if e else 99,31-y if s else 99,x if w else 99)
        dot="b"
        if margin==0:dot="a"
        elif margin==2:dot="g" if (x+y)%3 else "c"
        elif margin==4:dot="a" if (x+y)%2 else "b"
        elif (dx,dy) in ((17,17),(21,21),(19,21),(21,19),(21,1),(1,21)):dot="g"
        elif (dx,dy) in ((19,19),(19,1),(1,19),(21,3),(3,21)):dot="c"
        elif 7<=x<24 and 7<=y<24:
            dot=chart[y-7].ljust(17)[x-7]
            if dot==".":dot="b"
        return yarn[dot][1+(x+y)%2+(noise(x//2,y//2)>69)]
    return paint(32,thread)


def textures():
    out={k:cloth(k) for k in DYES}
    for _,_,deep,edge,animal,_ in LINES:
        key="fair_"+animal
        out[key]=embroidery(deep,edge,animal)
        for mask in range(16):
            out[key+"_rug_"+str(mask)]=embroidery(deep,edge,animal,mask)
    return out


def beam(x,y,z,w,h,d,mat,axis,angle):
    return b(x,y-h/2,z,w,h,d,mat,turn=(axis,angle,(x,y,z)))


def feet(y,mat=W,inset=5,height=4):
    return [b(8+i*inset,y,8+j*inset,1.5,height,1.5,mat) for i in (-1,1) for j in (-1,1)]


def eyes(x,y,z,gap=1.63):
    return [b(x+i*gap,y,z,.78,1.13,.38,INK) for i in (-1,1)]+[
        b(x+i*gap+.14,y+.68,z-.21,.25,.29,.08,T) for i in (-1,1)]


def scarf(x,y,z,deep,edge):
    return [b(x,y,z,6.75,1.4,5.85,deep),b(x,y+.24,z,6.83,.32,5.92,edge),
            b(x-1.4,y-1.95,z-2.93,1.6,2.95,.55,deep),b(x-1.4,y-1.58,z-2.94,1.65,.35,.6,edge),
            b(x-.4,y+.28,z-3.04,.85,.85,.4,G)]


def plush(animal,deep,edge):
    # Distinct silhouettes even without the color and thread details.
    if animal=="hart":
        p=[b(8,1,9,6,5.4,5,H),b(8,1.3,6.18,3.8,4.1,.7,P),b(8,6.9,7.85,7,5,5.7,H),
           b(8,6.95,4.35,4.2,2,1.55,P),b(8,7.78,3.36,1.95,1.38,.77,R),
           b(8.42,8.58,2.95,.58,.39,.1,PINK)]
        p+=eyes(8,9,4.93,2)+scarf(8,5.8,8,deep,edge)
        for i in (-1,1):
            p+=[b(8+i*2.37,0,6.4,2.65,2.25,3.9,C),b(8+i*2.37,1.64,6.4,2.67,.55,3.95,L),
                beam(8+i*3.24,3.9,8.5,1.47,3.35,2,H,"z",i*22.5),
                beam(8+i*4.21,10.36,7.9,2.3,1.45,1.5,H,"z",i*22.5),
                beam(8+i*4.21,10.36,7.1,1.25,.7,.15,PINK,"z",i*22.5),
                b(8+i*2.13,11.78,8.4,.94,3.1,1,C),b(8+i*2.95,12.61,8.4,1.6,.82,1,C),
                b(8+i*3.75,12.61,8.4,.87,2.83,1,C),b(8+i*2.13,14.57,8.4,1,.55,1.1,G)]
        return p
    if animal=="duck":
        p=octagon(8,1,8.8,4.35,4.9,T)+[b(8,5.8,7.25,7.5,5.55,6.35,P),b(8,7.07,3.4,4.3,1.25,1.9,A),
            b(8,6.85,3.5,3.7,.38,1.55,K),beam(8,4.58,12.8,3.85,3.3,1.5,P,"x",22.5)]
        p+=eyes(8,8.61,4.04,1.86)+scarf(8,5.05,6.78,deep,edge)
        p+=disk(8,11.35,7.25,2.5,.56,G)+disk(8,11.91,7.25,2.06,1.32,A)
        for i in (-1,1):
            p+=[b(8+i*2.04,0,6.4,3.13,1.12,3.85,A),beam(8+i*4.33,3.84,8.5,1.6,3.6,4.2,P,"x",-22.5),
                b(8+i*2.54,7.45,4.03,1,.58,.22,PINK),b(8+i*1.54,13.22,6.68,.77,1.1,.83,G)]
        return p+[b(8,13.22,6,.82,1.7,.8,G),b(8,12.34,5.09,.87,.74,.25,R)]
    if animal=="hedgehog":
        p=octagon(8,.58,9.18,5.21,8.63,C)+octagon(8,9.21,9.18,4.2,1.3,H)
        for y,z in [(3,7),(6,8.5),(9,9)]:
            for i in (-1,1):
                p.append(beam(8+i*(4.87 if y<9 else 4),y,z,2.25,2.75,3.7,H if y==6 else O,"z",i*-22.5))
        p+=[b(8,1.4,4.75,7.8,6.8,3.3,P),b(8,3.8,2.78,2.8,1.88,1.4,L),b(8,4.83,1.94,1.36,1,.75,INK)]
        p+=eyes(8,5.75,3,2.23)
        for i in (-1,1):
            p+=[b(8+i*2.75,0,5.8,2.16,1.9,2.5,C),b(8+i*3.34,2,3.05,1.5,1.76,1.35,H),
                b(8+i*2.76,4.84,3,.98,.52,.23,PINK),b(8+i*3.7,7.3,5.5,1.6,1.57,1.24,K)]
        return p+disk(8,10.51,8.3,2.5,.93,edge)+disk(8,11.44,8.3,2.08,1.58,deep)+disk(8,13.02,8.3,1.04,1.48,edge)
    p=octagon(8,.05,8,5.05,2.03,LILAC)+[b(8,1.34,4.4,6,5.32,4,P),b(8,5.89,4.5,7.4,3.1,4.5,P)]
    p+=eyes(8,7,2.12,1.9)+scarf(8,4.32,4.83,deep,edge)
    p+=[b(8,1.9,10,7.8,10,7.8,deep),b(8,3,10,8.1,7.8,10,edge),
        b(8,4,10,8.38,6,7.6,deep),b(8,5.1,10.6,8.52,3.9,4.45,edge),
        b(8,6,10.3,8.68,1.8,2.1,G),b(8,11.9,10,5,.91,5,edge)]
    for i in (-1,1):
        p+=[beam(8+i*1.88,10.18,4.6,.63,3.05,.63,L,"z",-i*22.5),
            b(8+i*2.56,11.35,4.6,1.28,1.34,1.27,G)]
    return p

def parcel(material,deep,edge):
    if material=="winter_velvet":
        parts=[]
        for i,z in enumerate((5.3,8.4,11.5)):
            parts += [b(8,0,z,11,2.8,3,deep if i!=1 else edge),b(8,2.8,z,10,.58,2,deep if i!=1 else edge),
                      b(8,0.01,z,2.1,3.41,3.12,L),b(8,3.42,z,1.12,.18,1.2,G)]
        return parts
    if material=="hearth_fleece":
        p=octagon(8,0,8,5.6,1,W)+octagon(8,1,8,6,3.6,"reed")+octagon(8,4.6,8,6.28,.8,H)
        for x,z,h,t in [(5,6,2.7,P),(9,5,2,L),(11,8,3.7,P),(6,10,4,T),(9,11,2.33,L)]:
            p+=disk(x,5.4,z,2.06,h,t)+disk(x,5.4+h,z,1.45,.8,t)
        return p+[b(8,1.5,1.97,2.42,2.75,.21,edge),b(8,2.5,1.81,1,.81,.14,deep)]
    if material=="sunny_down":
        p=disk(8,0,8,3.4,.68,W)+disk(8,.68,8,3.23,4.33,deep)+disk(8,4.99,8,3.46,.69,G)
        for x,z,angle,h in [(5.57,8,22.5,7),(10.21,8,-22.5,6),(8,9,0,9),(8,6,0,5)]:
            p += [beam(x,5.4+h/2,z,.52,h,.6,H,"z",angle),
                  beam(x,5.83+h/2,z,1.97,h-1.88,.75,edge if angle else P,"z",angle),
                  beam(x,5.83+h/2,z-.45,.25,h-1.88,.2,L,"z",angle)]
        return p
    p=octagon(8,0,8,5,.59,deep)+octagon(8,.59,8,5.57,.67,G)+octagon(8,1.26,8,4.9,.27,edge)
    for x,z,h in [(5,7,1.4),(8,8,2.6),(10,6,1.7),(7,11,1.23),(11,9,1.3)]:
        p+=disk(x,1.53,z,1.28,h-.35,LILAC)+disk(x,1.18+h,z,.89,.68,P)+[b(x-.36,1.87+h,z,.41,.11,.41,T)]
    return p


def textile(kind,deep,edge,animal):
    pic="fair_"+animal
    if kind=="toy":return plush(animal,deep,edge)
    if kind=="weave":return [b(8,0,8,16,16,16,deep)]
    if kind=="hanging":
        p=[b(8,2.02,14.83,12,12,.85,panel(deep,"north",pic)),b(8,14.4,14.78,15,.8,.8,H)]
        for x in (2.9,13.1):
            p += [b(x,13.94,14.8,1.27,1.38,1.3,edge),b(x,14.42,15.56,.71,.74,.85,W)]
        return p+[b(x,1 if x%2 else .56,14.85,.64,1.46 if x%2==0 else 1.02,.55,G if x in (3,12) else edge) for x in range(3,14)]
    if kind=="stool":
        return feet(0,W,4.7,4.82)+[b(8,4.82,8,12.63,1.26,12.63,W),
                b(8,6.08,8,13.15,1,13.15,deep),b(8,7.08,8,13.22,.38,13.22,edge),
                b(8,7.46,8,12.96,1.18,12.96,panel(deep,"up",pic))]
    if kind=="lamp":
        return disk(8,0,8,3.36,.85,W)+disk(8,.85,8,2.86,.42,G)+disk(8,1.27,8,1.81,2.12,deep)+[
            b(8,3.39,8,1,4.64,1,B),b(8,8,8,8.2,5.2,8.2,{"*":pic+"!","up":GLOW,"down":GLOW},glow=12),
            b(8,7.56,8,8.62,.46,8.62,edge),b(8,13.2,8,8.5,.44,8.5,G),
            b(8,13.64,8,1,1.23,1,G),b(5.24,5.71,6.8,.24,1.91,.24,B),b(5.24,5.08,6.8,.57,.65,.57,G)]
    if kind=="throws":
        p=[]
        for y,x,z,t in [(0,8,8,deep),(1.95,8.8,7.8,edge),(3.9,7.6,8.4,deep)]:
            p+=[b(x,y,z,12.1,1.95,10.1,panel(t,"up",pic) if y>3 else t),
                b(x,y+.76,z-5.08,11.53,.49,.22,P),b(x,y+.91,z-5.22,10.96,.22,.08,t)]
        return p
    if kind=="hamper":
        p=octagon(8,0,8,5.47,1.22,W)+octagon(8,1.22,8,5.98,6.55,"reed")+octagon(8,7.77,8,6.3,.8,H)
        p+=[b(8,8.57,8,8.48,1.1,10,deep),b(8,2.78,1.48,7.63,6.89,.83,panel(deep,"north",pic)),
            b(8,8.57,2.46,7.63,1.1,1.34,deep)]
        for x in range(5,12):p.append(b(x,2,1.46,.55,.83,.54,edge))
        for i in (-1,1):
            p += [b(8+i*5.21,8.53,8,.56,4.31,1.05,O),beam(8+i*4.36,13.11,8,2.5,.65,1.06,O,"z",-i*45)]
        return p+[b(8,13.69,8,7.52,.67,1.07,W)]
    raise KeyError(kind)


def medal(deep,edge,symbol):
    p=[b(8,0,14,10,15.4,2,W),b(8,.55,12.85,9.2,14.32,.42,O)]
    for i in (-1,1):
        p+=[beam(8+i*1.7,5.45,12.18,2.51,7.35,.5,deep,"z",i*22.5),
            beam(8+i*1.7,5.45,11.89,.48,7.35,.15,edge,"z",i*22.5)]
    for a in (0,45):
        p.append(beam(8,10.3,11,6.26,6.26,1,deep,"z",a))
    p+=[b(8,7.52,10.16,5.56,5.56,.79,edge),b(8,7.82,9.65,4.96,4.96,.33,deep)]
    return p+list(stamp(symbol,8+.28*len(symbol[0]),10.3+.28*len(symbol),9.22,.56,.31,{"g":G,"a":P}))


def champion():
    p=octagon(8,0,8,5.83,1.12,D)+octagon(8,1.12,8,5.24,3,W)+octagon(8,4.12,8,5.42,.48,G)
    p+=[b(8,1.65,2.7,5.33,1.9,.31,G),b(8,2.44,2.48,3.32,.29,.13,B)]
    p+=disk(8,4.6,8,2.72,.81,B)+disk(8,5.41,8,1.5,1.61,G)
    p+=disk(8,7,8,2.5,1.06,G)+disk(8,8.06,8,3.46,2.82,G)+disk(8,10.88,8,3.72,.64,A)
    p+=disk(8,11.52,8,2.82,.05,B)
    for i in (-1,1):
        p += [b(8+i*4.17,10,8,2.02,.72,.86,G),b(8+i*5.06,8.06,8,.7,2.57,.85,G),
              beam(8+i*4.18,7.7,8,2.23,.78,.86,G,"z",i*22.5)]
    p+=[b(8,11.55,8,.47,2,.47,G)]
    return p+list(stamp(["..g..",".ggg.","ggagg",".ggg.","..g.."],9.86,15.92,7.49,.74,1,{"g":G,"a":T}))


def desk():
    p=feet(0,W,6,9.23)+[b(8,1.43,8,13.62,7.78,12.64,O),b(8,9.21,8,16,.87,14.84,H),
        b(8,1.37,1.56,14.1,.61,.54,W),b(8,2.53,1.48,8,6.6,.52,BLUE),
        b(8,8.74,1.42,8.12,.39,.73,G),b(8,2.49,1.41,8.12,.48,.71,MINT)]
    p+=list(stamp(["..g..",".ggg.","ggagg",".ggg.","..g.."],10.4,8.26,1,.96,.31,{"g":G,"a":P}))
    for i in (-1,1):
        p += [b(9+i*2.35,10.08,6,4.8,.49,6.6,V),b(9+i*2.23,10.57,6,4.39,.46,6.09,P),
              b(9+i*2.23,11.03,6,4.25,.11,5.92,T)]
        for j in range(4):p.append(b(9+i*2.21,11.14,4.2+j*.9,2.95-.37*(j%2),.06,.23,BLUE if j==0 else C))
    p += disk(3,10.08,10,1.3,1.65,INK)+disk(3,11.73,10,1,.34,G)
    p += [beam(3.53,13.43,10,.37,4.01,.39,H,"z",-22.5),beam(3.87,14.28,10,1.1,2.67,.47,P,"z",-22.5)]
    return p+disk(13.44,10.08,11,1.56,.46,W)+disk(13.44,10.54,11,1.22,1.2,G)+[b(13.44,11.74,11,.47,.56,.47,B)]


DIGITS=["111101101101111","010110010010111","111001111100111","111001111001111",
        "101101111001001","111100111001111","111100111101111","111001001001001",
        "111101111101111","111101111001111"]


def board(number):
    p=[b(8,0,8,10,.89,5.9,W),b(8,.89,8,1.69,3.34,1.69,O),b(8,4.23,8,10.52,11,2.14,W),
       b(8,4.9,6.87,9.42,9.61,.48,INK)]
    p+=list(stamp([DIGITS[number][i:i+3] for i in range(0,15,3)],10.23,13.42,6.42,1.49,.23,{"1":P}))
    return p+[b(x,14.07,7.12,.72,1.56,2.21,G) for x in (5,11)]


def yard(kind):
    if kind=="desk":return desk()
    if kind=="counter":return board(0)
    if kind=="canopy":
        p=[b(8,12,8,16,.89,15,W)]
        for i in range(8):
            x=i*2+1
            t=(R if i%2==0 else P)
            p+=[b(x,12.89,8,2,1.38,16,t),b(x,14.27,8,2,.8,9,t),
                b(x,15.07,8,2,.83,3,t),b(x,10, .39,2,2.89,.78,t),
                b(x,9.43,.39,1.48,.57,.78,G)]
        return p
    if kind=="pole":
        return [b(8,0,8,2.2,16,2.2,P)]+[b(8,y,8,2.23,2,2.23,R) for y in range(0,16,4)]+[
            b(8,y,8,2.68,.6,2.68,G) for y in (0,15.4)]
    if kind=="rope":
        p=[]
        for x in range(0,16,2):
            y=10+abs(7-x)*.41
            p+=[b(x+1,y,8,2,1.8,1.86,V),b(x+1,y+1.31,8,2,.52,1.88,R)]
        return p
    if kind=="finial":
        return disk(8,0,8,3.64,1.27,W)+disk(8,1.27,8,2,.77,G)+[b(8,2.04,8,1.82,10.8,1.82,B),
            b(8,12.6,8,3,.93,3,G)]+disk(8,13.53,8,1.33,2.27,A)
    if kind=="bunting":
        p=[]
        for i,t in enumerate((BLUE,R,A,S,PURPLE)):
            x=1.6+3.2*i
            y=13+abs(2-i)*.92
            p+=[b(x,y,8,3.2,1.01,.71,H),b(x,y-2.81,8,2.74,2.81,.46,t),
                b(x,y-3.86,8,1.89,1.05,.46,t),b(x,y-4.81,8,.92,.95,.46,G),
                b(x,y-.91,8,2.77,.38,.48,P)]
        return p
    if kind=="camera":
        p=[beam(4.3,4.63,8,1.12,9.59,1.12,O,"z",-22.5),
           beam(11.7,4.63,8,1.12,9.59,1.12,O,"z",22.5),
           beam(8,4.63,10.61,1.12,9.59,1.12,W,"x",-22.5),
           b(8,9,8,7.5,5.49,4.4,C),b(8,9,10.5,7.75,5.52,.78,INK)]
        for z,t in [(5.4,W),(4.76,INK),(4.12,W),(3.48,INK)]:p.append(b(8,9.92,z,4.1,3.85,.68,t))
        p+=[b(8,9.7,2.93,4.38,4.31,.65,G),b(8,10.03,2.51,3.68,3.64,.24,INK),
            b(8,10.76,2.36,2.35,2.24,.1,BLUE),b(8.55,12.1,2.27,.57,.54,.11,T),
            b(5.49,14.49,8,1,.62,1,R),b(10.32,14.49,8,1.31,1.15,1.55,I)]
        return p
    if kind=="scale":
        p=octagon(8,0,8,5.7,1.34,S)+[b(8,1.34,8,7.3,7.7,5.67,S),
            b(8,1.98,4.71,6.81,6.76,.93,G),b(8,2.41,4.17,6,5.88,.36,P),
            beam(8.44,6,3.91,.38,3.25,.27,R,"z",-22.5),b(8,4.95,3.7,.72,.72,.31,I),
            b(8,9.04,8,1.82,1.26,1.82,B)]
        p+=[b(x,7.63-abs(x-8)*.24,3.92,.28,.48,.13,I) for x in range(6,11)]
        return p+disk(8,10.3,8,5.35,.54,B)+disk(8,10.84,8,6.42,.68,G)+disk(8,11.52,8,5.67,.11,H)
    if kind=="treats":
        p=octagon(8,0,8,5.81,4.57,"reed")+octagon(8,4.57,8,6.16,.66,H)+octagon(8,5.23,8,5.19,.17,C)
        for x,z,t in [(5,6,R),(8,10,F),(11,8,R),(8,5,K),(5,10,A)]:
            p+=disk(x,5.4,z,1.62,2.28,t)+[b(x,7.68,z,.29,.77,.29,W),beam(x+.54,8,z,1.13,.29,.55,S,"z",22.5)]
        return p+[beam(8,2.56,2.11,2.88,.47,.33,P,"z",a) for a in (45,-45)]
    if kind=="sheep":
        p=[b(8,1,8,13,1,6,W),b(8,3.81,8,8.72,5.64,6.8,P),b(8,9.45,8,6.56,.75,5.65,T),
           b(12,6.9,8,4.1,4.51,4.91,C),b(12,11.41,8,4.36,1.43,5.22,T),b(13.9,6.8,8,1.8,2.08,3.28,L),
           b(10.07,6,8,1,4.66,6.98,R),b(10.07,7,4.34,.94,.93,.6,G)]
        for s in (-1,1):
            p+=[b(13,9.45,8+s*2.46,.77,.97,.21,INK),b(11.18,9.93,8+s*3.02,1.53,1.12,1.3,H)]
            for x in (4,12):
                p += [b(x,2,8+s*1.9,1.29,1.81,1.29,C),b(x,0,8+s*3.48,3.38,3.38,.97,O),
                      b(x,1.17,8+s*4.05,1,1,.24,G)]
        return p
    if kind=="loom":
        p=[b(8,0,8,14.6,.71,9,W),b(8,13.24,8,14.8,1.34,1.7,H),b(8,3,8,14.8,1.65,1.74,H)]
        for x in (2,14):p.append(b(x,.71,8,1.37,15,1.4,W))
        for x in range(4,13):p.append(b(x,4.41,8,.24,8.9,.24,L))
        p += [b(8,3.36,7,9.36,6,.55,panel(BLUE,"north","fair_hart")),b(8,3.37,7.56,9.36,5.95,.61,BLUE),
              b(8,9.56,7.6,10.8,.42,.93,O),beam(8,1.21,5,6,.61,1.24,H,"y",22.5),
              beam(8,1.25,5,2.23,.74,1.36,MINT,"y",22.5)]
        return p
    if kind=="thread":
        p=[b(8,0,8,13,1,9,W),b(8,1,10,13,3.4,4,O)]
        for j,z in enumerate((6,10)):
            for i,x in enumerate((4,8,12)):
                y=(1,4.4)[j]; t=[R,A,S,BLUE,PURPLE,PINK][j*3+i]
                p+=disk(x,y,z,1.68,.58,H)+disk(x,y+.58,z,1.51,3.24,t)+disk(x,y+3.82,z,1.68,.54,H)
                p.append(b(x,y+4.36,z,.57,.19,.57,C))
        return p
    if kind=="bell":
        p=[b(8,0,8,12,1.03,6,W),b(8,12,8,14,1.66,2,H)]
        for x in (2.5,13.5):p+=[b(x,1.03,8,1.42,10.97,1.5,O),b(x,13.66,8,1.72,.56,1.72,G)]
        return p+[b(8,9.5,8,1,2.5,1,B)]+disk(8,5.39,8,2.84,4.12,G)+disk(8,4.63,8,3.86,.76,A)+disk(8,3.66,8,.74,.97,B)
    if kind=="hay":
        p=[b(8,0,8,15,8,12,"reed"),b(8,8,8,12,2,11,H)]
        for x in (3.3,12.7):p.append(b(x,0,8,1.12,10.1,12.15,S))
        return p+[b(8,10.1,8,12.22,1.16,10.61,V),b(8,10.08,2.63,11.8,.41,.28,G)]
    if kind=="light":
        p=disk(8,0,8,3.11,.91,W)+disk(8,.91,8,1.65,3.2,G)+[b(8,4.11,8,2,2.1,2,B),
            b(8,6.21,8,5.52,6.11,5.52,GLOW,glow=13),b(8,12.32,8,7,.73,7,S),
            b(8,13.05,8,4.6,.88,4.6,S),b(8,13.93,8,1,1.58,1,G),b(8,5.68,8,6.4,.53,6.4,W)]
        for x in (5.26,10.74):
            for z in (5.26,10.74):p.append(b(x,6.21,z,.54,6.11,.54,B))
        return p
    if kind.startswith("podium"):
        height=[11,8,5][int(kind[-1])-1]
        return [b(8,0,8.04,16,height-1,15.92,BLUE),b(8,height-1,8,16,1,16,H),
                b(8,.46,.07,15.8,.36,.025,G)]+list(stamp(
                    [DIGITS[int(kind[-1])][i:i+3] for i in range(0,15,3)],8.9,height/2+1.11,.027,.56,.06,{"1":P}))
    raise KeyError(kind)


YARD = [
    ("desk","County Fair Judging Desk","writable_book spruce_planks gold_nugget bell blue_wool","desk"),
    ("counter","Turnable Score Card","black_concrete paper stick spruce_slab iron_nugget","counter"),
    ("canopy","Striped Show Tent Roof","red_wool white_wool spruce_slab yellow_dye","canopy"),
    ("pole","Candy Stripe Tent Pole","stick red_dye white_dye gold_nugget","pole"),
    ("rope","Velvet Queue Rope","red_wool string red_dye","rope"),
    ("finial","Brass Queue Post","gold_ingot spruce_fence dark_oak_slab","post"),
    ("bunting","County Fair Bunting","string paper cyan_dye red_dye yellow_dye","garland"),
    ("camera","Portrait Camera on Tripod","spyglass black_dye tripwire_hook stick dark_oak_planks","prop"),
    ("scale","Green Show Scale","green_dye gold_nugget iron_ingot bowl clock","prop"),
    ("treats","Prize Apple Basket","apple apple wheat bowl green_dye","prop"),
    ("sheep","Pull Along Woolly Lamb","white_wool string brown_wool red_dye oak_button","prop"),
    ("loom","Hart Tapestry Loom","loom string cyan_wool gold_nugget","prop"),
    ("thread","Two Tier Spool Rack","string stick red_dye cyan_dye purple_dye spruce_slab","prop"),
    ("bell","Show Ring Bell","bell gold_nugget spruce_planks stick","bell"),
    ("hay","Velvet Hay Seat","hay_block red_carpet green_dye gold_nugget","chair"),
    ("light","Green Enamel Judge's Lamp","lantern gold_nugget green_dye copper_ingot","light"),
]+[("podium"+str(i),name+" Place Podium","cyan_wool spruce_slab "+trim,"step")
   for i,(name,trim) in enumerate(zip(("First","Second","Third"),("gold_ingot","iron_ingot","copper_ingot")),1)]
TEXTILES=[
    ("toy","Felt Friend","white_wool button string","prop",1),
    ("hanging","Wall Tapestry","stick string gold_nugget","wall",1),
    ("stool","Embroidered Stool","spruce_slab stick","chair",1),
    ("lamp","Silk Shade Lamp","lantern stick gold_nugget","light",1),
    ("throws","Folded Quilts","white_wool white_carpet","prop",1),
    ("hamper","Blanket Basket","wheat string bowl","prop",1),
    ("weave","Woven Cloth","white_wool","cloth",8),
    ("rug","Bound Rug","white_carpet","rug",8),
]


def names():
    return {"fair_"+key for key,*_ in YARD} | {"fair_"+key+"_rosette" for key,*_ in PRIZES} | {
        "fair_champion", *("fair_"+m for m,*_ in LINES),
        *("fair_"+animal+"_"+k for _,_,_,_,animal,_ in LINES for k,*_ in TEXTILES)}


def catalog():
    for key,title,recipe,kind in YARD:
        yield key,title,recipe,kind,1,yard(key)
    for key,title,deep,edge,symbol in PRIZES:
        yield key+"_rosette",title+" Rosette","","wall",1,medal(deep,edge,symbol)
    yield "champion","County Fair Grand Champion Cup","","prop",1,champion()
    for material,line,deep,edge,animal,dye in LINES:
        yield material,lineage.GIFTS[material][0],"","prop",1,parcel(material,deep,edge)
        for key,suffix,recipe,kind,count in TEXTILES:
            parts=textile(key,deep,edge,animal) if kind!="rug" else rug(animal,deep,0)
            yield animal+"_"+key,line+" "+suffix,"@"+material+" "+recipe.replace("button","oak_button"),kind,count,parts


def rug(animal,deep,mask):
    return [b(8,0,8,16,1,16,panel(deep,"up","fair_"+animal+"_rug_"+str(mask)))]


def chapter():
    def page(name,icon,*text):
        return dict(title=name,icon="jugcraft:fair_"+icon,text=list(text))
    pages=[
        page("Hold a county fair","desk",
             "Craft a County Fair Judging Desk with a book and quill, spruce planks, a gold nugget, a bell and blue wool. Set it beside a show pen. Bring one adult within five blocks. Use the desk empty handed to see your entrant and the local standings.",
             "Crouch and use the desk empty handed to enter. The four classes judge Yield, Vigour, Fertility and Hardiness. A six wins that class ribbon. An eight in every class on the same animal wins the cup. The desk records personal bests for its three leading exhibitors in each class.",
             "The first award of each kind is free per player. Use a gold ingot at a desk to replace your earned set. Right click a score card to count up, or crouch to count down. Ring the show bell when you are ready."),
        page("Read a family","champion",
             "An Astrawand shows an animal's four scores. Use a Star Manger or plan births under a matching sky to raise them. A young animal inherits from its parents. Two copies of a hidden gift make it show.",
             "A family clutch takes its sign when it hatches. Keep it apart from loose eggs. Use Silk Touch to move ostrich and tortoise eggs. A captured animal keeps its line and its grooming timer."),
    ]
    tips=[
        "Look for Winter Velvet on reindeer, moose and both sorts of deer.",
        "Look for Hearth Fleece on Highland yaks, bison, boars, hedgehogs, ferrets and otters.",
        "Look for Sunny Down on ducks, ostriches and the Menagerie turkeys. The original farm turkey keeps Double Yolk.",
        "Look for Pearl Flake on wildlife tortoises and wildlife snails.",
    ]
    for (material,line,_,_,animal,_),tip in zip(LINES,tips):
        p=page(line+" sewing",animal+"_toy",tip+
               " Crouch and brush a grown animal showing this gift. Return after one game day. Yield six gives two bundles and nine gives three.",
               "Place the bundle as a decoration or craft with it. Rugs join their neighbors. The matching stool seats a visitor. Use the recipe viewer for the whole collection.")
        p["steps"]=[{"item":"jugcraft:fair_"+animal+"_"+k,"label":s} for k,s,*_ in TEXTILES]
        pages.append(p)
    return dict(title="Winter County Fair",icon="jugcraft:fair_desk",pages=pages)


def bounds(parts):
    from math import cos,sin,radians
    from itertools import product
    points=[]
    for part in parts:
        for point in product(*zip(part["from"],part["to"])):
            v=list(point)
            if rot:=part.get("rotation"):
                i=("xyz".index(rot["axis"])+1)%3
                j=(i+1)%3
                a=radians(rot["angle"])
                u,w=rot["origin"][i],rot["origin"][j]
                dx,dz=v[i]-u,v[j]-w
                v[i],v[j]=u+dx*cos(a)-dz*sin(a),w+dx*sin(a)+dz*cos(a)
            points.append(v)
    low,high=([round(op(p),3) for p in zip(*points)] for op in (min,max))
    assert min(low)>=-.55 and max(high)<=16.55,(low,high)
    return [max(0,t) for t in low]+[min(16,t) for t in high]


def generate(write,assets,data):
    dest=assets/"textures/block/home"
    dest.mkdir(parents=True,exist_ok=True)
    for name,image in textures().items(): save_rgba(image, dest/(name+".png"))
    lang_path=assets/"lang/en_us.json"
    lang=json.loads(lang_path.read_bytes())
    tags={}
    defs=[]
    for key,title,recipe,kind,count,parts in catalog():
        name="fair_"+key
        filename=name+".json"
        item="jugcraft:"+name
        lang["block.jugcraft."+name]=title
        box=bounds(parts)
        defs.append(dict(id=name,kind=kind,box=box))
        tool="pickaxe" if key in ("scale","champion","bell","finial","light") else "axe"
        if kind not in ("rug","cloth"):
            tags.setdefault(tool,[]).append(item)
        def save(suffix,elements):
            loc="block/home/"+name+suffix
            write(assets/("models/"+loc+".json"),model(elements,W))
            return "jugcraft:"+loc
        loc=save("",parts)
        states={}
        if kind=="cloth":states[""]={"model":loc}
        elif kind=="canopy":
            extension=[b(8,0,8,2.2,12,2.2,P),b(8,11,8,2.8,1,2.8,G)]
            extension.extend(b(8,y,8,2.23,2,2.23,R) for y in (0,4,8))
            supported=save("_supported",parts+extension)
            for i,d in enumerate(("north","east","south","west")):
                for value,target in (("false",loc),("true",supported)):
                    states["facing="+d+",post="+value]={"model":target,"y":90*i}
        elif kind=="rug":
            ids=[loc]+[save("_"+str(m),rug(key.split("_")[0],parts[0]["faces"]["north"]["texture"][1:],m)) for m in range(1,16)]
            for axis in ("z","x"):
                for m in range(16):
                    state="axis="+axis+"".join(","+d+"="+str(bool(m&(1<<i))).lower() for i,d in enumerate(("north","east","south","west")))
                    mask=m if axis=="z" else (m>>1)|((m&1)<<3)
                    states[state]={"model":ids[mask],"y":0 if axis=="z" else 90}
        else:
            for n in range(10 if kind=="counter" else 1):
                target=loc if n==0 else save("_"+str(n),board(n))
                for i,d in enumerate(("north","east","south","west")):
                    states["facing="+d+(",score="+str(n) if kind=="counter" else "")]={"model":target,"y":90*i}
        write(assets/"blockstates"/filename,{"variants":states})
        write(assets/"items"/filename,{"model":{"type":"minecraft:model","model":loc}})
        write(data/"loot_table/blocks"/filename,{"type":"minecraft:block","pools":[{"rolls":1,
            "condition":{"type":"minecraft:survives_explosion"},"entries":[{"type":"minecraft:item","name":item}]}]})
        if recipe:
            ingredients=["jugcraft:fair_"+s[1:] if s.startswith("@") else "minecraft:"+s for s in recipe.split()]
            write(data/"recipe"/filename,{"type":"minecraft:crafting_shapeless","category":"misc",
                "fabric:load_conditions":LOAD_CONDITIONS,"ingredients":ingredients,"result":{"id":item,"count":count}})
            write(data/"advancement/recipes/misc"/filename,{"parent":"minecraft:recipes/root","fabric:load_conditions":LOAD_CONDITIONS,
                "criteria":{"material":{"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":ingredients[0]}]}}},
                "rewards":{"recipes":[item]}})
    assert len(defs)==len(names()) and {d["id"] for d in defs}==names()
    for tool,items in tags.items():
        path=data.parent/("minecraft/tags/block/mineable/"+tool+".json")
        tag=json.loads(path.read_bytes())
        tag["values"]=[v for v in tag["values"] if v not in items]+items
        write(path,tag)
    write(data/"winter_fair.json",defs)
    write(lang_path,lang)
