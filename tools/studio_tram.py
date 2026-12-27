"""A double-ended inspection car in film unit colors. OpenAI Codex (GPT-6)."""
from lunar_residents import Atlas,P,bitmap
from zero_studio import IV,IRON,ORANGE,LIGHT,BLUE


def generate():
    P.update(tram=ORANGE,trim=IV,running=IRON,velvet=BLUE,headlight=LIGHT)
    a=Atlas(512)

    def coach(d,f,w,h):
        if f in ("top","bottom"):return
        for y in range(h):
            p,k=[(IV,6),(IV,5),(IV,5),(IV,4),(ORANGE,6),(ORANGE,4),
                 (ORANGE,3),(ORANGE,3),(IRON,3)][min(y,8)]
            d.line((0,y,w-1,y),p[k])
        for x in range(3,w,8):
            d.point((x,1),IV[7])
            d.point((x,6),ORANGE[2])
        # A dark enamel route medallion and painted speed stripes.
        x=w//2
        d.rectangle((x-4,0,x+3,7),IRON[1])
        bitmap(d,[".ww.","w..w","w..w","w..w","w..w",".ww."],{"w":IV[7]},x-2,1)
        for n in (0,1):
            for i in range(5):
                d.line((n*2+i,8-i,n*2+i,8-i),IV[6])
                d.point((w-1-n*2-i,8-i),IV[6])

    def cushion(d,f,w,h):
        for y in range(h):
            for x in range(w):
                u=x%10
                tone=2 if u==0 else 5 if u in (1,2) else 4 if u<7 else 3
                if y in (0,h-1):tone=6 if y==0 else 1
                if u==5 and y==h//2:tone=1
                d.point((x,y),BLUE[tone])

    def wheel(d,f,w,h):
        if f not in ("front","back"):return
        bitmap(d,["..4554..",".322223.","42.55.24","52.76.25","42.64.24","32.33.23",".211112.","..2112.."],
               {str(i):c for i,c in enumerate(IRON)})

    def tread(d,f,w,h):
        if f!="top":return
        for y in range(h):
            for x in range(w):d.point((x,y),IRON[2+int((x+y)%4<2)])
        d.line((0,0,w-1,0),ORANGE[6])

    a.bone("body")
    a.part((-21,-6,-10),(42,4,20),"running")
    for x in (-17,9):
        for z in (-12,9):a.part((x,-8,z),(8,8,3),"running",wheel,1)
    a.part((-24,-13,-12),(48,9,24),"tram",coach)
    a.part((-17,-13,-9),(34,1,18),"running",tread)
    a.part((-16,-6,-15),(32,2,3),"running",tread)
    # Two dipped cushions sit inside the side panels. A single handrail
    # spans the back, leaving a clear view down both directions of travel.
    for x in (-20,1):
        a.part((x,-14,-5),(19,2,12),"velvet",cushion)
        a.part((x,-24,7),(19,11,3),"velvet",cushion)
    for x in (-22,20):
        a.part((x,-26,8),(2,14,2),"trim")
        a.part((x,-19,-8),(2,7,2),"trim")
        a.part((x,-20,-8),(2,2,16),"trim")
    a.part((-22,-27,8),(44,2,2),"trim")
    for x in (-25,23):a.part((x,-7,-10),(2,2,20),"running")
    a.bone("lamps")
    for x in (-25,24):
        for z in (-10,7):a.part((x,-12,z),(1,3,3),"headlight",level=6)
    a.finish("studio_tram")
