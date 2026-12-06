"""Buildable Christmas cottage facades, floors and fittings, drawn in the vanilla block model format."""
import json
from pathlib import Path

from cottage_textures import draw_all
from diagonal_connections import diagonal_parts, turned
from model_writer import FACING_Y, element, finish_elements
from tower import stairs_blockstate

ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/jugcraft"
MODEL = "jugcraft:block/cottage_"
SIMPLE_WALLS = ("blush_beadboard", "winter_rose_wallpaper", "ivory_wainscot", "ribbon_frieze")
FLOORS = ("checkerboard_tile", "pearl_mosaic", "bow_parquet")


def ref(name, angle=0):
    data = {"model": MODEL + name}
    if angle % 360:
        data["y"] = angle % 360
    return data


def custom(materials, elements):
    return {"parent":"minecraft:block/block", "textures":{"particle":MODEL+materials[0],
            **{name:MODEL+name for name in materials}}, "elements":elements}


def box(start, end, texture):
    return element(start, end, texture)


def fascia():
    parts=[box((0,14,13),(16,16,16),"ivory_enamel"),
           box((0,13.5,13.6),(16,14,16),"brushed_brass")]
    lace=box((0,10,14.2),(16,13.5,15.0),"ivory_enamel")
    for side in ("north","south"):
        lace["faces"][side]={"texture":"#lace_fascia", "uv":[0,1.5,16,6]}
    # Give the lace openings clear air behind them on every horizontal face.
    for side in ("east","west","down","up"):
        lace["faces"][side]={"texture":"#lace_fascia","uv":[6,7,7,8]}
    return custom(["ivory_enamel","brushed_brass","lace_fascia"],parts+[lace])


def column():
    segments = [(3,0,13,1,"ivory_enamel"), (3.5,1,12.5,2,"brushed_brass"),
                (4,2,12,14,"fluted_column"), (3.5,14,12.5,15,"brushed_brass"),
                (3,15,13,16,"ivory_enamel")]
    return custom(["fluted_column","ivory_enamel","brushed_brass"],
                  [box((a,low,a),(b,high,b),tex) for a,low,b,high,tex in segments])


def railing_post():
    return [box((6.4,0,6.4),(9.6,12.8,9.6),"iron"),
            box((6,12.8,6),(10,13.8,10),"brushed_brass"),
            box((6.4,13.8,6.4),(9.6,15,9.6),"iron"),
            box((7,15,7),(9,16,9),"brushed_brass")]


def railing_side():
    parts=[box((7.2,3,0),(8.8,4.3,6.4),"iron"),box((7.05,11.5,0),(8.95,12.8,6.4),"iron")]
    panel=box((7.65,4.3,0),(8.35,11.5,6.4),"bow_railing")
    # U=0 is the seam with the neighboring fence piece at Z=0, on both sides.
    panel["faces"]["west"]={"texture":"#bow_railing","uv":[0,0,16,16]}
    panel["faces"]["east"]={"texture":"#bow_railing","uv":[16,0,0,16]}
    for face in ("up","down","north","south"):
        panel["faces"][face]={"texture":"#bow_railing","uv":[12,0,13,1]}
    return parts+[panel]


def door_states():
    variants={}
    for facing, closed_angle in (("east",0),("south",90),("west",180),("north",270)):
        for half, part in (("lower","bottom"),("upper","top")):
            for hinge in ("left","right"):
                for opened in (False,True):
                    model="ribbon_door_"+part+"_"+hinge+("_open" if opened else "")
                    angle=closed_angle
                    if opened:
                        angle += 90 if hinge=="left" else -90
                    key=f"facing={facing},half={half},hinge={hinge},open={str(opened).lower()}"
                    variants[key]=ref(model,angle)
    return {"variants":variants}


