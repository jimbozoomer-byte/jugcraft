"""Checked upholstery, dining textiles and the window seat from views 6 and 7."""
from home_art import box, color, model, noise, octagon, paint, palette, panel
from home_hall import books

CATALOG = {
    "gingham_settee": ("Red Gingham Settee","red_wool white_wool oak_planks feather feather","axe",1,"sofa"),
    "painted_dining_table": ("Painted Dining Table","oak_slab birch_fence birch_fence white_dye","axe",1,"facing"),
    "striped_runner_table": ("Dining Table with Striped Runner","jugcraft:painted_dining_table red_carpet light_blue_dye","axe",1,"facing"),
    "draped_runner_table": ("Dining Table with Draped Runner End","jugcraft:striped_runner_table string","axe",1,"facing"),
    "pink_check_side_table": ("Pink Check Side Table","oak_slab birch_fence pink_wool white_dye","axe",1,"facing"),
    "divided_tray": ("Divided Tabletop Tray","clay_ball red_dye blue_dye white_dye","pickaxe",1,"facing"),
    "lemon_saucer": ("Lemon Yellow Saucer","clay_ball yellow_dye","pickaxe",2,"facing"),
    "window_bench": ("Open Window Bench","oak_slab oak_slab spruce_planks","axe",1,"facing"),
    "red_window_seat": ("Red Window Seat","jugcraft:window_bench red_wool","axe",1,"facing"),
    "ochre_window_seat": ("Ochre Window Seat","jugcraft:window_bench yellow_wool","axe",1,"facing"),
    "gathered_side_curtain": ("Gathered White Side Curtain","white_wool white_carpet string stick","",2,"facing"),
    "gold_window_fringe": ("Beaded Gold Window Fringe","gold_nugget gold_nugget string yellow_dye","",2,"facing"),
    "red_curtain_pull": ("Red Curtain Pull","string string red_wool gold_nugget","",1,"facing"),
    "floral_plate_ledge": ("Floral Plate Ledge","oak_slab brick white_dye poppy","axe",1,"facing"),
    "tea_tin_ledge": ("Tea Tin Ledge","oak_slab iron_nugget red_dye yellow_dye","axe",1,"facing"),
    "narrow_bookcase": ("Narrow Walnut Bookcase","bookshelf dark_oak_slab stick","axe",1,"facing"),
    "willow_knitting_basket": ("Willow Knitting Basket","wheat string red_wool white_wool stick","axe",1,"facing"),
}


