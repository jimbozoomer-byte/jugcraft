"""Keep the stock lists, art, Java bindings and furnished template in agreement."""
import gzip,json,unittest
import market_stock as stock
from home_market import CATALOG,STEMS,models,flower
from rose_and_rye import OUT,build,SIZE
from retro_game_shop import nbt_bytes

class MarketTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.data=build()
        cls.cells={tuple(b["pos"]):cls.data["palette"][b["state"]]["id"].split(":")[1] for b in cls.data["blocks"]}
        cls.assets=stock.ROOT/"src/main/resources/assets/jugcraft"

    def test_stock(self):
        self.assertEqual(stock.JAVA.read_text(encoding="utf8"),stock.java())
        def check(path):
            data=json.loads((self.assets/("items/market_stock/"+path+".json")).read_bytes())
            target=data["model"]["model"].split(":")[1]
            art=json.loads((self.assets/("models/"+target+".json")).read_bytes())
            self.assertEqual(min(e["from"][1] for e in art["elements"]),0,path)
            return target
        for name in stock.pastries():
            path=name.replace(":","/")
            self.assertEqual(check(path),"block/food_serving/"+path)
        for name in STEMS:
            self.assertEqual(check("minecraft/"+name),"block/market_stock/"+name)
            for e in flower(name):
                self.assertGreaterEqual(e["from"][0],6,name)
                self.assertLessEqual(e["to"][0],10,name)
                self.assertLessEqual(e["to"][1],11,name)

    def test_template(self):
        self.assertEqual(gzip.decompress(OUT.read_bytes()),gzip.decompress(nbt_bytes(self.data)))
        self.assertEqual(set(models()),set(CATALOG))
        self.assertTrue(set(CATALOG)<=set(self.cells.values()))
        for p in self.cells:self.assertTrue(all(0<=a<n for a,n in zip(p,SIZE)))
        for b in self.data["blocks"]:
            if "nbt" not in b:continue
            permitted=["minecraft:"+k for k in STEMS] if self.cells[tuple(b["pos"])] in ("market_windowbox","market_trough") else stock.pastries()
            self.assertEqual(len(b["nbt"]["items"]),4)
            for item in b["nbt"]["items"]:self.assertIn(item["id"],permitted)

    def test_walkways(self):
        at=lambda x,y,z:self.cells.get((x,y,z),"air")
        for x in (4,5,25,26):
            for i in range(6):
                self.assertTrue(at(x,1+i,10-i).endswith("_stairs"))
                for h in (2,3):self.assertEqual(at(x,h+i,10-i),"air")
            for h in (7,8):self.assertEqual(at(x,h,4),"air")
        for x in (12,18):
            self.assertTrue(at(x,1,15).endswith("_door"))
            for z in range(11,22):
                if z!=15:
                    self.assertIn(at(x,1,z),("air","market_runner","market_green_runner"))
                    self.assertEqual(at(x,2,z),"air")
        for z in range(2,20):
            for y in (1,2):self.assertEqual(at(15,y,z),"air")

if __name__=="__main__":unittest.main()
