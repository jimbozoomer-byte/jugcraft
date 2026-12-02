"""Scrapwater's tidal basin, working waterfront and streets. Positive Z points out to sea."""
import math
from town_voxels import S, Voxels
from goblin_dockworks import AIR, IRON, TIMBER

SEA = 5
PLANK = S("spruce_planks")
WATER = S("water")
PILE = S("dark_oak_log")


def coastline(v):
    # Grade a bluff on the mainland. Taper its ends and the front into two
    # gravel spits, keeping native terrain between the port's outer pilings.
    for x in range(99):
        edge = min(x, 98 - x)
        for z in range(77):
            reach = 32 + round(2 * math.sin(x * .16))
            spit = max(0, 1 - min(abs(x-10), abs(x-89)) / 13)
            reach += round(21 * spit)
            if z < reach:
                top = min(12, 5 + edge, 8 + z, SEA + (reach - z) // 2)
                top = max(top, 12) if 6 <= x <= 92 and 2 <= z <= 28 else top
                v.box(x, 0, z, x, top-2, z, S("tuff"))
                v.set(x, top-1, z, S("dirt" if top >= 9 else "andesite"))
                v.set(x, top, z, S("coarse_dirt" if top >= 9 else "gravel"))
                # Clear natural overhangs on the occupied hillside, with a low
                # feather into the untouched hills at the edge of the template.
                clear = min(24, 5+edge*2, 5+z*3)
                v.box(x, top+1, z, x, top+clear, z, AIR)
            elif (2 <= x <= 96 and z < 66) or 30 <= x <= 69:
                depth = min(5, 1 + (z - reach)//2, 1 + edge//2)
                bed = SEA-depth
                # Rejoin the untouched seabed at the mouth: only excavate the
                # navigation depth there, never lay a level shelf across the ocean.
                if bed > 0 and z < 68:
                    v.set(x, bed, z, S("gravel"))
                v.box(x, bed+1, z, x, SEA, z, WATER)
                v.box(x, SEA+1, z, x, SEA+min(16, 3+edge), z, AIR)


def deck(v, x0, z0, x1, z1, y):
    v.box(x0,y,z0,x1,y,z1,PLANK)
    along_x = x1-x0 >= z1-z0
    if along_x:
        for z in (z0,z1):
            v.box(x0,y-1,z,x1,y-1,z,S("stripped_dark_oak_log",axis="x"))
    else:
        for x in (x0,x1):
            v.box(x,y-1,z0,x,y-1,z1,S("stripped_dark_oak_log",axis="z"))
    for x in sorted({x0,x1,*range(x0+7,x1-1,7)}):
        for z in sorted({z0,z1,*range(z0+7,z1-1,7)}):
            v.box(x,0,z,x,y,z,PILE)


def bollard(v,x,y,z):
    v.set(x,y,z,S("waxed_exposed_cut_copper_slab"))
    v.set(x,y-1,z,IRON)


def quay_streets(v):
    deck(v,3,34,95,38,7)
    deck(v,4,29,94,32,13)
    for x in (29,65):
        deck(v,x,38,x+(4 if x==29 else 5),68,7)
        for z in (40,49,62,68):
            bollard(v,x+(4 if x==29 else 0),8,z)
    # Six broad risers, one from each arm. The lower cross-street passes
    # seaward of their feet, so there is also a level route between workshops.
    for x0 in (29,65):
        for n in range(6):
            z=37-n
            v.box(x0,7,z,x0+4,7+n,z,PLANK)
            v.box(x0,8+n,z,x0+4,8+n,z,S("spruce_stairs",facing="north"))
        v.box(x0,13,31,x0+4,13,31,PLANK)
    # At both ends, steps link the upper boardwalk to the land at its sides.
    for west in (True,False):
        for n in range(8):
            x=n if west else 98-n
            v.box(x,5,28,x,5+n,30,S("tuff_bricks"))
            v.box(x,6+n,28,x,6+n,30,S("andesite_stairs",facing="east" if west else "west"))
    # Timbers under the balcony, and poolside edge rails broken at each stair.
    for x in range(5,94):
        if 27 <= x <= 35 or 63 <= x <= 71:
            continue
        v.set(x,14,32,S("spruce_fence"))
        if x%10==4:
            v.set(x,14,32,TIMBER)
            v.set(x,15,32,S("lantern"))
    for x in (7,18,42,53,77,88):
        v.box(x,8,33,x,11,33,TIMBER)
        v.set(x,12,33,S("dark_oak_stairs",half="top",facing="north"))
    # A low landing and sea ladder let visitors come ashore directly from a boat.
    deck(v,61,57,65,60,6)
    v.box(65,7,57,65,7,60,S("spruce_stairs",facing="east"))
    v.box(60,5,59,60,6,59,S("ladder",facing="west",waterlogged=True))
    v.set(60,6,59,S("ladder",facing="west"))
    # A cargo lighter can berth on one side; the opposite channel stays open.
    deck(v,57,49,65,51,7)
    for x in (57,63):
        bollard(v,x,8,51)


def loft_bridge(v):
    # The fitter took a shortcut through the old gallery rail. Two stringers
    # carry the skew span over the lower street onto the workshop balcony.
    v.box(12,14,32,15,15,32,AIR)
    course=((33,12),(34,13),(35,14),(36,15),(37,16),(38,16),(39,16),(40,16))
    for z,x in course:
        h=13 if z<=36 else 12
        tread=S("spruce_stairs",facing="north") if z==36 else PLANK
        v.box(x,h,z,x+3,h,z,tread)
        for edge in (x,x+3):
            v.set(edge,h-1,z,S("stripped_dark_oak_log",axis="z"))
            if z<39:
                v.set(edge,h+1,z,S("spruce_fence"))
    for x,z in ((12,33),(16,38)):
        v.set(x,15,z,TIMBER)
        v.set(x,16,z,S("lantern"))


def missing_cargo_counter(v):
    # The west quay stair is five blocks wide. Its solid stringers remain in
    # place above the hatch. The two casks sit under its upper landing.
    v.box(30,7,28,38,7,34,PLANK)
    v.box(31,8,28,38,11,31,AIR)
    for z, ceiling in ((32,11),(33,10),(34,9)):
        v.box(31,8,z,33,ceiling,z,AIR)

    # Retain the cut in the bluff, picking up the existing boardwalk beams
    # above. Run planks around the front so the back of the booth is reachable
    # through the open bay alongside the hatch.
    for z in range(28,35):
        material = S("jugcraft:kiln_red_corrugated_sheet") if z in (29,30) else S("spruce_planks")
        v.box(30,8,z,30,10,z,material)
    v.box(30,8,27,38,10,27,S("tuff_bricks"))
    v.box(30,11,27,38,11,27,S("stripped_spruce_log",axis="x"))
    v.box(30,7,28,38,7,28,S("stripped_spruce_log",axis="x"))
    v.box(38,6,29,38,6,34,S("stripped_dark_oak_log",axis="z"))
    for z in (28,33):
        v.box(38,0,z,38,6,z,PILE)
    # Jambs go at the two outside ends. A post between the tuns and the
    # hatch hides an entire cask from someone coming in by water.
    for z in (27,35):
        v.set(34,8,z,S("jugcraft:rope_bound_pile_sleeve",facing="east"))
        v.box(34,9,z,34,11,z,TIMBER)
    for z in (28,32):
        v.box(31,12,z,35,12,z,S("stripped_dark_oak_log",axis="x"))
    v.set(34,11,28,S("stripped_spruce_log",axis="z"))
    v.set(35,11,28,S("jugcraft:riveted_knee_brace",facing="east"))
    for z in (29,30,31):
        v.set(35,12,z,S("waxed_exposed_cut_copper_slab",type="top"))
    v.box(33,11,33,35,11,33,S("stripped_dark_oak_log",axis="x"))
    v.box(34,11,34,34,11,35,S("stripped_dark_oak_log",axis="z"))
    # Reclaimed red shutter boards form a short awning over the ledge.
    for z in range(32,36):
        v.set(35,11,z,S("mangrove_trapdoor",facing="east",half="top"))
    v.set(30,9,32,S("jugcraft:kiln_red_corrugated_sheet"))
    v.set(31,10,30,S("wall_torch",facing="east"))

    # East-facing 2x2x2 tun. Part 0 is the front lower cell on the
    # visitor's left. Align their front hoops so both claim plates can be read.
    for x,z,corrected in ((34,29,False),(34,31,True)):
        for part in range(8):
            v.set(x-part//4,8+(part//2)%2,z-part%2,
                  S("jugcraft:salvage_tun",facing="east",part=part,corrected=corrected))
    v.set(31,8,28,S("barrel",facing="up"))
    v.set(31,8,30,S("barrel",facing="up"))
    v.set(33,8,33,S("jugcraft:split_claim_hatch",facing="east"))
    v.set(33,8,34,S("jugcraft:split_claim_hatch",facing="east"))
    v.set(31,9,33,S("jugcraft:claim_tag_rail",facing="east"))
    v.set(34,10,33,S("jugcraft:patch_pane_lantern",facing="east",hanging=True))
    v.set(34,10,36,S("jugcraft:hanging_key_sign",facing="south"))
    v.set(35,8,36,S("jugcraft:green_seam_crate",facing="east"))
    v.set(34,10,34,S("birch_wall_sign",facing="east"))


def harbor_lights(v):
    # Lead a boat between two unmistakably different lights at the harbour mouth.
    for x,z,paint in ((29,68,"red_terracotta"),(70,65,"cyan_terracotta")):
        v.box(x-1,7,z-1,x+1,8,z+1,S("polished_tuff"))
        v.box(x,9,z,x,12,z,S(paint))
        v.set(x,11,z,S("smooth_sandstone"))
        v.box(x-1,13,z-1,x+1,13,z+1,S("waxed_cut_copper_slab",type="top"))
        for dx in (-1,1):
            for dz in (-1,1):
                v.set(x+dx,14,z+dz,S("dark_oak_fence"))
        v.set(x,14,z,S("ochre_froglight"))
        v.box(x-1,15,z-1,x+1,15,z+1,S("waxed_weathered_cut_copper_slab"))
        v.set(x,16,z,S("lightning_rod",facing="up"))


def lugger(v):
    # A shallow working hull, drawn from successive sections. Coamings leave
    # two open cargo wells below the foredeck. Portside loading plank is flush.
    mid=39
    widths=(1,2,2,3,3,4,4,4,4,4,4,4,4,4,3,3,3,2,2,1,0)
    for n,w in enumerate(widths):
        z=45+n
        v.set(mid,3,z,S("stripped_dark_oak_log",axis="z"))
        for dx in range(-w,w+1):
            v.set(mid+dx,4,z,S("dark_oak_planks"))
            v.set(mid+dx,5,z,S("dark_oak_planks") if abs(dx)==w else AIR)
            v.set(mid+dx,6,z,S("stripped_spruce_log",axis="z") if abs(dx)==w else AIR)
            hatch=3 <= n <= 7 or 12 <= n <= 15
            if abs(dx)<=1 and hatch:
                v.set(mid+dx,5,z,PLANK)
                continue
            v.set(mid+dx,7,z,S("waxed_exposed_cut_copper_slab",type="top") if abs(dx)==w else PLANK)
        if w>=2 and n not in (6,7):
            for side in (-1,1):
                v.set(mid+side*w,8,z,S("spruce_fence"))
    v.box(33,7,51,36,7,52,S("spruce_slab",type="top"))
    for x,z in ((39,48),(38,51),(40,58),(38,59)):
        v.set(x,6,z,S("barrel",facing="up"))
    v.box(39,7,54,39,22,54,S("stripped_spruce_log"))
    v.box(34,18,54,44,18,54,S("stripped_dark_oak_log",axis="x"))
    # A partly lowered cream and ochre lug sail with a belly and a slanting foot.
    for dx in range(-5,6):
        drop=2+(dx+5)//3
        for n in range(drop):
            z=55+int(1<=n<=3 and abs(dx)<4)
            v.set(39+dx,17-n,z,S("yellow_terracotta" if dx in (-3,3) else "white_wool"))
    v.box(39,22,55,39,22,58,S("red_wool"))
    for n in range(5):
        v.set(39,16-2*n,55+2*n,S("spruce_fence"))
        v.box(39,15-2*n,55+2*n,39,15-2*n,56+2*n,S("spruce_fence"))
    for z in (45,64):
        v.set(39,8,z,S("dark_oak_fence"))
        v.set(39,9,z,S("lantern"))


def palm(v,x,y,z,lean):
    leaves=S("jungle_leaves",persistent=True,distance=1)
    for h in range(10):
        v.set(x+lean*(h//4),y+h,z,S("jungle_log"))
        if h in (4,8):
            v.set(x+lean*(h//4-1),y+h,z,S("jungle_log",axis="x"))
    cx=x+2*lean
    for dx,dz in ((1,0),(-1,0),(0,1),(0,-1),(1,1),(-1,1),(1,-1),(-1,-1)):
        reach=5 if dx*dz==0 else 3
        for n in range(1,reach+1):
            yy=y+9+int(n in (1,2))-int(n==reach)
            v.set(cx+dx*n,yy,z+dz*n,leaves)
            if dx*dz and n<reach:
                v.set(cx+dx*(n-1),yy,z+dz*n,leaves)
            if n==2 and (dx==0 or dz==0):
                v.set(cx+dx*n+dz,yy,z+dz*n+dx,leaves)
    v.set(cx,y+9,z,leaves)
    v.box(cx,y+10,z,cx,y+11,z,leaves)


# The fixed sign positions also carry their written faces in the saved template.
WAYFINDING = {
    (63,8,58): ("Scrapwater", "Boat landing", "Auction quay", "Pilot upstairs"),
    (46,14,31): ("High Street", "Harbour pilot", "uphill", ""),
    (33,8,46): ("Scrapwater", "Ironworks", "Crawler berth", ""),
}


def harbour_sign_data(*, missing_cargo=False):
    from retro_game_shop import Byte
    signs = dict(WAYFINDING)
    if missing_cargo:
        signs[34,10,34] = ("MISSING", "CARGO", "Claim window", "Have tag ready")
    return {pos: {"id":"minecraft:sign","is_waxed":Byte(1),
                  "front_text":{"messages":list(lines),"color":"black","has_glowing_text":Byte(0)}}
            for pos,lines in signs.items()}


def port(*, missing_cargo=False, freight_route=False):
    from goblin_port_heights import heights
    from goblin_port_waterfront import waterfront
    from frontier_settlements import resident
    v=Voxels()
    coastline(v)
    quay_streets(v)
    heights(v)
    waterfront(v)
    loft_bridge(v)
    if missing_cargo or freight_route:
        missing_cargo_counter(v)
    harbor_lights(v)
    lugger(v)
    for x,z,lean in ((7,29,1),(90,29,-1)):
        palm(v,x,14,z,lean)
    for x,y,z in WAYFINDING:
        if y==14:
            v.set(x,y,z,S("spruce_sign",rotation=0))
        elif x==63:
            v.set(x,y-1,z,S("stripped_oak_log"))
            v.set(x,y,z,S("birch_sign",rotation=4))
        else:
            v.set(x,y,z,S("birch_sign",rotation=12))
    if freight_route:
        from goblin_port_freight import dress_freight_route
        dress_freight_route(v)
    # Staff positions use the same dry public routes as a visitor.
    crew=[resident("riveter","Goblin Dock Riveter","landscape_garch",31,8,42),
          resident("trader","Goblin Freight Factor","landscape_goblo",67,8,43),
          resident("pilot","Goblin Harbour Pilot","landscape_gob",49,28,10)]
    return v,crew
