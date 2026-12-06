"""Fit railings to the authored template only. No scanning or repairs in live chunks."""
from collections import deque
from retro_game_shop import state

DIRS={"north":(0,-1),"east":(1,0),"south":(0,1),"west":(-1,0)}
AROUND=[(dx,dz) for dx in (-1,0,1) for dz in (-1,0,1) if dx or dz]
# Interior railings stand just beyond the floor, so even a one-wide stair stays usable.
# Only these stair towers, galleries and upper landings have the matching ironwork.
ZONES=[
    (52,59,24,36,28,50),(79,87,24,36,28,64),
    (103,121,26,43,28,35),(138,164,22,46,28,37),
    (35,40,74,79,33,34),(99,103,91,96,33,34),
    (66,70,113,115,33,33),
]
FLOORS={"polished_diorite","polished_andesite","spruce_stairs","stone_brick_stairs",
        "polished_tuff_stairs","dark_oak_planks","stone_bricks","chiseled_stone_bricks"}


def clear(k):
    return k in {"air","torch","iron_chain","short_grass","tall_grass","ladder","lantern","soul_lantern",
                 "jugcraft:college_curtain_sky","jugcraft:college_curtain_hem","jugcraft:college_sliding_stack"} or k.endswith(
        ("_door","_carpet","_banner","_button","_sign","_torch","_pressure_plate"))


def walking(at):
    """Conservative standing cells from the court. Include both stairs and slabs,
    ignore jump-only roof access and treat hand-openable passages as open."""
    start=(68,25,90)
    seen={start}
    queue=deque([start])
    while queue:
        x,y,z=queue.popleft()
        base=at(x,y-1,z)
        for dx,dz in DIRS.values():
            a,c=x+dx,z+dz
            for dy in (0,1,-1):
                p=(a,y+dy,c)
                if p in seen:continue
                floor=at(a,y+dy-1,c)
                if clear(floor) or floor.startswith("jugcraft:college_") or floor=="water" or floor.endswith(
                        ("_wall","_fence","_fence_gate","_bars","_pane","_trapdoor")):continue
                if dy and not (base.endswith(("_stairs","_slab")) or floor.endswith(("_stairs","_slab"))):continue
                if dy>0 and not clear(at(x,y+2,z)):continue
                if dy<0 and not clear(at(a,y+1,c)):continue
                if clear(at(*p)) and clear(at(a,y+dy+1,c)):
                    seen.add(p)
                    queue.append(p)
    return seen


def furnish(cells,put):
    def at(x,y,z):
        return cells.get((x,y,z),("minecraft:air",()))[0].removeprefix("minecraft:")
    def air(x,y,z):
        return at(x,y,z)=="air"
    def drop(x,y,z):
        return air(x,y-1,z) and air(x,y,z) and all(clear(at(x,h,z)) for h in range(y-4,y+2))
    rim=set()
    for x in range(1,175):
        for z in range(1,121):
            if at(x,24,z)=="polished_andesite" and air(x,25,z) and any(drop(x+i,25,z+j) for i,j in AROUND):
                rim.add((x,25,z))
    # On the narrow spirals a new ledge extends the tread by one, below a post.
    # Keep all occupied blocks, including lanterns, windows and existing handrails.
    routes=walking(at)
    inner=set()
    for x0,x1,z0,z1,y0,y1 in ZONES:
        for x in range(x0,x1+1):
            for z in range(z0,z1+1):
                for y in range(y0,y1+1):
                    if (x,y,z) not in routes:continue
                    if at(x,y-1,z) not in FLOORS and not (x==86 and y in (44,57)):continue
                    for i,j in DIRS.values():
                        if drop(x+i,y,z+j):inner.add((x+i,y,z+j))
    # A shared inside corner can border two successive risers. Use only its higher post.
    inner={p for p in inner if (p[0],p[1]+1,p[2]) not in inner}
    for x,y,z in sorted(inner):
        put(x,y-1,z,state("minecraft:chiseled_stone_bricks"))
    rails=inner|rim
    lights=[]
    for x,y,z in sorted(rails):
        sides={}
        for name,(i,j) in DIRS.items():
            other=x+i,y,z+j
            sides[name]=other in rails or at(*other) in FLOORS-{"spruce_stairs","stone_brick_stairs","polished_tuff_stairs"}
        key="college_balustrade" if (x,y,z) in rim else "college_ivory_rail"
        put(x,y,z,state("jugcraft:"+key,waterlogged=False,**sides))
        if not air(x,y+1,z) or not air(x,y+2,z):continue
        # A regular procession on straight runs, with extra light on landings.
        spacing=13 if y==25 else 8
        if any((x-a)**2+(z-c)**2+4*(y-b)**2<spacing**2 for a,b,c in lights):continue
        if (x,y+1,z) in rails or (x,y+2,z) in rails:continue
        put(x,y+1,z,state("jugcraft:college_post_light",facing="north"))
        lights.append((x,y,z))
