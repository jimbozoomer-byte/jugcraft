"""Check the shipped Lunaryan rigs and their reproducible native pixel art."""
import importlib.util
import json
from pathlib import Path
import sys
import unittest
from unittest.mock import patch

ROOT = Path(__file__).resolve().parents[2]
ART = ROOT / "src/main/resources/assets/jugcraft"
ROLES = {
    "charter": {"map": "leftArm", "bag": "body"},
    "shorehand": {"tally": "leftArm", "coil": "body"},
    "shellkeeper": {"sample": "leftArm", "openValve": "sample", "apron": "body"},
    "tuner": {"bell": "leftArm", "plume": "hat"},
    "porter": {"air": "body"},
    "dairy": {"wedge": "leftArm"},
    "rancher": {"pail": "leftArm", "clover": "hat"},
    "warden": {"tail-1": "body", "tail1": "body"},
    "keeper": {"halo": "$mesh", "insignia": "$mesh", "left": "$mesh", "right": "$mesh"},
}


def read(path):
    return json.loads(path.read_text(encoding="utf8"))


def model(role):
    return read(ART / "wildlife_models" / f"lunaryan_{role}.json")


class LunarResidents(unittest.TestCase):
    def test_joints_and_box_uvs(self):
        for role, props in ROLES.items():
            with self.subTest(role=role):
                rig = model(role)
                width, height = rig["textureSize"]
                parents = {}
                regions = []
                for part in rig["parts"]:
                    self.assertNotIn(part["name"], parents)
                    self.assertIn(part["parent"], ["$mesh", *parents])
                    parents[part["name"]] = part["parent"]
                    for cube in part["cubes"]:
                        w, h, depth = cube["box"][3:]
                        x, y = cube["uv"]
                        end_x, end_y = x + 2*(w + depth), y + h + depth
                        self.assertGreater(min(w, h, depth), 0)
                        self.assertTrue(0 <= x < end_x <= width and 0 <= y < end_y <= height)
                        for l, t, r, b in regions:
                            self.assertTrue(end_x <= l or x >= r or end_y <= t or y >= b)
                        regions.append((x, y, end_x, end_y))
                face = "face" if role == "keeper" else "head"
                required = {**props, "hat": face, "curl1": "hat", "curl-1": "hat"}
                if role != "keeper":
                    required.update(body="$mesh", head="body", leftLeg="$mesh", rightLeg="$mesh",
                                    leftArm="body", rightArm="body")
                for joint, parent in required.items():
                    self.assertEqual(parents[joint], parent, joint)

    def test_effigy_materials_exist(self):
        data = read(ART / "models/block/gatekeeper_effigy.json")
        for element in data["elements"]:
            for face in element["faces"].values():
                texture = data["textures"][face["texture"].removeprefix("#")]
                path = ART / "textures" / (texture.removeprefix("jugcraft:") + ".png")
                self.assertTrue(path.is_file(), path)

    @unittest.skipUnless(importlib.util.find_spec("PIL"), "Painting requires Pillow")
    def test_painters_match_packaged_art_without_writing_to_source(self):
        from PIL import Image
        sys.path.insert(0, str(ROOT / "tools"))
        try:
            import lunar_residents as residents
            import gatekeeper
            import lunaryan
        finally:
            sys.path.pop(0)

        def compare(path, image):
            with Image.open(path) as shipped:
                self.assertEqual(shipped.size, image.size, path)
                self.assertTrue(shipped.convert("RGBA").tobytes() == image.tobytes(), path)

        seen = set()

        def finish(atlas, name):
            seen.add(name)
            rig = read(ART / "wildlife_models" / (name + ".json"))
            self.assertEqual(rig["textureSize"], list(atlas.im.size))
            self.assertEqual(rig["parts"], atlas.parts)
            compare(ART / "textures/entity" / (name + ".png"), atlas.im)

        with patch.object(residents.Atlas, "finish", finish):
            for role in residents.ROLES:
                residents.citizen(role)
            gatekeeper.skin()
        self.assertEqual(seen, {"lunaryan_" + role for role in ROLES})

        def block(name, image):
            compare(ART / "textures/block" / (name + ".png"), image)

        with patch.object(gatekeeper, "store", block), patch.object(lunaryan, "save") as save:
            gatekeeper.effigy()
            path = ART / "models/block/gatekeeper_effigy.json"
            save.assert_called_once_with(path, read(path))
