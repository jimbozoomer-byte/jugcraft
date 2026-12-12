"""The two voices in the low archive. Original skins and rigs by OpenAI Codex (GPT-6)."""
import math
from lunar_residents import Atlas,P,bitmap

P.update({
    "reedskin":["#143337","#175045","#287056","#41965d","#72bc69","#afdb7c","#dff8aa"],
    "carmine":["#290f2b","#501430","#80203a","#b42538","#d5423d","#ff7350","#ffc177"],
    "abyss":["#0c1024","#18233e","#163e52","#19626e","#2e9794","#66d5ba","#defff0"],
    "nacre":["#37233c","#69405a","#9b666e","#c79079","#ebbd8c","#ffe1ac","#fff6d6"],
    "orichalc":["#432139","#73342d","#ab5832","#d78834","#f4b344","#ffdc72","#fff3b4"]
})
ink=dict(zip("0123456",P["abyss"]))
ink.update(dict(zip("abcdefgh",P["nacre"]+["#ffffff"])))
ink.update(dict(zip("ABCDEFG",P["orichalc"])))
ink.update(dict(zip("rstuvwx",P["carmine"])))
ink.update(k="#09081a",m="#30885c",l="#81d58a",p="#195543")


def braid(d,f,w,h):
    if f in ("top","bottom"):return
    for y in range(h):
        for x in range(w):
            k="stuutvut"[x%8]
            if y==0:k="DEEE"[x%4]
            elif y==h-1:k="ABBC"[x%4]
            elif y==h-2:k="DCDE"[x%4]
            elif (x+y)%6==0:k="t"
            d.point((x,y),ink[k])


def robe(d,f,w,h):
    if f in ("top","bottom"):return
    # Pleats, a dark river on the center panel and scalloped gold hem.
    for x in range(w):
        for y in range(h):
            mid=abs(2*x-w+1)
            k="stuvutts"[x%8]
            if f in ("front","back"):
                if mid<4:k="2" if y%4<2 else "1"
                elif mid<6:k="D"
                if mid<2 and y%5==2:k="5"
            if y==h-3-abs(x%4-2):k="E"
            if y==h-1:k="B"
            if y==0:k="s"
            d.point((x,y),ink[k])


def archivist():
    a=Atlas(128)
    def mask(d,f,w,h):
        if f=="front":
            bitmap(d,["sttuuvvuutts","DEEFFGGFFEED","pppmmDDmmppp","lmmmDCCDmmml",
                      "pkkkpmmpkkkp","kwhkpmmpkhwk","kukkpmmpkkuk","pkkmmmmmmkkp",
                      "mmmssttssmmm","ppstuuuutspp"],ink)
        elif f in ("left","right"):
            rows=["ttuvutst","EFFEFEDD","mpmpsstu","mmppsttu","kppssttu","kmpssttu","kmpssttu","mpsttuuv","psstuvvu","ssttuuvt"]
            bitmap(d,rows if f=="right" else [r[::-1] for r in rows],ink)
        elif f=="back":robe(d,f,w,h)
    def ledger(d,f,w,h):
        if f in ("front","back"):
            bitmap(d,["CDEEDDC","BgggecB","CgbbbfC","BgbfgfB","CgbbbfC","BgbbgfB","CgfffeC","BEEEEEE"],ink)
    a.bone("body",pos=(0,13,0))
    a.part((-4,-12,-2.5),(8,13,5),"carmine",robe)
    a.part((-4.5,-2,-3),(9,6,6),"carmine",robe)
    a.part((-5,-13,-3.5),(10,4,7),"carmine",braid)
    a.part((-3,-9,2.55),(6,16,1),"carmine",robe)
    a.part((-1.5,-15,-1.5),(3,3,3),"reedskin")
    a.bone("head","body",(0,-14,0))
    a.part((-6,-10,-4),(12,10,8),"reedskin",mask)
    a.part((-4,-2,-4.2),(8,4,7),"carmine",braid)
    a.part((-6.5,-11,-4.5),(13,2,9),"carmine",braid)
    a.part((-5,-13,-4),(10,2,8),"carmine")
    a.part((-1.5,-12,-5.1),(3,4,1),"orichalc",level=4)
    for i,side in enumerate((-1,1)):
        a.bone("fin"+str(i),"head",(side*5,-5,0),(16,0,-side*55))
        a.part((-1.5,0,-.5),(3,7,1),"reedskin",level=4)
        a.part((-1.5,4,-.6),(3,1,1),"orichalc",level=5)
        a.bone("arm"+str(i),"body",(side*5.6,-11,0),(-28 if i else -64,0,-side*7))
        a.part((-1.5,0,-1.5),(3,11,3),"carmine",braid)
        a.part((-1.5,11,-1.5),(3,3,3),"reedskin")
        a.bone("leg"+str(i),pos=(side*2,14,0))
        a.part((-1.5,0,-1.5),(3,9,3),"abyss")
        a.part((-1.5,8,-2.5),(3,2,4),"orichalc",level=2)
    a.bone("book","arm0",(0,12,0),(65,0,4))
    a.part((-3.5,-7,-1),(7,8,2),"nacre",ledger)
    a.bone("reed","arm1",(0,12,0),(33,0,0))
    a.part((-.5,-11,-2),(1,15,1),"orichalc")
    a.part((-1.5,-12,-3),(3,3,3),"abyss",level=5)
    a.finish("red_archivist")


