import json
from pathlib import Path
import sys
import tempfile
import unittest
from zipfile import ZipFile

sys.path.insert(0, str(Path(__file__).resolve().parents[2] / "tools"))
import paired_client_fixture as pairs


class PairedFixtureTest(unittest.TestCase):
    def test_one_selected_entrypoint_and_no_overwrite(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            classes = root / "build/classes/java/gametest" / pairs.PACKAGE.replace(".", "/")
            resources = root / "src/gametest/resources"
            classes.mkdir(parents=True)
            resources.mkdir(parents=True)
            for name in (*pairs.REVIEWS, "PairedClients", "InProcessServerConfigs"):
                (classes / (name + ".class")).touch()
            (resources / "jugcraft-test.mixins.json").write_text("{}")
            (resources / "fabric.mod.json").write_text("ordinary suite")
            for name in pairs.REVIEWS:
                output = root / (name + ".jar")
                pairs.make_fixture(name, output, root)
                with ZipFile(output) as jar:
                    meta = json.loads(jar.read("fabric.mod.json"))
                    self.assertEqual(meta["entrypoints"], {"fabric-client-gametest": [pairs.PACKAGE + name]})
                    self.assertIn(meta["mixins"][0], jar.namelist())
                    self.assertIn(pairs.PACKAGE.replace(".", "/") + name + ".class", jar.namelist())
                with self.assertRaises(FileExistsError):
                    pairs.make_fixture(name, output, root)

    def test_missing_classes_leave_no_fixture(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            output = root / "missing.jar"
            with self.assertRaises(FileNotFoundError):
                pairs.make_fixture(pairs.REVIEWS[0], output, root)
            self.assertFalse(output.exists())


if __name__ == "__main__":
    unittest.main()
