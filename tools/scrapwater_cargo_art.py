"""Original Missing Cargo counter artwork. Coordinates are in sixteenths of a block, front north."""
import json
from pathlib import Path

from PIL import Image, ImageDraw

from asset_png import save_rgba
from model_writer import element, finish_elements, scaled_elements, split_model, texture_names, unpack

ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/jugcraft"
PREFIX = "jugcraft:block/scrapwater_cargo/"
IRONWORKS = "jugcraft:block/goblin_ironworks/"
EXISTING = {"iron": IRONWORKS + "iron", "red": IRONWORKS + "red_oxide", "steel": IRONWORKS + "steel",
            "pile_wood": "minecraft:block/stripped_dark_oak_log", "pile_end": "minecraft:block/stripped_dark_oak_log_top"}
FACING = {"north": 0, "east": 90, "south": 180, "west": 270}
OUTPUTS = set()


def write(relative, data):
    path = ASSETS / (relative + ".json")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, separators=(",", ":")) + "\n", encoding="utf-8")
    OUTPUTS.add(path)


def paint(name, image):
    path = ASSETS / f"textures/block/scrapwater_cargo/{name}.png"
    save_rgba(image, path)
    OUTPUTS.add(path)


def boards(palette):
    """Four narrow staves. Long stepped grain and a knot break up the saw marks."""
    dark, seam, base, light, pale = palette
    im = Image.new("RGB", (16, 16), base)
    d = ImageDraw.Draw(im)
    for x in (0, 5, 11):
        d.line((x, 0, x, 15), fill=seam)
        d.line((x+1, 0, x+1, 15), fill=light)
    d.line([(3,1),(3,5),(4,6),(4,9)], fill=seam)
    d.line([(8,11),(7,12),(7,14),(8,15)], fill=seam)
    d.line((8,12,8,13), fill=dark)
    d.line((9,11,9,14), fill=pale)
    d.line([(14,4),(13,5),(13,7)], fill=light)
    d.line((2,10,2,14), fill=light)
    return im


def metal(base, light, dark):
    im = Image.new("RGB", (16,16), base)
    d = ImageDraw.Draw(im)
    d.line((2,2,7,2), fill=light)
    d.line((10,9,13,9), fill=dark)
    d.line((4,12,5,11), fill=dark)
    return im


