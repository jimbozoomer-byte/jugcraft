"""Little wind-up shopkeepers. The animation pivots are shared with ClockworkElfRenderer."""
from christmas_guard_art import Figurine, pack, rgb

ROLES = {"astronomer": ("Nella the Astronomer", "navy", "sugar"),
         "horologist": ("Brindle the Horologist", "mint", "edge"),
         "host": ("Pip the Tea Host", "berry", "hair")}


def figure(role):
    _, coat, hair = ROLES[role]
    m = Figurine()
    m.joint("coat", "$mesh", (0, 8, 0))
    m.joint("head", "coat", (0, -14, 0))
    m.joint("pendulum", "coat", (0, -11, -5.6))
    m.joint("key", "coat", (0, -8, 9))
    def b(x,y,z,w,h,d,color,part="coat",paint=None):
        m.cube(part,(x-w/2,y,z-d/2),(w,h,d),color,(paint,0,0) if paint else None)

    def face(x,y):
        if x in (3,4,10,11) and 6<=y<=8:
            if y==6 and x in (3,10): return rgb("sugar",2)
            return rgb("navy",0) if y<8 else rgb("mint",0)
        if x in (2,3,4,10,11,12) and y==4: return rgb(hair,0)
        if x in (1,2,12,13) and y==9: return rgb("berry",2)
        if (y==11 and 6<=x<=8) or (x==9 and y==10): return rgb("hair",0)
        if y==12: return rgb("wood",0)

    def tunic(x,y):
        if y in (0,1) and abs(5-x) in (2,3,4): return rgb("sugar")
        if abs(x-5)==4 or y==10: return rgb("brass")
        if y>3 and y%3==0 and abs(5-x)==3: return rgb("brass",2)
        if role=="horologist" and 2<=y and 2<=x<=8: return rgb("edge",0)

    b(0,-13,0,11,12,9,coat,paint=tunic)
    b(0,-1,0,12,2,10,"boot")
    b(0,1,0,14,4,11,coat)
    b(0,5,0,14,1,11,"brass")
    b(0,-15,0,12,2,10,"sugar")
    b(0,-1,-5,4,2,1,"brass")
    b(0,0,0,1,6,1,"brass","pendulum")
    b(0,6,0,3,3,1,"brass","pendulum")
    b(0,7,-1,1,1,1,"mint" if coat!="mint" else "berry","pendulum")
    b(0,-1,0,3,3,10,"edge","key")
    b(0,-1,5,14,2,2,"brass","key")
    b(0,-13,0,15,13,12,"wood","head",face)
    b(0,-14,0,16,3,13,hair,"head")
    b(0,-11,5.5,15,10,3,hair,"head")
    b(-2,-11,-6,5,2,2,hair,"head")
    b(0,-5,-6,2,2,2,"wood","head")
    for s in (-1,1):
        b(s*4,6,0,4,6,5,"boot")
        b(s*4,11,0,5,1,6,"brass")
        b(s*4,12,-1,5,4,7,"boot")
        limb = "arm" if s==1 else "sleeve"
        m.joint(limb,"coat",(s*8,-12,0),-s*.13)
        b(0,0,0,5,2,6,"brass",limb)
        b(0,2,0,5,7,5,coat,limb)
        b(0,9,0,5,2,5,"sugar",limb)
        b(0,11,0,4,4,4,"wood",limb)
        b(s*6,-4,5,2,8,2,"brass","key")
        for y in (-4,2): b(s*4,y,5,4,2,2,"brass","key")
        b(s*9,-8,0,3,5,2,"wood","head")
        b(s*11,-9,0,2,4,2,"wood","head")
        b(s*12.5,-11,0,1,4,2,"wood","head")
        b(s*9,-7,-1,2,2,1,"berry","head")
        b(s*9,-3,0,1,2,1,"brass","head")
        b(s*7,-11,-4,2,6 if role!="host" else 10,3,hair,"head")

    def h(*args): b(*args,"head")
    if role=="astronomer":
        h(0,-15,0,20,1,16,"brass")
        h(0,-19,0,14,4,12,coat)
        h(0,-16,0,15,1,13,"mint")
        h(1,-22,0,10,3,9,coat)
        h(3,-25,0,6,3,6,coat)
        h(6,-26,0,4,2,3,coat)
        h(8,-27,0,2,4,2,"brass")
        h(8,-26,0,4,2,2,"brass")
        for x,y,z in [(-4,-18,-6),(3,-18,-6),(1,-21,-4.5)]:
            h(x,y,z,1,1,1,"sugar")
        h(0,-1,-4,8,4,5,hair)
        h(0,3,-5,4,3,3,hair)
    elif role=="horologist":
        h(0,-12,0,17,2,14,"boot")
        for x in (-4,4):
            h(x,-14,-7,6,5,2,"brass")
            h(x,-13,-8,4,3,1,"navy")
            h(x+1,-13,-9,1,1,1,"mint")
            h(x,-4,-6,4,2,2,hair)
        h(0,-16,0,12,2,10,hair)
        h(-3,-18,0,5,2,6,hair)
    else:
        h(0,-15,0,17,2,14,"mint")
        for x in (-6,0,6):
            h(x,-17,-6,3,5,2,"sugar")
            h(x,-16,-6,5,3,2,"sugar")
            h(x,-15,-7,2,2,1,"brass")
        for x in (-5,5): h(x,-18,4,6,6,6,hair)
        b(0,11,-3,8,1,7,"brass","arm")
        b(0,8,-4,4,3,4,"sugar","arm")
        b(0,7.9,-4,3,1,3,"edge","arm")
        b(2.5,9,-4,1,1,1,"sugar","arm")
    return pack(m,(256,256))[:2]
