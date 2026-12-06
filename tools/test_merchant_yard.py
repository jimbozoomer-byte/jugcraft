"""Offline checks for the five printable plans and their twenty-four rotating fittings."""
from collections import deque
import json
import unittest

import blueprints
import merchant_plans as plans
import merchant_yard as art


def routes(plan,start):
    """Conservative aisle check. Only carpets can share foot space. Ascents require a stair.
    Check block-height headroom above the higher step on both sides of each transition.
    """
    def clear(x,y,z):
        return (x,y,z) not in plan or plan[x,y,z].endswith("_carpet")
    seen={start}
    todo=deque(seen)
    while todo:
        x,y,z=todo.popleft()
        for dx,dz in ((1,0),(0,1),(-1,0),(0,-1)):
            for dy in (0,-1,1):
                a,b,c=x+dx,y+dy,z+dz
                if (a,b,c) in seen or clear(a,b-1,c):continue
                if not all(clear(a,h,c) for h in range(b,max(b,y)+2)):continue
                if not clear(x,max(b,y)+1,z):continue
                if dy:
                    high,low=((a,b-1,c),(x,y-1,z)) if dy>0 else ((x,y-1,z),(a,b-1,c))
                    if not any("_stairs[" in plan.get(pos,"") for pos in (high,low)):continue
                    # No climbing furniture or windows beside the stairwell.
                    if a!=3 or x!=3 or not 3<=c<=8:continue
                seen.add((a,b,c))
                todo.append((a,b,c))
    return seen


class MerchantYard(unittest.TestCase):
    def test_prints_match_sources(self):
        self.assertEqual(5,len(plans.NAMES))
        for key in plans.NAMES:
            file=blueprints.OUT/(key+".jugbp.json")
            data=json.loads(file.read_bytes())
            self.assertEqual(blueprints.BUILDERS[key](),data)
            self.assertEqual([7,0,15],data["anchor"])
            self.assertEqual([15,15],data["size"][::2])
            self.assertNotIn("minecraft:air",data["palette"].values())

    def test_customers_and_owners_fit_after_installing_vendor(self):
        for key in plans.NAMES:
            p=plans.layout(key)
            if key=="yard_exchange":
                seen=routes(p,(7,1,14))
                for goal in ((0,1,7),(14,1,7),(7,1,0)):self.assertIn(goal,seen)
                continue
            self.assertNotIn((6,1,6),p)
            p[6,1,6]="player_vendor"
            seen=routes(p,(7,1,14))
            for goal in ((7,1,10),(6,1,7),(6,1,5),(3,6,3),(9,6,5)):
                self.assertTrue(goal in seen,(key,goal))
            for (x,y,z),block in p.items():
                if block.startswith(("jugcraft:yard_board","jugcraft:yard_bell")):
                    self.assertTrue((x,1,z+1) in seen,(key,block))

    def test_collection_is_used_and_fits(self):
        root=blueprints.ROOT/"src/main/resources/assets/jugcraft"
        used={state.split("[")[0].split(":")[1] for k in plans.NAMES
              for state in plans.layout(k).values() if state.startswith("jugcraft:yard_")}
        self.assertEqual(set(art.PIECES),used)
        self.assertEqual(24,len(used))
        self.assertEqual(24,len({v[3] for v in art.PIECES.values()}))
        for key in used:
            model=json.loads((root/f"models/block/{key}.json").read_bytes())
            for e in model["elements"]:
                self.assertTrue(all(0<=v<=16 for v in e["from"]+e["to"]),(key,e["from"],e["to"]))
            states=json.loads((root/f"blockstates/{key}.json").read_bytes())
            self.assertEqual(4,len(states["variants"]))


if __name__=="__main__":
    unittest.main()
