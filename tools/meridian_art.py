"""Meridian enamel, brass inlay and miniature instruments, at one unit per block pixel."""
from math import atan2, hypot, pi, sin
from PIL import Image
from home_art import box, model, palette, noise
from blush_art import bar as b, disk, cut, ring

TILES = dict(enamel="Midnight Enamel", star_tile="Compass Rose Mosaic", rose_tile="Rose Enamel",
             brass_frame="Riveted Brass Frame", cog_tile="Inlaid Cog", lapis_brick="Midnight Brick",
             ivory_brick="Porcelain Brick", fluted_column="Fluted Porcelain", dial_index="Clock Index",
             sun_lens="Honey Sun Lens", moon_lens="Sea Glass Moon Lens")
PANELS = {"dawn_frieze":"Lucid Dawn Frieze", "tide_frieze":"Pattern Tide Frieze", "eclipse_frieze":"Oneiric Eclipse Frieze"}
TILES.update(PANELS)
PROPS = dict(dial="Meridian Dream Dial", orrery="Pocket Solar System", hourglass="Starlight Hourglass",
             telescope="Brass Table Telescope", mantel_clock="Brindle’s Mantel Clock", music_box="Midnight Music Box",
             star_lantern="Star Cage Lantern", prism_lamp="Prism Table Lamp", ledger="Nella’s Star Atlas",
             watch_tray="Watchmaker’s Tray", gear_press="Clockmaker’s Press", tea_service="Pip’s Porcelain Tea Set",
             moon_blossom="Moon Blossom", celestial_globe="Constellation Globe", bell="Meridian Chiming Bell",
             star_chair="Starback Chair", workbench="Horologist’s Bench")
EXTRA = ("face","chart","folio","watch","bearing","pocket_watch")
INK = "enamel"
G = "gilt"
A = "butter"
T = "sea"
W = "cream"
D = "ebony"
R = "rose"
CUSTOM = {INK:"141830 202342 2d365f 394c79 506599",T:"123d51 15586a 19818b 53b4b2 99e7d9"}
PAINT = {k:[tuple(bytes.fromhex(c)) for c in v.split()] for k,v in CUSTOM.items()}
PAINT.update({k:palette(k) for k in (G,A,W,D,R,"bronze","jade","wine","chalk","linen")})


