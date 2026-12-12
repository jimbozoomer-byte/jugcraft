"""Reed punt for the canal survey. Original pixel work by OpenAI Codex (GPT-6).

One texel per model unit. The braid, stitched bands, painted eye, island
chart and fruit are surface work. Only the hull profile and cargo stand proud.
"""
from lunar_residents import P, bitmap

P["reeds"] = ["#251c31","#482433","#763c2d","#a65e32","#cd883d","#efb758","#ffe294"]
P["punt_lagoon"] = ["#111829","#122c45","#12455c","#166879","#299693","#75cbaf","#c9f0b7"]
P["papyrus"] = ["#493041","#875242","#b78050","#dca669","#f1ca84","#ffe4a4","#ffefce"]


def hull(a):
    reed,blue,red=P["reeds"],P["punt_lagoon"],P["madder"]

    def weave(d,f,w,h):
        for y in range(h):
            for x in range(w):
                u,v=(y,x) if f in ("right","left") else (x,y)
                k=(u+2*(v//2))%7
                level=2+(k in (1,2,3,4))+(v%2==0)+(k==2 and v%2==0)
                d.point((x,y),reed[level])
        if f in ("right","left","front","back"):
            d.line((0,h-1,w-1,h-1),reed[1])

    def strake(d,f,w,h):
        weave(d,f,w,h)
        if f not in ("right","left"):return
        for x in range(w):
            k=x%8
            # A continuous turquoise wave in a band of dark pitch.
            for y in range(1,h-1):
                d.point((x,y),blue[1+(y==1)])
            y=[3,3,2,2,2,3,3,3][k]
            d.point((x,y),blue[5 if k in (1,2,3) else 4])
            if k==6:d.point((x,2),reed[5])
            if x in (1,2,w-3,w-2):
                for j in range(h):d.point((x,j),red[2+(x+j)%3])
            else:d.point((x,0),reed[4+(k in (0,1,2,4))])

    def eye(d,f,w,h):
        weave(d,f,w,h)
        if f not in ("right","left"):return
        bitmap(d,["rryyrrr","ykkkkky","kwtttwk","kwkikwk","rkwkwkr","rrykyrr","yrkykry"],
               dict(r=red[3],y=reed[5],k=blue[0],w=reed[6],t=blue[4],i=blue[6]))

    def binding(d,f,w,h):
        weave(d,f,w,h)
        if f in ("top","bottom"):return
        for y in range(h):
            k=(y+1)%6
            d.line((0,y,w-1,y),red[2+k%2] if k<4 else reed[6 if k==4 else 2])
            d.point((y%w,y),red[5] if k<4 else reed[5])

    def chart(d,f,w,h):
        if f!="top":return
        bitmap(d,["eeeeeeeeeeee","eg...b...r.e","e...bb..rrre","e..bb...d..e",
                  "e..bb.....ge","e...bb.....e","eg...bb.d..e","e..d..bbb..e",
                  "e.rrr...b.ge","e..r...bb..e","e.....bb...e","eeeeeeeeeeee"],
               {"e":reed[3],".":P["papyrus"][5],"g":reed[4],"b":blue[4],
                "d":blue[1],"r":red[3]})

    def fruit(d,f,w,h):
        weave(d,f,w,h)
        if f=="top":
            bitmap(d,["yyyyyyy","ygrggry","yrrggry","ydggddy","ygrgrgy","ygrgrgy","yyyyyyy"],
                   dict(y=reed[5],g=P["moss"][4],r=red[5],d=reed[1]))

    a.bone("hull")
    a.part((-6,19,-12),(12,5,24),"reeds",weave)
    for side in (-1,1):
        a.part((side*7-1,17,-12),(2,6,24),"reeds",strake)
        # Cut back the width at each end. A raised eye watches both directions.
        a.bone("tip"+str(side),"hull",(0,21,12*side),(side*18,0,0))
        a.part((-5,-2,0 if side>0 else -7),(10,4,7),"reeds",weave)
        for x in (-6,4):
            a.part((x,-5,0 if side>0 else -7),(2,7,7),"reeds",eye)
        a.part((-3,-7,6 if side>0 else -9),(6,8,3),"madder",binding)
        a.part((-2,-9,7 if side>0 else -10),(4,2,3),"reeds",level=5)
    a.bone("cargo","hull")
    a.part((-6,16,-13),(12,3,12),"reeds",weave)
    a.part((-6,15,-13),(12,1,12),"papyrus",chart)
    for z in (-14,-2):a.part((-6,14,z),(12,2,2),"papyrus",level=4)
    a.part((-5,14,8),(7,5,7),"reeds",fruit)
    a.part((2,15,8),(4,4,5),"punt_lagoon",level=3)
    a.part((3,13,9),(2,2,3),"reeds",level=5)

    # The oar pivots in the right hand. Its foot sweeps outside the rail.
    a.bone("pole","foreRight",(0,7,0))
    a.part((-.5,-17,-.5),(1,33,1),"reeds",level=4)
    a.part((-1,-17,-1),(2,3,2),"madder",binding)
    a.part((-.75,13,-1.5),(1,6,3),"punt_lagoon",level=3)
