"""Four illustrated villains for the Long Night. All share the animated court skeleton.

The ground is y=24, negative z faces the camera. Each attachment has its own UV island.
"""
from christmas_guard_art import Figurine, PALETTE, pack, rgb

DYES = {
    "onyx": ("0f101c","21182a","352f49"), "ink": ("182637","233f53","3c6978"),
    "frost": ("398fa9","91e5eb","ecffff"), "orchid": ("6d285f","a14285","de74ac"),
    "rose": ("c53c70","fa82aa","ffd6db"), "wine": ("42172c","711a36","b93b51"),
    "pine": ("0a302a","1a5044","379874"), "flame": ("ff8920","ffcf44","fff6b0"),
    "wax": ("b87339","efa84f","ffdd89"), "smoke": ("534963","817795","c4bfd2"),
}


class Figure(Figurine):
    def __init__(self, hip, length, spread, roll=.08):
        super().__init__()
        self.joint("body","$mesh",(0,hip,0))
        self.joint("head","body",(0,-length,0))
        self.joint("bell","body",(0,-length+2,-5.6))
        for side,s in (("left",1),("right",-1)):
            self.joint(side+"_leg","body",(s*3,0,0))
            self.joint(side+"_arm","body",(s*spread,-length+1,0),-s*roll)
        self.leg=24-hip

    def b(self,part,x,y,z,w,h,d,mat,paint=None):
        self.cube(part,(x-w/2,y,z-d/2),(w,h,d),mat,(paint,0,0) if paint else None)

    def body(self,*args): self.b("body",*args)
    def h(self,*args): self.b("head",*args)

    def jewel(self,mat):
        self.b("bell",0,0,0,1,2,1,"brass")
        self.b("bell",0,2,0,4,3,2,"brass")
        self.b("bell",0,2,-1,2,3,1,mat)
        self.b("bell",0,5,0,2,1,2,"brass")

    def boots(self,leg,cloth,shoe,trim,width=4):
        self.b(leg,0,0,0,width,self.leg-3,width,cloth)
        self.b(leg,0,self.leg-6,0,width+1,2,width+1,trim)
        self.b(leg,0,self.leg-4,0,width+1,4,width+1,shoe)
        self.b(leg,0,self.leg-2,-width/2-1,width+1,2,3,shoe)


def sides():
    for side,s in (("left",1),("right",-1)):
        yield s,side+"_arm",side+"_leg"


