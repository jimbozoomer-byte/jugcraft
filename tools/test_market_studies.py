"""Check the saved market slots, reference art, and every craftable lesson against the shipped files."""
import json
import unittest
import model_writer
from PIL import Image
import civic_studies as lessons
import market_neighbor_art as art


class Neighbors(unittest.TestCase):
    def test_faces_and_public_profiles(self):
        rows=json.loads((art.ROOT/"jugcraft/market_neighbors.json").read_bytes())
        shapes=json.loads((art.ASSETS/"market_neighbors.json").read_bytes())
        people=art.profiles()
        self.assertEqual(len(people),39)
        self.assertEqual(set(map(int,shapes)),set(people))
        self.assertEqual([p["slot"] for p in rows],list(people))
        seen=set()
        for row in rows:
            i=row["slot"]
            self.assertEqual(row,{k:people[i][k] for k in row})
            self.assertIn(row["friend"],people)
            self.assertNotEqual(row["friend"],i)
            m=art.Portrait(people[i])
            self.assertEqual(json.loads(json.dumps(m.boxes)),shapes[str(i)])
            for name,im in [(str(i),m.im),("portrait_"+str(i),m.icon())]:
                with Image.open(art.OUT/(name+".png")) as actual:
                    self.assertEqual(im.size,actual.size)
                    self.assertTrue(im.tobytes()==actual.tobytes(),name)
            seen.add(m.im.tobytes())
        self.assertEqual(len(seen),39)

    def test_all_desks(self):
        data=art.ROOT/"data/jugcraft"
        tags=json.loads((data.parent/"minecraft/tags/block/mineable/axe.json").read_bytes())["values"]
        inputs=set()
        for key,(subject,title,fn,ingredient) in lessons.PIECES.items():
            with self.subTest(key=key):
                self.assertIn("jugcraft:"+key,tags)
                states=json.loads((art.ASSETS/f"blockstates/{key}.json").read_bytes())["variants"]
                self.assertEqual(set(states),{"facing="+f for f in ("north","east","south","west")})
                model=json.loads((art.ASSETS/f"models/block/{key}.json").read_bytes())
                expected=lessons.mesh(fn())["elements"]
                if key in lessons.LIGHTS:
                    for part in expected:
                        if any(face["texture"]=="#glow" for face in part["faces"].values()):
                            part["light_emission"]=11
                model_writer.finish_elements(expected)
                self.assertEqual(model["elements"],json.loads(json.dumps(expected)))
                for part in model["elements"]:
                    for a,b in zip(part["from"],part["to"]):
                        self.assertTrue(0<=a<b<=16,(key,a,b))
                recipe=json.loads((data/f"recipe/{key}.json").read_bytes())
                self.assertEqual(recipe["result"]["id"],"jugcraft:"+key)
                self.assertNotIn(recipe["key"]["S"],inputs)
                inputs.add(recipe["key"]["S"])
        self.assertEqual(len(inputs),17)


if __name__=="__main__":unittest.main()
