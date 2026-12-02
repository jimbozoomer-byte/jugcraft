"""Craftable Christmas woodwork for the quay, mantel and gatehouse."""
from math import cos, pi, sin

from christmas_toy_railway import ASSETS, write
from model_writer import finish_elements
from yuletide_table import box, turn


def chain(left, right):
    """Red cranberries and pale spacer beads on a drooping evergreen cord."""
    pieces = []
    for i in range(16):
        y = 10 - 3.5*sin(pi*(i+.5)/16)
        pieces.append(box(i,y,14.8,i+1,y+.7,15.7,"wood"))
        if i % 2 == 0:
            pieces.append(turn(box(i+.1,y-.28,14.25,i+1.75,y+.55,15.3,"needle"),
                               "z",22.5 if i<8 else -22.5,[i+.8,y+.2,14.8]))
        radius = .57 if i % 3 != 1 else .40
        x = i+.5
        pieces.append(box(x-radius,y+.10-radius,13.25,x+radius,y+.1+radius,14.65,
                          "scarlet" if i%3==0 else "berry" if i%3==2 else "ivory"))
    for x, joined in ((.85,left),(15.15,right)):
        if joined:
            continue
        pieces.extend([box(x-.44,9.4,14.08,x+.44,11.6,15.88,"brass"),
                       box(x-.48,7.45,13.6,x+.48,9.4,14.7,"ribbon"),
                       box(x-.65,6.7,13.43,x+.65,7.65,14.83,"berry")])
    return pieces


def window_star():
    """An eight-point mariner's star. Short inset glass rays sit inside brass leading."""
    pieces = []
    for angle in range(0,360,45):
        long = angle%90==0
        reach = 6.9 if long else 5.5
        for y,w,h,mat,z in ((0,1.26,reach*.62,"brass",14.43),(reach*.62,.78,reach*.25,"brass",14.44),
                             (reach*.87,.37,reach*.13,"brass",14.44),
                             (.35,.80,reach*.55,"blue" if long else "lemon",14.10),
                             (reach*.55,.43,reach*.21,"glass" if long else "ivory",14.12)):
            part = box(8-w,8+y,z,8+w,8+y+h,z+.67,mat)
            if angle:
                # Ninety-degree rotations are folded into coordinates to keep native model rotations small.
                quadrant = (angle+45)//90
                for _ in range(quadrant):
                    a,b = part["from"],part["to"]
                    part["from"],part["to"]=[16-b[1],a[0],a[2]],[16-a[1],b[0],b[2]]
                residual = angle-90*quadrant
                if residual:
                    turn(part,"z",residual,[8,8,15])
            if mat in ("blue","lemon","glass","ivory"):
                part["light_emission"]=8
            pieces.append(part)
    pieces.extend([turn(box(6.75,6.75,13.70,9.25,9.25,14.37,"brass"),"z",45,[8,8,14]),
                   box(7.25,7.25,13.55,8.75,8.75,14.06,"glass")])
    return pieces


