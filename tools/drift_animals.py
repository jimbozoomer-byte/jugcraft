"""Stone grazer and haulage captain. Original rigs and hand-painted skins by OpenAI Codex (GPT-6)."""
from lunar_residents import Atlas, P, bitmap
from drift_art import ROCK, IRON, ICE, SHELL, GREEN, GLOW, ROOT
from wayfarer import A


def swatches():
    for name,ramp in (("basin",ROCK),("patina",GREEN),("carapace",ROOT),("molt",SHELL),("rime",ICE)):
        P["drift_"+name]=["#%02x%02x%02x"%rgb for rgb in ramp[:7]]


def plates(pale):
    palette=SHELL if pale else ROCK
    def panel(d,f,w,h):
        # Overlapping scalloped scales. The brightest trailing edge follows
        # the plate as the ribs turn toward the belly.
        for y in range(h):
            for x in range(w):
                offset=x+(3 if y//4%2 else 0)
                edge=(y+(0,0,1,2,1,0)[offset%6])%5
                k=(5 if edge==3 else 1 if edge==4 else 3+int((offset+y//4)%5<2))
                if f=="bottom":k=max(0,k-2)
                if y==0 and f!="bottom":k+=1
                d.point((x,y),palette[k])
    return panel


def grazer(ready):
    a=Atlas(128)
    def brow(d,f,w,h):
        if f=="front":
            bitmap(d,["22344322","35566553","1e3223e1","10544501","23455432"],
                {str(i):ROCK[i] for i in range(7)}|{"e":ICE[7]})
        if f in ("left","right"):d.point((1,2),ICE[6]);d.point((2,2),ROCK[0])
    def pads(d,f,w,h):
        if f in ("front","left","right"):
            d.line((0,h-2,w-1,h-2),fill=ROCK[1]);d.line((0,h-1,w-1,h-1),fill=SHELL[4])
    def flank(d,f,w,h):
        plates(False)(d,f,w,h)
        if f in ("left","right"):
            for x in range(1,w-2,4):
                y=1+(x//4)%3
                d.line((x,y,x+2,y-1),fill=ICE[4]);d.point((x+1,y),fill=ICE[5])
    a.bone("body").part((-6,13,-7),(12,7,15),"drift_basin",flank)
    a.part((-5,11,-5),(10,3,10),"drift_molt",plates(ready))
    a.bone("head",pos=(0,17,-6),rot=(-7,0,0)).part((-4,-3,-6),(8,5,7),"drift_basin",brow)
    a.part((-3,0,-8),(6,2,3),"drift_molt",pads)
    for side in (-1,1):
        a.bone("whisker"+str(side),"head",(side*3,1,-7),(4,side*22,0))
        a.part((-.5,-.5,-3),(1,1,4),"drift_rime",level=5)
    a.bone("tail",pos=(0,16,7),rot=(-12,0,0)).part((-3,-1,0),(6,4,6),"drift_basin",plates(False))
    a.part((-1.5,0,5),(3,2,4),"drift_molt",plates(False))
    for i,(x,z) in enumerate(((-5,-4),(5,-4),(-5,5),(5,5))):
        a.bone("leg"+str(i),pos=(x,19,z)).part((-1.5,0,-1.5),(3,4,3),"drift_basin",pads)
        a.part((-2,3,-3),(4,2,4),"drift_molt",pads)
    if ready:a.finish("stone_grazer")
    else:a.im.save(A/"textures/entity/stone_grazer_shed.png")


def captain():
    a=Atlas(256)
    def shell(d,f,w,h):
        for y in range(h):
            for x in range(w):
                ridge=(y+abs(x-w//2)//3)%5
                k=(2 if ridge==4 else 5 if ridge==3 else 3+int((x//3+y)%4==0))
                if f=="top":k+=1
                if f=="bottom":k-=1
                d.point((x,y),ROOT[k])
        if f in ("front","left","right"):
            d.line((0,h-2,w-1,h-2),fill=ROOT[1])
    def bib(d,f,w,h):
        if f!="front":return
        for x in range(w):
            for y in range(h):
                k=3+int((x//3+y//4)%4==0)
                if x in (1,w-2):k=5 if y%3==0 else 2
                d.point((x,y),GREEN[k])
        d.line((1,1,w-2,1),fill=SHELL[5])
        d.rectangle((3,3,6,5),fill=IRON[1]);d.line((3,3,6,3),fill=ICE[5])
        d.point((w-4,3),fill=GLOW[6])
    def eye(d,f,w,h):
        if f in ("front","left","right"):
            d.rectangle((0,0,w-1,h-1),fill=IRON[1]);d.point((0,0),fill=ICE[6])
            if w>2:d.point((1,1),fill=GLOW[6])
    def pincer(d,f,w,h):
        shell(d,f,w,h)
        if f in ("front","left","right"):
            d.line((0,h-1,w-1,h-1),fill=SHELL[5]);d.point((0,0),fill=ROOT[6])
    a.bone("body").part((-8,9,-5),(16,8,11),"drift_carapace",shell)
    a.part((-6,7,-4),(12,3,8),"drift_carapace",shell)
    a.part((-5,13,-5.5),(10,6,2),"drift_patina",bib)
    a.bone("head",pos=(0,9,-4)).part((-4,-2,-2),(8,4,4),"drift_carapace",shell)
    for i,sgn in enumerate((-1,1)):
        a.bone("eye"+str(i),"head",(sgn*3,-1,0),(10,0,sgn*16))
        a.part((-1,-4,-1),(2,4,2),"drift_carapace",level=4)
        a.part((-1.5,-5,-2),(3,2,3),"drift_rime",eye)
        a.bone("arm"+str(i),pos=(sgn*7,12,-3),rot=(0,sgn*-24,sgn*-17))
        a.part((-1.5,0,-4),(3,3,5),"drift_carapace",shell)
        w=5 if i==0 else 4
        a.part((-w/2,-1,-7),(w,4,4),"drift_carapace",pincer)
        a.part((-w/2,-1,-9),(2,2,3),"drift_molt",pincer)
        a.part((w/2-1,1,-9),(1,2,3),"drift_molt",pincer)
        for j in range(3):
            a.bone("leg"+str(j*2+i),pos=(sgn*6.5,16,j*3-3),rot=(0,sgn*(j-1)*15,sgn*-27))
            a.part((-1,0,-1),(2,5,2),"drift_carapace",pincer)
            a.part((-.5,4,-1),(1,4,2),"drift_molt",level=4)
    a.finish("harbor_salvager")


def generate():
    swatches()
    grazer(True)
    grazer(False)
    captain()

if __name__=="__main__":
    generate()
