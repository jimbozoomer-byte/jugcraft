"""Connect the western city's public street ends and real doors on the installed garden revision."""
import gzip
import json
from collections import deque

from town_voxels import S
from western_city_frontages import DATA, street_height
from western_city_gardens import read
from western_city_outdoors import AIR, ORIGIN

BRICK = S("stone_bricks")
EDGE = S("polished_andesite")
SETT = S("andesite")
GRASS = S("grass_block")
PAVABLE = {BRICK, EDGE, SETT, GRASS, S("dirt"), S("cobblestone"), S("gravel")}
WALKABLE = {BRICK, EDGE, SETT, S("cobblestone"), S("gravel"), S("tuff_bricks"),
            S("polished_tuff"), S("spruce_planks"), S("dark_oak_planks"), S("smooth_stone"),
            S("stripped_spruce_log"), S("stripped_dark_oak_log"), S("stone_brick_stairs")}
DIRECTIONS = ((1,0),(-1,0),(0,1),(0,-1))


def ground_y(x):
    if x <= -219:
        return -50
    return -49 if x == -218 else street_height(x)


def surface():
    plan = read("western_waterfront")
    palette = plan["palette"]
    grid = {(x,y,z):palette[i] for x,y,z,i in plan["cells"]
            if -266<=x<=17 and 22<=z<=175 and ground_y(x)-1<=y<=ground_y(x)+4}
    del plan
    for name in ("western_frontages","western_apartment_lobbies","western_wardrobe","western_grove","western_gardens"):
        for x,y,z,_,new in read(name)["changes"]:
            if ground_y(x)-1<=y<=ground_y(x)+4:
                grid[x,y,z] = new
    return grid


def block(state):
    return state.partition("[")[0]


# Actual exterior thresholds and public destinations, in town-local X/Z.
STOPS = {
    "brick lobby":(-168,65), "fountain lobby":(-115,62), "upper lobby":(-60,82),
    "furniture":(-181,110), "exchange":(-114,110), "tailor":(-59,110),
    "portraits":(-163,145), "post":(-114,150), "stables":(-64,145),
    "north vault stair":(-159,68), "south vault stair":(-187,148),
    "fountain":(-113,84), "park bridge":(-167,117), "bandstand steps":(-161,138),
    "west produce stall":(-125,142), "middle produce stall":(-114,142), "east produce stall":(-103,142),
    "east gate":(-33,96), "west gate":(-213,96), "old city bridge":(15,96),
    "clock arcade":(-226,96),"chart house":(-234,57),"chandlery":(-234,78),
    "smokehouse":(-234,114),"harbour inn":(-234,137),"harbour market":(-245,98),
    "lighthouse":(-258,50),"north pier":(-260,76),"middle pier":(-260,119),"south pier":(-260,147),
    "north coastal junction":(-236,48), "south coastal junction":(-236,151),
}


def reachable(grid):
    """Follow public paving at street level. Do not take shortcuts through buildings or lawns."""
    houses = [(-182,28,-152,64),(-129,25,-99,61),(-74,45,-44,81),
              (-188,111,-174,133),(-172,146,-154,164),(-129,111,-99,133),
              (-129,151,-99,169),(-72,111,-46,133),(-75,146,-53,159)]
    def can_walk(x,z):
        if any(a<=x<=c and b<=z<=d for a,b,c,d in houses):
            return False
        y=ground_y(x)
        if block(grid.get((x,y,z),"")) not in WALKABLE:
            return False
        # The quay was built over open water. Only its authored deck is eligible.
        return all(grid.get((x,y+h,z),AIR)==AIR for h in (1,2))
    start=(-190,96)
    seen={start}
    fringe=deque([start])
    while fringe:
        x,z=fringe.popleft()
        for dx,dz in DIRECTIONS:
            nx,nz=x+dx,z+dz
            if (nx,nz) in seen or not can_walk(nx,nz):
                continue
            if ground_y(x)!=ground_y(nx):
                high=max(x,nx)
                if "stairs[facing=east" not in grid.get((high,ground_y(high),z),""):
                    continue
            seen.add((nx,nz))
            fringe.append((nx,nz))
    return seen


