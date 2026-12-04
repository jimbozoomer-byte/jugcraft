"""Offline checks complement NightLetterGameTests and the playable shop walkthrough."""
import gzip,json,unittest
from night_house import OUT,build,SIZE
from night_letters import TRADES,ROOT
from home_oriel import CATALOG,models,phase
from retro_game_shop import nbt_bytes

class ShopTests(unittest.TestCase):
    def test_shop_and_stairs(self):
        d=build()
        self.assertEqual(gzip.decompress(OUT.read_bytes()),gzip.decompress(nbt_bytes(d)))
        cells={tuple(v["pos"]):d["palette"][v["state"]]["id"] for v in d["blocks"]}
        self.assertTrue(set("jugcraft:"+k for k in CATALOG)<=set(cells.values()))
        def at(x,y,z):return cells.get((x,y,z),"minecraft:air")
        self.assertEqual(at(10,1,8),"jugcraft:oriel_desk")
        for x in (3,4):
            for i in range(5):
                self.assertEqual(at(x,1+i,12-i),"minecraft:spruce_stairs")
                for v in (2,3):self.assertEqual(at(x,v+i,12-i),"minecraft:air")
            for v in (6,7):self.assertEqual(at(x,v,7),"minecraft:air")
        self.assertEqual(at(12,6,11),"minecraft:dark_oak_door")
        self.assertEqual(at(10,1,17),"minecraft:dark_oak_door")

    def test_catalog_and_trade_tables(self):
        self.assertEqual(set(CATALOG),set(models()))
        self.assertEqual(len(CATALOG),60)
        for name in CATALOG:
            self.assertTrue((ROOT/"data/jugcraft/recipe"/(name+".json")).exists(),name)
        for i,trades in enumerate(TRADES,1):
            folder=ROOT/"data/jugcraft"
            k=f"astrologer/level_{i}.json"
            pool=json.loads((folder/"trade_set"/k).read_bytes())
            refs=json.loads((folder/"tags/villager_trade"/k).read_bytes())["values"]
            self.assertEqual(pool["amount"],len(refs))
            self.assertEqual(len(refs),len(trades))
            for ref in refs:
                self.assertTrue((folder/"villager_trade"/(ref.split(":")[1]+".json")).exists())

    def test_moon_order(self):
        self.assertEqual([phase(i,-.5,0) for i in (0,2,4,6)],[1,1,0,0])
        self.assertEqual([phase(i,.5,0) for i in (0,2,4,6)],[1,0,0,1])

if __name__=="__main__":unittest.main()