def models(write, assets):
    def model(name, data):
        write(assets/f"models/block/cottage_{name}.json", data)

    def state(name, states=None, held=None):
        write(assets/f"blockstates/cottage_{name}.json", states or {"variants":{"":ref(name)}})
        write(assets/f"items/cottage_{name}.json", {"model":{"type":"minecraft:model","model":held or MODEL+name}})

    for name in SIMPLE_WALLS:
        model(name,{"parent":"minecraft:block/cube_column","textures":{"side":MODEL+name,"end":MODEL+"ivory_enamel"}})
        state(name)
    for name in FLOORS:
        edge="cedar" if name=="bow_parquet" else "ivory_enamel"
        model(name,{"parent":"minecraft:block/cube_bottom_top",
                    "textures":{"side":MODEL+edge,"bottom":MODEL+edge,"top":MODEL+name}})
        state(name)

    roofing={"side":MODEL+"cranberry_shingles","top":MODEL+"cranberry_shingles","bottom":MODEL+"cedar"}
    model("cranberry_shingles",{"parent":"minecraft:block/cube_bottom_top","textures":roofing})
    state("cranberry_shingles")
    for name, parent in (("cranberry_stairs","stairs"),("cranberry_stairs_inner","inner_stairs"),
                         ("cranberry_stairs_outer","outer_stairs"),("cranberry_slab","slab"),
                         ("cranberry_slab_top","slab_top")):
        model(name,{"parent":"minecraft:block/"+parent,"textures":roofing})
    state("cranberry_stairs", stairs_blockstate(MODEL+"cranberry_stairs"))
    state("cranberry_slab", {"variants":{"type=bottom":ref("cranberry_slab"),"type=top":ref("cranberry_slab_top"),
                                         "type=double":ref("cranberry_shingles")}})

    model("lace_fascia",fascia())
    state("lace_fascia",{"variants":{"facing="+side:ref("lace_fascia",angle) for side,angle in FACING_Y.items()}})
    model("fluted_column",column())
    vertical=ref("fluted_column")
    state("fluted_column",{"variants":{"axis=y":vertical,"axis=x":{**vertical,"x":90,"y":90},
                                        "axis=z":{**vertical,"x":90}}})

    materials=["iron","brushed_brass","bow_railing"]
    model("bow_railing_post",custom(materials,railing_post()))
    model("bow_railing_side",custom(materials,railing_side()))
    pieces=[{"apply":ref("bow_railing_post")}]
    for side,angle in FACING_Y.items():
        pieces.append({"when":{side:"true"},"apply":ref("bow_railing_side",angle)})
    # A transverse cross-section of the actual railing reads in the inventory at small GUI scales.
    display_model=custom(materials,railing_post()+railing_side())
    display_model["display"]={"gui":{"rotation":[30,-125,0],"scale":[0.95,0.95,0.95]}}
    model("bow_railing_inventory",display_model)
    arm = "jugcraft:block/diagonal/cottage_bow_railing"
    side = railing_side()
    finish_elements(side)
    write(assets/"models/block/diagonal/cottage_bow_railing.json",
          {"parent":MODEL+"bow_railing_side","elements":turned(side)})
    state("bow_railing",{"multipart":pieces + diagonal_parts(arm)}, MODEL+"bow_railing_inventory")

    model("rose_casement",{"parent":"minecraft:block/cube_column",
                            "textures":{"side":MODEL+"rose_casement","end":MODEL+"ivory_enamel"}})
    state("rose_casement")

    for part in ("bottom","top"):
        for hinge in ("left","right"):
            for opened in ("","_open"):
                suffix=part+"_"+hinge+opened
                model("ribbon_door_"+suffix,{"parent":"minecraft:block/door_"+suffix,
                      "textures":{"bottom":MODEL+"ribbon_door_bottom","top":MODEL+"ribbon_door_top"}})
    write(assets/"models/item/cottage_ribbon_door.json",{"parent":"minecraft:item/generated",
          "textures":{"layer0":"jugcraft:item/cottage_ribbon_door"}})
    state("ribbon_door",door_states(),"jugcraft:item/cottage_ribbon_door")


def generate():
    # Matches the shared model writer's geometry finishing and formatting.
    def write(path, data):
        if "elements" in data:
            finish_elements(data["elements"])
        path.parent.mkdir(parents=True,exist_ok=True)
        path.write_text(json.dumps(data,indent=2)+"\n",encoding="utf-8")

    def save(image, category, name):
        path=ASSETS/f"textures/{category}/{name}.png"
        path.parent.mkdir(parents=True,exist_ok=True)
        image.save(path,optimize=True)

    models(write,ASSETS)
    draw_all(save)


if __name__ == "__main__":
    generate()

