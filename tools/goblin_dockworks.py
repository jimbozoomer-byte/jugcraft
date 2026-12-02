"""Boiler court and high-mooring goblin settlements. Local entrances face the freight lane."""
import math

from town_voxels import S, Voxels


AIR = S("air")
RUST = S("jugcraft:kiln_red_corrugated_sheet")
PATINA = S("jugcraft:aged_green_corrugated_sheet")
IRON = S("jugcraft:riveted_iron_plating")
TIMBER = S("stripped_dark_oak_log")
PLANK = S("spruce_planks")
COPPER = S("waxed_cut_copper")
TEAL = "waxed_weathered_cut_copper"
LIFT = S("jugcraft:counterweight_lift")


def yard():
    v = Voxels()
    # Limit surface replacement to real streets and thresholds. Let the native grass
    # and topsoil continue around the corners and between the footings.
    for x in range(35):
        for z in range(27):
            spine = abs(x - (16 if z < 18 else 17)) <= (2 if z < 24 else 1)
            lane = abs(z - (11 if x < 16 else 10)) <= (2 if 3 < x < 32 else 1)
            west_pad = 1 <= x <= 13 and 1 <= z <= 23 and x+z > 3 and z-x < 21
            apron = (x-23)**2/76 + (z-6)**2/30 < 1
            east_pad = 22 <= x <= 33 and 14 <= z <= 23 and x-z < 18
            if spine or lane or west_pad or apron or east_pad:
                grain = (x*31 + z*17 + (x//3)*(z//2)*7) % 31
                v.set(x,0,z,S("gravel" if grain<4 else "coarse_dirt" if grain<13 else
                              "packed_mud" if grain<26 else "rooted_dirt"))
                v.box(x,1,z,x,3,z,AIR)
    # Cart wheels wear two pale runs into the main street; the center remains packed earth.
    for z in range(0, 24):
        center = 16 if z < 18 else 17
        for x in (center-1, center+1):
            v.set(x,0,z,S("coarse_dirt" if (z + x) % 7 < 2 else "gravel"))
        v.set(center,0,z,S("packed_mud"))
    for x in range(3, 14):
        v.set(x,0,10,S("polished_tuff" if x in (3,8,13) else "waxed_exposed_copper_grate"))
    for z in (9, 12):
        v.box(14,0,z,18,0,z,S("stripped_spruce_log",axis="x"))
    return v


def floor(v, x, y, z, w, d, height):
    v.box(x,y,z,x+w-1,y,z+d-1,PLANK)
    v.box(x,y+1,z,x+w-1,y+height,z+d-1,AIR)


def studs(v, xs, zs, low, high):
    for x in xs:
        for z in zs:
            v.box(x,low,z,x,high,z,TIMBER)


def sash(v, x, y, z, width, height, along_x=True):
    for i in range(width):
        px,pz = (x+i,z) if along_x else (x,z+i)
        v.box(px,y,pz,px,y+height-1,pz,S("iron_bars" if width>=4 and i==2 else "glass_pane"))


def pantry(v, x, y, z):
    v.set(x,y,z,S("barrel",facing="south"))
    v.set(x+1,y,z,S("crafting_table"))
    v.set(x+2,y,z,S("barrel",facing="up"))
    v.set(x,y+1,z,S("flower_pot"))
    v.set(x+2,y+1,z,S("lantern"))


def ladder(v,x,z,bottom,top,facing):
    v.box(x,bottom,z,x,top,z,S("ladder",facing=facing))


def deck_rail(v,x0,x1,y,z):
    v.box(x0,y,z,x1,y,z,S("spruce_fence"))


def boiler_bank(v):
    # Half courses carry the curve of each dished end into its cylinder. The red
    # vessel is the brick-lined stove; the smaller bare-copper vessel feeds it.
    for cx,cz,cy,radius,dome in ((10,5,6,3.7,3.7),(5,4,7,2.7,2.6)):
        for x in range(math.floor(cx-radius), math.ceil(cx+radius)+1):
            for z in range(math.floor(cz-radius), math.ceil(cz+radius)+1):
                r = math.hypot(x-cx,z-cz)
                if r>radius: continue
                if cx==10 and r>radius-1.1:
                    sheet = PATINA if z<=4 or (x<10 and z<7) else RUST
                    v.box(x,1,z,x,cy-1,z,sheet)
                    v.set(x,1,z,IRON)
                    v.set(x,cy-1,z,S("waxed_exposed_cut_copper"))
                cap = cy + dome * math.sqrt(1 - (r/radius)**2)
                half_courses = round(2 * (cap - cy))
                top = cy + half_courses//2
                material = S("red_terracotta") if cx==10 else COPPER
                if top>cy:
                    v.box(x,cy,z,x,top-1,z,material)
                slab = "polished_granite_slab" if cx==10 else "waxed_cut_copper_slab"
                v.set(x,top,z,S(slab) if half_courses%2 else material)
    # Saddle straps against the round shell, with the sight glass on its east side.
    for px,pz,facing in ((8,2,"north"),(12,2,"north"),(13,4,"east"),(7,6,"west")):
        ox = px + (facing=="east") - (facing=="west")
        oz = pz - (facing=="north")
        for y in (2,4):
            v.set(ox,y,oz,S("iron_trapdoor",facing=facing,open=True))
        v.set(ox,3,oz,S("light_gray_stained_glass_pane") if facing=="east"
              else S("iron_trapdoor",facing=facing,open=True))
    # Bolted manhole covers, a relief valve and a worn flight of access rungs.
    v.set(10,10,5,S("waxed_exposed_copper_grate"))
    v.set(10,11,5,S("lightning_rod"))
    v.set(5,10,4,S("waxed_cut_copper_slab"))
    v.set(5,11,4,S("grindstone",face="floor",facing="east"))
    ladder(v,11,1,2,6,"north")
    v.box(10,1,1,12,1,1,S("polished_tuff_slab",type="top"))
    for x in (9,11):
        v.set(x,2,8,IRON)
        v.set(x,3,8,S("waxed_copper_grate"))
    for y in (1,2): v.set(10,y,8,S("blast_furnace",facing="south"))
    v.box(8,4,8,12,4,8,S("waxed_cut_copper_slab",type="top"))
    v.box(12,3,7,14,3,7,COPPER)
    v.box(14,1,7,14,3,7,COPPER)
    v.set(14,1,7,IRON)
    v.set(14,2,8,S("lightning_rod",facing="south"))
    v.set(14,3,8,S("grindstone",face="wall",facing="south"))
    v.set(12,1,8,S("water_cauldron",level=2))


def smithy(v):
    floor(v,1,0,1,8,9,6)
    v.walls(1,1,1,8,4,9,S("bricks"))
    v.walls(1,5,1,8,6,9,PATINA)
    studs(v,(1,8),(1,9),1,6)
    sash(v,1,2,3,4,2,False)
    sash(v,3,2,1,3,2)
    sash(v,2,2,9,2,2)
    v.box(5,1,9,7,3,9,AIR)
    for x in (4,8):
        v.box(x,1,10,x,3,10,IRON)
        v.set(x,3,10,S("polished_blackstone_brick_stairs",facing="east" if x==4 else "west",half="top"))
    v.box(5,4,10,7,4,10,S("waxed_exposed_cut_copper"))
    v.set(6,5,10,S("waxed_copper_bulb",lit=True))
    v.set(2,1,2,S("barrel",facing="up"))
    v.set(2,1,5,S("anvil",facing="east"))
    v.set(2,1,7,S("water_cauldron",level=3))
    v.set(2,2,2,S("lantern"))
    v.box(1,6,0,8,6,10,S("waxed_exposed_cut_copper_slab"))
    boiler_bank(v)
    # Crooked chimney with two elbows, a rust collar and a real smoking stack.
    v.box(2,1,3,2,9,3,S("bricks"))
    v.set(2,9,3,COPPER)
    v.set(2,10,3,S("waxed_cut_copper_stairs",facing="east"))
    v.box(3,10,3,3,12,3,S("polished_blackstone_bricks"))
    v.set(3,13,3,IRON)
    v.set(3,14,3,S("campfire",lit=True))
    v.set(3,15,3,S("waxed_exposed_copper_grate"))
    v.set(3,1,3,S("smithing_table"))
    # A side-loading skip travels up the masonry wall to the charging drum.
    # Leave the operator's floor and the original workbench clear underneath.
    v.box(1,1,0,1,6,0,S("polished_blackstone_brick_wall"))
    v.box(7,1,0,7,6,0,S("polished_blackstone_brick_wall"))
    v.box(1,7,0,7,7,1,S("waxed_exposed_copper_grate"))
    v.box(1,7,0,7,7,0,IRON)
    v.set(4,9,1,S("jugcraft:deepstead_winding_gear"))
    for x in (3,5):
        v.box(x,4,0,x,6,0,S("iron_chain"))
        v.set(x,3,0,S("iron_bars"))
    v.box(3,2,0,5,2,0,IRON)
    v.set(4,3,0,S("raw_iron_block"))
    for x in (1,7):
        v.set(x,8,0,S("waxed_copper_grate"))
        v.set(x,8,1,S("spruce_fence"))
    # A long leaded inspection window and a low brass counterlight frame the
    # workers' entrance opposite the salvage bar.
    v.box(2,2,9,3,3,9,S("light_gray_stained_glass_pane"))
    v.box(1,1,10,3,1,10,S("waxed_exposed_cut_copper_slab",type="top"))
    v.set(3,4,10,S("waxed_exposed_cut_copper_stairs",facing="north",half="top"))
    for x in (3,6):
        v.set(x,4,6,S("iron_chain"))
        v.set(x,3,6,S("lantern",hanging=True))
    v.box(2,5,6,7,5,6,S("stripped_dark_oak_log",axis="x"))


def salvage_longhouse(v):
    floor(v,1,0,15,11,9,8)
    v.walls(1,1,15,11,4,23,S("spruce_planks"))
    studs(v,(1,6,11),(15,23),1,4)
    v.box(4,1,15,8,3,15,AIR)
    sash(v,11,2,17,4,2,False)
    sash(v,1,2,17,3,2,False)
    # A dry-docked hull forms the roof. Two scavenged copper straps wrap its
    # planking, with dark ribs at the eaves and rising stems at the ends.
    for x in range(13):
        rise = min(x, 12-x, 5)
        for z in range(13,26):
            hip = min(z-12, 26-z)
            slope = min(rise, hip+1)
            y = 4+slope
            if rise>hip+1:
                face = "south" if z<19 else "north"
            else:
                face = "east" if x<6 else "west"
            plank = "spruce" if x<=3 and z>=19 else "acacia"
            if z in (16,22):
                plank = "waxed_exposed_cut_copper"
            elif z in (13,25) or x in (0,12):
                plank = "dark_oak"
            if x in (5,6,7) and slope==5:
                v.set(x,y,z,S(plank+"_slab",type="bottom"))
            else:
                v.set(x,y,z,S(plank+"_stairs",facing=face))
            if z in (14,24) and 2<=x<=10:
                v.box(x,4,z,x,y-1,z,S("stripped_spruce_log",axis="x"))
    for z,dz in ((13,-1),(25,1)):
        v.set(6,7,z,S("stripped_dark_oak_log",axis="z"))
        v.set(6,8,z+dz,S("waxed_exposed_cut_copper_stairs",
                         half="top",facing="south" if dz<0 else "north"))
        v.set(6,9,z+dz,S("spruce_fence"))
        v.set(6,10,z+dz,S("waxed_copper_grate"))
    for x in (2,10):
        inward = 1 if x==2 else -1
        v.set(x,0,14,S("polished_tuff"))
        v.box(x,1,14,x,3,14,S("bone_block"))
        v.set(x,3,13,S("calcite"))
        v.set(x+inward,4,13,S("bone_block",axis="x"))
        v.set(x+2*inward,5,13,S("quartz_stairs",facing="east" if inward>0 else "west"))
        v.set(x+inward,4,14,S("orange_wall_banner",facing="south"))
        v.set(x,4,15,S("lantern"))
    for z in range(17,22): v.set(9,1,z,S("barrel",facing="west"))
    v.set(9,2,18,S("brewing_stand"))
    v.set(9,2,20,S("flower_pot"))
    v.set(9,2,21,S("lantern"))
    for z in range(17,21):
        v.set(2,1,z,S("dark_oak_stairs",facing="west"))
        v.set(4,1,z,S("spruce_slab",type="top"))
    for z in (17,20):
        v.set(4,1,z,S("spruce_stairs",facing="south" if z==17 else "north",half="top"))
    v.set(4,2,17,S("potted_brown_mushroom"))
    v.set(4,2,20,S("candle",candles=2,lit=True))
    # Casks, downward taps and a copper drip tray face the open serving window.
    for z in (17,19,21):
        v.set(8,3,z,S("barrel",facing="east"))
        v.set(9,3,z,S("tripwire_hook",facing="east"))
    v.box(7,3,17,7,3,21,S("stripped_spruce_log",axis="z"))
    for z in (17,21):
        v.box(7,1,z,7,2,z,TIMBER)
    pantry(v,5,1,22)
    v.set(8,0,13,COPPER)
    # Open the long side directly onto its barrel bar. The hinged serving ledge sits
    # beneath a shallow standing-seam lean-to, carried on two weather-worn knees.
    v.box(11,2,17,11,3,21,AIR)
    v.box(11,1,17,11,1,21,S("stripped_spruce_log",axis="z"))
    v.box(12,1,17,12,1,21,S("spruce_trapdoor",half="top"))
    v.box(12,0,16,14,0,22,PLANK)
    for side in (16,22):
        v.set(11,2,side,S("stripped_dark_oak_log"))
        v.set(12,3,side,S("dark_oak_stairs",half="top",facing="west"))
        v.set(13,3,side,S("stripped_dark_oak_log",axis="x"))
        v.box(14,1,side,14,3,side,S("spruce_fence"))
        v.set(14,1,side,S("tuff_brick_wall"))
    for gz in range(15,24):
        metal = "smooth_sandstone" if gz in (17,18,21) else TEAL
        v.set(11,5,gz,S(metal+"_slab"))
        v.set(12,4,gz,S(metal+"_slab",type="top"))
        v.set(13,4,gz,S(metal+"_slab"))
        v.set(14,3,gz,S(metal+"_slab",type="top"))
    v.set(13,2,16,S("lantern",hanging=True))
    v.set(13,2,22,S("lantern",hanging=True))
    v.set(11,1,16,S("barrel",facing="east"))
    # Wrap the rear sill and give the hearth a tall, smoke-blackened louvre.
    v.box(3,1,23,9,1,23,S("bricks"))
    sash(v,4,2,23,4,2)
    v.box(4,1,24,7,1,24,S("dark_oak_trapdoor",half="top"))
    v.box(4,4,24,7,4,24,S("spruce_slab",type="top"))
    # The raised smoke louvre straddles the ridge over the long trestle table.
    for x in (5,7):
        for z in range(17,21):
            v.set(x,10,z,S("stripped_dark_oak_log") if z in (17,20) else S("waxed_exposed_copper_grate"))
            v.set(x,11,z,S("dark_oak_stairs",facing="east" if x==5 else "west"))
    v.box(6,11,16,6,11,21,S("waxed_exposed_cut_copper_slab",type="top"))
    v.box(6,4,17,6,4,21,S("stripped_spruce_log",axis="z"))
    for z in (17,21):
        v.box(2,4,z,10,4,z,S("stripped_spruce_log",axis="x"))
        v.set(6,3,z,S("lantern",hanging=True))
    # The bleached side spars carry a trophy above the open arch. Two ochre scraps
    # hang from the cross beam, leaving the trader's lane open under the prongs.
    v.box(3,5,14,9,5,14,S("stripped_dark_oak_log",axis="x"))
    for px, step in ((2,1),(10,-1)):
        v.set(px,1,13,S("quartz_stairs",facing="south"))
        v.set(px+step,4,12,S("quartz_stairs",half="top",facing="south"))
        v.set(px+2*step,5,12,S("bone_block",axis="x"))
        v.set(px+3*step,6,12,S("quartz_slab"))
    v.set(6,6,14,S("bone_block"))
    v.set(6,6,13,S("skeleton_skull",rotation=8))
    for px, colour in ((3,"red"),(9,"yellow")):
        v.set(px,5,13,S(colour+"_wall_banner",facing="north"))


def inspector_house(v):
    floor(v,22,0,14,9,8,14)
    v.walls(22,1,14,30,4,21,S("tuff_bricks"))
    v.walls(22,5,14,30,8,21,S("bricks"))
    v.box(22,4,14,30,4,21,PLANK)
    v.box(21,8,13,31,8,22,PLANK)
    v.walls(22,9,14,30,12,21,S("green_terracotta"))
    studs(v,(22,30),(14,21),5,12)
    for y in (2,6,10):
        sash(v,24,y,21,4,2)
        sash(v,30,y,16,3,2,False)
        sash(v,22,y,17,3,2,False)
    v.box(24,1,14,26,3,14,AIR)
    v.box(24,0,11,26,0,13,S("tuff_bricks"))
    v.box(24,1,11,26,2,13,AIR)
    v.box(24,5,21,25,6,21,AIR)
    v.box(22,4,21,30,4,23,PLANK)
    deck_rail(v,22,30,5,23)
    for x in (22,30):
        v.set(x,5,22,S("spruce_fence"))
    for x in (22,26,30):
        v.set(x,3,22,S("dark_oak_stairs",facing="north",half="top"))
    for y in (4,8): v.set(29,y,15,AIR)
    ladder(v,29,15,1,8,"south")
    # Visitors enter straight into the weigh office. Its three floors have
    # different uses. Keep the entry aisle and ladder landings unobstructed.
    v.box(23,1,17,23,1,19,S("barrel",facing="east"))
    v.set(23,2,17,S("light_weighted_pressure_plate"))
    v.set(23,2,19,S("lantern"))
    v.set(28,1,15,S("lectern",facing="south"))
    v.box(27,1,20,28,1,20,S("bookshelf"))
    v.set(29,1,20,S("barrel",facing="west"))
    v.box(27,5,20,29,5,20,S("bookshelf"))
    v.set(23,5,16,S("spruce_stairs",facing="south"))
    v.set(23,5,18,S("cartography_table"))
    v.set(24,5,18,S("dark_oak_stairs",half="top",facing="east"))
    v.set(24,6,18,S("candle",lit=True))
    v.set(23,9,16,S("green_bed",facing="south",part="foot"))
    v.set(23,9,17,S("green_bed",facing="south",part="head"))
    v.set(24,9,17,S("barrel",facing="up"))
    v.set(24,10,17,S("lantern"))
    v.set(28,9,20,S("cartography_table"))
    v.set(29,9,20,S("bookshelf"))
    for x in range(21,32):
        rise = min(x-21,(31-x)//2+1)
        fy=13+rise
        cover = S(TEAL+"_stairs",facing="east") if x<25 else S(TEAL+"_slab",
                       type="top" if x%2==0 and x<31 else "bottom")
        v.box(x,fy,13,x,fy,22,cover)
        if fy>13 and 22<=x<=30:
            for z in (14,21): v.box(x,13,z,x,fy-1,z,S("stripped_spruce_log",axis="x"))
    v.box(21,1,15,21,11,15,COPPER)
    v.box(21,11,15,21,11,17,COPPER)
    v.box(21,11,17,21,16,17,COPPER)
    for y in (2,7,11,15): v.set(21,y,17 if y>11 else 15,IRON)
    v.set(21,17,17,S("waxed_copper_grate"))
    v.box(23,4,13,29,4,13,S("dark_oak_slab",type="top"))
    for x in (23,29): v.set(x,3,13,S("lantern",hanging=True))
    # Rusticated jambs and a keystone surround two outward-opening leaves.
    # The carved ticket wicket on the right remains at counter height.
    v.box(23,1,14,23,3,14,S("polished_tuff"))
    v.box(26,1,14,26,3,14,S("polished_tuff"))
    for x, hinge in ((24,"right"),(25,"left")):
        for half in ("lower","upper"):
            v.set(x,1 if half=="lower" else 2,14,S("spruce_door",facing="north",
                  open=True,hinge=hinge,half=half))
        v.set(x,3,14,S("yellow_stained_glass_pane"))
    for x in (23,26):
        v.set(x,3,13,S("tuff_brick_stairs",half="top",facing="south"))
    v.box(23,4,12,26,4,12,S("waxed_exposed_cut_copper_slab",type="top"))
    v.set(26,1,13,S("chiseled_tuff_bricks"))
    # The loading crew read the inspector's dispatch clock and speak through the low ticket hatch.
    sash(v, 24, 6, 14, 4, 2)
    for x in (23, 28):
        v.box(x, 6, 13, x, 7, 13, S("spruce_trapdoor", facing="south", open=True))
    v.box(23, 5, 13, 28, 5, 13, S("waxed_exposed_cut_copper_slab", type="top"))
    v.box(28, 2, 14, 29, 2, 14, S("iron_bars"))
    v.box(28, 1, 13, 29, 1, 13, S("spruce_slab", type="top"))
    # The secondhand enamel railway dial retains its engraved chapter ring.
    # Columns run east-to-west when the north face is viewed from the loading yard.
    for row in range(5):
        for col in range(5):
            v.set(28-col,13-row,13,S("jugcraft:customs_clock_tile",facing="north",tile=row*5+col))
    v.box(23,14,13,29,14,13,S("dark_oak_log",axis="x"))
    v.box(23,14,12,29,14,12,S("waxed_weathered_cut_copper_slab",type="bottom"))
    v.box(23,8,12,29,8,12,S("waxed_exposed_cut_copper_slab",type="top"))
    for x in (23, 29):
        v.box(x, 9, 14, x, 12, 14, S("stripped_spruce_log"))
    # The surveyor's oriel projects from the south-east bay of the chart room.
    # Bevel its two outer corners so the glass returns into the existing wall.
    for px in (25,29):
        v.set(px,7,22,S("dark_oak_stairs",facing="north",half="top"))
        v.set(px,8,23,S("waxed_exposed_cut_copper_stairs",facing="north",half="top"))
    v.box(25,9,21,29,11,21,AIR)
    for pz, left, right in ((22,25,29),(23,25,29),(24,26,28)):
        v.box(left,9,pz,right,9,pz,S("smooth_sandstone"))
        v.box(left,12,pz,right,12,pz,S("dark_oak_log",axis="x"))
        for px in (left,right):
            v.box(px,10,pz,px,11,pz,S("glass_pane"))
        v.box(left,13,pz,right,13,pz,S(TEAL+"_slab"))
    for px in (25,29):
        v.box(px,10,22,px,11,22,S("stripped_birch_log"))
    sash(v,26,10,24,3,2)
    v.set(27,10,24,S("iron_bars"))
    v.set(27,11,24,S("iron_bars"))
    # The exterior hot-water return is fed by a low pump, turns around the masonry
    # corner and rises clear of the eave in a tall, green-shod copper exhaust.
    v.box(30,0,21,33,0,23,S("tuff_bricks"))
    v.box(31,1,21,32,2,22,IRON)
    v.set(32,1,23,S("blast_furnace",facing="south"))
    v.set(31,2,22,S("waxed_copper_bulb",lit=True))
    v.box(33,1,21,33,6,21,COPPER)
    for fy in (2,6): v.set(33,fy,21,S("waxed_exposed_copper_grate"))
    v.box(33,6,19,33,6,20,COPPER)
    v.box(33,7,19,33,10,19,COPPER)
    v.box(32,10,19,32,10,20,COPPER)
    v.box(32,11,20,32,16,20,S("waxed_weathered_cut_copper"))
    for fy in (11,15): v.set(32,fy,20,IRON)
    v.set(32,17,20,S("campfire",lit=True))
    v.set(32,18,20,S("waxed_weathered_copper_grate"))
    v.set(31,7,19,S("dark_oak_stairs",facing="west",half="top"))
    v.set(32,7,19,S("stripped_dark_oak_log",axis="x"))
    v.set(30,5,17,S("chiseled_tuff_bricks"))
    # A glazed eyebrow dormer breaks the long copper slope over the survey bay.
    for z in range(15,20):
        v.set(30,14,z,S("stripped_dark_oak_log") if z in (15,19) else S("light_gray_stained_glass_pane"))
        v.set(30,13,z,S("stripped_spruce_log",axis="z"))
        ridge = min(z-15,19-z)
        v.box(28,15+ridge,z,31,15+ridge,z,
              S("waxed_exposed_cut_copper_slab",type="bottom") if z==17 else
              S(TEAL+"_stairs",facing="south" if z<17 else "north"))
        if ridge:
            v.box(30,15,z,30,14+ridge,z,S("stripped_spruce_log",axis="z"))
    v.box(31,13,16,31,13,18,S("dark_oak_trapdoor",half="top"))
    for z in (15,19):
        v.set(31,12,z,S("dark_oak_stairs",half="top",facing="west"))
    # Tie the hot-water riser to the west wall and fit its ground-level valve.
    v.set(20,2,15,S("grindstone",face="wall",facing="west"))
    for y in (4,8):
        v.set(21,y,15,IRON)
        v.set(21,y,16,S("waxed_exposed_cut_copper_stairs",half="top",facing="north"))


def crawler_bay(v):
    from goblin_ironworks import heavy_crawler_cells

    # The tread strips reach the entrance. The removable covers between them give the
    # mechanics access from below. The vehicle can be lifted out as one survival item.
    v.box(18,0,2,28,0,9,S("andesite"))
    for x in (22,24):
        v.box(x,0,0,x,0,1,S("gravel"))
        v.box(x,0,2,x,0,8,IRON)
    for z in (3,5,7):
        v.set(23,0,z,S("waxed_exposed_copper_grate"))
    v.box(27,0,3,27,0,8,S("polished_tuff"))
    v.set(27,0,8,S("waxed_oxidized_copper_grate"))
    # Double-flanged beam, knee braces and a traveling chain block. The winch sits
    # behind the cab with daylight over both stack caps.
    for x, inward in ((18,1),(28,-1)):
        side = "east" if inward > 0 else "west"
        v.box(x,0,7,x,0,9,S("tuff_bricks"))
        v.box(x,1,8,x,5,8,TIMBER)
        for y in (1,4):
            v.set(x,y,8,IRON)
        v.set(x,1,7,S("polished_tuff_stairs",facing="south"))
        v.set(x+inward,4,8,S("dark_oak_stairs",facing=side,half="top"))
        v.set(x+2*inward,5,8,S("dark_oak_stairs",facing=side,half="top"))
        v.set(x,4,7,S("waxed_copper_bulb",lit=True))
    v.box(17,6,8,29,6,8,S("polished_tuff_slab",type="top"))
    v.box(18,7,8,28,7,8,IRON)
    v.box(17,8,8,29,8,8,S("polished_tuff_slab",type="bottom"))
    for x in (22,24):
        v.set(x,6,8,S("grindstone",face="ceiling",facing="north"))
    v.set(23,6,8,S("waxed_cut_copper"))
    v.box(23,4,8,23,5,8,S("iron_chain"))
    v.set(23,3,8,S("grindstone",face="ceiling",facing="east"))
    # Oil bench and spares against the outside post, clear of the tracks.
    v.box(29,0,5,31,0,8,PLANK)
    v.set(30,1,7,S("smithing_table"))
    v.set(31,1,7,S("barrel",facing="west"))
    v.set(31,2,7,S("lantern"))
    v.set(29,1,8,S("barrel",facing="up"))
    for part, (across, up, away) in enumerate(heavy_crawler_cells()):
        v.set(24-across,1+up,3+away,S("jugcraft:goblin_heavy_recovery_crawler",
                                      facing="north",lit=True,part=part))


def lodgings(v,x,z,east):
    # Deck and diagonal knees extend a block beyond four iron-shod piles.
    floor(v,x-1,6,z-1,11,9,7)
    for px in (x,x+8):
        for pz in (z,z+6):
            v.set(px,0,pz,S("polished_tuff"))
            v.box(px,1,pz,px,6,pz,TIMBER)
            v.set(px,2,pz,IRON)
            sx,sz=1 if px==x else -1, 1 if pz==z else -1
            v.set(px+sx,4,pz,S("dark_oak_stairs",facing="west" if sx>0 else "east",half="top"))
            v.set(px,4,pz+sz,S("dark_oak_stairs",facing="north" if sz>0 else "south",half="top"))
        v.box(px,5,z,px,5,z+6,S("stripped_dark_oak_log",axis="z"))
    for pz in (z,z+6): v.box(x,5,pz,x+8,5,pz,S("stripped_spruce_log",axis="x"))
    siding=PATINA if east else RUST
    v.walls(x,7,z,x+8,10,z+6,siding)
    studs(v,(x,x+8),(z,z+6),7,10)
    for dz in (0,6):
        sash(v,x+2,8,z+dz,4,2)
        for px in (x+1,x+6):
            v.set(px,8,z+dz,S("spruce_trapdoor",facing="north" if dz==0 else "south",open=True))
    for px in (x,x+8): sash(v,px,8,z+2,3,2,False)
    v.box(x+1,6,z+6,x+7,6,z+8,PLANK)
    deck_rail(v,x+1,x+7,7,z+8)
    for px in (x+1,x+7):
        v.set(px,5,z+7,S("dark_oak_stairs",facing="north",half="top"))
        v.set(px,7,z+7,S("spruce_fence"))
    v.box(x+3,7,z+6,x+4,8,z+6,AIR)
    door=x if east else x+8
    v.box(door,7,z+2,door,9,z+3,AIR)
    # Each bridge mouth has a real propped-open door and a framed lintel. The
    # adjacent opening keeps the through-route clear even when someone closes it.
    facing = "west" if east else "east"
    for fy, half in ((7,"lower"),(8,"upper")):
        v.set(door,fy,z+2,S("spruce_door",facing=facing,half=half,hinge="left",open=True))
    for dz in (1,4): v.box(door,7,z+dz,door,9,z+dz,S("stripped_spruce_log"))
    v.box(door,10,z+1,door,10,z+4,S("stripped_dark_oak_log",axis="z"))
    outside = door-1 if east else door+1
    v.box(outside,10,z+1,outside,10,z+4,S("waxed_exposed_cut_copper_slab"))
    v.set(outside,9,z+4,S("lantern",hanging=True))
    # Deep external shutter boards, sills and the cream-painted casings remain
    # visible at street distance under the eave. A bunkhouse gets a side louvre
    # and the dispatch lodge a copper-backed projecting message box.
    for px in (x+1,x+6):
        v.box(px,8,z,px,9,z,S("stripped_birch_log"))
        v.box(px,8,z-1,px,9,z-1,S("spruce_trapdoor",open=True,facing="north"))
    v.box(x+2,7,z-1,x+5,7,z-1,S("dark_oak_slab",type="top"))
    v.box(x+1,10,z-1,x+6,10,z-1,S("spruce_slab"))
    outer = x+8 if east else x
    rim = x+9 if east else x-1
    v.box(rim,7,z+2,rim,7,z+4,S("waxed_cut_copper_slab",type="top"))
    v.box(rim,10,z+1,rim,10,z+5,S("dark_oak_slab"))
    for edge in (1,5): v.box(outer,8,z+edge,outer,9,z+edge,S("stripped_birch_log"))
    if east:
        v.set(rim,8,z+1,S("barrel",facing="east"))
    else:
        for dz in (2,4): v.set(rim,9,z+dz,S("dark_oak_trapdoor",open=True,facing="west"))
    pantry(v,x+1,7,z+1)
    if east:
        # A dispatcher's office opens onto the bridge, with its charts up in the loft.
        v.set(x+2,7,z+3,S("cartography_table"))
        v.set(x+2,7,z+4,S("spruce_stairs",facing="south"))
        v.box(x+7,7,z+2,x+7,8,z+3,S("bookshelf"))
    else:
        # Two bunks along the back wall leave a clear front door onto the loading gallery.
        for px in (x+3,x+6):
            v.set(px,7,z+1,S("red_bed",facing="north",part="head"))
            v.set(px,7,z+2,S("red_bed",facing="north",part="foot"))
    v.set(x+7,7,z+5,S("barrel"))
    v.set(x+7,8,z+5,S("lantern"))
    if east:
        for offset in range(-1,10):
            inset=min(offset+1,9-offset)
            fy=11+inset//2
            for pz in range(z-1,z+8):
                copper = "waxed_oxidized_cut_copper" if pz in (z+1,z+5) else TEAL
                v.set(x+offset,fy,pz,S(copper+"_slab",type="top" if inset%2 else "bottom"))
            if fy>11 and 0<=offset<=8:
                for pz in (z,z+6): v.box(x+offset,11,pz,x+offset,fy-1,pz,siding)
        # Upper chart loft and roof pennant give the blue house its own skyline.
        floor(v,x+4,12,z+1,4,4,4)
        v.walls(x+4,13,z+1,x+7,15,z+4,S("stripped_spruce_log",axis="x"))
        sash(v,x+5,14,z+4,2,1)
        sash(v,x+7,14,z+2,2,1,False)
        v.box(x+3,16,z,x+8,16,z+5,S("dark_oak_slab",type="top"))
        v.box(x+6,11,z+2,x+6,12,z+2,AIR)
        v.box(x+6,7,z+1,x+6,13,z+1,PLANK)
        ladder(v,x+6,z+2,7,12,"south")
        v.set(x+5,13,z+3,S("cartography_table"))
        v.set(x+6,17,z+3,IRON)
        v.box(x+6,18,z+3,x+6,20,z+3,S("spruce_fence"))
        v.set(x+7,20,z+3,S("yellow_wool"))
        v.set(x+8,20,z+3,S("red_wall_banner",facing="east"))
        dispatch_window(v,x,z)
    else:
        # Saltbox roof runs across the bunkhouse, with a long patched front slope ending
        # above the gallery and short steep boards to windward. Each gable closes to the ridge.
        for dz, height in enumerate((11,12,13,14,14,13,13,12,12,11)):
            pz=z-1+dz
            for px in range(x-1,x+10):
                material="waxed_exposed_cut_copper" if px in (x+2,x+7) else "acacia"
                if dz in (3,4):
                    v.set(px,height,pz,S(material+"_slab",type="bottom" if dz==4 else "top"))
                elif dz<3:
                    v.set(px,height,pz,S(material+"_stairs",facing="south"))
                else:
                    v.set(px,height,pz,S(material+"_slab",type="top" if dz%2 else "bottom"))
            if height>11 and z<=pz<=z+6:
                for px in (x,x+8):
                    v.box(px,11,pz,px,height-1,pz,RUST)
        v.box(x,11,z+1,x,12,z+3,S("ochre_froglight",axis="y"))
        v.box(x-1,11,z+1,x-1,12,z+3,S("spruce_trapdoor",facing="west",open=True))
        v.box(x+1,7,z+1,x+1,14,z+1,S("bricks"))
        v.set(x+1,15,z+1,IRON)
        v.set(x+1,16,z+1,S("campfire",lit=True))
        v.set(x+1,17,z+1,S("waxed_exposed_copper_grate"))
        sail_loft(v,x,z)
    for px in (x,x+8):
        # Splayed knee braces take the load of each front balcony back into its piles.
        direction=1 if px==x else -1
        for reach in (1,2,3):
            v.set(px+direction*reach,reach+1,z+6,S("stripped_dark_oak_log",axis="x"))
            v.set(px+direction*reach,reach+2,z+6,S("dark_oak_stairs",
                  facing="east" if direction>0 else "west",half="top"))
        v.set(px,1,z+6,S("tuff_bricks"))


def dispatch_window(v,x,z):
    # A cantilevered chart room surveys the quay. It opens into the office on one side
    # of the gallery; the other side stays open as an outside landing.
    v.box(x+1,7,z+6,x+4,9,z+6,AIR)
    for dz,left,right in ((7,1,5),(8,1,5),(9,2,4)):
        v.box(x+left,6,z+dz,x+right,6,z+dz,PLANK)
        v.box(x+left,7,z+dz,x+right,7,z+dz,S("smooth_sandstone"))
        if left+1<right and dz!=9:
            v.box(x+left+1,7,z+dz,x+right-1,7,z+dz,AIR)
        for dx in (left,right):
            v.box(x+dx,8,z+dz,x+dx,9,z+dz,S("glass_pane"))
        v.box(x+left,10,z+dz,x+right,10,z+dz,S("stripped_dark_oak_log",axis="x"))
        v.box(x+left-1,11,z+dz,x+right+1,11,z+dz,S(TEAL+"_slab",type="top" if dz==7 else "bottom"))
    sash(v,x+2,8,z+9,3,2)
    for dx in (1,5):
        v.box(x+dx,8,z+8,x+dx,9,z+8,S("stripped_birch_log"))
        v.set(x+dx,5,z+7,S("dark_oak_stairs",half="top",facing="north"))
    v.set(x+3,9,z+9,S("iron_bars"))
    v.set(x+3,8,z+9,S("iron_bars"))
    v.box(x+6,7,z+6,x+6,8,z+6,AIR)
    v.set(x+3,7,z+8,S("lectern",facing="north"))
    # Parcel lockers and a weigh table occupy a side of the lower store.
    v.box(x+1,0,z+2,x+7,0,z+5,PLANK)
    v.box(x+7,1,z+2,x+7,3,z+5,PATINA)
    for dz in (2,3,5):
        v.box(x+6,1,z+dz,x+6,2,z+dz,S("barrel",facing="west"))
    v.box(x+2,1,z+5,x+4,1,z+5,S("spruce_slab",type="top"))
    v.set(x+3,2,z+5,S("light_weighted_pressure_plate"))
    v.set(x+2,5,z+4,S("lantern",hanging=True))


def sail_loft(v,x,z):
    # A jib cantilevers over the cargo door, with a wound drum, pulley and a strapped
    # timber bundle above a receiving pallet. The open gallery remains beside it.
    v.box(x+4,7,z+6,x+6,10,z+6,AIR)
    for dx in (3,7):
        v.box(x+dx,7,z+6,x+dx,11,z+6,TIMBER)
        v.set(x+dx,11,z+7,S("dark_oak_stairs",facing="north",half="top"))
    v.box(x+3,11,z+6,x+7,11,z+6,S("stripped_spruce_log",axis="x"))
    v.box(x+4,7,z+8,x+6,7,z+8,AIR)
    v.box(x+5,12,z+5,x+5,12,z+10,S("stripped_dark_oak_log",axis="z"))
    v.set(x+5,12,z+7,IRON)
    v.set(x+5,11,z+10,S("grindstone",face="ceiling",facing="east"))
    v.box(x+5,6,z+10,x+5,10,z+10,S("iron_chain"))
    v.box(x+4,5,z+10,x+6,5,z+10,S("stripped_spruce_log",axis="x"))
    v.set(x+5,5,z+10,IRON)
    v.box(x+3,0,z+9,x+7,0,z+11,PLANK)
    for dx in (3,7): v.set(x+dx,1,z+11,S("spruce_slab"))
    # Rolled canvas and a workbench make use of the high, dry space under the eaves.
    v.set(x+2,7,z+5,S("loom",facing="east"))
    v.set(x+1,8,z+5,S("white_wall_banner",facing="east"))
    for dx in (1,2):
        v.box(x+dx,1,z+3,x+dx,1,z+5,S("bone_block",axis="z"))
        v.set(x+dx,1,z+4,S("stripped_spruce_log",axis="z"))


def causeway(v):
    v.box(11,6,16,22,6,19,PLANK)
    deck_rail(v,11,22,7,16)
    deck_rail(v,13,22,7,19)
    for x in (12,21):
        v.set(x,0,17,S("polished_tuff"))
        v.box(x,1,17,x,5,17,TIMBER)
        v.set(x,2,17,IRON)
        for dx in (-1,1):
            v.set(x+dx,5,17,S("dark_oak_stairs",facing="west" if dx>0 else "east",half="top"))
    v.box(11,6,19,12,6,22,PLANK)
    deck_rail(v,11,12,7,22)
    v.box(18,0,20,20,0,21,PLANK)
    for step in range(6):
        x=18-step
        for z in (20,21):
            v.set(x,step+1,z,S("spruce_stairs",facing="west"))
            v.set(x,step,z,S("stripped_dark_oak_log",axis="z"))
        v.set(x,step+1,22,S("stripped_spruce_log",axis="x"))
        v.set(x,step+2,22,S("spruce_fence"))
    for x in (11,22):
        v.box(x,7,16,x,10,16,S("spruce_fence"))
        v.set(x,10,17,S("iron_chain",axis="z"))
        v.set(x,9,17,S("lantern",hanging=True))
    for x in range(12,22):
        y=10 if x in (12,21) else 9
        v.set(x,y,16,S("iron_chain",axis="x"))
        if x in (13,20): v.set(x,10,16,S("iron_bars"))
    # Bollards, a drip rail and braced stringers distinguish the working bridge
    # from a run of unbroken planks. Keep its two walking lanes clear.
    for x in (12,16,21):
        v.set(x,6,19,S("stripped_dark_oak_log",axis="z"))
        if x!=12:
            v.set(x,7,19,IRON)
            v.set(x,8,19,S("spruce_slab"))
    for x in range(12,22):
        v.set(x,5,16,S("stripped_spruce_log",axis="x"))
        v.set(x,5,19,S("stripped_dark_oak_log",axis="x"))
    for x in (13,20):
        direction = 1 if x==13 else -1
        v.set(x,3,17,S("stripped_spruce_log",axis="x"))
        v.set(x+direction,4,17,S("dark_oak_stairs",facing="east" if direction>0 else "west",half="top"))
    v.set(14,8,16,S("lantern",hanging=True))

def shipping_shed(v):
    # An open-front, sawtooth-roof maintenance hall. Worktables sit at grade under the
    # warm clerestory so a visitor can see the riveter from the entrance to the yard.
    floor(v,1,0,1,10,8,7)
    v.box(1,1,1,10,4,1,RUST)
    v.box(1,1,1,1,4,8,S("tuff_bricks"))
    v.box(10,1,1,10,3,8,PATINA)
    sash(v,1,2,3,3,2,False)
    sash(v,4,2,1,3,2)
    studs(v,(1,10),(1,8),1,4)
    v.box(1,4,8,10,4,8,S("stripped_dark_oak_log",axis="x"))
    for x in range(0,12):
        for z in range(0,10):
            # A run of three descending shingles with a glazed vertical edge.
            y = 6 - (x%4)//2
            v.set(x,y,z,S("waxed_weathered_cut_copper_slab",type="top" if x%2==0 else "bottom"))
            if x in (0,4,8) and 1 <= z <= 8:
                v.set(x,5,z,S("light_gray_stained_glass"))
    v.set(2,1,2,S("barrel", facing="up"))
    v.set(3,1,3,S("smithing_table"))
    v.set(2,1,5,S("grindstone",facing="south"))
    v.set(9,1,2,S("blast_furnace",facing="south"))
    v.box(9,2,2,9,6,2,COPPER)
    v.set(9,6,2,IRON)
    v.set(9,7,2,S("campfire",lit=True))
    v.set(9,8,2,S("waxed_exposed_copper_grate"))
    v.set(4,3,8,S("lantern",hanging=True))
    # The freight shed has three clear glazed roof teeth and a loading platform
    # one step above the yard. The smithing counter and riveter stay at grade.
    for x in (0,4,8):
        v.box(x,6,1,x,6,8,S("light_gray_stained_glass"))
        v.box(x,7,0,x,7,9,S("waxed_oxidized_cut_copper_slab"))
        for z in (1,5,8): v.set(x,6,z,IRON)
    v.box(7,0,7,10,0,10,S("tuff_bricks"))
    v.box(8,1,8,9,1,9,S("spruce_slab"))
    v.set(9,1,8,S("spruce_slab",type="top"))
    v.set(9,2,8,S("barrel",facing="west"))
    v.box(7,5,8,10,5,10,S("waxed_exposed_cut_copper_slab"))
    v.set(10,4,9,S("dark_oak_stairs",half="top",facing="north"))
    v.box(1,3,2,1,3,6,S("waxed_exposed_copper_grate"))
    v.box(2,3,1,7,3,1,S("stripped_spruce_log",axis="x"))
    v.set(2,2,1,S("lantern",hanging=True))
    for x in (3,4,7,8,9):
        v.set(x,1,14,S("barrel",facing="north"))
    for x in (2,10):
        v.box(x,1,12,x,3,12,TIMBER)
        v.set(x,3,13,S("lantern",hanging=True))
    # Reclaimed sailcloth rolls out of the undercroft for the salvage counter.
    for z in (12,13,14):
        for x in range(2,11):
            cloth = "yellow" if x in (3,7) else "red" if x in (2,4,6,8) else "orange"
            v.set(x,4 if z==12 else 5,z,S(cloth+"_wool"))
    v.set(6,0,13,S("waxed_exposed_cut_copper"))


def passenger_cage(v):
    # Open on the street side at grade and on the boarding side above; both car floors
    # are the real Jugcraft lift. The chain beside the shaft carries the visible weight.
    for x in (14,18):
        for z in (8,11):
            v.set(x,0,z,IRON)
            v.box(x,1,z,x,18,z,TIMBER)
            for y in (3,9,15):
                v.set(x,y,z,IRON)
    for y in (6,12,17):
        v.box(14,y,8,18,y,8,S("stripped_dark_oak_log",axis="x"))
        for x in (14,18):
            v.box(x,y,8,x,y,11,S("stripped_dark_oak_log",axis="z"))
    v.box(18,1,10,18,18,10,S("iron_chain"))
    v.box(18,6,10,18,8,10,IRON)
    v.box(14,0,8,18,0,11,S("waxed_cut_copper"))
    v.set(16,0,9,LIFT)
    v.box(16,1,9,16,18,9,AIR)
    for x in (14,18):
        v.set(x,4,11,S("waxed_copper_bulb",lit=True))
    # Winding drums and diagonal cheek braces give the shaft an identifiable
    # mechanism. Keep the lift column and its boarding faces clear.
    for y in (2,8,14):
        for dx in (1,2,3):
            v.set(14+dx,y+dx-1,8,S("spruce_fence"))
    v.box(19,0,8,20,0,11,S("tuff_bricks"))
    v.box(19,1,9,20,1,10,IRON)
    for x in (19,20):
        v.set(x,2,9,S("barrel",facing="east"))
        v.set(x,2,10,S("waxed_cut_copper"))
    v.set(20,3,10,S("lever",face="floor",facing="north"))
    v.set(19,3,9,S("iron_chain",axis="x"))


def dirigible(v):
    cx, cz = 17, 8
    # A keelboat gondola slung below a broad stitched, red-tipped gas envelope.
    for x in range(7,29):
        reach = min(4, 1+min(x-7,28-x))
        v.box(x,19,cz-reach,x,19,cz+reach,PLANK)
        for z in (cz-reach,cz+reach):
            v.set(x,19,z,S("dark_oak_log",axis="x"))
            v.set(x,20,z,S("dark_oak_fence"))
        if reach>=3:
            v.box(x,18,cz-reach+1,x,18,cz+reach-1,S("dark_oak_planks"))
        if reach>=4:
            v.box(x,17,cz-1,x,17,cz+1,S("dark_oak_log",axis="x"))
    v.set(16,19,9,LIFT)
    v.box(16,17,9,16,18,9,AIR)
    v.set(17,20,7,AIR)
    for x in (11,17,23):
        for z in (4,12):
            v.set(x,20,z,IRON)
            v.box(x,21,z,x,28,z,S("iron_chain"))
            v.set(x,23,z,S("waxed_cut_copper"))
    # Portholes down the side of the dark keel, and a glazed forecastle with a
    # copper visor. Its door opens onto the same deck on which the pilot stands.
    for x in (11,14,20,23):
        for z in (5,11):
            v.set(x,18,z,S("waxed_exposed_copper_grate"))
    for x in range(9,14):
        for z in (6,10):
            v.set(x,20,z,PATINA)
            v.set(x,21,z,TIMBER if x in (9,13) else S("light_blue_stained_glass_pane"))
    for z in range(6,11):
        v.set(9,21,z,S("waxed_cut_copper") if z in (6,10) else S("light_blue_stained_glass_pane"))
    v.box(8,22,5,13,22,11,S("waxed_exposed_cut_copper_slab",type="top"))
    v.set(11,22,8,S("waxed_copper_grate"))
    v.box(8,20,7,9,21,9,COPPER)
    v.set(9,21,8,S("waxed_copper_bulb",lit=True))
    v.set(10,20,8,S("cartography_table"))
    v.set(24,20,8,S("barrel"))
    v.set(25,20,8,S("lantern"))
    # Longitudinal warm ivory cloth set against lower terracotta and red nose panels.
    for x in range(3,32):
        for z in range(2,15):
            for y in range(24,37):
                dx,dy,dz=(x-cx)/14.2,(y-30)/5.8,(z-cz)/6.2
                r=dx*dx+dy*dy+dz*dz
                if not .54 < r <= 1: continue
                if abs(x-cx)>=11:
                    cloth="red_wool"
                elif x in (8,9,17,24,25):
                    cloth="yellow_terracotta" if y<29 else "yellow_wool"
                elif y<=26 or (y==27 and x%9<4):
                    cloth="terracotta"
                elif 11<=x<=13 and 31<=y<=32 and z>cz:
                    cloth="light_gray_wool"
                elif y>=34:
                    cloth="white_wool"
                else:
                    cloth="smooth_sandstone" if y<=28 else "white_terracotta"
                v.set(x,y,z,S(cloth))
    # Paired tail vanes and a dorsal pennant. Their spars meet the envelope.
    for px in range(26,33):
        length = px-25
        for dz in range(1,length+1):
            for side in (-1,1):
                v.set(px,30,cz+dz*side,S("red_wool" if px<32 else "dark_oak_slab"))
        if px<=31:
            for y in range(31,32+length//2):
                v.set(px,y,cz,S("red_wool" if px!=31 else "dark_oak_planks"))
    v.set(7,20,8,S("spruce_fence"))
    v.set(7,21,8,S("lantern"))
    # Steering wheel and captain's padded bench leave the mate's walkway clear.
    v.set(20,20,8,S("lectern",facing="west"))
    v.set(21,20,8,S("spruce_stairs",facing="east"))
    # The port and starboard propeller pods hang under riveted copper outrigger
    # arms. Opposite dark blade tips silhouette clearly against sky and ivory sail.
    for side in (-1,1):
        wing=cz+side*6
        near=cz+side*4
        v.box(24,19,near,24,19,wing,S("stripped_dark_oak_log",axis="z"))
        v.box(24,19,wing,26,19,wing,COPPER)
        v.set(25,20,wing,S("waxed_exposed_copper_grate"))
        v.set(27,19,wing,IRON)
        v.set(27,20,wing,S("dark_oak_trapdoor",facing="west",open=True))
        v.set(27,18,wing,S("dark_oak_trapdoor",facing="west",open=True))
    # High-contrast offset chevron sewn through both outer surfaces, following
    # their curvature rather than adding a suspended flat panel outside the gas bag.
    for x in range(11,17):
        for y in range(28,33):
            offset=x-11
            if y-28 not in (abs(3-offset), abs(3-offset)+1): continue
            for side in (-1,1):
                for reach in range(6,1,-1):
                    pos=(x,y,cz+side*reach)
                    if v.get(*pos) in (None,AIR): continue
                    v.set(*pos,S("red_terracotta"))
                    break


def loading_wharf(v):
    # The weighbridge is one step above the cart road. Iron-bound pilings, end-grain
    # beams and a clipped corner keep the delivery platform legible from the lift.
    for x in range(22, 33):
        for z in range(2, 9):
            if x >= 31 and z < x-29:
                continue
            end_beam = z in (2, 8)
            v.set(x,1,z,S("stripped_spruce_log",axis="x") if end_beam else PLANK)
    for x,z in ((22,2),(22,8),(30,2),(32,4),(32,8)):
        v.set(x,0,z,S("polished_tuff"))
        v.set(x,1,z,IRON)
        if z != 8:
            v.set(x,2,z,S("dark_oak_fence"))
    for x in range(24, 28):
        v.set(x,1,9,S("spruce_stairs",facing="north"))
    # The counterweighted jib pivots over a pallet. Its diagonal backstay and
    # winch drum make the load path visible from both approaches to the quay.
    v.box(29,2,4,29,5,4,TIMBER)
    v.set(29,2,4,IRON)
    v.box(26,6,4,31,6,4,S("stripped_dark_oak_log",axis="x"))
    for x,y in ((28,4),(27,5)):
        v.set(x,y,4,S("dark_oak_stairs",facing="east",half="top"))
    v.set(31,5,4,IRON)
    v.set(26,6,4,S("waxed_cut_copper"))
    v.box(26,4,4,26,5,4,S("iron_chain"))
    v.set(26,3,4,S("grindstone",face="ceiling",facing="east"))
    v.set(26,2,4,S("barrel",facing="up"))
    for x,z in ((30,5),(31,5),(31,6)):
        v.set(x,2,z,S("barrel",facing="south"))
    v.set(31,3,5,S("barrel",facing="south"))
    v.set(22,3,2,S("lantern"))


def freight_yard(station):
    v = yard()
    if station:
        for x in (2,23):
            lodgings(v,x,15,x>10)
        # The trader receives freight at the scale under the west lodging. Visitors
        # can approach the open counter from the lane or walk through the undercroft.
        v.box(3,0,13,9,0,16,PLANK)
        v.box(4,1,12,8,1,12,S("barrel",facing="north"))
        v.set(4,2,12,S("light_weighted_pressure_plate"))
        v.set(8,2,12,S("lantern"))
        for x in (3,9):
            v.box(x,1,12,x,3,12,TIMBER)
            v.set(x,3,13,S("dark_oak_stairs",facing="south",half="top"))
        for x in range(3,10):
            v.box(x,4,11,x,4,14,S("waxed_exposed_cut_copper_slab",type="bottom")
                  if x in (3,6,9) else S("spruce_slab",type="bottom"))
        v.set(3,1,15,S("barrel",facing="east"))
        v.set(3,2,15,S("barrel",facing="up"))
        shipping_shed(v)
        causeway(v)
        passenger_cage(v)
        dirigible(v)
        loading_wharf(v)
    else:
        smithy(v)
        salvage_longhouse(v)
        inspector_house(v)
        crawler_bay(v)
        v.box(15,0,5,17,0,8,S("waxed_cut_copper"))
        v.box(16,1,6,16,2,6,AIR)
    return v