def pyramid(lit):
    p = [box(2,0,2,14,1,14,"wood"),box(2.45,1,2.45,13.55,1.50,13.55,"brass"),
         box(3,1.50,3,13,2.15,13,"scarlet"),box(7.47,2.15,7.47,8.53,13.15,8.53,"wood"),
         box(5.45,5.35,5.45,10.55,5.88,10.55,"brass")]
    for side in (-1,1):
        # Carved triangular frame with a miniature evergreen between the uprights.
        post = box(8+side*2.6-.33,2.16,7.5,8+side*2.6+.33,11.45,8.5,"ginger")
        p.append(turn(post,"z",side*22.5,[8+side*2.6,6.8,8]))
    for y,r in ((5.88,1.58),(7.05,1.16),(8.07,.72)):
        p.append(box(8-r,y,8-r,8+r,y+1.05,8+r,"pine"))
    for dx,dz in ((-4,-4),(4,-4),(-4,4),(4,4)):
        x,z=8+dx,8+dz
        p.extend([box(x-1,2.15,z-1,x+1,2.62,z+1,"brass"),
                  box(x-.58,2.62,z-.58,x+.58,5.9,z+.58,"icing"),
                  box(x-.14,5.9,z-.14,x+.14,6.35,z+.14,"coal")])
        if lit:
            flame=box(x-.35,6.06,z-.35,x+.35,6.86,z+.35,"glass")
            flame["light_emission"]=14
            p.append(flame)
    for side in (-1,1):
        for along_x in (True,False):
            c=8+side*3.2
            blade=(box(c-2.45,12.15,7.05,c+2.45,12.63,8.95,"ivory") if along_x
                   else box(7.05,12.15,c-2.45,8.95,12.63,c+2.45,"ivory"))
            p.append(turn(blade,"x" if along_x else "z",side*22.5,[c if along_x else 8,12.4,8 if along_x else c]))
    p.extend([box(7.14,12.48,7.14,8.86,13.7,8.86,"scarlet"),box(7.57,13.7,7.57,8.43,15.3,8.43,"brass")])
    return p


def soldier(upper, opened):
    if not upper:
        p=[box(2.45,0,3.12,13.55,.85,12.88,"wood"),box(2.65,.85,3.32,13.35,1.3,12.68,"brass")]
        for x in (5.75,10.25):
            p.extend([box(x-1.45,1.3,3.75,x+1.45,2.5,9.75,"coal"),
                      box(x-1.18,2.5,6.05,x+1.18,5.15,9.72,"iron"),
                      box(x-1.26,4.80,5.89,x+1.26,5.35,9.85,"brass"),
                      box(x-1.16,5.35,6.1,x+1.16,9.65,9.68,"blue")])
        p.extend([box(4.5,9.45,5.45,11.5,15.99,10.55,"scarlet"),box(4.32,9.75,5.26,11.68,10.66,10.74,"coal"),
                  box(7.25,9.64,5.05,8.75,10.78,5.47,"brass")])
        for y in (11.75,13.55,15.3):
            p.append(box(5.24,y,5.18,10.76,y+.30,5.50,"ivory"))
            for x in (5.34,10.66):
                p.append(box(x-.28,y-.12,4.93,x+.28,y+.44,5.28,"brass"))
        for x in (3.45,12.55):
            p.extend([box(x-1.01,11.25,6.27,x+1.01,15.99,9.73,"scarlet"),
                      box(x-1.09,10.8,6.19,x+1.09,11.75,9.81,"brass"),
                      box(x-.87,9.06,6.55,x+.87,10.80,9.45,"ivory")])
        return p
    p=[box(4.48,0,5.45,11.52,1.52,10.55,"scarlet"),box(5,1.32,5.28,11,8.25,10.72,"ginger"),
       box(4.75,7.6,5,11.25,8.72,11,"brass"),box(4.82,8.72,5.08,11.18,13.58,10.92,"coal"),
       box(4.53,13.58,4.83,11.47,14.32,11.17,"scarlet"),box(7.37,14.32,7.37,8.63,15.9,8.63,"brass"),
       box(7.28,3.78,4.38,8.72,5.57,5.53,"ginger"),box(7.28,9.1,4.74,8.72,10.78,5.27,"brass"),
       box(6.05,1.36,5.0,9.95,3.30,5.35,"coal")]
    jaw=.08 if opened else .87
    p.extend([box(6.59,jaw,4.72,9.41,jaw+1.25,5.22,"icing"),box(7.1,jaw-.03,4.5,8.9,jaw+.42,5.03,"ivory"),
              box(6.36,2.89,4.78,9.64,3.27,5.36,"icing")])
    for x,side in ((5.92,-1),(10.08,1)):
        p.extend([box(x-.52,5.63,5.07,x+.52,6.43,5.52,"icing"),box(x-.22,5.65,4.92,x+.22,6.38,5.19,"coal"),
                  turn(box(x-.72,6.59,4.89,x+.72,6.91,5.32,"wood"),"z",side*22.5,[x,6.75,5.06]),
                  turn(box(x-.05,3.22,4.61,x+1.72,3.72,5.23,"coal") if side<0 else
                       box(x-1.72,3.22,4.61,x+.05,3.72,5.23,"coal"),"z",-side*22.5,[x,3.48,5.02])])
    for x in (3.45,12.55):
        p.append(box(x-1.24,0,6.02,x+1.24,1.18,9.98,"brass"))
    return p


