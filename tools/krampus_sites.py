"""Three small, explorable winter landmarks. Coordinates relative to the front door and ground floor."""
from nouveau_nbt import write as nbt

WOOD="!mourning_planks"
LOG="stripped_dark_oak_log"
WALL="!bellstone"
GOLD="!gilt_bellstone"
RED="!wine_ribbon"
WHITE="!ash_mint"
DARK="!black_icing"
FIRE="!ember_glass"
GHOST="!ghostlight"
SNOW="snow_block"
JOIN="dark_oak_fence"
AIR="air"


class House:
    def __init__(self):
        self.cells={}

    def put(self,x,y,z,block,loot=None):
        self.cells[x,y,z]=(block,loot)

    def fill(self,x,y,z,X,Y,Z,block):
        for i in range(x,X+1):
            for j in range(y,Y+1):
                for k in range(z,Z+1):
                    self.put(i,j,k,block)

    def box(self,x,z,X,Z,h,siding):
        f=self.fill
        f(x,-3,z,X,-1,Z,WALL)
        f(x,0,z,X,0,Z,WOOD)
        f(x,1,z,X,h,Z,siding)
        f(x+1,1,z+1,X-1,h,Z-1,AIR)
        for i in (x,X):
            for k in (z,Z): f(i,0,k,i,h+1,k,LOG)
        f(x,h,z,X,h,Z,LOG)

    def pane(self,x,z,side=False):
        p=self.put
        p(x,2,z,FIRE)
        p(x,3,z,FIRE)
        dx,dz=side,-int(not side)
        p(x+dx,1,z+dz,"spruce_slab[type=top]")
        p(x+dx,4,z+dz,"dark_oak_slab")
        for sign in (-1,1):
            for y in (2,3): p(x+dx+sign*dz,y,z+dz+sign*dx,JOIN)

    def door(self,x,z,wide=1):
        f=self.fill
        f(x-wide,1,z-2,x+wide,3,z,AIR)
        f(x-wide-1,-3,z-2,x+wide+1,0,z-1,WALL)
        f(x-wide,0,z-2,x+wide,0,z-1,WOOD)
        # Carve a broad approach into uphill snow and carry the steps on a stone plinth.
        for depth in range(3,10):
            top=max(-2,3-depth)
            r=wide+1+(depth>=6)
            f(x-r,-3,z-depth,x+r,top,z-depth,WALL)
            f(x-r,top+1,z-depth,x+r,9,z-depth,AIR)
            for i in range(x-r+1,x+r):
                self.put(i,top,z-depth,"spruce_stairs[facing=south]" if depth<=5 else
                         ("polished_deepslate" if (i+depth)%3 else "cobbled_deepslate"))
            if depth in (3,6):
                for i in (x-r,x+r):
                    self.put(i,top+1,z-depth,LOG)
                    self.put(i,top+2,z-depth,"lantern")
        for sign in (-1,1):
            i=x+sign*(wide+1)
            f(i,1,z-1,i,3,z-1,LOG)
            self.put(i,4,z-1,GOLD)
            self.put(i,1,z-2,"lantern")
        f(x-wide,4,z-1,x+wide,4,z-1,LOG)

    def roof(self,x,z,r,back,y,steep=False):
        f=self.fill
        for dx in range(-r-1,r+2):
            rise=r+1-abs(dx)
            high=y+(rise if steep else rise//2)
            if abs(dx)<=r:
                for k in (z,back): f(x+dx,y,k,x+dx,high-1,k,WOOD)
            f(x+dx,high,z-2,x+dx,high,back+1,DARK)
            f(x+dx,high+1,z-2,x+dx,high+1,back+1,"snow[layers=3]")
            self.put(x+dx,high,z-2,RED if rise%2 else WHITE)
            if rise%3==1:self.put(x+dx,high-1,z-2,"soul_lantern[hanging=true]")

    def cache(self,x,z,site):
        self.put(x,1,z,"chest[facing=north]",site)
        self.put(x,0,z,GOLD)

    def parcel(self,x,z,height=1):
        for y in range(1,height+1):
            self.put(x,y,z,"!plum_parcel" if (x+y+z)%2 else "!black_parcel")

    def encode(self):
        axes=list(zip(*self.cells))
        mins=[min(a) for a in axes]
        sizes=[max(a)-min(a)+1 for a in axes]
        palette={}
        blocks=[]
        for xyz,(key,loot) in sorted(self.cells.items(),key=lambda q:(q[0][1],q[0][0],q[0][2])):
            entry={"pos":(9,(3,[v-m for v,m in zip(xyz,mins)])),"state":(3,palette.setdefault(key,len(palette)))}
            if loot:entry["nbt"]=(10,{"id":(8,"minecraft:"+key.partition("[")[0]),"LootTable":(8,"jugcraft:chests/"+loot)})
            blocks.append(entry)
        states=[]
        for key in palette:
            name,_,prop=key.partition("[")
            state={"id":(8,"jugcraft:krampus_"+name[1:] if name.startswith("!") else "minecraft:"+name)}
            if prop:state["properties"]=(10,{k:(8,v) for k,v in (x.split("=") for x in prop[:-1].split(","))})
            states.append(state)
        return nbt((10,"",{"DataVersion":(3,5023),"size":(9,(3,sizes)),"palette":(9,(10,states)),
                           "blocks":(9,(10,blocks)),"entities":(9,(10,[]))}))


def post():
    h=House()
    p,f=h.put,h.fill
    h.box(-5,0,5,8,5,RED)
    h.roof(0,0,5,8,5)
    h.door(-1,0,0)
    for x in (-4,3):h.pane(x,0)
    for z in (2,6):h.pane(5,z,True)
    # A crooked brick chimney, a stamped-letter sign and an outside return bin.
    f(-4,5,6,-3,10,7,"bricks")
    f(-4,10,6,-3,10,7,WALL)
    p(-4,11,6,"campfire")
    p(-1,5,-2,"!winter_ledger")
    f(5,-3,2,8,0,6,WALL)
    for z in (2,6):f(8,1,z,8,4,z,JOIN)
    f(6,5,2,8,5,6,WOOD)
    f(6,6,2,8,6,6,"snow")
    for z in range(3,6):h.parcel(7,z,1+z%2)
    # Sorting pigeonholes, scales, parcel chute and a ribbon carpet to the lost mail.
    f(-4,1,7,4,3,7,"chiseled_bookshelf[facing=north]")
    for x in (-3,0,3):p(x,2,7,FIRE)
    f(-4,1,4,0,1,4,"spruce_slab[type=top]")
    p(-4,2,4,"lantern")
    p(-2,2,4,"!ledger[facing=north]")
    p(0,2,4,"!raven[facing=north]")
    p(-3,1,6,"lectern[facing=north]")
    for z in (1,2,3):p(-1,1,z,"red_carpet")
    for x,z,n in [(4,2,2),(4,3,1),(3,6,1),(-4,1,2),(3,1,1)]:h.parcel(x,z,n)
    # Envelope above the door and a snow-capped red street posting box.
    for y,row in enumerate(["wwwww","wrrrw","rwrwr","rrwrr"]):
        for i,c in enumerate(row):p(i-3,5+y,-2,WHITE if c=="w" else RED)
    f(-5,0,-2,-4,2,-1,RED)
    f(-5,3,-2,-4,3,-1,"snow")
    p(-4,2,-3,"dark_oak_trapdoor[facing=north,open=true]")
    h.cache(1,6,"misfit_post")
    return h


def mill():
    h=House()
    p,f=h.put,h.fill
    h.box(-7,0,7,10,6,WOOD)
    h.roof(0,0,7,10,6)
    h.door(0,0)
    for x in (-5,5):h.pane(x,0)
    # A high weaving window looks over the entrance. Frame the overhang with hanging cloth.
    for x in range(-2,3):
        for y in range(6,9-abs(x)//2):
            p(x,y,0,FIRE if (x+y)%2 else GHOST)
    for x in (-6,-3,3,6):
        f(x,1,-1,x,5,-1,LOG)
        p(x,5,-2,GOLD)
        p(x,4,-2,"soul_lantern[hanging=true]")
    for x in (-4,4):
        for y in range(2,6):p(x,y,-1,RED if y!=3 else WHITE)
    # Mill wheel with four gold-capped spokes and a frozen flume.
    f(8,-3,0,12,-1,11,WALL)
    f(8,0,0,12,0,11,"packed_ice")
    for x in (8,12):f(x,0,0,x,0,11,WALL)
    for y in range(-4,5):
        for z in range(-4,5):
            r=y*y+z*z
            if 12<=r<=20:
                p(10,5+y,5+z,RED)
                p(11,5+y,5+z,"spruce_slab[type=top]")
            elif r<12 and (y*z==0 or abs(y)==abs(z)):p(10,5+y,5+z,LOG)
    f(6,5,5,11,5,5,"stripped_dark_oak_log[axis=x]")
    p(11,5,5,GOLD)
    # Thread spools with flanged ends, a working loom and an overhead run of woven ribbon.
    for x,z,color in [(-5,3,RED),(-5,7,WHITE),(5,3,"purple_wool"),(5,7,RED)]:
        f(x-1,1,z-1,x+1,1,z+1,WOOD)
        f(x,2,z,x,4,z,color)
        f(x-1,5,z-1,x+1,5,z+1,WOOD)
        p(x,6,z,FIRE)
        p(x//2,1,z,"loom[facing=north]")
    for z in range(1,10):
        p(0,1,z,"purple_carpet")
        if z>1:p(0,6+(z%4//2),z,RED)
    f(-6,1,9,6,2,9,"bookshelf")
    for x in (-6,-2,2,6):p(x,3,9,GHOST)
    p(-4,3,9,"!spindle[facing=north]")
    p(4,3,9,"!imp[facing=north]")
    h.cache(0,8,"ribbon_mill")
    h.parcel(3,9,3)
    h.parcel(-3,9,2)
    # Lean-to loading dock with a suspended lantern and stacked bales.
    f(-11,-3,2,-8,0,9,WALL)
    f(-11,0,2,-8,0,9,WOOD)
    f(-7,1,5,-7,3,6,AIR)
    for z in (2,9):f(-11,1,z,-11,4,z,LOG)
    f(-11,5,2,-8,5,9,RED)
    f(-11,6,2,-8,6,9,"snow")
    p(-10,4,5,"lantern[hanging=true]")
    h.parcel(-10,8,2)
    h.parcel(-9,8)
    return h


def belfry():
    h=House()
    p,f=h.put,h.fill
    h.box(-8,0,8,16,8,WALL)
    h.roof(0,0,8,16,8,True)
    h.door(0,0)
    # Clear a full arena. High windows alternate fire and cold glass.
    f(-7,1,1,7,8,15,AIR)
    for x in range(-6,7):
        for z in range(2,15):
            r=x*x+(z-8)**2
            p(x,0,z,GOLD if 29<=r<=37 else ("!cloven_tiles" if x==0 or z==8 or r<5 else "polished_deepslate"))
    for sign in (-1,1):
        for z in (3,8,13):
            f(sign*8,2,z,sign*8,6,z,GHOST)
            f(sign*8,3,z-1,sign*8,5,z-1,FIRE)
            f(sign*8,3,z+1,sign*8,5,z+1,FIRE)
        for z in (1,5,11,15):
            f(sign*7,1,z,sign*7,8,z,LOG)
            p(sign*7,6,z,GOLD)
        for x in (4,7):f(sign*x,2,0,sign*x,6,0,FIRE)
        # Front towers carry smaller gilded spires.
        x=sign*6
        f(x-1,7,-1,x+1,11,1,WALL)
        f(x-1,10,-1,x+1,10,1,GHOST)
        f(x-2,12,-2,x+2,12,2,DARK)
        f(x-1,13,-1,x+1,14,1,RED)
        p(x,15,0,GOLD)
        p(x,16,0,"soul_lantern")
    # The same illuminated bell can be read from the courtyard and from the altar.
    for z in (-1,15):
        for j,row in enumerate(("....g....","...ggg...","..gfffg..","..gfffg..",
                                "..gfffg..",".gfffffg.","ggggggggg","....f....")):
            for i,c in enumerate(row):
                p(i-4,12-j,z,{"g":WHITE,"f":FIRE,".":RED}[c])
        for x in (-5,5):
            f(x,1,z,x,10,z,LOG)
            for y in (3,8,10):p(x,y,z,GOLD)
    for x in (-6,-3,3,6):
        f(x,1,14,x,2,14,WALL)
        p(x,3,14,GHOST)
        p(x,4,14,"soul_lantern")
    for x in (-2,2):
        f(x,1,-2,x,4,-2,LOG)
        p(x,4,-3,GOLD)
    f(-2,4,-2,2,4,-2,DARK)
    # Open bell chamber straddles the ridge. The great bell has a lip, hollow underside and clapper.
    f(-3,15,5,3,15,11,DARK)
    f(-2,16,6,2,21,10,AIR)
    for x in (-3,3):
        for z in (5,11):f(x,15,z,x,22,z,LOG)
    f(-1,18,7,1,20,9,"cut_copper")
    for x in range(-2,3):
        for z in range(6,11):
            if abs(x)==2 or abs(z-8)==2:p(x,17,z,"cut_copper")
    p(0,17,8,"iron_chain")
    p(0,16,8,FIRE)
    p(0,21,8,GOLD)
    for i in range(5):
        r=4-i
        f(-r,22+i,8-r,r,22+i,8+r,DARK)
        f(-r,23+i,8-r,r,23+i,8+r,"snow")
    p(0,27,8,GOLD)
    p(0,28,8,GHOST)
    p(0,1,8,GOLD)
    for x in (-2,2):p(x,1,14,"!candelabrum[facing=north,lit=true]")
    h.cache(0,14,"silent_belfry")
    return h


def generate(data):
    dest=data/"structure"
    dest.mkdir(exist_ok=True)
    from hollow_houses import HOUSES
    from blackpine_hall import hall
    from hollow_waysides import FINDS
    for name,fn in {"misfit_post":post,"ribbon_mill":mill,"silent_belfry":belfry,"blackpine_hall":hall,**HOUSES,**FINDS}.items():
        (dest/(name+".nbt")).write_bytes(fn().encode())
