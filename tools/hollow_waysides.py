"""Four optional finds in the gaps between the landmark trails. Local north is the approach.
All have the same 13-wide octagonal snow footprint, without an air box or entities.
"""
from krampus_sites import House, WOOD, LOG, DARK, FIRE, GHOST, SNOW, JOIN

BOSS="!clockwork_brass"
GOLD="yellow_terracotta"
RED="red_concrete"
WHITE="smooth_quartz"
BLUE="!tin_livery"
MINT="!votive_tile"
PINK="pink_terracotta"
PLUM="purple_terracotta"
PALE="!rose_marble"
FIR="!pine_livery"
GLASS="light_blue_stained_glass"
ICE="packed_ice"
CAP="snow[layers=2]"
POST="spruce_fence"
RAIL="dark_oak_slab[type=bottom]"


def octagon(r,clip):
    return [(x,z) for x in range(-r,r+1) for z in range(-r,r+1) if abs(x)+abs(z)<=2*r-clip]


class Find(House):
    def __init__(self,site):
        super().__init__()
        self.site=site
        for x,z in octagon(6,3):
            self.put(x,0,z,ICE if (x*13+z*7)%31<3 else SNOW)

    def art(self,x,y,z,key,face="north"):
        self.put(x,y,z,"!"+key+"[facing="+face+"]")

    def pedestal(self,x,z,key,mat=WOOD):
        self.put(x,1,z,mat)
        self.art(x,2,z,key)

    def cache(self,x,y,z):
        self.put(x,y,z,"barrel[facing=north,open=false]",self.site)

    def tree(self,x,z,h):
        self.fill(x,1,z,x,h-1,z,LOG)
        for y in range(2,h):
            r=1 if y==2 or y==h-2 else 0
            for a,b in octagon(r,1 if r else 0):
                self.put(x+a,y,z+b,"spruce_leaves[persistent=true]")
                if a or b:self.put(x+a,y+1,z+b,CAP)
        self.put(x,h,z,CAP)

    def lantern(self,x,z):
        self.put(x,1,z,GOLD)
        self.put(x,2,z,"lantern")


def sleigh():
    h=Find("fallen_sleigh")
    p,f=h.put,h.fill
    # Runners gouge blue tracks. Their front ends curl above the prow, one broken off.
    for z in (-1,3):
        f(-6,0,z,4,0,z,ICE)
        f(-4,1,z,4,1,z,GOLD)
        for x in (-3,0,3):p(x,2,z,DARK)
        p(5,2,z,BOSS)
        p(5,1,z,"cut_copper_stairs[facing=east]")
        if z==3:
            f(5,3,z,5,4,z,GOLD)
            p(4,4,z,FIRE)
        else:
            p(5,1,-3,GOLD)
            p(4,1,-4,"cut_copper_slab")
    f(-4,3,-1,3,3,3,RED)
    f(-4,4,-1,-4,7,3,RED)
    f(-4,8,-1,-4,8,3,GOLD)
    for z in (-1,3):p(-4,8,z,BOSS)
    f(-3,4,0,-2,4,2,PLUM)
    f(-3,5,0,-3,6,2,"red_wool")
    f(3,4,-1,3,5,3,RED)
    f(3,6,-1,3,6,3,GOLD)
    for z in (-1,3):
        for x,height in ((-3,7),(-2,6),(-1,5),(2,5)):
            f(x,4,z,x,height-1,z,RED)
            p(x,height,z,GOLD)
        for x in (0,1):
            p(x,4,z,RED if z==3 else "red_carpet")
            if z==3:p(x,5,z,GOLD)
        p(-3,5,z,BOSS)
        for x in (-4,3):p(x,3,z,"!wine_ribbon")
        p(3,5,z,FIRE)
        p(-4,9,z,CAP)
    for j in range(3):f(0,j+1,j-4,1,j+1,j-4,"spruce_stairs[facing=south]")
    h.cache(-1,4,1)
    h.art(-2,5,0,"stocking_boot")
    h.art(2,4,2,"parcel_sack")
    h.pedestal(-3,-3,"deer_bust",FIR)
    for x,z,n in ((-5,-2,2),(-4,-3,1),(-2,-4,1),(4,0,2),(5,1,1),(2,1,1),(-2,4,2)):
        h.parcel(x,z,n)
    h.tree(1,5,6)
    h.lantern(3,-4)
    # Project the runners past the hull. A curled brass toe, wooden spokes and
    # a bright rail make the gap under the sleigh visible against the snow.
    for z in (-2,4):
        for x in range(-4,5):
            if z==-2 and x in (0,1):continue
            p(x,1,z,"waxed_cut_copper_slab")
        for x in (-3,-2,2,3):p(x,2,z,"dark_oak_fence")
        p(5,1,z,"waxed_cut_copper_stairs[facing=east]")
        p(5,2,z,"waxed_cut_copper")
        p(5,3,z,"waxed_cut_copper_stairs[facing=east,half=top]")
        p(4,3,z,"waxed_cut_copper_slab[type=top]")
        for x in (-4,-3,-2,2,3):p(x,3,z,"dark_oak_slab[type=top]")
        for x in (-3,3):p(x,4,z,"lantern")
        for x,y in ((-4,8),(-3,7),(-2,6),(2,5),(3,6)):
            p(x,y,z,"waxed_cut_copper_slab[type=top]")
            p(x,y-1,z,"spruce_leaves[persistent=true]")
        p(-3,6,z,"!plum_parcel")
    f(-4,9,-1,-4,9,3,"quartz_slab")
    for z in (-1,3):
        p(-4,9,z,GOLD);p(-4,10,z,"lantern")
        p(-4,5,z,"!wine_ribbon")
        p(-2,6,z,"waxed_cut_copper_stairs[facing=west]")
        p(2,5,z,"waxed_cut_copper_stairs[facing=east]")
    h.parcel(2,-3,1)
    p(2,4,0,"!plum_parcel")
    p(2,5,0,"!black_parcel")
    return h


