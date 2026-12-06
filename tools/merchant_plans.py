"""Merchant Yard. Each survey fits inside its owner's chunk, including the stake and eaves.

Plans face south. The street surface is level with the bottom of layer zero.
No plan supplies currency, a vendor, a private claim or inventory contents.
"""
NAMES={
    "yard_bread":("Briar Bakehouse","Brick oven, berry awning and a flour loft."),
    "yard_sail":("Blue Pennant Chandlery","A sail loft with a stepped quay front and lookout deck."),
    "yard_thread":("Lilac & Linen","A timber draper's with a glazed sewing room and violet eaves."),
    "yard_clock":("Green Dial Works","A narrow copper clock tower over a vaulted workshop."),
    "yard_exchange":("Merchant Yard Pavilion","An open market with local listings under a gilded bell."),
}
OAK="stripped_spruce_log"
DARK="dark_oak_planks"
STONE="stone_bricks"
GLASS="glass"
PAVE="polished_andesite"
GOLD="yellow_terracotta"
WHITE="smooth_quartz"
FACES=("south","west","north","east")


class Plan(dict):
    def at(self,x,y,z,name):
        self[x,y,z]=name if ":" in name else "minecraft:"+name

    def fill(self,x,y,z,X,Y,Z,name):
        for a in range(x,X+1):
            for b in range(y,Y+1):
                for c in range(z,Z+1):self.at(a,b,c,name)

    def remove(self,x,y,z,X,Y,Z):
        for p in list(self):
            a,b,c=p
            if x<=a<=X and y<=b<=Y and z<=c<=Z:self.pop(p)

    def fit(self,x,y,z,part,face="south"):
        self.at(x,y,z,"jugcraft:yard_"+part+"[facing="+face+"]")

    def steps(self,x,y,z,mat,face,top=False):
        self.at(x,y,z,mat+"_stairs[facing="+face+(",half=top" if top else "")+"]")

    def lamp(self,x,z):
        self.at(x,1,z,"polished_blackstone")
        self.fill(x,2,z,x,3,z,"dark_oak_fence")
        self.at(x,4,z,DARK)
        self.fit(x,5,z,"light")

    def shell(self,x,X,z,Z,y,h,wall,wood=OAK):
        for a in range(x,X+1):
            for c in range(z,Z+1):
                if a not in (x,X) and c not in (z,Z):continue
                corner=a in (x,X) and c in (z,Z)
                self.fill(a,y,c,a,y+h-1,c,wood if corner else wall)
                self.at(a,y+h-1,c,wood if corner else DARK)

    def ridge(self,x,X,z,Z,y,walls,roof,step=1):
        """Overhanging gable, including both closed ends, ridge cap and shaded bargeboards."""
        for a in range(x-1,X+2):
            dist=min(a-x+1,X-a+1)
            top=y+dist//step
            if dist:
                for c in (z,Z):self.fill(a,y,c,a,top-1,c,walls)
            for c in range(z-1,Z+2):
                edge=c in (z-1,Z+1)
                material="spruce" if edge else roof
                if a==(x+X)//2:
                    self.at(a,top,c,material+"_slab")
                elif step==1 or dist%step==1:
                    self.steps(a,top,c,material,"east" if a<(x+X)//2 else "west")
                else:self.at(a,top,c,material+"_slab")

    def dial(self,x,y,z,turn):
        # Five across, with cropped corners and hands in relief against the pale face.
        dx,dz=((1,0),(0,1),(-1,0),(0,-1))[turn]
        for u in range(-2,3):
            for v in range(-2,3):
                rim=max(abs(u),abs(v))==2
                mat=DARK if abs(u)+abs(v)==4 else GOLD if rim else WHITE
                if (u,v) in ((0,1),(1,0)):mat="polished_blackstone"
                if (u,v)==(0,0):mat="glowstone"
                self.at(x+dx*u,y+v,z+dz*u,mat)


def street(p):
    p.fill(1,0,1,13,0,13,STONE)
    p.fill(2,0,2,12,0,10,"spruce_planks")
    p.fill(5,0,11,9,0,13,PAVE)
    for x in range(5,10):p.steps(x,0,14,"stone_brick","north")
    for x in (0,14):
        for z in (4,7,10):p.steps(x,0,z,"stone_brick","east" if x==0 else "west")
    for x in range(6,9):p.steps(x,0,0,"stone_brick","south")
    p.lamp(2,13)
    for x in (3,10,11):
        p.at(x,1,12,"moss_block")
        p.at(x,2,12,"flowering_azalea" if x!=10 else "azalea")


def shop(p,key):
    street(p)
    wall,trim,work,goods={
        "bread":("bricks","red_wool","crafting_table",["buns","cake","flour"]),
        "sail":("light_blue_terracotta","blue_wool","cartography_table",["clipper","line","buoy"]),
        "thread":("white_terracotta","purple_wool","loom",["form","cloth","spools"]),
        "clock":(STONE,"green_wool","smithing_table",["mantel","timer","gears"]),
    }[key]
    p.shell(2,12,2,10,1,5,wall)
    p.fill(3,5,3,11,5,9,"spruce_planks")
    for x in (2,12):
        for z in (4,5,8):
            p.fill(x,2,z,x,3,z,GLASS)
    for x in (5,6,9,10):
        p.fill(x,2,2,x,3,2,GLASS)
    # Shop windows with sill displays, visible from the street and the counter.
    for x in (3,4,5,9,10,11):
        p.fill(x,2,10,x,3,10,GLASS)
        p.fit(x,1,9,key+"_counter")
        p.steps(x,1,11,"spruce","north",True)
    p.remove(6,1,10,8,3,10)
    for x in (5,9):
        p.fill(x,1,10,x,4,10,OAK)
    p.fit(4,2,9,goods[0])
    p.fit(10,2,9,goods[1])
    p.fit(9,3,11,key+"_sign")
    for x in (4,5,7,8,9,10):p.fit(x,1,6,key+"_counter")
    # Gap at 6 for a player vendor. Owner can walk around the east end.
    p.fit(4,2,6,goods[2])
    p.fit(8,2,6,"bell")
    p.fit(10,2,6,"board")
    p.at(9,1,3,work)
    p.at(10,1,3,"crafting_table")
    p.at(11,1,3,"bookshelf")
    for x,z in ((6,4),(9,8)):p.at(x,4,z,"lantern[hanging=true]")
    p.fill(6,1,7,8,1,9,trim.replace("_wool","_carpet"))
    # Stair runs north from the aisle to a lit working loft. Leave headroom above each tread.
    for i in range(5):
        p.steps(3,1+i,7-i,"spruce","north")
        if i:p.fill(3,1,7-i,3,i,7-i,"spruce_planks")
    # Turn right on the top step, with an open landing to the east.
    p.remove(3,5,4,3,5,6)
    p.at(4,6,5,"spruce_fence")
    p.at(4,6,6,"spruce_fence")
    p.at(5,1,3,"lantern")
    for x in (2,12):
        for z in (4,5,8):p.steps(x+(-1 if x==2 else 1),1,z,"spruce","east" if x==2 else "west",True)
    for x in (4,5,9,10):p.steps(x,1,1,"spruce","south",True)
    # Furnish the loft along its edges. Leave the staircase landing and a through aisle.
    for x in (5,6):
        p.at(x,6,3,"bookshelf")
    for z in (7,8):
        p.at(3,6,z,"bookshelf")
    p.at(11,6,5,"barrel[facing=up]")
    for x in (7,8,9):
        p.at(x,6,5,trim.replace("_wool","_carpet"))
    p.at(10,6,4,"crafting_table")
    p.at(10,7,4,"lantern")
    if key in ("bread","thread"):
        for x in range(2,13):
            for z in (11,12):
                p.at(x,5 if z==11 else 4,z,trim if x%2==0 else "white_wool")
        for x in (2,12):p.fill(x,1,12,x,3,12,"spruce_fence")


def bakery(p):
    shop(p,"bread")
    p.shell(2,12,2,10,6,3,"white_terracotta")
    for x in (4,7,10):
        p.fill(x,6,10,x,7,10,GLASS)
        p.fill(x,6,2,x,7,2,GLASS)
    for x in (5,9):p.fill(x,6,10,x,9,10,OAK)
    p.ridge(2,12,2,10,9,"white_terracotta","brick")
    p.fill(7,9,10,7,14,10,OAK)
    for x in (4,10):
        p.steps(x,5,11,"spruce","north",True)
        p.fit(x,6,11,"light")
    for x in (5,9):p.fill(x,9,10,x,11,10,OAK)
    for x in (6,8):p.at(x,9,11,"dark_oak_slab[type=top]")
    p.at(7,9,11,DARK)
    p.fit(7,10,11,"light")
    for x in (6,8):p.fill(x,10,10,x,11,10,"yellow_stained_glass")
    for x in (2,12):p.fill(x,6,5,x,7,6,GLASS)
    p.fill(9,1,2,11,3,3,"bricks")
    for x in (9,10,11):p.at(x,2,3,"furnace[facing=south]")
    p.at(8,1,3,"crafting_table")
    p.fill(11,4,3,11,13,3,"bricks")
    p.at(11,14,3,"brick_wall")
    p.at(11,15,3,"brick_slab")
    p.fit(9,6,4,"bread_counter")
    p.fit(9,7,4,"flour")
    p.fill(7,6,8,10,6,8,"spruce_planks")
    p.fit(8,7,8,"buns","north")
    p.fit(10,7,8,"cake","north")
    for x in (7,9):p.steps(x,6,9,"spruce","south")


def chandlery(p):
    shop(p,"sail")
    p.shell(2,8,2,8,6,4,"light_blue_terracotta")
    p.remove(6,6,8,7,8,8)
    p.fill(4,7,8,4,8,8,GLASS)
    p.fill(4,7,2,6,8,2,GLASS)
    for x in (2,8):p.fill(x,7,4,x,8,6,GLASS)
    p.ridge(2,8,2,8,10,"birch_planks","dark_oak",2)
    p.fill(5,10,8,5,11,8,OAK)
    for x in range(2,13):p.at(x,6,10,"spruce_fence")
    for z in range(2,10):p.at(12,6,z,"spruce_fence")
    for x in range(9,12):p.at(x,6,2,"spruce_fence")
    p.at(2,6,9,"spruce_fence")
    p.fit(12,7,10,"light")
    p.fit(2,7,10,"light")
    p.fill(5,12,5,5,16,5,"spruce_fence")
    for i in range(3):
        p.fill(6+i,14+i,5,6+i,16,5,"red_wool" if i!=1 else "white_wool")
    for x in range(2,13):
        p.steps(x,5,11,"dark_oak","north")
        p.at(x,4,11,"blue_wool" if x%2 else "white_wool")
    p.fit(10,6,8,"sail_counter")
    p.fit(10,7,8,"clipper")
    p.fit(10,6,6,"line")
    p.at(6,6,4,"cartography_table")
    p.at(6,6,3,"barrel[facing=up]")
    p.fit(7,6,3,"buoy")
    for x in (3,4,5,9,10,11):p.at(x,5,10,"stripped_birch_log")
    p.at(6,9,6,"lantern[hanging=true]")
    p.at(6,10,6,"spruce_planks")


def tailor(p):
    shop(p,"thread")
    p.shell(2,12,2,10,6,4,"white_terracotta")
    for x in (2,5,9,12):
        p.fill(x,6,10,x,9,10,OAK)
    for x in (3,4,10,11):
        p.fill(x,7,10,x,8,10,"pink_stained_glass")
    for x in (4,7,10):p.fill(x,7,2,x,8,2,GLASS)
    for x in (2,12):p.fill(x,7,5,x,8,7,GLASS)
    # Bay window projects over the striped canopy.
    p.fill(6,5,10,8,5,12,DARK)
    p.remove(6,6,10,8,8,10)
    for x in (6,7,8):
        p.fill(x,6,12,x,8,12,GLASS)
        p.at(x,9,12,DARK)
        p.steps(x,10,12,"purpur","north")
        p.at(x,10,11,"purpur_block")
    for x in (6,8):
        p.fill(x,6,11,x,8,11,GLASS)
        p.fill(x,6,12,x,8,12,OAK)
    p.fill(6,9,11,8,9,11,DARK)
    p.fit(7,6,11,"thread_counter")
    p.fit(7,7,11,"form")
    p.ridge(2,12,2,10,10,"birch_planks","purpur",2)
    p.at(7,11,10,"magenta_stained_glass")
    for x in (3,4,10,11):p.at(x,6,11,"spruce_slab[type=top]")
    for x in (5,9):
        p.fill(x,7,11,x,8,11,"stripped_birch_log")
        p.at(x,9,11,DARK)
    p.at(7,10,12,"purpur_block")
    p.fit(7,11,12,"light")
    p.fill(7,6,3,9,6,3,"loom")
    p.fit(9,6,4,"thread_counter")
    p.fit(9,7,4,"spools")
    for x in (3,10,11):
        p.fit(x,6,9,"thread_counter","north")
        p.fit(x,7,9,"cloth" if x!=10 else "spools","north")
    p.at(5,6,8,"barrel[facing=up]")


def clockworks(p):
    shop(p,"clock")
    p.shell(2,12,2,10,6,3,"calcite")
    for x in (2,12):p.fill(x,7,4,x,7,8,GLASS)
    for x in (4,5,10,11):p.at(x,7,2,GLASS)
    p.ridge(2,12,2,10,9,"calcite","deepslate_tile",2)
    for x in range(2,13):p.steps(x,5,11,"waxed_oxidized_cut_copper","north")
    for x in (2,12):p.fill(x,1,11,x,4,11,OAK)
    for x in (3,4,10,11):p.at(x,7,10,"lime_stained_glass")
    p.fill(5,6,7,9,14,10,STONE)
    p.remove(6,6,7,8,12,9)
    p.fill(6,7,10,8,8,10,GLASS)
    p.dial(7,12,11,0)
    for x in (5,9):
        p.fill(x,6,10,x,14,10,OAK)
        p.fit(x,8,11,"light")
        p.at(x,7,11,DARK)
    cap(p,7,9,15,3)
    p.fit(7,6,8,"clock_counter")
    p.fit(7,7,8,"gears")
    for x,item in ((5,"mantel"),(6,"gears"),(7,"timer")):
        p.fit(x,6,3,"clock_counter")
        p.fit(x,7,3,item)
    for x in (5,9):p.fill(x,10,11,x,14,11,OAK)
    for x in (6,7,8):
        p.steps(x,9,12,"dark_oak","north",True)
        p.at(x,14,12,"dark_oak_slab[type=top]")
    p.at(7,12,12,"polished_blackstone_button[face=wall,facing=south]")


def cap(p,x,z,y,r):
    for i in range(r+1):
        d=r-i
        p.fill(x-d,y+i,z-d,x+d,y+i,z+d,"waxed_oxidized_cut_copper")
        if d>0:p.remove(x-d+1,y+i,z-d+1,x+d-1,y+i,z+d-1)
        if d:
            for j in range(1-d,d):
                for a,c,f in ((x+j,z+d,"north"),(x+j,z-d,"south"),(x+d,z+j,"west"),(x-d,z+j,"east")):
                    p.steps(a,y+i,c,"waxed_oxidized_cut_copper",f)
    p.at(x,y+r+1,z,"lightning_rod[facing=up]")


def exchange(p):
    p.fill(0,0,0,14,0,14,STONE)
    for i in range(15):
        for a,c,f in ((i,0,"south"),(i,14,"north"),(0,i,"east"),(14,i,"west")):
            p.steps(a,0,c,"stone_brick",f)
        for j in (-1,0,1):
            p.at(i,0,7+j,PAVE if i not in (0,14) else "stone_brick_stairs[facing="+("east" if i==0 else "west")+"]")
            p.at(7+j,0,i,PAVE if i not in (0,14) else "stone_brick_stairs[facing="+("south" if i==0 else "north")+"]")
    for x in (2,12):
        for z in (2,12):p.lamp(x,z)
    for x in (4,10):
        for z in (4,10):
            p.fill(x,1,z,x,5,z,OAK)
            p.at(x,1,z,STONE)
            p.at(x,5,z,DARK)
    for i,(x,z,dx,dz) in enumerate(((7,10,0,1),(4,7,-1,0),(7,4,0,-1),(10,7,1,0))):
        # Keep both walking axes open. Listings sit to the side on a staffed-height rail.
        face=FACES[i]
        a,c=x-3*dz,z+3*dx
        p.fit(a+dx,3,c+dz,"exchange_sign",face)
        for j,name in ((1,"board"),(2,"bell")):
            p.at(a+j*dz,1,c-j*dx,DARK)
            p.fit(a+j*dz,2,c-j*dx,name,face)
    # A striped canopy with open sides and a lantern-lit belfry. Each edge uses
    # the facing shop's colors when the four lots follow the example street.
    p.fill(4,6,4,10,6,10,DARK)
    p.remove(6,6,6,8,6,8)
    for x in (4,10):
        for z in (4,10):
            for s in (1,-1):
                p.at(x+s,5,z,DARK)
                p.at(x,5,z+s,DARK)
    for x in (5,9):
        for z in (5,9):
            p.fill(x,7,z,x,12,z,OAK)
            p.at(x,5,z,"lantern[hanging=true]")
            p.at(x,8,z,GOLD)
            p.at(x,11,z,GOLD)
    for i,tone in enumerate(("purple","green","red","blue")):
        dx,dz=((0,1),(-1,0),(0,-1),(1,0))[i]
        for r in (3,4,5):
            for j in range(1-r,r):
                a,c=7+r*dx+j*dz,7+r*dz-j*dx
                p.at(a,10-r,c,tone+"_wool" if j%2==0 else "white_wool")
                if r==5 and j%2==0:p.at(a,4,c,tone+"_wool")
            p.at(7+r*(dx+dz),10-r,7+r*(dz-dx),DARK)
        for j in (-1,0,1):p.at(7+2*dx+j*dz,12,7+2*dz-j*dx,DARK)
    # A flared gold bell on a dark yoke. A real hanging bell chimes below it.
    p.fill(6,9,6,8,9,8,GOLD)
    p.fill(7,10,7,7,11,7,"gold_block")
    p.at(7,8,7,"glowstone")
    p.at(7,7,7,"iron_chain[axis=y]")
    p.at(7,6,7,DARK)
    p.at(7,5,7,"bell[attachment=ceiling]")
    p.fill(5,12,7,9,12,7,DARK)
    cap(p,7,7,13,3)


BUILD={"yard_bread":bakery,"yard_sail":chandlery,"yard_thread":tailor,"yard_clock":clockworks,"yard_exchange":exchange}


def layout(key):
    p=Plan()
    BUILD[key](p)
    return p
