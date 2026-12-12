"""Native Venus moth rigs. Woven shawls, ocelli and feathered antennae are painted face by face."""
from lunar_residents import Atlas, P, bitmap
from venus_art import BARK, REED, LEAF, GOLD, ROSE, GLASS, LIGHT, STONE


def swatches():
    for key,ramp in dict(fur=REED,frond=LEAF,amber=GOLD,rose=ROSE,bottle=GLASS,glow=LIGHT,ink=STONE).items():
        P["orchid_"+key]=["#%02x%02x%02x"%color for color in ramp[:7]]


def velvet(d,face,w,h):
    if face not in ("front","back"):return
    for x in range(w):
        for y in range(h):
            k=3+(x+y//3)%4//3+int(y==0)-int(y>=h-2)
            if y>1 and (x+2*(y//2))%7==0:k-=1
            d.point((x,y),REED[max(0,k)])


def eye(d,face,w,h):
    if face=="front":
        pal=dict(zip("01234567",REED))|{"x":STONE[0],"m":LEAF[1],"s":GLASS[5],"w":LIGHT[7]}
        bitmap(d,["34566543","4x3453x4","xsw44wsx","xmm44mmx","2xx55xx2","33466433","23455432"],pal)
    elif face in ("right","left"):
        edge=w-1 if face=="right" else 0
        d.line((edge,2,edge,4),fill=STONE[0]);d.point((edge,2),fill=GLASS[5])


def apron(d,face,w,h):
    if face not in ("front","back"):return
    d.line((0,0,w-1,0),fill=REED[5])
    for y in range(2,h):
        for x in range(w):
            k=3+int(x%4==1)-int(x%4==0)
            if y>=h-3:k=5 if (x+y)%4 in (0,1) else 1
            d.point((x,y),LEAF[k])
    if face=="front" and h>=8:
        d.rectangle((1,2,3,5),fill=REED[2]);d.line((1,3,3,3),fill=REED[5])


def wing(side,adult):
    def paint(d,face,w,h):
        if face not in ("front","back"):
            d.rectangle((0,0,w-1,h-1),fill=(0,0,0,0));return
        for px in range(w):
            x=px if (side>0)==(face=="back") else w-1-px
            for y in range(h):
                # Narrow shoulders open outward to a scalloped trailing edge.
                top=max(0,(x-1)//3)
                bottom=h-1-(x//3 if adult else x//2)-(1 if x%4==2 else 0)
                if y<top or y>bottom or x==w-1 and y<top+2:
                    d.point((px,y),(0,0,0,0));continue
                tone=3+(y>h*.4)+(y>h*.6)-(x+y//3)%4//3
                if y==top or y>=bottom-1:tone=1
                palette=ROSE if adult else GOLD
                color=palette[tone]
                if y==round(h*.22+x*.54) or y==round(h*.54-x*.27):color=palette[2]
                if y==bottom-2 and x%3:color=LIGHT[5]
                ox,oy=(x-w*.54)/(w*.32),(y-h*.57)/(h*.16)
                dist=ox*ox+oy*oy
                if dist<1.4:color=REED[5]
                if dist<.86:color=LEAF[1]
                if dist<.36:color=GLASS[5] if y<h*.57 else LEAF[3]
                d.point((px,y),color)
    return paint


def apothecary():
    a=Atlas(128)
    a.bone("body",pos=(0,10,0)).part((-3,-2,-2),(6,8,4),"orchid_fur",velvet)
    a.part((-4,-2.5,-2.4),(8,3,5),"orchid_fur",velvet,5)
    a.part((-3.5,4,-2.6),(7,9,5),"orchid_frond",apron)
    a.bone("head",pos=(0,7,-.3)).part((-4,-5,-3),(8,7,6),"orchid_fur",eye)
    for side in (-1,1):
        a.bone("feeler"+str(side),"head",(side*2.1,-4.5,-1),(7,0,side*23))
        a.part((-.5,-5,-.5),(1,5,1),"orchid_ink",level=4)
        for j in range(3):
            a.part(((0 if side>0 else -2),-4+j,-.3),(2,1,1),"orchid_amber",level=4+j//2)
        a.bone("wing"+str(side),pos=(side*2.3,7,2),rot=(6,side*17,-side*9))
        a.part((0 if side>0 else -7,0,0),(7,16,1),"orchid_rose",wing(side,True))
        a.bone("arm"+str(side),pos=(side*3.6,9,-1),rot=(-22,0,-side*13))
        a.part((-1,0,-1),(2,5,2),"orchid_frond",level=4)
        a.part((-.7,4.5,-2),(2,3,2),"orchid_fur",level=3)
        a.bone("hand"+str(side),pos=(side*3.2,13,-1),rot=(-47,0,-side*21))
        a.part((-.6,0,-1),(2,5,2),"orchid_fur",level=2)
        a.bone("leg"+str(side),pos=(side*1.6,18,0))
        a.part((-1,0,-1),(2,5,2),"orchid_ink",level=3)
        a.part((-1.3,4,-2.5),(3,2,4),"orchid_fur",level=2)
    a.bone("vial","hand1",(.4,3,-1.8),(35,0,-8))
    a.part((-1,0,-1),(2,3,2),"orchid_glow",level=5)
    a.part((-.5,-1,-.5),(1,1,1),"orchid_ink",level=4)
    a.finish("orchid_apothecary")


def moth():
    a=Atlas(64)
    a.bone("body",pos=(0,20,0)).part((-1,-1.5,-2),(2,3,5),"orchid_fur",level=4)
    a.part((-1.5,-1,2),(3,2,3),"orchid_glow",level=5)
    a.bone("head",pos=(0,19.5,-2.5)).part((-1.5,-1.5,-1.5),(3,3,3),"orchid_ink",level=1)
    for side in (-1,1):
        a.bone("wing"+str(side),pos=(side*.8,18.7,-1.5),rot=(78,0,-side*10))
        a.part((0 if side>0 else -6,-2,0),(6,7,1),"orchid_amber",wing(side,False))
        a.bone("feeler"+str(side),"head",(side*.8,-1,-.7),(-25,0,side*26))
        a.part((-.5,-2,-.5),(1,2,1),"orchid_fur",level=5)
    a.finish("lantern_moth")


def generate():
    swatches()
    apothecary()
    moth()
