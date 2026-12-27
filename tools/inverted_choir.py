"""Inverted Choir. Original pixel art and native model rig by OpenAI Codex (GPT-6).

Run with python tools/inverted_choir.py. The atlas coordinates are local to
each bone, 16 pixels to one block. No borrowed skins or baked screenshots.
"""
from math import atan2, cos, hypot, pi, sin
from pathlib import Path
from PIL import Image, ImageDraw

from lunar_residents import Atlas, P
from lunaryan import A, J, read, save, store, loot, box, model

# Oxidized bronze, moon ivory, gilt enamel, crushed velvet and cool starlight.
N = ["#0e1223", "#171e34", "#212c47", "#32405c", "#445879", "#5d7897", "#94abc1"]
T = ["#09202b", "#103441", "#16535f", "#237278", "#39958e", "#80caba", "#c3f8d9"]
G = ["#412031", "#71383b", "#995032", "#c47736", "#e7a64e", "#f5cd76", "#fff2bb"]
V = ["#1e152e", "#371c41", "#582651", "#803456", "#b5455d", "#da725b", "#ffba6e"]
I = ["#362a45", "#695368", "#928291", "#b2a5a3", "#d8c7a7", "#f9dfb7", "#fff8d8"]
C = ["#122544", "#15475f", "#13738b", "#1ba7ad", "#55d8ce", "#a0fff1", "#f0ffff"]
CLEAR=(0,0,0,0)


def glint(d,x,y,pal):
    d.line((x-1,y,x+1,y),pal[4])
    d.line((x,y-1,x,y+1),pal[4])
    d.point((x,y),pal[6])


