"""Two adjoining high street shops. Coordinates measured from the northwest floor corner."""
from pathlib import Path
from home_market import CATALOG
from retro_game_shop import DATA_VERSION,nbt_bytes,state

OUT=Path(__file__).resolve().parents[1]/"src/main/resources/data/jugcraft/structure/town/rose_and_rye.nbt"
SIZE=(31,19,23)
FLOWERS="minecraft:pink_tulip minecraft:oxeye_daisy minecraft:peony minecraft:cornflower"
CAKES="jugcraft:red_velvet_cake_slice jugcraft:lemon_tart_slice jugcraft:apple_pie_slice jugcraft:coffee_cake_slice"

def build():
    cells,contents={},{}
    def put(x,y,z,k,**props):
        pos=x,y,z
        assert all(0<=v<n for v,n in zip(pos,SIZE)),pos
        cells[pos]=state(k if ":" in k else "minecraft:"+k,**props)
        contents.pop(pos,None)
    def fill(x,y,z,X,Y,Z,k,**p):
        for a in range(x,X+1):
            for h in range(y,Y+1):
                for c in range(z,Z+1):put(a,h,c,k,**p)
    def art(x,y,z,k,f="south",items=""):
        assert "market_"+k in CATALOG,k
        put(x,y,z,"jugcraft:market_"+k,facing=f)
        if items:
            contents[x,y,z]={"id":"jugcraft:food_display","items":[dict(id=i,count=1) for i in items.split()]}
    def row(x,y,z,names,f="south"):
        for i,k in enumerate(names.split()):
            if k!="-":art(x+i,y,z,k,f)
    def stair(x,y,z,k,f):
        put(x,y,z,k+"_stairs",facing=f,half="bottom",shape="straight",waterlogged=False)
    def slab(x,y,z,k,top=False):
        put(x,y,z,k+"_slab",type="top" if top else "bottom",waterlogged=False)
    def fence(x,y,z):
        put(x,y,z,"spruce_fence",north=False,east=False,south=False,west=False,waterlogged=False)
    def door(x,y,z,k,f="south"):
        for h in ("lower","upper"):
            put(x,y+int(h=="upper"),z,k+"_door",facing=f,half=h,hinge="left",open=False,powered=False)
    def light(x,y,z):
        put(x,y,z,"lantern",hanging=True,waterlogged=False)
    stone="polished_deepslate"
    white="smooth_sandstone"
    fill(0,0,0,30,0,22,"stone_bricks")
    fill(0,0,16,30,0,21,"polished_andesite")
    # Unequal ridges, matching shop bays, continuous cornice. Each entrance has a clear
    # aisle to the rear staircase and a glazed door onto its own first floor balcony.
    for left in (True,False):
        c=8 if left else 22
        door_x=c+(4 if left else -4)
        stair_x=c+(-4 if left else 4)
        trim="warped" if left else "dark_oak"
        wall="white_terracotta" if left else "bricks"
        fill(c-6,1,2,c+6,11,15,wall)
        fill(c-5,1,3,c+5,10,14,"air")
        fill(c-5,0,3,c+5,0,14,"birch_planks" if left else "spruce_planks")
        fill(c-6,6,2,c+6,6,15,"spruce_planks")
        for x in range(c-5,c+6):
            for z in range(11,16):art(x,0,z,"tile" if left else "floor")
        for x in (c-6,c-2,c+2,c+6):
            fill(x,1,15,x,10,15,"stripped_"+trim+("_stem" if left else "_log"),axis="y")
            fill(x,1,16,x,5,16,white)
            put(x,1,16,stone)
            put(x,5,16,"chiseled_sandstone")
            put(x,6,16,"waxed_cut_copper")
            slab(x,10,16,"spruce",True)
        for x in range(c-6,c+7):
            if x not in (c-6,c-2,c+2,c+6):
                slab(x,6,16,trim,True)
                for y in (2,3,4,8,9):put(x,y,15,"glass")
                put(x,1,15,"warped_planks" if left else "dark_oak_planks")
                slab(x,1,16,trim,True)
                art(x,5,16,"stripe" if left else "shade")
                if left:art(x,10,15,"arch")
            slab(x,11,16,trim)
        fill(door_x-1,1,15,door_x+1,3,16,"air")
        for x in (door_x-1,door_x+1):
            fill(x,1,15,x,3,15,trim+"_planks")
            art(x,3,16,"sconce" if left else "dial")
        put(door_x,3,15,"glass")
        door(door_x,1,15,trim)
        art(door_x+(2 if left else -2),4,17,"crest" if left else "bread_sign")
        door(c,7,15,trim)
        fill(c-2,6,16,c+2,6,17,trim+"_planks")
        for x in range(c-2,c+3):
            if abs(x-c)==2:
                fence(x,7,16)
                fence(x,7,17)
            else:
                put(x,7,17,trim+"_planks")
                art(x,8,17,"windowbox" if left else "trough",items=FLOWERS)
        for x in (c-4,c+4):
            for y in (2,3,8,9):fill(x-1,y,2,x+1,y,2,"glass")
        for z in (5,10,13):
            for y in (2,3,8,9):
                put(c+(-6 if left else 6),y,z,"glass")
        for z in (5,11):
            for x in (c-3,c+3):
                if abs(x-stair_x)>1 or z>9:art(x,5,z,"lantern" if left else "pendant")
                light(x,10,z)
        for i in range(6):
            z=10-i
            for x in (stair_x,stair_x+(1 if left else -1)):
                if i:fill(x,1,z,x,i,z,"spruce_planks")
                stair(x,i+1,z,trim,"north")
                fill(x,i+2,z,x,9,z,"air")
            x=c+(-2 if left else 2)
            fill(x,1,z,x,i+1,z,trim+"_planks")
            fence(x,i+2,z)
        for z in range(5,11):
            fence(c+(-2 if left else 2),7,z)
            fence(c+(-5 if left else 5),7,z)
        for x in (stair_x,stair_x+(1 if left else -1)):fence(x,7,11)
        put(c+(4 if left else -4),6,9,"ochre_froglight",axis="y")
        # Skylit florist roof and terracotta bakery gable.
        roof="waxed_weathered_cut_copper" if left else "brick"
        for dx in range(-7,8):
            x=c+dx
            h=11+(7-abs(dx))//(2 if left else 1)
            for z in range(1,17):
                if abs(dx)<7 and z in (2,15):fill(x,11,z,x,h,z,wall)
                if abs(dx)<6 and 2<z<15 and h>11:fill(x,11,z,x,h-1,z,"air")
                if left and 1<abs(dx)<6 and z in (4,5,7,8,10,11,13):put(x,h,z,"glass")
                elif left or dx==0:put(x,h,z,"waxed_weathered_cut_copper" if left else "bricks")
                else:stair(x,h,z,roof,"east" if dx<0 else "west")
            if abs(dx)<6:slab(x,h,17,trim)
        if left:
            for x in (c-3,c+3):fill(x,11,5,x,12,5,"dark_oak_log",axis="y")
            fill(c-4,12,5,c+4,12,5,"dark_oak_log",axis="x")
        else:
            fill(c-1,12,15,c+1,14,15,white)
            for x in (c-1,c,c+1):put(x,13,15,"yellow_stained_glass")
            put(c,14,15,"yellow_stained_glass")
            fill(c,15,15,c,17,15,"dark_oak_log",axis="y")
            fill(19,7,3,19,17,3,"bricks")
            put(19,18,3,"flower_pot")
        for z in (5,11):
            # Hang loft lights from a joist, never from empty roof space.
            fill(c-5,11,z,c+5,11,z,"dark_oak_log",axis="x")
    # The lane is a covered passage between shops.
    fill(15,5,2,15,5,15,"dark_oak_planks")
    for z in (4,9,14):light(15,4,z)
    # Flower shop. South-facing service counter with a gap behind the right return.
    row(6,1,11,"corner counter counter counter workbench")
    row(6,2,11,"roses bell - parcel ribbon")
    row(6,1,3,"pigeonholes workbench workbench corner counter counter workbench")
    row(6,2,3,"labels paper mister can seeds pots buckets")
    row(7,4,3,"dryer print shelf wreath shelf")
    art(9,5,3,"sprig")
    art(11,5,3,"sprig")
    art(13,3,9,"menu","west")
    row(3,1,13,"workbench counter corner")
    row(3,2,13,"foxglove fern daisy")
    row(7,1,14,"counter counter counter")
    art(7,2,14,"windowbox",items=FLOWERS)
    art(8,2,14,"lavender")
    art(9,2,14,"trough",items="minecraft:allium minecraft:blue_orchid minecraft:red_tulip minecraft:lily_of_the_valley")
    row(9,7,5,"workbench corner workbench counter")
    row(9,8,5,"moss twine terrarium fan")
    row(10,7,7,"stool delivery bulbs")
    row(4,7,13,"counter workbench workbench")
    row(4,8,13,"fern lavender daisy")
    for x in (10,11,12,13):art(x,7,12,"stool")
    for x in (10,11,12,13):
        art(x,7,13,"workbench")
        art(x,8,13,"seeds" if x%2 else "moss")
    # Bakehouse. The four real pastries on each stand can be collected and rearranged.
    row(20,1,11,"drawers oak oak block bin")
    row(20,2,11,"till - - dough scale")
    row(18,1,3,"bin oven block drawers block drawers oak")
    row(18,2,3,"sack dial mixer tins crocks starter whisks")
    art(19,3,3,"flue")
    art(19,4,3,"flue")
    art(19,5,3,"flue")
    row(20,4,3,"tickets mitts peel apron prices")
    row(18,1,6,"block block block")
    row(18,2,6,"pin sieve covered")
    row(18,1,8,"block block block")
    row(18,2,8,"rack bannetons timer")
    row(21,1,14,"oak oak oak")
    art(21,2,14,"steps","north",CAKES)
    art(22,2,14,"box")
    art(23,2,14,"tray","north","minecraft:bread jugcraft:dinner_roll minecraft:cookie jugcraft:apple_cider_donut")
    row(25,1,13,"drawers bin block")
    row(25,2,13,"bags cloth weight")
    for x in range(17,28):art(x,7,2,"dado")
    for x in (19,24):
        for z in ((6,12) if x==19 else (12,)):
            art(x,7,z,"table")
            art(x-1,7,z,"seat","east")
            art(x+1,7,z,"seat","west")
            art(x,8,z,"tray",items=CAKES)
    # Sidewalk planters, outdoor tables and overhead lights leave both entrances open.
    for x in (1,6,10,20,24,29):
        put(x,1,18,stone)
        art(x,2,18,"roses" if x<15 else "fern")
    for x in (4,26):
        art(x,1,20,"table")
        art(x-1,1,20,"seat","east")
        art(x+1,1,20,"seat","west")
        art(x,2,20,"daisy" if x<15 else "tray",items="" if x<15 else CAKES)
    for x in (0,15,30):
        put(x,1,21,stone)
        for y in (2,3,4):fence(x,y,21)
        put(x,5,21,"ochre_froglight",axis="y")
        slab(x,6,21,"dark_oak")
    # Panel the inside walls, trim the street windows and carry the same palette up to the loft.
    for left in (True,False):
        c=8 if left else 22
        accent="wainscot" if left else "dado"
        paper="rose_paper" if left else "grain_paper"
        for y in (1,7):
            for x in range(c-5,c+6):
                art(x,y,2,accent)
                for h in (y+1,y+2,y+3):
                    if cells[x,h,2][0]!="minecraft:glass":art(x,h,2,"beam" if x in (c-2,c+2) else paper)
            for x in (c-6,c+6):
                for z in range(3,15):
                    art(x,y,z,accent)
                    for h in (y+1,y+2,y+3):
                        if cells[x,h,z][0]!="minecraft:glass":art(x,h,z,"beam" if z%4==0 else paper)
            for x in (c-4,c,c+4):
                for u in range(x-1,x+2):art(u,y+3,14,"lace","north")
            for x in range(c-5,c+6):
                for z in (4,12):
                    if y==1 and z==4 and x in (4,5,25,26):continue
                    art(x,y+4,z,"beam")
            for x in (c-5,c+5):
                for z in (4,12):
                    if (x,z) not in ((3,4),(27,4)):art(x,y+3,z,"ivy","east" if x<c else "west")
        for x in (c-4,c+4):
            for u in range(x-1,x+2):
                art(u,7,16,"ledge")
                art(u,10,16,"swag")
            art(x,6,17,"shade_light")
        for x in (c-6,c+6):
            if x not in (14,16):art(x,4,17,"shade_light")
            art(x,8,16,"ivy")
        for x in (c-4,c+4):
            if x!=(12 if left else 18):
                for u in range(x-1,x+2):art(u,2,16,"windowbox",items=FLOWERS)
        for x in (c-3,c+3):
            art(x,10,11,"basket")
            art(x,10,5,"basket")
        art(c,12,16,"crown" if left else "wheat")
        for z in range(11,15):art(12 if left else 18,1,z,"green_runner" if left else "runner")
        for x in range(c-2,c+3):art(x,1,12,"green_runner" if left else "runner","west")
        for z in range(7,15):art(c,7,z,"green_runner" if left else "runner")
        for x in (c-5,c+5):
            if x!=13:art(x,4,9,"shade_light","east" if x<c else "west")
            art(x,9,9,"shade_light","east" if x<c else "west")
        for x in (c-1,c+1):
            for z in (5,11):light(x,10,z)
    # Counter details, stair trim, corner cabinets and the little upstairs tea service.
    art(8,2,11,"book")
    art(21,2,11,"napkins")
    art(22,2,11,"book")
    art(10,3,3,"wall_rack")
    art(22,3,3,"wall_rack")
    art(22,4,3,"peel")
    art(24,4,3,"prices")
    art(19,4,4,"bread_clock")
    art(21,10,14,"bread_clock","north")
    row(17,7,3,"drawers oak - block bin")
    row(17,8,3,"shakers tea - napkins cloth")
    for x in (17,27):
        art(x,9,12,"wall_rack","east" if x==17 else "west")
        art(x,9,6,"print","east" if x==17 else "west")
    row(6,7,3,"corner counter counter workbench")
    row(6,8,3,"fern lavender roses can")
    for x in (6,7,8,9):art(x,10,3,"swag")
    # Borders, bollards and clipped shrubs make a softer transition to the street.
    for x in range(31):
        if x%3==0:put(x,0,22,stone)
        if x not in (0,1,14,15,16,29,30):continue
        if x!=15:
            for z in range(2,16):
                if 13<x<17:continue
                put(x,0,z,"moss_block")
                put(x,1,z,"flowering_azalea_leaves" if z%4==0 else "azalea_leaves",persistent=True)
    for x in (2,7,9,13,17,21,23,28):
        put(x,1,21,"polished_blackstone_wall")
    missing=set(CATALOG)-{v[0].split(":")[-1] for v in cells.values()}
    assert not missing,missing
    palette=sorted(set(cells.values()))
    index={v:i for i,v in enumerate(palette)}
    return dict(DataVersion=DATA_VERSION,size=list(SIZE),
        palette=[{"id":k,**({"properties":dict(p)} if p else {})} for k,p in palette],
        blocks=[dict(pos=list(p),state=index[v],**({"nbt":contents[p]} if p in contents else {}))
                for p,v in sorted(cells.items())],entities=[])

if __name__=="__main__":
    OUT.parent.mkdir(parents=True,exist_ok=True)
    OUT.write_bytes(nbt_bytes(build()))
