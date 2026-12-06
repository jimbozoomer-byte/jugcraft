"""Fireside pieces from views 1 and 4. The bell is hollow all the way to the elbow."""
from math import atan2, cos, hypot

import connected_driver_rug as rugs
from home_art import box, color, model, noise, octagon, paint, palette, panel, stamp


def bell(radius, bore, front, back, metal):
    # Cut the same ten flutes through successive rings. Each front samples the
    # same radial painting. The shell can be seen from the side and underneath.
    spans = {}
    for row in range(28):
        runs = []
        for col in range(28):
            u,v = (col-13.5)/2, (row-13.5)/2
            flute = 1+.044*cos(10*atan2(u,v))
            if bore*flute <= hypot(u,v) <= radius*flute:
                if runs and runs[-1][1] == col:
                    runs[-1][1] += 1
                else:
                    runs.append([col,col+1])
        for a,b in runs:
            key = (a,b)
            if key in spans and spans[key][-1][1] == row:
                spans[key][-1][1] += 1
            else:
                spans.setdefault(key,[]).append([row,row+1])
    for (a,b), intervals in spans.items():
        for lo,hi in intervals:
            part = box(1+a/2,1+lo/2,front,1+b/2,1+hi/2,back,metal,turn=("x",22.5,(8,8,12)))
            part["faces"]["north"] = {"texture":"#horn", "uv":[round((28-i)*16/28,4) for i in (b,hi,a,lo)]}
            # Carry the painted ribs down the inner walls of each step. Matching
            # the edge colors prevents bright checkerboarding inside the throat.
            u,v,U,V = part["faces"]["north"]["uv"]
            for side,uv in (("up",[u,v,U,v+.18]),("down",[u,V-.18,U,V]),
                            ("west",[U-.18,v,U,V]),("east",[u,v,u+.18,V])):
                part["faces"][side] = {"texture":"#horn","uv":uv}
            part["shade"] = False
            yield part


def gramophone(playing):
    parts = [box(1,0,2,15,.65,15,"ebony"),box(.6,.65,1.6,15.4,1.2,15.4,"mahogany"),
             box(1,1.2,2,15,3.2,15,"walnut"),box(.6,3.2,1.6,15.4,3.72,15.4,"ebony"),
             box(1,3.72,2,15,3.9,15,"wine"),
             box(5.8,1.55,1.76,10.2,2.85,2,"gilt"),box(6.45,1.89,1.6,9.55,2.51,1.76,"bronze")]
    for x in (1,14):
        for z in (2,14):
            parts.append(box(x-.1,1.2,z-.1,x+1.1,3.2,z+1.1,"bronze"))
            parts.append(box(x-.37,3.2,z-.37,x+1.37,3.94,z+1.37,"gilt"))
    parts += octagon(8,3.9,6.9,4.35,.19,"iron")
    if playing:
        parts += octagon(8,4.09,6.9,4.12,.17,"coal")
        parts += octagon(8,4.26,6.9,1.23,.08,"ruby")
    parts += [box(7.78,4.08,6.68,8.22,4.51,7.12,"gilt"),
              box(11.9,3.9,11.85,14,4.46,13.95,"bronze"),
              box(12.34,4.46,12.24,13.56,7.65,13.56,"gilt"),
              box(11.9,6.91,12.21,13.44,8.4,13.59,"gilt"),
              box(8,7.29,12.28,11.9,8.51,13.52,"gilt"),
              box(7.27,7.23,11.65,8.75,8.62,13.56,"bronze"),
              box(12.68,4.67,7.5,13.22,5.14,12.4,"gilt"),
              box(10.64,4.65,7.26,13.22,5.15,7.8,"butter"),
              box(10.28,4.31,7.1,11.13,4.68,8.01,"bronze")]
    rings = [(1.14,0,10,12.32,"bronze"),(1.58,.82,8,10,"bronze"),
             (2.23,1.28,6.6,8,"gilt"),(3.04,1.96,5.55,6.6,"gilt"),
             (4.25,2.75,4.65,5.55,"gilt"),(5.51,3.95,4,4.65,"butter"),
             (6.59,5.12,3.48,4,"butter")]
    for args in rings:
        parts.extend(bell(*args))
    return parts


