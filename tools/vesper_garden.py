"""A walk-through botanical collection and open observation court. Operator template only."""
from pathlib import Path
from home_vesper import CATALOG,SPECIES
from retro_game_shop import DATA_VERSION,nbt_bytes,state

OUT=Path(__file__).resolve().parents[1]/"src/main/resources/data/jugcraft/structure/town/vesper_garden.nbt"
SIZE=(39,21,41)
GREEN="waxed_oxidized_cut_copper"
GOLD="waxed_cut_copper"
STONE="polished_deepslate"
WHITE="smooth_quartz"

def build():
    cells,contents={},{}
    def put(x,h,z,k,**props):
        assert all(0<=v<n for v,n in zip((x+19,h,z),SIZE)),(x,h,z,k)
        cells[x,h,z]=state(k if ":" in k else "minecraft:"+k,**props)
        contents.pop((x,h,z),None)
    def art(x,h,z,k,f="south"):
        assert "vesper_"+k in CATALOG,k
        put(x,h,z,"jugcraft:vesper_"+k,facing=f)
    def fill(x,y,z,X,Y,Z,k,**props):
        for a in range(x,X+1):
            for h in range(y,Y+1):
                for c in range(z,Z+1):put(a,h,c,k,**props)
    def pillar(x,z,h):
        art(x,1,z,"base")
        for y in range(2,h):art(x,y,z,"column")
        art(x,h,z,"crown")
    def light(x,h,z,k,length):
        for y in range(h-length,h):put(x,y,z,"iron_chain",axis="y",waterlogged=False)
        art(x,h-length-1,z,k)
    def row(x,h,z,keys,f="south"):
        for i,k in enumerate(keys.split()):
            if k!="-":art(x+i,h,z,k,f)
    def planter(x,h,z,keys):
        put(x,h,z,"jugcraft:market_trough",facing="south")
        contents[x,h,z]=dict(id="jugcraft:food_display",items=[dict(id="jugcraft:"+k,count=1) for k in keys])
    flowers=list(SPECIES)
    # Narrow ribs in weathered copper. The wings have lower roofs and open into the nave.
    for x in range(-16,17):
        d=abs(x)
        for z in range(10,31):
            height=16-(0,0,1,1,2,3,5)[d] if d<=6 else 10-(d-7)//2
            fill(x,1,z,x,height-1,z,"air")
            put(x,0,z,WHITE if d<6 else "birch_planks")
            if d in (2,6,15):put(x,0,z,GREEN)
            if d==0 and z%4==0:art(x,0,z,"star")
            if d==14:art(x,0,z,"grille")
            rib=z%5==0
            put(x,height,z,GREEN if rib or d in (0,6,16) else "glass")
            if rib and d<=6:put(x,height-1,z,GOLD)
            if rib and 1<=d<=6:
                prev=16-(0,0,1,1,2,3,5)[d-1]
                for h in range(height+1,prev+1):put(x,h,z,GREEN)
            elif 1<=d<=6:
                prev=16-(0,0,1,1,2,3,5)[d-1]
                for h in range(height+1,prev+1):put(x,h,z,"glass")
            if d>=8 and d%2==1:put(x,height+1,z,GREEN if rib else "glass")
            if d==6:
                put(x,10,z,GREEN)
                if rib:pillar(x,z,9)
            if d==16:
                if rib:pillar(x,z,height)
                else:
                    put(x,1,z,WHITE)
                    fill(x,2,z,x,height-1,z,"glass")
                    art(x,height-1,z,"vine")
            if z in (10,30):
                for y in range(1,height):
                    if d<=1 and y<=4:continue
                    if d in (2,6,11,16):art(x,y,z,"column")
                    elif y==1 or y==5:put(x,y,z,WHITE)
                    elif y==6 and d<=6:art(x,y,z,"vine")
                    elif d>=7 and y==4:art(x,y,z,"arch")
                    elif d<=5 and 7<=y<=13 and d+abs(10-y)<=3:
                        art(x,y,z,"star" if d==0 and y==10 else "pane")
                    else:put(x,y,z,"glass")
                put(x,height,z,GREEN)
    # Ridge lantern and copper finials bracket the tall central arch.
    for z in range(10,31):
        if z%5==0:
            for x in (-1,0,1):put(x,17,z,GOLD)
            light(0,15,z,"skylight",2)
        else:put(0,17,z,GREEN)
    for z in (10,30):
        art(0,18,z,"crown")
        art(0,19,z,"beacon")
        for s in (-1,1):
            art(s*2,4,z+(1 if z==30 else -1),"sconce","south" if z==30 else "north")
            for d in (6,11,16):
                h={6:12,11:9,16:7}[d]
                art(s*d,h,z,"beacon")
    # The visitor can read all eight live specimens from the centre. The open
    # gaps between pairs lead to the workrooms. Keep two blocks for the lupine.
    for i,k in enumerate(flowers):
        s=-1 if i<4 else 1
        z=13+5*(i%4)
        f="east" if s<0 else "west"
        x=s*4
        for dz in (-1,0,1):
            put(x,0,z+dz,"grass_block")
            for dx in (-1,1):art(x+dx,0,z+dz,"tile_"+k)
        for dz in (-1,1):put(x,1,z+dz,"short_grass")
        if k=="ravenquill_lupine":
            for y,half in ((1,"lower"),(2,"upper")):put(x,y,z,"jugcraft:"+k,half=half)
        else:put(x,1,z,"jugcraft:"+k,age=0 if i==0 else 2)
        art(s*3,1,z,"reader",f)
        art(s*5,1,z,"base")
        art(s*5,2,z,"column")
        art(s*5,3,z,"column")
        art(x,3,z,"press_"+k,f)
        light(x,14,z,"shade_"+k,7)
        art(s*5,4,z,"climber",f)
    for s in (-1,1):
        f="east" if s<0 else "west"
        for z in (12,17,22,27):
            art(s*15,1,z,"stand")
            art(s*15,2,z,("fern","palm","ivy","citrus")[(z-12)//5])
            art(s*15,4,z,"fan",f)
        for z in (15,20,25):
            art(s*6,4,z+1,"sconce")
            light(s*10,9,z,"shade_"+flowers[(z//5+(3 if s>0 else 0))%8],3)
        for z in range(11,30):
            if z%5 in (0,1):art(s*7,0,z,"checker")
        x=s*9
        art(x,1,28,"bench")
        planter(x,2,28,flowers[:4] if s<0 else flowers[4:])
        art(x+s,1,28,"stand")
        art(x+s,2,28,"topiary")
    # West potting room, east illustration studio. Leave a walkable circuit around each island.
    row(-13,1,14,"rack sink bench bench drawer cabinet")
    row(-11,2,14,"can mister tools pots")
    row(-13,1,21,"bench bench bench drawer bench bench")
    row(-13,2,21,"soil tray seeds labels twine basket")
    for x in (-12,-10,-8):art(x,4,21,"drying");fill(x,5,21,x,7,21,"iron_chain",axis="y",waterlogged=False)
    row(8,1,14,"cabinet desk desk desk desk drawer")
    row(8,2,14,"cloche journal palette loupe pressboard terrarium")
    for x in (9,11):art(x,1,15,"stool")
    row(8,1,21,"stand - tea - tea stand")
    row(8,2,21,"cactus - - - - lily")
    for x in (10,12):
        art(x,1,22,"seat","north")
        art(x,1,20,"seat","south")
    art(-2,1,26,"manual")
    art(2,1,26,"manual")
    # Open observation court. No roof, forecast lantern or trellis crosses the instrument's sky column.
    for x in range(-8,9):
        for z in range(1,10):
            if abs(x)+abs(z-7)>12:continue
            put(x,0,z,STONE if abs(x) in (3,8) or z==1 else "polished_andesite")
            if abs(x)==8 or z==1:art(x,1,z,"rail","east" if abs(x)==8 else "south")
    put(0,1,4,"jugcraft:observatory")
    for s in (-1,1):
        for z in (4,8):
            art(s*6,1,z,"gatepost")
            art(s*6,2,z,"beacon")
        art(s*3,1,5,"bench")
        art(s*3,2,5,"dial" if s<0 else "lunar")
        art(s*5,1,7,"basin" if s<0 else "rain")
    # Arrival garden. The path forks around the pool and rejoins at the doors.
    for x in range(-17,18):
        for z in range(31,41):
            d=abs(x)
            put(x,0,z,WHITE if d<=4 or z<=32 else "grass_block")
            if d==4 or (d<=4 and z in (34,38)):put(x,0,z,GREEN)
            if d>5 and z==33:art(x,1,z,"climber" if d%2 else "trellis")
            if d>5 and z in (34,35):put(x,1,z,"flowering_azalea" if d%3 else "azalea")
            if d<=1 and 35<=z<=37:
                put(x,0,z,GREEN)
                if max(d,abs(z-36))==1:put(x,1,z,"waxed_oxidized_cut_copper_slab",type="bottom",waterlogged=False)
            if d==5 and z in (33,39):
                art(x,1,z,"gatepost")
                art(x,2,z,"beacon")
    art(0,1,36,"fountain")
    art(0,2,36,"jet")
    # Fragrant borders soften the long glass walls. Keep the view through each bay.
    for s in (-1,1):
        for z in range(10,31):
            x=s*17
            put(x,0,z,"grass_block")
            put(x,1,z,"flowering_azalea" if z%4==0 else "azalea")
            if z%5==0:
                for h in (1,2,3):put(x,h,z,"azalea_leaves",persistent=True,distance=1,waterlogged=False)
        for d in range(6,17):
            x=s*d
            if d%5==1:
                art(x,1,31,"stand")
                art(x,2,31,"palm")
                art(x,4,31,"sconce")
            else:
                put(x,1,31,"moss_block")
                put(x,2,31,("allium","oxeye_daisy","cornflower")[d%3])
        for z in (36,37,38,39):
            for d in range(7,16):
                if (d+z)%3==0:put(s*d,1,z,("allium","blue_orchid","white_tulip")[d%3])
        for d in (7,11,15):
            art(s*d,1,35,"gatepost")
            art(s*d,2,35,"beacon")
        for z in (12,17,22,27):
            # Mount each fan against the glazing.
            put(s*16,4,z,GREEN)
        for x in range(7,15):
            art(x*s,1,11,"bench")
            art(x*s,2,11,("pots","tray","cloche","fern","labels","terrarium","twine","mister")[x-7])
            if x%3==1:art(x*s,3,11,"sconce")
        for z in (12,17,22,27):
            art(s*6,1,z,"stand")
            art(s*6,2,z,"palm" if z%2 else "ivy")
    missing=set(CATALOG)-{k.split(":")[-1] for k,_ in cells.values()}
    assert not missing,missing
    palette=sorted(set(cells.values()))
    index={v:i for i,v in enumerate(palette)}
    return dict(DataVersion=DATA_VERSION,size=list(SIZE),
        palette=[{"id":k,**({"properties":dict(p)} if p else {})} for k,p in palette],
        blocks=[dict(pos=[x+19,y,z],state=index[v],**({"nbt":contents[x,y,z]} if (x,y,z) in contents else {}))
                for (x,y,z),v in sorted(cells.items())],entities=[])

if __name__=="__main__":
    OUT.parent.mkdir(parents=True,exist_ok=True)
    OUT.write_bytes(nbt_bytes(build()))
