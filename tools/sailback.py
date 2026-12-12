"""Sailbacks of the glass yard. Both coats use the same jointed rig.
Original hides, cutwork sails and pannier weaving by OpenAI Codex (GPT-6).
"""
from lunar_residents import Atlas, P, bitmap
from canal_art import icon
from martian_art import CREAM, BLUE, GOLD, BROWN, CLAY
import lunar_groves as kit

P["dune"]=["#482434","#733034","#a94730","#cf672d","#e78e45","#ffc674","#ffe7ac"]
P["salt"]=["#352f45","#605267","#887b85","#b39d92","#d7c4a4","#f6e1b7","#fff8d7"]
P["fin"]=["#132438","#18415a","#20637a","#248e94","#48bba9","#92e7ba","#f0fbc4"]
P["strap"]=["#241d31","#3e2535","#603338","#854737","#af663e","#d49051","#f6c274"]


def animal(pale):
    a=Atlas(256)
    coat="salt" if pale else "dune"
    ink=dict(zip("0123456",P[coat]))
    ink.update(k="#120f26",b="#2b2545",t="#248e94",i="#76e8cb",w="#fffee9",
               g="#efa943",h="#ffe484",r="#bc3a37",m="#792539",u="#225975")

    def hide(d,f,w,h):
        if f in ("top","bottom"):return
        # Broad pale belly, dark dorsal saddles and pairs of salt flecks.
        for x in range(w):
            for y in range(h):
                edge=h-4+((x+1)//4)%2
                if y>=edge:k=5-(y==edge)-(y==h-1)
                elif y<2+(x+2)%7//2:k=2+(y==0)
                else:k=3+((x//3+y//2)%5==0)
                d.point((x,y),ink[str(k)])
            if x%6==2:
                d.point((x,5),ink["6"]);d.point((x+1,6),ink["5"])

    def face(d,f,w,h):
        if f=="front":
            bitmap(d,["233445544332","334233332433","45ki3443ik54","34kk4554kk43",
                      "kwik3443kiwk","kiuk4554kuik","bkkb5665bkkb","432455554234",
                      "345555555543","234555555432"],ink)
        elif f in ("left","right"):
            rows=["33222334","23343323","43334434","33232343","ki434234","ku333433",
                  "bb566543","44555554","55565555","34455443"]
            bitmap(d,rows if f=="right" else [r[::-1] for r in rows],ink)

    def muzzle(d,f,w,h):
        if f=="front":bitmap(d,["455554","b4554b","654456","2bbbb2","455554"],ink)

    def crest(d,f,w,h):
        if f not in ("left","right"):return
        for x in range(w):
            for y in range(h):
                k="h" if y==0 else "g" if y==1 else "m" if y==2 else "r" if y<5 else "t" if y<h-2 else "u"
                if x==w-1:k="2"
                if x==0 and y>1:k="m"
                if y==h-4 and x in (1,2):k="i"
                d.point((x,y),ink[k])

    def leg(d,f,w,h):
        if f in ("top","bottom"):return
        for x in range(w):
            for y in range(h):
                k=2 if y==h-1 else 5 if y==h-2 else 1 if y==h-3 else 3+(x==1)-(x==w-1)
                d.point((x,y),ink[str(k)])

    def pad(d,f,w,h):
        if f=="front":
            for x in range(w):
                d.line((x,0,x,2),("#281f34","#453343","#725044","#453343")[x%4])
            d.line((w//2,1,w//2,2),ink["k"])

    def blanket(d,f,w,h):
        if f in ("top","bottom"):return
        for x in range(w):
            y=abs(x%8-4)
            for j in range(h):
                k="u"
                if j in (0,h-2):k="t"
                if j==h-1:k="b"
                if j==2+y or j==8-y:k="g"
                if j==5 and x%4==0:k="i"
                d.point((x,j),ink[k])

    def wicker(d,f,w,h):
        if f in ("top","bottom"):return
        for y in range(h):
            for x in range(w):
                k=4+((x+(y%2)*2)%4==1)-((x+(y%2)*2)%4==3)-(y%2)
                if x in (0,w-1) or y==h-1:k=1
                if y==0:k=5
                d.point((x,y),P["strap"][k])
        if w>=6:
            x=w//2-1
            d.rectangle((x,0,x+1,h-1),fill=P["strap"][1])
            bitmap(d,["gh","kg","gg"],ink,x,2)

    a.bone("body").part((-7,1,-9),(14,13,19),coat,hide)
    a.part((-6,0,-8),(12,2,16),coat,level=3)
    a.part((-5,-2,-11),(10,11,5),coat,hide)
    # The sail rises in three swept sections, with the membrane drawn
    # across the sides and a brighter sunlit edge at each tip.
    a.bone("sail","body",(0,1,-6))
    a.part((-1,-11,0),(2,11,4),"fin",crest)
    a.part((-1,-9,4),(2,9,5),"fin",crest)
    a.part((-1,-6,9),(2,6,4),"fin",crest)
    a.bone("head","body",(0,1,-9))
    a.part((-6,-8,-8),(12,10,8),coat,face)
    a.part((-3,-2,-11),(6,5,4),coat,muzzle,level=5)
    for sign,side in ((-1,"right"),(1,"left")):
        a.bone(side+"Fin","head",(sign*5,-4,-3),(-28,0,sign*48))
        a.part((-1,-6,-1),(2,7,3),"fin",level=4)
        a.part((-1,-8,0),(2,2,2),"dune",level=5)
    a.bone("tail","body",(0,4,9),(-18,0,0))
    a.part((-1,-1,0),(2,2,8),coat)
    a.part((-2,-1.5,7),(4,3,4),"fin",level=4)
    for i,(x,z) in enumerate(((-4,-6),(4,-6),(0,7))):
        width=6 if i==2 else 4
        a.bone("leg"+str(i),pos=(x,12,z))
        a.part((-width/2,0,-2),(width,6,4),coat,leg)
        a.bone("ankle"+str(i),"leg"+str(i),(0,5,0))
        a.part((.5-width/2,0,-1.5),(width-1,5,3),coat,leg)
        a.part((-width/2,4,-3),(width,3,5),"strap",pad,level=2)

    def lining(d,f,w,h):
        if f!="top":return
        for y in range(h):
            for x in range(w):
                n=5 if x in (0,w-1) or y in (0,h-1) else 1+(y%3==0)
                d.point((x,y),P["strap"][n])

    def bundle(d,f,w,h):
        # A rolled turquoise rug with a cream spiral on the exposed end.
        if f in ("left","right"):
            bitmap(d,["giii","itbt","ibbt","gtii"],ink)
            return
        for y in range(h):
            for x in range(w):
                k="iutt"[y%4] if x!=1 else "ghgm"[y%4]
                d.point((x,y),ink[k])

    def parcel(d,f,w,h):
        for y in range(h):
            for x in range(w):
                k="r" if (x+y//2)%4 else "m"
                if x==w//2 or y==h//2:k="h" if x==y else "g"
                d.point((x,y),ink[k])

    a.bone("pack","body")
    for sign in (-1,1):
        x=7 if sign>0 else -8
        a.part((x,1,-7),(1,12,15),"indigo",blanket)
        a.part((8 if sign>0 else -13,4,-5),(5,7,11),"strap",wicker)
        a.part((8 if sign>0 else -13,3,-5),(5,1,11),"strap",lining,level=5)
    for z in (-7,7):a.part((-7,.4,z),(14,1,1),"strap",level=2)
    a.bone("roll","pack")
    for x in (9,-13):a.part((x,-.65,-4),(4,4,4),"fin",bundle)
    a.bone("parcel","pack")
    for x in (8,-13):a.part((x,-1,0),(5,4,5),"strap",parcel)
    if pale:
        from wayfarer import A
        a.im.save(A/"textures/entity/sailback_salt.png")
    else:a.finish("sailback")


def generate():
    animal(False)
    animal(True)
    # Both skins share geometry. Retain one model file.
    kit.item("sailback_spawn_egg",flat=True,standalone=True)
    icon("sailback_spawn_egg",[
        "................","......kkkk......",".....khhhgk.....","....khwwggdk....",
        "....kwgggttk....","...khgggtttdk...","...kgtgggttdk...","..khttthgggddk..",
        "..kgttggggtddk..","..kggggdgtttdk..","..kggtggdttdbk..","..kdtttgdgddbk..",
        "...kdttdddgbk...","....kddbbbkk....",".....kkkkkk.....","................"],
        dict(k=BROWN[0],w=CREAM[7],h=GOLD[6],g=CLAY[5],d=CLAY[2],t=BLUE[5],b=BROWN[3]))
    return {
        "entity.jugcraft.sailback":"Sailback",
        "mars.jugcraft.sail_young":"Helix Figs help a young sailback grow.",
        "mars.jugcraft.sail_wild":"Breed with Helix Figs. Offer a Glass Fig to lead an adult.",
        "mars.jugcraft.sail_other":"This sailback travels with another keeper.",
        "mars.jugcraft.sail_bond":"Sneak with an empty hand to call or halt. Fit a chest for freight.",
        "mars.jugcraft.sail_packed":"Open the baskets with an empty hand. Sneak with shears to release an empty animal.",
        "mars.jugcraft.sail_unload":"Empty both baskets before releasing the sailback.",
        "mars.jugcraft.sail_free":"The sailback can join another caravan.",
        "mars.jugcraft.sail_follow":"Following. Leave a path two blocks wide and stay within 48 blocks.",
        "mars.jugcraft.sail_wait":"Waiting here."
    }
