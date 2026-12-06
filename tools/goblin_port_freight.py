"""Fittings for the third revision of Scrapwater. Positive Z faces the harbour mouth."""
from goblin_dockworks import AIR, TIMBER
from town_voxels import S


def prop(name, facing, **properties):
    return S("jugcraft:" + name, facing=facing, **properties)


def counter_jambs(v):
    # The bottom sleeve is cladding on the same full-section timber. Carry the
    # vertical grain to the bearing and seat the header on both outside jambs.
    for z in (27, 35):
        v.box(34, 9, z, 34, 11, z, TIMBER)
        v.box(34, 12, z, 35, 12, z, S("stripped_dark_oak_log", axis="x"))
        v.set(35, 11, z, prop("riveted_knee_brace", "east"))


def chandlery_frontage(v):
    # Reclaimed hull planks below sill height, stepped up on the blank return.
    # The original north door and recessed glass openings stay in use.
    boards = S("jugcraft:salt_worn_hull_boards")
    v.box(74, 8, 39, 79, 8, 39, boards)
    v.box(83, 8, 39, 86, 10, 39, boards)
    # The lugger's renewed boarding plank is level with the quay. A short
    # run of the same salvaged timber marks the west stair's bottom tread.
    v.box(33, 7, 51, 36, 7, 52, S("jugcraft:salt_worn_hull_slab", type="top"))
    v.box(29, 8, 37, 33, 8, 37, prop("salt_worn_hull_stairs", "north"))
    for x in (75, 77):
        v.set(x, 9, 39, boards)
        v.set(x, 9, 38, prop("crooked_amber_sash", "north"))
    # At the public entrance the awning is fixed to the shop wall. Two float
    # curtains at the north door leave its middle and the footpath open.
    for z in (42, 43, 44):
        v.set(72, 11, z, prop("spliced_sailcloth_awning", "west"))
    for x in (80, 82):
        v.set(x, 10, 39, prop("fishing_float_curtain", "north"))
    v.set(72, 9, 40, prop("forwarding_box", "west"))
    v.set(70, 10, 45, prop("hanging_spool_sign", "west"))
    v.set(28, 10, 38, prop("hanging_wrench_sign", "north"))
    v.set(55, 24, 21, prop("hanging_bottle_sign", "south"))
    # Run the flashing into the tar loft's join with the projecting lower
    # roof. Set a matching repair above the public arcade's street windows.
    for x in range(87, 92):
        v.set(x, 15, 57, prop("scrap_flashing", "south"))
    for x in range(74, 80):
        v.set(x, 11, 38, prop("scrap_flashing", "north"))


def fish_auction(v):
    # Auction day. The ice trays replace the barrel lids. The third barrel at
    # the end of the counter leaves a buyer room to put down a basket.
    for x in (23, 26):
        v.set(x, 9, 57, prop("fish_lot_tray", "east" if x == 26 else "south"))
    v.set(25, 8, 59, prop("tied_provision_sacks", "east"))
    v.set(22, 8, 59, prop("open_ballast_bin", "south"))
    # The stencils are removable plaques on functional Item Crates. Keep the
    # quay side exposed so players can deposit or take cargo from that face.
    for x, plate in ((20, "freight_stencil_plate"), (22, "freight_stencil_plate_fish")):
        v.set(x, 8, 53, S("jugcraft:item_crate"))
        v.set(x, 8, 54, prop(plate, "south"))
    # Sacks sit below gunwale height in the aft hold, with the gangplank clear.
    v.set(39, 6, 58, prop("tied_provision_sacks", "west"))


