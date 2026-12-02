"""Resolve the mine lift's surface and mine footprints against the shipped blueprints."""
import base64
from apartment_lobbies import read, write
from town_buildings import fountain
from town_voxels import S

X, Z = 87, 97
BOTTOM = -54


def build():
    town=read("town")
    western=read("western_waterfront")
    raw=base64.b64decode(town["blocks"]); size=town["size"]
    old_mine={(x,y,z):western["palette"][i] for x,y,z,i in western["cells"]
              if abs(x-X)<=2 and abs(z-Z)<=2 and BOTTOM<=y<=4}
    cells=[]
    for y in range(BOTTOM,5):
        for dx in range(-2,3):
            for dz in range(-2,3):
                x,z=X+dx,Z+dz
                edge=max(abs(dx),abs(dz))==2
                corner=abs(dx)==abs(dz)==2
                if y in (0,BOTTOM):
                    target="waxed_cut_copper" if edge else None
                elif BOTTOM<y<BOTTOM+4 or 0<y<4:
                    target="polished_deepslate" if corner else "air"
                elif y==4:
                    target="waxed_weathered_cut_copper" if edge else "air"
                elif edge:
                    target="sea_lantern" if corner and y%6==0 else "polished_deepslate" if corner else "glass"
                else:
                    target="air"
                expected=old_mine.get((x,y,z))
                if expected is None and y>=0:
                    offset=((y-town["y_min"])*size**2+z*size+x)*2
                    i=int.from_bytes(raw[offset:offset+2],"little")
                    expected=town["palette"][i] if i<len(town["palette"]) else "minecraft:air"
                if expected == "keep":
                    expected = None
                state="jugcraft:counterweight_lift" if target is None else "minecraft:"+target
                cells.append([x,y,z,expected,state])
    return {"cells":cells}


def headhouse():
    """The upper works sit beside and above the original lift, so its journal remains reversible."""
    town = read("town")
    raw = base64.b64decode(town["blocks"])
    size = town["size"]
    air = S("air")
    def original(x, y, z):
        offset = ((y - town["y_min"]) * size**2 + z * size + x) * 2
        index = int.from_bytes(raw[offset:offset+2], "little")
        return town["palette"][index] if index < len(town["palette"]) else air

    targets = {}
    def frame(x, y, z, block, **properties):
        pos = X+x, y, Z+z
        if y <= 4 and abs(x) <= 2 and abs(z) <= 2:
            raise ValueError(f"Headframe overlaps original lift at {pos}")
        if original(*pos) != air and y > 0:
            raise ValueError(f"Headframe conflicts with square at {pos}")
        targets[pos] = S(block, **properties)

    # The old patinated collar becomes the cornice. Stone shoes and timber brackets
    # thicken its four piers without taking a block from any of the boarding lanes.
    for side in (-1, 1):
        facing = "east" if side < 0 else "west"
        for z in (-2, 2):
            frame(3*side, 1, z, "chiseled_tuff_bricks")
            frame(3*side, 2, z, "polished_tuff_stairs", facing=facing)
            frame(3*side, 3, z, "dark_oak_stairs", half="top", facing=facing)
        for z in range(-3, 4):
            frame(3*side, 4, z, "waxed_weathered_cut_copper_stairs", facing=facing)
            frame(2*side, 5, z, "waxed_oxidized_cut_copper_stairs", facing=facing)
            frame(side, 6, z, "waxed_weathered_cut_copper_stairs", facing=facing)
        for x in range(-2, 3):
            frame(x, 4, 3*side, "stripped_dark_oak_log", axis="x")
        frame(0, 4, 3*side, "waxed_copper_bulb", lit="true")
        for x in (-2, 2):
            frame(x, 3, 3*side, "lantern", hanging="true")
        for x in (-1, 1):
            frame(x, 0, 3*side, "waxed_chiseled_copper")
    for z in range(-3, 4):
        frame(0, 6, z, "stripped_dark_oak_log", axis="z")
        if abs(z) >= 2:
            frame(0, 7, z, "waxed_cut_copper_slab")

    # The bolted winding drum straddles the ridge on its own A-frames.
    # Reserve its full silhouette above the roof, including the open spokes.
    for x in (-1,0,1):
        for y in (7,8,9):
            for z in (-1,0,1):
                frame(x,y,z,"air")
    frame(0,8,0,"jugcraft:deepstead_winding_gear")

    # Transplant the actual bowl, including its resolved stair states, and group
    # the benches around it. The paving beneath both basins is already solid.
    bowl = {(84+x,y,100+z) for x,y,z in fountain().v.b if y >= 0}
    benches = {(x,1,z) for x in (81,95) for z in (103,104,105)}
    benches.update((x,1,111) for x in (87,88,89))
    fixtures = bowl | benches
    for x,y,z in fixtures:
        targets[x,y,z] = air if y else S("stone_bricks" if (x+z)%3 else "polished_andesite")
    for x,y,z in fixtures:
        dz = 3 if (x,y,z) in benches and z == 111 else 4
        dest = x,y,z+dz
        if y and dest not in fixtures and original(*dest) != air:
            raise ValueError(f"Fountain relocation would overwrite {dest}")
        targets[dest] = original(x,y,z)
    # Concealed pool lights prevent the water sources from freezing on winter nights.
    for dx,dz in ((-2,-2),(-2,2),(2,-2),(2,2)):
        targets[88+dx,0,108+dz] = S("ochre_froglight")
    targets[88,3,108] = S("ochre_froglight")
    # Survey the full crossing and basin rim, including matching cells. An edited
    # rim could otherwise spill water onto the street during the move.
    for x in range(X-2, X+3):
        for z in range(Z+3, Z+7):
            for y in (1,2):
                targets.setdefault((x,y,z),air)
    return {"cells":[[*pos, original(*pos), want] for pos,want in sorted(targets.items())]}


if __name__=="__main__":
    write("deepstead_square_lift",build())
    write("deepstead_square_headhouse",headhouse())
