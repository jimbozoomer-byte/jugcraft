"""Fit the five western businesses and reserve two optional community improvements."""
import gzip
import json
from western_city_outdoors import AIR, DATA, ORIGIN, write_plan
from town_voxels import S, Voxels

POSTS = ((-114,-29,119),(-114,-29,158),(-65,-11,152),(-181,-47,120),(-163,-47,153))


def business_interiors():
    v = Voxels()
    # The open side of each kiosk faces the public aisle. The clerk can see across all three.
    for x, cloth in ((-124,"green"),(-114,"red"),(-104,"blue")):
        for xx in (x-2,x+2):
            v.box(xx,-29,126,xx,-27,126,S("stripped_spruce_log",axis="y"))
        for xx in range(x-2,x+3):
            for z in (125,126,127):
                v.set(xx,-26,z,S(("white" if (xx-x)%2 else cloth)+"_wool"))
            v.set(xx,-29,125,S("spruce_planks"))
            v.set(xx,-28,125,S("dark_oak_slab",type="bottom"))
        v.set(x,-27,127,S("lantern",hanging=True))
    # Timber parcel bins and red sorting shelves. No accessible inventory in sample displays.
    v.box(-119,-29,160,-111,-29,160,S("stripped_spruce_log",axis="x"))
    v.box(-119,-28,160,-111,-28,160,S("dark_oak_slab",type="bottom"))
    for x in (-118,-115,-112):
        v.set(x,-29,164,S("spruce_planks"))
        v.set(x,-28,164,S("red_carpet"))
    v.set(-109,-29,160,S("anvil",facing="west"))
    # Saddler's bench and removable halters; the low southern aisle remains clear for large mounts.
    v.box(-64,-11,155,-60,-11,155,S("dark_oak_planks"))
    for x in (-64,-62,-60):
        v.set(x,-10,155,S("polished_andesite_slab",type="bottom"))
    # Finished dining setting and the portrait studio's brass-trimmed gallery plinth.
    v.set(-181,-47,125,S("jugcraft:household_oak_table"))
    for x,face in ((-182,"east"),(-180,"west")):
        v.set(x,-47,125,S("jugcraft:household_oak_chair",facing=face,tucked=False))
    v.set(-163,-47,158,S("chiseled_tuff"))
    v.set(-163,-46,158,S("waxed_cut_copper"))
    # A carved bust can be restored without deleting an editable portrait's block entity.
    v.set(-163,-45,158,S("diorite_wall"))
    v.set(-163,-44,158,S("chiseled_quartz_block"))
    return v


def funded_fixtures():
    lights,rails = Voxels(),Voxels()
    for x in (-125,-103):
        for z in (115,121):
            lights.set(x,-25,z,S("iron_chain",axis="y"))
            lights.set(x,-26,z,S("lantern",hanging=True))
    for x in (-70,-62):
        for z in (148,149,150,151):
            rails.set(x,-11,z,S("dark_oak_fence",north=z!=148,south=z!=151))
        for z in (148,151):
            rails.set(x,-10,z,S("lantern"))
    return {"readinglights":lights,"stablerails":rails}


def generate():
    rooms={"businesses":business_interiors(),**funded_fixtures()}
    wanted = set().union(*(set(v.b) for v in rooms.values()))
    guards = {(x,y+dy,z) for x,y,z in POSTS for dy in (-1,0,1)}
    for v in rooms.values():
        for x,y,z in v.b:
            if (x,y-1,z) not in v.b: guards.add((x,y-1,z))
            if (x,y+1,z) not in v.b: guards.add((x,y+1,z))
    plan=json.loads(gzip.decompress((DATA/"western_waterfront.json.gz").read_bytes()))
    wanted.update(guards)
    baseline={(x,y,z):plan["palette"][idx] for x,y,z,idx in plan["cells"] if (x,y,z) in wanted}
    for name in ("frontages","wardrobe","gardens","streets"):
        overlay=json.loads(gzip.decompress((DATA/f"western_{name}.json.gz").read_bytes()))
        for x,y,z,old,new in overlay["changes"]:
            if (x,y,z) in baseline: baseline[x,y,z]=new
    for name,v in rooms.items():
        adjacent={q for x,y,z in v.b for q in ((x,y-1,z),(x,y+1,z)) if q not in v.b}
        if name=="businesses":
            adjacent.update((x,y+dy,z) for x,y,z in POSTS for dy in (-1,0,1))
        assert all(baseline[p]==AIR for p in v.b),[(p,baseline.get(p)) for p in v.b if baseline.get(p)!=AIR]
        assert all(p in baseline for p in adjacent)
        write_plan(name,{"origin":list(ORIGIN),"changes":[[*p,AIR,s] for p,s in sorted(v.b.items(),key=lambda pair:pair[0][1])],
                         "guards":[[*p,baseline[p]] for p in sorted(adjacent)]})


if __name__=="__main__":
    generate()