def globe():
    h=Find("broken_globe")
    p,f=h.put,h.fill
    # Octagonal music box with a dark rim and winding key. Missing glass faces the path.
    for x,z in octagon(5,3):
        p(x,1,z,BLUE)
        p(x,2,z,SNOW if max(abs(x),abs(z))<5 and abs(x)+abs(z)<7 else GOLD)
    for z,y in ((-6,1),(-5,2)):
        f(-1,y,z,1,y,z,"quartz_stairs[facing=south]")
    for x in (-2,2):p(x,2,-5,FIRE)
    previous=set()
    for y,r,clip in ((3,4,2),(4,5,3),(5,5,3),(6,5,3),(7,5,3),(8,5,3),(9,4,2),(10,3,2),(11,2,1)):
        footprint=set(octagon(r,clip))
        # Connect successive diameters with glass shoulders. Keep the broken side open.
        if previous:
            for x,z in previous^footprint:
                if z<0 and -(2+(y%3))<=x<=4 and y<10:continue
                if z<2 and x>=3 and 4<=y<=8:continue
                p(x,y if (x,z) in previous else y-1,z,GLASS)
        previous=footprint
        for x,z in footprint:
            if y<11 and all((x+a,z+b) in footprint for a,b in ((1,0),(-1,0),(0,1),(0,-1))):continue
            if z<0 and -(2+(y%3))<=x<=4 and y<10:continue
            if z<2 and x>=3 and 4<=y<=8:continue
            p(x,y,z,"glass" if (x+y+2*z)%7 else GLASS)
            if y==11:p(x,y+1,z,CAP)
    # A tiny snowed-in house inside the enormous cracked globe.
    f(-2,3,1,1,5,3,BLUE)
    for x in (-2,1):
        p(x,4,1,FIRE)
        p(x,4,3,FIRE)
    f(-1,3,1,0,4,1,WOOD)
    for x in (-4,4):p(x,2,-3,BOSS)
    h.cache(0,3,1)
    h.art(-1,4,0,"frost_lodge")
    p(-1,3,0,WOOD)
    for i in range(3):
        f(-3+i,6+i,0,2-i,6+i,4,DARK)
        f(-3+i,7+i,0,2-i,7+i,4,SNOW)
    p(1,8,2,RED)
    p(1,9,2,DARK)
    for x in (-2,1):p(x,5,0,"dark_oak_slab[type=top]")
    for x in (-3,3):
        p(x,2,-4,BLUE)
        p(x,3,-4,"lantern")
    p(1,10,2,"deepslate_tile_slab")
    h.art(3,3,0,"ice_garden")
    h.art(-3,3,-2,"skates")
    for x,z in ((4,-4),(5,-3),(-4,-4),(3,-5)):p(x,1,z,GLASS)
    for x,z in ((-3,0),(3,2),(-2,-3)):p(x,3,z,CAP)
    f(5,1,0,6,1,0,GOLD)
    f(6,1,-1,6,1,1,GOLD)
    p(6,2,-1,GOLD);p(6,2,1,GOLD)
    return h


