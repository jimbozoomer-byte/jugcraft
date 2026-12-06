"""The winter court's great hall. A roofed throne room, four open side chapels and a snow court.

Coordinates are relative to the lowest front landing. Two processional stairs climb onto the
upper walk. Keep a full-width fighting floor between the four pairs of stone ribs.
"""
from hollow_houses import (Venue, BRASS, BRICK, PLUM, ROSE, TIN, CHECK, JADE, AMBER, FIR, COAL, MAIL, CAP)
from krampus_sites import WOOD, WALL, GOLD, RED, WHITE, DARK, FIRE, GHOST, JOIN, AIR, LOG, SNOW

RUBY="red_nether_bricks"
BLACK="polished_blackstone_bricks"
FLOOR="polished_deepslate"
BONE="bone_block"
GILT="waxed_cut_copper"
SHADE="nether_bricks"


def spire(h,x,z,top,lantern):
    p,f=h.put,h.fill
    f(x-3,-3,z-3,x+3,top,z+3,BLACK)
    for a in (-3,3):
        for b in (-3,3):
            f(x+a,0,z+b,x+a,top,z+b,WALL)
            p(x+a,top+1,z+b,BRASS)
            p(x+a,top+2,z+b,CAP)
    for y in (4,top-6,top):
        for d in (-3,3):
            f(x-2,y,z+d,x+2,y,z+d,RUBY)
            f(x+d,y,z-2,x+d,y,z+2,RUBY)
    for s in (-1,1):
        for i in (-1,1):
            f(x+i,top-5,z+3*s,x+i,top-2,z+3*s,lantern)
            f(x+3*s,top-5,z+i,x+3*s,top-2,z+i,lantern)
        for y in (3,10):
            h.window(x+s*3,y,z,SHADE,lantern,s)
            h.window(x,y,z-3,SHADE,lantern)
    h.cap(x-4,top+1,z-4,x+4,z+4,SHADE)
    peak=h.pyramid(x,z,3,top+2,RUBY,True)
    f(x,peak+1,z,x,peak+3,z,BLACK)
    p(x,peak+4,z,BRASS)
    p(x,peak+5,z,lantern)
    # A narrow forked pennant hung outside the skyline.
    for j in range(1,5):
        p(x+j,peak+3,z,RED)
        p(x+j,peak+2,z,BRASS if j==2 else RED)
        if j<4:p(x+j,peak+1,z,RUBY)


def throne(h):
    p,f=h.put,h.fill
    # Two shallow steps and broad landing. The unoccupied throne is visible from the bridge.
    f(-9,1,28,9,1,34,BLACK)
    f(-8,2,29,8,2,34,FLOOR)
    for x in range(-8,9):
        p(x,1,28,"polished_blackstone_brick_stairs[facing=south]")
        p(x,2,29,"polished_blackstone_brick_stairs[facing=south]")
    f(-3,3,31,3,4,34,BLACK)
    f(-2,4,31,2,4,33,"red_wool")
    f(-3,4,34,3,13,34,DARK)
    f(-2,5,33,2,12,33,RUBY)
    for s in (-1,1):
        x=s*3
        f(x,5,31,x,5,34,GILT)
        p(x,6,31,FIRE)
        f(x,6,34,x,13,34,BRASS)
        for y in (3,7,11):p(s*7,y,34,AMBER)
        for i in range(4):
            p(s*(3+i),13+i,34,BONE)
            p(s*(4+i),13+i,34,BONE)
        f(s*7,17,34,s*7,19,34,BONE)
        p(s*6,19,34,BONE)
        p(s*1,10,32,GHOST)
        h.candle(s*6,3,31,4,0)
        h.candle(s*7,3,31,2,0)
    p(0,9,32,BRASS)
    p(0,13,33,BRASS)
    p(0,14,33,FIRE)
    for x,key in ((-4,"lantern"),(4,"bell_rack")):
        p(x,3,31,WALL)
        h.prop(x,4,31,key)
    p(0,3,30,"chest[facing=north]","blackpine_hall")