def pouf():
    parts = octagon(8,0,8,6.65,.6,"coffee",2.15)
    parts += octagon(8,.6,8,7.25,1.2,"willow_dark",2.4)
    parts += octagon(8,1.8,8,7.5,4.55,"willow",2.5)
    parts += octagon(8,6.35,8,7.6,.54,"reed",2.55)
    parts += octagon(8,6.89,8,7.25,.61,{"*":"willow","up":"braid"},2.45)
    return parts


def screen():
    # Open iron scrolls with real negative space, a slim rail and two splayed feet.
    out = [box(0,.75,7,16,1.45,9,"iron"),box(0,14.75,7,16,15.5,9,"iron"),
           box(0,1.45,7.35,1,14.75,8.65,"iron"),box(15,1.45,7.35,16,14.75,8.65,"iron"),
           box(1,7.82,7.43,15,8.18,8.57,"iron")]
    # Paired spirals meet at the middle rail.
    scroll = ["....####......","...##..##.....","...#....#....#","...#.##.#...##",
              "...###..#..##.",".......##.##..","......##.##...","##...##.##....",
              ".#####.##..##.","......##..#.#.",".....##...###.","....##.....##.",
              "...##....###.."]
    ornament = [s+s[::-1] for s in scroll]
    for top,lines in ((14.75,ornament),(7.82,ornament[::-1])):
        out += list(stamp(lines,15,top,7.73,.5,.54,{"#":"iron"}))
    for x in (1,14):
        out += [box(x-.38,0,5.9,x+1.38,.75,10.1,"iron"),
                box(x-.4,15.5,7.55,x+.47,16,8.45,"bronze")]
    for p in out:
        for key in ("from","to"):
            p[key][2] += 5.8
    return out


def hearth(lit):
    brick = "mc_bricks"
    out = [box(0,0,0,16,2,16,brick),box(0,2,0,16,4,2,brick),
           box(0,2,14,16,4,16,brick),box(0,2,2,2,4,14,brick),box(14,2,2,16,4,14,brick),
           box(2,2,2,14,2.35,14,"embers" if lit else "coal")]
    for z in (4,9.4):
        out.append(box(3,2.35,z,13,4,z+2.55,panel("coal","east","walnut")))
    for x in (5,10):
        out.append(box(x,4,3.7,x+1.5,5.18,12.2,"ebony"))
    if lit:
        for angle in (-45,45):
            out.append(box(1.6,3.25,7.97,14.4,14.85,8.03,{"north":"mc_fire_0!","south":"mc_fire_0!"},
                           turn=("y",angle,(8,3,8)),glow=15))
    return out


def countertop():
    return [box(0,0,0,16,.5,16,"mahogany"),box(0,.5,0,16,2,16,"oak")]


def cabinet(drawers, opened):
    out = [box(.35,0,2,15.65,1.3,16,"linen"),box(0,1.3,1,16,14,16,"cream"),
           box(0,14,0,16,14.5,16,"mahogany"),box(0,14.5,0,16,16,16,"oak")]
    if drawers:
        for i in range(3):
            y = 1.6+i*4.1
            z = -3.5 if opened and i==2 else .46
            if z < 0:
                out += [box(1,y,.92+z,15,y+.6,1,"honey"),box(1,y+.6,.92+z,1.6,y+3.4,1,"oak"),
                        box(14.4,y+.6,.92+z,15,y+3.4,1,"oak")]
            out += [box(.4,y,z,15.6,y+3.86,min(1,z+1),"chalk"),
                    box(6.25,y+1.58,z-.46,9.75,y+2.22,z,"iron")]
    elif opened:
        out.append(box(.6,1.8,.91,15.4,13.55,1,"ebony"))
        out.append(box(.6,7.35,.62,15.4,7.88,.91,"honey"))
        for x in (.2,15.1):
            out += [box(x,1.65,-6.45,x+.7,13.65,.9,"chalk"),
                    box(x-.25,8,-5.9,x+.95,9.18,-4.95,"iron")]
    else:
        for x in (.23,8.11):
            out.append(box(x,1.65,.38,x+7.66,13.65,1,panel("chalk","north","door_inset")))
        for x in (6,9):
            out.append(box(x,8,0,x+1,9.18,.38,"iron"))
    return out


