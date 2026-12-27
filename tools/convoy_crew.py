"""Freight pier portraits. Original pixel art and articulated parts by OpenAI Codex (GPT-6)."""
from PIL import ImageDraw
from lunar_residents import Atlas, P, stamp, citizen_skin
from wayfarer import A

P.update({k:["#"+v for v in colors.split()] for k,colors in {
    "ash":"292941 494763 66677e 878c9d afb6c0 d4dad2 e5eee6",
    "pearl":"161833 232d55 364775 5077a3 70adce 93e1e6 daffef",
    "iris":"050613 0b1020 14182e 283a56 4875a5 75bcd8 d3f6ff",
    "lacquer":"211421 321831 55283a 833042 b83d3b f2744a fdb76b",
    "croc":"111726 17252a 213e40 386055 65804e a9af5a e0d581",
    "throat":"262227 472e2a 6d5234 998045 c09f5d dfcb84 fde2a5",
    "coalsteel":"191021 271934 443144 604451 846057 b98966 deac73",
    "copper":"32192a 612235 8c3731 af5034 d97740 f5a452 ffe3a3",
    "blade":"2f1b28 693033 9b4e43 d18451 eca65d ffe484 fff3c4"
}.items()})
I=P["iris"]
A1=P["ash"]
B=P["pearl"]
R=P["croc"]
G=P["blade"]
C=P["copper"]
D=P["coalsteel"]


