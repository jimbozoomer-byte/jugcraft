"""Waterfront trades on the two piers of the goblin salvage harbour. +Z faces the sea."""
from goblin_dockworks import AIR, COPPER, IRON, PATINA, PLANK, RUST, TIMBER, ladder, sash
from goblin_ironworks import heavy_crawler_cells
from town_voxels import S


def pier(v, x, z, x1, z1):
    """Plank deck with individual repaired boards, capped stringers and iron-shod piles."""
    v.box(x, 7, z, x1, 7, z1, PLANK)
    for px in (x, x1):
        v.box(px, 6, z, px, 6, z1, S("stripped_dark_oak_log", axis="z"))
    for pz in range(z + 2, z1, 6):
        v.box(x, 6, pz, x1, 6, pz, S("stripped_spruce_log", axis="x"))
        for px in (x+1, (x+x1)//2, x1-1):
            v.box(px, 0, pz, px, 6, pz, TIMBER)
            v.set(px, 5, pz, S("waxed_weathered_cut_copper"))
            v.set(px, 7, pz, S("stripped_dark_oak_log"))


def framed_room(v, x, y, z, x1, z1, height, panel):
    top = y + height
    v.box(x, y, z, x1, y, z1, PLANK)
    v.box(x+1, y+1, z+1, x1-1, top, z1-1, AIR)
    v.walls(x, y+1, z, x1, top-1, z1, panel)
    for px in (x, x1):
        v.box(px, top, z, px, top, z1, S("stripped_dark_oak_log", axis="z"))
        for pz in (z, z1):
            v.box(px, y+1, pz, px, top-1, pz, TIMBER)
    for pz in (z, z1):
        v.box(x, top, pz, x1, top, pz, S("stripped_dark_oak_log", axis="x"))


def gable(v, x, z, x1, z1, eave, roof, end, ridge_x):
    """A ridge offset from the centre gives the lee roof a longer, shallower pitch."""
    height = min(ridge_x-x, x1-ridge_x)
    for px in range(x-1, x1+2):
        rise = (height * (px-x+1)//(ridge_x-x+1) if px < ridge_x
                else height * (x1+1-px)//(x1+1-ridge_x))
        top = eave + rise
        if rise and x <= px <= x1:
            for pz in (z,z1):
                v.box(px,eave,pz,px,top-1,pz,end)
        v.box(px,top,z-1,px,top,z1+1,S(roof+"_stairs",facing="east" if px<ridge_x else "west"))
        if px == ridge_x:
            v.box(px,top,z-1,px,top,z1+1,S(roof+"_slab",type="top"))


def repair_shop(v):
    # An open-front engine bay sits beside the original brick shed. Its west wall
    # has become a shared party wall; it now carries the floor of the fitter's loft.
    framed_room(v,5,7,39,17,49,5,S("bricks"))
    sash(v,6,9,39,3,2)
    sash(v,5,9,42,4,2,along_x=False)
    v.box(11,8,39,14,10,39,AIR)
    v.box(17,8,42,17,11,46,AIR)
    v.box(6,8,48,10,8,48,S("barrel",facing="south"))
    v.set(7,9,48,S("lantern"))
    v.set(12,8,48,S("blast_furnace",facing="north"))
    v.set(13,8,48,S("blast_furnace",facing="north"))
    v.set(14,8,48,S("grindstone",face="floor",facing="north"))
    v.set(15,8,41,S("anvil",facing="north"))
    v.box(15,8,47,16,18,48,S("bricks"))
    v.box(15,18,47,16,19,48,IRON)
    for x in (15,16):
        v.set(x,20,47,S("polished_blackstone_wall"))
    v.box(4,12,38,18,12,50,S("waxed_exposed_cut_copper"))
    framed_room(v,6,12,38,15,46,4,RUST)
    sash(v,8,14,38,5,2)
    sash(v,15,14,40,3,2,along_x=False)
    gable(v,6,38,15,46,17,"waxed_weathered_cut_copper",PATINA,12)
    # Hatch from the workshop to a furnished loft; climb against the west post.
    v.box(6,8,43,6,15,43,TIMBER)
    ladder(v,7,43,8,15,"east")
    v.set(10,13,45,S("cartography_table"))
    v.set(11,13,45,S("barrel",facing="up"))
    v.set(11,14,45,S("lantern"))
    v.box(15,13,44,15,15,44,AIR)
    v.box(16,12,40,19,12,45,PLANK)
    v.box(19,13,40,19,13,45,S("spruce_fence"))
    v.box(16,13,45,18,13,45,S("spruce_fence"))
    # Exposed roof trusses and the overhead travelling block. Look across from
    # the basin and the vehicle is visible in profile through three open bays.
    for x in (18,28):
        for z in (39,48):
            v.box(x,8,z,x,13,z,TIMBER)
            v.set(x,8,z,IRON)
            v.set(x,12,z,S("waxed_exposed_cut_copper"))
        v.box(x,14,39,x,14,48,S("stripped_dark_oak_log",axis="z"))
    for z in (39,45,48):
        v.box(17,14,z,28,14,z,IRON)
        for x,side in ((19,"east"),(27,"west")):
            v.set(x,13,z,S("dark_oak_stairs",facing=side,half="top"))
    for x in range(18,30):
        roof_y = 16-(x-18)//5
        v.box(x,roof_y,38,x,roof_y,49,S("waxed_exposed_cut_copper_slab"))
        if x in (19,20,25,26):
            v.box(x,roof_y,43,x,roof_y,44,S("glass"))
    v.set(24,13,45,S("grindstone",face="ceiling",facing="north"))
    v.box(24,11,45,24,12,45,S("iron_chain"))
    v.set(24,10,45,S("grindstone",face="ceiling",facing="east"))
    for x in (23,25):
        v.box(x,7,37,x,7,47,IRON)
    for z in (39,41,43,45):
        v.set(24,7,z,S("waxed_exposed_copper_grate"))
    for part,(across,up,away) in enumerate(heavy_crawler_cells()):
        v.set(25-across,8+up,40+away,S("jugcraft:goblin_heavy_recovery_crawler",facing="north",lit=True,part=part))


def fish_exchange(v):
    # Smokehouse with an upstairs net loft. A covered market extension wraps
    # round the timber house, reaching the open quay at its southeast corner.
    framed_room(v,5,7,53,16,61,5,S("stripped_mangrove_wood"))
    sash(v,7,9,61,4,2)
    v.box(16,8,55,16,10,57,AIR)
    v.box(12,8,53,14,10,53,AIR)
    v.box(6,8,54,6,8,58,S("smoker",facing="east"))
    v.set(7,8,60,S("water_cauldron",level=3))
    v.set(8,8,60,S("barrel",facing="up"))
    v.box(4,12,52,18,12,62,PLANK)
    framed_room(v,6,12,53,14,60,4,S("yellow_terracotta"))
    sash(v,8,14,60,4,2)
    sash(v,14,14,54,2,2,along_x=False)
    v.box(14,13,58,14,15,58,AIR)
    gable(v,6,53,14,60,17,"dark_prismarine",S("yellow_terracotta"),9)
    for z in (53,61):
        v.box(15,13,z,17,13,z,S("spruce_fence"))
    v.box(18,13,53,18,13,61,S("spruce_fence"))
    v.box(7,8,58,7,15,58,TIMBER)
    ladder(v,8,58,8,15,"east")
    v.set(10,13,54,S("loom",facing="south"))
    v.set(11,13,54,S("white_wool"))
    v.set(12,13,54,S("cobweb"))
    v.set(7,13,54,S("barrel",facing="up"))
    v.set(7,14,54,S("lantern"))
    # Cloth spans run perpendicular to the shoreline. The luff sags by a half
    # slab above the auction bench, leaving an unobstructed viewing aisle.
    for z in (52,61):
        for x in (19,28):
            v.box(x,8,z,x,11,z,S("spruce_fence"))
        v.box(17,12,z,29,12,z,S("stripped_spruce_log",axis="x"))
    for z in range(52,63):
        dye = "red" if ((z-52)//2)%2 == 0 else "white"
        v.box(17,15,z,18,15,z,S(dye+"_wool"))
        v.box(19,14,z,20,14,z,S(dye+"_wool"))
        v.box(21,13,z,24,13,z,S(dye+"_wool"))
        v.box(25,12,z,28,12,z,S(dye+"_wool"))
        if z in (52,56,60):
            v.set(29,12,z,S("red_wall_banner",facing="east"))
    for x in (20,23,26):
        v.set(x,8,57,S("barrel",facing="up"))
        v.set(x,9,57,S("spruce_trapdoor",half="bottom",facing="west"))
    v.set(20,8,59,S("water_cauldron",level=3))
    v.set(21,8,59,S("barrel",facing="up"))
    v.set(21,9,59,S("sea_pickle",pickles=3,waterlogged=False))
    v.set(18,11,57,S("lantern",hanging=True))
    v.box(18,12,57,18,14,57,S("iron_chain"))
    # Pair of fish lockers and old packed ice displayed beside the auction bench.
    for x in (23,24,25):
        v.set(x,8,59,S("spruce_trapdoor",half="bottom",facing="south"))
    v.set(24,8,60,S("packed_ice"))
    v.set(25,8,60,S("blue_ice"))
    # A hammered copper fish sign faces the basin. Its enamelled body hangs
    # between two short chains; the forked tail has visible daylight between tips.
    v.box(28,12,61,28,18,61,TIMBER)
    v.box(28,18,53,28,18,60,S("stripped_dark_oak_log",axis="z"))
    for z in (55,58):
        v.set(28,17,z,S("iron_chain"))
    v.box(28,15,55,28,16,58,S("waxed_weathered_cut_copper"))
    v.set(28,15,54,S("waxed_exposed_cut_copper_stairs",facing="south"))
    v.set(28,14,56,S("waxed_cut_copper_slab",type="top"))
    v.set(28,15,59,S("waxed_weathered_cut_copper"))
    for y,half in ((14,"top"),(16,"bottom")):
        v.set(28,y,60,S("waxed_exposed_cut_copper_slab",type=half))
    v.set(29,16,55,S("polished_blackstone_button",face="wall",facing="east"))


def chandlery(v):
    # A three-sided oriel projects from the sailmaker's quarters above the shop
    # door. The turquoise upper clapboard steps out over a tarred timber arcade.
    framed_room(v,73,7,39,87,49,5,S("stripped_spruce_wood"))
    v.box(73,8,42,73,10,44,AIR)
    v.box(80,8,39,82,10,39,AIR)
    sash(v,75,9,39,4,2)
    sash(v,73,9,46,2,2,along_x=False)
    for z in (40,45,48):
        v.box(71,8,z,71,11,z,TIMBER)
        v.set(72,11,z,S("spruce_stairs",facing="west",half="top"))
    v.box(70,12,38,88,12,50,PLANK)
    framed_room(v,72,12,40,85,49,5,PATINA)
    sash(v,74,14,40,4,2)
    sash(v,85,14,42,3,2,along_x=False)
    v.box(72,13,42,72,16,44,AIR)
    v.box(70,13,41,71,13,45,S("stripped_spruce_log",axis="z"))
    v.box(70,14,42,70,15,44,S("light_blue_stained_glass_pane"))
    for z in (41,45):
        v.box(71,14,z,71,15,z,S("glass_pane"))
        v.box(70,14,z,70,15,z,TIMBER)
    v.box(69,16,40,71,16,46,S("waxed_weathered_cut_copper_slab",type="top"))
    v.box(71,17,41,72,17,45,S("waxed_weathered_cut_copper_stairs",facing="east"))
    v.set(70,11,43,S("lantern",hanging=True))
    gable(v,72,40,85,49,18,"waxed_oxidized_cut_copper",S("white_terracotta"),79)
    # Lantern-stock shelves and a recessed rack of candles inside the arcade.
    v.box(75,8,48,83,8,48,S("barrel",facing="north"))
    for x in (75,79,83):
        v.set(x,9,48,S("lantern"))
    for x,col in ((76,"white"),(77,"yellow"),(80,"cyan"),(81,"white")):
        v.set(x,9,48,S(col+"_candle",candles=3,lit=True))
    v.set(85,8,41,S("loom",facing="west"))
    v.set(85,8,42,S("white_wool"))
    v.box(83,8,46,83,16,46,TIMBER)
    ladder(v,82,46,8,16,"west")
    v.set(74,13,48,S("cartography_table"))
    v.set(75,13,48,S("bookshelf"))
    v.set(76,13,48,S("barrel",facing="up"))
    # A narrower red tar loft grafted to the southern stair of the chandlery.
    framed_room(v,85,7,43,93,57,4,S("brown_terracotta"))
    v.box(85,8,52,85,10,54,AIR)
    sash(v,87,9,57,4,2)
    v.box(84,11,42,94,11,58,S("stripped_spruce_wood"))
    framed_room(v,86,11,45,92,56,4,RUST)
    sash(v,87,13,56,3,2)
    sash(v,92,13,47,4,2,along_x=False)
    gable(v,86,45,92,56,16,"mud_brick",RUST,89)
    v.box(87,8,55,87,15,55,TIMBER)
    ladder(v,88,55,8,14,"east")
    v.set(91,12,47,S("barrel",facing="west"))
    v.set(91,13,47,S("lantern"))
    # Door out from the chandlery into the loft. Keep a clear landing both
    # sides of the short step and a walkway behind the weather side of the bay.
    v.box(85,13,47,86,15,48,AIR)
    v.box(86,12,47,86,12,48,S("spruce_stairs",facing="west"))
    for z in (48,54):
        v.set(92,8,z,S("cauldron"))
        v.set(91,8,z,S("barrel",facing="up"))


def shipwright(v):
    # A black-bottomed little cutter stands on transverse docking blocks. Its
    # waterline and sheer climb at the stem, with open frames at the stern.
    for z in (52,56,60):
        v.box(73,8,z,81,8,z,S("stripped_dark_oak_log",axis="x"))
        for x,side in ((75,"east"),(79,"west")):
            v.set(x,9,z,S("spruce_stairs",facing=side))
    for z,beam in enumerate((1,2,2,3,3,3,2,2,1,0),52):
        v.set(77,9,z,S("stripped_dark_oak_log",axis="z"))
        for side in (-1,1):
            x=77+beam*side
            direction="east" if side<0 else "west"
            v.set(x,10,z,S("dark_oak_stairs",facing=direction))
            v.set(x,11,z,S("waxed_cut_copper_stairs",facing=direction,half="top"))
            if z in (52,55,58,60):
                v.set(x,12,z,S("stripped_mangrove_log"))
                v.box(x,10,z,77,10,z,S("stripped_oak_log",axis="x"))
            else:
                v.set(x,12,z,S("spruce_slab",type="bottom"))
    v.set(77,12,61,S("stripped_spruce_log"))
    v.set(77,13,62,S("spruce_stairs",facing="north",half="top"))
    v.set(77,14,62,S("spruce_fence"))
    # Cathead derrick: a cantilevered, double-chord jib carries a suspended
    # bundle alongside the open hull; a shorter heel carries the iron ballast.
    v.box(85,8,60,87,8,62,S("polished_tuff"))
    v.box(86,9,61,86,23,61,TIMBER)
    for y in (10,14,20,23):
        v.set(86,y,61,IRON)
    v.box(74,20,61,92,20,61,S("stripped_dark_oak_log",axis="x"))
    v.box(74,21,61,92,21,61,S("waxed_exposed_copper_grate"))
    for n in range(6):
        v.box(84-2*n,19-n//2,61,85-2*n,19-n//2,61,S("stripped_spruce_log",axis="x"))
        v.box(85-2*n,20-n//2,61,85-2*n,19,61,S("dark_oak_fence"))
    v.box(90,18,60,92,19,62,IRON)
    v.set(86,11,60,S("jugcraft:deepstead_winding_gear"))
    v.set(86,23,61,S("waxed_copper_bulb",lit=True))
    v.set(74,16,61,S("grindstone",face="ceiling",facing="east"))
    v.box(74,12,61,74,15,61,S("iron_chain"))
    v.box(73,11,60,75,11,60,S("stripped_oak_log",axis="x"))
    v.box(73,11,61,75,11,61,S("stripped_oak_log",axis="x"))
    v.set(74,11,61,IRON)
    for x in (83,89):
        v.set(x,8,59,S("barrel",facing="up"))
        v.set(x,9,59,S("lantern"))


def waterfront(v):
    pier(v,3,37,29,49)
    pier(v,4,50,29,62)
    pier(v,69,37,94,50)
    pier(v,69,51,93,63)
    repair_shop(v)
    fish_exchange(v)
    chandlery(v)
    shipwright(v)