def casting():
    oak = boards(("#51301f","#714126","#925d33","#ad7944","#c69152"))
    pale = boards(("#68533c","#947b57","#b59e74","#c5af80","#ddc698"))
    tar = boards(("#352a24","#47352a","#604432","#77543c","#8a6548"))
    for name, im in (("oak",oak),("tar",tar),("pale",pale)):
        paint(name,im)
        paint(name+"_cross", im.transpose(Image.Transpose.ROTATE_90))
    aged = pale.copy()
    pen = ImageDraw.Draw(aged)
    for x,y,w in ((0,13,4),(5,15,5),(9,13,3),(12,14,4),(1,10,2)):
        pen.rectangle((x,y,x+w,15), fill="#78815a")
        pen.line((x,y,x+w-1,y), fill="#a3a378")
    paint("tidemark",aged)
    brass = metal("#b88839","#d4a955","#967132")
    paint("brass", brass)
    hoop = metal("#4c4940","#666358","#3f3a33")
    pen = ImageDraw.Draw(hoop)
    for x,y in ((3,4),(11,12)):
        pen.rectangle((x,y,x+1,y+1),fill="#39352f")
        pen.point((x,y),fill="#9e8d72")
    paint("hoop",hoop)
    rope = Image.new("RGB",(16,16),"#a08152")
    pen=ImageDraw.Draw(rope)
    for x in range(-20,19,4):
        pen.line((x,0,x+16,16),fill="#71593b")
        pen.line((x+1,0,x+17,16),fill="#d5b47b")
    paint("rope",rope)

    # The brass tag is drawn as a whole on a small physical plate. The second plate
    # carries a red cancellation stroke above a fresh impression of the same number.
    digits = {"1": ("01","11","01","01","11"), "7": ("111","001","010","010","010")}
    def number(d, x, y, ink):
        for digit in "17":
            rows = digits[digit]
            for j,row in enumerate(rows):
                for i,cell in enumerate(row):
                    if cell == "1":
                        d.point((x+i,y+j),fill=ink)
            x += len(rows[0])+1
    for corrected in (False,True):
        tag = brass.copy()
        d = ImageDraw.Draw(tag)
        d.rectangle((0,0,15,15),outline="#785a2d")
        d.line((1,1,14,1),fill="#e3bd6b")
        for x in (2,13):
            d.point((x,3), fill="#503f29")
        if corrected:
            number(d,5,2,"#624628")
            d.line((3,7,11,2),fill="#a33d29",width=2)
            number(d,5,9,"#483326")
        else:
            number(d,5,6,"#493826")
        paint("claim_corrected" if corrected else "claim",tag)
    key = tar.transpose(Image.Transpose.ROTATE_90)
    d=ImageDraw.Draw(key)
    d.rectangle((0,0,15,15),outline="#856439")
    d.rectangle((2,4,7,9), fill="#daa84e")
    d.rectangle((4,6,5,7),fill="#684630")
    d.rectangle((7,6,13,7), fill="#e4b65a")
    d.rectangle((10,8,11,10),fill="#bf8a3a")
    d.rectangle((13,8,14,9),fill="#bf8a3a")
    for x,y in ((1,1),(14,1),(1,14),(14,14)):
        d.point((x,y),fill="#e0b36d")
    paint("key_face",key)
    turnip=oak.copy()
    d=ImageDraw.Draw(turnip)
    d.polygon(((4,7),(11,7),(10,10),(8,12),(6,11)),fill="#e3cf88")
    d.line([(8,7),(9,4),(12,4)],fill="#93a96a",width=2)
    d.line([(7,7),(6,5),(4,4)],fill="#adc17c",width=2)
    d.point((8,13),fill="#e3cf88")
    paint("turnip",turnip)

    for name, colors in (("amber",("#b86824","#db8b2f","#f5b848","#ffe09b")),
                         ("bottle",("#536946","#71914c","#9bb65b","#d1d989")),
                         ("seam",("#628549","#85aa50","#aac859","#d0dc7c"))):
        deep, mid, lit, highlight=colors
        im=Image.new("RGB",(16,16),mid)
        d=ImageDraw.Draw(im)
        d.polygon(((0,0),(15,0),(15,3),(8,8)),fill=deep)
        d.polygon(((0,12),(7,6),(13,14),(12,15),(0,15)),fill=lit)
        d.line([(3,14),(6,11),(8,11)],fill=highlight,width=2)
        paint(name,im)


def box(mesh, x,y,z, X,Y,Z, mat, rotation=None):
    part=([x,y,z],[X,Y,Z],mat)
    mesh.append((*part, {"rotation": rotation}) if rotation else part)


def timber_end():
    return {"*":"oak_cross","north":"oak","south":"oak","up":"oak","down":"oak"}


def tun():
    mesh=[]
    # Independent cradle sills and cheek blocks leave air below the belly.
    for z in (5,23):
        box(mesh,1,0,z,31,2.0,z+4,"tar_cross")
        for x in (2,23):
            box(mesh,x,2,z+.15,x+7,4.5,z+3.85,"oak_cross")
            box(mesh,x+1,4.5,z+.22,x+6,6.45,z+3.78,"oak_cross")
            box(mesh,x+1.75,6.45,z+.32,x+5,7.85,z+3.68,"tar_cross")

    # A stepped arc is authored in whole pixel units, so the silhouette and hoops stay
    # continuous when split between the eight block models. Hoop ends are rings; at
    # each end their open centres expose the recessed staves.
    rows=[(3,4,11),(4,5,9),(5,7,7),(7,9,5),(9,11,4),(11,14,3),(14,21,2),
          (21,24,3),(24,26,4),(26,28,5),(28,30,7),(30,31,9),(31,32,12)]
    for low,high,edge in rows:
        box(mesh,edge+.28,low,3.1,32-edge-.28,high,28.9,timber_end())
        for z in (2.5,27.2):
            radial = .7
            box(mesh,edge-radial,low,z,edge+1.4,high,z+2.3,"hoop")
            box(mesh,32-edge-1.4,low,z,32-edge+radial,high,z+2.3,"hoop")
        # Across the full middle of the barrel a broad strap is visible on its sides.
        for x in (edge-.60,32-edge-.45):
            box(mesh,x,low,14.6,x+1.05,high,17.3,"hoop")
    # Top/bottom lands and intermediate flanks make a full ring from either end.
    for z in (2.5,27.2):
        for low,high,x in ((3,4,10.3),(4,5,8.3),(30,31,8.3),(31,32,11.3)):
            box(mesh,x,low,z,32-x,high,z+2.3,"hoop")
    box(mesh,11.25,31.55,14.58,20.75,32,17.32,"hoop")
    # A battered red repair strap occupies just the left side of the forward hoop.
    for y0,y1,x in ((13,20.5,1.15),(21,23.5,2.15),(24,25.5,3.15)):
        box(mesh,x,y0,2.34,x+2.12,y1,4.62,"red")
    for x,y in ((2,16),(2.8,22),(4,25),(28.65,17)):
        box(mesh,x,y,2.04,x+1.0,y+.95,2.5,"steel")
    # Physical off-centre tap, two-part handle, and the dangling brass lot number.
    box(mesh,18.8,10.7,2.4,23.5,15.1,3.25,"tar")
    box(mesh,19.7,11.9,.85,21.95,14,2.5,"iron")
    box(mesh,19.95,10.2,.35,21.7,12.2,1.9,"brass")
    box(mesh,20.25,14,1.1,21.4,15.7,2.2,"iron")
    box(mesh,18.7,15.5,.85,22.85,16.3,2.55,"brass")
    box(mesh,10.7,21.9,2.25,11.8,25.4,3.3,"iron")
    box(mesh,7.2,16.95,1.7,14.7,22.9,2.35,{"*":"brass","north":"claim!"})
    return mesh


