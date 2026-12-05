"""Tideworks. Original harbor joinery and hand-charted instrument faces. Coordinates face north."""
import json
import math
from PIL import Image, ImageDraw
from home_art import box, color, model, noise, paint, panel, stamp
from blush_art import bar as b, disk
from winter_fair import bounds

def beam(x,y,z,w,h,d,mat,axis,angle):
    # Every piece is centered, so quarter turns only exchange its dimensions.
    turns=math.floor((angle+45)/90)
    angle-=90*turns
    if turns%2:
        if axis=="z":w,h=h,w
        elif axis=="y":w,d=d,w
        else:h,d=d,h
    assert angle in (-45,-22.5,0,22.5),angle
    return b(x,y-h/2,z,w,h,d,mat,turn=(axis,angle,(x,y,z)) if angle else None)

W,H,O,D,G,B,I,P,R,L,C="walnut honey oak ebony gilt bronze iron cream ruby linen coffee".split()
N,T,A,Y,F,S,K=["tide_"+s for s in "navy teal aqua gold coral salt ink".split()]
PAL={
    N:"182436 1b3349 213b51 29455c 385471",
    T:"13515a 15646c 20747a 318586 439496",
    A:"51aaa8 6ac5be 89d5c6 9de7d1 bbf0d8",
    Y:"dd7023 f8942a ffb537 ffd561 ffeaaa",
    F:"922829 b9352a d64a32 ef6241 f27c53",
    S:"baa78b d6c5a7 e3d4b8 efe1c6 fff0ce",
    K:"101925 141e2a 1a2632 232f3a 293c48",
}
INK,NAVY,SEA,AQUA,GOLD,RED,IVORY,BRASS=[color(s) for s in
    "111925 20374c 19727a 82d7c7 ffd36a e45236 ffecc9 b5783a".split()]
