"""Current House. Public demonstration line and two side galleries, no auto-placement."""
from pathlib import Path
from home_works import CATALOG
from retro_game_shop import DATA_VERSION,nbt_bytes,state

OUT=Path(__file__).resolve().parents[1]/"src/main/resources/data/jugcraft/structure/town/current_house.nbt"
SIZE=(29,19,27)

def build():
    cells={}
    def put(x,y,z,k,**p):
        assert all(0<=v<n for v,n in zip((x,y,z),SIZE)),(x,y,z,k)
        cells[x,y,z]=state(k if ":" in k else "minecraft:"+k,**p)
    def fill(x,y,z,X,Y,Z,k,**p):
        for a in range(x,X+1):
            for h in range(y,Y+1):
                for c in range(z,Z+1):put(a,h,c,k,**p)
    def art(x,y,z,k,f="south",**p):
        assert "works_"+k in CATALOG,k
        put(x,y,z,"jugcraft:works_"+k,facing=f,**p)
    def slab(x,y,z,k,top=False):
        put(x,y,z,k+"_slab",type="top" if top else "bottom",waterlogged=False)
    def column(x,z,top):
        art(x,1,z,"base")
        for y in range(2,top):art(x,y,z,"column")
        art(x,top,z,"capital")
    def row(x,y,z,keys,f="south"):
        for i,k in enumerate(keys.split()):
            if k!="-":art(x+i,y,z,k,f)
    def hanging(x,y,z,length):
        for i in range(length):put(x,y-i,z,"iron_chain",axis="y",waterlogged=False)
        art(x,y-length,z,"globe")
    shale="deepslate_tiles"
    stone="polished_deepslate"
    copper="waxed_cut_copper"
    green="waxed_weathered_cut_copper"
    white="smooth_sandstone"
    fill(1,0,1,27,0,23,stone)
    fill(2,1,2,26,10,21,"air")
    # Two side aisles beneath low copper roofs and clerestory windows.
    for x in range(2,27):
        d=abs(x-14)
        for z in range(2,22):
            put(x,0,z,"polished_andesite" if d>6 else "smooth_stone")
            if d in (6,12) or z in (2,21):art(x,0,z,"tile")
            if d in (4,9):art(x,0,z,"grate")
            if d>=6:
                h=7+(12-d)//3
                put(x,h,z,green)
                if z%5==0:put(x,h,z,copper)
                if d in (8,9) and z%5 in (2,3):put(x,h,z,"glass")
                if d==12:
                    for y in range(1,h):
                        put(x,y,z,white if y>1 else shale)
                        if 2<=y<=5 and z%5 in (2,3):art(x,y,z,"lancet","east")
                        if y==6:art(x,y,z,"frieze","east")
                if z in (2,21):
                    for y in range(1,h):
                        put(x,y,z,white if y>1 else shale)
                        if 8<=d<=10 and y in (2,3,4,5):art(x,y,z,"transom" if y==5 else "lancet")
                        if y==6:art(x,y,z,"frieze")
            else:
                h=16-d//2
                fill(x,11,z,x,h-1,z,"air")
                put(x,h,z,copper if z%5==0 else green)
                if d<=1 and 3<z<20 and z%5:put(x,h,z,"glass")
                if z in (2,21):
                    fill(x,1,z,x,h-1,z,white)
                    for y in (1,7,13):put(x,y,z,stone)
                    if d<=3:
                        for y in range(8,13):
                            if d+abs(y-10)<=4:art(x,y,z,"rose" if d+abs(y-10)<=1 else "lancet")
                    if d==0:art(x,14,z,"rose")
                    if d in (3,4):
                        for y in range(2,6):art(x,y,z,"transom")
                    if z==21 and d<=1:fill(x,1,z,x,5,z,"air")
            if z in (2,21):
                put(x,h,z,shale)
                slab(x,h,z+(-1 if z==2 else 1),"waxed_cut_copper")
    for s in (-1,1):
        f="east" if s>0 else "west"
        inner="west" if s>0 else "east"
        x=14+6*s
        for z in range(2,22):
            fill(x,9,z,x,13,z,shale)
            for y in (10,11,12):art(x,y,z,"transom" if y==12 else "lancet",f)
            put(x,13,z,copper)
            slab(14+13*s,7,z,"waxed_weathered_cut_copper")
        for z in (3,7,12,17,20):
            column(x,z,9)
            art(x-s,4,z,"paired",inner)
            for dx in range(1,6):
                put(x+dx*s,6,z,"dark_oak_log",axis="x")
            hanging(x+3*s,5,z,1)
        for z in (3,7,12,17,20):
            # Knee braces carry the roof trusses above the lecture hall.
            for i in range(7):
                put(x-s*i,12,z,"dark_oak_log",axis="x")
                if i<4:put(x-s*i,9+i,z,copper)
                if i>0:put(x-s*i,12+i//2,z,"dark_oak_log",axis="x")
            for y in (13,14,15):put(14,y,z,"dark_oak_log",axis="y")
        for z in (4,9,14,19):
            column(14+13*s,z,6)
            art(14+11*s,4,z,"bullseye",inner)
        for d in (6,12):
            column(14+s*d,22,8 if d==12 else 13)
            art(14+s*d,4,23,"paired")
            art(14+s*d,9 if d==12 else 14,22,"globe")
            put(14+s*d,10 if d==12 else 15,22,shale)
        column(14+2*s,22,6)
        art(14+2*s,3,23,"bullseye")
        for d in (3,4,5,7,8,9,10,11):slab(14+s*d,1,22,"polished_deepslate")
        fill(14+4*s,0,24,14+4*s,0,26,stone)
        for d in range(5,12):
            x=14+s*d
            put(x,0,24,"moss_block")
            put(x,1,24,"flowering_azalea" if d%2 else "azalea")
        put(14+4*s,1,25,stone)
        put(14+4*s,2,25,"lantern",hanging=False,waterlogged=False)
    for x in range(10,19):
        for z in range(22,27):put(x,0,z,"polished_andesite")
    for x in range(11,18):
        art(x,7,22,"frieze")
        slab(x,8,22,"waxed_cut_copper")
    for x in range(13,16):art(x,6,22,"transom")
    for z in (7,12,17):
        hanging(14,11,z,3)
        for x in (11,17):hanging(x,11,z,2)
    for z in range(11,27):art(14,0,z,"tile")
    # A single isolated power line. No stored charge, command blocks, hidden generators or creative inputs.
    row(12,1,9,"bench bench bench bench bench")
    row(12,1,10,"bench bench bench bench bench")
    put(16,2,9,"jugcraft:hand_crank",facing="west",turning=False)
    put(15,2,9,"jugcraft:iron_shaft",axis="x",turning=False)
    put(14,2,9,"jugcraft:dynamo",facing="south")
    put(13,2,9,"jugcraft:ley_pylon",charged=False)
    art(13,2,10,"meter",band=0)
    art(13,3,9,"lamp",lit=False)
    for x in (14,15,16):art(x,1,10,"arrow","west")
    art(12,1,10,"return","west")
    # Real benches beside the teaching boards. Keep both stations reachable from the front aisle.
    for x in (10,18):
        for y in range(1,5):art(x,y,8,"porcelain")
        art(x,3,9,"magic" if x==10 else "power")
        art(x,4,9,"bullseye")
        art(x,1,9,"lectern")
    put(10,1,10,"jugcraft:lampwright_bench",facing="south",working=False)
    put(18,1,10,"crafting_table")
    # Diagram wall, demonstration table and instrument store.
    for x in range(10,19):
        for y in range(2,6):art(x,y,2,"porcelain")
        art(x,6,2,"frieze")
    row(11,4,3,"schematic board schematic board schematic board schematic")
    row(10,1,4,"drawer bench bench bench bench bench bench bench cabinet")
    row(10,2,4,"kit samples chalk lens prism crystal notebook bridge dial")
    # Clear aisle along the meridian, paired student desks to either side.
    for z in (13,17):
        for x in (10,11,12,16,17,18):
            art(x,1,z,"desk","north")
            art(x,1,z+1,"seat","north")
            if x%2==0:art(x,2,z,"notebook" if x%4 else "chalk","north")
    for s,studies in ((-1,"crystal lens capacitor electroscope prism coil samples bridge"),
                      (1,"winding armature flywheel bearing pulley wire insulators disconnect")):
        f="east" if s<0 else "west"
        x=14+10*s
        for i,k in enumerate(studies.split()):
            z=7+i
            art(x,1,z,"drawer" if i in (0,7) else "bench",f)
            art(x,2,z,k,f)
        art(x,1,15,"bench",f)
        art(x,2,15,"horseshoe" if s>0 else "dial",f)
        for z in (4,18):
            art(x,1,z,"cabinet",f)
            art(x,2,z,"kit",f)
        for z in (6,11,16):art(14+11*s,3,z,"schematic" if s>0 else "board",f)
    # A shallow copper canopy, planted borders and two low lamps mark the approach.
    for x in range(11,18):
        for z in (22,23):
            slab(x,6,z,"waxed_cut_copper",True)
    for s in (-1,1):
        x=14+3*s
        column(x,23,6)
        for d in range(5,12):
            a=14+s*d
            put(a,0,22,"moss_block")
            put(a,1,22,"flowering_azalea" if d in (6,10) else "azalea")
            slab(a,1,23,"polished_deepslate")
        for z in (24,25,26):
            for d in (1,2):put(14+s*d,0,z,"polished_andesite")
        art(x,1,26,"base")
        art(x,2,26,"bullseye")
    missing=set(CATALOG)-{v[0].split(":")[-1] for v in cells.values()}
    assert not missing,missing
    palette=sorted(set(cells.values()))
    index={v:i for i,v in enumerate(palette)}
    return dict(DataVersion=DATA_VERSION,size=list(SIZE),
        palette=[{"id":k,**({"properties":dict(p)} if p else {})} for k,p in palette],
        blocks=[dict(pos=list(p),state=index[v]) for p,v in sorted(cells.items())],entities=[])

if __name__=="__main__":
    OUT.parent.mkdir(parents=True,exist_ok=True)
    OUT.write_bytes(nbt_bytes(build()))