def hatch():
    mesh=[]
    for x in (.35,13.55):
        box(mesh,x,.1,6,x+2.1,11.1,13.8,"tar")
    # Interrupted upper edge gives the real pass-through a dark outline beneath the ledge.
    box(mesh,2.45,.7,9.8,13.55,4.95,12.3,"oak")
    for x in (2.45,11.5):
        box(mesh,x,4.95,9.8,x+2.05,10.65,12.3,"oak")
    for y in (1.0,3.7):
        box(mesh,1.8,y,9.15,13.8,y+1.15,9.85,"tar_cross")
    # A repaired half-door with an iron strap hinge and visible pin.
    box(mesh,2.3,2.0,8.85,7.6,3.0,9.42,"iron")
    box(mesh,1.4,1.5,8.64,2.8,3.46,9.55,"steel")
    box(mesh,11.85,7.2,8.6,13.2,8.65,9.85,"brass")
    box(mesh,.1,10.7,4,15.9,12,14,{"*":"oak_cross","up":"pale"})
    for x in (2,12):
        box(mesh,x,8.7,6.15,x+1.3,10.7,8.4,"red")
    # Slotted transfer tray formed by low lips on the clerk's side of the shelf.
    box(mesh,11.1,12,11.6,15.0,12.45,12.3,"brass")
    return mesh


def key_sign():
    mesh=[]
    box(mesh,6.0,7.0,14.55,10,15.9,16,"iron")
    box(mesh,6.85,13.7,.2,9.15,15.55,15.0,"tar_cross")
    box(mesh,6.65,13.45,.25,9.35,15.8,1.4,"red")
    box(mesh,7.35,10.1,12.4,8.65,14.6,14,"iron",
        ("x",-45,[8,12.4,13.2]))
    for z in (2.5,10.8):
        # The opposing legs of the chain stay visible against the harbour sky.
        for x in (7.50,8.65):
            box(mesh,x,11.25,z,x+.40,13.75,z+.6,"iron")
        box(mesh,7.50,11.25,z,9.05,11.65,z+.6,"steel")
        box(mesh,7.94,9.9,z-.25,8.54,11.51,z+.9,"brass")
    box(mesh,6.92,2.6,1.20,9.08,10.45,13.05,{"*":"tar","east":"key_face!","west":"key_face!"})
    for z in (1.13,12.66):
        box(mesh,6.8,2.5,z,9.2,10.59,z+.67,"red")
    box(mesh,7.02,2.10,1.71,8.98,2.68,12.49,"brass")
    return mesh


