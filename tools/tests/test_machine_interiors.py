"""Check the model slicer and the seam audit together, including a real broken shell."""
import itertools
import sys
import unittest
from pathlib import Path
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import art_check as art
import model_writer
from large_machines import FOOTPRINTS


class MachineInteriors(unittest.TestCase):
    def test_slicing_keeps_the_part_but_omits_the_faceless_element(self):
        cells = list(itertools.product(range(3), repeat=3))
        sources = []
        parts = model_writer.slice_model("solid", [([0]*3, [48]*3, "stone")], cells, sources=sources)
        self.assertEqual(len(parts), 27)
        self.assertEqual(parts[13], [])
        self.assertEqual(sources[13], [])
        for part, origins in zip(parts, sources):
            self.assertEqual(len(part), len(origins))
            self.assertTrue(all(e["faces"] for e in part))
        self.assertEqual(sum(len(e["faces"]) for part in parts for e in part), 54)

    def test_the_entire_skin_must_be_opaque_and_continuous(self):
        for machine, center in (("gas_holder", 13), ("fracking_rig", 31)):
            with self.subTest(machine=machine):
                cells = FOOTPRINTS[machine]
                members = [(art.PACK / "models" / "block" / f"{machine}_part{i}.json",
                            [n * 16 for n in offset]) for i, offset in enumerate(cells)]
                faces, boxes = art._assembly(members, (art.PACK, art.ASSETS))
                cell = tuple(cells[center])
                self.assertTrue(art._inside_sealed_box(cell, boxes))
                with patch.object(art, "_opaque", return_value=False):
                    self.assertFalse(art._inside_sealed_box(cell, boxes))
                # Remove a corner. All six immediate neighbours remain unchanged.
                missing = tuple(n - 1 for n in cell)
                corner = cells.index(missing)
                broken = [b for b in boxes if b[0] != corner]
                self.assertFalse(art._inside_sealed_box(cell, broken))
                errors = art._cross_errors(machine, faces, broken, set(cells))
                self.assertTrue(any(e.startswith("X2 ") for e in errors))


if __name__ == "__main__":
    unittest.main()
