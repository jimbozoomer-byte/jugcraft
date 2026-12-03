"""Entry hall joinery, textiles and mantel miniatures from views 2, 4, 5 and 7."""
from math import hypot
from PIL import Image, ImageDraw

from home_art import box, color, model, noise, octagon, paint, palette, panel, stamp


def paintings():
    def parquet(x,y):
        # Planks are four times as long as they are wide. A diagonal band
        # turns at each short end. Both axes repeat after eight plank widths.
        i,j = x//4,y//4
        d = (i+j)%8
        if d < 4:
            u,v = d*4+x%4,y%4
            seed = noise((i-d)%8,j)
        else:
            u,v = (d-4)*4+y%4,x%4
            seed = noise(i,(j-d+4)%8)
        p = palette("honey" if seed>41 else "oak")
        if v==0 or u==0: return p[0]
        return p[1+(noise(u//5,v,seed)+seed//2)//40]
    def check(x,y):
        return color(("fff1cf","f4d99e","eac477")[((x//4)%2)+((y//4)%2)])
    def brocade(x,y):
        a,b = abs(x-15.5),abs(y-15.5)
        p = "linen" if (x+y)%4 else "cream"
        if a+b<8.6 and (a+b>3.5 or a+b<2.1):
            p = "iron"
        if (a<2 and b>8) or (b<1.1 and a<11):
            p = "coffee"
        if (abs(a-6)+abs(b-10)<2.1 or abs(a-12)+abs(b-12)<1.5
                or (b>=13 and abs(a-8)<b-12)):
            p = "ebony"
        return palette(p)[1+(x+2*y)%3]
    face = Image.new("RGB",(32,32),"#f4e6c4")
    draw = ImageDraw.Draw(face)
    for x,y in ((16,3),(22,5),(27,10),(29,16),(27,22),(22,27),(16,29),(10,27),(5,22),(3,16),(5,10),(10,5)):
        draw.rectangle((x-1,y-1,x,y),fill="#a7793d")
    draw.line([(9,11),(16,16),(24,7)],fill="#483027",width=2)
    draw.rectangle((15,15,17,17),fill="#bb8041")
    glass = Image.new("RGBA",(16,16))
    draw = ImageDraw.Draw(glass)
    draw.line([(2,5),(5,2)],fill="#eae2cb")
    draw.line([(2,8),(3,7)],fill="#f5edd9")
    return {"door_glints":glass,"parquet":paint(32,parquet),"gingham":paint(16,check),
            "tapestry":paint(32,brocade),"clock_face":face}


def frame(x,y,z,X,Y,Z,w,mat):
    return [box(x,y,z,X,y+w,Z,mat),box(x,Y-w,z,X,Y,Z,mat),
            box(x,y+w,z,x+w,Y-w,Z,mat),box(X-w,y+w,z,X,Y-w,Z,mat)]


def wall():
    pieces = [box(0,0,.85,16,16,16,"cream")]
    pieces += frame(1,1,.26,15,15,.85,.65,"chalk")
    pieces += frame(1.65,1.65,.53,14.35,14.35,.85,.28,"linen")
    return pieces


def casing():
    return [box(0,0,1.4,16,16,16,"cream"),box(0,0,0,1.3,16,1.4,"chalk"),
            box(1.3,0,.65,2.25,16,1.4,"linen"),box(2.25,0,.42,3,16,1.4,"chalk"),
            box(14.8,0,.18,16,16,1.4,"chalk")]


def valance():
    out = [box(0,15,13.3,16,16,16,"honey"),box(0,7,14.2,16,15,15.35,"gingham")]
    for x in (0,8):
        out += [box(x,6.5,14,x+8,7.45,15.6,"cream"),box(x+1,5.9,14,x+7,6.5,15.6,"chalk"),
                box(x+2.5,5.45,14,x+5.5,5.9,15.6,"cream"),
                box(x+.5,7.45,13.93,x+1.5,15,14.2,"gingham")]
    return out


def hanging():
    out = [box(2,2,15,14,12.6,15.9,panel("linen","north","tapestry")),
           box(1.4,12.6,14.85,14.6,13.1,16,"walnut"),
           box(7.6,15.25,14.86,8.4,16,16,"bronze")]
    for i in range(6):
        for x in (2+i,13-i):
            out.append(box(x,12.91+i*.49,15.15,x+1,13.36+i*.49,15.56,"coffee"))
    for i in range(16):
        x = 2.14+i*.75
        out.append(box(x,.68+i%3*.22,15.16,x+.44,2,15.6,"linen" if i%2 else "cream"))
    return out


def clock():
    out = []
    # A stepped bezel and a second thin gold lip surround the painted dial.
    for z,r,mat in ((14,7.4,"mahogany"),(13.47,6.94,"gilt"),(13.14,6.31,"bronze"),(13.02,5.96,"cream")):
        for row in range(-7,8):
            if abs(row)>=r: continue
            w = round((r*r-row*row)**.5*2)/2
            part = box(8-w,7.5+row,z,8+w,8.5+row,z+({14:2,13.47:.53,13.14:.33,13.02:.12}[z]),mat)
            if mat=="cream":
                part["faces"]["north"] = {"texture":"#clock_face",
                    "uv":[8-w*1.25,8-(row+.5)*1.25,8+w*1.25,8-(row-.5)*1.25]}
            out.append(part)
    return out


def mantel():
    out = [box(0,0,2.1,16,13.4,16,"mahogany"),box(0,13.4,1,16,14.3,16,"walnut"),
           box(0,14.3,0,16,16,16,"mahogany")]
    for x in (0,8):
        out += frame(x+.24,5.2,1.56,x+7.76,12.7,2.1,.61,"oak")
        out += frame(x+.85,5.81,1.83,x+7.15,12.09,2.1,.27,"walnut")
    out += [box(0,4.1,1.36,16,4.82,2.1,"oak"),box(0,.1,1.54,16,.8,2.1,"walnut")]
    return out


def houses():
    out = [box(.65,0,5.7,15.35,.53,10.3,"walnut")]
    for x,w,h,paintwork,roof in ((1,4,4.25,"clay","walnut"),(5.35,5.25,5.85,"cream","coffee"),(10.95,4,4.8,"jade","wine")):
        out.append(box(x,.53,6,x+w,h,10,paintwork))
        for j in range(3):
            margin = -.21+j*w/6
            out.append(box(x+margin,h+j*.63,5.74,x+w-margin,h+(j+1)*.63,10.26,roof))
        out.append(box(x+w/2-.46,.53,5.8,x+w/2+.46,2.18,6,"walnut"))
        for dx in (.52,w-1.28):
            for y in (1.32,h-1.55):
                out += [box(x+dx,y,5.87,x+dx+.75,y+.9,6,"ebony"),
                        box(x+dx+.13,y+.14,5.82,x+dx+.62,y+.76,5.87,"butter")]
    return out


def tower():
    out = [box(5,0,5,11,.66,11,"walnut"),box(6,.66,6,10,6,10,"ebony"),
           box(5.6,6,5.6,10.4,6.55,10.4,"iron"),box(6.7,6.55,6.7,9.3,10.5,9.3,"walnut"),
           box(6.25,10.5,6.25,9.75,11.05,9.75,"iron"),box(7,11.05,7,9,12.8,9,"ebony"),
           box(7.58,12.8,7.58,8.42,15.18,8.42,"bronze")]
    for x in (6.5,8.7):
        for y in (1.5,3.7):
            out.append(box(x,y,5.94,x+.71,y+1.16,6,"bronze"))
    for y in (7.25,8.83):
        out.append(box(7.57,y,6.61,8.43,y+.9,6.7,"gilt"))
    return out


def foliage(x,y,z,r):
    out = octagon(x,y,z,r,r*1.2,"pine")
    for dx,dy,dz,w,mat in ((-.49,.72,-.37,.43,"leaf"),(.38,.58,.4,.56,"pine"),
                            (.48,.24,-.58,.4,"leaf"),(-.29,.13,.69,.4,"leaf"),(.13,1.1,0,.54,"leaf")):
        a,b,c = x+dx*r,y+dy*r,z+dz*r
        out.append(box(a-w*r,b,c-w*r,a+w*r,b+.57*r,c+w*r,mat))
    return out


def planting(kind):
    if kind=="vase":
        out = octagon(8,0,8,2,.65,"jade")+octagon(8,.65,8,2.55,3.6,"jade")
        out += octagon(8,4.25,8,1.47,2.4,"jade")+octagon(8,6.65,8,1.84,.59,"jade")
        out += foliage(8,7.24,8,3.45)
        for x,z,h in ((5.6,5.37,4),(9.77,5.61,2.2),(11.02,8,5.2)):
            out += [box(x,h,z,x+.43,8.22,z+.45,"pine")]
            for j in range(3):
                a = x-.7 if j%2 else x+.1
                out.append(box(a,h+j*1.25,z-.19,a+1.15,h+j*1.25+.91,z+.32,"leaf"))
        return out
    out = octagon(8,0,8,3.55,4,"clay")+octagon(8,4,8,4.02,1.26,"clay")
    out += octagon(8,5.26,8,3.51,.09,"coffee")
    out.append(box(7.39,5.35,7.39,8.61,9.6,8.61,"walnut"))
    if kind=="topiary":
        out += foliage(8,8.4,8,3.34)+foliage(8,11.34,8,2.54)
    else:
        out += foliage(8,7.18,8,5.11)
    return out


def radiator():
    out = [box(0,3.15,12.7,16,4.55,14.23,"linen"),box(0,12.03,12.7,16,13.45,14.23,"linen")]
    for i in range(7):
        x = .34+i*2.24
        out += [box(x,2.16,11.52,x+1.62,14.15,15.6,"cream"),
                box(x+.18,14.15,11.86,x+1.44,14.65,15.26,"chalk"),
                box(x+.28,1.75,11.85,x+1.34,2.16,15.24,"linen")]
        if i in (0,6):
            out.append(box(x+.31,0,12.65,x+1.31,1.75,14.69,"cream"))
    return out


def door(style,top,left):
    # Facing north, closed. A left hinge sits at low X. Handles appear on both sides.
    wood = "chalk" if style=="filigree" else "walnut"
    trim = {"filigree":"cream","entry":"mahogany","light":"coffee","solid":"mahogany"}[style]
    out = [box(0,0,13,1.75,16,16,wood),box(14.25,0,13,16,16,16,wood)]
    def rail(y,Y):
        out.append(box(1.75,y,13,14.25,Y,16,wood))
    def inset(y,Y):
        out.append(box(1.75,y,13.45,14.25,Y,15.55,wood))
        for z in (13.11,15.55):
            out.extend(frame(2.28,y+.55,z,13.72,Y-.55,z+.34,.6,trim))
    def pane(y,Y,nx,ny):
        for i in range(1,nx):
            x = 1.75+12.5*i/nx
            out.append(box(x-.28,y,13.77,x+.28,Y,15.23,wood))
        for j in range(1,ny):
            v = y+(Y-y)*j/ny
            out.append(box(1.75,v-.29,13.89,14.25,v+.29,15.11,wood))
        # A few bevel glints leave the lights see-through even on fast graphics.
        for i in range(nx):
            for j in range(ny):
                x = 1.75+12.5*i/nx
                v = y+(Y-y)*j/ny
                out.append(box(x,v,14.45,x+12.5/nx,v+(Y-y)/ny,14.55,
                               {"north":"door_glints!","south":"door_glints!"}))
    if style=="solid":
        rail(0,1.35)
        rail(14.65,16)
        out.append(box(1.75,1.35,13.39,14.25,14.65,15.61,"walnut"))
        for x in (2.54,8.47):
            for z in (13.07,15.61):
                out += frame(x,2.1,z,x+4.98,13.9,z+.32,.54,"mahogany")
        if not top:
            x = 15 if left else 1
            for z in (12.39,16):
                out.append(box(x-.49,13.15,z,x+.49,14.6,z+.61,"bronze"))
                a = x-2.83 if left else x-.14
                out.append(box(a,13.77,z-.03,a+2.97,14.18,z+.64,"gilt"))
        return out
    if top:
        rail(14.4,16)
        if style=="entry":
            inset(0,6.1)
            rail(6.1,7.3)
            pane(7.3,14.4,3,2)
        else:
            pane(0,14.4,2,2 if style=="light" else 1)
    else:
        rail(0,1.35)
        if style=="entry":
            inset(1.35,16)
            for x in (5.6,10.4):
                out.append(box(x,1.35,13.37,x+.42,16,15.63,trim))
        else:
            inset(1.35,8.12)
            rail(8.12,9.1)
            pane(9.1,16,2,1)
        x = 15.12 if left else .88
        for z in (12.32,16):
            out.append(box(x-.31,10.5,z,x+.31,15.45,z+.68,"gilt" if style!="light" else "iron"))
    if style=="filigree":
        y0,Y = (0,14.4) if top else (9.1,16)
        for x in (3.45,6.3,9.7,12.55):
            out.append(box(x-.13,y0,14.28,x+.13,Y,14.72,"cream"))
        for y in ((2.2,9.9) if top else (11.6,)):
            for x in (4.88,11.12):
                for dx,dy,angle in ((-.66,.66,-45),(.66,.66,45),(-.66,-.66,45),(.66,-.66,-45)):
                    a,b = x+dx,y+dy
                    out.append(box(a-.15,b-.98,14.06,a+.15,b+.98,14.94,"chalk",turn=("z",angle,(a,b,14.5))))
    return out


DOORS = {"divided_light_door":"light","paneled_entry_door":"entry","ivory_filigree_door":"filigree","brass_lever_door":"solid"}


def models():
    out = {"herringbone_parquet":model([box(0,0,0,16,16,16,"parquet",cull=True)],"honey")}
    for name,parts,mat in (("cream_wall_panel",wall(),"cream"),("cream_door_casing",casing(),"cream"),
                           ("gingham_valance",valance(),"gingham"),("woven_diamond_hanging",hanging(),"linen"),
                           ("gilt_hall_clock",clock(),"gilt"),("carved_mantel",mantel(),"mahogany"),
                           ("mantel_houses",houses(),"clay"),("mantel_tower",tower(),"ebony"),
                           ("trailing_jade_vase",planting("vase"),"jade"),("white_iron_radiator",radiator(),"cream"),
                           ("potted_topiary",planting("topiary"),"leaf"),("potted_hall_shrub",planting("shrub"),"leaf")):
        out[name] = model(parts,mat)
    for name,style in DOORS.items():
        for top in (False,True):
            for left in (False,True):
                out[name+("_upper" if top else "_lower")+("_left" if left else "_right")] = model(
                    door(style,top,left),"cream" if style=="filigree" else "walnut")
    return out