def tags():
    mesh=[]
    box(mesh,.35,9.2,14.3,15.65,13.35,16,"tar_cross")
    box(mesh,.7,12.45,14.05,15.3,13.15,14.35,"red")
    for i,x in enumerate((1.7,4.7,7.8,10.75,13.8)):
        box(mesh,x,9.1,12.4,x+.60,10.1,14.7,"iron")
        box(mesh,x,10.1,12.4,x+.60,10.66,13.0,"brass")
        if i in (0,2,4):
            y=5.35 if i==2 else 6.05
            box(mesh,x-.10,y+1.8,12.85,x+.32,9.45,13.45,"rope")
            box(mesh,x-.72,y,12.66,x+1.3,y+2.5,13.66,"brass" if i!=4 else "red")
            box(mesh,x-.25,y+.8,12.50,x+.40,y+1.13,12.75,"iron")
        if i==1:
            box(mesh,x,7.85,12.80,x+.72,9.2,13.35,"steel")
            box(mesh,x+.37,7.62,12.80,x+1.08,8.2,13.35,"steel")
    return mesh


def lamp(hanging):
    mesh=[]
    def layer(low, high, inset, texture):
        # Small octagonal casting, with alternating flats.
        box(mesh,4+inset,low,5.2+inset,12-inset,high,10.8-inset,texture)
        box(mesh,5.2+inset,low,4+inset,10.8-inset,high,5.2+inset,texture)
        box(mesh,5.2+inset,low,10.8-inset,10.8-inset,high,12-inset,texture)
    layer(1.2,2.1,.45,"hoop")
    layer(2.1,2.9,0,"brass")
    layer(2.9,8.9,.35,{"*":"amber","east":"bottle"})
    layer(8.9,9.9,0,"hoop")
    layer(9.9,11.0,.65,"red")
    layer(11.0,11.6,1.65,"hoop")
    for x in (5.0,10.5):
        for z in (4.42,10.85):
            box(mesh,x,2.87,z,x+.56,9.04,z+.67,"iron")
    # One brass rib crosses the repaired green side.
    box(mesh,11.67,3.0,7.7,12.03,8.98,8.23,"brass")
    for x in (6.66,8.7):
        box(mesh,x,11.6,7.6,x+.68,14.2,8.4,"iron")
    box(mesh,6.66,14.2,7.6,9.38,14.9,8.4,"iron")
    if hanging:
        box(mesh,7.64,14.43,7.85,8.36,16,8.65,"brass")
    else:
        box(mesh,6.25,8.2,14.9,9.75,15.7,16,"hoop")
        box(mesh,7.2,14.7,7.6,8.8,15.7,15.3,"iron")
        box(mesh,7.5,12.05,12.1,8.5,15.2,13.0,"brass",("x",-45,[8,13.6,12.55]))
    return mesh


def crate():
    mesh=[]
    # Both the glowing gasket and raised lid are separate shells. Corner irons interrupt the
    # light band, and the turnip stencil is on the door over the planking rather than floating.
    box(mesh,.75,.65,.75,15.25,11.65,15.25,{"*":"oak","north":"turnip!"})
    box(mesh,.93,11.65,.93,15.07,12.45,15.07,"seam")
    box(mesh,.45,12.45,.45,15.55,14.8,15.55,"tar_cross")
    box(mesh,.98,14.8,1.00,15.02,15.03,15.0,"oak")
    for x in (.4,14.15):
        for z in (.4,14.15):
            box(mesh,x,.1,z,x+1.45,2.05,z+1.45,"hoop")
            box(mesh,x,11.15,z,x+1.45,14.75,z+1.45,"hoop")
    box(mesh,.50,.36,.5,15.50,1.75,.98,"tar_cross")
    box(mesh,.50,.36,15.02,15.50,1.75,15.50,"tar_cross")
    for z in (2.15,11.6):
        box(mesh,.9,15.03,z,15.10,15.46,z+1.65,"iron")
    box(mesh,6.4,10.65,.48,9.6,13.75,1.2,"hoop")
    box(mesh,7.15,11.95,.23,8.85,13.05,.72,"brass")
    # An angled diagonal batten on each side; a third on the back ties the cargo face together.
    for x in (.51,14.82):
        box(mesh,x,5.07,1.54,x+.67,6.57,14.47,"oak_cross",("x",-45,[x+.33,5.82,8]))
    box(mesh,1.49,5.0,14.83,14.51,6.6,15.5,"oak_cross",("z",45,[8,5.8,15.17]))
    return mesh


