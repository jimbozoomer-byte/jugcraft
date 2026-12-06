"""Hand-built articulated winter court. Coordinates match the game's 24-pixel ground plane."""
from christmas_guard_art import Figurine, pack, rgb


def figure(name):
    king = name == "krampus"
    thief = name == "bell_thief"
    m = Figurine()
    coat = "navy" if thief else "lacquer"
    trim = "mint" if thief else "sugar"
    body = "boot" if king else coat
    hip = 12 if king else 16
    shoulder = hip - (14 if king else 10)
    half = 8 if king else 5
    m.joint("body","$mesh",(0,hip,0))
    m.joint("head","body",(0,shoulder-hip,0))
    m.joint("bell","body",(0,shoulder-hip+4,-half*.66-1))

    def b(part,x,y,z,w,h,d,mat):
        m.cube(part,(x-w/2,y,z-d/2),(w,h,d),mat)

    def torso(*args): b("body",*args)
    def head(*args): b("head",*args)
    length=hip-shoulder
    depth=10 if king else 7
    torso(0,-length,0,2*half,length,depth,body)
    torso(0,-2,0,2*half+1,3,depth+1,coat)
    torso(0,-4,0,2*half+1,2,depth+1,"cocoa")
    torso(0,-4,-depth/2-.75,3,2,1,"brass")
    torso(0,-length,-.25,2*half+2,3,depth+1,trim)
    torso(0,-length+3,-depth/2-.13,1,length-7,1,"berry" if thief else "brass")
    for y,w,h,mat in [(0,1,1,"cocoa"),(1,3,3,"brass"),(4,4,1,"brass"),(5,1,1,"boot")]:
        b("bell",0,y-2,0,w,h,w,mat)
    # Small boots with turned toes. Each limb has its own walking pivot.
    for side,sign in [("left",1),("right",-1)]:
        leg=side+"_leg"
        arm=side+"_arm"
        w=6 if king else 4
        l=24-hip
        m.joint(leg,"body",(sign*(w/2+.32),0,0))
        m.joint(arm,"body",(sign*(half+w/2),-length+1,0),-.08*sign)
        b(leg,0,0,0,w,l-2,w,"hair" if king else "navy")
        b(leg,0,l-5,0,w+1,2,w+1,"cocoa" if king else trim)
        b(leg,0,l-3,-1,w+1,3,w+3,"boot")
        if king:
            for s in (-1,1): b(leg,s*1.7,l-2,-w/2-2,3,2,2,"navy")
        else: b(leg,0,l-4,-w/2-1.5,2,2,2,"brass")
        b(arm,0,-1,0,w,l,w,body)
        b(arm,0,-1,0,w+1,3,w+1,coat)
        b(arm,0,l-2,0,w+1,2,w+1,trim)
        b(arm,0,l,0,w-1,3,w-1,"cocoa")
        b(arm,-sign*(w/2-.5),l,-1,1,2,2,"hair")
    # Painted brows, ember eyes and one crooked tooth under a projecting nose.
    skin="hair" if king else "mint"
    head(0,-10,0,12,10,10,skin)
    head(0,-4,-5.75,3,3,2,skin)
    head(0,-3,-7,2,2,1,"boot" if king else skin)
    head(0,-1.8,-5,7,1,1,"boot")
    for sign in (-1,1):
        head(sign*3,-6,-5,4,3,1,"boot")
        head(sign*2.8,-5,-5.55,2,1,1,"brass")
        head(sign*4,-7,-5.5,3,1,1,"navy")
        head(sign*2,-6.55,-5.6,2,1,1,"navy")
        head(sign*2,-1.9,-5.6,1,1,1,"sugar")
        head(sign*6,-7,0,3,4,2,skin)
        head(sign*8,-8,0,2,3,2,skin)
        head(sign*9.5,-9,0,1,2,1,skin)
        head(sign*7,-4,0,1,2,1,"brass")
    if king:
        # Back-swept, banded horns, shaggy collar, a red tongue and a wicker coal basket.
        head(0,-11,.7,14,4,11,"boot")
        for sign in (-1,1):
            for x,y,z,w,h,mat in [(5,-13,0,4,4,"cocoa"),(7,-16,1,4,4,"edge"),
                                  (8,-18,2,3,3,"wood"),(8,-20,4,3,3,"sugar"),
                                  (7,-22,5,2,3,"sugar"),(5.5,-23,5,1,2,"sugar")]:
                head(sign*x,y,z,w,h,w,mat)
            head(sign*5,-4,-3.6,3,7,4,"boot")
            head(sign*3,0,-4.4,3,5,2,"hair")
            for i in range(3): torso(sign*(7-i*2),-length+2,4,3,12+i,3,"hair" if i%2 else "cocoa")
        head(0,-.9,-6.2,2,4,1,"berry")
        head(.5,3,-6.3,2,2,1,"berry")
        torso(0,-14,10,14,15,9,"edge")
        for y in (-14,-9,-4): torso(0,y,10,15,1,10,"wood")
        for x,z,h,mat in [(-4,10,4,"navy"),(0,12,3,"boot"),(4,9,5,"berry"),(-1,8,2,"navy")]:
            torso(x,-14-h,z,4,h,4,mat)
    else:
        head(0,-11,0,14,3,12,trim)
        head(0,-14,0,12,4,10,coat)
        head(2,-16,0,9,3,8,coat)
        head(6,-15,0,5,3,5,coat)
        head(8,-13,0,2,2,2,"brass")
        head(9,-12,0,3,3,3,"brass" if thief else "sugar")
        if thief:
            torso(0,-7,6,9,8,6,"edge")
            torso(0,-8,6,10,2,7,"wood")
            for x in (-2,2): torso(x,-10,6,3,3,3,"brass")
            head(0,-3.5,-4.3,12,4,3,"navy")
        else:
            torso(0,-7,6,7,7,6,"berry")
            torso(0,-7,6,2,7,7,"brass")
            torso(0,-4,6,8,2,7,"brass")
            for x in (-1.5,1.5): torso(x,-9,6,3,2,2,"brass")
    if king:
        m.joint("crown","head",(0,-11,0))
        for z in (-6,6): b("crown",0,-2,z,15,2,1,"brass")
        for s in (-1,1):
            b("crown",s*7,-2,0,1,2,11,"brass")
            b("crown",s*5,-5,-6,2,3,1,"brass")
            b("crown",s*5,-5,-6.8,1,2,1,"mint")
        b("crown",0,-7,-6,3,6,2,"brass")
        b("crown",0,-5,-7.4,3,3,1,"berry")
    elif not thief:
        m.joint("standard","body",(5,-6,6))
        b("standard",0,-29,0,1,29,1,"edge")
        b("standard",0,-31,0,2,2,2,"brass")
        b("standard",5,-28,0,10,7,1,"lacquer")
        b("standard",11,-28,0,3,3,1,"lacquer")
        b("standard",11,-24,0,3,3,1,"lacquer")
    if not king:
        import hollow_bands
        hollow_bands.accessories(m)
    return pack(m,(512,256))[:2]
