"""Build the owner's ornament fir, gingerbread bench and winter square furnishings.

References 2 and 3 in docs/images/christmas-decor-2026-11-22 supply the shapes
and colours. Each mesh is authored in model pixels, then cut at the actual
placement cells. The cookie's eyes, icing and expression are painted in its UVs.
"""
import json
import math
from pathlib import Path

from PIL import Image, ImageDraw

import model_writer as mw
from asset_png import save_rgba

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/jugcraft"
ATLAS = "winter_square_materials"
SWATCHES = {
    "bark": "#694632", "walnut": "#82542e", "carved": "#aa753e", "iron": "#373b41",
    "pine": "#19533b", "fir": "#2c6948", "tip": "#417d4e", "holly": "#255944",
    "brass": "#c89239", "gold": "#f6c64a", "glint": "#ffe994", "cream": "#ffecd1",
    "red": "#bd303c", "ruby": "#912433", "blue": "#376eab", "violet": "#7c55a1",
    "paper": "#eee6d3", "teal": "#1f9180", "butter": "#d89045", "baked": "#aa6031",
    "icing": "#fff2d2", "choc": "#4d3229", "emerald": "#3c864b", "amber": "#ffc358",
    "snow": "#e0edef", "powder": "#c4d6dc", "coal": "#30353a", "carrot": "#ef8739",
    "scarf": "#b32d39", "stripe": "#efe8d5", "cookie_face": "#d48c4a", "snow_face": "#e3edef",
}
TILE = 16
COLUMNS = 8
ROWS = 8
LIGHT = {"amber": 12, "glint": 10}
PARTICLES = {"starlight_parcel_fir":"spruce_leaves", "top_hat_snowman":"snow",
             "gingerbread_bench":"spruce_planks", "candy_cane_hedgerow":"spruce_leaves",
             "lantern_hedge_post":"stripped_spruce_log"}