def paintings():
    def horn(x,y):
        u,v = x-15.5,y-15.5
        r = hypot(u,v) / (1+.044*cos(10*atan2(u,v)))
        ridge = cos(10*atan2(u,v))
        step = r + (3.6*ridge if r < 12.5 else .55*ridge) - v*.035
        colors = "362021 512821 71361b 985224 b7742c d58b2f efaa44 f2bf59 f6cc70 ffdb87 ffe59c fff0b5".split()
        return color(colors[min(11,max(0,int(step*.77)))])
    def weave(x,y,dark=False):
        p = palette("coffee" if dark else "reed")
        if (x//3+y//3)%2:
            x,y = y,x
        return p[min(4,(1,3,2)[x%3]+(noise(x//3,y//3)%2)-(y%3==0))]
    def tile(x,y):
        d = min(x,31-x,y,31-y)
        if d==0: return color("b89c7f")
        if d==1: return color("924f37" if x==1 or y==1 else "d38a5b")
        return palette("clay")[1+(noise(x//6,y//6)+noise(x,y))//84]
    def inset(x,y):
        d = min(x,15-x,y//2,(31-y)//2)
        return color(("eee4cf","cfc0a6","fff7e9","f5ead4")[min(d,3)])
    art = {"horn":paint(32,horn),"willow":paint(32,weave),"willow_dark":paint(32,lambda x,y:weave(x,y,True)),
           "braid":paint(32,lambda x,y:weave(x+y//3,y-x//3)), "tile":paint(32,tile),
           "door_inset":paint(32,lambda x,y:inset(x//2,y)),
           "embers":paint(16,lambda x,y:color(("e88028" if noise(x,y)>81 else "912c16") if noise(x//2,y//2)>44 else "372324"))}
    for kind in rugs.PATCHES:
        def rug(x,y):
            a,b = min(x,31-x),min(y,31-y)
            if (kind in ("outer","edge_x") and a<2) or (kind in ("outer","edge_z") and b<2) or (kind=="inner" and max(a,b)<2):
                return color("f1d4ae" if (x+y)%3 else "dfb899")
            dot = hypot(x-15.5,y-15.5)<5.2
            return palette("cream" if dot else "rose")[2+(noise(x,y)//90)]
        art["rug_"+kind] = paint(32,rug)
    return art


def models():
    out = {"parlor_gramophone":model(gramophone(False),"walnut",gui=.59),
           "parlor_gramophone_playing":model(gramophone(True),"walnut",gui=.59),
           "woven_fireside_pouf":model(pouf(),"willow"),"iron_scroll_screen":model(screen(),"iron"),
           "brick_firebox":model(hearth(False),"clay"),"brick_firebox_lit":model(hearth(True),"clay"),
           "oak_countertop":model(countertop(),"oak"),"grouted_terracotta":model([box(0,0,0,16,16,16,"tile",cull=True)],"tile")}
    for drawers,name in ((False,"cream_base_cabinet"),(True,"cream_kitchen_drawers")):
        for opened,suffix in ((False,""),(True,"_open")):
            out[name+suffix] = model(cabinet(drawers,opened),"cream")
    def collect(name, parts, particle):
        out[name] = model(parts,"rose")
    def textile(*args):
        return box(*args[:-1],{"lacquer":"rose","ivory":"cream"}[args[-1]])
    rugs.quarters(collect,textile)
    out["coral_dot_rug"] = model([part for q in ("nw","ne","se","sw")
                                 for part in out["rug_"+q+"_outer"]["elements"]],"rose")
    return out
