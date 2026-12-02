"""Finish the public terraces, shop exteriors and clock on cells in the shipped waterfront journal."""
import argparse
import gzip
import json
import math
from pathlib import Path

from PIL import Image, ImageDraw

from asset_png import save_rgba
from town_voxels import S
from model_writer import finish_elements
from western_city_terraces import PRESERVE, street_height

ROOT = Path(__file__).resolve().parents[1]
DATA = ROOT / "src/main/resources/data/jugcraft/town"
ASSETS = ROOT / "src/main/resources/assets/jugcraft"
AIR = S("air")
BANKS = ((-150, -133), (-93, -76))
GARDENS = ((34, 61), (73, 87), (106, 137), (153, 165))
SHOPS = (("furniture", -188,-48,111,15,23,"calcite","spruce"),
         ("portraits", -172,-48,146,19,19,"white_terracotta","dark_oak"),
         ("exchange", -129,-30,111,31,23,"smooth_sandstone","dark_oak"),
         ("post", -129,-30,151,31,19,"white_terracotta","spruce"),
         ("tailor", -72,-12,111,27,23,"calcite","spruce"),
         ("stables", -75,-12,145,23,15,"mud_bricks","dark_oak"))


def make_changes(plan):
    # Retain just these authored surface cells while looking up full original states.
    palette = plan["palette"]
    base = {(x,y,z):palette[i] for x,y,z,i in plan["cells"]
            if -231 <= x <= -42 and -52 <= y <= 2 and 25 <= z <= 172}
    changes = {}

    def put(x, y, z, state):
        pos = (x,y,z)
        if pos not in base:
            return
        if state == base[pos]:
            changes.pop(pos, None)
            return
        if any(a <= x <= d and b <= y <= e and c <= z <= f for a,b,c,d,e,f in (zone["bounds"] for zone in PRESERVE)):
            raise ValueError(f"Design touches a preserved area at {pos}")
        changes[pos] = state

    # Three six-block-deep landings per descent, each planted at the uphill edge.
    # Return each garden to the existing grade where it joins a transverse path.
    soil = {S("stone"), S("grass_block"), S("dirt"), S("mossy_stone_bricks")}
    plants = {AIR, S("poppy"), S("dandelion"), S("fern")}
    growing = soil | plants
    for start, end in BANKS:
        for lo, hi in GARDENS:
            for x in range(start,end+1):
                original = street_height(x)
                index = (x-start) % 6
                landing = street_height(x-index+3)
                for z in range(lo,hi+1):
                    margin = min(z-lo,hi-z)
                    rise = max(-margin, min(margin, landing-original))
                    target = original+rise
                    if base.get((x,original,z)) not in soil or base.get((x,original+1,z)) not in plants:
                        continue
                    # A column carrying a tree, a masonry footing or a building is left intact.
                    if any(base.get((x,y,z)) not in growing for y in range(min(original,target), max(original,target)+2)):
                        continue
                    for y in range(target+1,original+2):
                        put(x,y,z,AIR)
                    for y in range(original,target):
                        put(x,y,z,S("stone_bricks") if index == 0 else S("dirt"))
                    if index == 0 and margin >= 3:
                        for y in range(original-2,target):
                            if base.get((x,y,z)) in growing:
                                put(x,y,z,S("polished_andesite") if z%7 == 0 else S("stone_bricks"))
                        put(x,target,z,S("stone_bricks"))
                        # The low projecting coping runs above the planted retaining wall.
                        put(x,target+1,z,S("stone_brick_slab",type="bottom"))
                    elif index in (1,2,3) and margin >= 3:
                        put(x,target,z,S("gravel") if index == 2 and z%4 == 1 else S("andesite"))
                    else:
                        put(x,target,z,S("grass_block"))
                        if index == 5 and margin > 3 and z%4 != 0:
                            put(x,target+1,z,S("azalea_leaves",persistent=True))
                        elif index == 4 and margin > 3 and z%5 == 1:
                            put(x,target+1,z,S("blue_orchid") if start == -150 else S("oxeye_daisy"))
            # A clipped conifer in the sheltered soil border of each terrace.
            # Inspect the completed grading before planting; crowns leave two blocks of clear walking height.
            for x in range(start+3,end+1,6):
                landing=street_height(x)
                for z in range(lo+7,hi-4,13):
                    crown={}
                    for dy, radius in ((3,2),(4,1),(5,2),(6,1),(7,1),(8,0)):
                        for dx in range(-radius,radius+1):
                            for dz in range(-radius,radius+1):
                                if abs(dx)+abs(dz)<=radius+1:
                                    crown[x+dx,landing+dy,z+dz]=S("spruce_leaves",persistent=True)
                    for dy in range(1,7):
                        crown[x,landing+dy,z]=S("spruce_log",axis="y")
                    if any(changes.get(pos,base.get(pos)) not in plants for pos in crown):
                        continue
                    put(x,landing,z,S("coarse_dirt"))
                    for pos,state in crown.items():
                        put(*pos,state)

    # Close the air gap between each shop ceiling and its stepped roof at both ends.
    # Bay windows, soldier courses and full-height uprights finish all four elevations.
    for name, x, y, z, width, depth, plaster, wood in SHOPS:
        timber=S("stripped_"+wood+"_log",axis="y")
        rail=S("stripped_"+wood+"_log",axis="z")
        for xx in (x,x+width-1):
            for dz in range(depth):
                roof = 7 + min(4,dz+1,depth-dz)
                for h in range(7,roof):
                    if base.get((xx,y+h,z+dz)) == AIR:
                        mullion = dz in (depth//2, 2, depth-3) or h == 7
                        selected = rail if h == 7 else timber if mullion else S(plaster)
                        if h in (8,9) and abs(dz-depth//2) in (1,2):
                            selected=S("light_gray_stained_glass")
                        put(xx,y+h,z+dz,selected)
                for h in range(1,6):
                    pos=(xx,y+h,z+dz)
                    if base.get(pos) not in (S("bricks"),S("stone_bricks")):
                        continue
                    if dz%6 in (0,1) or dz == depth-1:
                        put(*pos,timber)
                    elif h == 1:
                        put(*pos,S("polished_andesite"))
                    elif h in (2,3,4) and dz%6 in (3,4):
                        put(*pos,S("glass") if name != "stables" else S("iron_bars"))
                    elif h == 5:
                        put(*pos,rail)
        for front_z in (z,z+depth-1):
            for dx in range(1,width-1):
                for h in range(1,6):
                    pos=(x+dx,y+h,front_z)
                    if base.get(pos) not in (S("bricks"),S("stone_bricks")):
                        continue
                    if dx in (1,width-2) or dx%7 == 1:
                        put(*pos,timber)
                    elif h == 5:
                        put(*pos,S("stripped_"+wood+"_log",axis="x"))
                    elif h == 1:
                        put(*pos,S("polished_andesite"))
                    elif front_z != z and h in (2,3,4) and dx%7 in (3,4,5):
                        put(*pos,S("glass"))
        # A small stepped drip mould marks each existing front entrance.
        mid=x+width//2
        for dx in (-2,-1,0,1,2):
            pos=(mid+dx,y+4,z-1)
            if base.get(pos) == AIR:
                put(*pos,S(wood+"_stairs",facing="south",half="top") if abs(dx)==2 else S(wood+"_slab",type="top"))

    # Replace only whole fence-and-lantern posts from the original avenue blueprint.
    for x in range(-188,-43,12):
        y=street_height(x)+1
        for z, facing, arm in ((90,"west",1),(102,"east",-1)):
            if (base.get((x,y,z))!=S("stone_bricks") or base.get((x,y+4,z))!=S("lantern")
                    or not all(base.get((x,y+h,z),"").startswith("minecraft:spruce_fence[") for h in (1,2,3))
                    or any(base.get((x,y+h,z+arm))!=AIR for h in (3,4))):
                continue
            name="jugcraft:victorian_opal_lamp_post" if z==90 else "jugcraft:victorian_gas_lamp_post"
            for i,(dy,dz) in enumerate(((0,0),(1,0),(2,0),(3,0),(4,0),(3,arm),(4,arm))):
                put(x,y+dy,z+dz,S(name,facing=facing,lit=True,part=i))

    # The clipped grove in the photo surrounds the pre-existing chest pocket.
    # The shipped journal owns the lawns around that pocket; its interior has a separate survey.
    floor=-48
    for x in range(-173,-151):
        for z in range(103,144):
            if -169<=x<=-154 and 108<=z<=125:
                continue
            pos=(x,floor,z)
            if base.get(pos) not in (S("grass_block"),S("stone_bricks"),S("dirt")):
                continue
            perimeter=x in (-172,-171,-154,-153) or z in (105,106,140,141)
            entrance=-163<=x<=-159 and (z<108 or z>138)
            radius=(x+161)**2+(z-133)**2
            stage=radius<=17
            surface=S("polished_andesite") if perimeter or entrance else S("grass_block")
            if radius<50:
                surface=S("tuff_bricks") if radius>32 else S("stone_bricks")
            put(*pos,surface)
            if stage:
                put(x,floor+1,z,S("dark_oak_planks") if radius<=11 else S("stripped_spruce_log",axis="y"))
            elif z in (127,139) and x in (-164,-163,-162,-160,-159,-158):
                put(x,floor+1,z,S("spruce_stairs",facing="north" if z==127 else "south"))
            elif x in (-170,-155) and z in (108,111,114,117,120,123,128,138):
                put(x,floor+1,z,S("azalea_leaves",persistent=True))
            elif x in (-169,-156) and z in (128,138):
                put(x,floor+1,z,S("cornflower"))
    for x in range(-163,-158):
        if base.get((x,-47,102),"").startswith("minecraft:stone_brick_wall"):
            put(x,-47,102,AIR)

    # Portrait dials are let into the existing six-block chamber. The arcade,
    # ladder, working bell, copper roof and neighbouring buildings keep their clearances.
    for x, facing, sign in ((-229,"west",1),(-223,"east",-1)):
        for row in range(5):
            for col in range(5):
                put(x,-36-row,96+sign*(col-2), S("jugcraft:customs_clock_tile",facing=facing,tile=row*5+col))
        for dz in (-3,3):
            for y in range(-41,-35):
                pos=(x,y,96+dz)
                if base.get(pos)==S("white_terracotta"):
                    put(*pos,S("chiseled_tuff_bricks") if y in (-41,-36) else S("polished_tuff"))
    return [[*pos,base[pos],state] for pos,state in sorted(changes.items())]


def clock_case(tile):
    """Clip the 80-texel case to each wall tile, with viewer coordinates right and down."""
    col, row = tile % 5 * 16, tile // 5 * 16
    pieces = []

    def relief(left, top, right, bottom, depth, material, rear=0):
        left, right = max(left, col), min(right, col + 16)
        top, bottom = max(top, row), min(bottom, row + 16)
        if left >= right or top >= bottom:
            return
        # The north face of a block reads from high X to low X.
        faces = {direction: {"texture": "#" + material} for direction in ("north", "up", "down", "east", "west", "south")}
        pieces.append({"from": [16 - (right-col), 16 - (bottom-row), -depth],
                       "to": [16 - (left-col), 16 - (top-row), -rear], "faces": faces})

    # Moulded cornice, drip sill and two fluted jambs. The profiles cast their
    # own shadows when the clock is viewed obliquely along the quay.
    for top, bottom, depth, material in ((0, 1.25, 4, "stonework"), (1.25, 2.5, 2.5, "bronze"),
                                         (77, 78.5, 2, "bronze"), (78.5, 80, 3.5, "stonework")):
        relief(0, top, 80, bottom, depth, material)
    for left in (0, 77):
        relief(left, 2.5, left+3, 77, 1.5, "stonework")
        relief(left+.8, 5, left+2, 75, 2.2, "bronze", 1.5)
        for top in (3, 73):
            # Set the brass cap inside its stone jamb at the outer edge of the tiled dial.
            relief(left+.2, top, left+2.8, top+2, 2.8, "gilt", 1.5)

    # One continuous proud bezel. Clip horizontal runs at tile boundaries;
    # only the metal rim stands off the surface of the enamel.
    for py in range(max(row, 3), min(row+16, 77)):
        start = None
        for px in range(col, col+17):
            radius2 = (px-39.5)**2 + (py-39.5)**2
            metal = px < col+16 and 35**2 <= radius2 <= 37**2
            if metal and start is None:
                start = px
            if not metal and start is not None:
                relief(start, py, px, py+1, 1.35, "gilt")
                start = None
    for cx in (7.5, 72.5):
        for cy in (7.5, 72.5):
            relief(cx-2.25, cy-1, cx+2.25, cy+1, 1.5, "bronze")
            relief(cx-1, cy-2.25, cx+1, cy+2.25, 1.55, "bronze")
            relief(cx-.9, cy-.9, cx+.9, cy+.9, 2.25, "gilt", 1.55)
    return pieces


def clock_assets():
    """A five-metre dial with brass spandrels, a cream chapter ring, hour indices and two blued hands."""
    img=Image.new("RGB",(128,128),(57,61,61))
    d=ImageDraw.Draw(img)
    d.rectangle((0,0,79,79), fill=(51,70,65), outline=(34,43,43),width=2)
    d.rectangle((3,3,76,76),outline=(166,125,67),width=1)
    for cx,cy in ((7,7),(72,7),(7,72),(72,72)):
        d.ellipse((cx-2,cy-2,cx+2,cy+2),fill=(204,160,86),outline=(99,73,43))
    for r, fill in ((38,(46,40,34)),(37,(199,151,81)),(35,(103,73,43)),(34,(232,200,134)),
                    (33,(71,65,53)),(32,(233,220,185))):
        d.ellipse((39-r,39-r,40+r,40+r),fill=fill)
    def radial(deg,r):
        a=math.radians(deg-90)
        return round(39.5+math.cos(a)*r), round(39.5+math.sin(a)*r)
    for minute in range(60):
        d.line([radial(minute*6,31),radial(minute*6,27 if minute%5==0 else 30)],fill=(55,48,41),width=2 if minute%5==0 else 1)
    # Roman cardinal numerals with serifs, engraved directly into the enamel plate.
    def numeral(text,cx,cy):
        x=cx-(len(text)*4-1)//2
        for letter in text:
            if letter=="I":
                d.line((x+1,cy-3,x+1,cy+3),fill=(54,49,43));d.line((x,cy-3,x+2,cy-3),fill=(54,49,43));d.line((x,cy+3,x+2,cy+3),fill=(54,49,43))
            elif letter=="X":
                d.line((x,cy-3,x+3,cy+3),fill=(54,49,43));d.line((x+3,cy-3,x,cy+3),fill=(54,49,43))
            else:
                d.line((x,cy-3,x+2,cy+3,x+3,cy-3),fill=(54,49,43))
            x+=4
    for text,x,y in (("XII",40,17),("III",62,40),("VI",40,63),("IX",17,40)):
        numeral(text,x,y)
    for angle,r,w in ((305,18,4),(55,25,3)):
        d.polygon([radial(angle+90,w/2),radial(angle,r),radial(angle-90,w/2),radial(angle+180,5)],fill=(35,54,65))
    d.ellipse((37,37,42,42),fill=(206,159,85),outline=(75,59,44))
    texture=ASSETS/"textures/block/customs_clock_dial.png"; save_rgba(img,texture)
    metal=Image.new("RGB",(16,16))
    for py in range(16):
        for px in range(16):
            grain=(px*13+py*7+px*py)%7-3
            patina=4 if (px+py*2)%9<2 else 0
            metal.putpixel((px,py),(190+grain-patina,146+grain,77+grain+patina))
    save_rgba(metal,ASSETS/"textures/block/customs_clock_brass.png")
    def write(path,data):
        if "elements" in data:
            finish_elements(data["elements"])
        path.parent.mkdir(parents=True,exist_ok=True)
        path.write_text(json.dumps(data,separators=(",",":"))+"\n",encoding="utf8")
    variants={}
    for tile in range(25):
        u,v=(tile%5)*2,(tile//5)*2
        faces={direction:{"texture":"#stone","cullface":direction} for direction in ("up","down","west","east","south")}
        faces["north"]={"texture":"#dial","uv":[u,v,u+2,v+2],"cullface":"north"}
        name=f"jugcraft:block/customs_clock_tile_{tile}"
        write(ASSETS/f"models/block/customs_clock_tile_{tile}.json",{"textures":{"stone":"minecraft:block/white_terracotta",
              "dial":"jugcraft:block/customs_clock_dial","particle":"minecraft:block/white_terracotta",
              "stonework":"minecraft:block/polished_tuff","bronze":"minecraft:block/cut_copper",
              "gilt":"jugcraft:block/customs_clock_brass"},
              "elements":[{"from":[0,0,0],"to":[16,16,16],"faces":faces}]+clock_case(tile)})
        for rot,facing in enumerate(("north","east","south","west")):
            variants[f"facing={facing},tile={tile}"]={"model":name,"y":90*rot}
    write(ASSETS/"blockstates/customs_clock_tile.json",{"variants":variants})


if __name__ == "__main__":
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base",type=Path,default=DATA/"western_waterfront.json.gz")
    args=parser.parse_args()
    with gzip.open(args.base,"rt",encoding="utf8") as f:
        changes=make_changes(json.load(f))
    dest=DATA/"western_frontages.json.gz"
    dest.parent.mkdir(parents=True,exist_ok=True)
    with dest.open("wb") as out, gzip.GzipFile(filename="",mode="wb",fileobj=out,mtime=0,compresslevel=6) as packed:
        packed.write(json.dumps({"changes":changes},separators=(",",":")).encode())
    clock_assets()
    print(f"{len(changes):,} public frontage changes")
