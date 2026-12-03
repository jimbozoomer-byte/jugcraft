"""Two furnished stalls opening onto a north-facing veranda, anchored at floor level."""
from pathlib import Path

from lair_layout import template, write

SIZE = (17, 10, 13)
DEST = Path(__file__).resolve().parents[1] / "src/main/resources/data/jugcraft/structure/holiday/reindeer_livery.nbt"


def livery():
    cells, labels = {}, {}

    def put(x, y, z, name, **properties):
        if not all(0 <= v < edge for v, edge in zip((x, y, z), SIZE)):
            raise ValueError((x, y, z))
        block = name if ":" in name else "minecraft:" + name
        cells[x, y, z] = block, tuple(sorted((k, str(v).lower()) for k, v in properties.items()))

    def plaque(x, y, z, words):
        put(x, y, z, "jugcraft:brass_stall_nameplate", facing="north")
        labels[x, y, z] = words

    for x in range(1, 16):
        for z in range(12):
            material = "spruce_planks"
            if z <= 1 or x in (1, 15) or z == 11:
                material = "stone_bricks" if (x + z) % 5 else "andesite"
            elif z >= 6 and x != 8:
                material = "hay_block"
            put(x, 0, z, material)

    # Paired lights in the back and side walls bring daylight into both straw-lined stalls.
    for x in (1, 15):
        for z in range(2, 12):
            for y in range(1, 5):
                if z in (2, 6, 11):
                    put(x, y, z, "stripped_dark_oak_log")
                elif z in (8, 9) and y in (2, 3):
                    put(x, y, z, "glass_pane", north=True, south=True)
                elif z in (3, 4) and y == 3:
                    put(x, y, z, "spruce_fence")
                else:
                    put(x, y, z, "spruce_planks" if y > 1 else "dark_oak_planks")
    for x in range(2, 15):
        for y in range(1, 5):
            if x in (4, 5, 11, 12) and y in (2, 3):
                put(x, y, 11, "glass_pane", east=True, west=True)
            else:
                put(x, y, 11, "stripped_dark_oak_log" if x == 8 else "spruce_planks")

    # Twin gates in each bay let a wide mount pass. The front aisle runs across both bays.
    for z in range(5, 11):
        put(8, 1, z, "spruce_planks")
        put(8, 2, z, "stripped_spruce_log" if z in (5, 10) else "spruce_fence")
    for x in range(2, 15):
        if x in (4, 5, 11, 12):
            put(x, 1, 5, "jugcraft:antler_stall_gate", facing="north", open=False)
        elif x in (3, 6, 10, 13):
            put(x, 1, 5, "stripped_spruce_log")
            put(x, 2, 5, "stripped_spruce_log")
        elif x != 8:
            put(x, 1, 5, "spruce_fence")
    plaque(3, 2, 4, "Juniper")
    plaque(13, 2, 4, "Bramble")
    for x in (6, 10):
        put(x, 2, 4, "jugcraft:stable_harness_hook", facing="north", occupied=x == 6)
        put(x, 1, 8, "jugcraft:reindeer_feed_bin", facing="north", level=2)
    for x in range(7, 10):
        for z in (2, 3):
            put(x, 1, z, "jugcraft:red_drivers_rug")

    for x in (1, 8, 15):
        for y in range(1, 5):
            put(x, y, 1, "stripped_dark_oak_log")
    for z in (1, 5, 11):
        for x in range(1, 16):
            put(x, 4, z, "stripped_spruce_log", axis="x")
    plaque(8, 3, 0, "Reindeer Livery")
    for x in (3, 13):
        put(x, 3, 1, "lantern", hanging=True)
    for x in (5, 11):
        put(x, 3, 7, "lantern", hanging=True)
        for y in range(4, 7):
            put(x, y, 7, "iron_chain", axis="y")

    # Open vents in the green gables and snow-capped slate courses beneath the raised ridge.
    for z in range(13):
        rise = min(z, 12 - z)
        roof = 5 + rise // 2
        for x in range(17):
            if z == 6 or rise % 2 == 1:
                put(x, roof, z, "deepslate_tiles")
                if z == 6 or (x + z) % 6:
                    put(x, roof + 1, z, "snow", layers=2 if z == 6 else 1)
            else:
                put(x, roof, z, "deepslate_tile_stairs", facing="south" if z < 6 else "north")
        for end in (1, 15):
            for y in range(5, roof):
                material = "green_terracotta"
                if z == 6:
                    material = "stripped_spruce_log"
                elif z in (5, 7) and y == 6:
                    material = "spruce_fence"
                put(end, y, z, material)

    # A little hayloft faces the approach. The projecting copper roof drains to either side.
    for x in range(6, 11):
        eave = 6 + min(x - 5, 11 - x)
        for z in range(1, 5):
            if z == 2 or x in (6, 10):
                for y in range(6, eave):
                    put(x, y, z, "stripped_spruce_log" if x in (6, 10) else "red_terracotta")
    put(8, 7, 2, "spruce_trapdoor", facing="north", half="bottom", open=True)
    put(8, 6, 2, "stripped_spruce_log", axis="x")
    for x in range(5, 12):
        eave = 6 + min(x - 5, 11 - x)
        for z in range(1, 5):
            if x == 8:
                put(x, eave, z, "waxed_weathered_cut_copper_slab")
            else:
                put(x, eave, z, "waxed_weathered_cut_copper_stairs", facing="east" if x < 8 else "west")
    for start in (2, 10):
        for x in range(start, start + 5):
            put(x, 4, 0, "jugcraft:evergreen_light_swag", facing="north", left=x > start, right=x < start + 4)
    for x in (2, 7, 9, 14):
        put(x, 3, 1, "spruce_stairs", facing="west" if x in (2, 9) else "east", half="top")

    result = template(cells, SIZE)
    for entry in result["blocks"]:
        words = labels.get(tuple(entry["pos"]))
        if words:
            entry["nbt"] = {"id": "jugcraft:brass_stall_nameplate", "words": words}
    return result


if __name__ == "__main__":
    write(DEST, livery())