def hall():
    h=Venue()
    p,f=h.put,h.fill
    h.box(-15,0,15,35,11,BLACK)
    f(-14,1,1,14,11,34,AIR)
    f(-10,11,0,10,18,35,BLACK)
    f(-9,11,1,9,18,34,AIR)
    # Broken pitch with snow at the eaves, narrow copper courses and a steep dark ridge.
    for x in range(-16,17):
        a=abs(x)
        y=12+(16-a)//2 if a>10 else 19+(10-a)
        if a<=15:
            for z in (0,35):f(x,11 if a>10 else 18,z,x,y-1,z,BLACK)
        h.cap(x,y,-1,x,36,GILT if a in (6,14) else SHADE)
        p(x,y,-1,RUBY)
        if a<=10 and a%3==0:p(x,y,36,BRASS)
        if a==10:f(x,14,0,x,18,35,BLACK)
    # Radial floor marks use the same three- and six-block distances as the bells.
    for x in range(-14,15):
        for z in range(1,35):
            r=x*x+(z-17)**2
            material=FLOOR if abs(x)<10 else WOOD
            if abs(x)<=2:material=RUBY
            if abs(x)==3:material=GILT
            if r<43:material=BLACK
            if 30<=r<43 or 7<=r<=12:material=GILT
            if r in (9,36):material=GHOST
            p(x,0,z,material)
    panels=((ROSE,PLUM,"rose_cloche"),(CHECK,TIN,"parade_clock"),
            (JADE,AMBER,"organ"),(MAIL,FIR,"toy_depot"))
    for s in (-1,1):
        a,b=sorted((s*10,s*14))
        f(a,7,1,b,7,34,WOOD)
        f(s*10,8,1,s*10,8,34,JOIN)
        # Stairs rise along the gallery from the entry. Clear the full head space.
        for j in range(7):
            for x in (s*12,s*13):
                f(x,1,3+j,x,j,3+j,WALL)
                p(x,1+j,3+j,"deepslate_brick_stairs[facing=south]")
                f(x,2+j,3+j,x,10,3+j,AIR)
        for z in (4,12,22,30):
            for x in (s*10,s*14):f(x,1,z,x,11,z,WALL)
            f(s*10,12,z,s*10,18,z,WALL)
            for y in (1,6,10,17):p(s*10,y,z,BRASS)
            # Curving roof ribs, suspended lamps and red gallery banners.
            for i in range(10):
                x=s*(9-i)
                f(x,13+i,z,x,15+i,z,LOG)
                p(x,13+i,z,GILT)
            f(0,22,z,0,23,z,LOG)
            f(s*7,9,z,s*7,15,z,"iron_bars")
            p(s*7,8,z,FIRE)
            p(s*7,7,z,BRASS)
            f(s*9,4,z,s*9,7,z,RED)
            p(s*9,6,z,BRASS)
            p(s*9,1,z,WALL)
            h.prop(s*9,2,z,"vigil","west" if s==1 else "east")
        for i,z in enumerate((12,22)):
            accent,cloth,key=panels[i+(2 if s>0 else 0)]
            x=s*15
            f(x,2,z+1,x,6,z+5,cloth)
            for dz in range(1,6):
                p(x,5-abs(dz-3),z+dz,GHOST if i==0 else FIRE)
                p(x,6,z+dz,accent)
            f(s*13,1,z+2,s*13,1,z+4,accent)
            h.prop(s*13,2,z+3,key,"east" if s<0 else "west")
            for dz in (2,4):p(s*13,2,z+dz,"lantern")
        for z in (7,17,27):
            h.window(s*15,8,z,RED,FIRE,s)
            h.window(s*10,14,z,RED,GHOST,s)
            p(s*10,8,z,FIRE)
            for i in (-1,1):f(s*10,1,z+i,s*10,10,z+i,LOG)
        # Buttressed twin towers stand clear of the gallery entrances.
        spire(h,18*s,3,19,FIRE)
        spire(h,18*s,32,24,GHOST)
        for z in (11,17,23):
            f(s*16,-3,z,s*16,10,z,WALL)
            p(s*16,11,z,BRASS)
            p(s*16,12,z,CAP)
        # Long entrance banners and cathedral windows.
        f(s*7,2,-1,s*7,16,-1,RUBY)
        for y in range(5,15):
            p(s*6,y,0,GHOST)
            p(s*8,y,0,GHOST)
        for y in (4,12,16):p(s*7,y,-1,BRASS)
        for x in (11,13):h.window(s*x,3,0,RUBY,FIRE)
        for z in (6,28):
            f(s*4,1,z,s*4,1,z,BRASS)
            h.prop(s*4,2,z,"fire")
    h.safe(-13,8,31)
    h.safe(13,8,31)
    throne(h)
    h.entry(BLACK,FIRE)
    # An enormous horned face and ruby tongue over the portal.
    h.art(["..bb.......bb..",".b...........b.",".b...........b.","..b.........b..",
           "..bb.......bb..","...bb.ddd.bb...","....ddddddd....","...ddggdggdd...",
           "....dffkffd....","....ddkkkdd....",".....brrrb.....","......rrr......",
           ".......rr......",".......r......."],-2,22,dict(b=BONE,d=SHADE,k=BLACK,g=BRASS,f=FIRE,r=RED))
    for s in (-1,1):
        for z in (0,35):
            f(s*3,16,z,s*3,21,z,AMBER)
            f(s*1,18,z,s*1,23,z,FIRE)
        # Three low ribs carry the relief on the facade.
        for y in (12,15,18):
            for x in range(0,6):
                if h.cells.get((s*x,y,-2),(AIR,))[0]!=AIR:p(s*x,y,-1,BLACK)
    p(0,0,17,"!cloven_tiles")
    p(0,1,17,GOLD)
    return h
