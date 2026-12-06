"""Santa, his sleigh and tack. Local -Z points towards the team and -Y is up."""
from festival_mesh import Mesh, rgb

SOUNDS = {
    "santa.bells": {"subtitle":"subtitles.jugcraft.santa.bells",
                    "sounds":[{"name":"jugcraft:santa/bells_"+str(n),"attenuation_distance":112} for n in (1,2)]},
    "santa.greeting": {"subtitle":"subtitles.jugcraft.santa.greeting",
                       "sounds":[{"name":"jugcraft:santa/greeting","attenuation_distance":112}]},
}
LANG = {"entity.jugcraft.santa_flight":"Santa’s Sleigh",
        "subtitles.jugcraft.santa.bells":"Sleigh bells jingle",
        "subtitles.jugcraft.santa.greeting":"Santa laughs, “Ho ho ho!”"}

PAINT = {
    "paint":"f34b37 c52432 74132e", "wine":"a32840 79152f 420d23",
    "gold":"fff390 f6b739 b56219", "brass":"ffca57 bc782a 783918",
    "wood":"9d4b2c 633027 391a24", "iron":"4d3642 312331 191727",
    "fir":"54ac7e 147060 0a393b", "mint":"bbf5cc 60cf97 319a75",
    "ivory":"fff9e2 ece6d6 c2b7ba", "beard":"fff6de f4dfbc d2b59d",
    "face":"ffca96 f5a375 be5b47", "cheek":"ff9677 e86e5b b53f44",
    "coat":"ff5743 e12a2a 991331", "mitt":"5a7352 235945 122f35",
    "leather":"a05d34 693628 431e1c", "sack":"d79b50 ac633b 733628",
    "blue":"66d6ff 3285c1 33477e", "plum":"ee83cb b33c87 643870",
    "glass":"ffffcb ffe987 ffab3b", "spark":"fff9cc ffe78c f9b545",
}


