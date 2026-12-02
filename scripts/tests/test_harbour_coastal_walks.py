"""Check the harbour retrofit against the serialized plan used by existing towns."""
import gzip
import json
import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools"))
from western_city_outdoors import AIR, DATA, DECK, NORTH, SOUTH, line, quay_lights


def packed(name):
    with gzip.open(DATA / f"western_{name}.json.gz", "rt", encoding="utf-8") as source:
        return json.load(source)


class CoastalWalkTests(unittest.TestCase):
    def test_all_lighting_cells_have_original_boardwalk_before_images(self):
        original = packed("boardwalks")
        lamps = packed("quaylights")
        self.assertEqual(lamps, quay_lights(original))
        cells = {(x,y,z): state for x,y,z,_,state in original["changes"]}
        cells.update({(x,y,z): state for x,y,z,state in original["guards"]})
        for x,y,z,before,after in lamps["changes"]:
            self.assertEqual(cells[x,y,z], before)
            self.assertEqual(before, AIR)
            cells[x,y,z] = after
        for x,y,z,state in lamps["guards"]:
            self.assertEqual(cells[x,y,z], state)
        sources = [(x,y,z) for (x,y,z),state in cells.items() if state == "minecraft:lantern"]
        for points in (NORTH, SOUTH):
            for x,z in line(points):
                with self.subTest(pos=(x,z)):
                    # Free headroom, with lamp light able to reach the walking surface.
                    for y in (DECK+1, DECK+2):
                        self.assertEqual(cells.get((x,y,z), AIR), AIR)
                    distance = min(abs(x-lx)+abs(DECK+1-ly)+abs(z-lz) for lx,ly,lz in sources)
                    self.assertLess(distance, 15)

    def test_tiled_faces_keep_the_complete_engraving_behind_the_raised_case(self):
        assets = ROOT / "src/main/resources/assets/jugcraft"
        states = json.loads((assets / "blockstates/customs_clock_tile.json").read_text())["variants"]
        raised = 0
        for tile in range(25):
            name = f"customs_clock_tile_{tile}"
            model = json.loads((assets / f"models/block/{name}.json").read_text())
            for angle, facing in enumerate(("north", "east", "south", "west")):
                variant = states[f"facing={facing},tile={tile}"]
                self.assertEqual(variant["model"], "jugcraft:block/" + name)
                self.assertEqual(variant["y"], angle*90)
            plate, *case = model["elements"]
            u, v = (tile % 5)*2, (tile // 5)*2
            self.assertEqual(plate["faces"]["north"]["uv"], [u,v,u+2,v+2])
            for part in case:
                x,y,z = part["from"]
                xx,yy,zz = part["to"]
                self.assertTrue(0 <= x < xx <= 16 and 0 <= y < yy <= 16 and -4 <= z < zz <= 0)
                self.assertEqual(set(part["faces"]), {"up","down","north","east","south","west"})
            raised += bool(case)
        self.assertGreaterEqual(raised, 16)
