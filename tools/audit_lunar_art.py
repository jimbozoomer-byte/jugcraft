"""Trace the blocks sampled by LunarGroveGameTests through both packaged jars."""
import argparse
import json
import re
from zipfile import ZipFile


def sampled(lines):
    sites = {(town, area) for town in ("BELL", "MILK", "GATE")
             for area in ("court", "archive", "district")}
    blocks = set()
    pending = set()
    for line in lines:
        if match := re.search(r"Local art \[([a-z0-9_, /]+)\]", line):
            pending = set(match[1].split(", "))
        if match := re.search(r"Lunar palette (\w+) (\w+) local types=(\d+) Earth=(.*)", line):
            town, area, count, earth = match.groups()
            if earth.strip() != "{}" or not pending or len(pending) != int(count):
                raise ValueError(f"Bad or missing sample for {town} {area}. Enable -Djugcraft.auditLunarModels=true")
            sites.discard((town, area))
            blocks.update(pending)
            pending.clear()
    if sites:
        raise ValueError(f"Missing Moon samples {sorted(sites)}")
    return blocks


def models(node):
    if isinstance(node, list):
        for child in node:
            yield from models(child)
    elif isinstance(node, dict):
        if "model" in node:
            yield node["model"]
        for child in node.values():
            yield from models(child)


def resolve(value, slots):
    seen = set()
    while True:
        # Glass can bind a slot to an object with a sprite and render flags.
        # Resolve that form at every hop, including inherited aliases.
        if isinstance(value, dict):
            value = value.get("sprite")
        if not isinstance(value, str) or not value:
            raise ValueError(f"Invalid texture binding {value!r}")
        if not value.startswith("#"):
            break
        if value in seen or value[1:] not in slots:
            raise ValueError(f"Unresolved or circular texture {value}")
        seen.add(value)
        value = slots[value[1:]]
    if not value.startswith("jugcraft:"):
        raise ValueError(f"Foreign texture {value}")
    return value.split(":", 1)[1]


def inspect_model(key, jars):
    # Vanilla geometry templates are fine. Resolve each inherited face using
    # the most specific child bindings, including renamed texture variables.
    slots = {}
    elements = None
    chain = set()
    while key:
        ns, path = key.split(":", 1) if ":" in key else ("minecraft", key)
        if ns == "minecraft" and path.startswith("builtin/"):
            break
        if key in chain:
            raise ValueError(f"Circular parent {key}")
        chain.add(key)
        model = json.loads(jars[ns].read(f"assets/{ns}/models/{path}.json"))
        slots = model.get("textures", {}) | slots
        if elements is None:
            elements = model.get("elements")
        key = model.get("parent")
    refs = list(slots.values())
    for element in elements or []:
        refs.extend(face["texture"] for face in element.get("faces", {}).values())
    return {resolve(ref, slots) for ref in refs}


def audit(blocks, mod, minecraft):
    checked = set()
    textures = set()
    for block in sorted(blocks):
        state = json.loads(mod.read(f"assets/jugcraft/blockstates/{block}.json"))
        variants = set(models(state))
        if not variants:
            raise ValueError(f"No models for {block}")
        for key in sorted(variants - checked):
            try:
                paths = inspect_model(key, {"minecraft": minecraft, "jugcraft": mod})
                for path in paths - textures:
                    with mod.open(f"assets/jugcraft/textures/{path}.png") as image:
                        if image.read(8) != b"\x89PNG\r\n\x1a\n":
                            raise ValueError(f"Invalid PNG {path}")
            except (KeyError, ValueError) as error:
                raise ValueError(f"{block} via {key} — {error}") from error
            checked.add(key)
            textures.update(paths)
    return len(checked), len(textures)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("log")
    parser.add_argument("mod")
    parser.add_argument("minecraft")
    args = parser.parse_args()
    with open(args.log, encoding="utf8", errors="replace") as log:
        blocks = sampled(log)
    with ZipFile(args.mod) as mod, ZipFile(args.minecraft) as minecraft:
        count, textures = audit(blocks, mod, minecraft)
    print(f"Nine samples, {len(blocks)} blocks, {count} model references, {textures} local textures")
