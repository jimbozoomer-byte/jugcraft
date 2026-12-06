"""Kitchen display pieces. The front of each shelf looks north."""
from math import cos, radians, sin

from home_art import box, color, model, noise, octagon, paint, palette, panel, stamp
from home_entry import frame

CATALOG = {
    "wheel_chandelier": ("Candle Wheel Chandelier","oak_slab oak_slab iron_chain candle candle candle","axe",1,"facing"),
    "market_kitchen_shelf": ("Stocked Kitchen Shelf","spruce_slab spruce_slab beef carrot beetroot","axe",1,"facing"),
    "kitchen_cutlery_board": ("Kitchen Cutlery Board","dark_oak_slab iron_ingot iron_nugget stick","axe",1,"facing"),
    "berry_preserve_jars": ("Berry Preserve Jars","glass_bottle sweet_berries sugar iron_nugget","pickaxe",1,"facing"),
    "citrus_preserve_jars": ("Golden Preserve Jars","glass_bottle honey_bottle sugar iron_nugget","pickaxe",1,"facing"),
    "crockery_shelf": ("Open Crockery Shelf","spruce_slab spruce_slab brick blue_dye","axe",1,"facing"),
    "blue_rim_plates": ("Blue-Rimmed Plate Stack","brick brick white_dye blue_dye","pickaxe",1,"facing"),
    "tasseled_swag": ("Gold-Tasseled Cream Swag","white_wool string gold_nugget yellow_dye","",2,"facing"),
    "paneled_larder": ("Paneled Kitchen Larder","chest dark_oak_planks dark_oak_door gold_nugget","axe",1,"storage2"),
}


