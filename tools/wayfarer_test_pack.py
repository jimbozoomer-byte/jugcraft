"""Add the shipped flight destinations to the vanilla flat GameTest preset.

Only install the resulting fixture in a disposable GameTest server. Ordinary saves
load the dimensions through their regular data files. OpenAI Codex (GPT-6).
"""
import argparse
import json
from zipfile import ZipFile, ZIP_DEFLATED


def make(vanilla, mod, output):
    key = "data/minecraft/worldgen/world_preset/flat_all_dimensions.json"
    with ZipFile(vanilla) as base, ZipFile(mod) as game:
        preset = json.loads(base.read(key))
        for name in ("orbit", "moon", "mars", "asteroid_belt", "venus"):
            preset["dimensions"]["jugcraft:"+name] = json.loads(game.read("data/jugcraft/dimension/"+name+".json"))
    with ZipFile(output, "x", ZIP_DEFLATED) as fixture:
        fixture.writestr("fabric.mod.json", json.dumps(dict(schemaVersion=1, id="wayfarer-test-worlds",
                                                          version="1.0", environment="server")))
        fixture.writestr(key, json.dumps(preset))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("minecraft-jar", "mod", "output"):
        parser.add_argument("--"+name, required=True)
    args = parser.parse_args()
    make(args.minecraft_jar, args.mod, args.output)