def painted(name):
    def pixel(x,y):
        u,v=x-7.5,y-7.5
        r=hypot(u,v)
        a=atan2(u,-v)
        rim=min(x,y,15-x,15-y)
        f=noise(x,y,13)%7
        n=1 if f==0 else -1 if f==1 else 0
        def c(key,t=2): return PAINT[key][max(0,min(4,t))]
        gold=c(G,3+n if u+v<0 else 1+n)
        blue=c(INK,1+(y<6)+(x<4)+(f==0))
        if name in ("lapis_brick","ivory_brick"):
            k=INK if name=="lapis_brick" else W
            j=(x+y//4%2*4)%8
            if j==7 or y%4==3:return c(k,0) if k==INK else c("linen",0)
            return c(k,2+(y%4==0)-(j==0)+n)
        if name=="fluted_column":
            if y in (1,14): return gold
            if y in (0,15): return c("linen",1)
            return c(W,(1,2,4,2)[x%4]+n) if x%4 else c("linen",2+n)
        if name in ("enamel","rose_tile","brass_frame","star_tile"):
            if name=="enamel": return blue
            if rim==0:return c(D)
            if rim==1 or (x in (2,13) and y in (2,13)):return gold
            if name=="brass_frame":
                if rim<=3:return c("bronze",1+n+int(y<5))
                return blue
            if name=="rose_tile":
                if abs(u)+abs(v) in (4,5): return gold
                return c(R,2+n) if r<5 else c("wine",3+n)
            long=max(abs(u),abs(v))
            short=min(abs(u),abs(v))
            if long+short*3<7.2:return c(A,4) if r<1 or u*v<0 else gold
            if abs(u)==abs(v) and long<4: return c(T,4)
            return blue
        if name in PANELS:
            # Borders run continuously across the wall. Every study has a distinct silhouette.
            if y in (0,15): return c(D)
            if y in (1,14): return gold
            if name=="dawn_frieze":
                if y>10: return c(R,4) if y==11 else c("wine",2)
                if hypot(u,y-11)<4 or y<10 and hypot(u,y-11)<7 and abs(sin(atan2(u,11-y)*4))<.4:
                    return c(A,4 if y<9 else 1)
            if name=="tide_frieze":
                wave=round(8+2.8*sin(2*pi*x/16))
                if abs(y-wave) in (0,4): return c(T,4) if y<=wave else gold
                if abs(y-wave)<4:return c(T,1+n)
            if name=="eclipse_frieze":
                if 4<r<5.3:return c(A,4)
                if r<=4:return c(D,0)
                if y in (7,8) or abs(u)+abs(v)==8:return gold
            return blue
        if name=="dial_index":
            if x in (7,8) and 2<=y<=13 or x in (6,9) and y in (2,13):return gold
            return blue
        if name in ("sun_lens","moon_lens"):
            if rim==0:return c("bronze",1)
            if r>7:return gold if rim==1 else blue
            if name=="sun_lens":
                return c(W,4) if r<3.6 or (r<6.5 and abs(sin(a*4))<.42) else c(A,2+n)
            return c(W,4) if hypot(u+.6,v)<5 and hypot(u-1.8,v+1.6)>4.4 else c(T,2+n)
        if name in ("cog_tile","bearing"):
            if r<2:return blue if name=="cog_tile" else None
            if r<3.2:return c(T,4)
            if r<4.6 and abs(sin(a*2))>.46:return blue
            if r<6 or (r<7.8 and abs(sin(a*4))<.55):return gold
            return blue if name=="cog_tile" else None
        if name in ("face","watch","pocket_watch"):
            if name=="pocket_watch":
                if y<3 and abs(u)<2:return gold
                v-=1
                r=hypot(u,v)*1.13
                a=atan2(u,-v)
                if r>7.9:return None
            if r>7.7:return blue
            if r>6.4:return gold
            if r<1:return c(R,4)
            if (abs(v-u)<.65 and -3<=u<=0) or (abs(v+.62*u)<.58 and 0<u<5):return c(D)
            if r>5 and abs(sin(a*6))<.48:return blue
            return c(W,3+n)
        if name=="folio":
            if rim<2:return c(W,1+n)
            if y in (3,4) and x<11:return c(R)
            if y%2==0 and x<12+(y%3) and f!=1:return c("linen",0)
            return c(W,3)
        if name=="chart":
            if (x,y) in ((3,4),(7,8),(11,6),(13,11),(4,12)):return c(A,4)
            if (x in (3,7,11) and y in (3,5,7,9) and f<4) or f==0 and (x+y)%5==1:return c(W)
            if (x==y-1 and 4<=y<=8 or x+2*y==23 and 7<=x<=11 or x==11+(y-6)//2 and 6<=y<=11):return c(T,3)
            return blue
        if name==T:return c(T,2+n)
        raise KeyError(name)
    im=Image.new("RGBA",(16,16))
    for x in range(16):
        for y in range(16):
            color=pixel(x,y)
            if color: im.putpixel((x,y),tuple(color))
    return im


def top(mat,pic): return {"*":mat,"up":pic+"!"}
def front(mat,pic): return {"*":mat,"north":pic+"!","south":pic+"!"}


def instruments():
    # An astrolabe with a freestanding toothed rim and a tiny suspended star.
    p=disk(8,0,8,7,1,D)+disk(8,1,8,6,1,G)+disk(8,2,8,5,1,INK)
    p+=cut(["....ggggg....","..gg.....gg..",".g.........g.",".g.........g.","g...........g"]+
           ["g...........g"]*3+[".g.........g.",".g.........g.","..gg.....gg..","....ggggg...."],
           8,15,8,1,2,g=G)
    p+=cut(["...t...","...a...","..tat..","taawaat","..tat..","...a...","...t..."],8,12,8,1,2,t=T,a=A,w=W)
    p+=[b(8,12,8,.6,2,1,G),b(8,15,8,2,1,2,R),b(8,2,8,4,2,3,G)]
    for s in (-1,1):
        p.extend([b(8+s*6,8,8,2,2,3,T,glow=9),b(8+s*6,8.5,6.25,1,1,.5,A)])
    yield "dial",p

    p=disk(8,0,8,6,1,D)+disk(8,1,8,5,1,G)+disk(8,2,8,4,1,top(INK,"chart"))
    p.extend([b(8,3,8,1,7,1,G),b(8,9,8,4,4,4,A,glow=13),b(8,13,8,2,1,2,W)])
    for dx,dz,h,k in [(-5,2,8,T),(4,4,13,R),(2,-5,6,"jade"),(-3,-4,15,INK)]:
        p.extend([b(8+dx/2,4,8,abs(dx)+.45,.5,.45,G),b(8+dx,4,8+dz/2,.45,.5,abs(dz),G),
                  b(8+dx,4,8+dz,.45,h-4,.45,G),b(8+dx,h-1,8+dz,2,2,2,k)])
        if k==T:p+=disk(8+dx,h-.18,8+dz,1.9,.36,G)
    yield "orrery",p

    p=[]
    for y in (0,13):
        p+=disk(8,y,8,5,1,INK)+disk(8,y+1,8,4.8,1,G)
    for x,z in ring(4,5,.5):
        p.extend([b(8+x,2,8+z,.75,11,.75,G),b(8+x,7,8+z,1.1,1,1.1,T)])
    for i,w in enumerate((6,6,5,4,2,1,2,4,5,6,6)):
        p.append(b(8,i+2,8,w,1,w,A if i<=1 or i in (6,7) else T if i>5 else "jade"))
    p.extend([b(8,3,4.9,.5,5,.5,A),b(9.5,10,5.3,.6,2,.6,W)])
    yield "hourglass",p

    p=[b(8,6,8,4,2,4,G),b(8,8,8,2,2,2,D)]
    for x,z in [(-4,4),(4,4),(0,-5)]:
        for i in range(6):p.append(b(8+x*(1-i/6),i,8+z*(1-i/6),1.5,1.1,1.5,G if i==0 else "walnut"))
    for x,w,d,k in [(2.5,1,1.6,D),(4,2,2,G),(6,2,3,INK),(9,4,3.6,"bronze"),
                    (11.5,1,4,INK),(12.5,1,5,G),(13.1,.2,3.5,T)]:
        p.append(b(x,10.3-d/2,8,w,d,d,k,turn=("z",22.5,(8,10.3,8))))
    yield "telescope",p

    p=[b(8,0,8,14,2,8,D),b(8,2,8,13,1,7,G),b(8,3,8,12,8,6,"mahogany"),
       b(8,11,8,10,2,6,"mahogany"),b(8,13,8,7,1,6,G),b(8,14,8,3,1,4,"mahogany"),
       b(8,3,4.8,10,10,.5,front(INK,"face"))]
    for x in (2.6,13.4):p.append(b(x,3,4.9,.7,8,.6,G))
    yield "mantel_clock",p

    p=[b(8,0,8,12,1,11,G),b(8,1,8,12,3,11,"wine"),b(8,4,8,11,1,10,top(R,"star_tile")),
       b(8,4,13,12,9,1,G),b(8,5,12.4,10,7,.3,front(INK,"chart")),b(8,2,2.3,2,2,.6,G)]
    p+=disk(8,5,8,2,.6,G)
    p+=cut(["..g..",".ggg.","..g..","ggggg","..r..",".rrr.","rrrrr","..g.."],8,11.6,8,.75,1.6,g=W,r=R)
    yield "music_box",p

def furnishings():
    p=disk(8,0,8,4,1,G)+disk(8,1,8,5,1,INK)+disk(8,11,8,5,1,INK)+disk(8,12,8,4,1,G)
    p+=[b(8,2,8,6,9,6,front(A,"star_tile"),glow=14)]
    for x,z in ring(4,5,.5):p.append(b(8+x,2,8+z,.85,9,.85,G))
    for x in (6.5,9.5):p.append(b(x,13,8,.8,2,1,G))
    yield "star_lantern",p+[b(8,15,8,3.8,1,1,G)]

    p=disk(8,0,8,5,1,G)+disk(8,1,8,4,1,T)+[b(8,2,8,1.6,5,1.6,G)]
    for y,r,h,k in [(6,3,1,G),(7,6,1,G),(8,5.7,2,T),(10,4.6,2,"jade"),(12,3.5,1,W),(13,2,1,G),(14,.8,1,R)]:
        p+=disk(8,y,8,r,h,k)
    for x,z in ring(8,5.7,.5):
        p.append(b(8+x,7.9,8+z,1,2,1,A,glow=13))
    yield "prism_lamp",p

    p=[b(8,0,8,14,.7,11,"wine"),b(8,.6,8,1,1,10,G),b(8,1,3,.6,.5,2,R)]
    for x,k in [(4.6,"chart"),(11.4,"folio")]:
        p.extend([b(x,.7,8,6,1,10,top(W,k)),b(x,1.7,8,5.7,.3,9.8,top(W,k))])
    p.extend([b(13,2,12,2,1.6,2,INK),b(13,3.6,12,1,.4,1,G),
              b(13,4,12,.75,2,.4,W,turn=("z",-22.5,(13,4,12)))])
    yield "ledger",p

    p=[b(8,0,8,14,1,10,"walnut"),b(8,1,8,13,.2,9,T)]
    for s in (-1,1):
        p.extend([b(8+s*6.7,1,8,.6,1,10,G),b(8,1,8+s*4.7,12.8,1,.6,"walnut")])
    for x,z,r in [(5,6,2.3),(10.4,9,2.8)]:
        p.extend([b(x,1.2,z,2*r,.9,2*r,top(G,"watch")),b(x,1.2,z+r+.3,1,.7,.6,G)])
    p+=disk(5,1.2,10,1,.5,G)+disk(11,1.2,5,.8,.6,"bronze")
    yield "watch_tray",p

    p=[b(8,0,8,14,2,12,D),b(8,2,8,13,1,11,G),b(8,3,8,7,1,7,top(INK,"cog_tile")),
       b(8,11,8,13,3,4,front(T,"cog_tile")),b(8,8,8,2,8,2,G),b(8,7,8,5,1,5,"bronze"),
       b(8,15,8,12,.7,.7,D)]
    for x in (2.5,13.5):
        p.extend([b(x,3,8,2,8,3,T),b(x,4,8,2.3,1,3.3,G),b(x,10,8,2.3,1,3.3,G),
                  b(x,14.8,8,1.2,1.2,1.2,R)])
    yield "gear_press",p

    p=[b(8,0,8,14,.6,12,G),b(8,.6,8,13,.4,11,T)]
    p+=disk(8,1,10,2,1,G)+disk(8,2,10,3,4,W)+disk(8,6,10,2,.6,G)+disk(8,6.6,10,1.8,.6,W)
    p.extend([b(8,7.2,10,1,1,1,R),b(11.5,4,10,2,1.5,1.5,W),b(12.6,5,10,1.2,1.8,1.2,G),
              b(4,3,10,2,.6,1,G),b(4,5.4,10,2,.6,1,G),b(3,3,10,.6,3,1,G),b(8,3,8.25,2,2,1,front(W,"rose_tile"))])
    for x in (4.7,11.3):
        p+=disk(x,1,5,2.5,.4,W)+disk(x,1.4,5,1.5,2,W)
        p.extend([b(x,3.4,5,2,.15,2,"coffee"),b(x+1.8,2,5,.8,.8,.8,G)])
    yield "tea_service",p

    p=disk(8,0,8,3,1,G)+disk(8,1,8,4,4,INK)+disk(8,5,8,4.2,.7,G)+disk(8,5.7,8,3.7,.2,D)
    for x,z,h in [(8,10,13),(4.6,7,10),(11,6,11)]:
        p.extend([b(x,5.8,z,.6,h-5.8,.6,"pine"),b(x,h,z,1.8,1.8,1.8,A,glow=9)])
        for dx,dz in ring(4,1.5):
            p.append(b(x+dx,h-.4,z+dz,1.5,2,1.5,"jade" if dz<0 else W))
        for s in (-1,1):p.append(b(x+s,7,z,1.6,2,1,T,turn=("z",-s*22.5,(x+s,7,z))))
    yield "moon_blossom",p

    p=disk(8,0,8,5,1,D)+disk(8,1,8,4,1,G)+[b(8,2,8,1,2,1,G)]
    for y,r,h in [(4,2,1),(5,3.5,1),(6,4.5,6),(12,3.5,1),(13,2,1)]:
        p+=disk(8,y,8,r,h,INK)
    for s in (-1,1):
        p.extend([b(8,6,8+s*4.51,5,6,.1,front(INK,"chart")),b(8+s*5.4,5,8,.6,8,.7,G),
                  b(8+s*4,4,8,3.4,1,.7,G),b(8+s*2,3,8,4,1,.7,G),
                  b(8+s*4,13,8,3.4,1,.7,G),b(8+s*2,14,8,4,1,.7,G)])
    yield "celestial_globe",p+[b(8,15,8,1,1,1,T)]

    p=[b(8,0,8,12,1,8,D),b(8,13,8,12,1,3,G),b(8,14,8,3,2,3,T),b(8,4,8,1,9,1,D)]
    for x in (3,13):p.extend([b(x,1,8,1.5,12,2,INK),b(x,2,8,2,1,2.5,G),b(x,11,8,2,1,2.5,G)])
    for y,r,h,k in [(4,1,1,G),(5,4,1,G),(6,3.5,1,"bronze"),(7,3,4,G),(11,2,1,A)]:
        p+=disk(8,y,8,r,h,k)
    yield "bell",p

    p=[b(8,6,8,12,1,12,G),b(8,7,8,11,1.5,11,T),b(8,9,13,7,7,1.5,front(INK,"star_tile"))]
    for x in (3,13):
        p.extend([b(x,0,13,1.4,16,1.4,"walnut"),b(x,0,3,1.4,6,1.4,"walnut"),
                  b(x,15,13,1.8,1,1.8,G),b(x,0,3,1.5,1,1.5,G)])
    yield "star_chair",p+[b(8,15,13,10,1,1,G),b(8,8.5,13,10,.5,1,G)]

    p=[b(8,13,8,16,2,16,"walnut"),b(8,15,8,16,1,16,top(G,"chart")),b(8,3,8,13,1,13,"walnut")]
    for x in (2,14):
        for z in (2,14):p.extend([b(x,0,z,2,13,2,T),b(x,0,z,2.2,1.5,2.2,G)])
    for x in (4.5,11.5):
        p.extend([b(x,10,8,6.8,3,13,"mahogany"),b(x,11,1,2,.8,1,G)])
    yield "workbench",p


def meshes():
    for name,p in [*instruments(),*furnishings()]:
        m=model(p,"walnut",gui=1.12)
        for key in set(m["textures"]) & (set(TILES)|set(EXTRA)|{T}):
            m["textures"][key]="jugcraft:block/meridian/"+key
        yield name,m


def tower():
    """One 48-pixel enamel face, cut into nine game cells at the model UV boundaries."""
    im=Image.new("RGBA",(48,48))
    for x in range(48):
        for y in range(48):
            u,v=x-23.5,y-23.5
            r=hypot(u,v)
            a=atan2(u,-v)
            n=noise(x,y)%3
            k,t=INK,n
            if min(x,y,47-x,47-y)==0 or abs(abs(u)+abs(v)-39)<1:k,t=G,1+n
            if 20<r<23:k,t=G,n+(2 if u+v<0 else 0)
            if 19<r<=20:k,t=D,1
            if r<=19:k,t=W,2+n
            if 14<r<=19 and abs(sin(a*6))<.35:k,t=INK,0
            if 18<r<=19 and abs(sin(a*30))<.6:k,t=D,2
            if 11.6<r<12.4:k,t=G,1
            if r<10:k,t=T,n
            if (abs(u-v)<1.6 and -9<=u<=1) or (abs(.62*u+v)<1.15 and -2<=u<=14):
                k,t=D,0
            if r<3:k,t=G,4
            if r<1.6:k,t=R,3
            im.putpixel((x,y),PAINT[k][t])
    return im


def clock_case(col,row,whole=False):
    # Master is lower left looking at the front. A second face reads normally on the reverse.
    e=box(0,0,0,16,16,16,"bronze",cull=True)
    for side,i in (("north",col),("south",2-col)):
        e["faces"][side].update(texture="#tower",uv=[0,0,16,16] if whole else
            [i*16/3,(2-row)*16/3,(i+1)*16/3,(3-row)*16/3])
    return {"parent":"minecraft:block/block","textures":{"tower":"jugcraft:block/meridian/tower",
            "bronze":"jugcraft:block/home/bronze","particle":"jugcraft:block/home/bronze"},"elements":[e]}
