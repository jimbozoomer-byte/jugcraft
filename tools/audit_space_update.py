"""Check newly registered space items in the packaged mod against both server exports."""
import argparse
import json
from pathlib import Path
from zipfile import ZipFile

from audit_lunar_art import inspect_model, models

RESOURCES = Path(__file__).resolve().parents[1] / "src/main/resources"


def audit(previous, current, mod, minecraft, resources=RESOURCES):
    lost = set(previous) - set(current)
    if lost:
        raise ValueError(f"Lost item registrations: {sorted(lost)}")
    added = sorted(k.split(":", 1)[1] for k in set(current) - set(previous) if k.startswith("jugcraft:"))
    if not added:
        raise ValueError("No new Jugcraft items. Check the order of the exports.")
    files = set(mod.namelist())
    if len(files) != len(mod.infolist()):
        raise ValueError("Duplicate entries in the mod jar")
    if bad := mod.testzip():
        raise ValueError(f"Bad ZIP checksum for {bad}")

    def data(path):
        value = json.loads(mod.read(path))
        if value != json.loads((resources / path).read_bytes()):
            raise ValueError(f"Stale packaged data: {path}")
        return value

    names = data("assets/jugcraft/lang/en_us.json")
    states = set()
    refs = set()
    for key in added:
        if not any(names.get(f"{kind}.jugcraft.{key}") for kind in ("item", "block")):
            raise ValueError(f"No English name for {key}")
        paths = [f"assets/jugcraft/items/{key}.json"]
        state = f"assets/jugcraft/blockstates/{key}.json"
        if (resources / state).exists() or state in files:
            states.add(key)
            paths.append(state)
        for path in paths:
            links = {v for v in models(data(path)) if isinstance(v, str)}
            if not links:
                raise ValueError(f"Expected a model in {path}")
            refs.update(links)

    class LocalModels:
        def read(self, path):
            # Compare every inherited local template, including indirect parents.
            raw = mod.read(path)
            if raw != (resources / path).read_bytes():
                raise ValueError(f"Stale packaged model: {path}")
            return raw

    textures = set()
    jars = {"jugcraft": LocalModels(), "minecraft": minecraft}
    for key in sorted(refs):
        textures.update(inspect_model(key, jars))
    for key in sorted(textures):
        path = f"assets/jugcraft/textures/{key}.png"
        image = mod.read(path)
        if not image.startswith(b"\x89PNG\r\n\x1a\n") or image != (resources / path).read_bytes():
            raise ValueError(f"Invalid or stale sprite: {path}")
        meta = path + ".mcmeta"
        if meta in files or (resources / meta).exists():
            data(meta)
    return len(added), len(states), len(refs), len(textures)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    for arg in ("previous_registry", "current_registry", "mod", "minecraft"):
        parser.add_argument(arg, type=Path)
    args = parser.parse_args()
    with ZipFile(args.mod) as mod, ZipFile(args.minecraft) as minecraft:
        counts = audit(json.loads(args.previous_registry.read_bytes()),
                       json.loads(args.current_registry.read_bytes()), mod, minecraft)
    print("ZIP checks passed. Checked %d added items, %d blockstates, %d model references and %d local textures." % counts)
