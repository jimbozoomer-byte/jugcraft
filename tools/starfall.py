"""Falling Stars. Original miniature mineral specimens, painted night skies and observatory architecture."""
from asset_png import save_rgba
import json, math, random
from PIL import Image, ImageDraw
from home_art import box, color, model, noise, paint, panel
from blush_art import bar as b, disk
from tideworks import beam, ring, worn

KEYS="crown petal sail pine eclipse ember drift twin".split()
TITLES=["Sun Crown","Rose Flurry","Azure Sail","Aurora Pines","Violet Eclipse","Ember Trail","Silver Drift","Twin Lanterns"]
COLORS=list(map(color,"ffc65a f694bd 66c9ff 49dba7 b691fe ff8054 d3edff 78e8ef".split()))
GLASS={"glacier":2,"rose":1,"violet":4,"honey":0,"aurora":3,"pearl":6}
STONE={"basalt":"Night Basalt","ashlar":"Star Iron Ashlar","ivory":"Moonstone Courses","peacock":"Peacock Observatory Tile"}
D,N,V,W,H,G,B,I,P,K="fall_dark fall_blue fall_plum walnut honey gilt bronze iron cream ebony".split()
BLACK,BLUE,GRAY,GOLD,WHITE=map(color,"121323 293451 536582 f7be62 fff3d0".split())

def mix(a,b,t):
    t=max(0,min(1,t))
    return tuple(round(i*(1-t)+j*t) for i,j in zip(a,b))

def star(d,x,y,r,t):
    d.line((x-r,y,x+r,y),fill=t)
    d.line((x,y-r-1,x,y+r+1),fill=t)
    if r>=2:d.rectangle((x-1,y-1,x+1,y+1),fill=t)

