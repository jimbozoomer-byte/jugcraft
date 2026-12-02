"""Add real canopy resources and a stand-in client mixin to a small packaging fixture."""

import json

from verify_winter_canopies import MIXINS, RESOLVER, ROOT, winter_states


def add_winter_canopies(archive, metadata, replacements=None):
    metadata["mixins"] = [MIXINS]
    package = "io.github.jimbozoomer.jugcraft.mixin"
    entries = {
        MIXINS: json.dumps({"package": package, "client": [RESOLVER]}).encode(),
        (package + "." + RESOLVER).replace(".", "/") + ".class": b"fixture",
    }
    resources = ROOT / "src/main/resources"
    for name, looks in winter_states(resources).items():
        entries[name] = (resources / name).read_bytes()
        for variants in looks.values():
            for variant in variants if isinstance(variants, list) else [variants]:
                namespace, model = variant["model"].split(":")
                model_path = f"assets/{namespace}/models/{model}.json"
                entries[model_path] = (resources / model_path).read_bytes()
                namespace, texture = json.loads(entries[model_path])["textures"]["all"].split(":")
                texture_path = f"assets/{namespace}/textures/{texture}.png"
                entries[texture_path] = (resources / texture_path).read_bytes()
    entries.update(replacements or {})
    for name, data in entries.items():
        if data is not None:
            archive.writestr(name, data)
