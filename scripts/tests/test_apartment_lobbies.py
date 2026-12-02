"""Walk the fitted lobbies and galleries in the actual shipped voxel plans."""
from collections import deque
from pathlib import Path
import sys
import unittest

sys.path.insert(0,str(Path(__file__).resolve().parents[2]/"tools"))
import apartment_lobbies as plans
import deepstead_square_lift as shaft


def reachable(grid, start, y):
    def open_cell(p):
        state=grid.get(p,"")
        return state=="minecraft:air" or "_door[" in state or "carpet" in state
    queue=deque([start]); seen=set(queue)
    while queue:
        x,z=queue.popleft()
        for nx,nz in ((x+1,z),(x-1,z),(x,z+1),(x,z-1)):
            if (nx,nz) in seen or not open_cell((nx,y,nz)) or not open_cell((nx,y+1,nz)):
                continue
            if grid.get((nx,y-1,nz),"minecraft:air")=="minecraft:air":
                continue
            seen.add((nx,nz));queue.append((nx,nz))
    return seen


class ApartmentLobbyTests(unittest.TestCase):
    def test_western_lobbies(self):
        data=plans.read("western_waterfront")
        origins=((-182,-48,28),(-129,-30,25),(-74,-12,45))
        need={(x+dx,y+dy,z+dz) for x,y,z in origins for dx in range(31)
              for dy in range(4) for dz in range(-2,41)}
        patch=plans.read("western_apartment_lobbies")
        need.update(tuple(row[:3]) for row in patch["changes"])
        grid={(x,y,z):data["palette"][i] for x,y,z,i in data["cells"] if (x,y,z) in need}
        self.assertEqual(patch,plans.western())
        for x,y,z,old,new in patch["changes"]:
            self.assertEqual(grid[x,y,z],old);grid[x,y,z]=new
        for x,y,z in origins:
            def at(a,b):return x+30-a,z+36-b
            seen=reachable(grid,at(16,0),y+1)
            for site in [(15,0),(12,6),(16,27),(23,6),(25,6)]:
                self.assertIn(at(*site),seen)
            self.assertFalse(any(r["bounds"][1]==y+1 for r in data["rooms"]))
            for floor in range((8,7,6)[origins.index((x,y,z))]+1):
                self.assertEqual(grid[x+12,y+floor*5,z+14],"jugcraft:counterweight_lift")

    def test_inner_galleries(self):
        upper=plans.read("old_town_upper_floors")
        grid={}
        for stage in ("houses","jetties"):
            for house in upper[stage]:
                if house["id"].startswith("south_square_inn"):
                    grid.update({(x,y,z):upper["palette"][i] for x,y,z,i in house["cells"]})
        patch=plans.read("inner_apartments")
        self.assertEqual(patch,plans.inner())
        for x,y,z,old,new in patch["changes"]:
            if y>4:self.assertEqual(grid[x,y,z],old)
            grid[x,y,z]=new
        for room in patch["rooms"]:
            x,y,z=room["door"]
            self.assertEqual(grid[86,y-1,124],"jugcraft:counterweight_lift")
            seen=reachable(grid,(86,124),y)
            self.assertIn((x,z),seen)
            self.assertIn((x+1,z),seen)
            self.assertGreater(room["bounds"][0],86)

    def test_square_gallery_shaft(self):
        patch=plans.read("deepstead_square_lift")
        self.assertEqual(patch,shaft.build())
        cells={(x,y,z):(old,new) for x,y,z,old,new in patch["cells"]}
        self.assertEqual(len(cells),25*(5-shaft.BOTTOM))
        for y in (shaft.BOTTOM,0):
            for dx in range(-1,2):
                for dz in range(-1,2):
                    self.assertEqual(cells[shaft.X+dx,y,shaft.Z+dz][1],"jugcraft:counterweight_lift")
                    for dy in (1,2):
                        self.assertEqual(cells[shaft.X+dx,y+dy,shaft.Z+dz][1],"minecraft:air")
        for y in range(shaft.BOTTOM+1,0):
            for dx in range(-1,2):
                for dz in range(-1,2):
                    self.assertEqual(cells[shaft.X+dx,y,shaft.Z+dz][1],"minecraft:air")
        # The existing gallery floor is made of spruce. Above that deck the shaft
        # must miss the nearby tower's spruce posts and coloured glazing.
        self.assertTrue(all(old=="minecraft:spruce_planks" for (x,y,z),(old,new) in cells.items() if y==shaft.BOTTOM))
        self.assertFalse(any(old and ("spruce" in old or "stained_glass" in old or old=="keep")
                             for (x,y,z),(old,new) in cells.items() if y>shaft.BOTTOM))

    def test_square_winding_house(self):
        plan=plans.read("deepstead_square_headhouse")
        self.assertEqual(plan,shaft.headhouse())
        cells={tuple(row[:3]):row[4] for row in plan["cells"]}
        self.assertTrue(cells.keys().isdisjoint(tuple(c[:3]) for c in plans.read("deepstead_square_lift")["cells"]))
        self.assertEqual(cells[shaft.X,8,shaft.Z],"jugcraft:deepstead_winding_gear")
        for (x,y,z),state in cells.items():
            if state=="minecraft:water[level=0]":
                for dx,dz in ((1,0),(-1,0),(0,1),(0,-1)):
                    self.assertNotEqual(cells[x+dx,y,z+dz],"minecraft:air")
        for z in range(100,104):
            for x in range(85,90):
                for y in (1,2):
                    self.assertEqual(cells[x,y,z],"minecraft:air")
