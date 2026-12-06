"""Public forecast hall and meridian telescope. Local origin at the centre of the pier."""
import math
from pathlib import Path
from home_dome import CATALOG,PATTERNS
from retro_game_shop import DATA_VERSION,nbt_bytes,state

OUT=Path(__file__).resolve().parents[1]/"src/main/resources/data/jugcraft/structure/town/observatory.nbt"
SIZE=(33,28,37)

def build():
    cells={}
    def put(x,y,z,k,**props):
        p=(x+16,y,z+16)
        assert all(0<=v<n for v,n in zip(p,SIZE)),(p,k)
        cells[p]=state(k if ":" in k else "minecraft:"+k,**props)
    def fill(x,y,z,X,Y,Z,k,**props):
        for a in range(x,X+1):
            for h in range(y,Y+1):
                for c in range(z,Z+1):put(a,h,c,k,**props)
    def art(x,y,z,k,f="south"):
        assert "dome_"+k in CATALOG
        put(x,y,z,"jugcraft:dome_"+k,facing=f,**({"lit":False,"optical":False} if k.startswith("clock_") else {}))
    def step(x,y,z,f,k="polished_andesite"):
        put(x,y,z,k+"_stairs",facing=f,half="bottom",shape="straight",waterlogged=False)
    def post(x,y,z):
        put(x,y,z,"dark_oak_fence",north=False,east=False,south=False,west=False,waterlogged=False)
    def bar(x,y,z):
        put(x,y,z,"iron_bars",north=False,east=False,south=False,west=False,waterlogged=False)
    stone="polished_deepslate"
    cream="smooth_sandstone"
    brick="bricks"
    # Continuous brick drum with recessed amber windows, stone belt courses and pilasters.
    for x in range(-14,15):
        for z in range(-14,15):
            r=math.hypot(x,z)
            if r>14.45:continue
            minor=min(abs(x),abs(z))
            put(x,0,z,stone if r>12.4 else ("polished_andesite" if r>10.5 else "smooth_stone"))
            if r>13.5 and minor not in (4,9):continue
            fill(x,1,z,x,12,z,"air")
            put(x,8,z,stone)
            if r<12.38:
                art(x,8,z,"stencil" if x==0 else "deck")
                continue
            pillar=minor in (4,9) or r>13.5
            for y in range(1,13):
                k=brick
                if pillar:k=stone if y<3 else cream
                elif 3<=y<=6 and minor in (0,1,2,6,7):
                    k="yellow_stained_glass" if y!=5 else "dark_oak_planks"
                if y in (1,8,11):k=stone
                if y in (2,7,12):k="waxed_cut_copper"
                if 9<=y<=10:k="waxed_weathered_cut_copper" if pillar else stone
                if 9<=y<=10 and not pillar and minor in (1,6):k="light_blue_stained_glass"
                put(x,y,z,k)
    # Copper gores. A solid ring between successive profiles closes diagonal gaps.
    last=12.7
    for y in range(13,27):
        outer=math.sqrt(max(0,13**2-(y-13)**2))
        inner=max(-1,math.sqrt(max(0,12.65**2-(y-12)**2))-.56)
        for x in range(-13,14):
            for z in range(-13,14):
                r=math.hypot(x,z)
                if r>max(last,outer)+.22:continue
                if r<inner or abs(x)<=2 and z>=-2:
                    put(x,y,z,"air")
                    continue
                a=math.atan2(x,z)
                rib=(abs(math.sin(a*4))*r<1.9 or abs(x)==3 and z>=-2 or z==-3 and abs(x)<4)
                art(x,y,z,"seam" if rib else "skin")
        last=outer
    for s in (-1,1):
        for z in range(-2,14):
            h=13+round(math.sqrt(max(0,169-z*z-9)))
            if z<=12:
                put(3*s,h,z,stone)
                if z%3==0:art(3*s,h+1,z,"signal")
        for x,z,f in [(s*5,12,"south"),(s*5,-12,"north"),(s*12,5,"east" if s>0 else "west"),(s*12,-5,"east" if s>0 else "west")]:
            dx=0 if abs(x)<10 else s
            dz=0 if abs(z)<10 else (1 if z>0 else -1)
            for y in range(1,13):put(x+dx,y,z+dz,stone if y in (1,8,12) else brick)
            for y in (4,10):art(x+2*dx,y,z+2*dz,"bulkhead",f)
            art(x+dx,13,z+dz,"signal")
    # Entrance canopy. Open central arch gives a straight view of the forecast.
    fill(-5,0,12,5,0,20,"polished_andesite")
    fill(-2,1,11,2,5,14,"air")
    fill(-1,6,12,1,6,14,"air")
    for s in (-1,1):
        for z in (13,17):
            fill(s*4,1,z,s*4,6,z,cream)
            put(s*4,1,z,stone)
            art(s*4,6,z,"bearing")
        for z in range(14,18):put(s*4,7,z,stone)
        art(s*4,4,18,"bulkhead")
        for z in range(14,20):
            if z!=17:put(s*5,1,z,stone if z in (14,19) else "azalea_leaves",**({} if z in (14,19) else {"persistent":True}))
        art(s*5,2,19,"signal")
    fill(-5,7,13,5,7,18,stone)
    for x in range(-5,6):
        y=8+(5-abs(x))//2
        fill(x,8,13,x,y,18,cream)
        fill(x,y,13,x,y,18,"waxed_weathered_cut_copper")
    art(0,9,18,"roundel")
    for z in range(4,21):put(0,0,z,"yellow_terracotta")
    # Pier and public chart. Six independent outputs separated to avoid cross-power.
    for y in range(1,8):
        fill(-2,y,-2,2,y,2,stone if y in (1,7) else cream)
    art(0,2,3,"board")
    art(0,4,2,"roundel")
    for x in (-2,2):
        art(x,3,3,"bulkhead")
        art(x,1,3,"grille")
    for i,(k,_,_) in enumerate(PATTERNS):
        x=4 if i<3 else -4
        z=4*(i%3-1)
        f="west" if x>0 else "east"
        put(x,1,z,stone)
        art(x,2,z,"clock_"+k,f)
        put(x,3,z,"redstone_lamp",lit=False)
        put(x,4,z,"waxed_cut_copper_slab",type="bottom",waterlogged=False)
        art(x,0,z,"stripe")
    for s in (-1,1):
        # Three abreast, inset by a full block from the shell. Both landings open north.
        for i in range(8):
            z=4-i
            for a in range(7,10):
                x=s*a
                if i:fill(x,1,z,x,i,z,brick)
                step(x,i+1,z,"north")
                fill(x,i+2,z,x,10,z,"air")
            for a in (6,10):
                x=s*a
                fill(x,1,z,x,i+1,z,stone)
                bar(x,i+2,z)
                if i in (0,7):put(x,i+3,z,"lantern",hanging=False,waterlogged=False)
        for x in range(6,11):
            if math.hypot(x,5)<12:bar(s*x,9,5)
        for x,z in ((7,7),(7,-6),(0,-9),(3,9)):
            put(s*x,7,z,"sea_lantern")
            put(s*x,6,z,"lantern",hanging=True,waterlogged=False)
        for z in (-6,0,6):
            if z:art(s*6,9,z,"signal")
    # Archive reading room and plate processing under the north gallery.
    for x,k in zip(range(-4,5),"locker archive bench bench bench bench bench archive locker".split()):art(x,1,-10,k)
    for x,k in zip(range(-2,3),"optics negative lamp log ticker".split()):art(x,2,-10,k)
    for x in (-3,0,3):art(x,4,-11,"poster")
    for x in (-2,2):art(x,1,-8,"seat","north")
    for x,k in zip(range(-2,3),"vent gauge switches bearing vent".split()):art(x,3,-2,k,"north")
    # Dome track and drives around the observing floor. Leave the stair exits clear.
    for x in range(-11,12):
        for z in range(-11,12):
            if 10.4<math.hypot(x,z)<11.2 and not (abs(x)>5 and -7<=z<=5):
                art(x,9,z,"rail","south" if abs(x)<abs(z) else "east")
    for s in (-1,1):
        for z,k in [(7,"motor"),(8,"rack"),(9,"signal")]:art(s*5,9,z,k,"north")
        for z in (-7,7):art(s*7,8,z,"stripe")
    # Massive independent pier, azimuth controls and continuous optical barrel.
    fill(-1,9,-1,1,10,1,stone)
    for y,k in enumerate(("drum","plate","cradle"),11):art(0,y,0,k)
    for z in range(-4,6):
        k={-4:"eyepiece",-2:"collar",0:"collar",3:"collar",5:"objective"}.get(z,"tube")
        art(0,14,z,k,"north" if z<0 else "south")
    art(0,15,-2,"finder")
    for s in (-1,1):
        f="west" if s<0 else "east"
        art(s,14,0,"axle",f)
        art(s*2,14,0,"weight" if s<0 else "bearing",f)
        art(s,11,0,"wheel",f)
        art(s,10,1,"gauge")
        art(s,9,1,"grille")
        art(s,13,0,"plate")
        for y in (11,12):art(s,y,-1,"plate")
        art(s,12,0,"bearing",f)
    # Observer's platform. Stairs enter from the west, scope extends above the east rail.
    fill(-2,12,-7,2,12,-5,stone)
    for x in (-2,2):
        for z in (-7,-5):fill(x,9,z,x,11,z,"dark_oak_log",axis="y")
        bar(x,13,-7)
    for x in range(-1,3):bar(x,13,-7)
    for i in range(4):
        for z in (-6,-5):
            step(-6+i,9+i,z,"east")
            if i:fill(-6+i,9,z,-6+i,8+i,z,stone)
    art(2,13,-5,"console","west")
    art(2,13,-6,"bench","west")
    art(2,14,-6,"lamp","west")
    for x,k in zip(range(-2,3),"locker bench console bench archive".split()):
        art(x,9,8,k,"north")
    art(-1,10,8,"relay")
    art(1,10,8,"meter")
    art(2,10,8,"rheostat")
    art(0,9,6,"seat")
    art(5,9,-6,"bench")
    art(5,10,-6,"camera")
    art(5,9,-7,"bench")
    art(5,10,-7,"hood")
    # Cove lights are embedded in the wall so overhead lines of sight stay open.
    for x,z in [(0,-11),(0,11),(-8,8),(8,8),(-8,-8),(8,-8),(-11,0),(11,0)]:
        put(x,11,z,"ochre_froglight",axis="y")
        put(x,8,z,"ochre_froglight",axis="y")
    # Ring of inset footlights and paired work lights on the bearing housing.
    for s in (-1,1):
        art(s,13,1,"bulkhead")
        art(s,13,-1,"bulkhead","north")
        art(3*s,14,0,"bulkhead","east" if s>0 else "west")
        for z in (-3,3):
            put(s*3,8,z,"ochre_froglight",axis="y")
            for dx,dz in ((1,0),(-1,0),(0,1),(0,-1)):
                art(s*3+dx,8,z+dz,"seam")
        # Pillar lights at eye level. Cables run back down inside the column.
        fill(s*5,9,1,s*5,12,1,"polished_blackstone_wall")
        put(s*5,13,1,"ochre_froglight",axis="y")
        put(s*5,14,1,"waxed_cut_copper_slab",type="bottom",waterlogged=False)
        art(s*5,9,1,"switches")
        for z in (-6,6):
            put(s*9,0,z,"waxed_cut_copper")
        # Public lobby maps, dado and a pair of reading counters in the archive.
        for z in (-1,1):
            art(s*2,4,z,"poster","east" if s>0 else "west")
            art(s*2,1,z,"grille","east" if s>0 else "west")
        for x in (1,2):art(s*x,6,2,"seam")
        for x in (4,5,6):
            art(s*x,1,-8,"archive" if x==6 else "bench")
            art(s*x,2,-8,("log","lamp","optics")[x-4])
        for x in (3,6):
            put(s*x,7,-7,"dark_oak_planks")
            put(s*x,6,-7,"iron_chain",axis="y",waterlogged=False)
            put(s*x,5,-7,"lantern",hanging=True,waterlogged=False)
        # Protective kerbs, stone buttresses and planted beds beside the entrance.
        for x in range(6,12):
            start=round(math.sqrt(196-x*x))
            end=19-(x-5)//2
            for z in range(start,end+1):
                edge=x==11 or z==end
                put(s*x,0,z,stone if edge else "moss_block")
                if edge:
                    put(s*x,1,z,"polished_andesite_slab",type="bottom",waterlogged=False)
                else:
                    put(s*x,1,z,"flowering_azalea" if (x+z)%3==0 else "azalea")
            if x in (7,10):
                z=start+1
                fill(s*x,1,z,s*x,2,z,stone)
                art(s*x,3,z,"signal")
        for z in (14,18):
            put(s*4,7,z,"chiseled_stone_bricks")
        for x in (2,3):
            put(s*x,8,18,"waxed_cut_copper")
        put(s*4,2,18,"polished_blackstone_brick_stairs",facing="north",half="bottom",shape="straight",waterlogged=False)
        for z in range(14,21):put(s*3,0,z,"waxed_cut_copper" if z%2==0 else stone)
        # Continuous iron rim edging the open shutter, tied into the cladding.
        for z in range(-2,13):
            h=13+round(math.sqrt(max(0,169-z*z-9)))
            nxt=13+round(math.sqrt(max(0,169-(z+1)**2-9)))
            for y in range(min(h,nxt),h+1):art(3*s,y,z,"plate")
    for z in (4,8,12,16):
        put(0,7,z,"ochre_froglight",axis="y")
    for x in (-1,1):
        put(x,7,1,"ochre_froglight",axis="y")
        art(x,1,3,"bench")
        art(x,2,3,"log" if x<0 else "lamp")
    for x in range(-4,5):
        put(x,0,-7,"waxed_weathered_cut_copper")
        put(x,7,-9,"dark_oak_planks")
    # Recessed plan drawings sit flush against their backing.
    for x in (-3,0,3):
        put(x,4,-12,brick)
        art(x,4,-11,"poster")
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
