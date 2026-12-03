"""Regression coverage for assets that existed on disk but Minecraft rejected at reload."""
import hashlib
import json
import os
import re
import sys
import unittest
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "src/main/resources"
ASSETS = RES / "assets/jugcraft"
CATALOG = ROOT / "art/owner-library/catalog"
sys.path.insert(0, str(ROOT / "tools"))
import jimtafacts_cables as cables


def read(path):
    return json.loads(path.read_bytes())


class RuntimePaths(unittest.TestCase):
    def legal_file(self, path):
        self.assertRegex(path.relative_to(RES).as_posix(), r"^[a-z0-9/._-]+$")
        # A case-insensitive Windows lookup alone cannot establish the jar entry name.
        self.assertIn(path.name, {entry.name for entry in path.parent.iterdir()})

    def test_no_new_unaddressable_assets(self):
        # A file can exist and still be impossible to open as a Minecraft identifier.
        # Keep the historical donor copies narrowly identified. Removing one is fine.
        old_rigs = (
            "AvatarModel BellowsModel BotanicalBreweryModel CloakModel CorporeaIndexBlockEntityRenderer "
            "GaiaPylonModel HourglassModel ManaPylonModel NaturaPylonModel PixieModel TeruTeruBozuModel"
        ).split()
        copies = {
            "newest_jugtania_models/" + stem + ".json":
                re.sub(r"(?<!^)(?=[A-Z])", "_", stem).lower() + ".json"
            for stem in old_rigs
        }
        robots = "textures/entity/jimtafacts/robots/"
        copies[robots + "fluidCarrier.png"] = "fluid_carrier.png"
        copies[robots + "leaveCutter.png"] = "leafcutter.png"
        spare = "textures/menagerie/mount/model/entity/armor/griffon_armor_leather - Copy.png"
        legal = re.compile(r"[a-z0-9_./-]+")
        bad = []
        for side in ("main", "client"):
            root = ROOT / "src" / side / "resources/assets"
            for folder, _, names in os.walk(root):
                parent = Path(folder)
                prefix = parent.relative_to(root).as_posix() + "/"
                for name in names:
                    relative = prefix + name
                    if legal.fullmatch(relative):
                        continue
                    file = parent / name
                    key = relative.removeprefix("jugcraft/")
                    if side == "main" and relative.startswith("jugcraft/"):
                        if key in copies:
                            self.assertIn(copies[key], names)
                            self.assertEqual(file.read_bytes(), (parent / copies[key]).read_bytes())
                            continue
                        if key == spare:
                            # A different, unused owner drawing. The live skin has its own legal name.
                            self.assertIn("griffon_armor_leather.png", names)
                            self.assertEqual(hashlib.sha256(file.read_bytes()).hexdigest(),
                                             "1d1efd8693cfa6d2c3338a88970aa9cf87a221e26298ff1dc6d0838f4ec16d81")
                            continue
                    bad.append(relative)
        self.assertEqual(bad, [], "Use legal runtime paths and keep new donor originals outside assets")

    def test_all_cable_parts_share_the_original_insulation(self):
        copies = read(CATALOG / "edited-2026-10-23-jimtafacts/cable-runtime-copies.json")
        expected = {}
        for row in copies:
            path = ROOT / row["runtime"]
            self.legal_file(path)
            data = path.read_bytes()
            self.assertEqual(hashlib.sha256(data).hexdigest(), row["sha256"])
            self.assertEqual(data, (ROOT / row["source"]).read_bytes())
            expected[path] = Path(row["source"]).name
        used = set()
        for name, (original, width, paint) in cables.CABLES.items():
            for index in range(17 if paint else 1):
                dye = cables.COLORS[index-1] if index else "black"
                original_color = {"light_blue": "lightBlue", "light_gray": "lightGray"}.get(dye, dye)
                filename = original + ("" if dye == "black" else "." + original_color) + ".png"
                for part in ("", "_arm", "_item"):
                    mesh = read(ASSETS / f"models/block/jimta_{name}_cable_{index}{part}.json")
                    sprite = mesh["textures"]["wire"]
                    self.assertEqual(sprite, mesh["textures"]["particle"])
                    self.assertTrue(sprite.startswith("jugcraft:block/"))
                    path = ASSETS / "textures" / (sprite.split(":")[1] + ".png")
                    self.assertEqual(expected[path], filename)
                    used.add(path)
                    box = mesh["elements"][0]
                    self.assertEqual(box["to"][0] - box["from"][0], width)
        self.assertEqual(used, set(expected))

    def test_wildlife_variants_resolve_without_colliding(self):
        names = set()
        for species in read(RES / "jugcraft/menagerie/catalog.json")["species"]:
            if not species["id"].startswith("wildlife_"):
                continue
            for variant in species["variants"]:
                for key in ("model", "babyModel"):
                    mesh = variant[key]
                    self.assertNotIn(mesh, names)
                    names.add(mesh)
                    self.legal_file(ASSETS / f"geckolib/models/entity/menagerie/{mesh}.geo.json")
        self.assertGreaterEqual(len(names), 498)

    def test_home_rigs_match_the_renderer(self):
        records = read(CATALOG / "edited-2026-10-29/home-model-recovery.json")["models"]
        for row in records:
            key = Path(row["source"]).stem
            stem = re.sub(r"(?<!^)(?=[A-Z])", "_", key).lower()
            path = ASSETS / "newest_home_models" / (stem + ".json")
            self.assertEqual(path, RES / row["runtime"])
            self.legal_file(path)
            self.assertEqual(len(read(path)["parts"]), row["parts"])

    def test_particle_bindings(self):
        root = ASSETS / "models/newest"
        for liquid in ("water", "lava", "honey", "chocolate"):
            tex = read(root / f"homeworks/block/{liquid}_15.json")["textures"]
            self.assertEqual(tex["particle"], "#up")
            self.assertIn("up", tex)
        for name in ("avatar", "bellows", "brewery", "corporea_index", "hourglass",
                     "teru_teru_bozu", "mana_pylon", "natura_pylon", "gaia_pylon"):
            def particle(kind):
                return read(root / f"jugtania/{kind}/{name}.json")["textures"]["particle"]
            self.assertEqual(particle("item"), particle("block"))
        air = read(root / "jugtania/block/fake_air.json")
        self.assertFalse(air.get("elements"))
        sprite = air["textures"]["particle"].split(":")[1]
        with Image.open(ASSETS / "textures" / (sprite + ".png")) as image:
            self.assertEqual(image.convert("RGBA").getchannel("A").getextrema(), (0, 0))
