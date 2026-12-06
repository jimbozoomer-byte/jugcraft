"""A three-block parlor fir. Four scallops on each ribbon meet at the corners."""
from home_art import box, color, model, noise, octagon, paint, stamp


def paintings():
    greens = [color(c) for c in "112819 193620 234526 345b2c 4b7033 698e40".split()]
    def needles(x,y):
        # Sloping sprays grow either side of a dark central stem.
        u = (x+4*(y//8))%8
        bough = (y-abs(u-4))%6
        light = (noise(x//2,y//3)+noise(x,y))//60
        return greens[min(5,light+(2 if bough in (1,2) else 0))]
    return {"fir_needles":paint(16,needles)}


def side(turn, u, v, depth, U, V, outer, mat):
    # Local coordinates along the branch face, height from the floor and distance out from the trunk.
    points = [(u,-depth),(U,-outer)]
    for _ in range(turn):
        points = [(-z,x) for x,z in points]
    xs,zs = zip(*points)
    return box(8+min(xs),v,8+min(zs),8+max(xs),V,8+max(zs),mat)


def tree():
    parts = octagon(8,0,8,5.4,.7,"coffee")
    parts += octagon(8,.7,8,5.85,3.1,"willow")
    parts += octagon(8,3.8,8,6.25,.8,"willow_dark")
    parts += octagon(8,4.6,8,6.4,.66,"reed")
    parts += octagon(8,5.26,8,5.5,.18,"coffee")
    parts.append(box(6.7,5.44,6.7,9.3,40,9.3,"walnut"))

    for tier,(base,r,height) in enumerate(((7.4,10,9.5),(15.9,8.5,10),(24.6,6.6,9.4),(32.7,4.4,7))):
        for row in range(4):
            radius = r-row*(.92 if tier<3 else .83)
            bottom = base+row*height/4
            parts += octagon(8,bottom,8,radius,height/4,"fir_needles",radius*.32)
        for face in range(4):
            # Drop individual branch tips below each skirt and break up its outer edge.
            for tip in range(5):
                n = noise(tip,face,tier)
                u = (tip-2)*r*.32
                y = base-.45-(n%15)/10
                edge = r+.15+(n%6)/10
                parts.append(side(face,u-r*.14,y,r-1.6,u+r*.14,base+1.6,edge,"fir_needles"))
                parts.append(side(face,u-.45,y-.56,edge-.79,u+.45,y,edge-.12,"pine"))
            # Each bauble has a cap and a small glint embedded in one face.
            for j in range(2 if tier<3 else 1):
                c = ("ruby","gilt","chalk")[(tier+face+j)%3]
                u = r*((-.51,.41)[j] if tier<3 else .18)
                y = base+(.3 if not j else 4.7)
                reach = r+(.45 if not j else -.68)
                size = 2.36 if tier<2 else 1.82
                parts += [side(face,u-.22,y+size,reach-1.55,u+.22,y+size+.53,reach+.28,"bronze"),
                          side(face,u-size/2,y,reach-1,u+size/2,y+size,reach+1.36,c),
                          side(face,u+.15,y+size-.62,reach+1.36,u+.46,y+size-.32,reach+1.4,
                               {"ruby":"rose","gilt":"butter","chalk":"cream"}[c])]
        if tier==3:
            continue
        # A broad ivory ribbon hangs low at the center of each face. Shorter
        # corner returns join it around the stepped bevels, including the back.
        corner = r*.76
        for face in range(4):
            for i in range(11):
                u = abs(i-5)/5
                y = base+2.2+3.2*u*u
                reach = r+.87-(r+.87-corner)*max(0,(u-.55)/.45)
                start,end = corner*(i/5.5-1),corner*((i+1)/5.5-1)
                inner = min(reach-1.4, r-1.65)
                parts.append(side(face,start,y,inner,end,y+1.56,reach,"chalk"))
    star = [".....g.....",".....g.....","....gbb....","gggggbbbbbb",
            ".ggggbbbbb.","..gggbbbb..","...ggbbb...","..ggg.bbb..","..gg...bb..",".g.......b."]
    parts += octagon(8,39.7,8,.6,2.8,"bronze")
    parts += list(stamp(star,13.5,48,7.36,1,1.28,{"g":"gilt","b":"butter"}))
    parts.append(box(7.05,42.17,7.03,8.95,44.22,8.97,"gilt"))
    return parts


def models():
    # Assign each detail once. Small boughs and the topper can cross a cell
    # boundary without adding a second cap or a seam in the painted surface.
    cells = [[],[],[]]
    for part in tree():
        row = min(2,int((part["from"][1]+part["to"][1])/32))
        for key in ("from","to"):
            part[key][1] = round(part[key][1]-row*16,4)
        cells[row].append(part)
    return {"basket_ribbon_fir_"+str(i):model(cell,"fir_needles") for i,cell in enumerate(cells)}
