"""Offline structure checks. Minecraft covers rotation, actual generation, drops and the fight."""
import collections
import json
from pathlib import Path
import unittest

import blackpine_hall
import hollow_houses as homes
import hollow_registry as reg
import hollow_treasury as art
import krampus_data as data

ROOT=Path(__file__).resolve().parents[1]/"src/main/resources"
DATA=ROOT/"data/jugcraft"
ASSETS=ROOT/"assets/jugcraft"
DIRECTIONS=[(0,-1),(0,1),(-1,0),(1,0)]


class Houses(unittest.TestCase):
    def test_four_lost_carols(self):
        import hollow_waysides as ways
        import hollow_snowfall as art
        self.assertEqual(set(art.SITES),set(ways.FINDS))
        for site,build in ways.FINDS.items():
            with self.subTest(site=site):
                scene=build()
                cells=scene.cells
                floor=set(ways.octagon(6,3))
                self.assertEqual({(x,z) for x,y,z in cells if y==0},floor)
                self.assertTrue(all((x,z) in floor and y>=0 for x,y,z in cells))
                self.assertEqual([v[1] for v in cells.values() if v[1]],[site])
                self.assertEqual((DATA/f"structure/{site}.nbt").read_bytes(),scene.encode())
                globe,*models=art.SITES[site][1]
                for key in models:
                    positions=[pos for pos,(name,_) in cells.items() if name.startswith("!"+key+"[")]
                    self.assertEqual(len(positions),1,key)
                    x,y,z=positions[0]
                    self.assertIn((x,y-1,z),cells)
                chest=json.loads((DATA/f"loot_table/chests/{site}.json").read_bytes())
                self.assertEqual(chest["pools"][0]["entries"],[{"type":"minecraft:item","name":"jugcraft:krampus_"+globe}])
                for key in [globe,*models]:
                    self.assertEqual(data.RECIPES[key],(["MVM"],{"M":"!black_mark","V":"!"+key},2))
        self.assertEqual(set(data.RECIPES[art.FINALE][1].values()),{"!"+k for k in art.GLOBES-{art.FINALE}}|{"!midnight_star"})
        self.assertNotIn(art.FINALE,data.COPIES)

    def test_crystal_and_collectibles(self):
        import hollow_snowfall as art
        from PIL import Image
        for key,(_,fn) in art.PIECES.items():
            for part in fn():
                self.assertTrue(all(0<=lo<hi<=16 for lo,hi in zip(part["from"],part["to"])),key)
        for band in ("foot","middle","top","lid"):
            with Image.open(ASSETS/f"textures/block/hollow/crystal_{band}.png") as im:
                self.assertEqual(im.getchannel("A").getextrema(),(0,255))
                self.assertEqual(im.getpixel((16,16))[3],0)

    def test_walk_from_the_snow_to_both_rewards(self):
        for name,build in {**homes.HOUSES,"blackpine_hall":blackpine_hall.hall}.items():
            with self.subTest(name=name):
                cells=build().cells
                def at(x,y,z):return cells.get((x,y,z),("air",None))[0].split("[")[0]
                def air(x,y,z):
                    return at(x,y,z).endswith("_carpet") or at(x,y,z) in ("air","snow","ladder","light_gray_carpet","wall_torch")
                def stand(x,y,z):
                    return (air(x,y,z) and air(x,y+1,z) and
                            (at(x,y,z)=="ladder" or at(x,y-1,z)=="ladder" or
                             (not air(x,y-1,z) and at(x,y-1,z) not in ("dark_oak_fence","iron_bars"))))
                todo=collections.deque([(0,-1,-11)])
                seen=set()
                while todo:
                    x,y,z=todo.popleft()
                    if (x,y,z) in seen or not stand(x,y,z):continue
                    seen.add((x,y,z))
                    for dx,dz in DIRECTIONS:
                        for dy in (-1,0,1):todo.append((x+dx,y+dy,z+dz))
                    if at(x,y,z)=="ladder":todo.append((x,y+1,z))
                altar=reg.HOUSES[name].altar if name in reg.HOUSES else "gilt_bellstone"
                goals=[pos for pos,(k,loot) in cells.items() if loot or k=="!"+altar]
                self.assertEqual(4 if name=="blackpine_hall" else 3,len(goals))
                for keeper in reg.HOUSES.values():
                    self.assertFalse(any(k.startswith("!"+keeper.effigy+"[") for k,_ in cells.values()))
                for x,y,z in goals:
                    self.assertTrue(any((x+dx,y,z+dz) in seen for dx,dz in DIRECTIONS),f"Cannot reach {name} {(x,y,z)}")
                    if at(x,y,z)=="chest":self.assertTrue(air(x,y+1,z))
                for (x,y,z),(block,_) in cells.items():
                    if block.startswith("!") and "[facing=" in block:
                        self.assertNotEqual("air",at(x,y-1,z),f"Floating {block} in {name}")
                    if block.startswith("ladder"):
                        dx,dz={"north":(0,1),"south":(0,-1),"east":(-1,0),"west":(1,0)}[block[14:-1]]
                        self.assertEqual(homes.LOG,at(x+dx,y,z+dz))

    def test_authored_templates_are_the_distributed_templates(self):
        self.assertEqual(reg.HOUSES.keys(),homes.HOUSES.keys())
        for name,build in {**homes.HOUSES,"blackpine_hall":blackpine_hall.hall}.items():
            self.assertEqual(build().encode(),(DATA/"structure"/(name+".nbt")).read_bytes())
            layout=json.loads((DATA/"worldgen/structure"/(name+".json")).read_text())
            self.assertEqual("jugcraft:krampus_hollow",layout["biomes"])
            for (state,_) in build().cells.values():
                if state.startswith("!"):
                    k=state[1:].split("[")[0]
                    self.assertTrue((ASSETS/"blockstates"/("krampus_"+k+".json")).exists(),state)

    def test_rotations_cannot_overwrite_another_landmark(self):
        import krampus_sites
        def span(build):
            x,_,z=zip(*build().cells)
            return max(max(x)-min(x),max(z)-min(z))
        old=max(map(span,(krampus_sites.post,krampus_sites.mill,krampus_sites.belfry)))
        new=max(map(span,(*homes.HOUSES.values(),blackpine_hall.hall)))
        placement=json.loads((DATA/"worldgen/structure_set/winter_houses.json").read_text())["placement"]
        self.assertGreater(16*(placement["exclusion_zone"]["chunk_count"]+1),old+new)
        self.assertGreater(16*(placement["separation"]+1),2*new)

    def test_wayfinder_points_at_destination(self):
        from PIL import Image
        from math import cos, sin, tau
        model=json.loads((ASSETS/"items/krampus_wayfinder.json").read_text())["model"]["on_true"]
        self.assertEqual("lodestone",model["target"])
        # The client reports zero when facing the destination, then increases clockwise.
        # Check the painted red tip too. Correct stored coordinates alone cannot catch a reversed dial.
        for step in range(33):
            frame=next(e for e in reversed(model["entries"]) if e["threshold"]<=step/32)
            key=frame["model"]["model"].split(":")[1]
            with Image.open(ASSETS/("textures/"+key+".png")) as im:
                points=[(x-7.5,y-8.5) for x in range(16) for y in range(16)
                        if im.getpixel((x,y))[:3]==(255,48,65)]
            self.assertTrue(points)
            a=tau*step/32
            self.assertGreater(max(x*sin(a)-y*cos(a) for x,y in points),4)

    def test_prizes_and_souvenirs(self):
        for site,h in reg.HOUSES.items():
            loot=json.loads((DATA/"loot_table/entities"/(h.lord+".json")).read_text())
            sure={p["entries"][0]["name"] for p in loot["pools"] if len(p["entries"])==1 and "condition" not in p}
            for k in (h.token,h.effigy,"black_mark"):self.assertIn("jugcraft:krampus_"+k,sure)
            self.assertIn("!"+h.token,data.RECIPES[h.favor][1].values())
            self.assertIn("!"+h.token,data.RECIPES["royal_seal"][1].values())
            for k in art.SETS[site]:
                self.assertEqual((["MVM"],dict(M="!black_mark",V="!"+k),2),data.RECIPES[k])
        self.assertEqual(40,len(art.ALL))
        for k,(_,fn) in art.ALL.items():
            for part in fn():
                for lo,hi in zip(part["from"],part["to"]):
                    self.assertTrue(0<=lo<hi<=16,(k,lo,hi))
            if k in art.LIGHTS:
                for suffix,lit in (("",True),("_off",False)):
                    m=json.loads((ASSETS/"models/block"/("krampus_"+k+suffix+".json")).read_text())
                    self.assertEqual(lit,any(e.get("light_emission") for e in m["elements"]),k)


if __name__=="__main__":unittest.main()
