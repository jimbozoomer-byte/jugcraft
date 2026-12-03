"""Bake the owner's spiral-lit boulevard lamp, candy-cane postbox and joined fir swags.

The boulevard keeps the existing seven-cell frame. Shelf-scale greenery and enamel
use two voxels per model pixel. All surfaces, including the backs, are baked from
the solid sculpt; adjacent leaves and fittings share no internal quads.
"""
from math import cos, pi, sin

from PIL import Image

from asset_png import save_rgba
from peppermint_lamps import ASSETS, DIRECTIONS, lamp_voxels, rectangles, write
from street_lamps import CELLS


LAMP = "garland_boulevard_lamp"
MAIL = "candy_cane_postbox"
SWAG = "evergreen_light_swag"
FACING = ("north", "east", "south", "west")
GLOW = {"amber", "warm", "ruby", "sapphire", "goldbulb", "mintbulb"}
COLOUR = {
    "timber": (108, 66, 38), "iron": (43, 48, 48), "brass": (186, 133, 50),
    "pine": (28, 68, 48), "needle": (39, 90, 56), "shoot": (62, 112, 68),
    "bow": (162, 35, 44), "fold": (114, 31, 40), "selvedge": (195, 50, 50),
    "berry": (176, 44, 42), "amber": (255, 218, 156), "warm": (255, 237, 177),
    "ruby": (232, 56, 54), "sapphire": (69, 141, 216), "goldbulb": (255, 203, 69),
    "mintbulb": (94, 205, 145), "enamel": (168, 43, 46), "panel": (113, 30, 36),
    "slot": (56, 33, 34), "cream": (244, 226, 201), "stone": (126, 124, 119),
}


def box(sculpt, x, y, z, X, Y, Z, material):
    for px in range(x, X):
        for py in range(y, Y):
            for pz in range(z, Z):
                sculpt[px, py, pz] = material


def trace(sculpt, start, end, material):
    """Face-connected pixel line, including its end voxels."""
    p = list(start)
    sculpt[tuple(p)] = material
    steps = max(abs(a-b) for a, b in zip(start, end))
    for i in range(1, steps+1):
        for axis, (a, b) in enumerate(zip(start, end)):
            p[axis] = round(a + (b-a)*i/steps)
            sculpt[tuple(p)] = material