def diva():
    m=Figure(11,11,7,.27)
    b,h,t=m.b,m.h,m.body
    m.jewel("frost")
    t(0,-11,0,10,5,9,"orchid")
    t(0,-6,0,8,6,7,"wine")
    t(0,-4,0,9,1,8,"brass")
    # Three scalloped tutu tiers, back bow and a pair of sugar-glass wings on their own hinges.
    for y,w,d,mat in [(-2,12,10,"rose"),(0,16,12,"orchid"),(2,20,14,"rose")]:
        t(0,y,0,w,2,d,mat)
        for x in range(2-w//2,w//2,4): t(x,y+1,-d/2,2,2,1,"sugar")
    h(0,-10,0,11,10,10,"smoke")
    h(0,-11,1,13,4,11,"wine")
    h(0,-14,4,8,4,7,"orchid")
    h(0,-12,0,13,2,12,"brass")
    h(0,-16,-4,2,5,2,"brass")
    h(0,-15,-5,3,3,1,"frost")
    h(0,-2,-5,3,1,1,"wine")
    for s,arm,leg in sides():
        m.boots(leg,"smoke","orchid","rose",3)
        b(leg,0,m.leg-2,-3,3,1,1,"brass")
        b(arm,0,-1,0,5,4,5,"rose")
        b(arm,0,3,0,3,8,3,"smoke")
        b(arm,0,8,0,4,2,4,"brass")
        b(arm,0,10,0,3,3,3,"onyx")
        h(s*3,-6,-5,4,2,1,"onyx")
        h(s*2,-6,-5.6,1,2,1,"frost")
        h(s*4,-7,-5,3,1,1,"onyx")
        h(s*6,-8,1,3,8,6,"wine")
        h(s*7,-2,2,3,4,4,"orchid")
        h(s*6,-3,-3,1,3,1,"brass")
        h(s*6,0,-3,2,2,2,"frost")
        h(s*4,-14,-4,2,3,2,"brass")
        h(s*4,-15,-4,1,1,1,"rose")
        part="wing"+str(s)
        m.joint(part,"body",(s*2,-9,5),s*.26)
        for x,y,w,height,mat in [(2,-6,4,10,"orchid"),(6,-10,4,12,"rose"),(9,-14,3,12,"frost"),
                                  (11,-16,2,8,"sugar"),(6,2,4,3,"orchid"),(9,3,3,3,"rose"),(11,5,2,2,"frost")]:
            b(part,s*x,y,0,w,height,1,mat)
        t(s*3,-3,6,5,4,3,"rose")
        t(s*4,1,7,3,6,1,"wine")
    return m


def regent():
    m=Figure(12,14,9,.025)
    b,h,t=m.b,m.h,m.body
    m.jewel("lacquer")
    t(0,-14,0,13,15,10,"lacquer")
    t(0,-3,0,14,3,11,"onyx")
    t(0,-3,-6,4,3,2,"brass")
    t(0,0,0,14,2,11,"wine")
    t(0,-14,0,14,2,11,"brass")
    # Large square winding key. Open loops show the sky.
    m.joint("key","body",(0,-8,5))
    b("key",0,-1,3,3,2,6,"brass")
    for y in (-3,2): b("key",0,y,6,13,2,2,"brass")
    for x in (-6,0,6): b("key",x,-3,6,2,7,2,"brass")
    h(0,-11,0,12,11,10,"wood")
    h(0,-5,-6,2,3,3,"lacquer")
    h(0,-2,-5,9,3,1,"onyx")
    for x in range(-4,5,2): h(x,-2,-5.6,1,2,1,"sugar")
    h(0,1,-5,7,2,2,"wood")
    h(0,-11,0,15,2,13,"onyx")
    h(0,-19,0,13,9,11,"ink")
    for y in (-19,-12): h(0,y,0,14,1,12,"brass")
    h(0,-17,-6,5,4,1,"brass")
    h(0,-16,-7,3,2,1,"lacquer")
    h(0,-23,0,2,5,2,"brass")
    h(0,-26,0,4,5,3,"berry")
    h(1,-28,0,3,3,3,"lacquer")
    for s,arm,leg in sides():
        m.boots(leg,"sugar","onyx","brass",5)
        b(arm,0,-1,0,5,13,6,"lacquer")
        b(arm,0,-2,0,7,3,8,"brass")
        for x in (-2,0,2): b(arm,x,1,-3.6,1,2,1,"wax")
        b(arm,0,9,0,6,3,7,"ink")
        b(arm,0,11,0,7,1,8,"brass")
        b(arm,0,12,0,5,4,5,"onyx")
        h(s*3,-8,-5,4,3,1,"onyx")
        h(s*3,-7,-5.6,2,2,1,"flame")
        h(s*4,-9,-5,4,1,1,"onyx")
        h(s*3,-4,-5.4,5,2,2,"onyx")
        h(s*5,-5,-5.4,2,2,2,"onyx")
        h(s*6,-9,1,3,11,8,"sugar")
        for y in (-11,-8,-5):
            t(s*4,y,-5,4,1,1,"brass")
            t(s*5,y,-5.7,1,1,1,"flame")
    return m


def flame(m,part,x,y,z):
    m.b(part,x,y-1,z,1,1,1,"onyx")
    m.b(part,x,y-3,z,2,2,2,"flame")
    m.b(part,x+.5,y-5,z,1,2,1,"sugar")


def miser():
    m=Figure(13,12,8,.18)
    b,h,t=m.b,m.h,m.body
    m.jewel("flame")
    t(0,-12,0,12,14,10,"ink")
    t(0,-1,0,14,6,11,"pine")
    t(0,5,0,16,3,12,"ink")
    t(0,7,0,17,1,13,"brass")
    t(0,-4,-5.6,3,12,1,"wine")
    h(0,-12,0,14,13,12,"pine")
    h(0,-9,-6,10,9,1,"onyx")
    h(0,-14,0,12,3,11,"wax")
    h(0,-19,1,5,6,5,"sugar")
    flame(m,"head",0,-19,1)
    for x,y in [(-5,-8),(-2,-10),(2,-11),(5,-6)]:
        h(x,-12,-6,2,y+13,2,"wax")
    for s,arm,leg in sides():
        m.boots(leg,"ink","onyx","pine")
        b(arm,0,-1,0,5,9,6,"pine")
        b(arm,0,6,0,7,4,7,"ink")
        b(arm,0,10,0,7,1,7,"brass")
        b(arm,0,11,0,4,3,4,"smoke")
        h(s*2,-6,-6.6,2,3,1,"flame")
        h(s*3,-7,-6.6,2,1,1,"wax")
        h(s*6,-2,-4,2,4,2,"brass")
        t(s*4,-12,-5,4,3,2,"wax")
        t(s*6,-10,-5,2,5,2,"wax")
        # Brass branch lamps rise over both shoulders.
        t(s*6,-9,6,12,2,2,"brass")
        for x,y in ((8,-16),(12,-13)):
            t(s*x,y,6,2,-8-y,2,"brass")
            t(s*x,y,6,5,1,5,"wax")
            t(s*x,y-4,6,3,4,3,"sugar")
            flame(m,"body",s*x,y-4,6)
    return m


def impostor():
    m=Figure(14,14,10,.08)
    b,h,t=m.b,m.h,m.body
    m.jewel("mint")
    t(0,-14,0,16,6,12,"wine")
    t(0,-10,0,18,12,14,"lacquer")
    t(0,-4,0,19,3,15,"onyx")
    t(0,-4,-8,5,3,2,"brass")
    t(0,-3,-9,3,1,1,"onyx")
    t(0,1,0,19,3,15,"sugar")
    t(0,-10,-7,2,6,1,"sugar")
    # False beard held up by strings. The green ears and coal grin give him away.
    h(0,-11,0,13,11,11,"mint")
    h(0,-5,-6,4,3,4,"berry")
    h(0,-3,-5.5,11,3,3,"onyx")
    h(0,0,-6,11,3,3,"sugar")
    h(1,3,-7,7,3,3,"sugar")
    h(3,6,-7,3,2,2,"sugar")
    h(0,-12,0,16,3,13,"sugar")
    h(0,-16,0,14,5,11,"lacquer")
    h(-2,-19,1,10,4,9,"wine")
    h(-6,-18,1,6,4,6,"lacquer")
    h(-9,-16,1,3,4,3,"wine")
    h(-10,-13,1,4,4,4,"sugar")
    t(3,-18,11,15,19,10,"pine")
    t(3,-19,11,12,3,8,"brass")
    t(3,-22,11,15,4,9,"mint")
    for x,z,w,y,mat in [(-1,11,4,-24,"onyx"),(3,13,5,-26,"berry"),(8,10,4,-25,"brass")]:
        t(x,y,z,w,5,w,mat)
    for s,arm,leg in sides():
        m.boots(leg,"wine","onyx","sugar",5)
        b(arm,0,-1,0,6,11,7,"lacquer")
        b(arm,0,9,0,7,3,8,"sugar")
        b(arm,0,12,0,5,4,6,"onyx")
        h(s*3,-8,-5.6,5,3,1,"onyx")
        h(s*3,-7,-6.2,2,2,1,"flame")
        h(s*4,-9,-6,4,1,1,"sugar")
        h(s*3,-3,-7,2,1,1,"sugar")
        h(s*6,-6,-3,1,6,6,"sugar")
        h(s*8,-8,1,4,4,2,"mint")
        h(s*11,-9,1,2,3,2,"mint")
    return m


def figure(name):
    builders={"sugarplum_diva":diva,"tin_regent":regent,"candle_miser":miser,"counterfeit_claus":impostor}
    before=PALETTE.copy()
    try:
        PALETTE.update(DYES)
        return pack(builders[name](),(512,256))[:2]
    finally:
        PALETTE.clear()
        PALETTE.update(before)
