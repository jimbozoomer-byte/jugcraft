"""Two decorated firs. Coordinates are relative to the trunk at floor level."""
from math import cos, sin, tau
from blush_art import HEART, STAR, bar, bow, cut, disk, parcel, ring

# Each tier has a drooping skirt, a ridge of snow and a narrowing crown.
ROOM = [(6.8,10,8),(13.6,8.65,8),(20.4,7,8),(27.2,5.2,8),(34,3.25,6)]
GRAND = [(11,20.6,13),(21,19,13),(31,16.7,13),(41,14,13),
         (51,11.5,13),(61,8.3,12),(70,5.7,12)]


def cells(grand):
    # Serialized part numbers match BlushFir.Layout. The root must always be zero.
    r = (-1,0,1) if grand else (0,)
    return [(0,0,0)] + [(x,y,z) for y in range(6 if grand else 3) for z in r for x in r
                       if (x,y,z)!=(0,0,0) and (y<3 or y==3 and not x*z or not (x or z))]


def turn(parts, quarter):
    for p in parts:
        for _ in range(quarter):
            a,b = p["from"],p["to"]
            a[0],a[2],b[0],b[2] = -b[2],a[0],-a[2],b[0]
            f = p["faces"]
            f["north"],f["east"],f["south"],f["west"] = f["west"],f["north"],f["east"],f["south"]
    return parts


def foot(grand):
    if not grand:
        p = disk(0,0,0,6.25,.7,"gilt")+disk(0,.7,0,6.56,4.35,"satin")
        p += disk(0,5.05,0,6.94,.69,"butter")+disk(0,5.74,0,2.24,2,"coffee")
        return p+bow(0,4.21,-6.67,1.38)
    p = disk(0,0,0,20,.54,"pearl")+disk(0,.54,0,19,.27,"berry")+disk(0,.81,0,18,.19,"satin")
    p += [bar(x,.25,z,2.15,.36,2.15,"pearl") for x,z in ring(32,19.65)]
    p += disk(0,1,0,4.4,11,"walnut")
    for x,z,w,h,m,r in [(-10,-12,8,6,"pearl","berry"),(0,-14,7,4,"berry","butter"),
                         (10,-12,8,7,"lilac","pearl"),(-14,1,7,5,"satin","gilt"),
                         (14,1,6,6,"jade","berry"),(-7,13,8,6,"berry","pearl"),(6,14,7,5,"pearl","satin")]:
        p += parcel(x,1,z,w,h,w*.82,m,r)
    return p


def topper(grand):
    if not grand:
        return [bar(0,39,0,1.4,5,1.4,"gilt")] + bow(0,44.96,0,2.22)
    p = [bar(0,81,0,1.5,7,1.5,"gilt")]
    p += cut(STAR,0,96,0,1.77,2.55,a="gilt",b="butter")
    return p+bow(0,81,-2,2.13)