def grey():
    # Narrow shoulders and long hands. The curved eye rims, nasal folds and
    # brow highlight live on the skin, with a small flush lid for each blink.
    def portrait(d,f,w,h):
        if f=="front":
            for y in range(h):
                for x in range(w):
                    q=min(x,w-1-x)
                    v=5-((y+1)//6)-(q<2)-(q<1)+(q>5 and 2<=y<=4)
                    d.point((x,y),A1[v])
            for x in [1,11]:
                stamp(d,".2222. 211112 100001 100001 100001 100001 100001 210012 .2112.",A1,x,6)
                stamp(d,".2332. 346431 255320 133210 012110 001100 .0110.",I,x,7)
            stamp(d,".44. 4554 3113 .33. .... .11.",A1,7,11)
            d.line((7,16,10,16),I[1])
            d.line((8,17,9,17),A1[5])
            d.line((6,5,8,6,11,5),A1[4])
        if f in ("left","right"):
            for y in range(13,18):
                d.line((0,y,w-1,y),A1[4-(y-11)//2])
            i=3 if f=="left" else 10
            stamp(d,".43 321 211 432 .54",A1,i,8)
    def shroud(d,f,w,h):
        if f in ("top","bottom"):return
        for x in range(w):
            d.line((x,0,x,h-1),B[1+(x%4 in (1,2))])
        for y in (0,2,h-2):d.line((0,y,w-1,y),B[3 if y else 5])
        if f=="front":
            for x in range(5):d.point((x+2,3+min(x,4-x)),B[5])
            stamp(d,"..5.. .565. 65156 .565. ..5..",B,2,5)
    a=Atlas(128)
    a.bone("cloak",pos=(0,24,0)).part((-4.5,-2,-3),(9,13,6),"pearl",shroud)
    a.part((-2,-4,-2),(4,2,4),"ash",level=3)
    a.bone("skull","cloak",(0,-4,0))
    a.part((-9,-16,-8),(18,18,16),"ash",portrait,4)
    for i,s in enumerate((-1,1)):
        a.bone("lid"+str(i),"skull",(s*5,-6,0))
        a.part((-3,-4,-8.12),(6,9,1),"ash",lambda d,f,w,h:d.line((0,5,5,5),A1[1]),4)
        a.bone("shin"+str(i),"cloak",(s*2,11,0))
        a.part((-1.5,0,-1.5),(3,12,3),"iris",level=2)
        a.part((-1.5,10,-3),(3,3,5),"pearl",level=2)
        a.bone("reach"+str(i),"cloak",(s*5.6,0,0))
        a.part((-1.5,-1,-1.5),(3,9,3),"pearl",level=2)
        a.bone("wrist"+str(i),"reach"+str(i),(0,8,0))
        a.part((-1.5,0,-1.5),(3,6,3),"ash",level=3)
        a.part((-1.5,4,-1.5),(3,1,3),"pearl",level=5)
        a.part((-2,6,-1),(4,3,2),"ash",level=4)
        for n in range(3):a.part((-2+1.5*n,9,-1),(1,3+(n==1),1),"ash",level=4)
    a.finish("grey_observer")


def scales(d,f,w,h):
    for y in range(h):
        for x in range(w):
            j=(x+(y//4%2)*2)%5
            b=(4,5,4,4,3)[j]-(y%4==2)-(x==0 or x==w-1)
            if y%4==(0,1,2,1,0)[j]:b-=2
            d.point((x,y),R[max(0,b)])


def plates(d,f,w,h):
    if f in ("top","bottom"):return
    for j in range(0,h,6):
        d.line((0,j,w-1,j),C[5])
        d.line((0,j+1,w-1,j+1),C[4])
        d.line((0,j+5,w-1,j+5),C[0])
        for x in range(2,w,5):stamp(d,".4. 526 .1.",C,x-1,j+1)
    d.line((0,h-1,w-1,h-1),C[1])


def head(d,f,w,h):
    scales(d,f,w,h)
    if f=="front":
        for x in (1,12):
            stamp(d,"111111 166551 252521 351541 233332",G,x,6)
            d.line((x+3,7,x+3,9),I[0])
            d.point((x+1,7),I[6])
        stamp(d,".22. 2552 2442 2552 1331",R,8,6)
    elif f in ("left","right"):
        x=0 if f=="left" else w-5
        stamp(d,"12111 54431 53311 32311",G,x,6)
        for y in (9,11):d.line((4,y,11,y-3),R[1])


def breast(d,f,w,h):
    plates(d,f,w,h)
    if f not in ("front","back"):return
    mid=w//2
    for x in range(w):
        h1=min(x,w-1-x)//2
        d.line((x,h1,x,h1+3),D[1])
        d.line((x,h1,x,h1+1),G[4])
    stamp(d,"...6... ..546.. .53236. 5411146 .43134. ..434.. ...3...",G,mid-3,4)
    d.rectangle((0,h-5,w-1,h-2),D[1])
    d.rectangle((mid-3,h-5,mid+2,h-2),D[2],G[5])
    for x in [1,w-3]:d.rectangle((x,h-5,x+1,h-2),C[3])


def snout(d,f,w,h):
    if f=="top":scales(d,f,w,h)
    elif f=="front":
        for x in (1,w-4):stamp(d,".22 100 .34",R,x,0)
        d.line((0,h-2,w-1,h-2),I[0])
        for x in (1,3,8,10):d.point((x,h-1),G[6])
    elif f!="bottom":
        d.line((0,h-2,w-1,h-2),I[0])
        for x in (1,3,5):d.point((x,h-1),G[6])


def jailer():
    a=Atlas(256)
    a.bone("body",pos=(0,21,0)).part((-10,-24,-7),(20,23,14),"copper",breast)
    a.part((-8,-1,-6),(16,6,12),"lacquer",level=2)
    a.part((-7,-27,-5),(14,3,10),"throat",level=2)
    a.bone("head","body",(0,-25,-1))
    a.part((-9.5,-14,-8),(19,16,16),"croc",head)
    a.part((-6,-5,-15),(12,6,8),"croc",snout)
    a.part((-6,1,-14),(12,2,7),"throat",level=4)
    for i,s in enumerate((-1,1)):
        a.bone("ridge"+str(i),"head",(s*6,-9,-8),rot=(0,0,-s*13))
        a.part((-4,-1,-2),(8,2,5),"croc",level=4)
        a.bone("horn"+str(i),"head",(s*8,-11,3),rot=(-25,0,s*24))
        a.part((-2,-5,-2),(4,6,4),"copper",plates)
        a.part((-1.5,-9,-1),(3,4,3),"blade",level=3)
        a.bone("leg"+str(i),pos=(s*5,23,0))
        a.part((-4,0,-4),(8,10,9),"croc",scales)
        a.part((-4,9,-4),(8,13,9),"coalsteel",plates,2)
        a.part((-4,21,-7),(8,4,12),"coalsteel",level=2)
        for x in (-3,0,3):a.part((x-1,23,-9),(2,2,3),"blade",level=4)
        a.bone("arm"+str(i),"body",(s*15,-20,0))
        a.part((-4,-3,-4),(8,14,9),"croc",scales)
        a.part((-6,-5,-7),(12,8,14),"copper",plates)
        a.bone("hand"+str(i),"arm"+str(i),(0,10,0))
        a.part((-4,0,-4),(8,9,9),"coalsteel",plates)
        a.part((-4,9,-4),(8,6,8),"croc",scales)
    a.bone("hammer","hand0",(0,12,0))
    a.part((-1.5,-1.5,-24),(3,3,32),"coalsteel",level=3)
    a.part((-5,-5,-27),(10,10,11),"copper",plates)
    for z in (-27,-19):
        a.part((-6,-6,z),(12,12,2),"blade",level=3)
    a.bone("tail","body",(0,2,5),rot=(-32,0,0))
    a.part((-4,-4,0),(8,8,16),"croc",scales)
    a.bone("end","tail",(0,0,15),rot=(-7,0,0))
    a.part((-3,-3,0),(6,6,13),"croc",scales)
    a.part((-2,-2,13),(4,4,10),"croc",scales)
    a.part((-2,-2,18),(4,4,3),"blade",level=4)
    a.finish("draco_jailer")


def echo(role):
    # Use exactly the same body and pattern as the neighbor on the other shuttle.
    # Repaint the native atlas in cold bands of light for the witnesses' projection.
    actor=citizen_skin(role)
    d=ImageDraw.Draw(actor.im)
    for y in range(actor.n):
        for x in range(actor.n):
            r,g,b,alpha=actor.im.getpixel((x,y))
            if alpha:
                v=min(6,(r*2+g*3+b)//222+(y%6==1))
                d.point((x,y),B[v])
    actor.im.save(A/f"textures/entity/echo_{role}.png")


if __name__=="__main__":
    grey()
    jailer()
    for role in ("dairy","tuner","porter"):echo(role)