def enamel(d,f,w,h):
    if f in ("top","bottom"):return
    for x in range(w):
        for y in range(h):
            lit=(x*7+y*3)%17<3
            k="12322332"[(x//2+y//3)%8]
            if y==0:k="EFGFFEDDE"[x%9]
            elif y==h-1:k="ABBCBBAA"[x%8]
            elif y==1:k="CCDEDCBC"[x%8]
            elif y==h-2:k="DCEDCBCD"[x%8]
            elif y==h//2+abs(x%8-4)-2:k="5" if lit else "4"
            elif y==h//2-2 and x%8==0:k="G"
            if x==0 or x==w-1:k="b" if y%4 else "d"
            d.point((x,y),ink[k])


def lid(d,f,w,h):
    if f!="front":return enamel(d,f,w,h)
    # The outer edge of each shutter echoes the incised wave band.
    for x in range(w):
        for y in range(h):
            v=(x+y//3)%7
            k="2233332"[v]
            if y<2:k="CDEEFDE"[v]
            if y>9:k="ABCCBCD"[v]
            if y in (3,8):k="1"
            if y==4+abs(x%6-3):k="6" if x%3==0 else "5"
            if x in (0,w-1):k="D" if y%4 else "F"
            d.point((x,y),ink[k])


def rim(d,f,w,h):
    if f in ("top","bottom"):return
    for y in range(h):
        for x in range(w):
            k="cdedef"[(x//2+y//3)%6]
            if y==0:k="ffgfg"[x%5]
            if y==h-1:k="cbbcb"[x%5]
            if x in (0,w-1):k="c"
            if x==w//2 and h>5:k="D" if y%3 else "F"
            d.point((x,y),ink[k])


def pearl(d,f,w,h):
    if f in ("top","bottom"):return
    # Shell ribs sweep out from the umbilicus. The dark spiral and the
    # warm inner lip share one painted surface on each side of the hood.
    for y in range(h):
        for x in range(w):
            u=((x+.5)/w-.5)*2
            v=((y+.5)/h-.47)*2
            if f=="right":u=-u
            r=math.hypot(u,v)
            theta=math.atan2(v,u)
            band=(r*1.88-theta/math.tau)%1
            ray=math.sin(theta*17+r*5)
            k="a" if band<.09 else "c" if band<.23 else "g" if band>.86 else "f" if ray>.1 else "e" if ray>-.8 else "d"
            if r<.12:k="B"
            if r>1.06:k="C" if r<1.13 else "2"
            if y==h-1:k="B"
            d.point((x,y),ink[k])


def lens(d,f,w,h):
    if f!="front":
        enamel(d,f,w,h)
        return
    for y in range(h):
        for x in range(w):
            u=abs(x-(w-1)/2)
            v=abs(y-(h-1)/2)
            r=math.hypot(u/9,v/6)
            k="1223231"[(x//2+y//2)%7]
            if r<1.18:k="BCDDCDE"[(x+y//3)%7]
            if r<1.02:k="k"
            if r<.87:k="2" if y<7 else "5"
            if r<.78:k="4" if y<8 else "6"
            if r<.68:k="5" if y<8 else "4"
            if r<.57:k="3" if (x+y)%3 else "4"
            if u<2 and v<4 or u<3 and v<2:k="k"
            if x in (w//2-3,w//2-2) and y in (h//2-2,h//2-1):k="h"
            if x==w//2+2 and y==h//2+1:k="h"
            if x in (1,w-2) and y in (1,h-2):k="G"
            d.point((x,y),ink[k])


def strut(d,f,w,h):
    if f in ("top","bottom"):return
    for y in range(h):
        for x in range(w):
            k="cdefedcb"[x%8]
            if x==w-1:k="c"
            if y<2 or y>=h-2:k="BCDDEFFC"[(y+x)%8]
            elif y in (2,h-3):k="b"
            elif abs(2*x-w+1)<2:k="5" if y%5==1 else "3"
            d.point((x,y),ink[k])


def keeper():
    a=Atlas(512)
    # The shell is carried on three splayed pilings. The deep hood and
    # sliding shutters frame a single turquoise eye. Its crown is a set
    # of tuned pipes, echoing the little carillons above the canyon.
    a.bone("body",pos=(0,1,0))
    a.part((-10,-14,-8),(20,15,16),"abyss",lens)
    a.part((-9,1,-7),(18,3,14),"abyss",enamel)
    a.part((-6,4,-5),(12,3,10),"nacre",strut)
    a.part((-8,-17,-7),(16,3,15),"nacre",rim)
    a.part((-5,-19,-5),(10,2,12),"nacre",rim)
    a.part((-8,-13,7.8),(16,12,3),"carmine",robe)
    a.part((-5,0,6),(10,11,1),"carmine",robe)
    # The pale brow overhangs the eyelids. Unequal lengths and painted
    # ridges separate the five hanging sensory barbels under the chin.
    for i,x in enumerate((-6,-3,0,3,6)):
        size=(5,8,10,8,5)[i]
        a.bone("whisker"+str(i),"body",(x,1,-7),(-14,0,(2-i)*7))
        a.part((-1,0,-1),(2,size,2),"abyss",strut)
        a.part((-1,size,-1),(2,2,2),"abyss",level=5)
    for i,side in enumerate((-1,1)):
        a.bone("brow"+str(i),"body",(0,-14,-8),(0,0,side*15))
        a.part((-11 if i==0 else 0,-2,-2),(11,3,4),"nacre",rim)
        a.bone("shell"+str(i),"body",(side*9,-6,0),(0,0,side*13))
        a.part((-2,-9,-7),(4,15,16),"nacre",pearl)
        a.part((-1.5,-11,-5),(3,2,11),"nacre",rim)
        a.part((-1.5,6,-5),(3,2,10),"nacre",rim)
        a.part((-1.5,-6,9),(3,9,2),"nacre",rim)
        a.bone("horn","shell"+str(i),(0,-9,0),(-24,0,side*33))
        a.part((-1.5,-6,-2),(3,7,4),"nacre",strut)
        a.part((-1,-9,-1),(2,3,2),"orichalc",level=4)
        a.bone("lid"+str(i),"body",(side*10,-7,-8.15))
        a.part((-10 if side>0 else 0,-6,-1),(10,12,1),"abyss",lid)
        a.bone("tassel"+str(i),"body",(side*10,1,2),(0,0,-side*25))
        a.part((-2,0,-.5),(4,12,1),"carmine",robe)
        # Short folded swimming limbs flank the face, with copper
        # bracelets and a pair of pale pincers curved toward each other.
        a.bone("claw"+str(i),"body",(side*10,0,-1),(-34,0,-side*38))
        a.part((-1.5,0,-1.5),(3,8,3),"abyss",strut)
        a.bone("wrist","claw"+str(i),(0,7,0),(-88,0,side*24))
        a.part((-2,0,-2),(4,6,4),"abyss",enamel)
        a.part((-2,6,-1.5),(2,4,3),"nacre",rim)
        a.part((1,6,-1.5),(2,3,3),"nacre",rim)
        a.part((-1,10,-1),(1,2,2),"nacre",level=5)
        a.part((1,9,-1),(1,2,2),"nacre",level=5)
    a.bone("crown","body",(0,-19,0))
    for i,x in enumerate((-4,0,4)):
        length=(3,5,3)[i]
        a.part((x-1,-length,-1),(2,length,2),"orichalc",strut)
    for i,(x,z,angle) in enumerate(((-7,-4,-55),(7,-4,55),(0,6,180))):
        a.bone("leg"+str(i),pos=(x,4,z),rot=(-39,-angle,0))
        a.part((-2.5,-1,-2),(5,12,4),"nacre",strut)
        a.bone("knee"+str(i),"leg"+str(i),(0,10,0),(51,0,0))
        a.part((-3,-2,-2.5),(6,5,5),"abyss",enamel)
        a.part((-2,3,-1.5),(4,8,3),"nacre",strut)
        a.bone("pad"+str(i),"knee"+str(i),(0,10,0),(-12,0,0))
        a.part((-3,0,-3),(6,2,6),"abyss",enamel)
        for x in (-2,1):a.part((x,1,-5),(2,2,3),"orichalc",level=4)
    a.finish("keeper_of_tides")


def generate():
    archivist()
    keeper()