def paintings():
    return {"cobalt":paint(16,lambda x,y:color(("23334b","2e4568","3c5675")[(x+2*y)%3])),
            "silver":paint(16,lambda x,y:color(("90949d","c5c5bf","e5e4d9","b4b5b7")[y%4])),
            "preserve":paint(16,lambda x,y:palette("ruby")[noise(x//2,y//2)%5]),
            "marmalade":paint(16,lambda x,y:palette("gilt")[noise(x//2,y//2)%5])}


def wheel():
    # A wide, open octagonal wheel. Four chain runs converge at the ceiling rose.
    out = octagon(8,1.6,8,1.68,1.34,"walnut")+octagon(8,15.44,8,1.03,.56,"bronze")
    for angle in range(0,360,45):
        a = radians(angle)
        x,z = 8+9.54*sin(a),8+9.54*cos(a)
        def plank(cx,cy,cz,w,h,d,mat):
            # Quarter turns exchange length and depth. Keep the JSON angle within 45 degrees.
            if angle%180==90:
                w,d = d,w
            turn = None if angle%90==0 else ("y",45 if angle%180==45 else -45,(cx,cy,cz))
            return box(cx-w/2,cy,cz-d/2,cx+w/2,cy+h,cz+d/2,mat,turn=turn)
        out += [plank(x,1.34,z,8.42,1.61,1.15,"mahogany"),
                plank(x,2.95,z,8.56,.32,1.32,"oak"),
                plank((x+8)/2,1.84,(z+8)/2,.62,.76,9.43,"walnut")]
        out += octagon(x,3.27,z,1.16,.37,"bronze")
        out += octagon(x,3.64,z,.91,2.51,"chalk")
        out.append(box(x-.12,6.15,z-.12,x+.12,6.53,z+.12,"coal"))
        out.append(box(x-.32,6.53,z-.32,x+.32,7.25,z+.32,"butter",glow=15))
        out.append(box(x-.13,7.25,z-.13,x+.13,7.67,z+.13,"gilt",glow=15))
    for axis in ("x","z"):
        for sign in (-1,1):
            # Chains start just inside the rim to leave room for the candles.
            for i in range(8):
                t = (i+.5)/8
                d = sign*(1-t)*8.81
                x,z = (8+d,8) if axis=="z" else (8,8+d)
                y = 2.69+t*12.96
                w = .26 if i%2 else .38
                angle = sign*(34 if axis=="z" else -34)
                out.append(box(x-w,y-1.18,z-w,x+w,y+1.18,z+w,"iron",turn=(axis,angle,(x,y,z))))
    return out


def food_rack():
    out = [box(0,0,5,16,.91,16,"oak"),box(0,7.55,5,16,8.46,16,"oak"),
           box(.42,.91,13.78,1.44,7.55,15.55,"coffee"),box(14.56,.91,13.78,15.58,7.55,15.55,"coffee")]
    # Three cuts with a pale fat edge, a darker rind and a small marbled center.
    for i,x in enumerate((3.06,8,12.94)):
        z = 9.18+(i%2)*1.27
        out += octagon(x,8.46,z,2.23,.51,"wine")
        out += octagon(x,8.97,z,2.16,1.52,"ruby")
        out += [box(x-1.21,9.05,z-2.24,x+1.1,9.47,z-2.16,"cream"),
                box(x-.95,10.49,z-.48,x+.38,10.63,z+.17,"rose"),
                box(x+.38,10.49,z-.48,x+.96,10.63,z+.73,"cream")]
    for i,x in enumerate((1.7,3.38)):
        out += [box(x-.63,1.35,6.4,x+.63,2.73,12.8,"pine"),
                box(x-.42,1.59,5.97,x+.42,2.51,6.4,"cream"),
                box(x-.48,.91,6.72,x+.48,1.35,12.45,"leaf")]
    for x,z,y in ((5.9,8.42,.91),(8.92,9.35,.91),(7.43,9.8,3.3)):
        out += octagon(x,y,z,1.54,2.39,"ruby")
        out.append(box(x-.42,y+2.39,z-.42,x+.42,y+2.77,z+.42,"leaf"))
    out += octagon(12.64,.91,9.2,2.52,3.2,"leaf")
    out += octagon(12.64,4.11,9.2,1.74,.92,"leaf")
    for x in (10.18,14.57):
        out.append(box(x,1.97,7.2,x+.62,4.36,11.14,"pine",turn=("z",22.5 if x<12 else -22.5,(x,2,9))))
    out += [box(11.44,1.27,6.61,12.06,3.62,6.97,"jade"),box(12.06,3.34,6.61,13.34,3.79,6.97,"jade")]
    return out


def cutlery():
    out = [box(.3,.4,14.74,15.7,15.6,16,"iron")]
    for x,w in ((4.8,1.44),(11.1,2.86)):
        tilt = ("z",-37,(x,8,14))
        out += [box(x-.48,3.1,13.77,x+.48,7.21,14.91,"walnut",turn=tilt),
                box(x-.6,7.21,13.7,x+.6,7.66,14.91,"bronze",turn=tilt),
                box(x-.48,7.66,14.06,x+w-.48,12.61,14.8,"silver",turn=tilt),
                box(x+w-.48,7.66,14.09,x+w-.13,12.05,14.8,"chalk",turn=tilt)]
    return out


def jar(x,y,z,gold):
    out = octagon(x,y,z,1.88,.43,"slate")
    out += octagon(x,y+.43,z,1.88,3.13,"marmalade" if gold else "preserve")
    out += octagon(x,y+3.56,z,1.69,.46,"linen")
    out += octagon(x,y+4.02,z,1.92,.74,"iron")
    out += octagon(x,y+4.76,z,1.68,.13,"slate")
    out += [box(x-.84,y+1.17,z-1.99,x+.84,y+2.56,z-1.88,"cream"),
            box(x-.32,y+1.57,z-2.06,x+.32,y+2.18,z-1.99,"gilt" if gold else "ruby"),
            box(x+.96,y+2.13,z-1.96,x+1.18,y+3.44,z-1.88,"chalk")]
    return out


def jars(gold):
    return jar(5.72,0,8.6,gold)+jar(10.18,0,7.5,gold)


def plates(x,y,z,r):
    out = []
    for row in range(3):
        out += octagon(x,y,z,r-.56,.28,"cream")
        out += octagon(x,y+.28,z,r,.45,"chalk")
        out += octagon(x,y+.73,z,r,.26,"cobalt")
        y += .99
    out += octagon(x,y,z,r-.39,.1,"cream")
    return out


def crockery():
    out = [box(0,0,4,16,.95,16,"mahogany"),box(0,.95,15,16,16,16,"walnut"),
           box(0,7.57,4,16,8.52,15,"mahogany")]
    for x in (1.41,3.33,5.25,7.17,9.09,11.01,12.93,14.31):
        out += [box(x,.95,11,x+.51,6.5,14.83,"iron"),box(x+.1,6.5,11.46,x+.42,6.87,14.44,"slate")]
    out += plates(8,.95,8.04,3.77)
    out += jar(5.34,8.52,9.2,False)+jar(10.62,8.52,9.2,True)
    return out


def swag():
    out = [box(0,15.27,14,16,16,16,"bronze")]
    for i in range(16):
        f = abs(i-7.5)/7.5
        y = round((8.1+4.53*f*f)*2)/2
        out += [box(i,y,13.84,i+1,15.27,15.64,"cream"),
                box(i,y+.37,13.41,i+1,y+1,13.84,"chalk"),
                box(i,y+1.37,13.52,i+1,y+1.78,13.84,"linen")]
        if i%2==0:
            out += [box(i+.37,y-.57,14.11,i+.63,y,14.42,"bronze"),
                    box(i+.22,y-1.44,13.98,i+.78,y-.57,14.55,"gilt")]
    return out


def cupboard(upper,opened=False,wood="mahogany",trim="oak"):
    out = [box(0,0,2,16,16,16,wood)]
    for x in (0,8):
        if opened:
            out += [box(x+.45,.7,1.84,x+7.55,15.3,2,"ebony"),box(x+.45,7.3,1.62,x+7.55,7.86,1.84,trim)]
            a = .18 if x==0 else 15
            out.append(box(a,.54,-5.31,a+.82,15.46,2,wood))
        else:
            out.append(box(x+.18,.26,.7,x+7.82,15.74,2,wood))
            out += frame(x+.67,.87,.42,x+7.33,15.13,.7,.47,trim)
            a = 6.27 if x==0 else 9.18
            out.append(box(a,2.8 if upper else 10.8,.1,a+.58,5.2 if upper else 13.2,.7,"gilt"))
    return out


def models():
    return {name:model(parts,mat) for name,parts,mat in (
        ("wheel_chandelier",wheel(),"mahogany"),("market_kitchen_shelf",food_rack(),"oak"),
        ("kitchen_cutlery_board",cutlery(),"iron"),("berry_preserve_jars",jars(False),"preserve"),
        ("citrus_preserve_jars",jars(True),"marmalade"),("crockery_shelf",crockery(),"walnut"),
        ("blue_rim_plates",plates(8,0,8,4.32),"cobalt"),("tasseled_swag",swag(),"cream"),
        ("paneled_larder_0",cupboard(False),"mahogany"),("paneled_larder_0_open",cupboard(False,True),"mahogany"),
        ("paneled_larder_1",cupboard(True),"mahogany"))}
