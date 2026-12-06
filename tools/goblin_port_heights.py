"""The inhabited hillside above the goblin basin. Positive Z faces the harbour."""
from town_voxels import S
from goblin_dockworks import AIR, IRON, PATINA, PLANK, RUST, TIMBER


def room(v, x0, x1, z0, z1, y, height, facing, patch, door):
    """South-facing frame with a recessed entrance, glazed openings and a repair panel."""
    v.box(x0, y, z0, x1, y, z1, PLANK)
    v.box(x0, y + 1, z0, x1, y + height, z1, AIR)
    v.walls(x0, y + 1, z0, x1, y + height, z1, facing)
    for x in (x0, x1):
        for z in (z0, z1):
            v.box(x, y + 1, z, x, y + height, z, TIMBER)
        v.box(x, y + 2, z0 + 2, x, y + 3, z0 + 3, S("glass_pane"))
    v.box(x0, y + height, z1, x1, y + height, z1, S("stripped_dark_oak_log",axis="x"))
    v.box(x0 + 1, y + 1, z0, x0 + 3, y + height - 1, z0, patch)
    v.box(x1 - 4, y + 2, z0, x1 - 2, y + 3, z0, S("glass_pane"))
    pane = x1 - 5 if door < (x0 + x1) // 2 else x0 + 2
    v.box(pane - 1, y + 1, z1, pane + 3, y + 3, z1, patch)
    v.box(pane, y + 2, z1, pane + 2, y + 3, z1, S("glass_pane"))
    v.box(pane, y + 1, z1 + 1, pane + 2, y + 1, z1 + 1, S("spruce_trapdoor",half="top"))
    v.box(door, y + 1, z1, door + 1, y + 3, z1, AIR)
    v.box(door, y + 4, z1, door + 1, y + 4, z1, S("stripped_spruce_log",axis="x"))
    v.set(x0 + 1, y + height - 1, z0 + 1, S("wall_torch",facing="south"))


def roof(v, x0, x1, z0, z1, y, ridge, skin, rise_on_x=False):
    """A pitched roof in half-block courses. An off-centre ridge leaves one long slope."""
    start, end = (x0, x1) if rise_on_x else (z0, z1)
    peak = min(ridge - start, end - ridge)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            i = x if rise_on_x else z
            span = (ridge - start) if i <= ridge else (end - ridge)
            courses = peak * (span - abs(i - ridge)) // span
            h = y + courses // 2
            v.set(x, h, z, S(skin + "_slab",type="bottom" if courses % 2 == 0 else "double"))
            edge = z in (z0 + 1,z1 - 1) if rise_on_x else x in (x0 + 1,x1 - 1)
            if edge and h > y:
                v.box(x,y,z,x,h-1,z,S("spruce_planks"))


def apron(v, x0, x1, z0, z1, y):
    """A raised landing on old piles and outward-facing knee braces."""
    v.box(x0,y,z0,x1,y,z1,PLANK)
    for x in (x0+1, x1-1):
        for z in (z0+1,z1-1):
            v.box(x,13,z,x,y-1,z,TIMBER)
        v.set(x,y-1,z1,S("spruce_stairs",half="top",facing="north"))


