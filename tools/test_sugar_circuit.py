"""The opt-in review pack must contain every new placeable piece and a clear circuit."""
import json
from pathlib import Path
import tempfile
import unittest
from zipfile import ZipFile

import export_sugar_circuit as circuit
from retro_game_shop import nbt_bytes


class CircuitTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.plot=circuit.Plot()
        cls.template=cls.plot.build()
        cls.states=cls.plot.cells

    def test_manual_template_only(self):
        with tempfile.TemporaryDirectory() as tmp:
            path=Path(tmp)/"circuit.zip"
            circuit.export(path)
            with ZipFile(path) as z:
                name="data/sugar_circuit/structure/exhibition.nbt"
                self.assertEqual(set(z.namelist()),{"pack.mcmeta",name})
                self.assertEqual(z.read(name),nbt_bytes(self.template))

    def test_catalog_and_blockstates(self):
        root=Path(__file__).resolve().parents[1]/"src/main/resources/assets/jugcraft/blockstates"
        wanted={"jugcraft:"+p.stem for p in root.glob("*.json") if p.stem.startswith(
            ("bluebell_","coquette_bluebell_","chocolate_shop_","krampus_"))}
        present={k for k,props in self.states.values()}
        self.assertEqual(wanted-present,set())
        self.assertGreaterEqual(len(wanted),103)
        for k,props in set(self.states.values()):
            if not k.startswith("jugcraft:"):continue
            doc=json.loads((root/(k.split(":")[1]+".json")).read_bytes())
            if "variants" in doc and props:
                self.assertTrue(any(all(part in dict(dim.split("=") for dim in variant.split(",") if dim).items()
                                        for part in props) for variant in doc["variants"]),(k,props))

    def test_track_and_doors(self):
        for x in range(-63,64):
            for z in range(-45,46):
                if abs(circuit.lane(x,z))>5.5:continue
                self.assertIn(self.states[x+63,0,z+45][0],("minecraft:blue_ice","minecraft:packed_ice"))
                for y in range(1,5):
                    self.assertNotIn((x+63,y,z+45),self.states)
        for x in (-14,14):
            for z in range(-7,12):
                for y in (1,2):
                    allowed = {"minecraft:air"}
                    if y == 1:
                        allowed.update(("minecraft:light_blue_carpet", "minecraft:brown_carpet", "minecraft:white_carpet", "minecraft:red_carpet"))
                    self.assertIn(self.states.get((x+63,y,z+45),("minecraft:air",))[0],allowed)


if __name__=="__main__":
    unittest.main()