def balloon():
    h=Find("lost_airmail")
    p,f=h.put,h.fill
    # A grounded basket, two sorting counters and taut suspension lines.
    for x,z in octagon(3,1):
        p(x,0,z,WOOD)
        if max(abs(x),abs(z))==3 or abs(x)+abs(z)==5:
            if z==-3 and abs(x)<=1:continue
            p(x,1,z,"bamboo_mosaic")
            p(x,2,z,"spruce_slab")
    for x in (-2,2):
        for z in (-2,2):
            f(x,1,z,x,6,z,POST)
            p(x,3,z,GOLD)
            p(x,6,z,GOLD)
    f(-2,6,-2,2,6,2,WOOD)
    p(0,5,0,"lantern[hanging=true]")
    p(0,7,0,FIRE)
    # Faceted pink and cream envelope. The brass belt carries four warm lights.
    rings=[(1,1),(2,1),(3,2),(4,2),(5,3),(5,3),(5,3),(5,3),(4,2),(3,2),(2,1),(1,1)]
    for i,(r,clip) in enumerate(rings):
        y=i+8
        for x,z in octagon(r,clip):
            edge=max(abs(x),abs(z))==r or abs(x)+abs(z)==2*r-clip
            if not edge and 1<i<10:continue
            stripe=min(abs(x),abs(z))
            mat=WHITE if stripe<=max(0,r//4) else PINK if stripe==2 else RED
            if i in (0,4,11):mat=GOLD
            if i==5 and stripe==0:mat=FIRE
            if i==4 and stripe==0:mat=BOSS
            if i==6 and stripe==0:mat="!midnight_post"
            p(x,y,z,mat)
    for x in (-2,2):
        for z in (-2,2):
            p(x,7,z,POST)
            p(x,8,z,POST)
            p(x,9,z,GOLD)
            p(x//2,9,z,GOLD)
            p(x//2,9,z//2,GOLD)
            p(x,10,z,"lantern")
        f(x,1,0,x,1,1,WOOD)
        h.art(x,2,0,"letters" if x<0 else "postal_rook")
    h.cache(0,1,2)
    h.art(0,2,2,"balloon_model")
    for x,z in ((-4,-2),(4,2),(3,4),(-3,4)):h.parcel(x,z,1+(x<0))
    for x in (-4,4):
        h.lantern(x,-4)
        f(x,1,0,x,2,0,LOG)
        p(x,3,0,JOIN)
    return h


def fair():
    h=Find("still_fair")
    p,f=h.put,h.fill
    floor=set(octagon(5,3))
    for x,z in floor:
        edge=max(abs(x),abs(z))==5 or abs(x)+abs(z)==7
        p(x,1,z,GOLD if edge else WOOD if (x+z)%2 else "!regiment_check")
        if edge:p(x,8,z,FIRE if (x+z)%3==0 else GOLD)
    for x in range(-1,2):p(x,1,-5,"spruce_stairs[facing=south]")
    for x,z in octagon(1,1):f(x,2,z,x,8,z,PLUM if x==z else GOLD)
    for y in (3,6):
        for x,z in ((-1,0),(1,0),(0,-1),(0,1)):p(x,y,z,FIRE)
    # Four ponies face along the rim. Offset pairs ride at different heights.
    for i,(x,z) in enumerate(((0,-3),(3,0),(0,3),(-3,0))):
        dx,dz=((1,0),(0,1),(-1,0),(0,-1))[i]
        facing=("east","south","west","north")[i]
        coat=("quartz","dark_oak","quartz","spruce")[i]
        mane=(PINK,RED,MINT,BLUE)[i]
        y=4+i%2
        f(x,2,z,x,8,z,POST)
        p(x,y,z,mane)
        for s in (-1,1):
            a,c=x+dx*s,z+dz*s
            p(a,y,c,PALE if coat=="quartz" else WOOD)
            p(a,y-1,c,coat+"_stairs[facing="+facing+",half=top]")
        p(x+dx,y+1,z+dz,mane)
        p(x+dx,y+2,z+dz,coat+"_stairs[facing="+("west","north","east","south")[i]+"]")
        p(x+dx*2,y+1,z+dz*2,coat+"_slab[type=top]")
        p(x-dx*2,y,z-dz*2,RAIL)
        p(x,y+1,z,"oak_fence")
        for side in (-1,1):
            p(x+dz*side,y,z-dx*side,("red","yellow","cyan","pink")[i]+"_wool")
    # Tiered candy-striped roof, a skirt of lamps and a tiny wind pennant.
    for j,(r,c) in enumerate(((6,3),(5,3),(4,2),(3,2),(2,1),(1,1))):
        for x,z in octagon(r,c):
            color=PLUM if min(abs(x),abs(z))==0 else WHITE if min(abs(x),abs(z))==1 else PINK
            if j==0 and min(abs(x),abs(z))==0:color=BOSS
            if j==1 and min(abs(x),abs(z))==1:color="!sugar_lattice"
            p(x,9+j,z,color)
            # Low cap slabs keep snowfall from erasing the canopy stripes.
            if j<5 and (x,z) not in set(octagon(r-1,(3,2,2,1,1)[j])):
                cap="crimson" if color==PLUM else "quartz" if color==WHITE else "cherry"
                p(x,10+j,z,cap+"_slab")
            if j==0 and (abs(x)==6 or abs(z)==6):
                p(x,8,z,"cherry_slab[type=top]" if (x+z)%2 else "quartz_slab[type=top]")
    f(0,15,0,0,17,0,GOLD)
    p(1,17,0,RED);p(2,17,0,RED);p(1,16,0,RED)
    for x in (-3,3):
        for z in (-3,3):
            f(x,2,z,x,8,z,JOIN)
            for y in (2,7,8):p(x,y,z,GOLD)
            p(x,7,z,FIRE)
            p(x,2,z,BOSS)
    h.cache(0,2,-1)
    p(2,2,-4,WOOD);h.art(2,3,-4,"tickets")
    p(-2,2,-4,WOOD);h.art(-2,3,-4,"pony")
    p(0,2,1,WOOD);h.art(0,3,1,"pavilion","south")
    return h


FINDS={"fallen_sleigh":sleigh,"broken_globe":globe,"lost_airmail":balloon,"still_fair":fair}