def streets(grid):
    changes={}
    reserved=set()
    guards={}
    def current(p):
        return changes.get(p,grid.get(p))
    def put(p,state):
        if p not in grid:
            raise ValueError(f"Outside the authored surface at {p}")
        if grid[p]==state:
            changes.pop(p,None)
        else:
            changes[p]=state

    def lane(start,end,half=1):
        x,z=start
        ex,ez=end
        if x!=ex and z!=ez:
            raise ValueError("Use orthogonal street segments")
        dx,dz=(ex>x)-(ex<x),(ez>z)-(ez<z)
        for i in range(abs(ex-x)+abs(ez-z)+1):
            for side in range(-half,half+1):
                xx,zz=x+i*dx+side*dz,z+i*dz+side*dx
                y=ground_y(xx)
                p=(xx,y,zz)
                # Join a flight at its landing without flattening its steps.
                base=block(current(p) or "")
                if base not in PAVABLE and base!=S("stone_brick_stairs"):
                    if side==0:
                        raise ValueError(f"Unsupported centre of {start} to {end} at {p}: {current(p)}")
                    continue
                head=(xx,y+1,zz)
                if any(current((xx,y+h,zz)) not in (None,AIR) for h in (1,2)):
                    if side==0:
                        raise ValueError(f"Obstruction on {start} to {end} at {head}: {current(head)}")
                    continue
                reserved.add((xx,zz))
                if base!=S("stone_brick_stairs"):
                    put(p,EDGE if abs(side)==half and half else BRICK)
                if side==0:
                    for h in (1,2):
                        q=(xx,y+h,zz)
                        if grid.get(q)==AIR:
                            guards[q]=AIR

    def gate(x,z):
        y=ground_y(x)
        for dx in range(-1,2):
            p=x+dx,y+1,z
            if block(grid[p])==S("stone_brick_wall"):
                put(p,AIR)
            elif grid[p]!=AIR:
                raise ValueError(f"Crossing meets a street fixture at {p}")
        for dx in (-2,2):
            p=x+dx,y+1,z
            if block(grid[p])==S("stone_brick_wall"):
                put(p,S("chiseled_stone_bricks"))
                put((p[0],y+2,z),S("stone_brick_slab",type="bottom"))

    # Paired crossings line up with the lobbies and shop doors. The fountain
    # remains the centre of its square, with the existing paved route around it.
    for x,z in ((-181,102),(-167,102),(-114,102),(-59,102),(-167,90),(-113,90),(-60,90),(-198,90)):
        gate(x,z)
    for x,z0,z1 in ((-181,96,110),(-114,96,110),(-59,96,110),
                     (-167,65,95),(-115,62,70),(-113,84,95),(-60,82,95),(-198,67,95)):
        lane((x,z0),(x,z1))
    # Join the short approaches and both stair landings to a continuous shop lane.
    for left,right in ((-192,-151),(-132,-94),(-75,-47)):
        lane((left,106),(right,106))
    for x in (-151,-132,-94,-75):
        lane((x,106),(x,109),0)
    lane((-167,100),(-167,105))
    # Keep every existing opening in the south avenue rail connected after
    # shortening the surplus strips that used to run into walls.
    for x in (-175,-159,-122,-106,-67,-51):
        lane((x,101),(x,106))
    lane((-122,63),(-106,63))
    lane((-67,83),(-60,83))
    # Bypass the buildings that were pasted right across the original straight roads.
    for x,z1 in ((-192,146),(-96,146),(-74,142)):
        lane((x,106),(x,z1))
    lane((-192,135),(-171,135))
    lane((-128,134),(-96,134))
    lane((-74,135),(-50,135))
    lane((-50,135),(-50,141))
    lane((-192,142),(-173,142))
    lane((-173,142),(-153,142))
    lane((-153,142),(-153,146),0)
    lane((-75,141),(-51,141))
    lane((-51,141),(-51,146))
    lane((-64,141),(-64,144))
    # The upper apartments cut the north cross street in two. Take both ends
    # along the outside walls and around the entrance court to form a loop.
    lane((-75,67),(-75,83),0)
    lane((-75,83),(-60,83))
    lane((-60,88),(-42,88))
    lane((-42,67),(-42,88))
    # West-side lawns and the fountain precinct get useful cross connections.
    lane((-198,75),(-175,75))
    lane((-164,66),(-164,88))
    lane((-164,88),(-159,88))
    lane((-125,142),(-96,142))
    lane((-187,146),(-187,148))
    lane((-159,67),(-159,68),0)

    # Remove redundant strips that ran into masonry or windows. Keep each
    # shared crossing and every cell claimed by a new route.
    for x,z0,z1 in ((-122,107,110),(-106,107,110),(-67,107,110),(-51,107,110),
                     (-175,107,110),(-122,134,135),(-106,134,135),
                     (-67,134,139),(-51,134,139),(-178,134,140)):
        for xx in range(x-2,x+3):
            for zz in range(z0,z1+1):
                y=ground_y(xx)
                p=xx,y,zz
                if (xx,zz) not in reserved and current(p)==BRICK and current((xx,y+1,zz))==AIR:
                    put(p,GRASS)

    # Give paved cul-de-sacs a destination and room to turn. Seat backs flank
    # the end of the walk, with a flower bed at either end.
    def rest(x,z):
        y=ground_y(x)
        for dx in range(-2,3):
            for dz in range(-1,2):
                p=x+dx,y,z+dz
                if (x+dx,z+dz) in reserved or block(current(p) or "") not in PAVABLE or current((p[0],y+1,p[2]))!=AIR:
                    continue
                put(p,EDGE)
                if dz==-1:
                    put((p[0],y+1,p[2]),S("flowering_azalea") if abs(dx)==2 else S("spruce_stairs",facing="north"))
                    if abs(dx)==2:
                        put(p,GRASS)
    rest(-202,67)
    rest(-195,145)

    # Give each court a planted sitting bay beside the walking lanes. A tuff
    # kerb faces the paving, with a lamp at one end and flowers behind the seat.
    for x,z,flower in ((-185,73,"cornflower"),(-119,104,"allium"),(-52,84,"oxeye_daisy")):
        y=ground_y(x)
        for dx in range(-2,3):
            for dz in (-1,0):
                p=x+dx,y,z+dz
                if (p[0],p[2]) in reserved or block(current(p) or "") not in PAVABLE or current((p[0],y+1,p[2]))!=AIR:
                    continue
                if dz==-1:
                    put(p,GRASS)
                    put((p[0],y+1,p[2]),S(flower if abs(dx)<2 else "azalea"))
                elif dx==-2:
                    put(p,EDGE)
                    put((p[0],y+1,p[2]),S("polished_tuff_wall"))
                    put((p[0],y+2,p[2]),S("lantern"))
                elif abs(dx)<=1:
                    put(p,EDGE)
                    put((p[0],y+1,p[2]),S("spruce_stairs",facing="north"))
                else:
                    put(p,S("tuff_bricks"))

    # Contrasting threshold bands on the broad quay distinguish four doors
    # and the turning to the fish market, without placing obstructions on deck.
    for z in (57,78,114,137):
        lane((-239,z),(-234,z),0)
        for x in (-237,-235):
            put((x,-50,z),S("polished_tuff"))
        for dz in (-1,1):
            put((-234,-50,z+dz),EDGE)
    lane((-240,96),(-220,96),0)
    for x in (-237,-231,-221):
        put((x,-50,96),S("polished_tuff"))
    for x in (-256,-252,-248):
        put((x,-50,51),EDGE)
    return {"origin":list(ORIGIN),
            "changes":[[*p,grid[p],state] for p,state in sorted(changes.items(),key=lambda item:(item[0][1],item[0][0],item[0][2]))],
            "guards":[[*p,state] for p,state in sorted(guards.items()) if p not in changes]}


if __name__=="__main__":
    base=surface()
    initial=reachable(base)
    result=streets(base)
    finished=base | {(x,y,z):new for x,y,z,_,new in result["changes"]}
    final=reachable(finished)
    missing=[name for name,p in STOPS.items() if p not in final]
    if missing:
        raise ValueError(f"Unreachable public destinations: {missing}")
    with (DATA/"western_streets.json.gz").open("wb") as dest:
        with gzip.GzipFile(filename="",mode="wb",fileobj=dest,mtime=0) as stream:
            stream.write(json.dumps(result,separators=(",",":")).encode())
    print(f"{len(result['changes'])} edits, {len(result['guards'])} clearances, {len(STOPS)} connected stops")
    print("Previously disconnected:", ", ".join(name for name,p in STOPS.items() if p not in initial))