def bollard():
    p=[box(3.55,0,3.55,12.45,.75,12.45,"iron"),box(5.30,.75,5.30,10.70,5.7,10.7,"wood"),
       box(4.86,4.26,4.86,11.14,5.12,11.14,"iron"),box(4.48,5.12,4.48,11.52,5.85,11.52,"wood"),
       box(4.25,5.85,4.3,11.75,6.46,11.7,"icing"),box(4.44,5.42,4.25,6.68,5.95,4.75,"icing")]
    for y in (1.24,2.13,3.02):
        for i in range(8):
            a=i*pi/4
            x,z=8+2.88*cos(a),8+2.88*sin(a)
            width,depth = (1.24,.55) if i%4==2 else (.55,1.24)
            strand=box(x-width,y,z-depth,x+width,y+.73,z+depth,"ivory" if i%2 else "ginger")
            if i%2:
                turn(strand,"y",45 if i%4==3 else -45,[x,y+.35,z])
            p.append(strand)
    return p


def model(name, pieces, **extra):
    finish_elements(pieces)
    path="jugcraft:block/christmas_railway_enamel"
    write(ASSETS/f"models/block/{name}.json",{"parent":"minecraft:block/block","textures":{"enamel":path,"particle":path},
                                               "elements":pieces,**extra})


def generate():
    variants={}
    def put(name, suffix, pieces, condition=""):
        target=name+suffix
        model(target,pieces)
        for i,d in enumerate(("north","east","south","west")):
            key="facing="+d+(","+condition if condition else "")
            variants.setdefault(name,{})[key]={"model":"jugcraft:block/"+target,"y":90*i}
    for left in (False,True):
        for right in (False,True):
            suffix=("_left" if left else "")+("_right" if right else "")
            put("cranberry_bead_chain",suffix,chain(left,right),f"left={str(left).lower()},right={str(right).lower()}")
    put("harbour_window_star","",window_star())
    put("snow_capped_bollard","",bollard())
    for lit in (False,True):
        put("hearth_candle_pyramid","_lit" if lit else "",pyramid(lit),"lit="+str(lit).lower())
    for upper in (False,True):
        for opened in (False,True):
            half="upper" if upper else "lower"
            put("gatehouse_nutcracker","_"+half+("_open" if opened and upper else ""),soldier(upper,opened),
                f"half={half},open={str(opened).lower()}")
    # Scale the full soldier around its centre for a complete held/inventory silhouette.
    item_parts=soldier(False,False)
    top=soldier(True,False)
    for part in top:
        for point in (part["from"],part["to"]):
            point[1]+=16
        if "rotation" in part:
            part["rotation"]["origin"][1]+=16
    for part in item_parts+top:
        points=[part["from"],part["to"]]
        if "rotation" in part:
            points.append(part["rotation"]["origin"])
        for xyz in points:
            xyz[:]=[4+xyz[0]/2,xyz[1]/2,4+xyz[2]/2]
    model("gatehouse_nutcracker",item_parts+top)
    for name, states in variants.items():
        write(ASSETS/f"blockstates/{name}.json",{"variants":states})
        write(ASSETS/f"items/{name}.json",{"model":{"type":"minecraft:model","model":"jugcraft:block/"+name}})


if __name__=="__main__":
    generate()

