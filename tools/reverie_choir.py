"""Stage puppets for the Underchoir. The wing hinges at the inner lower edge.
One spirit wears each of the six fruiting bodies players can take home.
"""
from math import cos,sin,pi
from PIL import Image,ImageDraw

VOICES={
    "morel":"743131 c65c35 f7a849 ffe3a1",
    "bonnet":"80234d e24670 ff8793 ffd8ad",
    "chanterelle":"b54719 f98422 ffca38 fff6a8",
    "inkcap":"3a245f 644abb b38bf1 f9dafe",
    "oyster":"155072 158b9b 6ae3c4 f0ffbf",
    "puffball":"734477 c891bc ffced7 fffdeb",
}
D="#140f27"
B="#403156"
G="#ffbc61"
W="#fff8db"


def puppet(name):
    k=list(VOICES).index(name)
    a,b,c,l=["#"+s for s in VOICES[name].split()]
    im=Image.new("RGBA",(96,112))
    d=ImageDraw.Draw(im)
    # Tapered velvet coat and embroidered ribs, cut away to show the space behind it.
    d.polygon([(36,46),(59,46),(65,72),(74,89),(62,86),(61,96),(51,88),(47,102),
               (42,88),(31,96),(31,87),(21,90),(32,68)],D,outline=b)
    for s in (-1,1):
        x=48+10*s
        d.polygon([(48,53),(x,51),(48+16*s,84),(x,78),(48,89)],a)
        d.line([(x,54),(48+15*s,81),(x,74),(48,84)],c,2)
        for i in range(3):d.line([(48+s*2,60+i*6),(48+s*7,57+i*6)],G,2)
        for i in range(3):
            xx=48+s*(10+5*i)
            y=94-i*4
            d.line((xx,y-12,xx,y),G)
            d.ellipse((xx-1,y,xx+1,y+2),l)
        d.line([(x,54),(48+22*s,68),(48+11*s,72)],D,6)
        d.line([(x,54),(48+22*s,68),(48+11*s,72)],b,3)
        d.ellipse((x-3,68,x+3,75),l)
    d.polygon([(33,47),(63,47),(60,55),(48,61),(35,55)],l)
    d.ellipse((31,23,64,55),D,outline=G,width=2)
    for x in (41,54):
        d.rectangle((x-2,36,x+2,45),c)
        d.rectangle((x-1,36,x+1,42),W)
        d.point((x,47),G)
    d.polygon([(48,43),(51,47),(48,51),(45,47)],G)
    # Caps, with separate lamellae, spots, pits and beaded margins.
    d.ellipse((18,21,77,35),a,outline=G)
    for x in range(21,78,4):d.line((48,24,x,33-int(((x-48)/13)**2)),c)
    if k==0:
        d.rounded_rectangle((28,2,67,30),14,b,outline=l,width=2)
        for row in range(4):
            for j in range(3 if row%2==0 else 4):
                x=37+j*10-(row%2)*5;y=6+row*6
                if row==0 and j==0:continue
                d.polygon([(x,y-3),(x+4,y),(x,y+4),(x-4,y)],a,outline=c)
    if k==1:
        d.pieslice((18,3,77,57),180,360,b,outline=l,width=2)
        for x,y,r in ((35,16,4),(57,11,3),(47,23,3),(67,22,2),(25,25,2)):
            d.ellipse((x-r,y-r,x+r,y+r),l)
    if k==2:
        d.polygon([(9,12),(29,19),(41,17),(49,21),(69,15),(86,11),(75,28),(55,33),(30,30)],b,outline=l,width=2)
        for x in range(18,80,7):d.line((x,17+int(4*sin(x/6)),48,32),c,2)
    if k==3:
        d.polygon([(19,29),(32,15),(39,4),(53,1),(65,12),(77,29)],l)
        for x in range(24,74,5):
            y=30+(x*7)%19
            d.line([(48+(x-48)//3,10),(x,28),(x,y)],a if x%2 else b,3)
            d.ellipse((x-1,y,x+1,y+2),c)
    if k==4:
        for x,y,r in ((45,15,14),(64,19,16),(25,21,14),(50,27,18)):
            d.ellipse((x-r,y-r,x+r,y+4),b,outline=l,width=2)
            for j in range(-r+4,r,5):d.line((x,y+3,x+j,y-r//2),c)
    if k==5:
        for x,y,r in ((30,22,12),(64,21,13),(47,17,16),(39,24,11),(56,23,9)):
            d.ellipse((x-r,y-r,x+r,y+r),c,outline=a)
            d.arc((x-r+3,y-r+3,x+r-3,y+r-3),195,280,l,3)
            d.point((x,y),a)
    # Small hand bell with an individual rune.
    d.rectangle((46,60,49,68),G)
    d.polygon([(42,66),(53,66),(58,76),(37,76)],G,outline=D)
    d.ellipse((45,76,50,80),l)
    for j in range(k%3+1):d.line((48-k%3+j*2,69,48-k%3+j*2,73),a)
    return im


def wing(name):
    k=list(VOICES).index(name)
    a,b,c,l=["#"+s for s in VOICES[name].split()]
    im=Image.new("RGBA",(64,80))
    d=ImageDraw.Draw(im)
    for i in (2,1,0):
        x=62-i*(7+k%3);y=2+i*30+k%2*7
        d.polygon([(0,52),(14,29+i*10),(x-12,y+3),(x,y),(x-4,y+20-i*3),(23,61+i*6),(4,59)],D,outline=c,width=2)
        d.polygon([(5,53),(x-9,y+8),(x-14,y+20),(19,58+i*5)],a,outline=b)
        cx=x-18;cy=y+14
        d.ellipse((cx-6,cy-6,cx+6,cy+6),c)
        d.ellipse((cx-4,cy-4,cx+4,cy+4),D)
        d.rectangle((cx-1,cy-2,cx+1,cy+2),l)
        for j in range(5):d.point((cx-9+j,cy+8),G)
    return im


def halo():
    im=Image.new("RGBA",(128,128))
    d=ImageDraw.Draw(im)
    for r in (44,53,56):d.ellipse((64-r,64-r,64+r,64+r),outline=G)
    for i in range(24):
        a=i*pi/12
        x,y=64+round(60*cos(a)),64+round(60*sin(a))
        d.polygon([(x,y-3),(x+2,y),(x,y+3),(x-2,y)],W if i%2 else G)
    return im
