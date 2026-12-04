"""Read the actual exported strokes from both sides of a race board."""
import json
from pathlib import Path
import unittest

import ice_circuit as race

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources"


def samples(key, rows, top, unit, z, ink):
    model = ROOT / f"assets/jugcraft/models/block/ice_race_{key}.json"
    boxes = [e for e in json.loads(model.read_bytes())["elements"]
             if any(face["texture"] == "#"+ink for face in e["faces"].values())]
    def filled(x,y):
        point=(x,y,z)
        return any(all(lo < value < hi for lo,value,hi in zip(e["from"],point,e["to"])) for e in boxes)

    # Facing south from the north side, screen right is west.
    sign = -1 if z < 8 else 1
    return ["".join("1" if filled(8+sign*(i+.5-len(row)/2)*unit, top-(j+.5)*unit) else "0"
                    for i in range(len(row))) for j,row in enumerate(rows)]


class RaceSigns(unittest.TestCase):
    def test_numbers_on_both_faces(self):
        for name,number in (("lagoon",50),("citrus",100),("comet",150)):
            expected=race.lettering(number)
            for z in (6.69,9.31):
                self.assertEqual(samples(name+"_board",expected,12,1,z,"sugar"),expected)

    def test_arrow_points_in_one_world_direction(self):
        left=["0011000110","0110001100","1100011000","0110001100","0011000110"]
        right=[row[::-1] for row in left]
        for key,front,back in (("left",left,right),("right",right,left)):
            self.assertEqual(samples(key,front,12,1.2,6.8,"rubber"),front)
            self.assertEqual(samples(key,back,12,1.2,9.2,"rubber"),back)

    def test_podium_order(self):
        for number,metal in enumerate(("gold","silver","bronze"),1):
            expected=race.lettering(number)
            self.assertEqual(samples(metal+"_cup",expected,3.5,.4,4.2,"rubber"),expected)


if __name__=="__main__":
    unittest.main()
