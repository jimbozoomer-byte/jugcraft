"""A furnished timber inn with a day bakery and an all-night supper counter."""
from pathlib import Path
from home_kettle import CATALOG
from retro_game_shop import DATA_VERSION,nbt_bytes,state

OUT=Path(__file__).resolve().parents[1]/"src/main/resources/data/jugcraft/structure/town/copper_kettle.nbt"
SIZE=(25,17,23)

def build():
    cells,contents={},{}
    def put(x,h,z,k,**p):
        assert all(0<=v<n for v,n in zip((x,h,z),SIZE)),(x,h,z,k)
        cells[x,h,z]=state(k if ":" in k else "minecraft:"+k,**p)
        contents.pop((x,h,z),None)
    def fill(x,y,z,X,Y,Z,k,**p):
        for a in range(x,X+1):
            for h in range(y,Y+1):
                for c in range(z,Z+1):put(a,h,c,k,**p)
    def art(x,h,z,k,f="south"):
        if ":" not in k:k="jugcraft:kettle_"+k
        put(x,h,z,k,facing=f)
    def row(x,h,z,keys,f="south"):
        for i,k in enumerate(keys.split()):
            if k!="-":art(x+i,h,z,k,f)
    def light(x,y,z,length):
        for h in range(y-length,y):put(x,h,z,"iron_chain",axis="y",waterlogged=False)
        art(x,y-length-1,z,"pendant")
    beam="dark_oak_log"
    base="deepslate_bricks"
    red="waxed_cut_copper"
    roof="dark_prismarine"
    fill(1,0,1,23,0,19,base)
    fill(2,0,2,22,0,18,"spruce_planks")
    fill(2,1,2,22,6,18,"air")
    for x in range(1,24):
        for z in range(1,20):
            d=abs(z-10)
            h=13-d
            put(x,h,z,red if d==0 else roof)
            put(x,h,z+d//9*(1 if z>10 else -1),roof if d else red)
            if d>=8:continue
            for y in range(1,h):
                edge=x in (2,22) or d==7
                post=(x in (2,7,10,14,17,22) and d==7) or (x in (2,22) and z in (6,10,14))
                if edge:
                    k=beam if post else base if y==1 else "white_terracotta"
                    if y in (5,6) or (x in (2,22) and y==9):k=beam
                    if not post and y in (2,3,4):k="glass"
                    if edge and d==7 and abs(x-12)<=1 and y<=4:k="air" if z==17 else "bricks"
                    put(x,y,z,k)
                else:put(x,y,z,"air")
                if x in (7,17) and y==6:put(x,y,z,beam,axis="z")
                if x in (7,17) and y==h-1:put(x,y,z,beam,axis="x")
            if d<7 and x in (4,5,10,11,13,14,19,20) and d in (2,3):put(x,h,z,"glass")
    # Crossing entrance gable above the porch.
    for x in range(8,17):
        h=10-abs(x-12)
        for z in range(13,21):
            if 13-abs(z-10)>h:continue
            put(x,h,z,red)
            if z==17:
                for y in range(6,h):put(x,y,z,beam if y==6 or x==12 else "white_terracotta")
            if z==20:put(x,h,z,"waxed_cut_copper_slab",type="top",waterlogged=False)
    for x in (9,15):
        fill(x,1,19,x,6,19,beam)
        put(x,1,19,base)
        put(x,6,20,beam,axis="z")
        light(x,6,20,1)
    fill(9,0,20,15,0,22,"stone_bricks")
    for x in (3,4,5,6,8,16,18,19,20,21):
        put(x,1,18,"moss_block")
        put(x,2,18,"poppy" if x%2 else "oxeye_daisy")
    for x in (10,14):
        art(x,3,18,"bakery" if x==10 else "supper")
    for x in (11,12,13):put(x,5,19,beam,axis="x")
    put(12,5,18,beam,axis="z")
    art(12,4,19,"sign")
    # Masonry hearth, lit recess, projecting mantel and continuous chimney.
    fill(11,1,3,13,6,4,"bricks")
    fill(12,7,3,12,14,3,"bricks")
    put(12,15,3,"brick_slab",type="bottom",waterlogged=False)
    put(12,1,4,"campfire",lit=True,signal_fire=False,waterlogged=False,facing="south")
    put(12,2,4,"air")
    for x in (11,12,13):put(x,3,5,"dark_oak_slab",type="top",waterlogged=False)
    art(12,4,5,"lamp")
    for z in range(6,18):art(12,1,z,"runner")
    # Leave a full two-block aisle behind both counters. Existing residents
    # provide the services in town. The portable example never duplicates NPCs.
    for x in (4,5,6,7,8,16,17,18,19,20):
        art(x,1,4,"drawer" if x in (5,19) else "bar")
        art(x,1,8,"corner" if x in (4,8,16,20) else "bar")
        put(x,5,4,beam,axis="x")
        if x not in (6,18):art(x,3,4,"back" if x>=16 else "jugcraft:market_kitchen_shelf")
        if x in (5,7,17,19):art(x,1,9,"seat","north")
    for x in (6,18):
        art(x,3,4,"bakery" if x==6 else "supper")
        light(x,10,7,4)
    row(4,2,4,"cover scales jugcraft:market_oven napkins lamp")
    row(16,2,4,"lamp kettle cups pot sugar")
    row(4,2,8,"scales - jugcraft:market_tray cover bell")
    row(16,2,8,"bell book pot cups kettle")
    contents[6,2,8]=dict(id="jugcraft:food_display",items=[dict(id=k,count=1) for k in
        ("minecraft:bread","minecraft:cookie","jugcraft:apple_pie_slice","jugcraft:cranberry_pie_slice")])
    art(15,3,4,"keys")
    for s in (-1,1):
        for x in (12+s*5,12+s*7):
            art(x,1,13,"booth")
            art(x,1,14,"table")
            art(x,1,15,"booth","north")
            art(x,2,14,"tray")
        x=12+s*6
        art(x,1,14,"table")
        art(x,2,14,"lamp")
        light(x,9,14,3)
        for z in (7,11,15):
            x=12+s*9
            art(x,1,z,"drawer")
            art(x,2,z,"jugcraft:vesper_fern" if z!=11 else "lamp")
        for z in (6,10,14):
            x=12+s*10
            art(x,4,z,"jugcraft:vesper_sconce","west" if s>0 else "east")
    for z in (8,12):
        put(12,12,z,beam)
        light(12,12,z,5)
    # Tie the overhanging roof courses together. A full timber lip closes the
    # gaps visible under the porch when approaching from the road.
    for x in range(8,17):
        h=10-abs(x-12)
        for z in range(13,21):
            if 13-abs(z-10)>h:continue
            put(x,h,z,red)
            if z==20:put(x,h-1,z,beam,axis="z")
            elif h>13-abs(z-10):put(x,h-1,z,beam,axis="z")
        if x not in (9,15):
            put(x,h,21,"waxed_cut_copper_slab",type="bottom",waterlogged=False)
    for x in (9,15):
        put(x,6,20,beam,axis="z")
        put(x,7,21,"waxed_cut_copper_slab",type="bottom",waterlogged=False)
    for x in range(10,15):
        put(x,6,19,beam,axis="x")
    put(12,6,17,"jugcraft:vesper_star",facing="south")
    fill(11,5,17,13,5,19,beam,axis="z")
    for x in (10,14):
        fill(x,1,16,x,4,16,beam)
        art(x,4,15,"jugcraft:vesper_sconce","north")
    # Projecting window boxes, deep mullions, red awnings and stone footing.
    for side in (-1,1):
        for z in (4,8,12,16):
            put(12+side*10,2,z,beam)
            put(12+side*10,3,z,beam)
            put(12+side*10,4,z,beam)
        x=12+side*7
        for u in range(x-2,x+3):
            put(u,4,19,"red_wool" if (u-x)%2==0 else "white_wool")
            put(u,4,20,"red_carpet" if (u-x)%2==0 else "white_carpet")
            put(u,3,20,"spruce_slab",type="top",waterlogged=False)
            put(u,0,18,"stone_bricks")
            put(u,1,19,"spruce_trapdoor",facing="south",half="bottom",open=True,powered=False,waterlogged=False)
        for u in (x-2,x+2):
            fill(u,1,18,u,4,18,beam)
            put(u,3,19,beam,axis="z")
            put(u,1,18,base)
        for u in (x-1,x,x+1):
            put(u,1,18,"moss_block")
            put(u,2,18,"red_tulip" if u==x else "oxeye_daisy")
        fill(x,2,17,x,4,17,beam)
        # Lantern posts frame a clear route between the street and both bars.
        u=12+side*4
        put(u,0,22,base)
        art(u,1,22,"jugcraft:vesper_gatepost")
        art(u,2,22,"jugcraft:vesper_beacon")
        for z in range(18,23):
            u=12+side*10
            put(u,0,z,"grass_block")
            put(u,1,z,"flowering_azalea" if z%2 else "azalea")
        for z in (4,9,13,16):
            u=12+side*11
            put(u,0,z,"moss_block")
            put(u,1,z,"flowering_azalea")
        # Posts carry the dining room lamps. Leave the service aisle open.
        for z in (8,15):
            u=12+side*3
            fill(u,1,z,u,5,z,beam)
            put(u,1,z,base)
            art(u-side,4,z,"jugcraft:vesper_sconce","west" if side>0 else "east")
        fill(12+side*3,6,7,12+side*3,6,16,beam,axis="z")
        for z in (8,15):fill(min(12+side*5,12+side*3),6,z,max(12+side*5,12+side*3),6,z,beam,axis="x")
    # The flue sits directly over the hearth. Detail its collar and raised cap.
    fill(12,5,4,12,14,4,"bricks")
    for x in (11,13):
        put(x,13,4,"brick_slab",type="top",waterlogged=False)
    put(12,15,4,"brick_slab",type="bottom",waterlogged=False)
    for x in (11,13):put(x,1,5,"barrel",facing="up",open=False)
    missing=set(CATALOG)-{k.split(":")[-1] for k,_ in cells.values()}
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
