"""Check the shipped structure, both stairways, optical alignment and signal models."""
import gzip,json,unittest,model_writer
from public_dome import OUT,build,SIZE
from home_dome import CATALOG,CLOCKS,models
from retro_game_shop import nbt_bytes

class ObservatoryTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.data=build()
        cls.cells={tuple(b["pos"]):cls.data["palette"][b["state"]] for b in cls.data["blocks"]}

    def at(self,x,h,z):
        return self.cells.get((x+16,h,z+16),{"id":"minecraft:air"})["id"].split(":")[1]

    def test_structure(self):
        self.assertEqual(gzip.decompress(OUT.read_bytes()),gzip.decompress(nbt_bytes(self.data)))
        self.assertEqual(len(self.cells),len(self.data["blocks"]))
        self.assertTrue({"jugcraft:"+k for k in CATALOG}<={v["id"] for v in self.cells.values()})
        for p in self.cells:self.assertTrue(all(0<=v<n for v,n in zip(p,SIZE)))

    def test_headroom(self):
        for s in (-1,1):
            for x in (7,8,9):
                for i in range(8):
                    self.assertEqual(self.at(s*x,i+1,4-i),"polished_andesite_stairs")
                    for h in (2,3):self.assertEqual(self.at(s*x,i+h,4-i),"air")
                for h in (9,10):self.assertEqual(self.at(s*x,h,-4),"air")
        for z in range(5,21):
            for y in (1,2):self.assertEqual(self.at(0,y,z),"air")
        for z in (-6,-5):
            for i in range(4):
                self.assertEqual(self.at(i-6,9+i,z),"polished_andesite_stairs")
                for h in (10,11):self.assertEqual(self.at(i-6,h+i,z),"air")

    def test_sightline(self):
        self.assertEqual(self.at(0,14,-4),"dome_eyepiece")
        self.assertEqual(self.at(0,14,5),"dome_objective")
        for z in range(6,16):self.assertEqual(self.at(0,14,z),"air")
        for y in range(15,28):self.assertEqual(self.at(0,y,0),"air")

    def test_states(self):
        art=models()
        self.assertEqual(set(art),set(CATALOG)|{"dome_"+k+"_lit" for k in CLOCKS})
        for k,v in art.items():
            path=OUT.parents[4]/"assets/jugcraft/models/block/home"/(k+".json")
            model_writer.finish_elements(v["elements"])
            self.assertEqual(json.loads(path.read_bytes()),v,k)
        for k in CLOCKS:
            self.assertNotEqual(art["dome_"+k],art["dome_"+k+"_lit"])

if __name__=="__main__":unittest.main()