def vista(n):
    # Same valley seen through eight windows. The silhouettes, moon and meteor radiant move with the forecast.
    t=COLORS[n]
    rng=random.Random(270+n)
    img=Image.new("RGB",(160,100))
    d=ImageDraw.Draw(img)
    horizon=mix((80,60,117),t,.66)
    for y in range(100):
        d.line((0,y,159,y),fill=mix((12,17,47),horizon,(y/74)**1.52))
    if n in (2,3,7):
        for x in range(160):
            y=int(25+11*math.sin(x/24+n)+5*math.cos(x/11)+rng.uniform(-1.5,1.5))
            for j in range(18):
                d.point((x,y-j),fill=mix(img.getpixel((x,y-j)),t,.43*(1-j/18)))
    for j in range(117):
        x,y=rng.randrange(160),rng.randrange(60)
        if j<8:star(d,x,y,1,WHITE)
        else:d.point((x,y),fill=mix(img.getpixel((x,y)),WHITE,rng.uniform(.2,1)))
    mx,my=119+round(8*math.sin(n)),19+n%3*3
    for a in range(-10,11):
        for c in range(-10,11):
            if a*a+c*c>100:continue
            phase=n*math.pi/4
            lit=c*math.sin(-phase)+math.sqrt(max(0,100-c*c-a*a))*math.cos(phase)>0
            d.point((mx+c,my+a),fill=(WHITE if noise(a,c)>22 else (236,203,157)) if lit else (37,30,58))
    for j in range(3):
        tint=mix(horizon,BLACK,.49+.21*j)
        for x in range(160):
            y=int(54+j*11+9*math.sin(x/17+n+j)+5*math.sin(x/8+j*n)+rng.uniform(-1,1))
            d.line((x,y,x,99),fill=tint)
            if j==0 and y<48:d.line((x,y,x,y+rng.randint(0,4)),fill=mix(horizon,WHITE,.65))
            if j==2 and rng.random()<.19:
                r=rng.randrange(4,16)
                d.polygon([(x,y-r),(x-r//4,y+2),(x+r//4,y+2)],fill=tint)
    # Individual landmarks along the horizon.
    x=116
    if n in (0,4):
        d.rectangle((x-17,65,x+18,90),fill=BLACK)
        d.pieslice((x-17,47,x+17,79),180,360,fill=BLACK)
        d.line((x,47,x+9,39),fill=BLACK,width=4)
        d.line((x-16,64,x+17,64),fill=GOLD)
        for u in (-11,-4,4,11):d.rectangle((x+u,69,x+u+2,74),fill=t)
    elif n in (2,7):
        for y in range(76,100):
            d.line((0,y,159,y),fill=mix(BLACK,BLUE,(100-y)/28))
            for _ in range(3):
                u=int(rng.gauss(x,12))
                d.line((u,y,u+rng.randrange(6),y),fill=mix(BLUE,t,rng.random()))
        d.polygon([(98,72),(138,72),(131,79),(106,79)],fill=BLACK)
        d.line((117,42,117,75),fill=BLACK,width=2)
        d.polygon([(119,46),(119,70),(134,70)],fill=mix(t,WHITE,.45))
        d.polygon([(115,52),(115,70),(103,70)],fill=BLACK)
    elif n in (1,5):
        for u,h in ((90,18),(104,26),(118,34),(132,22),(146,14)):
            d.rectangle((u-7,83-h,u+7,89),fill=BLACK)
            d.polygon([(u-9,84-h),(u,71-h),(u+9,84-h)],fill=BLACK)
            for y in range(86-h,80,6):
                for a in (-3,2):d.rectangle((u+a,y,u+a+1,y+2),fill=GOLD if rng.random()<.58 else BLUE)
    else:
        for u,h in ((87,16),(100,27),(118,46),(136,31),(150,20)):
            for j in range(4):
                v=80-h+j*h//5
                w=3+j*3
                d.polygon([(u,v),(u-w,v+h//3),(u+w,v+h//3)],fill=BLACK)
                d.line((u,v,u-w,v+h//3),fill=t)
            d.rectangle((u-2,75,u+2,90),fill=BLACK)
    for i in range(1+n%4):
        x,y=94-i*23,21+i*5
        d.line((x,y,x-15,y+12),fill=t)
        d.point((x-15,y+12),fill=WHITE)
    for j in range(52):
        x,y=74-j,52-int(j*.78)
        for a in range(-4,5):
            d.point((x,y+a),fill=mix(img.getpixel((x,y+a)),t,(1-abs(a)/5)*(1-j/52)))
        if j<35:d.point((x,y),fill=WHITE)
        if j%2==0:d.point((x,y+rng.randrange(-8,9)),fill=t)
    star(d,74,52,4,WHITE)
    for x in range(160):
        y=91+round(math.sin(x/15)*4)
        d.line((x,y,x,99),fill=BLACK)
        if x<43 and rng.random()<.35:
            h=rng.randrange(8,28)
            d.polygon([(x,y-h),(x-4,y+3),(x+4,y+3)],fill=BLACK)
    return img

def masonry(k):
    base=dict(basalt=(44,45,69),ashlar=(81,99,123),ivory=(210,197,181),peacock=(30,105,119))[k]
    def px(x,y):
        h=16 if k in ("basalt","peacock") else 8
        a=(x+(y//h)*8)%16
        c=y%h
        if a==0 or c==0:return mix(base,BLACK,.59)
        shade=18 if c==1 or a==1 else -15 if c==h-1 or a==15 else 0
        if k=="ashlar" and (a,c) in ((2,2),(14,2),(2,6),(14,6)):return GOLD
        if k=="peacock":
            d=abs(a-8)+abs(c-8)
            if d in (7,2):return GOLD
            if d<7:return worn(BLUE,x,y)
        return worn(base,x,y,shade+(noise(a//3,c//3)-50)//4)
    return paint(16,px)

def window(n):
    t=COLORS[n]
    img=Image.new("RGBA",(32,32),(*t,43))
    d=ImageDraw.Draw(img)
    # Quarter stars meet at the corners of a wall. The luminous tracery repeats across pane faces.
    for y in range(32):
        for x in range(32):
            a,c=min(x,31-x),min(y,31-y)
            radius=a+c
            if radius<9:
                rgb=mix(t,WHITE,(noise(x//4,y//4)+30)/160)
                fill=(*rgb,175)
            elif radius in (9,13):fill=(*GOLD,236)
            elif radius in (10,14):fill=(*BLACK,233)
            elif min(a,c)==0 and max(a,c)<15:fill=(*BLUE,224)
            else:fill=(*mix(t,WHITE,(x+y)%17/24),105 if (x+y)%17<2 else 44)
            d.point((x,y),fill=fill)
    star(d,15,15,3,(*WHITE,251))
    for x,y in ((14,12),(16,18),(10,17),(21,14)):d.point((x,y),fill=(*GOLD,245))
    return img

def mosaic(n):
    t=COLORS[n]
    img=Image.new("RGB",(32,32),BLACK)
    d=ImageDraw.Draw(img)
    d.rectangle((1,1,30,30),outline=GOLD)
    for u in (2,29):
        for v in (2,29):d.rectangle((u-1,v-1,u+1,v+1),fill=t)
    for r,c in ((13,BLUE),(11,GOLD),(10,BLACK)):
        d.ellipse((16-r,16-r,15+r,15+r),fill=c)
    for j in range(8):
        a=j*math.pi/4
        u,v=round(15.5+8*math.cos(a)),round(15.5+8*math.sin(a))
        d.line((16,16,u,v),fill=mix(t,GOLD,.44))
    phase=n*math.pi/4
    for y in range(-5,6):
        for x in range(-5,6):
            if x*x+y*y>25:continue
            lit=x*math.sin(-phase)+math.sqrt(max(0,25-x*x-y*y))*math.cos(phase)>0
            d.point((16+x,16+y),fill=WHITE if lit else mix(BLUE,t,.46))
    star(d,7,10,1,t);star(d,24,21,1,t)
    return img

def textures():
    out={D:paint(16,lambda x,y:worn(BLACK,x,y)),N:paint(16,lambda x,y:worn(BLUE,x,y)),
         V:paint(16,lambda x,y:worn((91,45,78),x,y))}
    for n,key in enumerate(KEYS):
        t=COLORS[n]
        out["fall_"+key]=paint(16,lambda x,y:worn(t,x,y,12 if (x+y//3)%7<2 else -11))
        out["fall_"+key+"_pale"]=paint(16,lambda x,y:worn(mix(t,WHITE,.55),x,y))
        out["fall_mosaic_"+key]=mosaic(n)
        out["fall_vista_"+key]=vista(n).resize((128,128),Image.Resampling.NEAREST)
    for k in STONE:out["fall_"+k]=masonry(k)
    for k,n in GLASS.items():out["fall_glass_"+k]=window(n)
    return out

def gem(n):
    return "fall_"+KEYS[n]

def prism(x,y,z,length,w,t,angle=0):
    # The base pivots at the matrix. Change the section at the tip to expose two bright facets.
    a=math.radians(angle)
    def cut(offset,h,width,depth,mat):
        return beam(x-offset*math.sin(a),y+offset*math.cos(a),z,width,h,depth,mat,"z",angle)
    return [cut(length*.42,length*.84,w,w*.78,t),cut(length*.91,length*.14,w*.65,w*.56,t+"_pale"),
            cut(length*1.01,length*.07,w*.32,w*.33,t+"_pale")]

def foot():
    return (disk(8,0,8,6.03,.61,D)+disk(8,.61,8,5.78,.24,G)+disk(8,.85,8,5.43,.57,N)
            +[b(8,.22,2.01,4.79,.87,.18,B),b(8,.44,1.89,3.27,.36,.1,P)])

def specimen(n):
    t=gem(n)
    p=foot()+disk(8,1.42,8,3.91,1.39,D)
    if n==0:
        for j in range(-2,3):
            p+=prism(8+j*1.32,2.5,8+.17*abs(j),8.9-abs(j)*1.55,1.49,t,-22.5*j)
        p+=disk(8,3.03,8,3.78,.52,B)
    if n==1:
        for j in (-1,1):
            p+=prism(8+j,2.35,8.71,8.68,2.19,t,-j*22.5)
            p+=prism(8+j,2.25,7.09,6.44,2.1,t,-j*45)
            p+=prism(8+j*.48,2.7,5.69,4.18,1.56,gem(4),-j*22.5)
        p+=prism(8,2.55,9.99,9.51,1.67,t)
    if n==2:
        p+=prism(7,2.61,9,10.64,2.51,t,0)+prism(10,2.55,7,6.41,2.17,t,-22.5)
        for j in range(4):p.append(b(5.3,3.06+j*2,9,2.4-j*.55,2,.98,t+"_pale"))
        p+=prism(8,2.43,5.98,3.67,1.38,gem(6),22.5)
    if n==3:
        for x,z,h in ((8,9,10.61),(4.91,7,6.3),(10.97,6.8,7.34)):
            p+=prism(x,2.36,z,h,1.11,t)
            for j in range(3):
                width=(3.14-j*.65)*h/10
                p+=disk(x,2.91+h*(.15+.21*j),z,width*.6,.73,t if j!=1 else t+"_pale")
                p+=disk(x,3.64+h*(.15+.21*j),z,width*.42,.58,t)
    if n==4:
        halo=ring(8,7.85,8.71,5.71,1.01,1.34,[t,t,t+"_pale",G])
        p+=halo[:2]+halo[4:]+disk(8,2.4,8,1.11,3.62,B)
        p+=[b(8,5.01,7.81,4.61,5.63,3.42,D),b(8,5.87,7.81,5.87,3.92,3.46,D),
            b(9.91,9.04,6.03,.47,.47,.14,t,glow=12)]
    if n==5:
        p+=prism(7,2.3,8.24,9,4.06,t,-22.5)
        p+=[beam(7.56,6.83,6.46,1.61,8.43,.42,D,"z",-22.5),beam(10.21,6.11,6.44,1.32,5.26,.58,N,"z",-22.5)]
        for j in (0,1,2):p+=prism(6-j*.54,2.5,7+j,3+j*.8,.81,t,22.5+j*22.5)
    if n==6:
        for j in range(-3,4):
            p+=prism(8,4.12,8+j*.24,6.48+.54*math.cos(j*2),.84,t,j*22.5)
        p+=disk(8,2.48,8,2.14,2.23,I)+disk(8,4.71,8,1.38,.72,t+"_pale")
        for j in (-1,0,1):p+=prism(8,3,6.61,4,.65,t,45*j)
    if n==7:
        for x,z,h,g in ((5.32,9,6.2,t),(10.67,7,3.9,gem(1))):
            p+=disk(x,2.6,z,.63,h-2.6,B)+disk(x,h,z,2.11,.42,G)
            p+=disk(x,h+.42,z,1.87,3.82,g)+disk(x,h+4.24,z,2.12,.42,G)
            p+=prism(x,h+4.66,z,1.97,1.33,g)
    return p

def raw(iron):
    p=[]
    if iron:
        for x,y,z in ((5,0,8),(11,0,8),(8,2.49,8)):
            p+=[b(x,y,z,5.65,1.92,10,N),b(x,y+1.92,z,4.66,.57,9.01,I),
                b(x,y+2.49,z+.8,1.64,.05,.44,G),b(x,y+2.5,z+.8,.44,.06,1.64,G)]
    else:
        for i,(x,z,h,a) in enumerate(((7.1,9.1,8,22.5),(9.4,8,6,-22.5),(7.3,6.4,4,45))):
            p+=prism(x,.57,z,h,2.21,gem((7,4,1)[i]),a)
        p+=disk(8,0,8,4.41,1.09,gem(2))
    return p

def basin():
    p=disk(8,0,8,6.36,.69,D)+disk(8,.69,8,5.16,.42,G)+disk(8,1.11,8,3.36,1.26,N)
    p+=disk(8,2.37,8,1.86,3.96,B)+disk(8,4.29,8,2.53,.65,gem(7))
    p+=disk(8,6.33,8,4.91,1,D)+disk(8,7.33,8,7.21,.81,G)+disk(8,8.14,8,6.91,.48,N)
    p+=[b(8,8.62,8,9.6,.12,9.6,panel(D,"up","fall_mosaic_eclipse"),glow=5)]
    for x,z in ((1.54,8),(14.46,8),(8,1.54),(8,14.46)):
        p+=disk(x,8.62,z,.81,1.31,G)+disk(x,9.93,z,.65,.77,gem(7))
    for x,z in ((3.67,3.67),(3.67,12.33),(12.33,3.67),(12.33,12.33)):
        p.append(b(x,8.13,z,1.18,1.23,1.18,B))
    return p

def dial(n,lit):
    t=gem(n)
    return [b(8,0,8,13,1,6,D),b(8,1,8,10,.45,4,G),b(8,1.45,8,3,1.46,2.6,B),
            b(8,2.91,8,12.91,12.91,2.85,N),
            b(8,3.31,6.43,12.11,12.11,.41,panel(G,"north","fall_mosaic_"+KEYS[n]),glow=12 if lit else 0),
            b(8,.26,4.94,4,.54,.32,t if lit else D,glow=12 if lit else 0)]

def orrery():
    p=foot()+disk(8,1.42,8,2.11,.75,B)+disk(8,2.17,8,.76,6.43,G)
    p+=ring(8,8.6,8.3,6.67,.37,.42,[G,B])
    p+=ring(8,8.6,8.31,4.66,.29,.29,[B])
    p+=disk(8,6.95,8,1.74,3.21,gem(0))+disk(8,7.7,8,1.97,1.65,gem(0)+"_pale")
    for n,(dx,dy) in enumerate(((0,6.6),(3,3),(6.53,0),(3,-3),(0,-6.62),(-3,-3),(-6.53,0),(-3,3))):
        p+=[b(8+dx,7.81+dy,7.94,1.55,1.58,1.59,gem(n),glow=11)]
    return p

def framed(n):
    return [b(8,2.4,14.97,15.77,11.2,1.4,W),b(8,2.85,14.22,15,.1,1,G),
            b(8,3,14.18,14.89,10,.25,G),b(8,3.36,14,14.17,9.28,.21,panel(N,"north","fall_vista_"+KEYS[n]))]

def lamp(n,hanging=False):
    t=gem(n)
    p=[b(8,5,8,5.41,5.43,5.41,t,glow=15)]
    p+=disk(8,4.51,8,3.41,.49,B)+disk(8,10.43,8,3.41,.52,G)
    for x in (5.26,10.74):
        for z in (5.26,10.74):p.append(b(x,4.98,z,.35,5.47,.35,D))
    for axis in ("x","z"):
        for a in (-45,45):
            for side in (-1,1):
                x,z=(8+2.74*side,8) if axis=="x" else (8,8+2.74*side)
                p.append(beam(x,7.71,z,.22,7.24,.22,B,axis,a))
    if hanging:
        p+=disk(8,10.95,8,2.11,1.11,N)+disk(8,12.06,8,.48,3.58,B)+disk(8,15.64,8,2.11,.36,G)
        p+=disk(8,3.61,8,1.48,.9,G)+disk(8,2.74,8,.56,.87,G)
    else:
        p+=disk(8,0,8,4,.61,N)+disk(8,.61,8,1.66,.45,G)+disk(8,1.06,8,.93,3.45,B)
        p+=disk(8,10.95,8,2.42,.77,N)+disk(8,11.72,8,1,.93,G)
    return p

def cabinet():
    p=[b(8,0,8,16,.96,16,D),b(8,.96,8.37,16,13.69,15.26,W),
       b(8,14.65,8,16,.27,16,G),b(8,14.92,8,16,1.08,16,N)]
    for j in range(3):
        for i in range(2):
            x,y=4+8*i,1.18+j*4.49
            p+=[b(x,y,.54,7.54,4.21,.54,N),b(x,y+1.67,.22,3.44,1.52,.19,B),
                b(x,y+1.97,.09,2.72,.85,.07,P),b(x,y+.81,.14,1.52,.44,.27,G)]
    return p

def plinth():
    return [b(8,0,8,14,.97,14,D),b(8,.97,8,13,.34,13,G),
            b(8,1.31,8,10.91,12.71,10.91,N),b(8,14.02,8,13,.34,13,G),
            b(8,14.36,8,15,1.64,15,V),
            b(8,6.74,2.41,4.13,2.31,.32,B),b(8,7.04,2.19,3.6,1.71,.19,P)]

def table():
    p=[b(8,14.72,8,16,1.28,16,W),b(8,14.36,8,16,.36,16,G),b(8,12.72,8,14,1.64,14,N)]
    for x in (1.76,14.24):
        for z in (1.76,14.24):
            p+=[b(x,0,z,1.14,12.72,1.14,D),b(x,.55,z,1.3,.66,1.3,B),b(x,10.95,z,1.42,.55,1.42,G)]
    return p

def seat():
    return (disk(8,0,8,5.24,.59,D)+disk(8,.59,8,1.12,5.24,B)+disk(8,3.93,8,1.67,.62,G)
            +disk(8,5.83,8,5.4,.67,N)+disk(8,6.5,8,5.19,1.5,V))

def loupe():
    p=[b(8,0,8,12,.71,9,W),b(8,.71,8,11.4,.14,8.4,P),b(4.19,.85,8,.98,6.61,.93,B),
       b(5.86,6.82,8,4.23,.61,.69,G)]
    p+=disk(4.2,.85,8,1.46,.76,N)+ring(10.24,6.91,8,3.33,.43,.58,[G,B])
    p+=prism(10.28,.85,7,2.72,1.67,gem(3),-22.5)
    p+=[beam(6.73,1.08,5.71,.49,.38,3.01,D,"y",-45),beam(7.29,1.09,6.27,.23,.36,3.01,I,"y",-45)]
    return p

def logbook():
    p=[]
    for s in (-1,1):
        x=8+s*3.63
        p+=[b(x,0,8,7.25,.54,10.2,V),b(x,.54,8,7.01,.77,9.81,P)]
    p.append(b(4.3,1.31,8,5.93,.13,7.91,panel(N,"up","fall_mosaic_drift")))
    for i in range(6):p.append(b(11.4,1.31,5.63+i,4.12-(i%3)*.72,.09,.19,D))
    return p+[beam(13.83,1.68,8,.52,.53,8.29,G,"y",22.5),b(8,.23,2.59,.78,.32,1.31,gem(1))]

def astrolamp():
    p=disk(8,0,8,4.97,.74,D)+disk(8,.74,8,3.66,.38,G)+disk(8,1.12,8,.83,4.38,B)
    p+=ring(8,9.21,8,6.25,.47,.69,[G,B])
    p+=disk(8,5.5,8,2.99,.72,B)+disk(8,6.22,8,2.69,4.37,gem(6)+"_pale")+disk(8,10.59,8,2.27,.92,gem(6))
    p+=disk(8,11.51,8,1.46,.58,P)
    for e in p:
        if any("drift" in f["texture"] for f in e["faces"].values()):e["light_emission"]=15
    return p

def telescope():
    p=[beam(6.33,4.35,7,1.04,9.2,1.04,W,"z",-22.5),beam(9.67,4.35,7,1.04,9.2,1.04,W,"z",22.5),
       beam(8,4.35,9.03,1.04,9.2,1.04,W,"x",-22.5),b(8,8.37,8,2.13,2.25,2.41,B)]
    for d,length,width,t in ((-5.8,1.4,1.3,D),(-4,2.2,1.67,G),(0,5.99,2.69,N),
                              (2.8,.51,2.81,G),(4.43,2.78,3.26,B),(5.86,.54,3.49,G),(6.16,.14,2.98,gem(2))):
        p.append(beam(8+d*math.cos(math.pi/8),10.87+d*math.sin(math.pi/8),8,length,width,width,t,"z",22.5))
    return p

def chandelier():
    p=disk(8,15.37,8,2.42,.63,N)+disk(8,10.67,8,.32,4.7,G)+disk(8,10.11,8,1,.56,B)
    for i in range(8):
        a=i*math.pi/4
        x,z=6*math.cos(a),6*math.sin(a)
        h=2.39+1.6*(i%3)
        p+=[beam(8+x/2,10.33,8+z/2,6.22,.22,.21,B,"y",-45*i),
            b(8+x,h,8+z,.24,10.31-h,.24,G),b(8+x,h-1.67,8+z,1.61,1.67,1.61,gem(i),glow=14),
            b(8+x,h,8+z,1.07,.34,1.07,B)]
    return p

def arch(which):
    p=[b(8,0,8,7.91,16,7.91,N)]
    for x in (4.19,11.81):
        for z in (4.19,11.81):p.append(b(x,.02,z,.62,15.96,.62,B))
    if which=="foot":
        for y,w,h,t in ((0,14,1.71,D),(1.71,12,.51,G),(2.22,10,2.41,N),(4.63,10,.41,G)):
            p.append(b(8,y,8,w,h,w,t))
    if which=="head":
        for y,w,h,t in ((10.96,10,.41,G),(11.37,10,2.41,N),(13.78,12,.51,G),(14.29,16,1.71,D)):
            p.append(b(8,y,8,w,h,w,t))
    return p

def cube(name):
    return [box(0,0,0,16,16,16,name+"!",cull=True)]

# Entry fields are key, display name, type, builder, ingredients, yield.
# A specimen and the two raw resources can also be placed directly. They enter through a catch.
LIST=[
 ("basin","Starfall Basin","basin",basin,"cauldron amethyst_shard copper_ingot spyglass",1),
 ("iron","Star Iron Ingots","metal",lambda:raw(True),"",1),
 ("glass","Sky Glass Shards","metal",lambda:raw(False),"",1),
 ("dial","Shower Signal Dial","dial",lambda:dial(0,False),"@iron redstone clock",1),
 ("orrery","Eight Nights Orrery","orrery",orrery,"clock "+" ".join("@sample_"+k for k in KEYS),1),
 ("cabinet","Astronomer's Specimen Drawers","cabinet",cabinet,"@iron barrel blue_dye",1),
 ("plinth","Velvet Mineral Plinth","wood",plinth,"@iron purple_wool smooth_stone",4),
 ("table","Brass Inlay Study Table","wood",table,"@iron spruce_slab",2),
 ("stool","Plum Observatory Stool","seat",seat,"@iron purple_wool",2),
 ("loupe","Mineralogist's Lens","metal",loupe,"@glass gold_nugget paper",1),
 ("logbook","Illustrated Meteor Journal","wood",logbook,"@glass book feather",1),
 ("scope","Starfall Transit Telescope","metal",telescope,"@iron spyglass",1),
 ("moon_lamp","Lunar Halo Lamp","light",astrolamp,"@glass glowstone gold_nugget",2),
 ("chandelier","Eight Nights Chandelier","light",chandelier,"@iron @glass glowstone",2),
]
for i,k in enumerate(KEYS):
    LIST.extend([
        ("sample_"+k,TITLES[i]+" Specimen","sample",lambda n=i:specimen(n),"",1),
        ("print_"+k,TITLES[i]+" Observatory Print","print",lambda n=i:framed(n),"@sample_"+k+" paper",1),
        ("mosaic_"+k,TITLES[i]+" Moon Mosaic","stone",lambda k=k:cube("fall_mosaic_"+k),"@sample_"+k+" calcite",8),
    ])
for k,n in GLASS.items():
    dye={0:"yellow",1:"pink",2:"light_blue",3:"lime",4:"purple",6:"white"}[n]+"_dye"
    key="glass_"+k
    title=k.title()+" Sky Glass"
    LIST.extend([
        (key,title,"glass",lambda k=k:cube("fall_glass_"+k),"@glass glass "+dye,16),
        (key+"_pane",title+" Pane","pane",None,"@"+key+" @"+key,8),
        ("lamp_"+k,k.title()+" Star Lantern","light",lambda n=n:lamp(n),"@glass lantern "+dye,2),
        ("drop_"+k,k.title()+" Pendant Star Lantern","light",lambda n=n:lamp(n,True),"@lamp_"+k+" iron_nugget",1),
    ])
for k,title in STONE.items():
    vanilla=dict(basalt="basalt",ashlar="deepslate_bricks",ivory="calcite",peacock="cyan_terracotta")[k]
    LIST.extend([
        (k,title,"stone",lambda k=k:cube("fall_"+k),"@iron "+vanilla,16),
        (k+"_slab",title+" Slab","slab",None,"@"+k+" @"+k+" @"+k,6),
        (k+"_stairs",title+" Stairs","stairs",None," ".join(["@"+k]*6),6),
    ])
for i,(k,title) in enumerate((("foot","Base"),("shaft","Shaft"),("head","Capital"))):
    LIST.append(("column_"+k,"Astrarium Column "+title,"metal",lambda k=k:arch(k),"@ashlar "+"gold_nugget "*(1+i),4))

def names():
    return {"starfall_"+entry[0] for entry in LIST}

def glazing(write,assets,name,tex):
    from diagonal_connections import diagonal_parts, pane_arm
    block="jugcraft:block/home/"+name
    for section in ("post","side","side_alt","noside","noside_alt"):
        write(assets/f"models/block/home/{name}_{section}.json",dict(parent="minecraft:block/template_glass_pane_"+section,
              textures=dict(edge="jugcraft:block/home/fall_ashlar",pane=tex)))
    parts=[{"apply":{"model":block+"_post"}}]
    for direction,side,rotation,cap,cap_rotation in (
            ("north","side",0,"noside",0),("east","side",90,"noside_alt",0),
            ("south","side_alt",0,"noside_alt",90),("west","side_alt",90,"noside",270)):
        for connected,section,angle in (("true",side,rotation),("false",cap,cap_rotation)):
            parts.append({"when":{direction:connected},"apply":{"model":block+"_"+section,"y":angle}})
    arm="jugcraft:block/diagonal/"+name
    write(assets/f"models/block/diagonal/{name}.json",dict(parent=block+"_side",elements=pane_arm()))
    write(assets/f"blockstates/{name}.json",dict(multipart=parts+diagonal_parts(arm)))

def shaped(write,assets,key,kind):
    from tower import stairs_blockstate
    name="starfall_"+key
    root=key.rsplit("_",1)[0]
    loc="jugcraft:block/home/"+name
    tex="jugcraft:block/home/fall_"+root
    textures=dict(bottom=tex,top=tex,side=tex)
    if kind=="pane":
        glazing(write,assets,name,tex)
        write(assets/f"models/block/home/{name}.json",dict(parent="minecraft:item/generated",textures=dict(layer0=tex)))
        return
    if kind=="stairs":
        for suffix in ("","_inner","_outer"):
            parent="minecraft:block/"+(suffix[1:]+"_" if suffix else "")+"stairs"
            write(assets/f"models/block/home/{name}{suffix}.json",dict(parent=parent,textures=textures))
        states=stairs_blockstate(loc)
    else:
        for suffix in ("","_top"):
            write(assets/f"models/block/home/{name}{suffix}.json",dict(parent="minecraft:block/slab"+suffix,textures=textures))
        states=dict(variants={"type=bottom":dict(model=loc),"type=top":dict(model=loc+"_top"),
                              "type=double":dict(model="jugcraft:block/home/starfall_"+root)})
    write(assets/f"blockstates/{name}.json",states)

def save_models(write,assets,key,kind,parts):
    name="starfall_"+key
    if kind in ("slab","stairs","pane"):
        shaped(write,assets,key,kind)
        return
    def save(suffix,e):
        loc="block/home/"+name+suffix
        obj=model(e,D)
        obj["textures"]["particle"]=obj["textures"][next(iter(e[0]["faces"].values()))["texture"][1:]]
        write(assets/("models/"+loc+".json"),obj)
        return "jugcraft:"+loc
    base=save("",parts)
    states={}
    def face(suffix,art):
        for i,d in enumerate(("north","east","south","west")):states["facing="+d+suffix]=dict(model=art,y=90*i)
    if kind in ("glass","stone"):states[""]=dict(model=base)
    elif kind=="dial":
        for i in range(8):
            for lit in (False,True):
                key2=f",phase={i},lit={str(lit).lower()}"
                face(key2,base if not i and not lit else save("_"+str(i)+("_lit" if lit else ""),dial(i,lit)))
    elif kind=="cabinet":
        face(",open=false",base)
        # The label and pull move with the open top drawer.
        opened=cabinet()
        for part in opened[-8:]:
            for field in ("from","to"):part[field][2]-=2.5
        opened.append(b(8,10.22,1.14,15.34,3.87,5.87,W))
        face(",open=true",save("_open",opened))
    else:face("",base)
    write(assets/f"blockstates/{name}.json",dict(variants=states))

def tag(write,data,ns,key,values):
    path=data.parent/ns/("tags/block/"+key+".json")
    obj=json.loads(path.read_bytes()) if path.is_file() else dict(replace=False,values=[])
    obj["values"]=[v for v in obj["values"] if v not in values]+values
    write(path,obj)

def generate(write,assets,data):
    from winter_fair import bounds
    art=assets/"textures/block/home"
    art.mkdir(parents=True,exist_ok=True)
    gallery=assets/"textures/gui/starfall"
    gallery.mkdir(parents=True,exist_ok=True)
    for k,img in textures().items(): save_rgba(img, art/(k+".png"))
    for i,k in enumerate(KEYS): save_rgba(vista(i), gallery/(k+".png"))
    lang_path=assets/"lang/en_us.json"
    lang=json.loads(lang_path.read_bytes())
    defs=[]
    tags={}
    gate=[dict(condition="jugcraft:feature_enabled",feature="concordance")]
    def recipe(name,result,ingredients,count):
        items=["jugcraft:starfall_"+s[1:] if s.startswith("@") else "minecraft:"+s for s in ingredients.split()]
        write(data/f"recipe/{name}.json",{"type":"minecraft:crafting_shapeless","category":"misc","fabric:load_conditions":gate,
              "ingredients":items,"result":{"id":"jugcraft:starfall_"+result,"count":count}})
        write(data/f"advancement/recipes/misc/{name}.json",{"parent":"minecraft:recipes/root","fabric:load_conditions":gate,
              "criteria":{"material":{"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":items[0]}]}}},
              "rewards":{"recipes":["jugcraft:"+name]}})
    for key,title,kind,build,ingredients,count in LIST:
        name="starfall_"+key
        item="jugcraft:"+name
        lang["block.jugcraft."+name]=title
        parts=build() if build else []
        defs.append(dict(id=name,kind=kind,box=bounds(parts) if parts else [0,0,0,16,16,16]))
        save_models(write,assets,key,kind,parts)
        write(assets/f"items/{name}.json",dict(model=dict(type="minecraft:model",model="jugcraft:block/home/"+name)))
        tool="axe" if kind in ("seat","print","wood","cabinet") else "pickaxe"
        tags.setdefault("mineable/"+tool,[]).append(item)
        if kind in ("stairs","slab"):tags.setdefault("slabs" if kind=="slab" else "stairs",[]).append(item)
        drop=dict(type="minecraft:item",name=item)
        pool=dict(rolls=1,condition=dict(type="minecraft:survives_explosion"),entries=[drop])
        if kind=="slab":
            del pool["condition"]
            drop["modifier"]=[dict(type="minecraft:set_count",count=2,add=False,
                condition=dict(type="minecraft:match_block",blocks=item,state=dict(type="double"))),dict(type="minecraft:explosion_decay")]
        write(data/f"loot_table/blocks/{name}.json",dict(type="minecraft:block",pools=[pool]))
        if ingredients:recipe(name,key,ingredients,count)
        if kind=="print":recipe(name+"_copy",key,"@"+key+" paper",2)
        if kind=="sample":
            recipe(name+"_iron","iron","@"+key+" iron_nugget",4)
            recipe(name+"_glass","glass","@"+key+" glass",4)
    assert len(defs)==len(names())
    for key,values in tags.items():tag(write,data,"minecraft",key,values)
    tag(write,data,"jugcraft","connects_diagonally",["jugcraft:starfall_glass_"+k+"_pane" for k in GLASS])
    write(data/"starfall.json",defs)
    write(lang_path,lang)

def chapter():
    def page(title,key,*text):
        return dict(title=title,icon="jugcraft:starfall_"+key,text=list(text))
    pages=[
        page("Catch a falling star","basin",
            "Combine a cauldron, spyglass, copper ingot and amethyst shard. Set the Starfall Basin outdoors in the Overworld. Leave air above it. Use it empty-handed to read the next eight nights. Select a stone or use the arrow keys.",
            "Between 18:00 and 06:00 choose tonight and watch the fall. Look up over the bowl. Stay within nine blocks for five seconds. Snow and rain are fine. Friends can watch, then take their own turns. Nothing breaks on landing."),
        page("Keep a collection","orrery",
            "Receive the night's specimen, four star iron and four sky glass. Echo Comet nights double both materials. Night Letters also name the shower. Everyone gets one catch per new world night, even across different basins.",
            "Green marks record your own finds. Trading away a sample keeps the mark. Record all eight for a musical orrery. Use it to play the tune. Crouch and use it to check your album. Craft extras with a clock and a physical set."),
        page("Use spare stones","dial",
            "Place samples as exhibits. Use a spare with paper for a print, calcite for eight moon mosaics, an iron nugget for four star iron or glass for four sky glass. These crafts spend the sample. Duplicate prints with paper.",
            "Use the Shower Signal Dial to cycle to a night. Crouch to go back. It powers nearby redstone during that shower, even under a roof. Pair it with a lamp so you know when to visit the basin."),
        page("Fit out the museum","cabinet",
            "Try specimen drawers under the prints, plinths for stones and stools at a brass study table. Storage and seating work. The book, transit telescope and lens are displays. Each pendant and standing lantern lights the room."),
        page("Glaze the dome","glass_aurora",
            "Combine sky glass shards with ordinary glass and dye. Corners meet in stars. Two matching blocks give eight panes. Pane edges can meet diagonally. Each color has matching lights."),
        page("Build the gallery","ashlar",
            "Combine star iron with basalt, deepslate bricks, calcite or cyan terracotta. Each craft makes sixteen building blocks. Add matching stairs and slabs, moon mosaics and columns with gilded capitals."),
    ]
    for p,items in zip(pages[2:],(LIST[14:38],LIST[1:3]+LIST[5:14],LIST[38:62],LIST[62:]),strict=True):
        p["steps"]=[dict(item="jugcraft:starfall_"+k,label=title) for k,title,*_ in items]
    return dict(title="Falling Stars",icon="jugcraft:starfall_basin",pages=pages)