def lamp():
    voxels = lamp_voxels(True, bare_frame=True)
    for (x, y, z), old in list(voxels.items()):
        if old in {"red", "ivory", "fir"}:
            voxels[x, y, z] = "timber" if y < 64 else "iron"

    # A real helical rope of fir, with staggered offshoots and lamps visible on
    # every side. The crook and glass remain clear of the walking space.
    previous = None
    for y in range(6, 66):
        angle = (y-6)*2*pi/17
        cx = round(23.5 + 3.7*cos(angle))
        cz = round(7.5 + 3.7*sin(angle))
        if previous:
            trace(voxels, previous, (cx,y,cz), "pine")
        box(voxels,cx-1,y,cz-1,cx+2,y+2,cz+2,"pine")
        if y%2 == 0:
            tip = round(23.5+5.2*cos(angle+.13)), y+1, round(7.5+5.2*sin(angle+.13))
            trace(voxels,(cx,y,cz),tip,"needle" if y%6 else "shoot")
        if y%4 == 2:
            ix, iz = round(23.5+5.2*cos(angle)), round(7.5+5.2*sin(angle))
            trace(voxels,(cx,y,cz),(ix,y,iz),"brass")
            bulb = ("ruby","goldbulb","sapphire","mintbulb","warm")[(y//4)%5]
            voxels[ix,y-1,iz] = bulb
            voxels[ix,y,iz] = bulb
        previous = cx,y,cz

    # Square, broad honey-glass panes inside a black carriage frame.
    box(voxels,7,63,7,9,68,9,"iron")
    box(voxels,5,64,5,11,65,11,"iron")
    box(voxels,3,63,3,13,64,13,"iron")
    box(voxels,2,62,2,14,63,14,"iron")
    box(voxels,3,54,3,13,62,13,"amber")
    for x in (3,12):
        for z in (3,12):
            box(voxels,x,54,z,x+1,62,z+1,"iron")
    box(voxels,2,53,2,14,54,14,"iron")
    box(voxels,4,52,4,12,53,12,"brass")
    box(voxels,6,51,6,10,52,10,"iron")
    # Sculpt two open ribbon loops, their folded insides, and forked tails.
    for side in (-1,1):
        def ribbon(distance, y, width, colour):
            x = 7-distance if side < 0 else 8+distance
            box(voxels,x,y,5,x+1,y+width,11,colour)
        for d, y, height, mat in (
            (0,51,2,"bow"),(1,50,3,"bow"),(2,50,1,"fold"),(2,52,2,"selvedge"),
            (3,50,1,"fold"),(3,53,1,"bow"),(4,50,4,"bow"),(5,51,3,"selvedge"),
            (1,49,2,"fold"),(2,48,2,"bow"),(3,48,1,"selvedge")
        ):
            ribbon(d,y,height,mat)
    box(voxels,7,50,4,9,53,12,"bow")
    return voxels


def postbox():
    v = {}
    box(v,10,0,2,22,2,14,"stone")
    box(v,12,2,4,20,3,12,"cream")
    box(v,13,3,5,19,21,11,"cream")
    # Candy winds continuously around all four sides of the square post.
    for x,y,z in list(v):
        if 3 <= y < 21:
            perimeter = x-13 if z==5 else 5+z-5 if x==18 else 10+18-x if z==10 else 15+10-z
            if (y+perimeter//2)%7 < 3:
                v[x,y,z] = "enamel"
    box(v,12,19,4,20,21,12,"brass")
    box(v,8,20,1,24,22,15,"brass")
    box(v,7,22,1,25,30,15,"enamel")
    box(v,8,30,2,24,31,14,"panel")
    box(v,9,31,3,23,32,13,"cream")
    # Raised gilt door frame and recessed enamel inset with letter slot and lock.
    box(v,7,22,0,25,30,1,"brass")
    box(v,9,23,0,23,29,1,"panel")
    box(v,11,27,0,21,28,1,"slot")
    box(v,15,24,0,17,26,1,"brass")
    for x in (7,24):
        box(v,x,23,2,x+1,29,14,"brass")
        box(v,x,24,3,x+1,28,13,"panel")
    box(v,9,23,14,23,29,15,"panel")
    return v


def swag(left, right):
    v = {}
    for x in range(32):
        height = round(23 - 6.5*sin(pi*x/31))
        box(v,x,height-2,10,x+1,height+2,16,"pine")
        if x%2 == 0:
            # Herringbone sprays fan in from the two tied points of the swag.
            toward = 1 if x<16 else -1
            end = max(0,min(31,x+3*toward))
            shade = "shoot" if x%6==2 else "needle"
            trace(v,(x,height-1,12),(end,height+2,9),shade)
            trace(v,(x,height,12),(end,height-3,10),"needle")
        if x in (3,12,22,29):
            box(v,x-1,height-1,9,x+1,height+1,11,"berry")
        if x in (6,15,25):
            box(v,x,height,9,x+2,height+2,11,"brass")
            box(v,x,height-1,8,x+2,height+1,10,"warm")
    # Inside a joined run the branches meet at identical height and depth;
    # only the two actual free ends get a tie, head of a nail and hanging tips.
    for x, joined, inward in ((1,left,1),(30,right,-1)):
        if joined:
            continue
        box(v,x-1,21,10,x+1,25,15,"fold")
        box(v,x-1,23,9,x+1,25,11,"bow")
        v[x,24,9] = "brass"
        trace(v,(x,21,12),(x+inward,17,11),"pine")
        trace(v,(x+inward,17,11),(x+2*inward,17,10),"needle")
    return v


def pigment(material, pos, face, lit, brass):
    x,y,z = pos
    u,v = (x+z,15-y) if face not in ("up","down") else (x,z)
    if material == "brass":
        return brass.getpixel((u%16,v%16))
    rgb = COLOUR[material]
    speckle = ((u*37+v*29+x*y*3)%9)-4
    if material in {"needle","shoot","pine"}:
        speckle += 10 if (u+2*v)%5==1 else -3
    elif material == "timber":
        speckle += (8 if (u+v//9)%5==0 else -5)
    elif material == "amber":
        speckle = 8 if u%8 < 2 else 1
    if material in GLOW and not lit:
        rgb = tuple(int(channel*.47) for channel in rgb)
    return tuple(max(0,min(255,channel+speckle)) for channel in rgb)


def bake(name, voxels, *, boulevard=False, half_pixel=False, offset_z=0):
    # The existing surface mesher splits x/y into 16-pixel tiles and projects z
    # within one tile. The two small props use a 16-voxel-deep local layer.
    assert all(0<=z<16 for _,_,z in voxels)
    mask = {p: "glass" if material in GLOW else "solid" for p,material in voxels.items()}
    faces = sorted(rectangles(mask), key=lambda f: (-f[4],-f[3]))
    size = 64
    while True:
        slots = []
        ox = oy = shelf = 0
        for _,_,_,w,h,_,_ in faces:
            if ox+w+2 > size:
                ox=0
                oy+=shelf
                shelf=0
            if oy+h+2 > size:
                break
            slots.append((ox+1,oy+1))
            ox+=w+2
            shelf=max(shelf,h+2)
        if len(slots)==len(faces):
            break
        size*=2
    brass = Image.open(ASSETS/"textures/block/deepstead_hammered_brass.png").convert("RGB")
    states = (True,False) if boulevard else (True,)
    for lit in states:
        suffix = "" if lit else "_off"
        atlas = Image.new("RGB",(size,size),COLOUR["pine"])
        sections = [[] for _ in CELLS] if boulevard else [[]]
        item = []
        for (cell,side,glow,w,h,pixels,(a,b)),(ox,oy) in zip(faces,slots):
            for dy in range(-1,h+1):
                for dx in range(-1,w+1):
                    pos = pixels[min(max(dy,0),h-1)*w+min(max(dx,0),w-1)]
                    atlas.putpixel((ox+dx,oy+dy),pigment(voxels[pos],pos,side,lit,brass))
            uv = [n*16/size for n in (ox,oy,ox+w,oy+h)]
            axis = next(i for i,d in enumerate(DIRECTIONS[side]) if d)
            low,high = list(a),list(b)
            low[axis]=high[axis]=b[axis] if DIRECTIONS[side][axis]>0 else a[axis]
            surface = {"faces": {side: {"texture":"#skin","uv":uv}}}
            if glow and lit:
                surface["light_emission"] = 13
            if boulevard:
                origin = (cell[0]*16,cell[1]*16,0)
                part = CELLS.index(cell)
                sections[part].append({**surface, "from":[i-j for i,j in zip(low,origin)],"to":[i-j for i,j in zip(high,origin)]})
                def miniature(p):
                    return [8+(p[0]-16)*.1875, .5+p[1]*.1875, 8+(p[2]-8)*.1875]
                if lit:
                    item.append({**surface,"from":miniature(low),"to":miniature(high)})
            else:
                scale = .5 if half_pixel else 1
                def placed(p):
                    return [p[0]*scale,p[1]*scale,offset_z+p[2]*scale]
                sections[0].append({**surface,"from":placed(low),"to":placed(high)})
        tex = "jugcraft:block/"+name+suffix
        save_rgba(atlas, ASSETS/f"textures/block/{name}{suffix}.png")
        textures = {"skin":tex,"particle":"jugcraft:block/deepstead_hammered_brass" if name!=SWAG and not name.startswith(SWAG+"_") else "minecraft:block/spruce_leaves"}
        def model(elements):
            return {"parent":"minecraft:block/block","textures":textures,"elements":elements}
        for i, elements in enumerate(sections):
            segment = "_"+str(i) if boulevard else ""
            assert elements
            write(ASSETS/f"models/block/{name}{segment}{suffix}.json",model(elements))
        if boulevard and lit:
            inventory = model(item)
            inventory["display"]={"gui":{"rotation":[12,18,0],"scale":[1,1,1]}}
            write(ASSETS/f"models/item/{name}.json",inventory)


def states_and_item(name, variants, item_model):
    write(ASSETS/f"blockstates/{name}.json",{"variants":variants})
    write(ASSETS/f"items/{name}.json",{"model":{"type":"minecraft:model","model":item_model}})


def main():
    bake(LAMP,lamp(),boulevard=True)
    variants = {}
    for index,facing in enumerate(FACING):
        for part in range(len(CELLS)):
            for lit in ("true","false"):
                part_name = f"{LAMP}_{part}" + ("_off" if lit=="false" else "")
                variants[f"facing={facing},lit={lit},part={part}"]={"model":"jugcraft:block/"+part_name,"y":index*90}
    states_and_item(LAMP,variants,"jugcraft:item/"+LAMP)
    bake(MAIL,postbox(),half_pixel=True,offset_z=4)
    states_and_item(MAIL,{"facing="+facing:{"model":"jugcraft:block/"+MAIL,"y":i*90}
                          for i,facing in enumerate(FACING)},"jugcraft:block/"+MAIL)
    variants = {}
    for left in (False,True):
        for right in (False,True):
            suffix = ("_left" if left else "")+("_right" if right else "")
            part_name = SWAG+suffix
            bake(part_name,swag(left,right),half_pixel=True,offset_z=8)
            for i,facing in enumerate(FACING):
                key = f"facing={facing},left={str(left).lower()},right={str(right).lower()}"
                variants[key]={"model":"jugcraft:block/"+part_name,"y":i*90}
    states_and_item(SWAG,variants,"jugcraft:block/"+SWAG)


if __name__ == "__main__":
    main()
