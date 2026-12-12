"""Three canal professions on an original tall, jointed Martian rig. OpenAI Codex (GPT-6)."""
from lunar_residents import Atlas,bitmap,P

P["malachite"]=["#143337","#175045","#287056","#41965d","#72bc69","#afdb7c","#dff8aa"]
P["straw"]=["#583732","#764432","#9e6031","#c1823b","#e4aa51","#f5ce78","#ffedb0"]
P["madder"]=["#421831","#71223b","#993345","#c34845","#e96247","#f9985c","#ffce83"]


def citizen(grower,pilot=False,glazier=False):
    a=Atlas(256 if pilot else 128)
    robe="teal" if pilot else "indigo" if grower else "madder"
    trim="straw" if pilot else "madder" if grower else "teal"
    if glazier:robe,trim="linen","teal"
    hip=(0,3,3) if pilot else (0,8,0)
    ink=dict(zip("0123456",P["malachite"]))
    ink.update(k="#11152a",n="#20223e",p="#393154",t="#2aacae",i="#77e3dd",w="#fff7cd",
               g="#bd762e",G="#ffcf60",b="#693949",r="#da5850",s="#eca268")
    def face(d,f,w,h):
        # Bright tear ducts, two glints and a dark lower lid keep the gaze legible.
        if f=="front":
            bitmap(d,["233444444332","344455554443","3445gGGg5443","22334gg43322",
                      "nkkn3443nkkn","kwkkk33kkkwk","nikkk22kkkin","2ptkn33nktp2",
                      "432334433234","343443344343"],ink)
        if f in ("right","left"):
            rows=["33444332","34444433","44554433","23344332","kn233432",
                  "kk233322","in343222","23442322","34423212","34222112"]
            bitmap(d,[r[::-1] for r in rows] if f=="left" else rows,ink)
    def mouth(d,f,w,h):
        if f=="front":bitmap(d,["454454","43kk34","234432"],ink)
    def braid(d,f,w,h):
        if f in ("top","bottom"):return
        for x in range(w):
            d.point((x,0),P["straw"][4+x%2])
            d.point((x,h-1),P[trim][1])
            if h>2:d.point((x,1),P[trim][4 if x%4 else 2])
    def coat(d,f,w,h):
        if f in ("top","bottom"):return
        for x in range(w):
            d.line((x,0,x,h-1),P[robe][2+(x%4 in (1,2))])
            d.point((x,h-2),P["straw"][4 if x%3 else 2])
            d.point((x,h-1),P[trim][1])
        if f in ("front","back"):
            for j in range(min(9,h)):
                x=(j*7)//9
                if f=="back":x=w-x-2
                d.point((x,j),P["straw"][5])
                d.point((x+1,j),P["straw"][2])
            if f=="front":bitmap(d,[".G.","Gtg",".g."],ink,3,3)
    def weave(d,f,w,h):
        for y in range(h):
            for x in range(w):
                tone=3+((x+(y%2)*2)%4 in (1,2))+(f=="top")-(y==h-1)
                d.point((x,y),P["straw"][tone])
        if h>3 and f not in ("top","bottom"):
            d.line((0,1,w-1,1),P[trim][2])
            for x in range(0,w,2):d.point((x,1),P[trim][5])
    def fin(d,f,w,h):
        if f=="front":bitmap(d,["343","454","545","3t3","2G2","1g1"],ink)
    def mapfold(d,f,w,h):
        if f in ("front","back"):
            bitmap(d,["ggggg","wstww","wttGw","wtssw","wwtrw","GGggg"],ink)
    def boots(d,f,w,h):
        if f=="front":bitmap(d,["gGg","nkn","bgb"],ink)
    a.bone("body",pos=hip)
    a.part((-4,-12,-2.5),(8,12,5),robe,coat)
    a.part((-4.5,-3,-3),(9,5,6),robe,braid)
    a.part((-5,-13,-3.5),(10,3,7),trim,braid)
    a.part((-1.5,-16,-1.5),(3,4,3),"malachite")
    if glazier:
        def leather(d,f,w,h):
            if f=="front":
                bitmap(d,["g233332g","34344343","34334343","33343343","gggggggg",
                          "bbGbgbbb","b666bbb3","b343bbb3","b323Gbb2","b333bbb2",
                          "23233232","12322321","01111110"],dict(ink,**dict(zip("0123456",P["berry"]))))
        a.part((-4,-10,-3.6),(8,13,1),"berry",leather)
        a.part((2,-6,-4.6),(1,7,1),"indigo",level=3)
        a.part((1,-7,-4.6),(3,2,1),"straw",level=4)
    elif grower:
        a.part((-4,-9,2.5),(8,9,5),"straw",weave)
        for x,y,z in [(-3,-13,4),(0,-11,3),(2,-14,5)]:
            a.part((x,y,z),(2,-9-y,2),"moss")
            a.part((x,y-2,z),(2,2,2),"straw",level=4)
    else:
        a.part((-3,-11,2.5),(6,14,1),trim,braid)
        a.part((0,-4,-4),(5,6,2),"linen",mapfold,level=4)
        a.part((-1,-4,-4),(1,6,2),"straw")
    a.bone("head","body",(0,-14,0))
    a.part((-6,-10,-4),(12,10,8),"malachite",face)
    a.part((-3,-1,-4.2),(6,3,6),"malachite",mouth)
    if glazier:
        # Smoked lenses pushed above the eyes. A split leather apron
        # and glazed cuffs distinguish the glass yard from the canal.
        a.part((-6.5,-11,-4.5),(13,2,9),"teal",braid)
        a.part((-5,-13,-3.5),(10,2,7),"linen")
        for x in (-4.5,.5):
            a.part((x,-11,-5.5),(4,3,1),"straw",
                   lambda d,f,w,h:bitmap(d,["gGGg","Gipg","gnng"],ink) if f=="front" else None)
    elif pilot:
        # Folded sun cloth with a long red tail and an enamel brow clasp.
        a.part((-6.5,-11,-4.5),(13,2,9),"madder",level=4)
        a.part((-5,-13,-4),(10,2,8),"straw",weave)
        a.part((-1.5,-12,-5),(3,3,1),"teal",level=4)
        a.part((-4,-10,4),(4,13,1),"madder",braid)
    elif grower:
        a.part((-9,-11,-7),(18,1,14),"straw",weave)
        a.part((-5,-14,-4),(10,3,8),"straw",weave)
        a.part((-5.5,-12,-4.5),(11,1,9),trim,level=3)
    else:
        a.part((-5,-12,-3),(10,2,7),"malachite",level=4)
        a.part((-6.5,-10,-4.5),(13,2,9),trim,braid)
        a.part((-1.5,-12,-5),(3,4,1),"straw",level=4)
        a.part((-.5,-11,-5.6),(1,2,1),"teal",level=5)
    for sign,side in [(-1,"right"),(1,"left")]:
        a.bone(side+"Fin","head",(sign*5,-5,0),(18,0,-sign*48))
        a.part((-1.5,0,-.5),(3,6,1),"malachite",fin)
        a.part((-.5,6,-.5),(1,2,1),"straw",level=5)
        a.bone(side+"Arm","body",(sign*5,-11,0),(0,0,-sign*5))
        a.part((-1.5,-1,-1.5),(3,6,3),robe,braid)
        a.part((-1,5,-1),(2,4,2),"malachite")
        a.bone("foreRight" if pilot and sign<0 else "fore",side+"Arm",(0,9,0),(-18,0,0))
        a.part((-1,0,-1),(2,6,2),"malachite")
        a.part((-1.5,4,-1.5),(3,2,3),"straw",braid)
        a.part((-1.5,6,-1),(3,2,2),"malachite")
        for x in (-1,1):a.part((x-.5,8,-.5),(1,2,1),"malachite",level=4)
        a.bone(side+"Leg",pos=(sign*2.25,hip[1],hip[2]+(sign if pilot else 0)))
        a.part((-1.5,0,-1.5),(3,8,3),trim,braid)
        a.part((-1,8,-1),(2,6,2),"malachite")
        a.part((-1.5,13,-2.5),(3,3,4),"indigo",boots)
    if pilot:
        import survey_punt
        survey_punt.hull(a)
    a.finish("martian_glazier" if glazier else "martian_pilot" if pilot else "martian_grower" if grower else "martian_surveyor")


def generate():
    citizen(False)
    citizen(True)
    citizen(False,pilot=True)
    citizen(False,glazier=True)