FLAG={
    "pilot":("Pilot Jack",lambda x,y:IVORY if min(x,15-x,y,15-y)<3 else NAVY if x<8 else RED),
    "diver":("Diver Pennant",lambda x,y:IVORY if abs(x-y)<=2 else RED),
    "check":("Checkered Harbor Flag",lambda x,y:SEA if (x//4+y//4)%2 else IVORY),
    "sun":("Rising Sun Flag",lambda x,y:GOLD if abs(x-7.5)+abs(y-7.5)<6 else NAVY),
    "cross":("Signal Cross Flag",lambda x,y:IVORY if 6<=x<=9 or 6<=y<=9 else RED),
    "shoal":("Shoal Flag",lambda x,y:IVORY if (y+(x//3%2))%6<2 else SEA),
}

def worn(rgb,x,y,offset=0):
    value=(noise(x,y,3)-50)//7+offset
    return tuple(max(0,min(255,c+value)) for c in rgb)

def instrument(mark,hand=0):
    """Raised double bezel, enamel ticks, brass center. Positive sweep runs clockwise."""
    img=Image.new("RGB",(32,32),INK)
    d=ImageDraw.Draw(img)
    for inset,c in enumerate((BRASS,GOLD,BRASS,INK,IVORY if mark=="clock" else NAVY)):
        d.ellipse((inset,inset,31-inset,31-inset),fill=c)
    def point(angle,r):
        return (round(15.5+r*math.sin(angle)),round(15.5-r*math.cos(angle)))
    if mark=="rotor":
        for i in range(6):
            a=i*math.pi/3+hand*math.pi/24
            d.polygon([point(a,2),point(a+.25,10),point(a+.8,9),point(a+.42,3)],fill=AQUA)
            d.line([point(a,3),point(a+.25,10)],fill=IVORY)
            d.line([point(a+.42,3),point(a+.8,9)],fill=SEA)
    else:
        gauge=mark in ("level","current")
        col=GOLD if mark=="current" else AQUA
        for i in range(16 if gauge else 12):
            a=math.radians(-120+16*i) if gauge else i*math.pi/6
            d.line([point(a,9 if i%3 else 8),point(a,11)],fill=col if gauge else INK if mark=="clock" else IVORY)
        if gauge:
            a=math.radians(-120+16*hand)
            d.line([point(a,-3),point(a,9)],fill=IVORY,width=2)
            d.rectangle((11,22,20,23),fill=col)
            if mark=="current":d.polygon([(16,19),(20,22),(16,25)],fill=col)
        elif mark=="clock":
            d.line([point(-1,6),(16,16),point(1,9)],fill=INK,width=2)
        else:
            for i in range(4):
                a=i*math.pi/2
                d.polygon([point(a,10),point(a-1.57,2),(16,16)],fill=RED if i==0 else GOLD)
                d.polygon([point(a,10),point(a+1.57,2),(16,16)],fill=IVORY)
    d.ellipse((13,13,18,18),fill=BRASS,outline=INK)
    d.rectangle((15,14,16,15),fill=GOLD)
    return img

def chart():
    img=paint(32,lambda x,y:worn((216,192,145),x,y,-8 if x%8==0 or y%8==0 else 0))
    d=ImageDraw.Draw(img)
    for outline in [[(0,0),(12,0),(10,5),(6,7),(8,11),(3,15),(0,14)],
                    [(31,8),(26,14),(28,17),(22,21),(22,26),(17,31),(31,31)],
                    [(9,20),(11,18),(14,20),(12,24),(8,23)]]:
        d.polygon(outline,fill=SEA,outline=NAVY)
    for x,y in [(4,19),(6,17),(9,15),(12,15),(15,16),(17,17),(19,15),(19,12),(18,9)]:
        d.point((x,y),fill=INK)
    d.line((15,4,19,8),fill=RED,width=2)
    d.line((19,4,15,8),fill=RED,width=2)
    d.line((5,24,5,30),fill=INK)
    d.line((2,27,8,27),fill=INK)
    d.point((5,24),fill=RED)
    return img

def boards(rgb):
    def pixel(x,y):
        seam=(x+(4,12,8,1)[y//4])%16
        v=-37 if y%4==3 or seam==0 else 19 if y%4==0 else (noise(x//5,y,7)-50)//4
        if seam==1 and y%4==1:return INK
        if seam==2 and y%4==2 and noise(x,y)>64:return BRASS
        return worn(rgb,x,y,v)
    return paint(16,pixel)

def textures():
    out={}
    for name,swatch in PAL.items():
        tones=list(map(color,swatch.split()))
        out[name]=paint(16,lambda x,y:tones[min(4,(noise(x,y)+noise(x//3,y//2,2))//41)])
    for name,rgb in [("blue",NAVY),("green",SEA),("white",(220,207,175)),("red",RED)]:
        out["tide_boards_"+name]=boards(rgb)
    for k,(_,fn) in FLAG.items():
        out["tide_flag_"+k]=paint(16,lambda x,y:worn(fn(x,y),x,y,8 if y%4==0 else -9 if y%4==3 else 0))
    for mode in ("level","current"):
        for v in range(16):out["tide_"+mode+str(v)]=instrument(mode,v)
    for mark in ("rotor","clock","compass"):out["tide_"+mark]=instrument(mark)
    strip=Image.new("RGB",(32,256))
    for i in range(8):strip.paste(instrument("rotor",i),(0,i*32))
    out["tide_turning"]=strip
    out["tide_chart"]=chart()
    return out

def plate(x,y,z,w,h,mat,art):
    return b(x,y,z,w,h,.28,panel(mat,"north","tide_"+art))

def studs(x,y,z,w,h,mat=G):
    return [b(x+i*w,y+j*h,z,.63,.63,.24,mat) for i in (-1,1) for j in (-1,1)]

def engine(on):
    p=[b(8,0,8,16,1.65,16,K),b(8,1.65,8.28,15.5,12.65,14.6,T),
       b(8,14.3,8,16,1.62,16,B),b(8,2,1,13.1,12,.55,N),
       plate(8,2.25,.56,11.5,11.5,N,"turning" if on else "rotor")]
    p+=studs(8,7.7,.56,6.45,5.53)
    for i in (-1,1):
        x=8+7.01*i
        p+=[b(x,1.65,8,1.2,12.65,15.2,B),b(x,5.3,.39,.9,4,.19,Y if on else K,glow=12 if on else 0),
            b(8+7.72*i,3,8,.5,10,9,N)]
        for y in range(4,13,2):p.append(b(8+7.91*i,y,8,.18,.6,7,G))
    for z in range(3,14,2):p.append(b(8,15.92,z,10,.08,1.04,K))
    p+=[b(8,3,15.64,10,10,.24,N),b(8,5,15.78,6,6,.22,G),b(8,6,15.91,4,4,.17,K)]
    return p

def gauge(value,current):
    return [b(8,0,8,13,1,6,W),b(8,1,8,11,.7,5,B),b(8,1.7,8,12.8,13.3,3,N),
            b(8,14.95,8,13.4,.67,3.45,G),plate(8,2.25,6.38,12,12,N,("current" if current else "level")+str(value)),
            b(8,1.87,6.31,4,.38,.23,Y if current else A)]

def bell(on):
    p=[b(8,0,8,14,1.22,6,W),b(8,13,8,14,1.44,3,N),b(8,14.44,8,14,.43,3.2,G),
       b(8,11.2,8,1.43,1.8,1.43,I),b(8,14.87,8,4,1,2,Y if on else K,glow=14 if on else 0)]
    for x in (2,14):p+=[b(x,1.22,8,1.65,11.78,1.65,T),b(x,2,8,1.8,.82,1.8,G)]
    for y,r,h,t in [(3.8,1,1.4,B),(5,4.46,.75,B),(5.75,4.02,.6,G),(6.35,3.52,1.2,Y),(7.55,3.08,2.86,G),(10.41,2.54,.84,Y)]:
        p+=disk(8,y,8,r,h,t)
    return p

def ring(x,y,z,r,thick,depth,colors,count=16):
    # Tangent staves meet at each joint. Tiny alternating offsets separate the caps.
    p=[]
    for i in range(count):
        a=i*360/count
        rad=math.radians(a)
        offset=r-thick/2
        p.append(beam(x+offset*math.sin(rad),y+offset*math.cos(rad),z,
                      2*r*math.tan(math.pi/count),thick,depth+(i%2)*.012,
                      colors[i%len(colors)],"z",-a))
    return p

def wheel():
    p=[b(8,0,8,9,1.2,5,W),b(8,1.2,8.8,3,7.8,2.8,O),b(8,7,7,2.48,2.48,3.8,B)]
    p+=ring(8,8.6,6,5.54,1.22,1.19,[H,W,H,H],16)
    for i in range(4):p.append(beam(8,8.6,6,.64,14,1.01,O,"z",45*i))
    for i in range(8):
        a=i*math.pi/4
        p.append(beam(8+6.31*math.sin(a),8.6+6.31*math.cos(a),6,.98,1.63,1.13,H,"z",-45*i))
    return p+[b(8,7.4,5.26,2.42,2.42,.62,G),b(8,8,4.88,1.22,1.22,.24,B)]

def beacon(t,mini=False):
    p=[]
    if mini:
        for y,r,h,mat in [(0,4.4,1.24,I),(1.24,3.3,2,S),(3.24,3,2,F),(5.24,2.71,2,S),(7.24,2.5,2,F),
                          (9.24,3.65,.59,K),(9.83,2.3,.62,G),(13.45,3.2,.61,K),(14.06,2.24,.83,N),(14.89,1.3,.42,K)]:
            p+=disk(8,y,8,r,h,mat)
        p+=[b(8,15.31,8,.57,.68,.57,G),b(8,1.26,4.69,1.75,2.7,.28,N),
            b(8,6.12,5.3,.91,1.65,.22,N),b(8,10.45,8,3.5,3,3.5,t,glow=15)]
        for i in (-1,1):p.append(b(8+i*1.75,10.45,6.23,.26,3,.26,K))
        return p
    for y,r,h,m in [(0,4.7,1,I),(1,3.87,1.41,K),(2.41,4.03,.53,G),(10.8,4,.56,K),
                    (11.36,3.59,1.34,N),(12.7,2.61,.6,G),(13.3,1.31,.7,K)]:p+=disk(8,y,8,r,h,m)
    for i in (-1,1):
        for j in (-1,1):p.append(b(8+i*2.64,2.94,8+j*2.64,.49,7.86,.49,K))
    p+=[b(8,2.94,8,5.17,7.86,5.17,t,glow=13),b(8,14,8,.6,1.8,.6,G)]
    for y in (3.68,5.35,7.02,8.69,10.36):p+=disk(8,y,8,2.94,.2,S)
    return p

def pelican(gull=False):
    p=disk(8,0,8,3,.67,W)
    for x in (6.85,9.15):p+=[b(x,.67,8,.64,3.31,.67,Y),b(x,.67,7.4,1.15,.43,1.87,Y)]
    p+=[b(8,3.8,8.5,5.24,4.41,6.2,S),b(8,5.35,12.57,3.23,1.16,2.1,N)]
    for i in (-1,1):
        p+=[b(8+i*2.95,5.04,8.92,1.02,2.89,6.14,I if gull else W),
            b(8+i*2.94,5.5,12.5,.95,1.72,2.19,K)]
    h=8.14 if gull else 10.22
    if not gull:p+=[b(8,8.18,6.52,3.24,2.1,3.2,S)]
    p+=[b(8,h,6.28,4.22,3.87,3.93,P),b(8,h+.92,3.39 if gull else 2.33,2.34,.96,1.96 if gull else 4.15,Y)]
    if not gull:p+=[b(8,h-.49,2.7,2.45,1.41,3.43,F),b(8,h-1.2,3.2,2.29,.71,2.4,Y)]
    for i in (-1,1):p.append(b(8+i*1.29,h+1.94,4.29,.65,.76,.2,K))
    return p

def yacht():
    p=[b(8,0,8,10,.82,4.1,W),b(8,.82,8,6,1,1.88,B),b(8,1.82,8,9,1,3,N),
       b(8,2.82,8,12,1.2,3.85,T),b(8,4.02,8,14,.46,4.1,S),b(8,4.48,8,.4,11.47,.5,H)]
    for i in range(8):
        width=5.94-i*.71
        p.append(b(8.36+width/2,5.16+i*1.16,8.34,width,1.16,.34,S if i not in (1,2) else F))
    for i in range(6):
        width=5.19-i*.84
        p.append(b(7.63-width/2,5.18+i*1.18,7.69,width,1.18,.36,P))
    return p+[b(9.76,14.87,8,3.2,.99,.16,F)]

def crab(x,y,z):
    p=[b(x,y+.42,z,4.2,1.58,2.87,F)]
    for i in (-1,1):
        p+=[b(x+i*1.19,y+1.82,z-.99,.54,.62,.56,K),
            b(x+i*2.6,y+.88,z-1.58,1.22,.71,2.14,R),
            b(x+i*2.8,y+1.5,z-2.2,1.68,1.31,1.18,F),
            b(x+i*3.36,y+2.81,z-2.2,.51,.61,.92,F)]
        for j in range(3):p.append(beam(x+i*2.34,y+.61,z-.7+j*.96,1.91,.46,.46,R,"z",-i*22.5))
    return p

def trap():
    p=[b(8,0,8,14,1,10,W)]+crab(8,1,8)
    for x in (1.45,14.55):
        for z in (3.43,12.57):p.append(b(x,1,z,.83,6.2,.81,O))
    for y in (1.1,4.1,6.98):
        p+=[b(8,y,3,14.2,.48,.54,B),b(8,y,13,14.2,.48,.54,B)]
        for x in (1,15):p.append(b(x,y,8,.51,.49,10,W))
    for x in range(2,15,2):
        for z in (3,13):p.append(b(x,1,z,.28,6.43,.33,I))
        p.append(b(x,7.4,8,.53,.37,10,O))
    return p+[b(8,7.69,8,2.5,.71,1.62,F)]

def post():
    p=[]
    for y,r,h,m in [(0,4.15,1.5,K),(1.5,3.8,12.8,W),(14.3,4,1.7,H)]:p+=disk(8,y,8,r,h,m)
    for y in (4,5.1,6.2,11.6,12.7):p+=disk(8,y,8,4,.96,L)
    return p

def rope():
    p=[]
    for j in range(3):
        for i in range(16):
            a=i*math.pi/8
            p.append(beam(8+4.75*math.sin(a),.67+j*1.26,8+4.75*math.cos(a),2.19,1.26,1.31,
                          H if (i+j)%3 else L,"y",i*22.5))
    p+=[beam(3.26,.65,4.35,1.31,1.29,7.01,H,"y",22.5)]
    return p

def floatline():
    p=[b(8,13,12,15.8,1.2,1.2,W)]
    for x,t,h in [(2.55,F,5.3),(8,T,2),(13.45,Y,6.71)]:
        p+=[b(x,h+6,12,.49,7.15-h,.55,H),b(x,h,12,3.22,4,3.2,t),b(x,h+1.39,12,3.27,.95,3.27,S),
            b(x,h+4,12,2.07,1.93,2.07,t)]
    return p

def capstan():
    p=[]
    for y,r,h,m in [(0,5,1.23,K),(1.23,4,1.2,B),(2.43,3.33,5,H),(7.43,4.53,.79,G),
                    (8.22,4,2.45,T),(10.67,3,.74,G),(11.41,2.21,.51,K)]:p+=disk(8,y,8,r,h,m)
    for y in (3,4.24,5.48):p+=disk(8,y,8,3.59,1,L)
    return p+[b(8,8.84,8,15.92,.9,1.02,W),b(8,8.85,8,1.01,.88,15.91,W)]

def bucket():
    p=disk(8,0,8,4,5.41,T)
    for y in (.51,4.85):p+=disk(8,y,8,4.22,.62,G)
    p+=disk(8,5.47,8,3.58,.22,N)
    for i,(x,z) in enumerate(((6.1,7.2),(9.7,8.78))):
        p+=[beam(x,7.6,z,1.7,5.1,1.35,I,"z",22.5 if i else -22.5),
            b(x+(-1 if i else 1),9.64,z,2.45,1.58,.79,N)]
    return p

def lampglass():
    p=[]
    for x,z,r,t in [(5.15,6.46,2.75,T),(10.54,6.67,2.31,A),(8,10.91,2.89,N)]:
        p+=disk(x,0,z,r,r*1.7,t)
        p+=disk(x,r*1.7,z,r*.61,r*.24,t)
        p+=[b(x,0,z,.54,1.7*r,2*r+.08,L),b(x,0,z,2*r+.08,1.71*r,.54,L),
            b(x-.78,r,z-r-.03,.52,.73,.12,S)]
    return p

def cabinet(desk):
    if desk:
        return [b(8,13,8,16,1.16,15.8,O),b(8,10,8,14.8,3,14.6,T),
                b(8,10.35,.63,13.93,2.29,.27,N),b(8,11.2,.38,2.61,.42,.35,G),
                b(8,14.16,8,12,.12,11,panel(L,"up","tide_chart")),
                beam(12.6,14.45,8,.31,.31,8.24,B,"y",22.5)]+[
                b(x,0,z,1.56,10,1.56,W) for x in (1.6,14.4) for z in (1.6,14.4)]
    return [b(8,0,8,15,1.16,14,W),b(8,1.16,8,14,12,13,T),b(8,13.16,8,15.6,1,14.5,H)]+[
        piece for i in range(4) for piece in (b(8,1.48+i*2.91,1.36,13.61,2.68,.39,N),
            b(8,2+i*2.91,1.12,3.68,1.42,.13,G),b(8,2.31+i*2.91,1.03,3,.8,.09,P))]

def glass_case(art):
    p=[b(8,0,8,11.6,.96,5,W),b(8,.96,8,10.4,10.7,3.85,N),b(8,11.66,8,11.24,.92,4.42,H),
       plate(8,1.4,6,9.9,9.9,N,art)]
    return p+studs(8,6.05,5.92,4.45,4.41)

def globe():
    p=disk(8,0,8,4,1,W)+disk(8,1,8,2.8,.57,G)
    p+=[b(8,1.57,8,.82,1.69,.82,B)]+ring(8,9.1,8,6.52,.46,.71,[G])
    for i,(r,t) in enumerate(((2.47,A),(4,T),(4.8,N),(4.8,T),(4,T),(2.47,A))):
        p+=disk(8,4.42+1.55*i,8,r,1.55,t)
    p+=[b(6.81,10.64,3.92,3.09,1.44,.27,H),b(5.9,9.1,3.16,1.81,1.54,.23,H),
        b(6.47,7.55,3.16,1.21,1.55,.23,H),b(9.86,7.55,3.16,2.05,1.55,.23,L),
        b(10.21,6.01,3.97,.81,1.54,.22,L)]
    return p

def sextant():
    p=[b(8,0,8,12,1.13,6,W),b(8,1.13,9,1,5,1,B),
       beam(5.61,8.2,8,.73,12.5,.81,G,"z",-22.5),beam(10.39,8.2,8,.73,12.5,.81,G,"z",22.5),
       beam(8,8.51,7.43,.67,11.72,.64,B,"z",0),
       b(8,13.24,7.14,1.81,1.81,1.31,Y),b(8,2.49,7.51,4.03,.65,1,G),
       b(5.02,10.97,7.3,4.59,1.11,1.31,N),b(2.57,10.71,7.3,.65,1.63,1.7,G)]
    for i in (-1,1):
        p+=[beam(11.61 if i>0 else 4.39,3.37,7.51,4.15,.71,1,G,"z",i*22.5),
            b(8+i*1.5,2.56,6.98,.32,.62,.12,S)]
    return p

def chair():
    return [b(8,6.75,8,11.4,1.25,11.4,O),b(8,8,8,11.05,1.35,11.05,T),
            b(8,9.35,8,10.93,.21,1,L)]+[b(x,0,z,1.34,6.75,1.34,W) for x in (3.35,12.65) for z in (3.35,12.65)]

def cleat():
    return [b(8,0,8,9,.84,4.1,I),b(8,3,8,12,1.21,1.61,K)]+[
        piece for i in (-1,1) for piece in (b(8+2*i,.84,8,1.71,2.16,1.61,K),
            beam(8+i*6.4,3.93,8,1.96,1.18,1.59,I,"z",i*22.5))]

def boots():
    p=[]
    for x,z in ((5.1,7.75),(10.9,9)):
        p+=[b(x,0,z,4.21,.74,7.92,K),b(x,.74,z,4.03,1.71,7.71,Y),
            b(x,2.45,z+1.62,3.91,6.71,4.47,Y),b(x,9.16,z+1.62,4.09,.71,4.71,N),
            b(x,9.87,z+1.62,3.22,.04,3.79,K),b(x,8.32,z+1.62,3.96,.4,4.55,S)]
    return p

def shells():
    p=disk(8,0,8,6.36,.8,W)
    for x,z,t in ((5.1,8.4,S),(9.87,9.95,F),(9,5.77,H)):
        p+=[b(x,.8,z,1.32,1.12,4,t),beam(x-1.01,1.26,z,.99,.92,3.48,t,"y",22.5),
            beam(x+1.01,1.26,z,.99,.92,3.48,t,"y",-22.5),b(x,1.92,z,.4,.11,3.15,P)]
    return p

def whale():
    p=[b(7.5,0,8,10,.79,4,W),b(7.5,.79,8,.75,1.7,.75,G),
       b(6,2.49,8,8.61,1.02,4.3,P),b(6,3.51,8,8.72,3.68,4.4,N),
       b(10.99,3.53,8,1.32,2.31,2.9,N),beam(12.5,5.21,8,3.44,1.37,1.52,N,"z",45),
       b(6,7.19,8,.55,1.49,.55,A)]
    for i in (-1,1):
        p+=[b(3.19,4.33,8+i*2.23,.62,.66,.18,K),beam(7,3.93,8+i*2.55,2.68,.91,.81,T,"z",-22.5),
            beam(13.91,6.95,8+i*1.35,1.73,.77,3.06,T,"x",-i*22.5),
            beam(6+i*.64,8.88,8,1.69,.46,.47,A,"z",i*45)]
    return p

def lantern_post():
    return [b(8,0,8,4.7,1.35,4.7,K),b(8,1.35,8,3.08,13.17,3.08,N),b(8,14.52,8,4.1,1.48,4.1,G),
            b(8,4,8,3.23,1.7,3.23,S),b(8,7.4,8,3.23,1.7,3.23,S)]

def lifering():
    p=ring(8,8,13,6.93,2.28,2.42,[S,S,F,F])
    p+=ring(8,8,13,7.79,.42,.58,[H])
    for i in (-1,1):
        for j in (-1,1):p.append(beam(8+i*4.33,8+j*4.33,13,3.11,.52,2.59,L,"z",i*j*45))
    return p

def bookpile():
    p=[]
    for i,(t,angle) in enumerate(((N,0),(F,-22.5),(T,0))):
        for y,h,w,d,mat in ((0,.22,9.71,6.99,t),(.22,1.02,9.3,6.66,S),(1.24,.22,9.71,6.99,t)):
            p.append(beam(8,1.46*i+y+h/2,8,w,h,d,mat,"y",angle))
    return p+[b(8,4.38,8,4,.06,2.62,G),b(8,4.44,8,3.4,.04,2,P)]

def telescope():
    p=[]
    for x,a in ((5.96,-22.5),(10.04,22.5)):p.append(beam(x,5,8,.74,10.53,.74,W,"z",a))
    p+=[beam(8,5,10,.74,10.53,.74,W,"x",-22.5),b(8,9.69,8,2.08,1.27,2.08,B),
        beam(8,11.75,8,8.79,1.66,1.67,N,"z",22.5),
        beam(12.59,13.65,8,1.49,2.28,2.28,G,"z",22.5),
        beam(3.24,9.78,8,1.65,1.03,1.03,G,"z",22.5),
        beam(13.39,13.97,8,.2,1.84,1.84,A,"z",22.5)]
    return p

def buoy():
    p=[]
    for y,r,h,t in [(0,3.41,1.2,K),(1.2,4.81,2.21,F),(3.41,4.65,1.37,S),
                    (4.78,4,1.26,F),(6.04,2.73,1.12,F),(7.16,1.16,4.83,K),(11.99,1.62,.54,G),
                    (12.53,1.14,2.36,Y),(14.89,1.51,.63,K)]:p+=disk(8,y,8,r,h,t)
    return p

def flag(k):
    # Double-sided woven square with a hem and a knotted toggle. Hang facing the room.
    art="tide_flag_"+k+"!"
    return [b(8,14.6,12,16,.87,1.06,H),b(8,1,12,13.5,13.5,.51,{"*":N,"north":art,"south":art}),
            b(2,14.5,12,.76,.41,.81,L),b(14,14.5,12,.76,.41,.81,L)]

def pier(k):
    t="tide_boards_"+k
    return [box(0,0,0,16,16,16,t,cull=True)]

def names():
    return {"tidal_"+k for k,*_ in LIST}

LIST=[
    ("generator","Tidal Generator","@machine_casing @copper_cable prismarine_shard prismarine_shard redstone gold_ingot copper_ingot","station",lambda:engine(False)),
    ("gauge","Harbor Tide Gauge","clock comparator prismarine_shard copper_ingot spruce_planks","dial",lambda:gauge(0,False)),
    ("bell","High Water Bell","bell redstone_torch prismarine_shard copper_ingot","bell",lambda:bell(False)),
    ("port","Port Light","red_stained_glass lantern copper_ingot black_dye","beacon",lambda:beacon(F)),
    ("starboard","Starboard Light","lime_stained_glass lantern copper_ingot black_dye","beacon",lambda:beacon("jade")),
    ("leading","Harbor Leading Light","yellow_stained_glass lantern copper_ingot black_dye","beacon",lambda:beacon(Y)),
    ("lighthouse","Lightkeeper's Model Lighthouse","lantern red_concrete white_concrete prismarine_shard","beacon",lambda:beacon(Y,True)),
    ("buoy","Lit Channel Buoy","red_wool iron_nugget lantern string","beacon",buoy),
    ("post","Striped Pier Lamp Post","spruce_fence copper_ingot white_dye blue_dye","wood",lantern_post),
    ("bollard","Rope-bound Wharf Piling","stripped_spruce_log lead iron_nugget","wood",post),
    ("cleat","Iron Mooring Cleat","iron_ingot iron_nugget lead","iron",cleat),
    ("coil","Coil of Dock Rope","string string string brown_dye stick","wood",rope),
    ("capstan","Harbor Capstan","barrel copper_ingot oak_fence lead","wood",capstan),
    ("ring","Life Ring","orange_wool white_wool lead copper_nugget","wood",lifering),
    ("floats","Hanging Lobster Floats","string orange_dye cyan_dye yellow_dye stick","flag",floatline),
    ("glass","Glass Fishing Floats","cyan_stained_glass light_blue_stained_glass blue_stained_glass string","wood",lampglass),
    ("pot","Crab Pot","cod orange_dye iron_bars spruce_slab","wood",trap),
    ("catch","Pail of Herring","salmon cod bucket cyan_dye","iron",bucket),
    ("boots","Yellow Deck Boots","leather yellow_dye black_dye string","wood",boots),
    ("shells","Scallop Shell Tray","nautilus_shell pink_dye orange_dye spruce_slab","wood",shells),
    ("gull","Carved Herring Gull","birch_log feather ink_sac gray_dye","wood",lambda:pelican(True)),
    ("pelican","Carved Pelican","birch_log feather cod orange_dye","wood",pelican),
    ("whale","Blue Whale Statuette","dark_oak_planks prismarine_crystals blue_dye white_dye","wood",whale),
    ("sailboat","Model Regatta Sloop","stick paper red_dye spruce_slab string","wood",yacht),
    ("wheel","Ship's Wheel on Stand","oak_planks stick copper_ingot gold_nugget spruce_slab","wood",wheel),
    ("chart","Harbormaster's Chart Table","map feather compass spruce_planks cyan_dye","wood",lambda:cabinet(True)),
    ("drawers","Harbormaster's Chart Drawers","spruce_planks paper copper_ingot cyan_dye blue_dye","wood",lambda:cabinet(False)),
    ("stool","Captain's Padded Stool","cyan_wool spruce_fence white_carpet oak_slab","chair",chair),
    ("clock","Cabin Chronometer","clock gold_nugget dark_oak_planks blue_dye","wood",lambda:glass_case("clock")),
    ("compass","Brass Compass Display","compass gold_nugget dark_oak_planks blue_dye","wood",lambda:glass_case("compass")),
    ("globe","Navigator's Globe","map prismarine_shard gold_nugget oak_slab blue_dye","wood",globe),
    ("sextant","Brass Sextant on Stand","spyglass gold_nugget copper_ingot dark_oak_slab","iron",sextant),
    ("scope","Harbor Telescope","spyglass stick stick stick gold_nugget blue_dye","iron",telescope),
    ("logs","Stack of Ship's Logs","book paper green_dye blue_dye red_dye","wood",bookpile),
]+[("boards_"+k,name+" Pier Boards","spruce_planks spruce_planks spruce_planks spruce_planks "+dye+"_dye iron_nugget","boards",lambda k=k:pier(k))
   for k,name,dye in [("blue","Deep Blue","blue"),("green","Sea Green","cyan"),("white","Salt White","white"),("red","Oxide Red","red")]
]+[("flag_"+k,title,"stick string white_wool "+dyes,"flag",lambda k=k:flag(k))
   for (k,(title,_)),dyes in zip(FLAG.items(),["blue_dye red_dye","red_dye","cyan_dye black_dye","yellow_dye blue_dye","red_dye red_dye","cyan_dye"],strict=True)]

def chapter():
    def page(title,key,*text):
        return dict(title=title,icon="jugcraft:tidal_"+key,text=list(text))
    pages=[
        page("Read the tide","gauge",
            "Use a Harbor Tide Gauge, High Water Bell or Tidal Generator with an empty hand to open the eight-day almanac. Hover the chart to read a time. Each day runs from dawn to dawn. +1 means after the next dawn.",
            "Blue tracks water height. Gold tracks potential power. Water runs fastest between high and low. Full and new moons bring the strongest currents. The tide is simulated. Shorelines and builds stay put."),
        page("Build an intake","generator",
            "In the Overworld, make a three by three pool of still water. Give the center a second source underneath. Place the generator just above the middle. A roof is fine. Leave all ten intake spaces free of solid blocks.",
            "Take JE from any face. Copper cable works. The front rotor spins while the station runs. An inland pond makes 5 to 48 JE per tick. Ocean and beach biomes produce half again as much, up to 72.",
            "The buffer holds 24,000 JE. Read its fill with a comparator. A redstone signal pauses generation within a second. Stored energy can still leave. Reopen the forecast for a fresh site report."),
        page("Wire a harbor","bell",
            "A comparator behind a blue gauge reads tide height from zero to fifteen. Crouch and use the gauge empty-handed for gold current mode. This estimates output against the best possible moon, so it works inland and at sea.",
            "The bell lights, rings once and powers nearby redstone when high water begins. Power lasts throughout high water. Try a pier light or an arrival sign. Instruments work anywhere in the Overworld."),
        page("Dress the pier","lighthouse",
            "Stack striped posts under the port, starboard and leading lights. Set out channel buoys and rope pilings. Hang signal flags above painted pier boards. Furnish the chart room with a usable stool and a navigator's collection.",
            "The instruments on the chart furniture, coils, catch and ship fittings are display pieces. The tide gauge, bell and generator provide working readings."),
    ]
    pages[-1]["steps"]=[{"item":"jugcraft:tidal_"+k,"label":label} for k,label,*_ in LIST[3:]]
    return dict(title="Harbor Tideworks",icon="jugcraft:tidal_generator",pages=pages)

def generate(write,assets,data):
    art=assets/"textures/block/home"
    art.mkdir(parents=True,exist_ok=True)
    for name,img in textures().items():img.save(art/(name+".png"))
    write(art/"tide_turning.png.mcmeta",{"animation":{"frametime":3}})
    lang_path=assets/"lang/en_us.json"
    lang=json.loads(lang_path.read_bytes())
    defs=[]
    tags={}
    gate=[{"condition":"jugcraft:feature_enabled","feature":"machines"}]
    for key,title,recipe,kind,build in LIST:
        name="tidal_"+key
        filename=name+".json"
        item="jugcraft:"+name
        parts=build()
        lang["block.jugcraft."+name]=title
        defs.append(dict(id=name,kind=kind,box=bounds(parts)))
        tool="pickaxe" if kind in ("station","dial","bell","iron","beacon") else "axe"
        if kind!="flag":tags.setdefault(tool,[]).append(item)
        def save(suffix,elements):
            loc="block/home/"+name+suffix
            obj=model(elements,W)
            if kind=="boards":obj["textures"]["particle"]="jugcraft:block/home/tide_"+key
            write(assets/("models/"+loc+".json"),obj)
            return "jugcraft:"+loc
        base=save("",parts)
        states={}
        def facing(suffix,loc):
            for i,d in enumerate(("north","east","south","west")):
                states["facing="+d+suffix]={"model":loc,"y":90*i}
        if kind=="boards":states[""]={"model":base}
        elif kind=="dial":
            for current in (False,True):
                for n in range(16):
                    loc=base if n==0 and not current else save(("_gold_" if current else "_blue_")+str(n),gauge(n,current))
                    facing(",reading="+str(n)+",current="+str(current).lower(),loc)
        elif kind in ("station","bell"):
            facing(",lit=false",base)
            facing(",lit=true",save("_lit",(engine if kind=="station" else bell)(True)))
        else:facing("",base)
        write(assets/"blockstates"/filename,{"variants":states})
        write(assets/"items"/filename,{"model":{"type":"minecraft:model","model":base}})
        write(data/"loot_table/blocks"/filename,{"type":"minecraft:block","pools":[{"rolls":1,
            "condition":{"type":"minecraft:survives_explosion"},"entries":[{"type":"minecraft:item","name":item}]}]})
        ingredients=["jugcraft:"+s[1:] if s.startswith("@") else "minecraft:"+s for s in recipe.split()]
        write(data/"recipe"/filename,{"type":"minecraft:crafting_shapeless","category":"misc",
            "fabric:load_conditions":gate,"ingredients":ingredients,"result":{"id":item,"count":4 if kind=="boards" else 1}})
        write(data/"advancement/recipes/misc"/filename,{"parent":"minecraft:recipes/root","fabric:load_conditions":gate,
            "criteria":{"material":{"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":ingredients[0]}]}}},
            "rewards":{"recipes":[item]}})
    assert len(defs)==len(names())
    for tool,items in tags.items():
        path=data.parent/("minecraft/tags/block/mineable/"+tool+".json")
        tag=json.loads(path.read_bytes())
        tag["values"]=[v for v in tag["values"] if v not in items]+items
        write(path,tag)
    write(data/"tideworks.json",defs)
    write(lang_path,lang)
