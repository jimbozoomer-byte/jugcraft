"""Jugcraft Pattern Shop. Original cuboids and native palette tiles by OpenAI Codex (GPT-6).

North is the working face. Rail and roller runs join along local X. The rack
shelves meet the same six display anchors as the existing pantry renderer.
"""
from PIL import Image, ImageDraw
from builders_yard import Piece, oriented, page
from home_art import box as b, panel
from yard_surfaces import flat, rgb, tint, masonry
from railway_station import letters

PREFIX='patternshop_'
FEATURE='machines'
COUNT=40
REORIENT=(("duct","cross"),)
STONE={
    'firebrick':('Honey Firebrick','c78e5a','fire','bricks clay_ball sandstone',True),
    'engineer':('Blue Engineering Brick','455568','blue','bricks deepslate blue_dye',True),
}
CUSTOM={'fire','blue'}
# Soot, gunmetal, bright steel, primer, enamel, brass and working surfaces.
palette='1d222b 414d59 81919c c3d2ce 8c3429 cf5740 2c534e 45826d e4aa42 f8d26a 694230 98623d c98a51 e7bf83 f4e1aa d48242 723d26 acc5bb 67a0af fff0b3'.split()
K,I,S,H,R,V,D,G,Y,B,T,W,O,SAND,P,C,L,J,U,F=[PREFIX+'p'+str(i) for i in range(len(palette))]
SIDE=PREFIX+'side'
LABEL=PREFIX+'label'
PLAN=PREFIX+'print'
TAGS=PREFIX+'tags'
HAZ=PREFIX+'hazard'
GRID=PREFIX+'screen'


def surface(k,col,style):
    if style=='blue':
        im=masonry(k,col,'brick')
        # Dark joints and cold worn edges distinguish the damp course from ordinary kiln brick.
        return im.point(lambda p:max(0,p-10))
    im=Image.new('RGB',(32,32),'#6c4839')
    d=ImageDraw.Draw(im)
    for j in range(4):
        for i in range(-1,3):
            x,y=i*16+(8 if j%2 else 0),8*j
            c=rgb(('c88a54','d69f67','e1b076','c99461')[(i+j*3)%4])
            d.rectangle((x,y,x+14,y+6),c)
            d.line((x,y,x+13,y),tint(c,25))
            d.line((x+14,y,x+14,y+6),tint(c,-19))
            d.line((x+1,y+6,x+13,y+6),tint(c,-29))
            for a in range(5):
                u,v=x+1+(a*7+j*3)%12,y+1+(a*3+i)%5
                d.point((u,v),tint(c,16 if a%2 else -20))
            if (i+2*j)%5==0:
                d.rectangle((x+5,y+2,x+9,y+4),outline=tint(c,-24))
                d.point((x+7,y+3),tint(c,-19))
    return im


