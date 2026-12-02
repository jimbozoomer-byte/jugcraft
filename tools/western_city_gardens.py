"""Finish the stepped approach and mime garden on an installed western waterfront."""
import argparse
import gzip
import json
from pathlib import Path

from town_voxels import S
from western_city_frontages import BANKS, DATA, SHOPS, street_height
from western_city_outdoors import AIR, ORIGIN, Reference


def read(name):
    with gzip.open(DATA / (name + ".json.gz"), "rt", encoding="utf8") as stream:
        return json.load(stream)


def gardens(ref):
    plan = read("western_waterfront")
    palette = plan["palette"]
    ground = {(x,y,z): palette[i] for x,y,z,i in plan["cells"]
              if -194 <= x <= -40 and -53 <= y <= 7 and 25 <= z <= 170}
    del plan
    for name in ("western_frontages", "western_apartment_lobbies", "western_wardrobe", "western_grove"):
        for x,y,z,old,new in read(name)["changes"]:
            ground[x,y,z] = new
    changes = {}
    guards = {}

    def before(p):
        if p in ground:
            return ground[p]
        x,y,z = p
        if -169 <= x <= -154 and 108 <= z <= 125:
            return ref.state(p)
        raise ValueError(f"Outside the surveyed garden at {p}")

    def put(x,y,z,state):
        p = x,y,z
        if p in ref.block_entities:
            raise ValueError(f"Existing block entity at {p}")
        if before(p) != state:
            changes[p] = state
        else:
            changes.pop(p,None)

    def clear(x,y,z):
        p = x,y,z
        if changes.get(p,before(p)) != AIR:
            raise ValueError(f"Blocked clearance at {p}")
        guards[p] = AIR

    # Three-wide flights cross both six-block garden landings. The flat stone
    # shoulders continue onto the shop streets, so each end is usable on foot.
    for start,end in BANKS:
        for x in range(start-1,end+2):
            y = street_height(x)
            for z in range(108,111):
                if start <= x <= end:
                    for yy in range(y+1,max(y+3,street_height(x-(x-start)%6+3)+2)):
                        put(x,yy,z,AIR)
                    for yy in range(y-2,y):
                        put(x,yy,z,S("stone_bricks"))
                    put(x,y,z,S("stone_brick_stairs",facing="east"))
                else:
                    put(x,y,z,S("polished_andesite"))
                for dy in (1,2):
                    clear(x,y+dy,z)

        # Projecting piers divide each long retaining face into masonry bays.
        # A light on the parapet reads from the park at the foot of the hill.
        for x in range(start,end+1,6):
            y = street_height(x+3)
            for z in (40,54,80,114,132,159):
                if before((x,y,z)) != S("stone_bricks"):
                    continue
                for yy in range(y-3,y):
                    put(x,yy,z,S("tuff_bricks"))
                put(x,y,z,S("chiseled_tuff_bricks"))
                put(x,y+1,z,S("polished_tuff_wall"))
                put(x,y+2,z,S("lantern"))

    # Individual shopfronts get a projecting striped canopy or, for the
    # stables, a timber hood. Never place a post in an entrance or horse bay.
    colors = ("green","magenta","brown","red","blue",None)
    for (name,x,y,z,width,depth,plaster,wood),color in zip(SHOPS,colors):
        mid = x+width//2
        # Replace the old low porch with one roof on a single set of posts.
        for dx in range(-2,3):
            for recess in (1,2,3):
                if before((mid+dx,y+3,z-recess)) == S("spruce_slab",type="top"):
                    put(mid+dx,y+3,z-recess,AIR)
        for dx in (-2,2):
            for dy in (1,2):
                if before((mid+dx,y+dy,z-3)).startswith(S("spruce_fence").split("[")[0]):
                    put(mid+dx,y+dy,z-3,AIR)
        for dx in range(-3,4):
            for recess in (1,2):
                if color:
                    cloth = S(("white" if dx in (-2,2) else color)+"_wool")
                    put(mid+dx,y+5,z-recess,cloth)
                else:
                    put(mid+dx,y+5,z-recess,S("spruce_slab",type="bottom"))
            put(mid+dx,y+4,z-3,S(wood+"_slab",type="top"))
            if color:
                put(mid+dx,y+5,z-3,S(("white" if dx in (-2,2) else color)+"_carpet"))
        for dx in (-1,0,1):
            for dz in range(1,9):
                if before((mid+dx,y,z-dz)).split("[")[0] in (S("grass_block"),S("dirt"),S("stone_bricks")):
                    put(mid+dx,y,z-dz,S("stone_bricks" if dx else "polished_andesite"))
        # Narrow glazed dormers break the long, uninterrupted front roof slope.
        for at in ([mid] if width<20 else [x+6,x+width-7]):
            for dx in (-1,0,1):
                for dz in (1,2,3):
                    put(at+dx,y+10,z+dz,S("glass") if dx==0 and dz==1 else S(plaster))
                    put(at+dx,y+11,z+dz,S(plaster) if dx==0 else
                        S("deepslate_tile_stairs",facing="east" if dx<0 else "west"))
            for dz in range(0,5):
                put(at,y+12,z+dz,S("deepslate_tile_slab",type="bottom"))
        for sign in (-1,1):
            post = mid+sign*3
            for dy in (1,2,3):
                put(post,y+dy,z-2,S(wood+"_fence"))
            put(post,y+4,z-2,S("stripped_"+wood+"_log",axis="z"))
            put(mid+sign*2,y+4,z-2,S("lantern",hanging=True))
        for dy in (1,2):
            clear(mid,y+dy,z-2)

    # An L-shaped path leads around the garden's retained cellar. The timber
    # walk crosses the sandy hollow on piles. The steps down to storage stay open.
    floor = -48
    for x in range(-168,-159):
        for z in (105,106,126):
            put(x,floor,z,S("polished_andesite"))
    for x in (-168,-167):
        for z in range(107,127):
            put(x,floor,z,S("spruce_planks"))
            for dy in (1,2):
                clear(x,floor+dy,z)
            if z in (109,115,121,125):
                for y in range(floor-1,floor-6,-1):
                    if before((x,y,z)).split("[")[0] not in (AIR,S("water")):
                        break
                    put(x,y,z,S("stripped_spruce_log",axis="y"))
    for x,z in ((-166,112),(-169,116),(-166,124)):
        for y in range(floor-1,floor-5,-1):
            if before((x,y,z)).split("[")[0] not in (AIR,S("water")):
                break
            put(x,y,z,S("stripped_spruce_log",axis="y"))
        put(x,floor,z,S("stripped_spruce_log",axis="y"))
        put(x,floor+1,z,S("dark_oak_fence"))
        put(x,floor+2,z,S("lantern"))
    # A walled knot garden above the original cellar. The highest level of
    # undisturbed turf takes low flowers, well above the chest and its lid.
    for x in range(-161,-156):
        for z in range(110,120):
            for y in range(-44,-47,-1):
                if before((x,y,z)).split("[")[0] != S("grass_block") or before((x,y+1,z)) != AIR:
                    continue
                if z in (110,119) or x in (-161,-157):
                    put(x,y+1,z,S("flowering_azalea_leaves" if (x+z)%5==0 else "azalea_leaves",persistent=True))
                elif (x+z)%3:
                    put(x,y+1,z,S("allium" if z%2 else "oxeye_daisy"))
                break

    # Face the exposed earthen sides of the cellar mound with garden masonry.
    # Only replace exposed dirt; the original stair, timber, chest and turf remain.
    for x in range(-169,-153):
        for z in range(108,126):
            for y in range(-48,-43):
                if before((x,y,z)) != S("dirt"):
                    continue
                if any(before((x+dx,y,z+dz))==AIR for dx,dz in ((1,0),(-1,0),(0,1),(0,-1))):
                    put(x,y,z,S("mossy_stone_bricks" if (x+z+y)%5==0 else "stone_bricks"))

    # Open octagonal bandstand. Roof ribs converge on a brass-coloured finial;
    # opposite aisles, stage steps and the audience's sightlines stay clear.
    cx,cz = -161,133
    for dx in range(-5,6):
        for dz in range(-5,6):
            radius=max(abs(dx),abs(dz))
            if radius>4 or abs(dx)+abs(dz)>6:
                continue
            y = floor+8-radius//2
            edge = radius==4 or abs(dx)+abs(dz)==6
            tile = "waxed_weathered_cut_copper_slab" if edge else "waxed_weathered_cut_copper"
            put(cx+dx,y,cz+dz,S(tile))
    for dx in (-3,3):
        for dz in (-2,2):
            x,z = cx+dx,cz+dz
            put(x,floor+1,z,S("polished_tuff"))
            for dy in range(2,6):
                put(x,floor+dy,z,S("stripped_dark_oak_log",axis="y"))
            put(x,floor+6,z,S("dark_oak_planks"))
        for dz in range(-2,3):
            put(cx+dx,floor+6,cz+dz,S("stripped_dark_oak_log",axis="z"))
    for dz in (-2,2):
        for dx in range(-2,3):
            put(cx+dx,floor+6,cz+dz,S("stripped_dark_oak_log",axis="x"))
        put(cx,floor+5,cz+dz,S("lantern",hanging=True))
    put(cx,floor+9,cz,S("waxed_lightning_rod",facing="up"))
    for dx in (-1,0,1):
        for dz,face in ((-4,"south"),(4,"north")):
            put(cx+dx,floor+1,cz+dz,S("dark_oak_stairs",facing=face))
    for dy in (2,3,4):
        clear(cx,floor+dy,cz)
    return {"origin":list(ORIGIN),
            "changes":[[*p,before(p),state] for p,state in sorted(changes.items(),key=lambda pair:(pair[0][1],pair[0][0],pair[0][2]))],
            "guards":[[*p,state] for p,state in sorted(guards.items()) if p not in changes]}


if __name__ == "__main__":
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--regions",type=Path,required=True)
    result=gardens(Reference(parser.parse_args().regions))
    with (DATA/"western_gardens.json.gz").open("wb") as dest:
        with gzip.GzipFile(filename="",mode="wb",fileobj=dest,mtime=0) as stream:
            stream.write(json.dumps(result,separators=(",",":")).encode())
    print(len(result["changes"]),"changes and",len(result["guards"]),"clearances")