def tier(y,r,h,k,grand):
    # The stepped boughs overlap vertically. Alternate the direction of the
    # trailing sprays and the trim so there are no vertical rows of ornaments.
    p,lights = [],[]
    for base,height,width,mat in ((0,.27,.94,"sprig!"),(.27,.27,.91,"flock!"),
                                  (.54,.25,.78,"flock!"),(.79,.21,.58,"sprig!")):
        p += disk(0,y+base*h,0,r*width,h*height,mat)
    n = 16 if r>12 else 12 if r>6 else 8
    u = min(r*.26,1.7 if grand else 1)
    for i,(x,z) in enumerate(ring(n,r*.91,k*.39)):
        w = r*(.29 if n==16 else .37)
        dip = u*(.48+(i*7+k)%4*.48)
        rise = h*(.31+.09*((i+k)%3))
        p += [bar(x,y-dip,z,w,rise+dip,w,"sprig!" if i%3 else "flock!"),
              bar(x*.96,y+rise,z*.96,w*.91,.56*u,w*.91,"frost!"),
              bar(x*1.12,y-dip-.63*u,z*1.12,w*.62,rise*.68+dip,w*.62,"flock!"),
              bar(x*1.21,y-dip-1.04*u,z*1.21,w*.34,1.66*u,w*.34,"sprig!")]
    # Pearl loops follow the stepped contour. A light sits between each
    # pair of baubles, just above the lowest point of the strand.
    count = n*4
    for i,(x,z) in enumerate(ring(count,1,k*2)):
        a = tau*i/8
        v = .39+.19*cos(a)
        d = min(.99/max(abs(x),abs(z)),1.55/(abs(x)+abs(z)))
        d = r*d*(1.01 if v<.54 else .88)+.41*u
        p += [bar(x*d,y+h*v,z*d,1.01*u,.87*u,1.01*u,"pearl")]
    for i,(x,z) in enumerate(ring(n,1,k*.5)):
        d = r*min(1.02/max(abs(x),abs(z)),1.59/(abs(x)+abs(z)))+.47*u
        x,z = x*d,z*d
        if i%2:
            lights += [bar(x,y+.24*h,z,1.19*u,1.19*u,1.19*u,"lamp")]
        else:
            if min(abs(x),abs(z))<u and k<(6 if grand else 4):
                continue
            m = ("berry","butter","pearl","lilac")[(k+i//2)%4]
            p += [bar(x,y+.05*h,z,2*u,2*u,2*u,m)]
            p += [bar(x,y+.05*h+2*u,z,.83*u,.63*u,.83*u,"gilt"),
                  bar(x*1.045,y+.05*h+1.29*u,z*1.045,1.32*u,.35*u,1.32*u,"pearl")]
    if k<(6 if grand else 4):
        for j in range(4):
            if (k+j)%2:
                p += turn(cut(HEART,0,y+.77*h,-r*1.065,.49*u,.82*u,a="berry"),j)
            else:
                p += turn(bow(0,y+.59*h,-r*1.065,1.13*u),j)
    return p,lights


def tree(grand):
    body,lights = foot(grand)+topper(grand),[]
    for k,(y,r,h) in enumerate(GRAND if grand else ROOM):
        branch,bulbs = tier(y,r,h,k,grand)
        body.extend(branch)
        lights.extend(bulbs)
    return body,lights


def inventory(grand):
    # At hotbar scale use fewer, larger ornaments. No need to bake hundreds
    # of subpixel needles, gift ribbons and individual pearls into every item.
    if grand:
        p = disk(8,.1,8,3.86,.25,"pearl")
        for x,m in ((5.4,"berry"),(8,"lilac"),(10.6,"satin")):
            p += [bar(x,.35,6,1.8,1.38,1.52,m),bar(x,.36,6,.39,1.51,1.74,"butter")]
        p += cut(STAR,8,16,8,.39,.51,a="gilt",b="butter")
    else:
        p = disk(8,0,8,2.18,1.6,"satin")+disk(8,1.6,8,2.33,.38,"gilt")
        p += bow(8,14.88,8,.76)
    p += [bar(8,.4,8,1,13,1,"coffee")]
    for i in range(5):
        r,y = 3.67-i*.71,2+i*2.19
        p += disk(8,y,8,r,1.26,"sprig")+disk(8,y+1.26,8,r*.89,1,"flock")
        for j,(x,z) in enumerate(ring(6,r,i*.4)):
            p += [bar(8+x,y+.28,8+z,.68,.69,.68,("berry","butter","pearl")[j%3])]
    return p


def sections(grand):
    # Assign whole ornaments to their nearest occupied cell. Keep the small
    # overhangs intact so the hanging decorations have no visible seams.
    grid = cells(grand)
    out = [([],[]) for _ in grid]
    for kind,parts in enumerate(tree(grand)):
        for p in parts:
            x,y,z = [(a+b)/2 for a,b in zip(p["from"],p["to"])]
            i = min(range(len(grid)),key=lambda j:
                    (x+16*grid[j][0])**2+(y-8-16*grid[j][1])**2+(z-16*grid[j][2])**2)
            dx,dy,dz = grid[i]
            for a in (p["from"],p["to"]):
                a[:] = [round(v+b,4) for v,b in zip(a,(8+16*dx,-16*dy,8-16*dz))]
                assert min(a)>=-16 and max(a)<=32,(i,a)
            out[i][kind].append(p)
    assert all(p for p,_ in out)
    return out