def textures():
    out={PREFIX+'p'+str(i):flat(c) for i,c in enumerate(palette)}
    def tile(key,color):
        im=Image.new('RGB',(32,32),'#'+color)
        out[key]=im
        return ImageDraw.Draw(im)
    d=tile(SIDE,'294a47')
    d.rectangle((1,1,30,30),'#396e60',outline='#1d3131')
    d.line((2,2,29,2),'#79af91')
    for y in (6,10,14,18,22):
        d.rectangle((5,y,26,y+2),'#243132')
        d.line((6,y+2,25,y+2),'#5e907a')
    for x in (3,28):
        for y in (3,28):d.point((x,y),'#d1c38e')
    d=tile(HAZ,'d89732')
    for y in range(32):
        for x in range(32):
            if (x-y//2)%16<8:d.point((x,y),'#272d32')
    for x in (1,30):
        for y in (3,28):d.rectangle((x-1,y,x,y+1),'#a79a70')
    d=tile(LABEL,'212e36')
    d.rectangle((1,1,30,30),outline='#dbb66d')
    letters(d,16,5,'BAY',(244,209,133),1)
    # A large hand-painted 04 bay number.
    for x,rows in [(6,['111','101','101','101','111']),(18,['101','101','111','001','001'])]:
        for y,row in enumerate(rows):
            for i,ch in enumerate(row):
                if ch=='1':d.rectangle((x+i*3,13+3*y,x+i*3+2,15+3*y),'#f4e1aa')
    d=tile(PLAN,'264762')
    for i in range(3,32,5):
        d.line((i,0,i,31),'#335a73');d.line((0,i,31,i),'#335a73')
    ink='#dfede2'
    for r in (3,8):d.ellipse((12-r,14-r,12+r,14+r),outline=ink)
    for x,y in [(12,5),(12,23),(3,14),(21,14),(6,8),(18,8),(6,20),(18,20)]:
        d.rectangle((x-1,y-1,x+1,y+1),ink)
    d.line((24,4,24,24),ink);d.rectangle((26,7,28,21),outline=ink)
    d.line((2,27,28,27),ink);d.line((19,29,28,29),ink)
    d=tile(TAGS,'483b32')
    for i in range(5):
        for j in range(3):
            x,y=2+6*i,2+j*10
            if (i+j*2)%7!=0:
                d.rectangle((x,y,x+3,y+6),'#e9ca93')
                for v in (2,4):d.line((x+1,y+v,x+2,y+v),'#896948')
                d.line((x,y,x+3,y),'#e45f44' if j==1 else '#65a5a3')
            d.rectangle((x-1,y+6,x+4,y+8),'#785038')
            d.line((x-1,y+6,x+4,y+6),'#c3915e')
    d=tile(GRID,'272b31')
    for i in range(1,32,4):
        d.line((i,0,i,31),'#717978');d.line((0,i,31,i),'#575e63')
    return out


def strip(mat,tex):
    return {'*':mat,'north':tex+'!','south':tex+'!'}


def rim(x,y,z,r,h,mat,thick=1):
    # Open, chamfered lip with square bearing pads.
    a=r-1.5
    p=[b(x-a,y,z-r,x+a,y+h,z-r+thick,mat),b(x-a,y,z+r-thick,x+a,y+h,z+r,mat),
       b(x-r,y,z-a,x-r+thick,y+h,z+a,mat),b(x+r-thick,y,z-a,x+r,y+h,z+a,mat)]
    for u in (x-a-.75,x+a-.25):
        for v in (z-a-.75,z+a-.25):p.append(b(u,y,v,u+1,y+h,v+1,mat))
    return p


def feet(top):
    return [b(x,0,z,x+2,top,z+2,I) for x in (1,13) for z in (2,12)]


def rack():
    p=[b(0,0,12,16,16,16,panel(D,'south',SIDE)),b(0,0,2,16,1,12,S),
       b(0,7.5,2,16,8.5,12,S),b(0,15,2,16,16,12,G)]
    for x in (0,15):
        p.append(b(x,1,2,x+1,15,12,D))
    for y in (.2,7.7):
        for x in (3.5,8,12.5):p.append(b(x-1,y,1.8,x+1,y+.6,2,B))
    return p


def roller(left=False,right=False):
    p=feet(8)
    for z in (2,12):
        p.extend([b(0,7,z,16,9,z+2,D),b(0,8.5,z,16,9.2,z+2,G)])
    for x in (1,5,9,13):
        p.extend([b(x-.5,8,4,x+2.5,10,12,S),b(x,10,4,x+2,10.4,12,H),
                  b(x+.4,8,1.7,x+1.6,9.2,2,Y)])
    for x,joined in ((0,right),(15,left)):
        if not joined:p.append(b(x,7,4,x+1,8,12,I))
        else:p.append(b(x,3,7,x+1,5,9,G))
    p.append(b(1,3,7,15,5,9,D))
    for x in (1,13):p.append(b(x,3,4,x+2,5,12,D))
    return p


def bench():
    p=feet(9)+[b(0,9,1,16,10.5,15,O),b(1,2,3,15,3,13,W),b(3,3,4,13,6,12,T),
        b(2,10.5,3,12,11,12,W),b(3,11,4,11,11.5,11,SAND),b(4,11.5,6,10,12,9,R),
        b(13,10.5,4,14,11,12,T),b(12,10.5,11,15,12,13,I),b(7,4,3.8,9,5,4,Y)]
    for x in (1,11):p.append(b(x,8,1,x+4,9,2,S))
    return p


def binbox(slag):
    edge,mat,fill=(I,S,K) if slag else (T,W,SAND)
    p=[b(1,0,2,15,1,14,edge),b(1,1,2,2,10,14,mat),b(14,1,2,15,10,14,mat)]
    for z in (2,13):
        p.extend([b(2,1,z,14,9,z+1,mat),b(2,9,z,14,10,z+1,edge)])
    p.append(b(2,1,3,14,8,13,fill))
    if slag:
        for x,y,z,m in [(2,11,4,I),(5,10,3,R),(8,12,7,I),(4,10,9,L),(10,10,4,K),(11,9,10,V)]:
            p.append(b(x,8,z,x+3,y,z+3,m))
    else:
        p.extend([b(3,8,5,12,9,11,SAND),b(5,9,6,10,9.4,10,P),b(9,9.4,7,14,10,8,T),b(7,9.4,6,9,10.2,9,S)])
    p.append(b(6,4,1.8,10,6,2,Y if slag else P))
    return p


def flask():
    p=[b(1,0,2,15,1,14,T),b(2,1,3,14,5,13,W),b(2,5,3,14,6,13,SAND)]
    for x in (1,14):p.extend([b(x,1,2,x+1,7,14,I),b(x,3,4,x+1,4,12,S)])
    for z in (2,13):p.extend([b(2,1,z,14,7,z+1,D),b(2,3,z,14,4,z+1,Y)])
    p.extend([b(4,6,4,12,6.2,6,T),b(4,6,10,12,6.2,12,T),b(7,6,6,9,6.2,10,T)])
    return p


def board(kind):
    p=[b(1,1,14,15,15,16,W),b(2,2,13.5,14,14,14,T)]
    if kind=='gear':
        for x,y,X,top in [(5,4,11,6),(5,10,11,12),(4,6,6,10),(10,6,12,10),(7,3,9,4),
                         (7,12,9,13),(3,7,4,9),(12,7,13,9),(4,4,6,5),(10,4,12,5),(4,11,6,12),(10,11,12,12)]:
            p.append(b(x,y,12,X,top,13.5,V))
        p.append(b(7,7,12,9,9,13.5,Y))
    else:
        p.append(b(2,2,13,14,14,13.5,panel(I,'north',{'bay':LABEL,'clock':TAGS,'plan':PLAN}[kind])))
        if kind=='clock':p.extend([b(5,1,10,11,4,13,D),b(6,2,9.8,10,3,10,K),b(7,4,11,9,5.5,12,P)])
        if kind=='plan':p.extend([b(2,1,11,14,2,14,O),b(5,2,11.5,10,2.5,12,P)])
    for x in (1.25,14.1):
        for y in (1.25,14.1):p.append(b(x,y,13.8,x+.6,y+.6,14,H))
    return p


def coat():
    p=[b(1,13,14,15,15,16,O)]
    for x in (3,8,13):p.extend([b(x,12,12,x+.6,14,14,I),b(x,12,12,x+.6,13,13,Y)])
    p.extend([b(5,1,12,11,8,13,L),b(6,8,12,10,11,13,L),b(5,7,11.9,11,8,12,T),
              b(7,7,11.7,9,8,11.9,Y),b(6,3,11.8,10,5,12,W),
              b(6,11,12,6.75,13,13,T),b(9.25,11,12,10,13,13,T),b(6,13,12,10,13.4,13,T)])
    for x in (1.6,12.2):
        p.extend([b(x,9,12,x+2.2,12,13.5,W),b(x,11,11.9,x+2.2,12,12,O),b(x,10,12,x+2.7,11,13,L)])
    return p


def ladle(high=False,cart=False):
    y=4 if cart else 1 if high else 0
    r=5
    p=[b(5,y,4,11,y+1,12,I),b(4,y,5,12,y+1,11,I)]
    p+=rim(8,y+1,8,4,3,I)+rim(8,y+4,8,r,3.5,R)+rim(8,y+7.5,8,r,.8,S)
    p.extend([b(4,y+3.8,4,12,y+4.3,12,K),b(4,y+3.9,3.5,12,y+4.3,4.5,R),b(4,y+3.9,11.5,12,y+4.3,12.5,R),b(3.5,y+3.9,4,4.5,y+4.3,12,R),b(11.5,y+3.9,4,12.5,y+4.3,12,R),b(6,y+7,1.6,10,y+7.6,3,S),
              b(6,y+7.6,1.6,6.6,y+8.2,3,S),b(9.4,y+7.6,1.6,10,y+8.2,3,S)])
    for x in (1.5,12):
        p.append(b(x,y+4.8,7,x+2.5,y+6.8,9,Y))
    if high:
        for x in (1,14):p.append(b(x,6,7,x+1,14,9,I))
        p.extend([b(1,13,7,15,14,9,S),b(7,14,7,9,16,9,I)])
    elif cart:
        p.extend([b(1,3,2,15,4,14,D),b(2,4,13,3,12,14,S),b(13,4,13,14,12,14,S),b(2,12,13,14,13,14,R)])
        for x in (1,13):
            for z in (4,12):
                p.extend([b(x,0,z-1,x+2,3,z+1,K),b(x,1,z-2,x+2,2,z+2,K),b(x-.15,1,z-.6,x+2.15,2,z+.6,S)])
    else:
        for x in (0,14):p.append(b(x,y+5,7.25,x+2,y+6.5,8.75,W))
    return p


def ingots(cooling=False):
    if cooling:
        p=feet(6)+[b(1,6,2,15,7,14,panel(I,'up',GRID)),b(1,2,6,15,3,10,I)]
        for x in (1,13):p.append(b(x,2,4,x+2,3,12,I))
        y=7
    else:
        p=[b(x,0,1,x+2,2,15,T) for x in (1,7,13)]+[b(0,2,z,16,3,z+2,O) for z in (1,4,7,10,13)]
        y=3
    for j in range(1 if cooling else 2):
        for i in range(3-j):
            for k in range(2):
                x,z=2+4*i+j*2,2.5+6*k
                if cooling and i==2 and k==1:continue
                base=y+2*j
                p.append(b(x,base,z,x+3.7,base+1,z+5.5,R if cooling else I))
                p.append(b(x+.3,base+1,z+.3,x+3.4,base+2,z+5.2,
                           (C if i else V) if cooling else S,glow=5 if cooling else 0))
    if not cooling:
        for z in (5,11):
            p.extend([b(3.8,7,z,11.9,7.25,z+.5,I),b(3.8,5,z,4,7,z+.5,I),
                      b(11.75,5,z,12,7,z+.5,I)])
    return p


def rail(left=False,right=False):
    p=[b(0,14,5,16,16,11,I),b(0,1,7,16,14,9,G),b(0,0,5,16,1,11,S)]
    for x,joined in ((0,right),(15,left)):
        if not joined:p.append(b(x,1,5,x+1,14,11,R))
        else:p.extend([b(x,4,6,x+1,11,10,I),b(x,5,5.8,x+1,6,6,Y),b(x,9,5.8,x+1,10,6,Y)])
    return p


def trolley():
    p=[b(3,12,5,13,15,11,I),b(4,5,4,12,12,12,Y),b(4,6,3.9,12,9,4,panel(Y,'north',HAZ)),
       b(6,4,6,10,5,10,I),b(7,0,7,9,4,9,S)]
    for x in (3,10):
        for z in (5,9):
            p.extend([b(x,13,z,x+3,16,z+2,K),b(x+1,14,z-.1,x+2,15,z+2.1,S)])
    for x in (3,12):p.append(b(x,7,6,x+1,11,10,V))
    return p


def chain():
    p=[]
    for i in range(4):
        y=i*4
        for x,z,X,Z in [(7,7.6,7.65,8.4),(8.35,7.6,9,8.4)]:
            p.append(b(x,y,z,X,y+4,Z,I) if i%2 else b(z,y,x,Z,y+4,X,S))
        for v in (y,y+3.35):
            p.append(b(7.65,v,7.6,8.35,v+.65,8.4,S) if i%2 else b(7.6,v,7.65,8.4,v+.65,8.35,I))
    return p


def hook():
    return [b(7,11,7,9,16,9,S),b(5,8,6,11,12,10,strip(Y,HAZ)),b(7,6,7,9,8,9,I),
            b(5,4,7,8,6,9,I),b(5,2,7,7,4,9,I),b(6,1,7,10,2,9,I),
            b(9,2,7,11,4,9,S),b(10,4,7.5,11,5,8.5,S)]


def hood():
    p=[b(0,.15,.15,16,2,15.85,panel(I,'down',GRID)),b(1,2,1,15,4,15,D),b(2,4,2,14,6,14,G),
       b(3,6,3,13,8,13,G),b(4,8,4,12,16,12,I),b(3.5,14,3.5,12.5,15,12.5,S)]
    for x in (2,12):p.extend([b(x,.4,0,x+2,1.4,.15,H),b(x,.4,15.85,x+2,1.4,16,H)])
    return p


def duct(elbow=False,cap=False):
    p=[b(4,0,4,12,9 if elbow else 12 if cap else 16,12,I),b(3.5,1,3.5,12.5,2,12.5,S)]
    if elbow:
        p.extend([b(4,4,0,12,12,12,I),b(3.5,3.5,1,12.5,12.5,2,S),b(4,11,9,12,13,11,D)])
    elif cap:
        p.append(b(3,10,3,13,11,13,S))
        for x in (4,11):
            for z in (4,11):p.append(b(x,12,z,x+1,14,z+1,I))
        p.extend([b(2,14,2,14,15,14,D),b(4,15,4,12,16,12,G)])
    else:
        p.extend([b(3.5,14,3.5,12.5,15,12.5,S),b(7,2,3.8,8,14,4,H)])
    return p


def lamp():
    p=[b(4,2,14,12,14,16,D),b(5,4,10,11,12,14,F,glow=14),b(4,3,9,12,4,14,I),b(4,12,9,12,13,14,I)]
    for x in (5,7.8,10.6):p.append(b(x,4,9.5,x+.4,12,10,I))
    p.append(b(5,7.75,9.3,11,8.25,10,I))
    return p


def desk():
    return feet(9)+[b(0,9,1,16,10,15,W),b(1,6,3,15,9,13,D),b(6,7,2.7,10,8,3,Y),
        b(2,10,4,10,10.35,12,panel(T,'up',PLAN)),b(11,10,9,14,13,12,I),
        b(12,13,10,12.4,15.4,10.4,V),b(13,13,11,13.4,15,11.4,Y),b(4,10.35,5,9,10.65,5.5,P)]


def stool():
    p=[b(3,7,3,13,8,13,O),b(4,6,4,12,7,12,I)]
    for x in (4,10):
        for z in (4,10):p.append(b(x,0,z,x+2,6,z+2,D))
    return p+[b(6,2,4,10,3,5,S),b(6,2,11,10,3,12,S)]


def bell():
    return [b(5,7,14,11,15,16,T),b(7,12,6,9,14,14,I),b(7,10,6,9,12,8,S),
            b(6,9,5,10,10,9,B),b(5,6,4,11,9,10,Y),b(4,5,3,12,6,11,B),
            b(7,4,6,9,5,8,I),b(7.6,1,6.6,8.4,4,7.4,SAND),b(7.25,.5,6.25,8.75,1.5,7.75,W)]


def locker():
    return [b(1,0,1,15,1,15,I),b(0,1,1,16,15,16,D),b(0,15,.5,16,16,16,G),
            b(1,2,.8,7.75,14,1,panel(G,'north',SIDE)),b(8.25,2,.8,15,14,1,panel(G,'north',SIDE)),
            b(6,5,.35,7,8,.8,Y),b(9,5,.35,10,8,.8,Y)]


def cross_duct():
    return [b(4,4,0,12,12,16,I),b(3.5,3.5,1,12.5,12.5,2,S),
            b(3.5,3.5,14,12.5,12.5,15,S),b(7,12,2,8,12.2,14,H)]


def fan():
    p=[b(1,1,12,15,15,16,D),b(2,2,11.8,14,14,12,K),b(7,7,9.8,9,9,11.8,Y)]
    for x,y,X,Y1 in [(7,9,10,13),(9,6,13,9),(6,3,9,7),(3,7,7,10)]:
        p.append(b(x,y,10.4,X,Y1,11.4,S))
    for x in (2,5,11,13.6):p.append(b(x,2,9.5,x+.4,14,12,I))
    for y in (2,13.5):p.append(b(2,y,9.4,14,y+.5,12,I))
    return p


def line():
    return [b(0,0,6,16,.15,10,panel(K,'up',HAZ))]


def pieces():
    from dataclasses import replace
    legs=tuple((x,0,z,x+2,9,z+2) for x in (1,13) for z in (2,12))
    shapes={
        'bench':legs+((0,9,1,16,10.5,15),(1,2,3,15,6,13),(2,10.5,3,15,12,13)),
        'desk':legs+((0,9,1,16,10,15),(1,6,3,15,9,13),(11,10,9,14,15.4,12)),
        'hood':((0,0,0,16,4,16),(2,4,2,14,8,14),(4,8,4,12,16,12)),
        'elbow':((3.5,0,3.5,12.5,12,12.5),(3.5,3.5,0,12.5,12.5,4)),
        'cap':((4,0,4,12,12,12),(2,12,2,14,16,14)),
        'trolley':((3,12,5,13,16,11),(3,4,4,13,12,12),(7,0,7,9,4,9)),
        'sling':((3,1,3,13,9.3,13),(1,6,7,3,14,9),(13,6,7,15,14,9),
                 (2,13,7,14,14,9),(7,14,7,9,16,9)),
        'ladle':((3,0,3,13,8.3,13),(0,4,7,16,7,9)),
        'cart':((1,0,2,15,4,14),(3,4,3,13,12.3,13),(1,8,7,15,11,9)),
    }
    for p in catalogue():
        yield replace(p,boxes=shapes[p.key]) if p.key in shapes else p


def catalogue():
    # Registered pieces share one crafting convention. The first ingredient teaches the recipe.
    yield Piece('rack','Pattern Tool Shelf','@steel_plate spruce_planks item_frame','shelf',rack,'metal')
    yield Piece('roller','Joining Roller Table','@steel_plate iron_bars piston','row',roller,'metal',2,
                ((0,7,2,16,10.4,14),)+tuple((x,0,z,x+2,7,z+2) for x in (1,13) for z in (2,12)))
    yield Piece('bench','Patternmaker’s Bench','@steel_plate crafting_table clay_ball','prop',bench,'wood')
    yield Piece('sand','Moulding Sand Bin','barrel sand wooden_shovel','prop',lambda:binbox(False),'wood')
    yield Piece('slag','Foundry Slag Tub','cauldron blackstone magma_block','prop',lambda:binbox(True),'metal')
    yield Piece('flask','Packed Beam Casting Box','spruce_planks sand iron_nugget brick','prop',flask,'wood',2)
    for k,title,recipe in [
        ('gear','Red Gear Pattern Board','spruce_slab red_dye iron_nugget'),
        ('bay','Enamel Bay Number 04','@steel_plate black_dye yellow_dye'),
        ('clock','Shift Ticket Board','spruce_slab clock paper'),
        ('plan','Press Drawing Board','spruce_slab blue_dye paper')]:
        yield Piece(k,title,recipe,'prop',lambda k=k:board(k),'wood' if k!='bay' else 'metal')
    yield Piece('coat','Apron and Foundry Gloves','leather spruce_slab iron_nugget','prop',coat,'wood')
    yield Piece('ladle','Two-hand Pouring Ladle','@steel_plate brick stick','prop',ladle,'metal')
    yield Piece('cart','Ladle Transfer Cart','$ladle minecart','prop',lambda:ladle(cart=True),'metal')
    yield Piece('sling','Suspended Ladle','$ladle iron_chain','prop',lambda:ladle(high=True),'metal')
    yield Piece('pallet','Bundled Billet Display','@steel_ingot spruce_slab string','prop',ingots,'metal')
    yield Piece('cooling','Red-hot Cooling Stand','iron_bars brick magma_block','prop',lambda:ingots(True),'metal',light=6)
    yield Piece('rail','Joining Crane Runway','@steel_plate iron_bars yellow_dye','row',rail,'metal',4,((0,0,5,16,16,11),))
    yield Piece('trolley','Overhead Hoist Trolley','@steel_gear iron_chain yellow_dye','prop',trolley,'metal')
    yield Piece('chain','Hoist Drop Chain','iron_chain gray_dye','prop',chain,'metal',2)
    yield Piece('hook','Striped Hoist Hook','iron_ingot iron_chain yellow_dye','prop',hook,'metal')
    yield Piece('hood','Foundry Extraction Hood','@steel_plate iron_bars green_dye','prop',hood,'metal')
    yield Piece('duct','Vertical Flue','iron_ingot bricks gray_dye','prop',duct,'metal',4)
    yield Piece('elbow','Flue Elbow','$duct iron_nugget','elbow',lambda:duct(elbow=True),'metal')
    yield Piece('cap','Rain Cap','$duct green_dye','prop',lambda:duct(cap=True),'metal')
    yield Piece('cross','Horizontal Flue','$duct','prop',cross_duct,'metal')
    yield Piece('fan','Caged Vent Cover','$duct iron_bars','prop',fan,'metal')
    yield Piece('line','Foundry Floor Boundary','yellow_dye black_dye paper iron_nugget','cloth',line,'metal',12,
                ((0,0,6,16,.25,10),))
    yield Piece('lamp','Caged Inspection Light','lantern iron_bars green_dye','prop',lamp,'metal',2,light=14)
    yield Piece('desk','Drawing Office Desk','spruce_planks paper blue_dye feather','prop',desk,'wood')
    yield Piece('stool','Patternmaker’s Stool','spruce_slab iron_bars green_dye','chair',stool,'metal',2)
    yield Piece('bell','Brass Shift Bell','bell spruce_slab iron_nugget','bell',bell,'metal')
    yield Piece('locker','Vented Tool Cupboard','barrel iron_ingot green_dye','coffer',locker,'metal')


def states(p,loc,save):
    if p.kind=='elbow':
        v={}
        oriented(v,loc,',up=false')
        for i,d in enumerate(('north','east','south','west')):
            v['facing='+d+',up=true']=dict(model=loc,x=180,y=(180+i*90)%360)
        return dict(variants=v)
    if p.kind!='row':
        return None
    v={}
    for cw,ccw in ((False,False),(False,True),(True,False),(True,True)):
        ref=save('_'+str(int(cw))+str(int(ccw)),p.make(cw,ccw)) if cw or ccw else loc
        oriented(v,ref,',clockwise='+str(cw).lower()+',counterclockwise='+str(ccw).lower())
    return dict(variants=v)


def chapter():
    import sys
    def pg(title,icon,keys,*lines):
        return page(sys.modules[__name__],title,icon,lines,keys)
    return dict(title='Pattern Shop',icon='jugcraft:patternshop_rack',pages=[
        pg('Fit a casting floor','firebrick','firebrick engineer line hood duct elbow cross cap fan',
           'Lay a blue engineering brick base and a honey firebrick working floor. Both come in slabs, stairs and walls. Turn the thin boundary stripe across an aisle. Mount the hood over a work bay. Stack flues above it or turn an elbow into a horizontal run. Aim high on a side to bend up, low to bend down. Craft either straight flue alone to turn it. These fittings are scenery.'),
        pg('Keep the tools to hand','rack','rack locker bench sand flask gear slag ladle cart pallet cooling',
           'Put your actual moulds and dies on the six-place shelf. Use a held item to display one. Aim with an empty hand to take it back. A comparator reads occupancy. Keep extra stock in the cupboard.',
           'Dress the casting floor with a red pattern, packed sand, ladles, cooling stock and a slag tub. The displayed billets and patterns are fixed scenery. Make working parts at the bench, casting basin and press.'),
        pg('Hang the hoist','trolley','rail trolley chain hook sling roller lamp',
           'Face the same way while placing a row of runway pieces. Hang the trolley below one rail. Extend it with drop chain and finish with a hook or suspended ladle. Leave two clear blocks over walking routes. Roller tables also join side by side. The crane and rollers are displays.'),
        pg('Open the shift office','clock','clock coat bay plan desk stool bell',
           'Put the tickets, gloves and bay number near the entrance. Use an empty hand to ring the shift bell. Sit at the drawing desk on a stool. Use the Starter workshop chapter for the actual steel jobs.')])