def paint_atlas():
    sheet = Image.new("RGB", (COLUMNS*TILE, ROWS*TILE), SWATCHES["pine"])
    for i, (name, colour) in enumerate(SWATCHES.items()):
        tile = Image.new("RGB", (TILE, TILE), colour)
        draw = ImageDraw.Draw(tile)
        rgb = tile.getpixel((0, 0))
        for y in range(TILE):
            for x in range(TILE):
                speck = (x*13 + y*17 + x*y*3) % 7 - 3
                if name in {"walnut", "carved", "bark"}:
                    speck += (0, 3, 4, -6, -3)[(y + (x//7 if y%5 == 0 else 0)) % 5]
                if name in {"fir", "pine", "tip", "holly"}:
                    # Pairs of needles catch light either side of a dark central twig.
                    rib = (x + (y//4)*3) % 7
                    speck += 12 if abs(rib-3) == y%4 else -7 if rib == 3 else 0
                if name in {"baked", "butter", "cookie_face"} and (x*7+y*11)%31 == 3:
                    speck -= 13
                if name == "stripe" and (x//2+y)%9 < 4:
                    draw.point((x,y),fill=(184+speck,40+speck,52+speck))
                else:
                    draw.point((x,y), fill=tuple(min(255,max(0,c+speck)) for c in rgb))
        if name == "cookie_face":
            draw.line([(1,4),(1,2),(3,2),(3,1),(12,1),(12,2),(14,2),(14,5)], fill="#f7e4be")
            for x in (4,10):
                draw.rectangle([x,5,x+2,8],fill="#4c573b")
                draw.rectangle([x,6,x+1,7],fill="#336a44")
                draw.point((x,5),fill="#eef6cf")
            draw.line([(3,10),(4,11),(6,12),(10,12),(12,10)], fill="#fff3d9", width=2)
            draw.point((2,9),fill="#bb6943")
            draw.point((13,9),fill="#bb6943")
        if name == "snow_face":
            for x in (4,10):
                draw.rectangle([x,4,x+1,6], fill="#30383d")
                draw.point((x,4),fill="#646b70")
            for x,y in ((3,9),(5,11),(8,12),(11,11),(13,9)):
                draw.rectangle([x,y,x+1,y+1],fill="#465157")
        sheet.paste(tile,((i%COLUMNS)*TILE,(i//COLUMNS)*TILE))
    save_rgba(sheet, ASSETS/f"textures/block/{ATLAS}.png")


class Mesh(list):
    def box(self, material, x,y,z, X,Y,Z):
        if min(X-x,Y-y,Z-z) <= 0:
            raise ValueError((material,x,y,z,X,Y,Z))
        self.append(((x,y,z),(X,Y,Z),material))

    def around(self, material, x,y,z, width,height,depth):
        self.box(material,x-width/2,y,z-depth/2,x+width/2,y+height,z+depth/2)


def present(mesh, x, z, w, d, h, wrap, ribbon):
    mesh.around(wrap,x,.28,z,w,h-.28,d)
    mesh.around(ribbon,x,.42,z,w*.21,h-.29,d+.22)
    mesh.around(ribbon,x,.56,z,w+.23,h-.31,d*.22)
    for sign in (-1,1):
        mesh.around(ribbon,x+sign*w*.17,h+.20,z,w*.23,.42,d*.26)
    mesh.around("cream",x,h+.22,z,.47,.46,.48)


def light_string_bulb(mesh, x, y, z, paint, size):
    mesh.around("brass",x,y+size*.79,z,size*.39,size*.32,size*.39)
    mesh.around(paint,x,y,z,size,size*.85,size)
    mesh.around(paint,x,y-size*.13,z,size*.63,size*.19,size*.63)
    mesh.around("glint",x-size*.28,y+size*.49,z-size*.49,size*.26,size*.20,.15)


def star(mesh, cx, base, cz, step=.61):
    # Five-point sheet-brass star with a second hammered facet on the left.
    rows = (".....#.....",".....#.....","....###....","....###....","###########",
            ".#########.","..#######..","...#####...","..###.###..","..##...##..",".#.......#.")
    for row,line in enumerate(rows):
        start = None
        for i,char in enumerate(line+"."):
            if char == "#" and start is None:
                start = i
            elif char != "#" and start is not None:
                y = base + (len(rows)-row-1)*step
                mesh.box("gold", cx+(start-5.5)*step,y,cz-.45,cx+(i-5.5)*step,y+step,cz+.45)
                start = None
    k = step/.61
    for i,w in enumerate((.32,.55,.8,1.08,1.37,1.05,.72)):
        y = base+(1.43+i*.55)*k
        mesh.box("glint",cx-w*k,y,cz-.61,cx,y+.55*k,cz-.41)
        mesh.box("brass",cx,y,cz+.40,cx+w*k,y+.55*k,cz+.60)


def ornament_fir():
    mesh = Mesh()
    mesh.around("walnut",8,.29,8,2.12,25.26,2.12)
    # Flat skirt of alternating wrapping paper peeks out under the lowest tier.
    mesh.around("ruby",8,0,8,15.18,.32,15.2)
    levels = ((4.2,6.7),(7.7,6.1),(11.1,5.3),(14.45,4.45),(17.6,3.48),(20.5,2.58),(23.0,1.55))
    for layer,(base,radius) in enumerate(levels):
        mesh.around("pine",8,base,8,radius*1.5,2.8,radius*1.55)
        mesh.around("fir",8,base+.62,8,radius*1.18,3.2,radius*1.20)
        for branch in range(8):
            angle = branch*math.pi/4 + (.08 if layer%2 else -.08)
            dx,dz = math.cos(angle),math.sin(angle)
            bx,bz = 8+dx*radius*.70,8+dz*radius*.70
            width = radius*(.63 if abs(dx)>.8 else .73)
            depth = radius*(.64 if abs(dz)>.8 else .74)
            y = base+.25*((branch+2*layer)%3)
            mesh.around("fir" if (branch+layer)%3 else "pine",bx,y,bz,width,1.7,depth)
            mesh.around("tip",bx+dx*radius*.13,y-.36,bz+dz*radius*.13,width*.65,1.12,depth*.65)
            if layer<6 and (branch+layer)%2==0:
                paint = ("red","gold","blue","paper","violet","teal")[(branch//2+layer*2)%6]
                size=max(.82,1.71-.11*layer)
                # Offset alternate tiers around the trunk so ornaments form a loose
                # spiral rather than vertical lines of bulbs on the four axes.
                sweep = .24 if layer%3 == 0 else -.18 if layer%3 == 1 else .04
                ox,oz=math.cos(angle+sweep),math.sin(angle+sweep)
                light_string_bulb(mesh,8+ox*(radius*1.04),y+.23,8+oz*(radius*1.04),paint,size)
            elif layer<5:
                mesh.around("glint",8+dx*radius*1.01,base+.82,8+dz*radius*1.01,.67,.68,.67)
                if layer%2 == 0 and branch%4 == 3:
                    light_string_bulb(mesh,8+dx*radius*1.11,base-.37,8+dz*radius*1.11,
                                      "violet" if layer==0 else "red",1.06)
    star(mesh,8,25.12,8)
    for args in ((3,2.7,4.7,3.6,2.6,"red","gold"),(8,2.3,3.3,3.1,3.4,"paper","ruby"),
                 (13.1,3.55,3.75,3.8,2.45,"blue","gold"),(2.9,11.9,3.3,4,3.5,"teal","red"),
                 (11.7,13.0,4.9,3.6,2.95,"red","cream"),(6.9,13.6,3.1,2.95,2.1,"violet","gold")):
        present(mesh,*args)
    return mesh


def street_fir():
    # World pixels, 16 per block. A street tree stands in the same plane as
    # the five-block lamps; parcels and glass bulbs stay at hand scale.
    mesh = Mesh()
    mesh.around("ruby",24,0,24,42,.48,42)
    mesh.around("walnut",24,.45,24,4.6,64,4.6)
    for x,z,w,d,h,wrap,ribbon in (
            (12,7,7,5,5.9,"red","gold"), (20,6,5,5,4,"blue","cream"),
            (31,8,6,7,6.8,"paper","ruby"), (38,13,6,5,4,"teal","gold"),
            (7,25,5,6,5.1,"blue","gold"), (10,35,7,5,4,"violet","paper"),
            (19,40,5,5,6.1,"teal","red"), (31,39,7,6,4.7,"red","cream"),
            (39,32,6,5,5.5,"gold","ruby")):
        present(mesh,x,z,w,d,h,wrap,ribbon)
    levels = ((9,20), (17,18.4), (24.6,16.2), (32.2,14.2), (39.4,11.8),
              (46.1,9.2), (52.2,7.1), (57.2,4.8), (61,2.8))
    paints = ("red","gold","paper","teal","violet","blue","red")
    foliage = Mesh()
    ornaments = []
    for tier,(y,r) in enumerate(levels):
        thickness = min(8,r*1.38)
        foliage.around("pine",24,y+.4,24,r*1.5,thickness,r*1.49)
        foliage.around("fir",24,y+2.2,24,r*1.21,thickness,r*1.23)
        branches = 12 if tier<5 else 8
        for i in range(branches):
            angle = 2*math.pi*(i+(.38 if tier%2 else .04))/branches
            dx,dz = math.cos(angle),math.sin(angle)
            bx,bz = 24+dx*r*.77,24+dz*r*.77
            by = y+((2*i+tier)%3)*.58
            width,depth = r*(.48+.13*abs(dz)),r*(.48+.13*abs(dx))
            foliage.around("fir",bx,by,bz,width,thickness*.65,depth)
            foliage.around("tip" if (i+tier)%4 else "pine",bx+dx*r*.105,by-.75,bz+dz*r*.105,
                        width*.72,thickness*.44,depth*.72)
            if tier<8:
                if (i+tier)%2==0:
                    ornaments.append((dx,dz,by+1,paints[(i//2+tier*3)%len(paints)],2.9-.15*tier))
                else:
                    ornaments.append((dx,dz,by+1.75,"glint",1.25))
    mesh.extend(foliage)
    for dx,dz,y,paint,size in ornaments:
        # Hang from the outermost bough along this ray. A circular ring puts
        # ornaments inside the corners of the square-cut needle clusters.
        edge = 0
        for lo,hi,_ in foliage:
            if lo[1]<=y<=hi[1]:
                near_x,far_x = sorted(((lo[0]-24)/dx,(hi[0]-24)/dx))
                near_z,far_z = sorted(((lo[2]-24)/dz,(hi[2]-24)/dz))
                if max(0,near_x,near_z)<=min(far_x,far_z):
                    edge = max(edge,min(far_x,far_z))
        x,z = 24+dx*(edge+.30*size),24+dz*(edge+.30*size)
        if paint=="glint":
            mesh.around(paint,x,y-size/2,z,size,size,size)
        else:
            light_string_bulb(mesh,x,y-size*.68,z,paint,size)
    star(mesh,24,65,24,1.15)
    return mesh


def cookie_bench():
    mesh = Mesh()
    for x in (2.4,29.6):
        for z in (4.0,12.6):
            mesh.around("iron",x,0,z,1.55,6.5,1.55)
            mesh.around("iron",x,.18,z,2.15,.52,2.05)
        mesh.around("iron",x,5.0,8.2,2.1,.95,10.8)
        mesh.around("iron",x,5.7,3.8,1.25,8.5,1.4)
        mesh.around("brass",x,14.08,3.8,1.58,.45,1.7)
        mesh.around("iron",x,6.05,11.9,1.25,3.5,1.2)
        mesh.around("carved",x,9.38,8.4,1.76,.8,8.65)
    for z in (4.45,6.76,9.07,11.38):
        mesh.box("carved",.45,5.74,z,31.55,7.03,z+1.98)
    for y in (8.30,10.48,12.65):
        mesh.box("walnut",.55,y,3.06,31.45,y+1.84,4.28)
        for x in (2.4,29.6):
            mesh.around("brass",x,y+.57,4.34,.48,.46,.23)
    # Facing south to meet a player placing the two-wide bench while looking north.
    x=8.35
    for side in (-1,1):
        leg=x+side*1.25
        mesh.around("baked",leg,7.08,10.06,1.94,1.57,3.40)
        mesh.around("butter",leg,5.75,11.47,1.92,2.18,1.45)
        mesh.around("butter",leg,5.5,12.05,2.04,.89,1.76)
        mesh.around("icing",leg,6.80,12.19,1.86,.38,.26)
    mesh.around("baked",x,8.07,8.64,4.65,3.7,1.78)
    mesh.around("butter",x,8.24,9.31,4.39,3.45,.62)
    for side in (-1,1):
        mesh.around("butter",x+side*2.72,9.48,8.89,1.55,1.68,1.69)
        mesh.around("butter",x+side*3.24,8.51,9.59,1.39,1.74,1.76)
        mesh.around("icing",x+side*3.18,9.41,10.40,1.40,.38,.50)
        mesh.around("icing",x+side*3.51,9.14,10.48,.40,.39,.45)
        mesh.around("red",x+side*.65,10.75,9.80,.97,.93,.36)
        mesh.around("icing",x+side*1.59,8.58,9.68,.57,.36,.23)
        mesh.around("icing",x+side*1.20,8.34,9.73,.45,.32,.22)
    mesh.around("ruby",x,10.91,10.03,.55,.62,.36)
    for y in (8.65,9.48):
        mesh.around("emerald" if y<9 else "gold",x,y,9.63,.53,.54,.34)
    mesh.around("baked",x,11.53,8.60,4.94,4.0,1.58)
    mesh.around({"*":"butter","south":"cookie_face!"},x,11.69,9.17,4.65,3.79,.86)
    return mesh


def snowman():
    mesh=Mesh()
    for y,w,h in ((0,9,1.2),(1.0,11.6,1.5),(2.32,13.8,5.0),(7.16,12,2.3),(9.22,8.9,1.4),
                  (10.3,8.7,1.2),(11.27,10.7,4.5),(15.59,8.7,2),(17.3,6.9,1.4)):
        snow = "powder" if y in (0,10.3) else "snow"
        # Squared-off octagonal courses give the two snowballs rounded shoulders.
        mesh.around(snow,8,y,8,w*.79,h,w*.9)
        mesh.around(snow,8,y+.11,8,w,h-.21,w*.7)
    for x,sign in ((2.7,-1),(13.3,1)):
        mesh.around("bark",x,13.7,8,1.2,1.1,1.25)
        mesh.around("bark",x+sign*.72,14.43,8,1.02,1.9,.96)
        mesh.around("bark",x+sign*1.33,15.75,8,.69,1.4,.83)
    mesh.around("ruby",8,17.18,8,8.45,1.77,8.19)
    mesh.around("scarf",8,18.04,8,8.65,1.34,8.38)
    mesh.box("scarf",4.5,14.38,3.35,6.46,18.66,4.18)
    mesh.box("red",5.9,15.78,3.07,7.66,18.54,3.89)
    for x in (4.65,5.32,6.02):
        mesh.box("ruby",x,13.82,3.54,x+.31,14.51,4.02)
    mesh.around({"*":"snow","north":"snow_face!"},8,18.95,8,7.93,6.4,6.84)
    mesh.around("carrot",8,21.21,4.04,1.39,1.3,1.86)
    mesh.around("carrot",8.09,21.32,2.96,.87,.81,.70)
    mesh.around("iron",8,25.30,8,10.0,.97,8.67)
    mesh.around("coal",8,26.13,8,6.63,3.98,6.33)
    mesh.around("ruby",8,26.26,8,6.80,.95,6.49)
    for x,y in ((10.25,26.47),(11.06,27.03)):
        mesh.around("holly",x,y,4.80,1.06,.77,.48)
    mesh.around("red",10.61,26.39,4.53,.58,.6,.48)
    for y,z in ((14.3,3.18),(12.46,3.14),(6.6,1.74)):
        mesh.around("coal",8,y,z,.9,.88,.48)
    return mesh


def garden_border():
    mesh=Mesh()
    # Flat end grain across both end cells lets these make a continuous hedge.
    mesh.box("pine",0,1.5,4.3,16,5.85,11.75)
    mesh.box("fir",.23,4.1,4.82,15.77,6.73,11.02)
    for i in range(8):
        x=1.2+1.94*i
        mesh.around("tip" if i%3 else "holly",x,5.84,7.1+i%2,1.9,1.35+(i%3)*.22,4.6)
        for z in (4.15,11.80):
            mesh.around("tip",x,2.25+i%3*.36,z,1.47,1.43,1.08)
            if i%2==0:
                mesh.around(("red","gold","blue","glint")[i//2],x,4.17,z,.70,.73,1.24)
    for x,h,z in ((3.65,14.72,8.65),(10.65,12.63,7.27)):
        mesh.around("paper",x,6.2,z,1.25,h-6.2,1.25)
        y=6.69
        while y+1<h:
            mesh.around("red",x,y,z,1.45,.86,1.45)
            y+=2.38
        mesh.around("paper",x+.64,h-.32,z,1.64,1.00,1.23)
        mesh.around("red",x+1.64,h-.48,z,1.14,.92,1.20)
        mesh.around("stripe",x+2.12,h-1.9,z,1.13,1.67,1.19)
    return mesh


def border_lantern():
    mesh=Mesh()
    mesh.around("iron",8,0,8,4.65,.92,4.42)
    mesh.around("walnut",8,.74,8,2.63,8.09,2.72)
    mesh.around("carved",8,3.68,8,3.10,.82,3.20)
    mesh.around("iron",8,8.50,8,5.16,.73,5.16)
    mesh.around("brass",8,9.11,8,4.48,.52,4.52)
    mesh.around("amber",8,9.55,8,3.78,4.64,3.78)
    for x in (6,10):
        for z in (6,10):
            mesh.around("iron",x,9.39,z,.49,4.83,.49)
    mesh.around("iron",8,14.06,8,5.57,.62,5.57)
    mesh.around("iron",8,14.57,8,4.36,.58,4.36)
    mesh.around("brass",8,15.05,8,2.23,.63,2.23)
    return mesh


MODELS = {
    "starlight_parcel_fir": (ornament_fir, ((0,0,0),(0,1,0)), ("half=lower","half=upper")),
    "top_hat_snowman": (snowman, ((0,0,0),(0,1,0)), ("half=lower","half=upper")),
    "gingerbread_bench": (cookie_bench, ((0,0,0),(1,0,0)), ("part=0","part=1")),
    "candy_cane_hedgerow": (garden_border, ((0,0,0),), ("",)),
    "lantern_hedge_post": (border_lantern, ((0,0,0),), ("",)),
}


def cull_buried_faces(elements):
    # This collection is a set of opaque, axis-aligned solids. A trim or bough
    # entirely buried in another box needs no quad on its hidden side.
    for e in elements:
        for face in tuple(e["faces"]):
            u,v,axis,positive=mw.FACE_AXES[face]
            plane=(e["to"] if positive else e["from"])[axis]
            probe=plane+(.02 if positive else -.02)
            if any(other is not e and other["from"][axis]<=plane<=other["to"][axis]
                   and other["from"][axis]<probe<other["to"][axis]
                   and all(other["from"][k]<=e["from"][k] and other["to"][k]>=e["to"][k]
                           for k in (u,v)) for other in elements):
                del e["faces"][face]
    return [e for e in elements if e["faces"]]


def material_mesh(elements, name):
    """Map UVs onto the atlas after the common writer has checked all geometry."""
    for e in elements:
        emit = 0
        for face,data in e["faces"].items():
            key = data["texture"][1:]
            index = list(SWATCHES).index(key)
            x,y = index%COLUMNS, index//COLUMNS
            u,v,U,V = mw.fit_uv(data.get("uv",mw.auto_uv(face,e["from"],e["to"])))
            data.update(texture="#materials",uv=[round(n,6) for n in
                        ((x*16+u)/COLUMNS,(y*16+v)/ROWS,(x*16+U)/COLUMNS,(y*16+V)/ROWS)])
            emit = max(emit,LIGHT.get(key,0))
        if emit:
            e["light_emission"]=emit
    return {"parent":"minecraft:block/block","textures":{"materials":f"jugcraft:block/{ATLAS}",
            "particle":f"minecraft:block/{PARTICLES[name]}"},"elements":cull_buried_faces(elements)}


def write(path, data):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(data,separators=(",",":"))+"\n",encoding="utf8")


def inventory_model(name,mesh,footprint):
    # Keep the world geometry at its authored precision. Shrinking the mesh itself
    # brings fine trim and starlights too close together for the depth buffer.
    extents = [1+max(cell[k] for cell in footprint) for k in range(3)]
    shift = [(n-1)*8 for n in extents]
    item = [mw.element([v-shift[i] for i,v in enumerate(lo)], [v-shift[i] for i,v in enumerate(hi)],
                       material) for lo,hi,material in mesh]
    mw.finish_elements(item)
    model=material_mesh(item,name)
    face_south=name=="gingerbread_bench"
    scale=1/max(extents)
    def pose(angles, offset, factor):
        return {"rotation":angles,"translation":offset,"scale":[round(factor*scale,4)]*3}
    model["display"]={
        "gui":pose([20,30 if face_south else 210,0],[0,0,0],.88),
        "ground":pose([0,0,0],[0,3,0],.25),
        "fixed":pose([0,0 if face_south else 180,0],[0,0,0],.62),
        "firstperson_righthand":pose([0,45,0],[0,0,0],.44),
        "firstperson_lefthand":pose([0,225,0],[0,0,0],.44),
        "thirdperson_righthand":pose([75,45,0],[0,2.5,0],.38),
        "thirdperson_lefthand":pose([75,45,0],[0,2.5,0],.38),
        "head":pose([0,0,0],[0,0,0],1),
    }
    return model


def generate():
    paint_atlas()
    for name,(build,footprint,properties) in MODELS.items():
        mesh=build()
        parts=mw.split_model(name,mesh,footprint)
        variants={}
        for elements,prop in zip(parts,properties):
            suffix=("_"+prop.split("=")[1]) if prop else ""
            model_name=name+suffix
            write(ASSETS/f"models/block/{model_name}.json",material_mesh(elements,name))
            for facing,rotation in mw.FACING_Y.items():
                key=f"facing={facing}"+(","+prop if prop else "")
                variants[key]={"model":f"jugcraft:block/{model_name}",**({"y":rotation} if rotation else {})}
        write(ASSETS/f"blockstates/{name}.json",{"variants":variants})
        if name != "starlight_parcel_fir":
            write(ASSETS/f"models/item/{name}.json",inventory_model(name,mesh,footprint))
    write_street_fir()


def write_street_fir():
    # Part zero is the trunk. Match StarlightParcelFir's right/up/away order.
    offsets = [(0,0,0)] + [(right,y,away) for y in range(5)
              for away in (-1,0,1) for right in (-1,0,1)
              if (right,y,away) != (0,0,0) and
              (y<3 or (y==3 and (right==0 or away==0)) or (right==0 and away==0))]
    footprint = [(1-right,y,1+away) for right,y,away in offsets]
    name = "starlight_parcel_fir"
    display = name+"_display"
    mesh = street_fir()
    parts = mw.split_model(display,mesh,footprint)
    variants = {}
    for part,elements in enumerate(parts):
        model_name = display+"_"+str(part)
        model = material_mesh(elements,name)
        if mw.open_faces(model["elements"]):
            mw.finish_closed(model["elements"])
        if not model["elements"]:
            raise ValueError(f"Empty tree cell {part}")
        write(ASSETS/f"models/block/{model_name}.json",model)
        for facing,rotation in mw.FACING_Y.items():
            variants[f"facing={facing},part={part}"] = {"model":"jugcraft:block/"+model_name,
                                                        **({"y":rotation} if rotation else {})}
    write(ASSETS/f"blockstates/{display}.json",{"variants":variants})
    def item_point(point):
        return ((point[0]-24)/2.5+8,point[1]/2.5,(point[2]-24)/2.5+8)
    icon = [(item_point(lo),item_point(hi),paint) for lo,hi,paint in mesh]
    miniature = inventory_model(name,icon,((0,0,0),(0,1,0)))
    mw.finish_elements(miniature["elements"])
    write(ASSETS/f"models/item/{name}.json",miniature)


if __name__=="__main__":
    generate()
