"""Build reversible apartment changes from the two shipped, immutable town blueprints."""
import base64
import gzip
import json
from pathlib import Path
from town_voxels import S, Voxels

TOWN = Path(__file__).resolve().parents[1] / "src/main/resources/data/jugcraft/town"
STOOL = "peepo_companion:wooden_stool"


def read(name):
    return json.loads(gzip.decompress((TOWN / (name + ".json.gz")).read_bytes()))


def write(name, value):
    data = json.dumps(value, separators=(",", ":")).encode()
    packed = bytearray(gzip.compress(data, mtime=0))
    packed[9] = 255
    (TOWN / (name + ".json.gz")).write_bytes(packed)


def changes(targets, baseline):
    return [[*pos, baseline(pos), state] for pos, state in sorted(targets.items()) if baseline(pos) != state]


def western():
    # Local coordinates before the court is rotated to face its approach.
    v = Voxels()
    for x in (13, 19):
        for z in (6, 17, 28):
            v.box(x,1,z,x,3,z+3,S("air"))
    for x, hinge in ((15,"right"),(16,"left")):
        for dy, half in ((1,"lower"),(2,"upper")):
            v.set(x,dy,0,S("spruce_door",facing="north",hinge=hinge,half=half,open=False))
    # The managers' permanent posts fall at local (12,1,7). The aisle wraps both ends.
    v.set(12,1,7,STOOL)
    v.box(10,1,5,12,1,5,S("polished_andesite"))
    v.box(10,2,5,11,2,5,S("dark_oak_slab"))
    v.set(12,2,5,S("lantern"))
    for x in (5, 22):
        for z in (15, 19):
            v.set(x,1,z,STOOL)
        v.set(x,1,17,S("jugcraft:crafted_oak_table"))
        v.set(x,2,17,S("flower_pot"))
    for x,block in ((22,"crafting_table"),(24,"cartography_table"),(26,"ender_chest")):
        v.set(x,1,6,S(block))
    for x in (12, 20):
        v.set(x,1,-1,S("polished_andesite"))
        v.set(x,2,-1,S("lantern"))
    targets=Voxels()
    for storeys,(x,y,z) in zip((8,7,6),((-182,-48,28),(-129,-30,25),(-74,-12,45))):
        targets.paste(v,x,y,z,turns=2,origin_size=(31,37))
        for floor in range(storeys+1):
            targets.set(x+12,y+5*floor,z+14,"jugcraft:counterweight_lift")
            if floor<storeys:
                targets.set(x+12,y+5*floor+1,z+14,S("air"))
    base=read("western_waterfront")
    need=targets.b
    original={(x,y,z):base["palette"][i] for x,y,z,i in base["cells"] if (x,y,z) in need}
    assert original.keys()==need.keys()
    return {"changes":changes(need,original.__getitem__)}


def inner():
    # The existing South Square Inn has a public ground-floor innkeeper. Its three
    # timber-jettied upper storeys are reached from the existing lift at (86,124).
    town=read("town")
    blocks=base64.b64decode(town["blocks"])
    size=town["size"]
    plan=read("old_town_upper_floors")
    upper={}
    for stage in ("houses","jetties"):
        for house in plan[stage]:
            if house["id"].startswith("south_square_inn"):
                upper.update({(x,y,z):plan["palette"][i] for x,y,z,i in house["cells"]})
    def baseline(pos):
        if pos in upper:
            return upper[pos]
        x,y,z=pos; offset=((y-town["y_min"])*size**2+z*size+x)*2
        index=int.from_bytes(blocks[offset:offset+2],"little")
        return town["palette"][index] if index<len(town["palette"]) else S("air")
    v=Voxels()
    # Keep Bettany's inn counter, street entrance, evening gathering and lift free.
    v.set(90,1,118,STOOL)
    # The furnished inn has a spruce dining table immediately east of the manager.
    v.set(90,1,119,S("lectern",facing="south"))
    v.set(90,1,117,S("crafting_table"))
    v.set(87,1,117,S("ender_chest",facing="south"))
    rooms=[]
    for label, y, wall, right, north, south in (
            ("room",21,88,94,116,125),("suite",26,87,95,116,125),
            ("penthouse",31,87,95,115,126)):
        # The public gallery and the lift stay outside the lease, including its doorway.
        v.box(wall,y,north,wall,y+3,south,S("pale_oak_planks"))
        for dy,half in ((0,"lower"),(1,"upper")):
            v.set(wall,y+dy,121,S("dark_oak_door",facing="east",half=half))
        v.set(right-1,y,north+1,S("red_bed",part="foot",facing="south"))
        v.set(right-1,y,north+2,S("red_bed",part="head",facing="south"))
        rooms.append({"id":"inner_1_"+label,"bounds":[wall+1,y,north,right,y+3,south],"door":[wall,y,121]})
    return {"rooms":rooms,"changes":changes(v.b,baseline)}


if __name__ == "__main__":
    write("western_apartment_lobbies",western())
    write("inner_apartments",inner())