def pile():
    mesh=[]
    # A dressed section of the same square piling as the jamb above it.
    # Only the lashings and iron shoe stand proud of the timber.
    wood = {"*":"pile_wood","up":"pile_end","down":"pile_end"}
    box(mesh,0,0,0,16,16,16,wood)
    box(mesh,-.25,.3,-.25,16.25,2.4,16.25,"hoop")
    for low in (5.3,7.05,8.8):
        box(mesh,-.42,low,-.42,16.42,low+1.38,16.42,"rope")
    box(mesh,15.96,3.35,10.4,16.8,7.95,11.6,"rope")
    box(mesh,15.98,2.8,11.5,16.72,4.15,12.45,"rope")
    for x in (2.25,12.7):
        box(mesh,x,.85,-.46,x+1,1.85,-.21,"steel")
    return mesh


def brace():
    mesh=[]
    box(mesh,5.85,0,14.7,10.15,15.7,16,"hoop")
    box(mesh,5.85,14.65,.15,10.15,16,15.6,"hoop")
    # The diagonal connects both feet of the bracket under an overhanging beam.
    box(mesh,6.9,-.83,7.42,9.1,17.83,8.6,"red",("x",-45,[8,8.5,8]))
    for x in (5.5,9.9):
        box(mesh,x,2.15,13.8,x+.6,4.05,15.48,"steel")
        box(mesh,x,13.65,1.5,x+.6,15.65,3.38,"steel")
    for y in (1.15,6.3,12.5):
        box(mesh,7.3,y,14.27,8.6,y+1.12,14.85,"brass")
    return mesh


def model(name, mesh, elements):
    texture_paths={key: EXISTING.get(key,PREFIX+key) for key in texture_names(mesh)}
    # Correct particle for punch/break animation as well as the model's GUI render.
    particle=next((texture_paths[k] for k in ("oak","tar","pile_wood","tidemark","hoop","iron") if k in texture_paths),
                  next(iter(texture_paths.values())))
    for e in elements:
        glass={f["texture"] for f in e["faces"].values()}
        if glass and glass <= {"#amber","#bottle"}:
            e["light_emission"]=13
        elif glass=={"#seam"}:
            e["light_emission"]=6
    write("models/block/"+name,{"parent":"minecraft:block/block",
          "textures":{"particle":particle,**texture_paths},"elements":elements})


def variants(name, extra=""):
    states={}
    for facing,angle in FACING.items():
        variant={"model":"jugcraft:block/"+name}
        if angle:
            variant["y"]=angle
        states["facing="+facing+extra]=variant
    return states


def single(name, mesh):
    elements=[element(f,t,mat,rotation=opts.get("rotation")) for f,t,mat,opts in map(unpack,mesh)]
    finish_elements(elements)
    model(name,mesh,elements)


def generate():
    casting()
    names={"split_claim_hatch":hatch, "hanging_key_sign":key_sign, "claim_tag_rail":tags,
           "green_seam_crate":crate, "rope_bound_pile_sleeve":pile, "riveted_knee_brace":brace}
    for name,create in names.items():
        single(name,create())
        write("blockstates/"+name,{"variants":variants(name)})
    name="patch_pane_lantern"
    single(name,lamp(True))
    single(name+"_wall",lamp(False))
    write("blockstates/"+name,{"variants":{**variants(name,",hanging=true"),
                                           **variants(name+"_wall",",hanging=false")}})
    name="salvage_tun"
    mesh=tun()
    cells=[(1-right,up,back) for back in range(2) for up in range(2) for right in range(2)]
    states={}
    for part,elements in enumerate(split_model(name,mesh,cells)):
        part_name=f"{name}_{part}"
        model(part_name,mesh,elements)
        has_tag=any(f["texture"]=="#claim" for e in elements for f in e["faces"].values())
        base=variants(part_name,f",part={part}")
        if has_tag:
            second=part_name+"_corrected"
            write("models/block/"+second,{"parent":"jugcraft:block/"+part_name,
                                          "textures":{"claim":PREFIX+"claim_corrected"}})
            states.update(variants(part_name,f",part={part},corrected=false"))
            states.update(variants(second,f",part={part},corrected=true"))
        else:
            states.update(base)
    write("blockstates/"+name,{"variants":states})
    icon=scaled_elements(mesh)
    finish_elements(icon)
    model(name,mesh,icon)
    for block in (*names,"patch_pane_lantern","salvage_tun"):
        write("items/"+block,{"model":{"type":"minecraft:model","model":"jugcraft:block/"+block}})
    return OUTPUTS


if __name__ == "__main__":
    generate()

