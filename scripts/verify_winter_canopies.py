"""Check the winter canopies players actually receive in a packaged Jugcraft JAR."""

import argparse
import json
from itertools import chain
from pathlib import Path
import zipfile

ROOT = Path(__file__).resolve().parents[1]
ASSETS = "assets/jugcraft/"
MIXINS = "jugcraft.seasons.mixins.json"
RESOLVER = "client.BiomeColorsSeasonMixin"


def _models_for_winter(state):
    return {
        condition: variant for condition, variant in state.get("variants", {}).items()
        if "season=bare" in condition.split(",")
    }


def _path(directory, identifier, suffix):
    namespace, name = identifier.split(":")
    return f"assets/{namespace}/{directory}/{name}{suffix}"


def winter_states(resources):
    directory = resources / ASSETS / "blockstates"
    states = {}
    for path in sorted(chain(directory.glob("*leaves*.json"), directory.glob("*needles*.json"))):
        variants = _models_for_winter(json.loads(path.read_bytes()))
        if variants:
            states[path.relative_to(resources).as_posix()] = variants
    if not states:
        raise ValueError("Winter canopy source blockstates missing")
    return states


def verify_winter_canopies(archive, resources=ROOT / "src/main/resources"):
    def entry(name):
        try:
            return archive.read(name)
        except KeyError as exc:
            raise ValueError(f"Winter canopy JAR entry missing: {name}") from exc

    def source_json(name):
        return json.loads((resources / name).read_bytes())

    # Validate the blockstates and models that select the artwork. Holly has
    # clipped states, aspen uses its green model, and orchard trees have fruit stages.
    models = set()
    for name, expected in winter_states(resources).items():
        if _models_for_winter(json.loads(entry(name))) != expected:
            raise ValueError(f"Winter canopy state mismatch: {name}")
        for variants in expected.values():
            for variant in variants if isinstance(variants, list) else [variants]:
                models.add(variant["model"])

    for model in sorted(models):
        name = _path("models", model, ".json")
        expected = source_json(name)
        if json.loads(entry(name)) != expected:
            raise ValueError(f"Winter canopy model mismatch: {name}")
        texture = _path("textures", expected["textures"]["all"], ".png")
        if entry(texture) != (resources / texture).read_bytes():
            raise ValueError(f"Winter canopy texture mismatch: {texture}")

    metadata = json.loads(entry("fabric.mod.json"))
    active_configs = [
        item if isinstance(item, str) else item["config"]
        for item in metadata.get("mixins", [])
        if isinstance(item, str) or item.get("environment") != "server"
    ]
    if MIXINS not in active_configs:
        raise ValueError(f"Missing seasonal client mixin config: {MIXINS}")
    config = json.loads(entry(MIXINS))
    if RESOLVER not in config.get("client", []):
        raise ValueError("Missing shared seasonal biome color resolver")
    resolver_class = (config["package"] + "." + RESOLVER).replace(".", "/") + ".class"
    entry(resolver_class)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("jar", type=Path)
    args = parser.parse_args()
    with zipfile.ZipFile(args.jar) as archive:
        verify_winter_canopies(archive)
    print("Verified packed winter canopy artwork and seasonal biome resolver.")
