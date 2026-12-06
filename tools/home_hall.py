"""Gallery and plant details shared by the entrance and living room."""
from home_art import box, model, octagon, panel, stamp
from home_entry import frame

CATALOG = {
    "brass_reading_sconce": ("Brass Swing-Arm Sconce","jugcraft:brass_ingot torch gold_nugget stick","pickaxe",1,"facing"),
    "hall_book_cubby": ("Recessed Book Cubby","book oak_slab birch_planks white_dye","axe",1,"facing"),
    "hall_flower_cubby": ("Recessed Flower Cubby","flower_pot oxeye_daisy oak_slab birch_planks white_dye","axe",1,"facing"),
    "gallery_lattice": ("Lattice Gallery Ledge","oak_slab stick stick string","axe",2,"facing"),
    "framed_pinboard": ("Framed Pinboard","paper paper oak_slab leather iron_nugget","axe",1,"facing"),
    "sunflower_wall_basket": ("Woven Sunflower Wall Basket","wheat wheat sunflower poppy string","axe",1,"facing"),
}


def sconce():
    out = [box(6.5,5.4,15,9.5,10.6,16,"bronze"),box(7.03,6.4,14.25,8.97,9.6,15,"gilt"),
           box(7.59,7.57,10.2,8.41,8.43,14.25,"gilt"),
           box(7.42,7.44,9.68,8.58,8.74,10.85,"bronze"),
           box(7.62,8.17,4.8,8.38,8.99,10.5,"gilt",turn=("x",45,(8,8.58,10.15))),
           box(7.56,11.47,4.52,8.44,12.61,6.74,"gilt"),
           box(7.46,10.42,4.45,8.54,11.62,5.55,"bronze")]
    for y,r,h,mat in ((9.74,1.2,.81,"gilt"),(9.08,1.92,.66,"gilt"),(8.45,2.66,.63,"gilt"),
                       (7.85,3.33,.6,"butter"),(7.49,3.72,.36,"gilt")):
        out += octagon(8,y,5,r,h,mat)
    for part in octagon(8,7.23,5,3.02,.26,"butter")+octagon(8,5.87,5,1.2,1.36,"chalk"):
        part["light_emission"] = 15
        out.append(part)
    return out


def books(x,y,z,width=12):
    out = []
    used = 0
    for i,(w,h,mat) in enumerate(((1.38,5,"wine"),(1.1,5.7,"coffee"),(1.68,4.83,"jade"),(1.26,4.92,"mahogany"),
                                  (1.64,5.5,"linen"),(1.28,5.17,"slate"),(1.51,4.51,"wine"),(1.36,5.24,"oak"))):
        if used+w>width: break
        a = x+used
        front = z+.17*(i%3)
        out += [box(a,y,front,a+w,y+h,z+3.6,{"*":mat,"up":"cream"}),
                box(a+.12,y+h-.92,front-.07,a+w-.12,y+h-.7,front,"gilt" if i%2 else "linen")]
        used += w+.09
    return out


def daisy(x,y,z):
    out = octagon(x,y,z,1.65,2.05,"cream")+octagon(x,y+2.05,z,1.94,.53,"chalk")
    for dx,h in ((-1,4.11),(0,5.18),(1.13,4.43)):
        a = x+dx
        out.append(box(a-.13,y+2.58,z-.14,a+.13,y+h,z+.14,"leaf"))
        out += [box(a-.71,y+h-.23,z-.36,a+.71,y+h+.23,z+.18,"chalk"),
                box(a-.22,y+h-.67,z-.3,a+.22,y+h+.67,z+.22,"cream"),
                box(a-.22,y+h-.22,z-.45,a+.22,y+h+.22,z-.36,"gilt")]
    return out


def cubby(flowers):
    out = [box(0,0,0,1.15,16,16,"cream"),box(14.85,0,0,16,16,16,"cream"),
           box(1.15,0,12.5,14.85,16,16,"linen")]
    for y in (0,8):
        out += [box(1.15,y,.45,14.85,y+1.05,12.5,"mahogany")]
        if flowers:
            out += daisy(7.8,y+1.05,6.4)
            if y:
                out += books(2,y+1.05,5.44,3)
        else:
            out += books(2.09,y+1.05,4.8+(y/8)*.7)
    return out