def drydock_and_repair_bay(v):
    # The anchor model includes its own sheer frame. Align its feet with the
    # inset docking timbers and let the replacement fluke silhouette against the sea.
    v.box(71, 7, 54, 72, 7, 54, S("stripped_dark_oak_log", axis="x"))
    for part in range(6):
        v.set(72 - part % 2, 8 + part // 2, 54, prop("spliced_fluke_anchor", "north", part=part))
    # Replace the drydock's travelling block. Its existing chain still runs
    # down to the iron band on the suspended timber.
    v.set(74, 16, 61, prop("snatch_block_hook", "west"))
    v.set(57, 8, 51, prop("mooring_post", "west"))
    v.set(58, 8, 51, prop("hawser_coil", "west"))
    v.set(65, 6, 53, S("stripped_dark_oak_log", axis="z"))
    v.set(64, 6, 53, prop("bilge_pump_outlet", "west"))
    v.set(65, 5, 53, S("waxed_weathered_cut_copper"))
    # The spare tread sits on the outer side of the working crawler. The worker
    # can still cross the bay between the shop doorway and the freight lane.
    v.set(27, 8, 43, prop("crawler_tread_rack", "east"))
    v.set(26, 8, 46, prop("rivet_bucking_bench", "east"))
    v.set(27, 8, 48, S("jugcraft:item_crate"))
    v.set(27, 8, 47, prop("freight_stencil_plate_cog", "north"))


def galley_and_bunks(v):
    # A serving counter fits behind the boarding-house arcade. Leave room at
    # either end for the staff; the keg and shelves go behind the counter.
    for x in range(47, 52):
        v.set(x, 21, 18, prop("hull_rib_bar_front", "south"))
    # Cask wall, glass racks and red-painted paneling wrap around the end of
    # the bar. The western window and its deep sill look out onto the gallery.
    boards = S("jugcraft:salt_worn_hull_boards")
    v.box(46, 21, 12, 54, 21, 12, boards)
    v.box(46, 22, 12, 54, 22, 12, S("mangrove_planks"))
    v.box(46, 24, 12, 54, 24, 12, S("stripped_spruce_log", axis="x"))
    v.box(45, 21, 13, 45, 21, 19, boards)
    for z in (13, 17, 19):
        v.box(45, 21, z, 45, 24, z, TIMBER)
    for z in (16, 18):
        v.set(45, 22, z, S("mangrove_planks"))
        v.set(45, 23, z, S("red_terracotta"))
    v.box(46, 21, 14, 46, 21, 15, S("spruce_trapdoor", half="top", facing="east"))
    for x in range(47, 53):
        v.set(x, 21, 13, S("barrel", facing="south") if x in (47, 51, 52) else boards)
        v.set(x, 22, 13, S("spruce_slab"))
    v.set(48, 21, 16, S("barrel", facing="up"))
    v.set(48, 22, 16, prop("header_keg", "south"))
    for x in (47, 50):
        v.set(x, 23, 13, prop("bottle_pigeonholes", "south"))
    # Remove the two pressure-plate tables. Carry the existing chairs to the
    # free side of the room, keeping a straight aisle in from the balcony.
    for x in (48, 52):
        for z in (14, 15, 16):
            if (x, z) != (48, 16):
                v.set(x, 21, z, AIR)
        v.set(x, 22, 15, AIR)
    for x in (56, 59):
        v.set(x, 21, 15, prop("mess_table", "south"))
        v.set(x, 21, 14, S("spruce_stairs", facing="north"))
        v.set(x, 21, 16, S("spruce_stairs", facing="south"))
    for x in range(54, 61):
        for z in (17, 18):
            v.set(x, 21, z, S("green_carpet" if x not in (54,60) else "cyan_carpet"))
    v.set(62, 23, 18, S("wall_torch", facing="west"))
    v.box(50, 24, 12, 50, 24, 20, S("stripped_dark_oak_log", axis="z"))
    v.set(50, 23, 16, prop("patch_pane_lantern", "south", hanging=True))
    # A smaller dispensing counter connects the same set to the tiled cookfire
    # across the gallery. The blue bunk corner occupies the quieter red loft.
    v.set(79, 21, 16, prop("hull_rib_bar_front", "south"))
    v.set(80, 21, 16, prop("hull_rib_bar_front", "south"))
    v.set(81, 21, 13, S("barrel", facing="up"))
    v.set(81, 22, 13, prop("header_keg", "south"))
    for part in range(2):
        v.set(36 - part, 21, 16, prop("rag_hammock", "north", part=part))
        v.set(38, 21 + part, 16, prop("sailcloth_privacy_screen", "south", part=part))
    v.set(39, 23, 18, S("wall_torch", facing="north"))


def pilots_and_navigation(v):
    # Staff gauge screwed to the landing's outside timber. Its lowest enamel
    # mark meets the water surface. This edge is clear of the sea ladder.
    v.set(62, 6, 60, S("stripped_dark_oak_log", axis="x"))
    v.set(62, 6, 61, prop("tide_staff", "south"))
    # Keep the chart north-up relative to the templated bay. The telescope
    # and signal line face the gap between the port and starboard beacons.
    v.set(46, 28, 7, prop("weighted_chart_table", "north"))
    v.set(45, 28, 6, S("barrel", facing="up"))
    v.set(45, 29, 6, prop("sounding_ledger", "south"))
    # Inset flag locker with port and starboard colour samples. Two narrow
    # cabin lights illuminate the loose chart and the open logbook below it.
    boards = S("jugcraft:salt_worn_hull_boards")
    v.box(42, 28, 4, 50, 28, 4, boards)
    v.box(43, 29, 4, 49, 29, 4, S("dark_oak_planks"))
    v.box(43, 32, 4, 49, 32, 4, S("stripped_spruce_log", axis="x"))
    for x in (42, 50):
        v.box(x, 28, 4, x, 32, 4, TIMBER)
        v.set(x, 30, 5, prop("crooked_amber_sash", "south"))
    for x, colour in ((44, "red"), (48, "green")):
        v.set(x, 30, 5, S(colour + "_wall_banner", facing="south"))
    for x in range(43, 50):
        v.set(x, 31, 5, S("spruce_trapdoor", half="top", facing="south"))
    v.set(46, 30, 5, prop("claim_tag_rail", "south"))
    v.set(51, 28, 8, prop("parrot_perch", "west"))
    v.set(53, 28, 13, prop("swivel_spyglass", "south"))
    for x in range(50, 54):
        v.set(x, 31, 12, S("stripped_spruce_log", axis="x"))
        v.set(x, 30, 12, prop("rag_signal_pennants", "south"))
    v.set(50, 32, 12, S("iron_chain", axis="y"))
    v.set(53, 32, 12, S("iron_chain", axis="y"))
    # A second chart sits beside the chartroom shelves. Its terrace-facing
    # window gives an actual sightline from the chart down to the basin.
    v.set(75, 28, 5, prop("weighted_chart_table", "north"))
    v.set(76, 28, 5, S("barrel", facing="up"))
    v.set(76, 29, 5, prop("sounding_ledger", "south"))


def dress_freight_route(v):
    counter_jambs(v)
    chandlery_frontage(v)
    fish_auction(v)
    drydock_and_repair_bay(v)
    galley_and_bunks(v)
    pilots_and_navigation(v)
