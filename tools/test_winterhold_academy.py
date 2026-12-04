"""Offline structure contracts; Minecraft rendering/behavior is tested separately."""
import gzip
import struct
import unittest
from collections import deque

from winterhold_academy import ENTRY, OUT, ROOMS, SIZE, STATIONS, build, nbt_bytes


def read_nbt(blob):
    """Independent reader of the primitive NBT types used by the shared writer."""
    from io import BytesIO
    stream = BytesIO(gzip.decompress(blob))

    def read(fmt):
        return struct.unpack(fmt, stream.read(struct.calcsize(fmt)))[0]

    def string():
        return stream.read(read(">H")).decode("utf-8")

    def value(tag):
        if tag == 1:
            return read(">b")
        if tag == 3:
            return read(">i")
        if tag == 6:
            return read(">d")
        if tag == 8:
            return string()
        if tag == 9:
            child, count = read(">b"), read(">i")
            return [value(child) for _ in range(count)]
        if tag == 10:
            result = {}
            while (child := read(">b")):
                name = string()
                result[name] = value(child)
            return result
        raise AssertionError(f"Unexpected tag {tag}")

    assert read(">b") == 10 and string() == ""
    result = value(10)
    assert not stream.read(), "Trailing NBT data"
    return result


class AcademyTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.template = build()
        cls.palette = cls.template["palette"]
        cls.cells = {tuple(b["pos"]): cls.palette[b["state"]] for b in cls.template["blocks"]}

    def block(self, pos):
        return self.cells.get(pos, {"id": "minecraft:air"})["id"]

    def test_nbt_round_trip_and_committed_output(self):
        packed = nbt_bytes(self.template)
        self.assertEqual(read_nbt(packed), self.template)
        self.assertEqual(gzip.decompress(OUT.read_bytes()), gzip.decompress(packed))
        self.assertEqual(build(), self.template)

    def test_bounds_unique_positions_and_native_schema(self):
        self.assertEqual(len(self.cells), len(self.template["blocks"]))
        self.assertLess(len(self.cells), 350_000)
        self.assertEqual(self.template["size"], list(SIZE))
        for pos in self.cells:
            self.assertTrue(all(0 <= c < n for c, n in zip(pos, SIZE)), pos)
        for s in self.palette:
            self.assertIn("id", s)
            self.assertNotIn("Name", s)
            self.assertNotIn("Properties", s)
            self.assertTrue(s["id"].startswith(("minecraft:", "jugcraft:")))

    def test_existing_stations_no_rewards_or_owners(self):
        expected = {block for _, block in STATIONS.values() if block.startswith("jugcraft:")}
        expected.add("jugcraft:academy_ward")
        expected.update("jugcraft:" + colour + "_leaf_pile" for colour in ("red", "orange", "yellow"))
        expected.add("jugcraft:ecology_maple_log")
        expected.update("jugcraft:ecology_" + colour + "_maple_leaves" for colour in ("red", "orange", "yellow"))
        # The crafted court adds only registered seasonal decoration, never a
        # new academy station, reward block or owned progression object.
        expected.update("jugcraft:" + colour + "_mum" for colour in ("red", "orange", "yellow", "purple"))
        expected.add("jugcraft:autumn_wreath")
        from home_college import CATALOG
        expected.update("jugcraft:"+name for name in CATALOG)
        self.assertEqual({s["id"] for s in self.palette if s["id"].startswith("jugcraft:")}, expected)
        for name, (pos, block) in STATIONS.items():
            self.assertEqual(self.block(pos), block, name)
        self.assertEqual(self.template["entities"], [])
        for b in self.template["blocks"]:
            data = b.get("nbt", {})
            self.assertFalse({"Items", "LootTable", "owner", "Book", "book"} & data.keys())
            if data:
                self.assertEqual(data["id"], "minecraft:sign")
                self.assertEqual(len(data["front_text"]["messages"]), 4)

    def test_selective_donor_roof_and_autumn_court(self):
        # The adapted donor motif contributes only a bounded roof detail, while
        # the existing Hall, stations, court and all room routes remain intact.
        from pathlib import Path
        import json
        motif = json.loads(Path(__file__).with_name("fonta59_hall_roof_motif.json").read_text())
        self.assertLess(sum(row.count("#") for row in motif["rows"]), 150)
        self.assertEqual(self.block((68, 87, 33)), "minecraft:lantern")
        self.assertEqual(self.block((151, 25, 19)), "minecraft:bookshelf")
        self.assertEqual(self.block((64, 38, 29)), "minecraft:air")
        self.assertNotEqual(self.block((68, 38, 33)), "minecraft:air")
        self.assertEqual(self.block((52, 29, 75)), "jugcraft:ecology_maple_log")
        self.assertEqual(self.block((46, 28, 65)), "minecraft:orange_stained_glass_pane")
        self.assertIn("jugcraft:ecology_red_maple_leaves", {s["id"] for s in self.palette})
        self.assertNotIn("minecraft:snow", {s["id"] for s in self.palette})

    def test_every_room_and_station_can_be_reached(self):
        # Two-block headroom navigation with one-block steps and hand-openable doors. This catches sealed rooms,
        # overwritten stair openings and missing landings, but does not replace game collision tests.
        def free(x, y, z):
            return self.block((x, y, z)) in {"minecraft:air", "minecraft:snow", "minecraft:spruce_door"}

        def stand(pos):
            x, y, z = pos
            return 0 <= x < SIZE[0] and 1 <= y < SIZE[1]-1 and 0 <= z < SIZE[2] \
                and free(x, y, z) and free(x, y+1, z) and not free(x, y-1, z)

        self.assertTrue(stand(ENTRY))
        visited, queue = {ENTRY}, deque([ENTRY])
        while queue:
            x, y, z = queue.popleft()
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                for dy in (0, 1, -1):
                    p = x+dx, y+dy, z+dz
                    if p not in visited and stand(p) and (dy <= 0 or free(x, y+2, z)):
                        visited.add(p)
                        queue.append(p)
        for dx,dz in ((0,0),(82,16)):
            for x,y,z in ((27,25,76),(27,34,76),(26,43,76),(25,34,74),(29,34,74),(33,34,74)):
                self.assertIn((x+dx,y,z+dz),visited,"Residence landing or bedroom is cut off")
        for point in ((102,25,30),(122,25,38),(153,25,28),(112,25,44),(43,17,38)):
            self.assertTrue(point in visited,f"Clue or seal cannot be reached at {point}")
        from academy_practicals import SITES
        for school, (x,y,z,facing) in SITES.items():
            dx,dz = {"east":(1,0),"west":(-1,0),"north":(0,-1),"south":(0,1)}[facing]
            for offset in range(-2,3):
                u,w = x+dz*offset,z-dx*offset
                self.assertIn((u+dx,y,w+dz), visited, school)
                self.assertEqual(self.block((u,y,w)), "jugcraft:college_bench_"+school)
            self.assertEqual(self.block((x,y+1,z)), "jugcraft:college_lab_"+school)
        for name, pos in ROOMS.items():
            self.assertTrue(pos in visited, f"Unreachable room: {name} at {pos}")
        for pos in ((105, 35, 34), (112, 35, 27), (119, 35, 34)):
            self.assertTrue(pos in visited, f"Unreachable Arcanaeum gallery: {pos}")
        for name, (pos, _) in STATIONS.items():
            x, y, z = pos
            self.assertTrue(any((x+dx, y, z+dz) in visited
                                for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))), name)

    def test_practical_instruments_and_watered_bed(self):
        from home_practical import DESIGNS
        from academy_practicals import SITES
        pieces = {"jugcraft:college_"+key for key,*_ in DESIGNS}
        self.assertEqual(len(pieces),80)
        self.assertFalse(pieces-{v["id"] for v in self.cells.values()})
        x,y,z,_ = SITES["strata"]
        self.assertEqual(self.block((x+1,y+1,z)), "jugcraft:college_arch_left")
        self.assertEqual(self.block((x-1,y+1,z)), "jugcraft:college_arch_right")
        x,y,z,_ = SITES["echo"]
        for offset,part in zip((-2,-1,0,1,2),("note_low","note_mid","lab_echo","note_high","manual_echo")):
            self.assertEqual(self.block((x,y+1,z+offset)), "jugcraft:college_"+part)
        x,y,z,_ = SITES["verdance"]
        self.assertEqual(self.block((x,y+1,z+3)), "minecraft:wheat")
        self.assertEqual(self.block((x,y,z+3)), "minecraft:farmland")
        for dx,dz in ((1,0),(-1,0),(0,1),(0,-1),(0,0)):
            self.assertNotEqual(self.block((x+dx,y,z+4+dz)), "minecraft:air")

    def test_herbarium_has_a_roof_and_both_studies_have_exits(self):
        for x in range(21,34):
            for z in range(70,83):
                self.assertIn(self.block((x+82,52-abs(x-27),z+16)),
                              ("minecraft:light_blue_stained_glass","minecraft:waxed_weathered_cut_copper"))
        for dx,dz in ((0,0),(82,16)):
            for x,z in ((22,70),(32,82)):
                for y in (43,44,45):
                    self.assertEqual(self.block((x+dx,y,z+dz)),"minecraft:air")

    def test_glass_hearth_and_survey_shortcut(self):
        for x,name in enumerate(("foot_bellows","glass_hearth","star_mould"),41):
            self.assertEqual(self.block((x,18,31)),"jugcraft:college_"+name)
            self.assertEqual(self.cells[x,18,31]["properties"]["facing"],"south")
        self.assertEqual(self.block((56,18,31)),"jugcraft:college_survey_map")
        for x,z,side in ((86,38,"east"),(79,43,"west")):
            for y in (17,18):
                self.assertEqual(self.block((x,y,z)),"jugcraft:college_quiet_wall")
                self.assertEqual(self.cells[x,y,z]["properties"]["facing"],side)
        path=[(x,38) for x in range(83,90) if x!=86]+[(83,z) for z in range(39,44)]+[(x,43) for x in (78,80,81,82)]
        for x,z in path:
            self.assertNotEqual(self.block((x,16,z)),"minecraft:air")
            self.assertIn(self.block((x,17,z)),("minecraft:air","minecraft:green_carpet","minecraft:cyan_carpet"))
            self.assertEqual(self.block((x,18,z)),"minecraft:air")

    def test_readable_sky_row_and_bridge_trail(self):
        for x,sign in enumerate(("sail","hare","fir"),67):
            self.assertEqual(self.block((x,50,44)),"jugcraft:college_inlay_"+sign)
            self.assertEqual(self.block((x,52,46)),"jugcraft:college_sky_plate")
            self.assertEqual(self.block((x,54,47)),"jugcraft:college_glass_"+sign)
            for y in (51,52):
                for z in (43,44,45):
                    self.assertEqual(self.block((x,y,z)),"minecraft:air")
        self.assertEqual(self.block((74,50,36)),"jugcraft:college_inlay_crown")
        self.assertEqual(self.block((74,51,36)),"jugcraft:college_garden_sight")
        for z,mark in zip((152,140,130),("breath","feather","bell")):
            self.assertEqual(self.block((64,25,z)),"jugcraft:college_wind_"+mark)
            for x in range(65,72):
                for y in (25,26):
                    self.assertEqual(self.block((x,y,z)),"minecraft:air")
        self.assertEqual(self.block((61,26,31)),"jugcraft:college_wind_folio")
        self.assertEqual(self.block((68,18,62)),"jugcraft:college_augur_font")
        self.assertEqual(self.block((68,18,63)),"minecraft:sea_lantern")
        for x in (64,72):
            self.assertEqual(self.block((x,20,58)),"jugcraft:college_ice_pipes")
            for y in (17,18):
                self.assertEqual(self.block((x+1,y,59)),"minecraft:air")

    def test_college_furniture_and_stair_openings(self):
        for pos in self.cells:
            if not self.block(pos).startswith("jugcraft:college_"): continue
            x,y,z=pos
            support=y+1 if self.block(pos) in ("jugcraft:college_night_mobile","jugcraft:college_ice_pipes") else y-1
            self.assertNotEqual(self.block((x,support,z)),"minecraft:air",pos)
        for dx,dz in ((0,0),(82,16)):
            for x,y,z,step in ((22,25,71,1),(32,34,80,-1)):
                for i in range(9):
                    for j in range(-1,2):
                        at=(x+dx+j,y+i,z+dz+i*step)
                        self.assertEqual(self.block(at),"minecraft:spruce_stairs",at)
                        for h in (1,2):
                            self.assertEqual(self.block((at[0],at[1]+h,at[2])),"minecraft:air",at)
                for i in (5,6,7):
                    for side in (-2,2):
                        at=(x+dx+side,y+9,z+dz+i*step)
                        self.assertNotEqual(self.block(at),"minecraft:air",at)
                for j in range(-1,2):
                    at=(x+dx+j,y+9,z+dz+4*step)
                    self.assertNotEqual(self.block(at),"minecraft:air",at)

    def test_public_floor_edges_and_connected_posts(self):
        from academy_balcony import DIRS, walking, clear
        def at(x,y,z):
            return self.block((x,y,z)).removeprefix("minecraft:")
        routes=walking(at)
        for name,point in ROOMS.items():
            # Exact room navigation, including the handful of decorative steps
            # that need a jump, is checked separately above.
            if name in ("Hall of Elements","Courtyard","Arcanaeum","Midden Forge"):
                self.assertIn(point,routes,name)
        for x,y,z in routes:
            if z==160:continue  # bridge joins the generated approach here
            if 84<=x<=97 and 39<=y<=42 and at(x,y-1,z)=="stone_brick_slab":continue  # sloped study roofs
            if (x,y,z) in ((97,40,20),(97,40,48)):continue  # study roof corner caps
            if y==37 and x<138 and at(x,36,z)=="stone_bricks":continue  # exterior roof coping
            for dx,dz in DIRS.values():
                self.assertFalse(all(clear(at(x+dx,y+i,z+dz)) for i in range(-4,2)),
                                 f"Open drop from {(x,y,z)} toward {(dx,dz)}")
        rails={"jugcraft:college_balustrade","jugcraft:college_ivory_rail"}
        for (x,y,z),s in self.cells.items():
            if s["id"] not in rails:continue
            self.assertNotEqual(at(x,y-1,z),"air")
            for side,(dx,dz) in DIRS.items():
                if at(x+dx,y,z+dz) in rails:self.assertEqual(s["properties"][side],"true")
        for x in range(65,72):self.assertEqual(at(x,25,160),"air")

    def test_restricted_stair_and_garden(self):
        # Opening the two shelves exposes a landing with a right turn.
        for y in (25,26):
            self.assertEqual(self.block((112,y,45)),"jugcraft:college_sliding_stack")
            self.assertEqual(self.block((112,y,46)),"minecraft:air")
        for i in range(7):
            x,y=113+i,24-i
            self.assertEqual(self.block((x,y,46)),"minecraft:stone_brick_stairs")
            self.assertEqual(self.cells[x,y,46]["properties"]["facing"],"west")
            for h in (1,2):self.assertEqual(self.block((x,y+h,46)),"minecraft:air")
        path=[(120,46),(120,45),(120,44),(119,44),(118,44)]
        path.extend((x,43) for x in range(118,111,-1))
        path.extend((112,z) for z in range(42,35,-1))
        for x,z in path:
            self.assertNotEqual(self.block((x,17,z)),"minecraft:air")
            self.assertIn(self.block((x,18,z)),("minecraft:air","minecraft:purple_carpet","minecraft:white_carpet","minecraft:yellow_carpet"))
            self.assertEqual(self.block((x,19,z)),"minecraft:air")
        self.assertEqual(self.block((112,19,35)),"jugcraft:college_folio_winter")
        for y,z,x,names in [(27,45,111,("bell","key","wing")),(19,39,41,("seed","wave","sun","leaf","moon"))]:
            for i,s in enumerate(names):
                self.assertEqual(self.block((x+i,y,z)),"jugcraft:college_seal_"+s)
                self.assertEqual(self.cells[x+i,y,z]["properties"]["facing"],"north")

    def test_service_stairs_landings_and_pool(self):
        for dx,dz in ((0,0),(82,16)):
            for i in range(7):
                x,y,z=(30,24-i,78+i) if i<3 else (33,24-i,83-i)
                for j in range(2):
                    point=(x+dx+j,y,z+dz)
                    self.assertEqual(self.block(point),"minecraft:stone_brick_stairs",point)
                    self.assertEqual(self.cells[point]["properties"]["facing"],"north" if i<3 else "south")
                    for h in (1,2):
                        self.assertEqual(self.block((x+dx+j,y+h,z+dz)),"minecraft:air",point)
            for x in range(30,35):
                self.assertEqual(self.block((x+dx,21,81+dz)),"minecraft:stone_bricks")
                for y in (22,23):self.assertEqual(self.block((x+dx,y,81+dz)),"minecraft:air")
            for x in (33,34):
                for y in (18,19):self.assertEqual(self.block((x+dx,y,76+dz)),"minecraft:air")
            self.assertEqual(self.block((32+dx,25,77+dz)),"minecraft:spruce_wall_sign")
        for x in range(22,29):
            for z in range(73,78):
                self.assertEqual(self.block((x+82,17,z+16)),"minecraft:water")
                self.assertIn(self.block((x+82,16,z+16)),("minecraft:prismarine_bricks","minecraft:sea_lantern"))
                for a,b in ((1,0),(-1,0),(0,1),(0,-1)):
                    self.assertIn(self.block((x+82+a,17,z+16+b)),("minecraft:water","minecraft:dark_prismarine"))
        for z in (75,77):self.assertEqual(self.block((20,18,z)),"minecraft:smoker")

    def test_beds_and_signs_have_support(self):
        for (x, y, z), s in self.cells.items():
            if s["id"] == "minecraft:blue_bed":
                part = s["properties"]["part"]
                other = self.cells[x, y, z+(-1 if part == "foot" else 1)]
                self.assertEqual(other["id"], s["id"])
                self.assertNotEqual(other["properties"]["part"], part)
                self.assertNotEqual(self.block((x, y-1, z)), "minecraft:air")
            if s["id"] == "minecraft:spruce_wall_sign":
                dx,dz={"south":(0,-1),"north":(0,1),"west":(1,0),"east":(-1,0)}[s["properties"]["facing"]]
                self.assertNotEqual(self.block((x+dx,y,z+dz)), "minecraft:air")

    def test_doors_and_autumn_groundcover_have_full_support(self):
        doors = []
        piles = 0
        for (x, y, z), s in self.cells.items():
            if s["id"] == "minecraft:spruce_door":
                props = s["properties"]
                lower = props["half"] == "lower"
                other = self.cells[x, y+(1 if lower else -1), z]
                self.assertEqual(other["id"], s["id"])
                self.assertNotEqual(other["properties"]["half"], props["half"])
                self.assertEqual(other["properties"]["facing"], props["facing"])
                if lower:
                    doors.append((x, y, z))
                    self.assertNotEqual(self.block((x, y-1, z)), "minecraft:air")
            self.assertNotEqual(s["id"], "minecraft:snow")
            if s["id"].endswith("_leaf_pile"):
                piles += 1
                self.assertNotEqual(self.block((x, y-1, z)), "minecraft:air")
                self.assertEqual(s["properties"]["layers"], "1")
        self.assertEqual(len(doors), 8)  # six bedrooms, archive, secret lab
        self.assertGreaterEqual(piles, 12)
        self.assertEqual(sum(s["id"] == "minecraft:carved_pumpkin" for s in self.cells.values()), 4)

    def test_compact_court_gate_and_connected_academic_wing(self):
        # The court has a defined edge, a framed open-sky bridge entrance,
        # and an enclosed scholarly cross-wing joining Hall and library.
        for x, z in ((38, 85), (98, 85), (68, 56)):
            self.assertNotEqual(self.block((x, 32, z)), "minecraft:air")
        for z in (114, 120, 126):
            self.assertEqual(self.block((68, 25, z)), "minecraft:air")
            self.assertEqual(self.block((68, 33, z)), "minecraft:air")
            self.assertNotEqual(self.block((62, 33, z)), "minecraft:air")
            self.assertNotEqual(self.block((74, 33, z)), "minecraft:air")
        for z in (114, 126):
            self.assertEqual(self.block((68, 32, z)), "minecraft:chiseled_stone_bricks")
        for z in (25, 34, 44):
            self.assertNotEqual(self.block((90, 36, z)), "minecraft:air")
        for x in (83, 97):
            self.assertEqual(self.block((x, 27, 34)), "minecraft:air")
        self.assertEqual(self.block((32, 24, 121)), "minecraft:air")
        self.assertEqual(self.block((104, 24, 121)), "minecraft:air")
        self.assertEqual(self.block((68, 31, 85)), "minecraft:air")  # open-sky court
        self.assertEqual(self.block((112, 36, 34)), "minecraft:air")  # opened Arcanaeum vault
        self.assertNotEqual(self.block((112, 46, 34)), "minecraft:air")  # raised roof
        lecterns = [b for b in self.template["blocks"]
                    if self.palette[b["state"]]["id"] == "jugcraft:conclave_lectern"]
        self.assertEqual(len(lecterns), 1)

    def test_foundation_and_existing_conclave_have_no_fabricated_state(self):
        from winterhold_academy import FLOOR, ROCK_DEPTH
        self.assertEqual(FLOOR, 24)
        self.assertGreaterEqual(ROCK_DEPTH, 16)
        self.assertIn(self.block((68, 0, 85)), {"minecraft:andesite", "minecraft:tuff"})
        self.assertEqual(self.block(STATIONS["conclave"][0]), "jugcraft:conclave_lectern")
        self.assertFalse(any(b.get("nbt", {}).get("owner") for b in self.template["blocks"]))

    def test_memory_ward_controls_and_instructor_home(self):
        self.assertEqual(self.cells[(68, 27, 85)], {"id": "jugcraft:academy_ward",
                         "properties": {"facing": "north", "reflected": "false"}})
        for i, pos in enumerate(((64, 25, 81), (72, 25, 81), (72, 25, 89), (64, 25, 89))):
            self.assertEqual(self.cells[pos], {"id": "jugcraft:academy_rune", "properties": {"rune": str(i)}})
        self.assertEqual(self.block((59, 25, 31)), "minecraft:air")
        self.assertEqual(self.block((59, 26, 31)), "minecraft:air")
        self.assertNotEqual(self.block((59, 24, 31)), "minecraft:air")

    def test_library_has_connected_archives_and_masonry_enclosure(self):
        # Navigation above independently reaches each archive/alcove. Also
        # protect the authored arches and windowless side suites from regressions.
        for x in (104, 120):
            for z in (29, 39):
                for y in range(25, 29):
                    self.assertEqual(self.block((x, y, z)), 'minecraft:air')
            self.assertEqual(self.block((x, 27, 34)), 'minecraft:quartz_pillar')
        shelves = sum(s['id'] == 'minecraft:bookshelf'
                      for (x, y, z), s in self.cells.items()
                      if 98 <= x <= 126 and 25 <= y <= 29 and 22 <= z <= 46)
        self.assertGreaterEqual(shelves, 96)
        self.assertFalse(any('glass' in s['id'] for (x, y, z), s in self.cells.items()
                             if 94 <= x <= 130 and 25 <= y <= 35 and 16 <= z <= 52))
        self.assertEqual(self.block((112, 24, 34)), 'minecraft:polished_diorite')

    def test_grand_reading_wing_has_a_real_upper_route(self):
        self.assertEqual(SIZE, (176, 88, 161))
        self.assertEqual(self.block((134, 27, 34)), 'minecraft:air')
        self.assertEqual(self.block((133, 44, 34)), 'minecraft:stone_bricks')
        self.assertEqual(self.block((150, 24, 34)), 'minecraft:dark_oak_planks')
        self.assertEqual(self.block((148, 36, 41)), 'minecraft:stone_brick_stairs')
        self.assertEqual(self.block((153, 36, 42)), 'minecraft:polished_diorite')
        self.assertEqual(self.block((147, 44, 34)), 'minecraft:stone_bricks')
        self.assertEqual(self.block((169, 30, 34)), 'minecraft:light_blue_stained_glass_pane')
        self.assertEqual(self.block((140, 26, 30)), 'minecraft:lantern')

    def test_teaching_hall_and_private_suite_have_distinct_furnishings(self):
        self.assertEqual(self.block((68, 24, 25)), 'minecraft:amethyst_block')
        self.assertEqual(self.block((68, 24, 33)), 'minecraft:amethyst_block')
        self.assertEqual(self.block((68, 26, 29)), 'minecraft:soul_lantern')
        self.assertEqual(self.block((56, 25, 35)), 'minecraft:spruce_stairs')
        self.assertEqual(self.block((43, 50, 33)), 'minecraft:red_terracotta')
        self.assertEqual(self.block((45, 51, 32)), 'minecraft:spruce_stairs')
        self.assertEqual(self.block((75, 65, 37)), 'minecraft:orange_stained_glass')
        self.assertEqual(self.block((107, 34, 34)), 'minecraft:polished_tuff_stairs')
        self.assertEqual(self.block((35, 52, 35)), 'minecraft:lantern')
        self.assertEqual(self.block((62, 36, 116)), 'minecraft:lantern')

    def test_hall_vault_and_teaching_zones_preserve_working_layout(self):
        self.assertEqual(self.block((68, 48, 24)), 'minecraft:chiseled_stone_bricks')
        self.assertEqual(self.block((68, 48, 42)), 'minecraft:chiseled_stone_bricks')
        self.assertEqual(self.block((66, 47, 26)), 'minecraft:lantern')
        self.assertEqual(self.block((60, 26, 31)), 'minecraft:cartography_table')
        self.assertEqual(self.block((76, 26, 31)), 'minecraft:smithing_table')
        self.assertEqual(self.block((65, 27, 21)), 'minecraft:lectern')
        self.assertEqual(self.block((71, 27, 21)), 'minecraft:lectern')
        self.assertEqual(self.block((68, 26, 20)), 'minecraft:enchanting_table')
        self.assertEqual(self.block((68, 39, 33)), 'minecraft:air')
        self.assertEqual(self.block((68, 38, 23)), 'minecraft:air')
        self.assertEqual(self.block((68, 38, 43)), 'minecraft:air')
        self.assertNotEqual(self.block((68, 38, 21)), 'minecraft:air')
        self.assertNotEqual(self.block((68, 38, 45)), 'minecraft:air')
        self.assertEqual(self.block((68, 34, 33)), 'minecraft:amethyst_block')
        self.assertEqual(self.block((68, 38, 27)), 'minecraft:chiseled_stone_bricks')
        self.assertEqual(self.block((65, 35, 33)), 'minecraft:iron_bars')
        self.assertEqual(self.block((68, 49, 52)), 'minecraft:amethyst_block')
        self.assertEqual(self.block((68, 26, 30)), 'minecraft:lectern')
        self.assertEqual(self.block((65, 26, 29)), 'minecraft:amethyst_block')
        self.assertEqual(self.block((71, 26, 29)), 'minecraft:waxed_cut_copper')
        self.assertEqual(self.block((68, 25, 33)), 'minecraft:air')
        for pos, block in STATIONS.values():
            self.assertEqual(self.block(pos), block)


if __name__ == "__main__":
    unittest.main()