def mask(d,face,w,h):
    if face not in ("front","back"):
        d.rectangle((0,0,w-1,h-1),fill=I[2])
        d.line((0,0,w-1,0),G[5])
        return
    # Heart-shaped lower edge and deep tear ducts. Warm sides and a cold
    # reflected rim let the mask read against both the hood and the night.
    for j in range(h):
        for x in range(w):
            u=min(x,w-x-1)
            k=w//2-u
            if (j<2 and u<2-j) or j>=h-6 and u<(j-h+7)*1.5:
                d.point((x,j),CLEAR)
                continue
            ledge=(j==0 or u==0 or j>=h-7 and u<(j-h+8)*1.5)
            tone=4+(u>2)+(3<u<7 and j<10)-(j>=h-4)-(x>17 and j>13)
            if (x//2*7+j//3*3)%17==1:tone-=1
            color=I[tone]
            if u==1 or j==2:color=I[3]
            if ledge:color=G[5 if j<6 else 2]
            if j>=5 and j<11 and u>1 and u<12 and j<=6+(u+2)//2:
                color=I[3 if j==6+u//2 else 4]
            # Slanted black cutouts reveal the bright eyes one pixel behind.
            if 2<=u<=10:
                lid=8+(u-1)//3
                if j==lid-1:color=G[3]
                if lid<=j<lid+4-(u in (2,10)):color=CLEAR
                if j==lid+4 and u in range(4,10):color=I[3]
                if u in (5,6) and lid+4<=j<19-(u%2):color=T[2+u%2]
                if u==8 and 15<=j<=18:color=G[3]
            if k<=2 and 8<=j<=16:color=I[6-k+(j>13)]
            if k==1 and 17<=j<=20:color=G[3]
            if abs(j-5)+k<=4:color=G[3+int(j<6)]
            if abs(j-5)+k<=2:color=T[2]
            d.point((x,j),color)
    glint(d,w//2,5,C)
    for x in (3,w-4):d.point((x,5),G[6])


def veil(d,face,w,h):
    # Long falling pleats in groups, bronze hem, double inverted arches.
    if face in ("top","bottom"):return
    for x in range(w):
        u=min(x,w-x-1)
        t=(u+1)%10
        for y in range(h):
            v=h-1-y
            bias=(y//4+x//2*7)%13
            tone=1+(t in range(1,8))+(t in (2,3,4))+(t==3)-(bias<2)
            color=V[tone]
            if v<=1:color=G[2+v*2]
            elif v in (3,4):color=V[1]
            elif v==6+abs(t-5) or v==8+abs(t-5):color=G[3+(t<5)]
            elif t==5 and v in (11,12,13):color=C[4 if v==12 else 2]
            elif y<2:color=V[0]
            d.point((x,y),color)


def fluting(d,face,w,h):
    if face in ("top","bottom"):return
    for x in range(w):
        u=min(x,w-1-x)
        for y in range(h):
            n=(x+1)%6
            tone=[1,2,4,3,2,1][n]+int(y==h-2)
            color=T[tone]
            if y in (0,1,h-1):color=G[(2,5)[y==1]]
            if u in (0,1):color=G[3+u]
            if y>=h-6 and n in (0,1):color=G[2 if n==0 else 4]
            d.point((x,y),color)


def metal(d,face,w,h):
    for y in range(h):
        for x in range(w):
            u=min(x,w-1-x)
            c=[1,3,5,4,3,3,2,3,4,2][x%10]
            if y==0:c=6
            elif y==h-1:c=1
            elif u==0:c=2
            elif h>8 and y in (3,h-4):c=2
            elif (x//2+7*(y//3))%18==1:c+=1
            d.point((x,y),G[c])


def staff(d,face,w,h):
    for y in range(h):
        d.line((0,y,w-1,y),G[3 if y<2 or y>=h-2 else 1])
        if y%4!=3:d.point((0,y),I[6 if y<6 else 4])


def brocade(d,face,w,h):
    if face in ("top","bottom"):return
    for x in range(w):
        u=min(x,w-x-1)
        edge=min(3,u//4)
        for y in range(h):
            v=h-1-y
            sheen=(u//2+3*(y//4))%5
            color=N[1+(sheen>2)+int(u%7 in (2,3))]
            if v in (edge,edge+2):color=G[4 if y%4 else 5]
            if u<2:color=G[2+u]
            if (y+u)%13==0 and (y-u)%5<2:color=T[4]
            d.point((x,y),color)


def breast(d,face,w,h):
    brocade(d,face,w,h)
    if face!="front":return
    for x in range(w):
        u=min(x,w-1-x)
        for y in range(h):
            distance=y-u
            if distance in (2,3,6,7):
                d.point((x,y),G[4+(distance%2)])
            if distance in (4,5):d.point((x,y),V[4])
    for x in (w//2-2,w//2+1):
        for y in range(17,h-1,5):glint(d,x,y,G)


def pendulum(d,face,w,h):
    if face not in ("front","back"):return
    for x in range(w):
        for y in range(h):
            a=x-(w-1)/2
            b=y-(h-1)/2
            r=hypot(a,b)
            color=G[2+(x<w//2)] if r<w/2 else CLEAR
            if r<w/2-1:color=T[1]
            if abs(a)+abs(b)<w//2-1:color=C[min(6,5-int(r/1.6)+(a<0))]
            d.point((x,y),color)
    glint(d,w//2-1,h//2-1,C)


def plume(d,face,w,h):
    # Cutout feather tip and hammered spine. The broad edge is on the outside.
    d.rectangle((0,0,w,h),CLEAR)
    if face not in ("front","back"):return
    for y in range(h):
        r=min(1,(y+1)/11,(h-y)/5)
        for x in range(w):
            a=x-w//2
            if abs(a)>w//2*r or (abs(a)>3 and (y-abs(a))%7==1):continue
            c=T[3+(a<0)-((y-abs(a))%5<2)]
            if abs(a)<2:c=G[3+(a<0)]
            if y<5:c=G[5-(y//3)]
            d.point((x,y),c)


def skin():
    a=Atlas(512)
    a.bone("mantle",pos=(0,-43,0))
    # Enamel coat and bell silhouette, suspended just above the center stone.
    a.part((-14,-6,-9),(28,28,18),"night",breast)
    a.part((-15,20,-10),(30,6,20),"brass",metal)
    a.part((-17,26,-11),(34,17,22),"aqua",fluting)
    a.part((-20,43,-14),(40,11,28),"aqua",fluting)
    a.part((-22,54,-16),(44,4,32),"brass",metal)
    a.part((-5,58,-5),(10,6,10),"brass",metal)
    a.part((-25,-8,-11),(50,9,22),"night",brocade)
    a.part((-10,-10,-10),(20,5,20),"wine",veil)
    for s in (-1,1):
        a.bone("train"+str(s),"mantle",(15*s,-2,8),rot=(11,0,-9*s))
        a.part((-10,0,0),(20,58,4),"wine",veil)
    a.bone("gem","mantle",(0,22,-11)).part((-6,-6,-2),(12,12,2),"brass",pendulum)
    a.bone("head","mantle",(0,-9,0))
    a.part((-13,-25,-10),(26,25,21),"night",brocade)
    a.part((-12,-20,-12),(24,18,2),"coal",level=0)
    for x in (-8,5):
        a.part((x,-16,-12.25),(3,5,1),"ice",level=6)
    a.bone("mask","head",(0,-24,-12.5),rot=(-2,0,0))
    a.part((-13,0,-2),(26,24,2),"ivory",mask)
    a.bone("crown","head",(0,-25,1))
    a.part((-15,-2,-12),(30,4,24),"brass",metal)
    for i,angle in enumerate((-64,-38,-15,15,38,64)):
        a.bone("pin"+str(i),"crown",((i*4)-10,1,6),rot=(-6,0,angle))
        a.part((-5,-22,0),(10,25,1),"aqua",plume)
    # Strings of tiny counterweights set the two edges of the face in relief.
    for side in (-1,1):
        a.bone("pendant"+str(side),"head",(14*side,-19,-9))
        a.part((-1,0,-1),(2,19,2),"brass",staff)
        a.part((-3,17,-2),(6,5,4),"brass",metal)
        a.part((-2,22,-1),(4,3,2),"aqua",level=5)
    for s,name in [(-1,"baton"),(1,"hand")]:
        a.bone(name,"mantle",(s*21,-4,0),rot=(-8,0,-s*24))
        a.part((-6,0,-6),(12,21,12),"night",brocade)
        a.part((-7,-3,-7),(14,8,14),"brass",metal)
        a.bone(name+"Wrist",name,(0,19,0),rot=(-68,0,0))
        a.part((-7,0,-7),(14,17,14),"wine",veil)
        a.part((-8,15,-8),(16,4,16),"brass",metal)
        a.part((-4,19,-4),(8,8,8),"ivory",level=4)
        for i in range(3):
            a.part((-4+i*3,27,-3),(2,4+(i==1)*2,4),"ivory",level=4)
        a.part((s*-5-1,22,-1),(3,6,4),"ivory",level=3)
        if s==-1:
            a.bone("wand",name+"Wrist",(0,24,-3),rot=(9,0,-16))
            a.part((-1,-1,-4),(2,2,37),"brass",staff)
            a.part((-2,-2,33),(4,4,4),"ice",level=6)
    a.finish("bell_below")


SIDES=("north","east","south","west")
FIXTURES=("choir_heart","choir_rostrum","choir_foundry")
GIFTS=("undertone_stone","inverted_skyline")


def metal_tile(pal,seed):
    im=Image.new("RGBA",(16,16),pal[2])
    d=ImageDraw.Draw(im)
    for y in range(16):
        for x in range(16):
            v=(x*7+y*13+seed*3+(x//3)*(y//2))%23
            k=(2,3,3,4,4,3,2,2)[(x+y//4+seed)%8]
            d.point((x,y),pal[k+(v<2)-(v>20)])
    return im,d


def frame(d,pal,x=0,y=0,u=15,v=15):
    d.line((x,v,x,y,u,y),pal[4])
    d.line((u,y,u,v,x,v),pal[1])
    for i in (x,u):
        for j in (y,v):d.point((i,j),pal[3])
    d.line((x+1,y+1,u-1,y+1),pal[5])


def tile(name,rows,pal):
    # A radial design on top. Put a band of lit windows on all four faces
    # of the casting, readable from the first two landings of the tower.
    im,d=metal_tile(N,2)
    for i,row in enumerate(rows):
        for j,ch in enumerate(row):
            if ch==".":continue
            x,y=j+1,i+1
            if ch=="#":col=pal[6 if i<6 else 4]
            elif ch=="o":col=pal[2]
            elif ch=="*":col=G[5 if j<6 else 4]
            else:col=N[0]
            d.point((x,y),col)
    frame(d,G)
    store(name+"_seal",im)
    im,d=metal_tile(T,4)
    frame(d,N)
    for j in [2,6,10]:
        d.rectangle((j,4,j+3,12),fill=N[0])
        d.rectangle((j+1,5,j+2,10),fill=pal[4])
        d.line((j+1,6,j+1,9),pal[6])
        d.line((j,11,j+3,11),G[3])
    for y in (2,13):d.line((0,y,15,y),G[4])
    store(name+"_wall",im)
    model(name,[box([0,0,0],[16,16,16],name+"_wall",top=name+"_seal",bottom="choir_ashlar",glow=6)],name+"_wall")


def textures():
    tile("choir_heart",[
        ".....****.....","...**.oo.**...","..*.o####o.*..",".*.o##--##o.*.",".*o##----##o*.",
        "*.##-o##o-##.*","*o#--####--#o*","*o#--####--#o*","*.##-o##o-##.*",".*o##----##o*.",
        ".*.o##--##o.*.","..*.o####o.*..","...**.oo.**...",".....****....."],C)
    tile("choir_rostrum",[
        "*.....**.....*",".*...*##*...*.","..*.o####o.*..","...o##**##o...","...o#*--*#o...",
        "..o##----##o..","..o##----##o..","..o##----##o..",".o##------##o.","o############o",
        ".oooooooooooo.",".....*##*.....",".*....**....*.","*............*"],G)
    tile("choir_foundry",[
        "*.o..*..*..o.*",".*#..#..#..#*.","..##.####.##..","...########...","....******....",
        "..o--------o..",".o##o----o##o.","o####oooo####o","..*########*..","...*######*...",
        ".....####.....","....o####o....",".*.########.*.","*............*"],C)
    for n,p in enumerate((G,T,N,C,V)):
        im,d=metal_tile(p,4+n)
        for y in (1,12,14):
            d.line((0,y,15,y),p[1])
            d.line((0,y+1,15,y+1),p[4])
        store(("choir_gilt","choir_copper","choir_slate","choir_glint","choir_wine")[n],im)
    im,d=metal_tile(N,5)
    frame(d,T,2,3,13,12)
    # Ivory soundboard and five graduated pipes. Their dark openings and
    # the warm gold reflections share the perspective of the real organ.
    d.line((3,5,12,5),G[4])
    for x,v in [(4,7),(6,6),(8,5),(10,7),(12,8)]:
        d.line((x,v,x,11),G[2])
        d.line((x-1,v,x-1,10),G[5])
        d.point((x-1,v+1),C[1])
        d.point((x-1,10),C[5])
    d.line((3,11,12,11),T[4])
    store("choir_pipes",im)
    im,d=metal_tile(T,1)
    frame(d,G,3,3,12,12)
    for r in (3,2,1,0):d.polygon(((7-r,7),(7,7-r),(8+r,7),(8,8+r),(7,8+r)),C[6-r])
    store("choir_pearl",im)
    for name,pal,window in [("choir_shutter",I,C),("choir_gable",V,G)]:
        im,d=metal_tile(pal,5)
        for x in range(1,16,4):
            d.line((x,0,x,15),pal[1])
            d.line((x+3,0,x+3,15),pal[4])
            for y in [5,9]:
                d.rectangle((x+1,y,x+2,y+2),N[1])
                d.line((x+1,y,x+1,y+1),window[5])
                d.point((x+2,y),window[3])
        store(name,im)


def displays():
    model("undertone_stone",[
        box([1,0,1],[15,2,15],"choir_slate",top="choir_copper"),
        box([2,2,2],[14,3,14],"choir_gilt"),
        box([3,3,3],[13,12,13],"choir_pipes",glow=4),
        box([2,12,2],[14,13,14],"choir_copper",top="choir_pearl",glow=6)],
        "choir_copper")

    # A tabletop theatre. Two piers support a suspension bar. The three
    # gables hang at different depths and leave a slot of sky below them.
    parts=[box([1,0,1],[15,2,15],"choir_slate",top="choir_copper"),
           box([2,2,2],[14,3,14],"choir_gilt",top="choir_pearl",glow=4)]
    for x in (1,13):
        parts.extend([box([x,2,7],[x+2,13,9],"choir_copper"),
                      box([x-.25,11,6.75],[x+2.25,12,9.25],"choir_gilt")])
    parts.extend([box([1,13,5],[15,14,12],"choir_gilt"),
                  box([2,14,6],[14,15,11],"choir_slate",top="choir_pearl")])
    for x,z,h,wall,roof in [(4,9,7,"choir_shutter","choir_copper"),
                             (8,6,5,"choir_gable","choir_gilt"),
                             (12,9,7,"choir_shutter","choir_wine")]:
        parts.extend([box([x-.5,h+5,z-.5],[x+.5,13,z+.5],"choir_gilt"),
                      box([x-1.5,h+2,z-1.5],[x+1.5,h+5,z+1.5],wall,glow=6),
                      box([x-2,h+1,z-2],[x+2,h+2,z+2],roof),
                      box([x-1,h,z-2],[x+1,h+1,z+2],roof),
                      box([x-.5,h-1,z-.5],[x+.5,h,z+.5],"choir_glint",glow=12)])
    model("inverted_skyline",parts,"choir_gilt")

TEXT=dict(
    gather="The Bell Below  /  Join at the rostrum",
    inner="Inner ring rising  /  Move outside the brass",
    outer="Outer ring crushing  /  Move inside the brass",
    east="East floor rising  /  Cross west",
    west="West floor crushing  /  Cross east",
    open="Mask lowered  /  Strike now",
    joined="You joined the Bell Below. Dodge the glowing floor, strike when the mask lowers and step beyond the rim to leave.",
    wait="Join at the rostrum when the mask lowers.",
    full="Four travelers have already signed up for this battle.",
    survival="Join on foot in Survival with a charged EVA suit.",
    broken="The Inverted Choir cannot answer here.",
    left="You left the battle. Return for the next performance.",
    reset="The bell falls silent. The trial has ended.",
    path="Look behind the Rift Spire east of the north hall. If you see an ivory path, it leads to the Inverted Choir. /flightguide inverted_choir",
    assist="Strike the open mask, or heal or ward a crewmate for two hearts to share the reward.",
    collected="This hall has already given you its gift.",
    pending="Your Inverted Skyline is safe. Make room and return to the rostrum to collect it.",
    space="Make room for the Undertone Stone and touch the foundry again.",
    skyline="You earned an Inverted Skyline. Place it and touch the miniature to hear the history of this street.",
    salvaged="You recovered an Undertone Stone. Touch it to ring, sneak and touch to tune, or send a redstone pulse.",
    history="When the floor gave way, the herders hung their houses beneath the old road. A calf bell still rings from the lowest roof.",
    pitch="Undertone Stone  /  %s of 12",
    offer="Sneak and use the rostrum empty-handed to face the Bell Below. For a quiet visit, climb the west tower to the foundry."
)


def resources():
    textures()
    displays()
    lang=A/"lang/en_us.json"
    strings=read(lang)
    source=read(Path(__file__).parent/"data/wayfarer-language.json")
    strings.update({"bell_below.jugcraft."+k:v for k,v in TEXT.items()})
    strings["entity.jugcraft.bell_below"]=source["entity.jugcraft.bell_below"]
    for name in FIXTURES+GIFTS:
        ref=J+"block/"+name
        key="block.jugcraft."+name
        strings[key]=source[key]
        variants={"":dict(model=ref)}
        if name=="inverted_skyline":
            variants={"facing="+f:dict(model=ref,y=i*90) for i,f in enumerate(SIDES)}
        save(A/"blockstates"/(name+".json"),dict(variants=variants))
        if name in GIFTS:
            save(A/"items"/(name+".json"),dict(model=dict(type="minecraft:model",model=ref)))
            loot(name)
    save(lang,dict(sorted(strings.items())))


if __name__=="__main__":
    skin()
    resources()