def panel(face,x,y,w,h):
    if face not in ("left","right"):
        return rgb("ae202e")
    x = min(x,w-1-x)
    # Pair of fine gold rules with a broad eight-point compass star in the middle.
    a,b = 19-x,abs(4-y)
    if (a==0 and b<=4) or (b==0 and a<=4) or a+b<3 or (a==b==2):
        return rgb("fff19a" if y<5 else "f2b438")
    if (x in (2,8,13) and y==4) or (x<14 and y in (1,7)):
        return rgb("ec9e37")
    return rgb(("da2632","bd1d2c","9b1729")[y//3])


def face_skin(face,x,y,w,h):
    if face=="back" or y>=8: return rgb("fff1d3")
    if face=="front":
        if y==2 and x in (1,2,3,6,7,8): return rgb("fff4dc")
        if y in (3,4) and x in (2,7): return rgb("293145" if y==4 else "493837")
        if y in (5,6) and x in (0,1,8,9): return rgb("dc5b53")
        if y==7 and x in (4,5): return rgb("71262b")
    if face in ("left","right") and (x<4 if face=="left" else x>5): return rgb("f8e7cb")
    return rgb("ffbc8b")


def sleigh(m):
    m.part("hull")
    b=m.add
    b("wood",-10,-9,-19,20,3,39)
    b("fir",-9,-10,-17,18,1,34)
    b("wine",-9,-15,-19,18,6,2)
    b("gold",-10,-16,-19,20,1,2)
    b("paint",-9,-22,17,18,13,3)
    b("gold",-10,-23,17,20,1,3)
    b("fir",-8,-17,-2,16,7,4)
    for side in (-1,1):
        x=side*9
        # Gold runners curve up around the prow and turn back on themselves.
        b("gold",x-1,-2,-21,2,2,44)
        b("brass",x-1,-3,23,2,2,4)
        for z,y,d,h in [(-24,-4,3,3),(-26,-7,2,5),(-27,-11,2,5),
                        (-26,-13,2,3),(-24,-14,4,2),(-21,-12,2,2)]:
            b("gold",x-1,y,z,2,h,d)
        for z in (-14,11):
            b("brass",x-1,-6,z,2,4,3)
            b("gold",x-1,-4,z-1,2,2,5)
        x=side*10-1
        b(panel,x,-15.01,-19,2,9,40)
        b("gold",x,-16.01,-19,2,1,40)
        for z,y,d in [(-19,-19,4),(-15,-17,3),(7,-17,3),(10,-19,4),(14,-21,3),(17,-23,4)]:
            b("paint",x,y,z,2,-16-y,d)
            b("gold",x,y-1,z,2,1,d)
        # A pair of coach lamps and two little brass finials.
        b("brass",x,-20,-19,2,2,2)
        b("glass",x-.5,-23,-19.5,3,3,3)
        b("gold",x-.5,-24,-19.5,3,1,3)
        b("brass",x,-26,18,2,2,2)
    b("sack",-8,-26,3,16,16,13)
    b("sack",-6,-29,5,12,3,9)
    b("leather",-3,-31,7,6,2,5)
    b("sack",-4,-33,6,8,2,7)
    for x,y,z,w,h,d,wrap,tie in [(-8,-26,11,8,7,6,"fir","gold"),(1,-28,12,7,6,5,"plum","ivory"),
                                 (-8,-30,4,5,5,5,"blue","gold"),(3,-29,3,5,6,6,"coat","mint")]:
        b(wrap,x,y-h,z,w,h,d)
        b(tie,x+w//2-1,y-h-.12,z-.12,2,h,d+1)
        b(tie,x-.1,y-h-.22,z+d//2-1,w+1,h,2)
        b(tie,x+w//2-2,y-h-1.2,z+d//2,4,1,1)


def driver(m):
    b=m.add
    m.part("driver",(0,-16,-5))
    b("coat",-6,-12,-5,12,12,10)
    b("ivory",-1,-12,-5.08,2,12,1)
    b("iron",-6.5,-4,-5.2,13,2,11)
    b("gold",-1.5,-4,-5.4,3,2,1)
    for x in (-5,1):
        b("coat",x,-1,-11,4,4,10)
        b("iron",x,-1,-15,4,7,4)
        b("ivory",x-.5,-2,-15.5,5,2,5)
    m.part("head",(0,-12,0),parent="driver")
    b(face_skin,-5,-9,-5,10,10,10)
    b("cheek",-1.5,-4.6,-6.6,3,2,2)
    for side in (-1,1):
        b("beard",side*4-1,-3,-5.4,2,4,2)
        b("ivory",side*2-1.5,-3,-6.2,3,2,2)
        b("beard",side*4-1,-1.1,-5.8,2,4,2)

    b("ivory",-6,-11,-5.6,12,2,12)
    b("coat",-5,-15,-5,10,4,10)
    b("coat",-4,-18,-1,8,3,8)
    b("coat",-3,-19,5,6,3,5)
    b("paint",-2,-18,10,4,4,3)
    b("ivory",-2,-15,11,4,4,4)
    # The beard slopes out over the coat as Santa turns and looks down.
    m.part("beard",(0,-.65,-5.28),(-.61,0,0),"head")
    b("ivory",-4,0,-1,8,5,3)
    b("beard",-3,5,-1,6,2,3)
    b("ivory",-1.5,7,-1,3,2,2)
    for name,x in [("wave",-7.5),("drive",7.5)]:
        m.part(name,(x,-10,0),parent="driver")
        b("coat",-2,-2,-2,4,9,4)
        b("ivory",-2.5,7,-2.5,5,2,5)
        b("mitt",-2,9,-2,4,4,4)
        b("mitt",1.8,9,-1,1,2,2)


def tack(m):
    # Separate pieces submitted once per animal, trace segment or glint.
    m.part("collar")
    for side in (-1,1):
        m.add("paint",side*5.35-.5,-5,-1,1,10,2)
        m.add("gold",side*5.9-.5,-2,-1,1,2,2)
    m.add("paint",-5,-5.7,-1,10,1,2)
    m.add("paint",-5,4.7,-1,10,1,2)
    m.add("gold",-1,5.7,-1,2,2,2)
    m.part("trace")
    m.add("leather",-.5,-.5,0,1,1,16)
    m.part("glint")
    m.add("spark",-.5,-2.5,-.5,1,5,1)
    m.add("spark",-2,-.5,-.51,4,1,1)


if __name__=="__main__":
    model=Mesh(PAINT)
    sleigh(model)
    driver(model)
    tack(model)
    model.save("santa_flight")
