"""A placeable example shop for the Oriel set. No automatic placement in existing towns."""
from pathlib import Path
from home_oriel import CATALOG
from retro_game_shop import DATA_VERSION,nbt_bytes,state

OUT=Path(__file__).resolve().parents[1]/"src/main/resources/data/jugcraft/structure/town/night_house.nbt"
SIZE=(21,20,23)
def build():
    cells={}
    def put(x,y,z,k,**p):
        assert all(0<=a<n for a,n in zip((x,y,z),SIZE)),(x,y,z,k)
        cells[x,y,z]=state(k if ":" in k else "minecraft:"+k,**p)
    def fill(x,y,z,X,Y,Z,k,**p):
        for u in range(x,X+1):
            for v in range(y,Y+1):
                for w in range(z,Z+1):put(u,v,w,k,**p)
    def asset(x,y,z,k,f="south"):
        assert "jugcraft:oriel_"+k in {"jugcraft:"+i for i in CATALOG}
        put(x,y,z,"jugcraft:oriel_"+k,facing=f)
    def slab(x,y,z,k="dark_oak",half="bottom"):
        put(x,y,z,k+"_slab",type=half,waterlogged=False)
    def step(x,y,z,k,f,half="bottom"):
        put(x,y,z,k+"_stairs",facing=f,half=half,shape="straight",waterlogged=False)
    def door(x,y,z,f="south"):
        for h in ["lower","upper"]:put(x,y+(h=="upper"),z,"dark_oak_door",half=h,facing=f,hinge="left",open=False,powered=False)
    def lamp(x,y,z):put(x,y,z,"lantern",hanging=True,waterlogged=False)
    def post(x,y,z):put(x,y,z,"dark_oak_fence",north=False,south=False,east=False,west=False,waterlogged=False)
    def window(x,y,z,side=False):
        fill(x,y,z,x,y+1,z,"light_blue_stained_glass")
        if side:
            slab(x-1,y-1,z,"spruce","top")
            slab(x-1,y+2,z)
        else:
            slab(x,y-1,z+1,"spruce","top")
            slab(x,y+2,z+1)
    # Plinth and approach. The template omits empty exterior cells outside the walls.
    fill(2,0,3,18,0,17,"stone_bricks")
    fill(3,0,4,17,0,16,"spruce_planks")
    fill(2,0,18,18,0,19,"polished_andesite")
    fill(8,0,20,12,0,22,"stone_bricks")
    fill(2,1,3,18,5,17,"air")
    for x in (2,18):fill(x,1,3,x,4,17,"bricks")
    for z in (3,17):fill(2,1,z,18,4,z,"smooth_sandstone")
    for x in (2,6,9,11,14,18):
        for z in (3,17):fill(x,1,z,x,4,z,"dark_oak_log",axis="y")
    for z in (6,10,14):
        for x in (2,18):fill(x,1,z,x,4,z,"dark_oak_log",axis="y")
    for z in (7,8,12,13):window(2,2,z,True)
    for z in (5,8,9,12,13,15):fill(18,2,z,18,3,z,"light_blue_stained_glass")
    for x in (4,5,7,8,12,13,15,16):
        window(x,2,17)
        fill(x,2,3,x,3,3,"light_blue_stained_glass")
    door(10,1,17)
    asset(10,3,18,"sign")
    for x in (9,11):
        asset(x,2,18,"sconce")
        post(x,1,20)
        put(x,2,20,"lantern",hanging=False,waterlogged=False)
    for x in (3,17):
        put(x,1,19,"flowering_azalea_leaves",persistent=True,distance=7,waterlogged=False)
    fill(2,5,3,18,5,17,"dark_oak_planks")
    fill(3,5,4,17,5,16,"spruce_planks")
    # A copper canopy ties the shop windows to the open observing terrace.
    for x in range(2,19):
        step(x,5,18,"waxed_oxidized_cut_copper","north")
        slab(x,5,19,"waxed_weathered_cut_copper")
    for x in (2,6,14,18):
        fill(x,1,19,x,4,19,"stripped_dark_oak_log",axis="y")
        step(x,4,18,"dark_oak","south","top")
    for x in (5,15):lamp(x,4,19)
    # Two-wide stairs, bottom at z12 and upper landing at z7.
    for x in (3,4):
        for i in range(5):
            z=12-i
            fill(x,2+i,z,x,6,z,"air")
            if i:fill(x,1,z,x,i,z,"dark_oak_planks")
            step(x,1+i,z,"spruce","north")
            put(x,6,z,"air")
    for z in range(8,13):
        post(5,6,z)
        if z>=10:post(5,14-z,z)
    for x in (3,4):post(x,6,13)
    # Service counter, ledgers and a letter-writing bench.
    for x,k in enumerate(["counter","drawers","desk","mail","counter"],8):asset(x,1,8,k)
    for x,k in [(8,"bell"),(9,"seal"),(11,"tray"),(12,"ink")]:asset(x,2,8,k)
    for x,k in enumerate(["books","case","screen","counter","books","case","books"],7):
        asset(x,1,4,k)
        if k!="screen":asset(x,2,4,"books" if k=="books" else "case")
    asset(10,3,4,"lightbox")
    for x in (7,8,9,11,12,13):asset(x,3,4,"folios" if x%2 else "charts")
    for x in range(6,15):asset(x,4,4,"garland")
    for z in range(9,17):asset(10,1,z,"runner","north")
    for x in (8,9,11,12):
        for z in (10,14):asset(x,0,z,"tile")
    for x,k in enumerate(["postbag","charts","almanac","lamp"],14):
        asset(x,1,6,"table","west")
        asset(x,2,6,k)
    asset(15,1,8,"chair","north")
    asset(16,1,8,"stool","north")
    for z,k in [(10,"globe"),(12,"cards"),(14,"tea")]:
        asset(17,1,z,"table","west")
        asset(17,2,z,k,"west")
    asset(15,1,12,"cushion","east")
    for x,k in [(4,"vase"),(5,"incense"),(7,"hourglass"),(8,"cluster"),(12,"orrery"),(13,"lantern"),(15,"moon_model"),(16,"armillary")]:
        asset(x,1,16,"stand","north")
        asset(x,2,16,k)
    for x in (6,14):asset(x,4,16,"curtain","north")
    for x,z,k in [(7,12,"mobile"),(13,12,"pendant"),(10,6,"pendant")]:asset(x,4,z,k)
    for x,z in [(4,5),(16,5),(5,14),(16,14),(10,10)]:lamp(x,4,z)
    # Upper atelier. The long east balcony shares the workshop floor.
    fill(2,7,3,12,10,17,"air")
    for x in (2,12):fill(x,6,3,x,9,17,"smooth_sandstone")
    for z in (3,17):fill(2,6,z,12,9,z,"smooth_sandstone")
    for x in (2,5,9,12):
        for z in (3,17):fill(x,6,z,x,10,z,"dark_oak_log",axis="y")
    for z in (6,10,14):
        for x in (2,12):fill(x,6,z,x,10,z,"dark_oak_log",axis="y")
    for z in (4,5,8,9,12,13,15,16):
        window(2,7,z,True)
        fill(12,7,z,12,8,z,"light_blue_stained_glass")
    for x in (3,4,6,7,8,10,11):
        window(x,7,17)
        fill(x,7,3,x,8,3,"light_blue_stained_glass")
    door(12,6,11,"east")
    asset(13,8,11,"sconce","east")
    for z in range(3,18):post(18,6,z)
    for x in range(13,18):
        for z in (3,17):post(x,6,z)
    for z in (3,10,17):put(18,7,z,"lantern",hanging=False,waterlogged=False)
    for x,z,k in [(16,6,"telescope"),(16,14,"transit"),(14,15,"sundial"),(15,5,"sextant")]:
        asset(x,6,z,"stand","west")
        asset(x,7,z,k,"south" if z>10 else "north")
    asset(15,6,13,"stool")
    # A complete lunar cycle over the specimen wall, running west to east
    # from the point of view of a reader looking north.
    for i in range(8):asset(i+4,8,4,"phase_"+str(i))
    for x,k in enumerate(["meteor","balance","lens","eclipse","comet","chronometer"],6):
        asset(x,6,4,"counter")
        asset(x,7,4,k)
    asset(11,8,9,"quadrant","west")
    for x in (6,7,8):
        asset(x,6,15,"table","north")
    for x,k in [(6,"lamp"),(7,"almanac"),(8,"tea")]:asset(x,7,15,k,"north")
    for x in (6,8):asset(x,6,13,"chair")
    for z in (5,10,15):
        fill(2,10,z,12,10,z,"dark_oak_log",axis="x")
        for x in (5,10):lamp(x,9,z)
    # Tall patinated gable, short chimney, a brass star set in the front tympanum.
    for x in range(1,14):
        y=15-abs(7-x)
        if 2<=x<=12:
            for z in (3,17):fill(x,10,z,x,y,z,"dark_oak_planks")
        for z in range(2,19):
            if x==7:slab(x,15,z,"waxed_oxidized_cut_copper")
            else:step(x,y,z,"dark_oak" if z in (2,18) else "waxed_oxidized_cut_copper" if (x+z)%5 else "waxed_weathered_cut_copper","east" if x<7 else "west")
            if 2<=x<=12 and x!=7:put(x,y-1,z,"dark_oak_planks")
    for dx,dy in [(0,0),(-1,0),(1,0),(0,-1),(0,1)]:put(7+dx,11+dy,17,"ochre_froglight",axis="y")
    for dx,dy in [(-1,-1),(1,-1),(-1,1),(1,1)]:put(7+dx,11+dy,17,"waxed_cut_copper")
    fill(10,10,6,10,15,6,"bricks")
    put(10,16,6,"chiseled_stone_bricks")
    slab(10,17,6,"deepslate_tile")
    # Copper-clad roof ribs and two glazed roof lights over the writing loft.
    for z in (4,10,16):
        for x in range(1,14):
            y=15-abs(7-x)
            if x==7:slab(x,y,z,"waxed_cut_copper")
            else:step(x,y,z,"waxed_cut_copper","east" if x<7 else "west")
    for z in (7,8,12,13):
        for x in (4,5,9,10):
            y=15-abs(7-x)
            if (x,z)==(10,7):continue
            put(x,y,z,"light_blue_stained_glass")
            put(x,y-1,z,"air")
    # Pots and greenery at the threshold and across the balcony. Leave
    # the middle three blocks of the approach clear for players.
    for x in (4,5,15,16):
        put(x,0,20,"bricks")
        put(x,1,20,"flowering_azalea_leaves",persistent=True,distance=7,waterlogged=False)
        put(x,2,20,"potted_cornflower" if x%2 else "potted_white_tulip")
    for x in (3,6,14,17):
        put(x,0,20,"chiseled_stone_bricks")
        put(x,1,20,"mossy_stone_brick_wall",up=True,north="none",south="none",east="none",west="none",waterlogged=False)
    for x in (2,7,13,18):
        put(x,0,20,"moss_block")
        put(x,1,20,"azalea")
    for x in (8,12):
        for z in (20,21,22):put(x,0,z,"polished_andesite")
    for x in (4,7,10):
        put(x,7,18,"potted_azalea_bush" if x!=7 else "potted_cornflower")
    for x in (14,16):
        put(x,6,16,"flowering_azalea_leaves",persistent=True,distance=7,waterlogged=False)
    for x,z in ((7,11),(8,11),(7,12),(8,12)):asset(x,5,z,"tile")
    missing=set(CATALOG)-{k[0].split(":")[-1] for k in cells.values()}
    assert not missing,missing
    palette=sorted(set(cells.values()))
    index={v:i for i,v in enumerate(palette)}
    return dict(DataVersion=DATA_VERSION,size=list(SIZE),
        palette=[{"id":k,**({"properties":dict(p)} if p else {})} for k,p in palette],
        blocks=[dict(pos=list(p),state=index[v]) for p,v in sorted(cells.items())],entities=[])

if __name__=="__main__":
    OUT.parent.mkdir(parents=True,exist_ok=True)
    OUT.write_bytes(nbt_bytes(build()))