def paintings():
    def checks(p):
        return paint(16,lambda x,y:color(p[(x//3%2)+(y//3%2)]))
    def stripe(x,y):
        d = min(x,31-x)
        if d<1: return color("ebdabe")
        if d<6: return color(("b53d38","d87163","f2d9bc")[(x//2%2)+(y//2%2)])
        if d<8: return color("ffeed8")
        if d==8: return color("7197a4")
        return color("b8d6dc" if (x+y)%4 else "c8e1de")
    return {"red_check":checks(("9e302b","ca6553","efc7ab")),"pink_check":checks(("c97982","e4a0a8","f7d5cc")),
            "runner":paint(32,stripe)}


def settee(part):
    # The two outer arms bookend the seat. Shift each loose cushion away from its arm.
    arm = 0 if part else 13
    x = 15 if part else 1
    out = [box(0,1,1,16,5,15.4,"red_check"),box(0,5,1.2,16,7.23,11.16,"red_check"),
           box(0,5,11.16,16,13.52,15.4,"red_check"),
           box(0,13.52,11.72,16,14.13,14.84,"red_check"),
           box(arm,4.99,.69,arm+3,9.91,11.5,"red_check"),
           box(arm+.35,9.91,1.07,arm+2.65,10.48,11.55,"red_check")]
    for z in (2.2,12.9):
        out.append(box(x-.61,0,z,x+.61,1,z+1.26,"walnut"))
    x = 10.18 if part else 5.82
    tilt = ("x",18,(x,7.23,9.24))
    out += [box(x-3.25,7.38,8.59,x+3.25,13.53,10.03,"linen",turn=tilt),
            box(x-3.02,7.63,8.32,x+3.02,13.28,9.06,"chalk",turn=tilt),
            box(x-2.56,7.99,8.18,x+2.56,12.92,8.32,"cream",turn=tilt)]
    return out


def table(style):
    pink = style=="pink"
    top = "pink_check" if pink else "oak"
    h = 15.78 if style in ("middle","end") else 16
    out = [box(0,14,0,16,h,16,top),box(.74,11.21,.74,15.26,14,15.26,"cream")]
    for x in (1,13.12):
        for z in (1,13.12):
            out += [box(x,0,z,x+1.88,11.21,z+1.88,"chalk"),
                    box(x-.12,.68,z-.12,x+2,1.32,z+2,"cream")]
    if pink:
        for x in (0,15.78):
            out.append(box(x,9.1,0,x+.22,14,16,"pink_check"))
        for z in (0,15.78):
            out.append(box(.22,9.1,z,15.78,14,z+.22,"pink_check"))
    if style in ("middle","end"):
        out.append(box(3.45,h,0,12.55,16,16,panel("cream","up","runner")))
        if style=="end":
            out.append(box(3.45,6.65,-.19,12.55,16,0,panel("cream","north","runner")))
            for i in range(13):
                x = 3.57+i*.69
                out.append(box(x,6.03,-.18,x+.42,6.65,0,"cream"))
    return out


def tray():
    out = [box(2,.0,4,14,.58,12,"cream")]
    for x in (2,5.85,9.7,13.55):
        out.append(box(x,.58,4,x+.45,2,12,"chalk"))
    for x,c in ((2.45,"ruby"),(6.3,"gilt"),(10.15,"cobalt")):
        for z in (4,11.54):
            out.append(box(x,.58,z,x+3.4,2,z+.46,"chalk"))
        out.append(box(x+.13,.58,4.59,x+3.27,1.39,11.41,c))
    return out


def saucer():
    return octagon(8,0,8,2.85,.42,"gilt")+octagon(8,.42,8,3.52,.81,"butter")+octagon(8,1.23,8,2.89,.08,"gilt")


def bench(cushion=None):
    out = [box(0,0,2,16,1.13,16,"walnut"),box(0,1.13,14.82,16,6.23,16,"ebony"),
           box(0,1.13,2,1.32,6.23,14.82,"mahogany"),box(14.68,1.13,2,16,6.23,14.82,"mahogany"),
           box(0,6.23,1.76,16,7.52,16,"oak")]
    if cushion:
        out += [box(.1,7.52,2,15.9,9.52,15.91,cushion),box(.38,9.52,2.3,15.62,9.86,15.61,cushion)]
    return out


def curtain():
    out = [box(0,15.31,14,16,16,16,"oak")]
    for j in range(6):
        width = 15-j*2.16
        y = 15.31-(j+1)*2.19
        out.append(box(8-width/2,y,14.41,8+width/2,y+2.19,15.76,"cream"))
        for i in (-2,-1,0,1,2):
            x = 8+width*i/5
            out.append(box(x-.22,y,14.03,x+.22,y+2.19,14.41,"chalk" if i%2 else "linen"))
    out.append(box(5.81,1.57,13.93,10.19,2.17,15.86,"gilt"))
    out.append(box(5.4,.13,14.25,10.6,1.57,15.7,"cream"))
    return out


def fringe():
    out = [box(0,15.31,14,16,16,16,"walnut")]
    for i,h in enumerate((6.1,3.76,1.81,8.43,4.22,2.23,7.18,3.16)):
        x = i*2+1
        out.append(box(x-.11,h+1.16,14.94,x+.11,15.31,15.16,"bronze"))
        for j in range(int((14-h)/1.62)):
            y = h+1.82+j*1.62
            out.append(box(x-.23,y,14.82,x+.23,y+.51,15.28,"gilt"))
        out.append(box(x-.44,h,14.61,x+.44,h+1.16,15.49,"butter",glow=6))
    return out


def pull():
    return [box(7.79,3.94,14.21,8.21,16,14.62,"coffee"),box(7.31,3.23,13.75,8.69,4.09,15.13,"gilt"),
            box(6.93,.62,13.33,9.07,3.23,15.49,"ruby"),box(6.61,.14,13.04,9.39,.62,15.76,"rose")]


def ledge(plates):
    out = [box(0,0,8,16,1.31,16,"walnut"),box(0,1.31,8,16,1.81,8.63,"oak")]
    if plates:
        for x,r in ((4.12,3.74),(11.76,3.18)):
            y = 1.31+r
            for a,b in ((1,.43),(.83,.74),(.49,.95)):
                out.append(box(x-r*a,y-r*b,11.9,x+r*a,y+r*b,12.54,"cream"))
            for dx,dy in ((.7,0),(-.7,0),(0,.7),(0,-.7)):
                out.append(box(x+dx-.29,y+dy-.29,11.71,x+dx+.29,y+dy+.29,11.9,"rose"))
            out.append(box(x-.24,y-.24,11.67,x+.24,y+.24,11.9,"gilt"))
            for dx in (-1,1):
                out.append(box(x+dx-.22,y-1.46,11.7,x+dx+.22,y-.94,11.9,"leaf"))
    else:
        for i,x in enumerate((2.84,7.84,12.84)):
            mat = "ruby" if i<2 else "gilt"
            out += [box(x-2,1.31,9.52,x+2,6.57,14.19,mat),box(x-2.06,6.57,9.46,x+2.06,7.1,14.25,"bronze"),
                    box(x-1.14,2.92,9.39,x+1.14,5.14,9.52,"cream"),box(x-.51,3.53,9.28,x+.51,4.52,9.39,mat)]
    return out


def bookcase():
    out = [box(0,0,1,1.1,16,16,"ebony"),box(14.9,0,1,16,16,16,"ebony"),box(1.1,0,15,14.9,16,16,"walnut")]
    for y in (0,7.45):
        out += [box(1.1,y,1,14.9,y+.93,15,"walnut")]+books(2.15,y+.93,4)
    out.append(box(1.1,15.21,1,14.9,16,15,"walnut"))
    return out


def knitting():
    out = octagon(8,0,8,4.3,.61,"willow_dark")+octagon(8,.61,8,4.91,3.34,"willow")
    out += octagon(8,3.95,8,5.1,.46,"reed")+octagon(8,4.41,8,4.62,.11,"coffee")
    for x,z,mat in ((6.42,6.7,"cream"),(9.85,7.32,"wine"),(7.83,9.7,"gilt")):
        out += octagon(x,4.52,z,1.61,2.1,mat)+octagon(x,6.62,z,1.09,.55,mat)
    for angle in (-22.5,22.5):
        tilt = ("z",angle,(8,5,9.7))
        out += [box(7.85,5,9.55,8.15,12.31,9.85,"honey",turn=tilt),
                box(7.69,12.31,9.39,8.31,12.93,10.01,"bronze",turn=tilt)]
    return out


def models():
    return {name:model(parts,mat) for name,parts,mat in (
        ("gingham_settee_0",settee(0),"red_check"),("gingham_settee_1",settee(1),"red_check"),
        ("painted_dining_table",table("plain"),"oak"),("striped_runner_table",table("middle"),"runner"),
        ("draped_runner_table",table("end"),"runner"),("pink_check_side_table",table("pink"),"pink_check"),
        ("divided_tray",tray(),"cream"),("lemon_saucer",saucer(),"butter"),
        ("window_bench",bench(),"oak"),("red_window_seat",bench("ruby"),"ruby"),("ochre_window_seat",bench("gilt"),"gilt"),
        ("gathered_side_curtain",curtain(),"cream"),("gold_window_fringe",fringe(),"gilt"),
        ("red_curtain_pull",pull(),"ruby"),("floral_plate_ledge",ledge(True),"cream"),
        ("tea_tin_ledge",ledge(False),"walnut"),("narrow_bookcase",bookcase(),"walnut"),
        ("willow_knitting_basket",knitting(),"willow"))}
