"""Native pixel textures for the nave, leaded windows and the thirteen-hour movement."""
from math import atan2, cos, hypot, pi, sin
from random import Random
from PIL import Image, ImageDraw

# The hall uses darkened, worn metals. Live light is concentrated in the eyes and furnace.
METALS=[
 ("090913","151421","262433"),("38231e","704125","bb8050"),("805029","c78943","f6cf82"),
 ("634938","b79771","ddc599"),("a78f70","e1cda3","fff2c9"),("13202c","233744","394953"),
 ("79b8c0","9de9ec","e2ffff"),("0e101e","1b2135","31334c"),("391526","621f2e","923644"),
 ("913835","cf5941","ffab62"),("ec7123","ffb637","fff390"),("ffc66a","fff099","ffffed"),
 ("100d18","211727","382338"),("514566","827dba","afaaff"),("171522","353041","5d5360"),
 ("231921","472d28","785036")]
def rgb(h):return tuple(bytes.fromhex(h))
def mix(a,b,k):
    k=max(0,min(1,k))
    return tuple(round(x+(y-x)*k) for x,y in zip(a,b))
def alloy(k,w,h):
    """Broad reflected bands, broken glints and dark recessed edges at the object's aspect."""
    dark,mid,hi=map(rgb,METALS[k])
    rng=Random(802+k+w)
    im=Image.new('RGB',(w,h))
    metal=k in (1,2,14,15)
    for y in range(h):
        for x in range(w):
            u=x/w;v=y/h
            d=min(x,y,w-1-x,h-1-y)
            clusters=sin(x//3*.91+y//2*.74)+cos(y//4*.6-x//4*.53)
            t=.13-.4*v+.095*clusters
            if metal:
                r=(u+.37*v+.04*sin(v*9))%1
                t+=[-.32,-.12,.06,.44,.73,.37,.08,-.05,-.26,-.38,-.1,.12][int(12*r)]
                if rng.random()<.02:t-=.45
            elif k in (3,4):
                t+=.26-.8*abs(u-.38)-.36*v
            elif k in (7,8,12,5):
                t+=.25*sin(21*u+1.3*v)+.11*cos(41*u)
            if d==0:t=.72 if x==0 or y==0 else -.84
            elif d==1:t=-.53 if metal else t-.14
            elif d==2 and metal:t=.31
            c=mix(mid,hi if t>0 else dark,abs(t))
            if metal and k!=2 and d in (1,2,3) and clusters<-1.2:c=mix(c,(46,106,96),.54)
            im.putpixel((x,y),c)
    if k in (3,4) and h>w*2:
        # Narrow porcelain finger sections have socket shadows and paired ferrules.
        d=ImageDraw.Draw(im)
        for y in (2,5,h-6,h-3):
            d.line((0,y,w-1,y),'#865535' if y in (2,h-6) else '#e5af5e',2)
        d.line((2,8,2,h-9),'#a47e54')
        d.line((3,10,3,h-11),'#fff0c5')
        d.polygon([(6,14),(8,19),(6,24),(4,19)],fill='#946538')
        d.point((6,19),fill='#2b7165')
    return im

def enamel(k):
    # Motifs share a 64-unit drawing grid. They are reduced to the intended pixel scale below.
    im=alloy(3,64,64).convert('RGBA')
    ink='#171324';shadow='#694c43';line='#845227';gold='#daa34f';sun='#ffe19a'
    bone='#e8d4ab';white='#fff1c9';turq='#3c8b85'
    if k in (35,42):im=alloy(7,64,64).convert('RGBA')
    if k in (38,39,43):im=alloy(15,64,64).convert('RGBA')
    if k in (34,41):im=Image.new('RGBA',(64,64),ink)
    d=ImageDraw.Draw(im)
    def diamond(x,y,r,c):d.polygon([(x,y-r),(x+r,y),(x,y+r),(x-r,y)],fill=c)
    def star(x,y,r,c):
        d.line((x-r,y,x+r,y),c,2);d.line((x,y-r*2,x,y+r*2),c,2);diamond(x,y,r//2+1,c)
    if k==32: # Right cheek. A chased sun and hairline cracks follow the taper.
        d.polygon([(0,0),(64,0),(64,14),(29,19),(0,10)],shadow)
        d.polygon([(0,13),(45,22),(10,53),(0,44)],bone)
        d.polygon([(56,0),(64,0),(64,64),(29,64),(48,48)],'#8a6954')
        d.line([(57,0),(48,39),(30,62)],line,5)
        d.line([(54,0),(45,38),(27,62)],gold,2)
        d.line([(6,0),(17,21),(17,36)],shadow,2)
        diamond(17,26,5,line);diamond(17,26,3,turq)
        d.line([(48,36),(39,33),(36,28),(28,26)],'#8d6e5b',1)
        d.line([(38,33),(31,36)],shadow,1)
        star(35,16,4,sun)
    elif k==33: # The brow has two intact plates and a repaired temple.
        for s in (-1,1):
            def pts(seq):return [(32+s*x,y) for x,y in seq]
            d.polygon(pts([(0,0),(32,0),(32,12),(0,39)]),shadow)
            d.line(pts([(0,41),(32,14)]),gold,2)
            d.polygon(pts([(0,64),(32,34),(32,64)]),'#907260')
            d.line(pts([(2,56),(26,30)]),white,3)
            d.line(pts([(29,11),(26,24),(27,34),(24,41)]),line,1)
            diamond(32+s*23,24,2,sun)
        diamond(32,41,6,line);diamond(32,41,4,gold);diamond(32,41,2,ink)
        d.line((32,47,32,64),shadow,1)
    elif k==34: # Moving iris, cut into the eye well.
        for r,col in [(31,'#321917'),(29,gold),(26,line),(24,'#f48119'),(20,'#ffcc39'),(15,sun),(11,ink)]:
            d.ellipse((32-r,32-r,32+r,32+r),fill=col)
        for i in range(16):
            a=i*pi/8
            d.line((32+21*cos(a),32+21*sin(a),32+26*cos(a),32+26*sin(a)),shadow,2)
        d.ellipse((27,14,37,50),fill=ink)
        d.rectangle((19,17,24,22),fill='#fffffa')
        d.rectangle((37,37,39,39),fill=white)
    elif k in (35,42): # Embroidered midnight silk, long gold stems and inset stars.
        for x in (3,6,57,60):d.line((x,0,x,63),gold if x in (3,60) else line,2)
        for y in (9,31,53):
            for s in (-1,1):
                d.line([(32,y-11),(32+s*17,y),(32,y+11)],line,2)
                d.line([(32+s*6,y-7),(32+s*17,y),(32+s*11,y+4)],gold,1)
                diamond(32+s*22,y,2,turq)
            star(32,y,4,sun if y==31 else gold)
        if k==42:
            for y in (55,59,62):d.line((0,y,63,y),gold if y==59 else line,2)
    elif k==36: # Articulated chin
        d.polygon([(0,0),(64,0),(64,9),(34,13),(0,9)],shadow)
        for s in (-1,1):
            d.line([(32+s*30,8),(32+s*19,26),(32+s*6,56)],line,3)
            d.line([(32+s*28,8),(32+s*17,26),(32+s*4,56)],gold,2)
        diamond(32,34,7,line);diamond(32,34,4,turq)
    elif k==37: # Enamel lips, fine vent and an offset mending seam
        d.polygon([(0,0),(64,0),(43,24),(30,29),(13,23)],'#947461')
        d.polygon([(5,34),(24,40),(43,40),(60,32),(49,42),(31,45),(15,42)],ink)
        d.line([(17,45),(32,48),(46,45)],white,2)
        d.line([(53,37),(54,46),(49,51),(51,63)],shadow,1)
        for x,y in [(52,43),(50,51),(50,57)]:d.line((x-2,y,x+2,y-1),gold,2)
    elif k in (38,39):
        for r,col in [(31,ink),(30,gold),(28,line),(26,ink),(20,turq),(17,ink),(14,gold),(11,line),(7,ink)]:
            d.ellipse((32-r,32-r,32+r,32+r),fill=col)
        for i in range(24):
            a=i*pi/12;r=20 if i%3==0 else 23
            d.line((32+r*cos(a),32+r*sin(a),32+26*cos(a),32+26*sin(a)),sun if i%3==0 else gold,2)
        star(32,32,4,sun)
    elif k==40:
        d.polygon([(0,0),(26,0),(16,52),(0,60)],'#95705a')
        d.polygon([(43,0),(64,0),(64,64),(51,58)],'#725343')
        d.polygon([(28,8),(36,0),(43,55),(22,55)],white)
        d.line([(0,54),(32,60),(64,54)],line,2)
    elif k==41:
        d.ellipse((8,0,56,64),fill='#231929')
        d.ellipse((15,5,49,59),fill='#391e20')
        d.polygon([(0,0),(64,0),(64,5),(0,17)],shadow)
        d.line([(0,49),(34,61),(64,45)],gold,2)
        for x in (6,10,54,58):d.line((x,31,x,39),line,2)
    elif k==43:
        d.polygon([(0,0),(63,0),(63,14),(0,19)],bone)
        d.polygon([(0,24),(63,16),(63,46),(0,55)],'#572439')
        d.line([(0,59),(63,45)],gold,3)
        d.line([(0,54),(63,40)],turq,3)
        d.line([(3,37),(12,25),(31,30),(48,22)],gold,2)
        d.line([(5,43),(12,36),(29,36)],line,2)
        diamond(10,32,4,sun)
        diamond(10,32,2,ink)
    # Hard pixel edges stay legible at the entrance and at the bench.
    nearest=Image.Resampling.NEAREST
    return im.resize((32,32),nearest).resize((64,64),nearest)

def materials():
    im=Image.new('RGBA',(512,512))
    for k in range(44):
        tile=alloy(k,32,32) if k<16 else alloy(k-16,12,48) if k<32 else enamel(k)
        im.paste(tile.resize((64,64),Image.Resampling.NEAREST),(k%8*64,k//8*64))
    im.putpixel((0,0),(255,255,255,255))
    return im

def glass():
    # Three lancets and a rose above a split tracery arch. Each lead pane has its own cobalt ramp.
    w,h=192,512
    im=Image.new("RGBA",(w,h),(0,0,0,0))
    rng=Random(45)
    palette=["273151","33476c","455777","3b567b","466989","72849e","233960","534c72","375472"]
    for y in range(h):
        for x in range(w):
            u=abs(x-95.5)
            if y<23+1.2*u+.005*u*u or y>498:continue
            a,b=(x+y)//17,(x-y)//17
            radius=hypot(x-95.5,y-171)
            if radius<48:
                angle=atan2(y-171,x-95.5)
                petal=abs(cos(angle*6))
                color="e5a24b" if radius<9 or 40<radius<44 else "84bacb" if radius<14+23*petal else "445b92"
                if abs(radius-14-23*petal)<2 or abs(radius-46)<2:color="15111c"
            elif y<194+u*.55:
                color="141422" if radius>53 else "a97846"
            else:
                sx=(x%64)-31.5
                crown=(215 if 64<=x<128 else 250)+1.9*abs(sx)
                color=palette[(a*43+b*61+a*b*3)%len(palette)]
                if (x+y)%17<2 or (x-y)%17<2:color="141827"
                if abs(sx)<2 or abs(sx)>25:color="11131c"
                if 21<abs(sx)<23:color="aa7746"
                if y<crown:color="161423"
                if abs(y-crown)<3:color="976337"
                if abs(sx)+abs(y-357)*.34<9:color="e7ad61"
            im.putpixel((x,y),mix(rgb(color),rgb("080815"),.15+.42*(y/h)**3+rng.random()*.13)+(255,))
    return im

def dial():
    im=Image.new("RGBA",(512,512))
    d=ImageDraw.Draw(im)
    def circle(r,c,width=1):
        d.ellipse((256-r,256-r,256+r,256+r),outline="#"+c,width=width)
    def xy(a,r,t=0):
        return (round(256+sin(a)*r+cos(a)*t),round(256-cos(a)*r+sin(a)*t))
    d.ellipse((7,7,505,505),fill="#120f18")
    for r,c,n in [(249,"573729",5),(245,"bc8745",2),(239,"725033",4),(232,"b88c53",1),
                  (221,"825432",1),(183,"c89957",2),(179,"613c29",4),(172,"815733",2),
                  (152,"593725",2),(144,"ac7a3f",1),(104,"6e4833",3)]:
        circle(r,c,n)
    for i in range(156):
        angle=2*pi*i/156
        d.line((xy(angle,223),xy(angle,231 if i%3==0 else 227)),"#f3c675",2)
        d.line((xy(angle,155),xy(angle,169 if i%3==0 else 161)),"#916039",2)
        if i%12==0:
            d.polygon([xy(angle,147),xy(angle,132,5),xy(angle,108),xy(angle,132,-5)],"#d19448")
        if i%6==0:d.line((xy(angle,15),xy(angle,103)),"#624030",3)
    for i,numeral in enumerate(["XIII","I","II","III","IV","V","VI","VII","VIII","IX","X","XI","XII"]):
        a=2*pi*i/13
        for j,letter in enumerate(numeral):
            t=(j-(len(numeral)-1)/2)*12
            for p,q in {'I':[(0,0)],'V':[(-5,0),(5,0)],'X':[(-5,5),(5,-5)]}[letter]:
                d.line((xy(a,213,t+p),xy(a,192,t+q)),"#ffe3a0",3)
            for r in (192,213):d.line((xy(a,r,t-5),xy(a,r,t+5)),"#cd9247",1)
    return im

def distance():
    n=384
    im=Image.new("RGB",(n,n))
    rng=Random(26)
    for y in range(n):
        for x in range(n):
            k=max(0,1-abs(y-133)/158)*(.85+.15*sin(x*pi/48))
            im.putpixel((x,y),mix((4,4,10),(26,25,47),k))
    d=ImageDraw.Draw(im)
    for i in range(450):
        x,y=rng.randrange(n),rng.randrange(n)
        d.point((x,y),rng.choice(("#716359","#514d6a","#625638")))
    for layer,c in enumerate(("#171525","#100e19","#080711")):
        for x in range(0,n,15):
            y=rng.randrange(135,229)+layer*33
            d.rectangle((x-8,y,x+8,n),c)
            d.polygon(((x-8,y),(x,y-41),(x+8,y)),c)
            for dy in range(9,90,12):
                for dx in (-3,0,3):
                    if rng.random()<.35:d.line((x+dx,y+dy,x+dx,y+dy+4),"#92653f")
    return im

def generate(root):
    for name,im in (("alloys",materials()),("city",distance()),("dial",dial()),("window",glass())):
        im.save(root/(name+".png"))