def shop_row(v):
    # The low chandlery, forge, cooperage and net market open directly onto the street.
    # Their back rooms pass under the next row's front rooms.
    shops = [
        (8,22,17,25,S("packed_mud"),PATINA,11),
        (29,45,15,24,S("bricks"),RUST,39),
        (51,65,16,25,S("mud_bricks"),S("stripped_jungle_wood"),54),
        (73,90,18,25,PATINA,S("yellow_terracotta"),84),
    ]
    for x0,x1,z0,z1,wall,patch,door in shops:
        room(v,x0,x1,z0,z1,13,5,wall,patch,door)
        v.box(x0-1,19,z0-1,x1+1,19,z1+1,S("spruce_slab",type="top"))
        v.box(door-1,13,z1+1,door+2,13,28,PLANK)
        v.set(door-1,16,z1+1,S("wall_torch",facing="south"))
    for x in range(9,22):
        cloth = "yellow" if ((x-9)//2)%2 == 0 else "white"
        v.box(x,17,26,x,17,27,S(cloth+"_wool"))
        if x in (9,13,17,21):
            v.set(x,16,27,S(cloth+"_wall_banner",facing="south"))
    for x in (9,21):
        v.box(x,14,27,x,16,27,S("dark_oak_fence"))
    # A maker's window with a rack of chandlery, a wick bench and a wall of stock.
    for x,colour in ((14,"white"),(16,"yellow"),(17,"red")):
        v.set(x,14,23,S("barrel",facing="south"))
        v.set(x,15,23,S(colour+"_candle",candles=3,lit=True))
    v.box(9,14,18,11,15,18,S("barrel",facing="south"))
    # Smith's flue bends once before it rises beyond the gallery; two brick courses
    # and a copper cap make it visible from the water.
    v.box(30,14,16,32,17,17,S("bricks"))
    for x in (30,31): v.set(x,14,17,S("blast_furnace",facing="south"))
    v.box(30,18,16,30,28,16,S("polished_blackstone_bricks"))
    v.box(29,28,16,30,28,16,IRON)
    v.box(29,29,16,29,35,16,S("waxed_cut_copper"))
    v.set(29,36,16,S("campfire",lit=True))
    v.set(29,37,16,S("iron_bars"))
    v.set(35,14,20,S("anvil",facing="west"))
    v.set(34,14,18,S("water_cauldron",level=3))
    for x in (52,57,62):
        v.box(x,14,17,x+1,15,17,S("barrel",facing="south"))
    v.set(63,14,22,S("stonecutter",facing="west"))
    v.set(61,14,21,S("crafting_table"))
    # The net market is an open arcade. Nets hang to either side of the counter.
    v.box(74,15,25,81,17,25,AIR)
    for x in (73,78,82):
        v.box(x,14,25,x,17,25,S("stripped_spruce_log"))
    v.box(74,14,25,77,14,25,S("jungle_trapdoor",half="top"))
    v.set(75,17,25,S("cobweb"))
    v.set(74,16,25,S("cobweb"))
    v.set(79,17,25,S("iron_chain",axis="y"))
    v.set(79,16,25,S("lantern",hanging=True))
    v.set(86,14,19,S("loom",facing="south"))
    v.box(74,14,20,76,14,20,S("barrel",facing="south"))


def loft_row(v):
    # Deliberately offset the rooms relative to the shop frames. In the west, the
    # blue sailmaker's projects over the chandlery; a little dorm hangs off its side.
    lofts = [
        (7,19,11,20,20,5,S("cyan_terracotta"),PATINA,16,14,"waxed_exposed_cut_copper"),
        (30,41,12,19,20,4,RUST,S("light_gray_terracotta"),32,15,"dark_oak"),
        (45,63,12,20,20,5,S("white_terracotta"),S("stripped_jungle_wood"),56,14,"mangrove"),
        (74,86,11,20,20,4,S("stripped_spruce_wood"),S("blue_terracotta"),76,16,"waxed_weathered_cut_copper"),
    ]
    for x0,x1,z0,z1,y,h,wall,patch,door,ridge,skin in lofts:
        apron(v,x0,x1,z0,z1,y)
        room(v,x0,x1,z0,z1,y,h,wall,patch,door)
        roof(v,x0-1,x1+1,z0-1,z1+1,y+h+1,ridge,skin)
        v.box(door-1,y,z1+1,door+2,y,22,PLANK)
    # Rolled canvas on the sailmaker's loom and a patch of striped drying canvas.
    v.box(8,21,12,9,22,12,S("white_wool"))
    v.set(11,21,13,S("loom",facing="south"))
    for x in range(8,15):
        v.set(x,24,21,S(("white" if x%3 else "light_blue")+"_wall_banner",facing="south"))
    for x in (34,38):
        v.set(x,21,13,S("red_bed",part="head",facing="north"))
        v.set(x,21,14,S("red_bed",part="foot",facing="north"))
    # Open gallery across the boarding house, with a long table and deck chairs.
    v.box(46,22,20,53,24,20,AIR)
    for x in (46,50,54):
        v.box(x,21,20,x,24,20,S("jungle_fence"))
    for x in (48,52):
        v.set(x,21,15,S("dark_oak_fence"))
        v.set(x,22,15,S("spruce_pressure_plate"))
        v.set(x,21,14,S("spruce_stairs",facing="north"))
        v.set(x,21,16,S("spruce_stairs",facing="south"))
    # A tiled cookfire and water tank identify the galley from the stair below.
    v.box(83,21,12,85,23,12,S("bricks"))
    for x in (83,84): v.set(x,21,13,S("smoker",facing="south"))
    v.set(80,21,13,S("water_cauldron",level=3))
    for x in (79,84):
        v.set(x,24,21,S("green_wall_banner",facing="south"))


def high_row(v):
    # Three tall roof silhouettes enclose the pilots' hall, including a private
    # bunkhouse, the cantilevered meeting room, and an open-sided signal tower.
    apron(v,10,33,4,11,27)
    room(v,11,30,4,11,27,4,PATINA,S("stripped_oak_wood"),27)
    roof(v,10,31,3,12,32,16,"spruce",rise_on_x=True)
    for x in (13,17,21):
        v.set(x,28,5,S("orange_bed",part="head",facing="north"))
        v.set(x,28,6,S("orange_bed",part="foot",facing="north"))
        v.set(x+1,28,5,S("barrel",facing="south"))
    # Deep gabled roof from a split hull. Dark rubbing strakes curl up at either
    # end, and the broad weathered copper spine gleams over the town's red iron.
    apron(v,33,55,3,12,27)
    room(v,34,54,4,11,27,6,S("yellow_terracotta"),RUST,48)
    for x in range(32,57):
        curl = 2 if x in (32,56) else int(x in (33,55))
        for z in range(2,14):
            course = min(z-2,13-z)
            h = 33 + course//2 + curl
            skin = "waxed_weathered_cut_copper" if course>=4 else "dark_oak" if course in (0,3) else "spruce"
            v.set(x,h,z,S(skin+"_slab",type="bottom" if course%2==0 else "double"))
            if x in (34,54) and h>33: v.box(x,33,z,x,h-1,z,PLANK)
    # The prow ends carry a warm lantern and the hall's ochre swallowtails.
    for x in (32,56):
        v.box(x,35,7,x,38,7,S("stripped_mangrove_log"))
        v.set(x,39,7,S("lightning_rod",facing="up"))
        v.set(x,35,8,S("orange_wall_banner",facing="south"))
    for x in (37,42):
        v.box(x,28,6,x,28,8,S("dark_oak_stairs",facing="west"))
        v.box(x+2,28,6,x+2,28,8,S("dark_oak_stairs",facing="east"))
        v.set(x+1,28,7,S("barrel",facing="up"))
        v.set(x+1,29,7,S("flower_pot"))
    v.box(51,28,5,53,28,5,S("barrel",facing="south"))
    v.set(51,29,5,S("lantern"))
    v.set(49,28,5,S("cartography_table"))
    for x in (35,43,53):
        v.set(x,31,12,S("red_wall_banner",facing="south"))
    apron(v,57,69,4,11,27)
    room(v,58,66,5,11,27,5,S("bricks"),PATINA,60)
    roof(v,57,67,4,12,33,8,"waxed_weathered_cut_copper")
    v.set(65,28,6,S("lectern",facing="west"))
    # Interior ladder, top hatch and lookout gallery have space to stand.
    v.box(64,28,7,64,36,7,S("stripped_spruce_log"))
    v.box(64,28,8,64,36,8,S("ladder",facing="south"))
    v.box(61,36,5,66,36,10,PLANK)
    v.set(64,36,8,S("ladder",facing="south"))
    for x in (61,66):
        for z in (5,10): v.box(x,37,z,x,40,z,TIMBER)
    v.box(61,37,10,66,37,10,S("dark_oak_fence"))
    v.box(60,41,4,67,41,11,S("waxed_exposed_cut_copper_slab"))
    v.box(63,42,7,63,46,7,S("dark_oak_fence"))
    for x,y in ((64,45),(65,45),(66,44)): v.set(x,y,7,S("orange_wool"))
    v.set(62,39,9,S("lantern",hanging=True))
    v.set(62,40,9,S("iron_chain",axis="y"))
    # Upper east map room is short enough to leave the tower's signal visible.
    apron(v,72,88,3,11,27)
    room(v,73,87,4,10,27,4,S("light_gray_terracotta"),PATINA,82)
    roof(v,72,88,3,11,32,7,"mangrove")
    v.box(80,27,11,85,27,13,PLANK)
    v.set(75,28,5,S("cartography_table"))
    v.box(77,28,5,79,29,5,S("bookshelf"))


def hanging_quarter(v):
    # An iron-and-lime fish hangs from a projecting corbel above the net market.
    v.box(89,18,24,89,20,24,TIMBER)
    v.box(77,20,26,89,20,26,S("stripped_spruce_log",axis="x"))
    v.box(89,20,24,89,20,26,S("stripped_spruce_log",axis="z"))
    for x in (80,85):
        v.set(x,19,26,S("iron_chain",axis="y"))
    v.box(80,18,26,85,18,26,PATINA)
    v.box(81,17,26,84,17,26,S("waxed_exposed_cut_copper_slab",type="top"))
    v.set(79,18,26,S("waxed_weathered_cut_copper_stairs",facing="west"))
    v.set(78,19,26,S("waxed_weathered_cut_copper_slab"))
    v.set(78,17,26,S("waxed_weathered_cut_copper_slab",type="top"))
    v.set(85,18,27,S("polished_blackstone_button",face="wall",facing="south"))
    # The boarding house launders sailcloth on a line over the alley. Keep the
    # fabric high enough for the gallery underneath and sag its central span.
    for x in (42,51):
        v.box(x,25,19,x,30,19,TIMBER)
    for x in range(43,51):
        h = 29 if 45 <= x <= 48 else 30
        v.set(x,h,19,S("iron_chain",axis="x"))
        if x in (44,49): v.set(x,29,19,S("iron_chain",axis="y"))
        if x in (45,46,48): v.set(x,h-1,19,S("light_gray_wool" if x==48 else "white_wool"))
    # Small covered dormer and jettied shelf on the bunkhouse gable.
    v.box(11,32,9,15,33,9,PATINA)
    v.box(12,32,9,14,33,9,S("glass_pane"))
    v.box(10,34,8,16,34,10,S("waxed_exposed_cut_copper_slab"))


def galleries(v):
    # Each walkway is open at the doors behind it and wide enough to pass other
    # players. The shop roofs occupy part of the middle deck.
    for y,z0,z1 in ((20,21,23),(27,12,14)):
        v.box(7,y,z0,90,y,z1,PLANK)
        v.box(7,y+1,z0,90,y+2,z1,AIR)
        v.box(7,y-1,z1,90,y-1,z1,S("stripped_spruce_log",axis="x"))
        for a,b in ((7,21),(29,45),(50,64),(73,90)):
            v.box(a,y+1,z1,b,y+1,z1,S("dark_oak_fence"))
            for x in (a,b):
                v.set(x,y+2,z1,S("lantern"))
        for x in (8,19,32,43,52,63,75,87):
            v.set(x,y-2,z1,S("spruce_stairs",half="top",facing="north"))
    # Continuous 3-wide stair streets. At the middle landing visitors can also
    # turn onto the gallery and cross from the sailmaker's to the galley.
    for x0 in (24,68):
        v.box(x0,13,28,x0+2,13,28,PLANK)
        for start_z,bottom in ((28,13),(20,20)):
            for i in range(1,8):
                z = start_z-i
                v.box(x0,bottom+i+1,z,x0+2,bottom+i+4,z,AIR)
                v.box(x0,bottom+i-1,z,x0+2,bottom+i-1,z,PLANK)
                v.box(x0,bottom+i,z,x0+2,bottom+i,z,S("spruce_stairs",facing="north"))
                v.set(x0-1,bottom+i,z,S("stripped_dark_oak_log",axis="z"))
                v.set(x0-1,bottom+i+1,z,S("spruce_fence"))
        v.box(x0,20,20,x0+2,20,20,PLANK)
        v.box(x0,27,12,x0+2,27,12,PLANK)
        for y,z in ((20,20),(27,12)):
            v.box(x0-2,y,z,x0+3,y,z,PLANK)
            v.box(x0-2,y+1,z,x0+3,y+2,z,AIR)


def heights(v):
    # Stone pedestals and piers go in first, so the earlier rooms can share their
    # strongbacks with later floors without a post being planted through a door.
    # Build upper shells before the lower ones, which cut away any pilings passing
    # through the occupied rooms underneath.
    high_row(v)
    loft_row(v)
    shop_row(v)
    hanging_quarter(v)
    galleries(v)
