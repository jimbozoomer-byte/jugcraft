"""Client selection must discover every registered package and preserve all shards' coverage."""
import importlib.util
import json
import re
from tempfile import TemporaryDirectory
from pathlib import Path
import unittest
from unittest.mock import patch


ROOT = Path(__file__).resolve().parents[2]
spec = importlib.util.spec_from_file_location("select_client_tests", ROOT / "tools/select_client_tests.py")
selection = importlib.util.module_from_spec(spec)
spec.loader.exec_module(selection)


class ClientTestSelectionTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.entries = json.loads((ROOT / selection.MOD_JSON).read_text())["entrypoints"]["fabric-client-gametest"]
        cls.tests = selection.test_classes(cls.entries)

    def test_every_registered_source_is_found(self):
        for entry in self.entries:
            with self.subTest(entry=entry):
                self.assertTrue(self.tests[entry.rsplit(".", 1)[-1]]["source"].is_file())

    def test_companion_code_selects_its_runtime_regressions(self):
        shown = selection.showing("PeepoEntity", self.tests)
        self.assertIn("PeepoWorkSessionClientTests", shown)
        self.assertIn("PeepoCompanionClientTests", shown)
        self.assertIn("PeepoDeliveryClientTests", shown)

    def test_full_run_assigns_every_class_exactly_once(self):
        jobs = selection.share(set(self.tests), self.tests, 28)
        assigned = [name for _, names in jobs for name in names]
        self.assertCountEqual(assigned, self.tests)
        self.assertEqual(len(assigned), len(set(assigned)))
        # The all-gun gallery takes about 30 minutes on its own. Retain setup/slow-runner
        # headroom under the unchanged 60-minute CI limit without understating that weight.
        durations = [seconds for seconds, names in jobs if not set(names) & selection.ISOLATED_CLIENTS]
        self.assertLess(max(durations), 40 * 60)
        self.assertLessEqual(max(durations), max(sum(durations) / len(durations) + 30, max(selection.WEIGHTS.values())))
        gun_job = next(names for _, names in jobs if "GunsClientGameTests" in names)
        self.assertEqual(gun_job, ["GunsClientGameTests"])
        self.assertNotEqual(
            next(i for i, (_, names) in enumerate(jobs) if "PeepoCompanionClientTests" in names),
            next(i for i, (_, names) in enumerate(jobs) if "BiomeClientGameTests" in names),
        )

    def test_network_clients_are_isolated_without_losing_small_shard_coverage(self):
        selected = selection.ISOLATED_CLIENTS | {"PeepoCompanionClientTests", "BiomeClientGameTests"}
        for count in (1, 2, 3, 4, 16):
            jobs = selection.share(selected, self.tests, count)
            self.assertEqual(count, len(jobs))
            self.assertCountEqual([name for _, names in jobs for name in names], selected)
            if count > len(selection.ISOLATED_CLIENTS):
                for name in selection.ISOLATED_CLIENTS:
                    self.assertEqual(next(names for _, names in jobs if name in names), [name])

    def test_hour_limit_cohorts_are_separated(self):
        jobs = selection.share(set(self.tests), self.tests, 16)
        group = lambda name: next(names for _, names in jobs if name in names)
        self.assertEqual(['BiomeClientGameTests'], group('BiomeClientGameTests'))
        self.assertNotIn('MachineConsolidationClientGameTests', group('NuclearClientGameTests'))
        self.assertNotIn('DryCountryTreeClientGameTests', group('NuclearClientGameTests'))
        self.assertNotIn('TropicalTreeClientGameTests', group('BiomeClientGameTests'))

    def test_local_shards_isolate_only_the_selected_long_suites(self):
        peers = {'ConcordancePactNetworkTests', 'HerobrineNetworkTests', 'OwnerCollectionsNetworkTests'}
        selected = peers | {'PeepoHearthClientTests'}
        jobs = selection.share(selected, self.tests, 4)
        self.assertCountEqual([name for _, names in jobs for name in names], selected)
        for name in peers:
            self.assertEqual([name], next(names for _, names in jobs if name in names))

    def test_short_tree_subclass_retains_its_inherited_world_work(self):
        with TemporaryDirectory() as directory:
            tree = Path(directory) / 'NewTree.java'
            plain = Path(directory) / 'Small.java'
            tree.write_text('class NewTree extends TreeBatchTwoClientGameTests {}', encoding='utf-8')
            plain.write_text('class Small implements FabricClientGameTest {}', encoding='utf-8')
            tree_cost = selection.share({'NewTree'}, {'NewTree': {'source': tree}}, 1)[0][0]
            plain_cost = selection.share({'Small'}, {'Small': {'source': plain}}, 1)[0][0]
            self.assertGreater(tree_cost, 4 * plain_cost)

    def test_unweighted_companion_uses_its_actual_source_length(self):
        name = "PeepoWorkSessionClientTests"
        old = selection.WEIGHTS.pop(name)
        try:
            seconds = selection.share({name}, self.tests, 1)[0][0]
            self.assertGreater(seconds, 8)
        finally:
            selection.WEIGHTS[name] = old

    def test_stolas_assets_select_the_pact_client_test(self):
        # Concordance Chunk D unit 2: Stolas's body is shown by the pact's client class, which has its own running time.
        chosen, _ = selection.select(["src/main/resources/assets/jugcraft/textures/entity/stolas.png"], self.tests, set())
        self.assertIn("ConcordancePactClientGameTests", chosen)
        self.assertIn("ConcordancePactClientGameTests", selection.WEIGHTS)

    def test_stolas_glowmask_selects_the_pact_client_test(self):
        # Concordance Chunk D unit 3 (D-06): his glowmask is shown by the pact's client class ("stolas_glowmask" starts with stolas).
        chosen, _ = selection.select(["src/main/resources/assets/jugcraft/textures/entity/stolas_glowmask.png"], self.tests, set())
        self.assertIn("ConcordancePactClientGameTests", chosen)

    def test_stolas_renderer_and_jade_provider_select_the_pact_client_test(self):
        # Concordance Chunk D unit 3's review (D2): neither is named by a client test, and the pact's class shows both.
        for path in ("src/client/java/io/github/jimbozoomer/jugcraft/client/WorkerClient.java",
                     "src/main/java/io/github/jimbozoomer/jugcraft/compat/jade/PactDataProvider.java"):
            with self.subTest(path=path):
                chosen, _ = selection.select([path], self.tests, set())
                self.assertIn("ConcordancePactClientGameTests", chosen)

    def test_pact_spirit_base_and_renderers_select_the_pact_client_test(self):
        # Concordance garden cohort, GC-01: the pact spirits' renderer table and base, named by no client test, are shown
        # by the pact's client class (Stolas through them).
        for path in ("src/client/java/io/github/jimbozoomer/jugcraft/client/PactSpiritRenderers.java",
                     "src/main/java/io/github/jimbozoomer/jugcraft/concordance/spirits/PactSpiritEntity.java"):
            with self.subTest(path=path):
                chosen, _ = selection.select([path], self.tests, set())
                self.assertIn("ConcordancePactClientGameTests", chosen)

    def test_buer_assets_and_service_select_the_garden_client_test(self):
        # Concordance garden cohort, GC-04: Buer's body and his service are shown by the garden's client class.
        for path in ("src/main/resources/assets/jugcraft/textures/entity/buer.png",
                     "src/main/resources/assets/jugcraft/geckolib/animations/entity/buer.animation.json",
                     "src/main/java/io/github/jimbozoomer/jugcraft/concordance/spirits/StrainTending.java"):
            with self.subTest(path=path):
                chosen, _ = selection.select([path], self.tests, set())
                self.assertIn("ConcordanceGardenPactClientGameTests", chosen)
        self.assertIn("ConcordanceGardenPactClientGameTests", selection.WEIGHTS)

    def test_bathin_body_and_entity_select_the_garden_client_test(self):
        # Concordance garden cohort, GC-05: Bathin's body and entity are shown by the garden's client class.
        for path in ("src/main/resources/assets/jugcraft/textures/entity/bathin.png",
                     "src/main/resources/assets/jugcraft/geckolib/models/entity/bathin.geo.json",
                     "src/main/java/io/github/jimbozoomer/jugcraft/concordance/spirits/BathinEntity.java"):
            with self.subTest(path=path):
                chosen, _ = selection.select([path], self.tests, set())
                self.assertIn("ConcordanceGardenPactClientGameTests", chosen)

    def test_roster_screen_selects_the_roster_client_test(self):
        # Concordance Chunk D unit 3 (D-07): the roster screen is shown by its own client class and by the screen fit check.
        chosen, _ = selection.select(["src/client/java/io/github/jimbozoomer/jugcraft/client/RosterScreen.java"], self.tests, set())
        self.assertIn("ConcordanceRosterClientGameTests", chosen)
        self.assertIn("ScreenFitClientGameTests", chosen)
        self.assertIn("ConcordanceRosterClientGameTests", selection.WEIGHTS)

    def test_the_accord_machinery_selects_the_garden_client_test(self):
        # Concordance garden cohort, GC-05: the accord is shown by the garden's client class (Bathin's matter, the roster).
        # That class is listed from GC-04 on; until it is, it stands in here with nothing of its own to show.
        tests = dict(self.tests)
        tests.setdefault("ConcordanceGardenPactClientGameTests", {"classes": set(), "ids": set()})
        chosen, _ = selection.select(["src/main/java/io/github/jimbozoomer/jugcraft/concordance/spirits/PactAccords.java"], tests, set())
        self.assertIn("ConcordanceGardenPactClientGameTests", chosen)

    def test_the_magic_layer_and_its_art_select_the_pact_screens_tests(self):
        # The magic interfaces: the shared layer and the kit's sprites are named by no test, yet every pact screen shows them.
        for path in ("src/client/java/io/github/jimbozoomer/jugcraft/client/MagicButton.java",
                     "src/client/java/io/github/jimbozoomer/jugcraft/client/PactGlance.java",
                     "src/main/resources/assets/jugcraft/textures/gui/sprites/magic/plate.png",
                     "src/main/resources/assets/jugcraft/textures/gui/sprites/tooltip/magic_frame.png",
                     "src/main/resources/assets/jugcraft/textures/gui/magic/cosmos.png"):
            with self.subTest(path=path):
                chosen, _ = selection.select([path], self.tests, set())
                self.assertIn("ConcordancePactClientGameTests", chosen)
                self.assertIn("ConcordanceGardenPactClientGameTests", chosen)
                self.assertIn("ScreenFitClientGameTests", chosen)

    def test_a_change_to_the_magic_screens_words_selects_them(self):
        # The unit 1 review: a change to a glance, a short label or a pact sentence alone is judged by the shots' budgets.
        lang = "src/main/resources/assets/jugcraft/lang/en_us.json"
        words = ('+++ b/' + lang + '\n-  "screen.jugcraft.pact.glance.term.area": "%1$s blocks",\n'
                 '+  "screen.jugcraft.pact.glance.term.area": "%1$s b",\n')
        other = '+++ b/' + lang + '\n+  "block.jugcraft.thing": "Thing",\n'
        for diff, picked in ((words, True), (other, False)):
            with self.subTest(picked=picked), patch.object(selection, "git", side_effect=lambda *args, d=diff: d if args[0] == "diff" else ""):
                chosen, _ = selection.select([lang], self.tests, set(), "base", "head")
                self.assertEqual("ConcordancePactClientGameTests" in chosen, picked)
                self.assertEqual("ConcordanceGardenPactClientGameTests" in chosen, picked)

    def test_the_roster_cards_and_jades_short_lines_select_their_tests(self):
        # The magic interfaces' unit 2: a whole sentence's short form, the roster's words and Jade's client lines.
        chosen, _ = selection.select(["src/client/java/io/github/jimbozoomer/jugcraft/client/MagicGlance.java"], self.tests, set())
        self.assertTrue(selection.MAGIC_SHOWN <= chosen, selection.MAGIC_SHOWN - chosen)
        chosen, _ = selection.select(["src/client/java/io/github/jimbozoomer/jugcraft/client/compat/JugcraftJadeClient.java"], self.tests, set())
        self.assertIn("ConcordancePactClientGameTests", chosen)
        self.assertIn("ConcordanceGardenPactClientGameTests", chosen)
        # The unit's review: the roster's class photographs the workshop hand with Jade's overlay.
        self.assertIn("ConcordanceRosterClientGameTests", chosen)
        lang = "src/main/resources/assets/jugcraft/lang/en_us.json"
        for key in ("screen.jugcraft.glance.compose.jugcraft.worker.status.idle", "screen.jugcraft.roster.short.page"):
            diff = '+++ b/' + lang + '\n+  "' + key + '": "x",\n'
            with self.subTest(key=key), patch.object(selection, "git", side_effect=lambda *args, d=diff: d if args[0] == "diff" else ""):
                chosen, _ = selection.select([lang], self.tests, set(), "base", "head")
                self.assertIn("ConcordanceRosterClientGameTests", chosen)

    def test_pact_network_test_is_its_own_class_and_weighed(self):
        # Concordance Chunk D unit 5 (D-09): the two-client attempt is a client class of its own, with a running-time estimate.
        chosen, _ = selection.select(["src/gametest/java/io/github/jimbozoomer/jugcraft/test/ConcordancePactNetworkTests.java"], self.tests, set())
        self.assertIn("ConcordancePactNetworkTests", chosen)
        self.assertIn("ConcordancePactNetworkTests", selection.WEIGHTS)

    def test_garden_network_test_is_its_own_class_and_weighed(self):
        # Concordance garden cohort, GC-10 unit 7 (GC-P142): the garden's two-client test is a client class of its own, with
        # a running-time estimate.
        chosen, _ = selection.select(["src/gametest/java/io/github/jimbozoomer/jugcraft/test/ConcordanceGardenNetworkTests.java"], self.tests, set())
        self.assertIn("ConcordanceGardenNetworkTests", chosen)
        self.assertIn("ConcordanceGardenNetworkTests", selection.WEIGHTS)
        # GC-10 unit 7 (review): it opens the stranger's pact screen, so a change to the magic interface kit's sprites, which
        # no class names, selects it with the others.
        chosen, _ = selection.select(["src/main/resources/assets/jugcraft/textures/gui/sprites/magic/plate.png"], self.tests, set())
        self.assertIn("ConcordanceGardenNetworkTests", chosen)

    def test_measured_long_suites_do_not_share_one_shard(self):
        # Use the actual full-suite layout: the old estimates put both long
        # suites together in shard 6 alongside 21 other classes.
        classes = set(self.tests)
        jobs = selection.share(classes, self.tests, 28)
        assigned = [name for _, names in jobs for name in names]
        self.assertCountEqual(classes, assigned)
        self.assertFalse(any({"NuclearClientGameTests", "PeepoProductionStockClientTests"} <= set(names)
                             for _, names in jobs))
        self.assertFalse(any({"PeepoStockStationsClientTests", "PeepoRemainingStockClientTests"} <= set(names)
                             for _, names in jobs))
        for name in ("MineralSandClientGameTests", "BiomeClientGameTests", "ConcordancePactNetworkTests"):
            with self.subTest(isolated=name):
                isolated_job = next(names for _, names in jobs if name in names)
                self.assertEqual([name], isolated_job)

    def test_workflow_runs_every_selected_shard(self):
        workflow = (ROOT / ".github/workflows/build.yml").read_text()
        matrix = re.search(r"shard: \[([\d, ]+)\]", workflow)
        self.assertIsNotNone(matrix)
        indices = [int(value) for value in matrix.group(1).split(",")]
        self.assertEqual(indices, list(range(28)))
        outputs = {int(value) for value in re.findall(r"^\s+shard(\d+):", workflow, re.MULTILINE)}
        self.assertEqual(outputs, set(indices))
        self.assertEqual(re.findall(r"--shards (\d+)", workflow), [str(len(indices))] * 2)

    def test_shared_helper_change_without_feature_names_retains_consumers(self):
        path = "src/main/java/io/github/jimbozoomer/jugcraft/agriculture/JugcraftAgriculture.java"
        tests = {name: {"classes": {"JugcraftAgriculture"}, "ids": set()} for name in ("Farm", "Kitchen", "Flowers", "Crops")}
        with patch.object(selection, "git", return_value=path), \
                patch.object(selection, "added_only", return_value=None), \
                patch.object(selection, "changed_code", return_value=["return value + 1;"]), \
                patch.object(selection, "users_of", return_value={}):
            chosen, _ = selection.select([path], tests, set(), "base", "head")
        self.assertEqual(chosen, set(tests))

    # The garden cohort: each later unit's case (GC-06 to GC-09) under its line.
    # GC-06 unit 3
    def test_marax_body_and_service_select_the_garden_client_test(self):
        # Concordance garden cohort, GC-06: Marax's body, entity and reading are shown by the garden's client class.
        for path in ("src/main/resources/assets/jugcraft/textures/entity/marax.png",
                     "src/main/resources/assets/jugcraft/geckolib/models/entity/marax.geo.json",
                     "src/main/java/io/github/jimbozoomer/jugcraft/concordance/spirits/MaraxEntity.java",
                     "src/main/java/io/github/jimbozoomer/jugcraft/concordance/spirits/HabitatReading.java"):
            with self.subTest(path=path):
                chosen, _ = selection.select([path], self.tests, set())
                self.assertIn("ConcordanceGardenPactClientGameTests", chosen)

    # GC-07 unit 4
    def test_foras_body_entity_and_service_select_the_garden_client_test(self):
        # Concordance garden cohort, GC-07: Foras's body, entity and graft keeping are shown by the garden's client class.
        for path in ("src/main/resources/assets/jugcraft/textures/entity/foras.png",
                     "src/main/resources/assets/jugcraft/geckolib/models/entity/foras.geo.json",
                     "src/main/java/io/github/jimbozoomer/jugcraft/concordance/spirits/ForasEntity.java",
                     "src/main/java/io/github/jimbozoomer/jugcraft/concordance/spirits/GraftKeeping.java"):
            with self.subTest(path=path):
                chosen, _ = selection.select([path], self.tests, set())
                self.assertIn("ConcordanceGardenPactClientGameTests", chosen)

    # GC-08 unit 5
    def test_bifrons_body_and_service_select_the_garden_client_test(self):
        # Concordance garden cohort, GC-08: Bifrons's body, entity and service are shown by the garden's client class.
        for path in ("src/main/resources/assets/jugcraft/textures/entity/bifrons.png",
                     "src/main/resources/assets/jugcraft/geckolib/animations/entity/bifrons.animation.json",
                     "src/main/java/io/github/jimbozoomer/jugcraft/concordance/spirits/BifronsEntity.java",
                     "src/main/java/io/github/jimbozoomer/jugcraft/concordance/spirits/RootRunning.java"):
            with self.subTest(path=path):
                chosen, _ = selection.select([path], self.tests, set())
                self.assertIn("ConcordanceGardenPactClientGameTests", chosen)

    # GC-09 unit 6
    def test_amdusias_body_entity_and_canopy_select_the_garden_client_test(self):
        # Concordance garden cohort, GC-09: Amdusias's body, entity, canopy shelter and the canopies are shown by the garden's
        # client class.
        for path in ("src/main/resources/assets/jugcraft/textures/entity/amdusias.png",
                     "src/main/resources/assets/jugcraft/geckolib/models/entity/amdusias.geo.json",
                     "src/main/java/io/github/jimbozoomer/jugcraft/concordance/spirits/AmdusiasEntity.java",
                     "src/main/java/io/github/jimbozoomer/jugcraft/concordance/spirits/CanopyShelter.java",
                     "src/main/java/io/github/jimbozoomer/jugcraft/concordance/garden/Canopies.java"):
            with self.subTest(path=path):
                chosen, _ = selection.select([path], self.tests, set())
                self.assertIn("ConcordanceGardenPactClientGameTests", chosen)


if __name__ == "__main__":
    unittest.main()
