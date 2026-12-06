"""Four original Hollow venues. The entry faces north and floor tops are at y=1.

Keep the middle open for the encounter. A chest is visible from the floor, and a second
upward-facing barrel with a gold tell rewards checking the wings, galleries or catwalks.
"""
from krampus_sites import House, WOOD, LOG, WALL, RED, WHITE, DARK, FIRE, GHOST, SNOW, JOIN, AIR
from hollow_treasury import LIGHTS

BRASS="!clockwork_brass"
ICE="!rose_marble"
PLUM="!plum_velvet"
ROSE="!sugar_lattice"
TIN="!tin_livery"
CHECK="!regiment_check"
WAX="!honey_wax"
JADE="!votive_tile"
AMBER="!smoked_amber"
FIR="!pine_livery"
COAL="!coal_checker"
MAIL="!midnight_post"
CAP="snow[layers=2]"
HALF="dark_oak_slab[type=top]"
BRICK="deepslate_bricks"


class Venue(House):
    def prop(self,x,y,z,key,face="north"):
        self.put(x,y,z,"!"+key+"[facing="+face+(",lit=true" if key in LIGHTS else "")+"]")

    def bench(self,x,z,key,face="north"):
        self.put(x,1,z,WOOD)
        self.prop(x,2,z,key,face)

    def safe(self,x,y,z):
        self.put(x,y-1,z,BRASS)
        self.put(x,y,z,"barrel[facing=up]","hollow_strongbox")
        self.put(x,y+1,z,AIR)

    def entry(self,trim,light,depth=0):
        f,p=self.fill,self.put
        f(-2,1,depth-2,2,5,depth,AIR)
        for d in range(1,12):
            z=depth-d
            r=4 if d<5 else 3 if d<9 else 4
            top=0 if d<=3 else -1 if d==4 else -2
            f(-r,-3,z,r,top,z,BRICK)
            f(-r,top+1,z,r,6 if d>3 else 5,z,AIR)
            for x in range(-r+1,r):
                p(x,top,z,"deepslate_brick_stairs[facing=south]" if d in (4,5)
                  else trim if abs(x)==r-1 else WOOD if d<4 else "polished_deepslate")
            if d in (3,7,10):
                for x in (-r,r):
                    p(x,top+1,z,WALL)
                    p(x,top+2,z,light)
                    p(x,top+3,z,"deepslate_tile_slab")
        for s in (-1,1):
            x=s*3
            f(x,1,depth-1,x,5,depth-1,trim)
            p(x,1,depth-1,BRASS)
            p(x,5,depth-1,BRASS)
            p(x,3,depth-2,"wall_torch[facing=north]")
            p(s*2,5,depth,trim)
        f(-3,6,depth-1,3,6,depth-1,trim)
        f(-4,7,depth-2,4,7,depth-1,DARK)
        f(-4,8,depth-2,4,8,depth-1,CAP)

    def cap(self,x,y,z,X,Z,mat):
        self.fill(x,y,z,X,y,Z,mat)
        self.fill(x,y+1,z,X,y+1,Z,CAP)

    def pyramid(self,x,z,r,y,mat,steep=False):
        for i in range(r+1):
            a=r-i
            h=y+i*(2 if steep else 1)
            if steep and i:self.fill(x-a,h-1,z-a,x+a,h-1,z+a,mat)
            self.cap(x-a,h,z-a,x+a,z+a,mat)
        return y+r*(2 if steep else 1)

    def window(self,x,y,z,mat,light,side=0):
        # Side is the outward x normal for east and west windows.
        p=self.put
        def at(u,v,d,block):
            p(x+(side*d if side else u),y+v,z+(u if side else -d),block)
        for i in (-1,0,1):
            at(i,-1,1,HALF)
            at(i,4,1,mat)
            at(i,5,1,CAP)
        for v in range(4):
            at(0,v,0,light)
            for s in (-1,1):at(s,v,1,JOIN if v in (1,2) else mat)

    def ladder(self,x,z,upper,face="north"):
        dx,dz={"north":(0,1),"south":(0,-1),"east":(-1,0),"west":(1,0)}[face]
        self.fill(x+dx,1,z+dz,x+dx,upper,z+dz,LOG)
        self.fill(x,1,z,x,upper,z,"ladder[facing="+face+"]")
        self.fill(x,upper+1,z,x,upper+2,z,AIR)

    def art(self,rows,z,y,ink,x=0):
        for j,row in enumerate(rows):
            for i,c in enumerate(row):
                if c in ink:self.put(x+i-len(row)//2,y-j,z,ink[c])

    def dais(self,mask,z,floor,edge):
        for x in range(-3,4):
            for dz in range(-3,4):
                r=abs(x)+abs(dz)
                if r<=4:self.put(x,0,z+dz,edge if r==4 else floor)
        self.put(0,0,z,BRASS)
        self.put(0,1,z,"!"+mask)

    def candle(self,x,y,z,height,r=1):
        self.fill(x-r,y,z-r,x+r,y+height-1,z+r,WAX)
        for dx,dz,length in ((r,0,2),(-r,r,3),(0,-r,1)):
            self.fill(x+dx,y+height-length,z+dz,x+dx,y+height-1,z+dz,"smooth_sandstone")
        self.put(x,y+height,z,AMBER)
        self.put(x,y+height+1,z,FIRE)
        self.put(x,y+height+2,z,"lantern")


def theatre():
    """Rose opera house. A high fanlight, scalloped proscenium, side boxes and working backstage stairs."""
    h=Venue()
    p,f=h.put,h.fill
    h.box(-11,0,11,22,10,"white_terracotta")
    f(-11,9,0,11,9,22,PLUM)
    f(-11,10,0,11,10,22,BRASS)
    f(-10,1,1,10,10,21,AIR)
    for z in range(1,22):
        for x in range(-10,11):
            p(x,0,z,ROSE if abs(x)==5 else "magenta_terracotta" if abs(x)<5 else WOOD)
    # A broad Mansard with a crown and a diamond skylight.
    for i in range(5):
        r=12-i
        h.cap(-r,11+i,-1+i,r,23-i,PLUM if i in (1,2) else DARK)
        if i<4:f(-r+1,11+i,i,r-1,13+i,22-i,AIR)
    for x in range(-5,6):
        for dz in range(-5,6):
            if abs(x)+abs(dz)<=5:
                p(x,15,11+dz,GHOST if abs(x)==abs(dz) else "pink_stained_glass")
                p(x,16,11+dz,AIR)
    # Layered round chandelier.
    for y in range(10,15):p(0,y,11,"iron_bars")
    for x in range(-3,4):
        for z in range(-3,4):
            if abs(x)+abs(z)==3:
                p(x,9,11+z,BRASS)
                p(x,10,11+z,FIRE if x%2 else "lantern")
            elif abs(x)+abs(z)<3:p(x,9,11+z,BRASS if x*z==0 else AIR)
    p(0,8,11,GHOST)
    for s in (-1,1):
        h.window(7*s,3,0,PLUM,GHOST)
        for z in (4,11,18):h.window(11*s,3,z,PLUM,GHOST,s)
        # Faceted side pavilions. Lit windows at both storeys.
        x=s*10
        f(x-2,-3,-2,x+2,0,3,WALL)
        f(x-2,1,-2,x+2,12,3,ICE)
        for y in (1,6,12):f(x-2,y,-2,x+2,y,3,BRASS)
        for y in (2,7):
            h.window(x,y,-2,PLUM,FIRE)
            f(x-1,y,0,x+1,y+3,2,AIR)
            f(x-s*2,y,2,x-s*2,y+2,2,AIR)
        top=h.pyramid(x,0,3,13,PLUM,True)
        p(x,top+1,0,BRASS)
        p(x,top+2,0,GHOST)
        # Upholstered boxes and upper walkway to the hidden reserve.
        a,b=sorted((6*s,10*s))
        f(a,6,3,b,6,18,WOOD)
        f(6*s,7,3,6*s,7,18,JOIN)
        for z in (4,9,14,18):
            f(6*s,1,z,6*s,6,z,PLUM)
            p(6*s,5,z,BRASS)
            p(6*s,7,z,FIRE)
        for z in (6,10,14):
            for y in (1,7):
                p(s*9,y,z,"crimson_stairs[facing="+("east" if s==1 else "west")+"]")
                p(s*8,y,z+1,PLUM)
                h.prop(s*8,y+1,z+1,"rose_cloche")
        h.ladder(10*s,5,6,"east" if s<0 else "west")
        # Curtains drawn back around a deep stage, with a tucked-away dressing room.
        for i in range(4):
            x=s*(7-i)
            f(x,1+i*2,16,x,10,16,PLUM if i%2 else RED)
            p(x,2+i*2,15,BRASS)
        h.bench(s*7,20,"vanity")
        h.bench(s*4,20,"harp")
        h.bench(s*2,20,"slippers" if s<0 else "opera_cake")
        h.bench(s*5,2,"toy_stage")
        for z in (3,15):p(s*5,1,z,"lantern")
    opera_stage(h)
    h.safe(9,7,17)
    f(-3,10,16,3,11,16,PLUM)
    f(-3,9,16,3,9,16,BRASS)
    h.dais("rose_mask",12,ICE,BRASS)
    h.cache(0,20,"sugarplum_theatre")
    h.entry(PLUM,GHOST)
    # A gilt picture frame and a luminous rose rising above the front roof.
    for y in range(8,19):
        r=5-max(0,y-14)
        f(-r,y,-1,r,y,0,PLUM)
        for s in (-1,1):p(s*r,y,-2,BRASS)
    h.art(["..p...p..",".prppprp.",".rpiiipr.","..rpppr..","...rrr...","....g..g.","..g.ggg..","...gg....","....g...."],-2,17,
          dict(p=ICE,r=RED,i=GHOST,g=BRASS))
    p(0,19,-1,FIRE)
    forecourt(h)
    # A woven diamond runner, with a bare stone apron around the invitation.
    runner(h,"purple","magenta","pink",5,16)
    return h


def fort():
    """An open parade ground with four walkable watchtowers, a clock gate and a wind-up key."""
    h=Venue()
    p,f=h.put,h.fill
    h.box(-13,0,13,24,6,"red_terracotta")
    f(-12,1,1,12,20,23,AIR)
    f(-13,6,0,13,6,24,BRASS)
    f(-11,6,2,11,6,22,AIR)
    for x in range(-12,13):
        for z in range(1,24):p(x,0,z,CHECK if (abs(x)==8 and 4<=z<=20) or (z in (4,20) and abs(x)<8) else "polished_andesite" if abs(x)<8 else BRICK)
    for i in range(-8,9):
        for y,mat in ((1,WALL),(4,DARK),(7,JOIN)):
            for z in (0,24):p(i,y,z,mat)
            for x in (-13,13):p(x,y,12+i,mat)
        if i%3==0:
            for z in (0,24):p(i,7,z,DARK)
            for x in (-13,13):
                p(x,7,12+i,DARK)
                p(x,3,12+i,FIRE)
    for s in (-1,1):
        for z in (1,23):
            x=12*s
            h.box(x-3,z-3,x+3,z+3,12,"blue_terracotta")
            for y,mat in ((1,WALL),(5,TIN),(6,WOOD),(10,TIN),(11,BRASS)):
                f(x-3,y,z-3,x+3,y,z+3,mat)
                if y!=6:f(x-2,y,z-2,x+2,y,z+2,AIR)
            # Connect both arms of the wall at the top. The lower level opens onto the square.
            for y in (1,7):
                f(x-3*s,y,z-1,x-3*s,y+2,z+1,AIR)
                f(x-1,y,z+(3 if z==1 else -3),x+1,y+2,z+(3 if z==1 else -3),AIR)
            for y in (2,7):
                if z==1:h.window(x,y,z-3,TIN,FIRE)
                h.window(x+s*3,y,z,TIN,FIRE,s)
            h.ladder(x+2*s,z+1,6,"west" if s>0 else "east")
            p(x,1,z,"lantern")
            h.bench(x+s,z-1,"toy_train" if z==1 else "toy_fort")
            p(x,7,z,"lantern")
            top=h.pyramid(x,z,4,12,DARK)
            f(x,top+1,z,x,top+5,z,JOIN)
            for i in range(1,5):
                p(x+s*i,top+4,z,TIN)
                if i<4:p(x+s*i,top+5,z,BRASS if i==2 else TIN)
        # Toy ranks facing the parade ground.
        for z in (6,10,14,18):
            h.bench(s*10,z,"drum" if z in (6,18) else "rocker","west" if s>0 else "east")
            p(s*12,1,z,"lantern")
        for z in (1,23):f(min(s*3,s*8),7,z,max(s*3,s*8),7,z,AIR)
    h.safe(13,7,21)
    h.entry(TIN,FIRE)
    # Large clock over the gate. Keep the central route through the wall clear.
    f(-4,8,-1,4,16,1,DARK)
    h.art(["..ggggg..",".gwwwwwg.","gwgwkwgwg","gwwwkwwwg","gwgwkkkwg","gwwwwwwwg",
           "gwgwwwgwg",".gwwwwwg.","..ggggg.."],-2,16,dict(g=BRASS,w=WHITE,k=DARK))
    h.cap(-5,17,-2,5,2,TIN)
    h.cap(-3,18,-2,3,2,DARK)
    p(0,19,0,BRASS)
    p(0,20,0,FIRE)
    # Rear command pavilion with a giant silhouetted winding key.
    f(-6,6,18,6,6,23,DARK)
    for x in (-6,6):
        f(x,1,18,x,6,18,TIN)
        p(x,4,18,BRASS)
        p(x,1,17,"lantern")
    for i in range(4):h.cap(-7+i*2,7+i,17,7-i*2,24,"blue_terracotta")
    h.art([".ggggggg.","gg..g..gg","gg..g..gg",".ggggggg.","....g....","....ggg..","....g....","....g...."],
          20,18,dict(g=BRASS))
    for x,key in ((-4,"turnkey"),(-2,"parade_clock"),(2,"drum"),(4,"toy_fort")):h.bench(x,21,key)
    h.cache(0,21,"clockwork_fort")
    parade(h)
    h.dais("clockwork_mask",12,TIN,BRASS)
    forecourt(h)
    return h


def waxworks():
    """A stepped candle cathedral with a long nave, side dipping benches and an organ loft."""
    h=Venue()
    p,f=h.put,h.fill
    h.box(-10,0,10,25,7,"dark_prismarine")
    f(-6,7,0,6,13,25,"dark_prismarine")
    f(-5,7,1,5,13,24,AIR)
    for z in range(1,25):
        for x in range(-5,6):p(x,0,z,"polished_blackstone" if abs(x)!=3 else BRASS)
    # Steep copper nave with narrow glowing clerestory windows.
    for x in range(-7,8):
        y=14+7-abs(x)
        if abs(x)<=6:
            for z in (0,25):f(x,13,z,x,y-1,z,JADE)
        h.cap(x,y,-1,x,26,"oxidized_cut_copper" if abs(x)%3 else DARK)
    for s in (-1,1):
        for i in range(5):
            x=s*(7+i)
            h.cap(x,11-i,-1,x,26,DARK)
            f(x,7,0,x,10-i,0,JADE)
            f(x,7,25,x,10-i,25,JADE)
        for z in (4,10,16,22):
            h.window(10*s,2,z,BRASS,AMBER,s)
            h.window(6*s,9,z,DARK,AMBER,s)
            f(6*s,1,z,6*s,11,z,LOG)
            p(6*s,1,z,WALL)
            p(6*s,6,z,BRASS)
            for i in range(4):
                p((5-i)*s,11+i,z,LOG)
                p((5-i)*s,10+i,z,BRASS if i==0 else DARK)
            p(s*5,1,z,"lantern")
        for z,key in ((3,"dipper"),(7,"vigil"),(11,"skull"),(15,"lantern"),(19,"toy_abbey")):
            h.bench(s*8,z,key,"west" if s>0 else "east")
        for z,height in ((2,16 if s<0 else 13),(23,12 if s<0 else 19)):
            x=s*10
            f(x-2,-3,z-2,x+2,height-3,z+2,WALL)
            h.cap(x-3,height-3,z-3,x+3,z+3,BRASS)
            h.candle(x,height-2,z,6,1)
            h.candle(x-2*s,height-2,z-2,3,0)
            h.candle(x+2*s,height-2,z+1,4,0)
            for y in (3,8):
                p(x,y,z-2,AMBER)
                p(x,y+1,z-2,AMBER)
                p(x,y+2,z-2,AMBER)
    # Gallery reached by the ladder near the choir stalls. Pipe lengths follow the roof.
    f(-6,5,19,6,5,24,WOOD)
    f(-6,6,19,6,6,19,JOIN)
    h.ladder(-5,20,5,"north")
    p(-5,6,19,LOG)
    h.safe(5,6,21)
    for x in range(-4,5):
        y=17-abs(x)*2
        f(x,6,23,x,y,23,BRASS)
        p(x,y-1,22,DARK)
        p(x,y,22,AMBER)
        p(x,6,22,WHITE if x%3 else DARK)
    h.prop(0,7,22,"organ")
    h.cache(0,22,"hollow_waxworks")
    for x in (-3,3):h.bench(x,21,"vigil")
    choir(h)
    h.dais("wax_mask",12,WAX,JADE)
    h.entry(JADE,AMBER)
    h.art(["....g....","...gag...","..gayag..","..gaayg..","...gag...","....k....",
           "..wwwww..","..wawww..","..wwawa..","..wwwww..",".ggggggg."],-1,19,dict(g=BRASS,a=AMBER,y=FIRE,w=WAX,k=DARK))
    forecourt(h)
    runner(h,"cyan","green","yellow",2,21)
    return h


def depot():
    """False Santa's split-level parcel hall with a striped gantry and full-size rooftop sleigh."""
    h=Venue()
    p,f=h.put,h.fill
    h.box(-12,0,12,21,9,"stripped_warped_hyphae")
    for x in range(-13,14):
        y=10+(13-abs(x))//2
        if abs(x)<=12:
            for z in (0,21):f(x,9,z,x,y-1,z,FIR)
        h.cap(x,y,-2,x,22,RED if x%4 else DARK)
        p(x,y,-2,WHITE if (x//2)%2 else RED)
    for s in (-1,1):
        h.window(7*s,3,0,RED,FIRE)
        for z in (4,10,16):h.window(12*s,3,z,RED,FIRE,s)
        # Sorted parcels, counter and two elevated loading galleries.
        a,b=sorted((7*s,11*s))
        f(a,5,1,b,5,20,WOOD)
        f(7*s,6,1,7*s,6,20,JOIN)
        for z in (3,9,15):
            f(7*s,1,z,7*s,5,z,LOG)
            p(7*s,6,z,FIRE)
            h.parcel(s*9,z,1+z%4)
            p(10*s,1,z+1,MAIL)
            p(9*s,6,z,MAIL)
        h.ladder(s*10,18,5,"north")
        for z,key in ((3,"stampdesk"),(7,"sorter"),(12,"trap"),(16,"chimney")):
            h.bench(6*s,z,key,"west" if s==1 else "east")
        for z in range(1,20):
            p(s*4,0,z,COAL)
            if z%4==0:p(5*s,1,z,"lantern")
        for x in (2,4):h.bench(x*s,19,"deer" if x==2 else "toy_depot")
    sorting_hall(h)
    h.safe(-10,6,6)
    f(-6,8,10,6,8,10,BRASS)
    f(0,6,10,0,7,10,"iron_bars")
    p(0,5,10,MAIL)
    h.entry(RED,FIRE)
    h.cache(0,19,"crooked_depot")
    h.dais("coal_mask",13,MAIL,COAL)
    h.art(["....w....","...wrw...","..wrrrw..",".wwwwwww.","...rrr...","..rrwrr..",".rrwwwrr."],-1,14,dict(w=WHITE,r=RED))
    # Smokestack with two boots sticking out of it, echoed by the little souvenir.
    f(7,12,13,11,21,17,"bricks")
    h.cap(6,21,12,12,18,SNOW)
    for x,s in ((8,-1),(10,1)):
        f(x,22,15,x,24,15,RED)
        p(x,25,15,WHITE)
        p(x,26,15,DARK)
        p(x+s,26,15,DARK)
    for z in (4,8):
        f(-6,17,z,6,17,z,BRASS)
        p(7,18,z,BRASS)
        p(7,19,z,BRASS)
        for x in (-4,3):
            p(x,18,z,BRASS)
            f(x,14,z,x,16,z,LOG)
    f(-6,19,4,4,19,8,RED)
    for z in (4,8):
        for x in range(-6,5):
            top=20+(2 if x<-3 else 1 if x<0 or x==4 else 0)
            f(x,20,z,x,top,z,RED)
            p(x,top+1,z,BRASS)
    f(-6,20,5,-6,22,7,RED)
    for x,y,z,mat in ((-5,24,5,MAIL),(-3,23,6,BRASS),(-1,22,7,"!plum_parcel")):
        f(x,20,z,x+1,y,z+1,mat)
        p(x,y+1,z,WHITE)
    forecourt(h)
    return h


HOUSES={"sugarplum_theatre":theatre,"clockwork_fort":fort,"hollow_waxworks":waxworks,"crooked_depot":depot}



def runner(h,field,edge,thread,width,end):
    for z in range(1,end+1):
        for x in range(-width,width+1):
            if abs(x)+abs(z-12)<=4 or h.cells.get((x,1,z),(AIR,))[0]!=AIR:continue
            col=edge if abs(x)==width else thread if (abs(x)+abs(z-12))%6==3 else field
            h.put(x,1,z,col+"_carpet")


def forecourt(h):
    """Low lantern gardens beside the approach. Keep the route itself clear."""
    p,f=h.put,h.fill
    for s in (-1,1):
        for x in range(5,12):
            for d in range(4,11):
                if (x in (5,11) and d in (4,10)) or x+d>20:continue
                p(s*x,-3,-d,WALL)
                p(s*x,-2,-d,"snow_block")
                p(s*x,-1,-d,CAP)
        for x,d,height in ((9,6,9 if s<0 else 7),(6,8,4 if s<0 else 5)):
            f(s*x,-1,-d,s*x,height-1,-d,"spruce_log")
            for y in range(1,height):
                r=min(3,(height-y+1)//2)
                if y%3==0:r=max(1,r-1)
                for dx in range(-r,r+1):
                    for dz in range(-r,r+1):
                        if not dx and not dz or abs(dx)+abs(dz)>r+1:continue
                        p(s*x+dx,y,-d+dz,"spruce_leaves[persistent=true]")
                        p(s*x+dx,y+1,-d+dz,CAP)
            p(s*x,height,-d,GHOST)
            p(s*x,height+1,-d,CAP)
        for x,d in ((5,6),(8,9)):
            p(s*x,-1,-d,WALL)
            p(s*x,0,-d,"lantern")


def opera_stage(h):
    p,f=h.put,h.fill
    # Pale crescent, stars and a silhouette of a ballerina on blue velvet.
    f(-9,1,21,9,10,21,"blue_terracotta")
    h.art(["....sss......","..ss.....g...","..s....g.....",".ss...ppp....",".ss.g..p..g..",
           "..s..ppppp...","..ss..php....","....s..h.....",".......h....."],20,11,
          dict(s=GHOST,g=FIRE,p=ICE,h=BRASS))
    for s in (-1,1):
        for x in (5,6,8,9):
            f(s*x,3,20,s*x,10,20,"crimson_planks" if x%2 else PLUM)
            p(s*x,4,20,BRASS)
        for i in range(5):
            x=s*(5-i)
            f(x,8+i//2,16,x,10,16,"crimson_planks")
            p(x,8+i//2,15,BRASS if i%2==0 else ROSE)
        for z in (5,8,11,14):
            p(9*s,1,z,"crimson_stairs[facing=south]")
            p(9*s,2,z,AIR)
        for z in (3,7,12,17):
            p(s*5,6,z,"lantern[hanging=true]")
            p(s*5,7,z,HALF)
        for z in range(2,21):
            p(s*10,1,z,WOOD)
            if z%3==0:p(s*10,2,z,"flower_pot")
        # Dressing rooms have roses against the mirrors and instruments on the apron.
        h.bench(s*8,18,"vanity")
        h.bench(s*4,17,"harp")
    # Restore the two ladder shafts after adding the low wainscot.
    for s in (-1,1):h.ladder(10*s,5,6,"east" if s<0 else "west")
    for x in (-7,-4,-2,2,4,7):p(x,1,20,WOOD)
    for x,key in ((-7,"vanity"),(-4,"harp"),(-2,"slippers"),(2,"opera_cake"),(4,"harp"),(7,"vanity")):
        h.prop(x,2,20,key)
    for x in (-3,-1,1,3):p(x,1,16,"light_gray_carpet")


def parade(h):
    p,f=h.put,h.fill
    # Two oversized sentries with shako plumes, epaulettes and white moustaches.
    for s in (-1,1):
        x=s*9
        f(x-1,1,15,x+1,1,17,WALL)
        for i in (-1,1):
            f(x+i,2,16,x+i,4,16,DARK)
            p(x+i,2,15,DARK)
            f(x+2*i,5,16,x+2*i,7,16,"red_terracotta")
            p(x+2*i,7,16,BRASS)
            p(x+2*i,4,16,WHITE)
        f(x-1,5,16,x+1,7,16,TIN)
        for y in (5,6,7):p(x,y,16,BRASS)
        f(x-1,8,16,x+1,10,16,"terracotta")
        p(x,9,15,RED)
        for i in (-1,1):
            p(x+i,9,16,FIRE)
            p(x+i,8,15,WHITE)
        f(x-1,11,16,x+1,13,16,"blue_terracotta")
        f(x-1,11,15,x+1,11,15,BRASS)
        p(x,12,15,BRASS)
        p(x,14,16,RED)
        p(x,15,16,RED)
        p(x,16,16,CAP)
        # Frame the gear hall with timber and bracket lamps.
        for z in (6,12,18):
            f(s*12,1,z,s*12,6,z,LOG)
            p(s*12,4,z,BRASS)
            p(s*11,1,z,"lantern")
        for x2 in (3,5):
            f(s*x2,1,23,s*x2,5,23,"blue_terracotta")
            p(s*x2,4,22,FIRE)
            p(s*x2,2,22,"iron_bars")
        for z in range(5,20):p(s*3,0,z,TIN if z%4==0 else "red_terracotta")
    h.art(["..g..",".gfg.","gfgfg",".gfg.","..g.."],23,5,dict(g=BRASS,f=FIRE))
    for x in (-5,-3,3,5):
        p(x,4,18,"lantern[hanging=true]")
        p(x,5,18,JOIN)
    # Clock silhouette and hands stand out even at night.
    for x,y in ((0,15),(0,14),(0,13),(0,12),(1,12),(2,12)):p(x,y,-3,DARK)
    p(0,12,-3,FIRE)


def choir(h):
    p,f=h.put,h.fill
    # A luminous pipe organ, separated ranks, black keys and an illuminated hymn stand below.
    for x in range(-4,5):
        height=17-abs(x)*2
        f(x,6,23,x,height-1,23,"waxed_cut_copper" if x%2 else "yellow_terracotta")
        p(x,height,23,BRASS)
        p(x,8,23,BRASS)
        p(x,3,24,AMBER if x%2==0 else JADE)
        p(x,1,24,WOOD)
    for s in (-1,1):
        for z in (4,10,16):
            for i in range(4):
                p(s*(5-i),11+i,z,LOG)
            f(s*2,9,z,s*2,13,z,"iron_bars")
            p(s*2,8,z,AMBER)
            p(s*2,7,z,BRASS)
        for x in (2,4):
            h.candle(s*x,1,23,2 if x==2 else 4,0)
        for z in (6,14,18):
            f(s*7,1,z,s*7,1,z+1,"dark_oak_stairs[facing="+("east" if s>0 else "west")+"]")
        h.bench(s*4,19,"organ")
    for x in (-4,-2,2,4):
        p(x,4,20,"lantern[hanging=true]")


def sorting_hall(h):
    p,f=h.put,h.fill
    # A giant misaddressed envelope leans over the dispatch desk.
    f(-6,1,20,6,9,20,WOOD)
    h.art(["rrrrrrrrrrr","rwwwwwwwwwr","rwkwwwwwkwr","rwwkwwwkwwr","rwwwkgkwwwr",
           "rwwwwgwwwwr","rrrrrrrrrrr"],19,10,dict(r=RED,w=WHITE,k=DARK,g=FIRE))
    for s in (-1,1):
        for z in (3,9,15):
            p(7*s,3,z,BRASS)
            p(7*s,4,z,MAIL)
            f(6*s,7,z,6*s,10,z,LOG)
            p(6*s,8,z,FIRE)
        # Sorting cubbies span the back and gallery rail.
        for x in (5,6):
            for y in (1,2,3):p(s*x,y,20,MAIL if (x+y)%2 else "!plum_parcel")
        for z in (5,11,17):
            h.prop(7*s,7,z,"trap" if z==11 else "sorter","west" if s>0 else "east")
            p(7*s,6,z,WOOD)
        for x in range(1,6):
            p(x*s,6+x//2,10,WHITE if x%2 else RED)
        p(s*5,3,19,FIRE)
    for x,z in ((-3,6),(2,7),(-2,15),(3,16)):
        for y in range(7,14):p(x,y,z,"iron_bars")
        p(x,6,z,MAIL if x%2 else "!plum_parcel")
        p(x,5,z,"lantern[hanging=true]")