def lattice():
    out = [box(0,0,6,16,1.66,16,"oak"),box(0,15.3,7,16,16,8,"coffee"),
           box(0,1.66,7,.64,15.3,8,"coffee"),box(15.36,1.66,7,16,15.3,8,"coffee")]
    for i in range(3):
        for j in range(2):
            x,y = 3.2+4.8*i,5.1+6.6*j
            for dx,dy,angle in ((-1.19,1.19,-45),(1.19,1.19,45),(-1.19,-1.19,45),(1.19,-1.19,-45)):
                a,b = x+dx,y+dy
                out.append(box(a-.24,b-1.85,7.16,a+.24,b+1.85,7.84,"reed",turn=("z",angle,(a,b,7.5))))
            out += [box(x-.19,y-3.37,7.29,x+.19,y+3.37,7.71,"coffee"),
                    box(x-.48,y-.47,7,x+.48,y+.47,8,"gilt")]
    return out


def pinboard():
    out = [box(0,2.8,15.19,16,13.2,16,"reed")]
    out += frame(0,2.8,14.76,16,13.2,15.19,.68,"cream")
    for i,(x,y,w,h,mat) in enumerate(((1.1,7.4,3.4,4.3,"linen"),(3.6,8.8,4.5,2.79,"chalk"),
                                    (9,8.1,3.5,3.8,"cream"),(11.9,6.4,2.95,4,"jade"),
                                    (1.8,4.1,4.1,3.89,"cream"),(7.3,4.2,5.6,3.25,"chalk"))):
        z = 15.1-i*.084
        out.append(box(x,y,z,x+w,y+h,15.19,mat))
        out.append(box(x+w/2-.19,y+h-.54,z-.18,x+w/2+.19,y+h-.16,z,"ruby" if i%2 else "iron"))
        for j in range(2):
            out.append(box(x+.55,y+.59+j*.58,z-.035,x+w-.55-j*.51,y+.73+j*.58,z,"coffee" if j else "linen"))
    return out


def sunflower(x,y,z):
    out = list(stamp(["..ggg..",".ggggg.","ggbbbgg","ggbbbgg","ggbbbgg",".ggggg.","..ggg.."],
                     x+2.45,y+2.45,z,.7,.56,{"g":"gilt","b":"coffee"}))
    out.append(box(x-.87,y-.87,z-.21,x+.87,y+.87,z,"walnut"))
    return out


def basket():
    out = [box(1.12,.8,8.2,14.88,2,16,"willow_dark"),box(.53,2,7.68,15.47,4.5,16,"willow"),
           box(.2,4.5,7.4,15.8,5,16,"reed"),box(.74,5,7.96,15.26,5.13,15.56,"coffee")]
    for i,(x,y,z) in enumerate(((2.8,9.2,9),(5.9,12,10),(9.64,9.7,9.4),(12.84,12.8,10.1),
                                (4.38,8,8.37),(11.5,7.6,8.3))):
        out += [box(x-.22,5.13,z,x+.22,y,z+.4,"pine"),
                box(x-1.32,5.4,z-.24,x,7.56,z+.68,"leaf",turn=("z",27,(x,5.4,z))),
                box(x,5.28,z-.43,x+1.43,7.01,z+.8,"pine",turn=("z",-27,(x,5.28,z)))]
        if i in (1,3):
            out += sunflower(x,y,z-.5)
        else:
            out += [box(x-1.21,y-.87,z-.84,x+1.21,y+1.03,z+.62,"ruby"),
                    box(x-.67,y-1.14,z-1.09,x+.67,y+.25,z-.84,"wine"),
                    box(x-.31,y-.09,z-1.2,x+.31,y+.42,z-1.09,"gilt")]
    return out


def models():
    return {name:model(parts,mat) for name,parts,mat in (
        ("brass_reading_sconce",sconce(),"gilt"),("hall_book_cubby",cubby(False),"cream"),
        ("hall_flower_cubby",cubby(True),"cream"),("gallery_lattice",lattice(),"oak"),
        ("framed_pinboard",pinboard(),"reed"),("sunflower_wall_basket",basket(),"willow"))}
