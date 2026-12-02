"""Exact-state salon furnishings and the Ribbon Stall in the old city square."""
import base64
from array import array
import sys

from apartment_lobbies import changes, read, write
from town_voxels import S, Voxels


def western():
    v=Voxels()
    # The runner leads from the north door to the sewing counter.
    v.box(-61,-11,113,-57,-11,125,S("red_carpet"))
    v.box(-65,-11,126,-54,-11,126,S("polished_blackstone"))
    v.box(-65,-10,126,-54,-10,126,S("dark_oak_slab",type="bottom"))
    for x in (-64,-55):
        v.set(x,-10,126,S("loom",facing="north"))
    for x in (-66,-53):
        v.set(x,-11,126,S("chiseled_polished_blackstone"))
        v.set(x,-10,126,S("lantern"))
    swatches=[("red","white"),("brown","orange"),("green","lime"),("blue","light_blue"),("black","gray")]
    for x,inside in ((-69,1),(-49,-1)):
        for i,(fabric,edge) in enumerate(swatches):
            z=115+i*3
            v.box(x,-11,z,x,-11,z+1,S("dark_oak_planks"))
            v.set(x,-10,z,S(fabric+"_wool"))
            v.set(x,-10,z+1,S(edge+"_wool"))
            v.box(x,-9,z,x,-9,z+1,S("dark_oak_slab",type="bottom"))
            v.set(x+inside,-11,z,S(fabric+"_carpet"))
    # Copper-framed fitting mirror, flanking benches and pendant lighting.
    for x in (-65,-54):
        v.box(x,-11,131,x,-8,131,S("waxed_cut_copper"))
    v.box(-63,-11,131,-56,-8,131,S("dark_oak_planks"))
    v.box(-62,-10,131,-57,-9,131,S("sea_lantern"))
    v.box(-62,-10,130,-57,-9,130,S("light_blue_stained_glass_pane",east=True,west=True))
    for x,facing in ((-64,"east"),(-54,"west")):
        v.box(x,-11,121,x,-11,123,S("dark_oak_stairs",facing=facing))
        v.set(x,-8,121,S("lantern",hanging=True))
        v.set(x,-7,121,S("iron_chain",axis="y"))
    base=read("western_waterfront")
    before={(x,y,z):base["palette"][i] for x,y,z,i in base["cells"] if (x,y,z) in v.b}
    assert before.keys()==v.b.keys()
    assert all(-72<x<-46 and 111<z<133 for x,y,z in before)
    return {"changes":changes(v.b,before.__getitem__)}


def square():
    """The new stall faces the main street from the square's clear north-east corner."""
    v=Voxels()
    # Tuck the western front support under the overhang, clear of the harvest feast.
    for x, z in ((103, 91), (104, 92), (108, 90), (108, 92)):
        v.box(x, 1, z, x, 3, z, S("stripped_dark_oak_log", axis="y"))
    for x in range(103,110):
        colour=("red","white","green","white")[(x-103)%4]
        v.box(x,4,89,x,4,92,S(colour+"_wool"))
        v.set(x,3,93,S(colour+"_carpet"))
        v.set(x,2,93,S("spruce_slab",type="top"))
    v.box(105,1,92,107,1,92,S("dark_oak_slab",type="top"))
    v.set(106,1,92,S("loom",facing="south"))
    v.set(108,2,91,S("lantern",hanging=True))
    v.set(108,3,91,S("iron_chain",axis="y"))
    v.set(104,1,91,S("red_wool"))
    v.set(104,2,91,S("white_carpet"))
    return v.b


def add_to_blueprint(data):
    palette=data["palette"]
    size=data["size"]
    cells=array("H")
    cells.frombytes(base64.b64decode(data["blocks"]))
    if sys.byteorder=="big":
        cells.byteswap()
    for (x,y,z),state in square().items():
        index=((y-data["y_min"])*size+z)*size+x
        if palette[cells[index]]!="minecraft:air":
            raise ValueError(f"Occupied stall cell at {(x,y,z)}")
        if state not in palette:
            palette.append(state)
        cells[index]=palette.index(state)
    if sys.byteorder=="big":
        cells.byteswap()
    data["blocks"]=base64.b64encode(cells.tobytes()).decode()
    data["spots"].append({"role":"shopkeeper","job":"shopkeeper","shop":"square_haberdasher","skin":"shopkeeper_brown",
            "name":"Thea · Ribbon Merchant","pos":[106,1,91],"work":[106,1,91],"work_look":[106,2,94]})


if __name__=="__main__":
    write("western_wardrobe",western())