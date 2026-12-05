"""Moving mechanisms for the detailed industrial housings, in sixteenths of a block.

Only the controller renders a drive. Static copies go into the inventory silhouettes.
The ram travels 5.5 px between the bed at 10.25 and the raised shoe at 15.8.
"""
from math import cos, sin, tau
import machine_rotors as mr

IRON, BRASS, LACQUER = "dr_band", "dr_copper_pipe", "dr_red"
BLUE, RUST, HUB = "dr_blue", "dr_rust_pipe", "dr_nut"
CHROME, DARK, COIL = "dp_chrome", "dr_soot", "dr_coil"


def cuboid(lo, hi, paint):
    """Use one whole patch of paint per face. The long press shoe spans several blocks."""
    faces = []
    for axis in range(3):
        a, b = (axis + 1) % 3, (axis + 2) % 3
        for sign in (-1, 1):
            points = []
            for u, v in ((0, 0), (1, 0), (1, 1), (0, 1)):
                p = list(lo if sign < 0 else hi)
                p[a], p[b] = (lo, hi)[u][a], (lo, hi)[v][b]
                points.append(p)
            n = [0., 0., 0.]
            n[axis] = sign
            faces.append(mr.quad(points, [(0, 1), (1, 1), (1, 0), (0, 0)], paint, n))
    return faces


def ram(box):
    # The piston ends stay inside the fixed sleeves even at full extension.
    specs = [((-10, 16.6, 5), (10, 22, 19), LACQUER),
             ((-9.7, 15.8, 5.2), (9.7, 16.6, 18.8), IRON),
             ((-6, 17.4, 4.65), (6, 20.7, 5), DARK),
             ((-5.7, 17.7, 4.54), (5.7, 20.4, 4.65), "dp_hazard")]
    for x in (-6, 6):
        specs.append(((x-1.35, 22, 10.65), (x+1.35, 36, 13.35), CHROME))
    for x in (-8, 8):
        specs.append(((x-.65, 18.3, 4.55), (x+.65, 19.6, 5), HUB))
    return [face for a,b,t in specs for face in cuboid(a,b,t)], [box(*s) for s in specs]


def point(u, v, r, turns):
    return u + r*cos(tau*turns), v + r*sin(tau*turns)


def flywheel(start):
    # A heavy rim and six open spokes. One bright sector is a visible speed reference.
    def at(radius, turn):
        return point(17,14,radius,turn)
    faces = mr.disc("x",start+.1,start+2.9,17,14,2.4,IRON,HUB)
    for i in range(12):
        p = [at(7.35,i/12),at(9,i/12),at(9,(i+1)/12),at(7.35,(i+1)/12)]
        faces += mr.prism("x",start,start+3,p,RUST,BRASS if i==0 else RUST)
    for i in range(6):
        p = [at(2,i/6-.05),at(7.6,i/6-.017),at(7.6,i/6+.017),at(2,i/6+.05)]
        faces += mr.prism("x",start+.7,start+2.3,p,IRON,LACQUER)
    return faces


def winding():
    # A drum, two flanges and brass witness marks. Leave the central wire anchored to the bed.
    q = mr.disc("z",14.65,19.35,-40,11.5,3.55,COIL,RUST)
    for z in (14,19.35):
        q += mr.disc("z",z,z+.65,-40,11.5,4.4,RUST,IRON)
        side = z-.32 if z<15 else z+.65
        q += mr.disc("z",side,side+.32,-40,11.5,1.35,BLUE,HUB,sides=8)
        q += cuboid((-39,11,side+.03),(-36.4,12,side+.29),BRASS)
    return q


def capstan():
    q = mr.disc("y",7.02,11,8,16,7,COIL,RUST)
    q += mr.disc("y",11,12,8,16,7.45,LACQUER,LACQUER)
    q += mr.disc("y",12,14,8,16,2,BLUE,HUB,sides=8)
    q += cuboid((10.1,12,15.5),(14.9,12.24,16.5),BRASS)
    q += cuboid((1.1,12,15.5),(5.9,12.24,16.5),IRON)
    return q


def tumbler():
    # Contiguous courses with a raised drive ring and staggered wear plates. No coplanar end caps.
    courses = [(-26, 1, 11.5, IRON),(-25, 9, 10.7, "dr_dome"),(-16, 1, 11.5, IRON),
               (-15, 4, 10.7, RUST),(-11, 3, 13, IRON),(-8, 6, 10.7, RUST),
               (-2, 1, 11.5, IRON),(-1, 10, 10.7, "dr_dome"),(9, 1, 11.5, IRON)]
    n = 16
    def ring(x, radius, i):
        return (x,*point(17,16,radius,i/n))
    q = []
    uv = [(0,1),(1,1),(1,0),(0,0)]
    for k,(x,length,r,paint) in enumerate(courses):
        for i in range(n):
            angle = tau*(i+.5)/n
            a,b = ring(x,r,i),ring(x,r,i+1)
            c,d = ring(x+length,r,i+1),ring(x+length,r,i)
            marker = (i+(k//3))%8==0 and length>3
            q.append(mr.quad([a,b,c,d],uv,BRASS if marker else paint,(0,cos(angle),sin(angle))))
            if k:
                old = courses[k-1][2]
                q.append(mr.quad([a,b,ring(x,old,i+1),ring(x,old,i)],uv,IRON,
                                 (1 if old>r else -1,0,0)))
            for end,sign in ((-26,-1),(10,1)):
                if x!=end and x+length!=end:
                    continue
                pts = [ring(end,r,i),ring(end,r,i+1),(end,17,16),(end,17,16)]
                q.append(mr.quad(pts,[(.5+(p[1]-17)/(2*r),.5-(p[2]-16)/(2*r)) for p in pts],
                                 "dr_flange",(sign,0,0)))
    return q


def drives(box):
    def part(block,axis,centre,speed,ease,faces,stroke=0):
        return dict(block=block,axis=axis,center=centre,property="lit",speed=speed,ease=ease,always=True,
                    when={"compact":"false"},quads=faces,detailed=True,stroke=stroke)
    return {
        "crusher_wheels":part("crusher","x",(0,17,14),11,14,flywheel(-15.5)+flywheel(12.5)),
        "press_ram":part("metal_press","y",(0,0,0),10,5,ram(box)[0],5.5),
        "supply_reel":part("wire_drawer","z",(-40,11.5,16),-14,9,winding()),
        "takeup":part("wire_drawer","y",(8,0,16),7,9,capstan()),
        "mill_drum":part("pulverizer","x",(0,17,16),3.4,30,tumbler()),
    }
