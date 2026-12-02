"""Sculpted coquette Christmas trims. Each surface texel represents one Minecraft model pixel.

The owner's Holidayworks mistletoe, pink ornament, wall stocking and wreath inform the
silhouettes. All sculpture and pixel art here are original. The rose, berry, ivory and brass
come from the Christmas cottage palette. Positive Z is the mounting wall.
"""
from functools import lru_cache
from itertools import product
from math import atan2, cos, hypot
from pathlib import Path

from PIL import Image, ImageColor, ImageDraw


# Dark velvet folds, raspberry velvet, blush silk, linen, gold and winter greenery.
WINE, JAM, BERRY, ROSE = "#672b44", "#85374f", "#a64862", "#be6579"
PETAL, BLUSH, SHELL = "#d88a9b", "#ebb1b7", "#f9d6cc"
SHADE, CREAM, PEARL, GLEAM = "#b9a995", "#e4d3be", "#f6e8d6", "#fff6e6"
BRONZE, GOLD, HONEY = "#986339", "#c69753", "#edd18a"
SPRUCE, FIR, SAGE, TIP = "#344f45", "#507463", "#789681", "#a4b398"


def box(v, x0, y0, z0, x1, y1, z1, color):
    for p in product(range(x0, x1), range(y0, y1), range(z0, z1)):
        v[p] = color


def panel(v, polygon, z0, z1, color):
    """Draw the outline in front elevation, then give it depth."""
    mask = Image.new("1", (16, 16))
    ImageDraw.Draw(mask).polygon(polygon, fill=1)
    for x, y in product(range(16), repeat=2):
        if mask.getpixel((x, y)):
            for z in range(z0, z1):
                v[x,y,z] = color


def stroke(v, start, end, color):
    """Draw a continuous thread, including the edge between diagonal pixels."""
    count = max(abs(a-b) for a,b in zip(start,end))
    current = list(start)
    v[start] = color
    for i in range(1,count+1):
        target = [round(a+(b-a)*i/count) for a,b in zip(start,end)]
        for axis in range(3):
            if current[axis] != target[axis]:
                current[axis] = target[axis]
                v[tuple(current)] = color


def bead(v, x, y, z, color=CREAM, highlight=PEARL):
    box(v,x,y,z,x+2,y+2,z+2,color)
    v[x+1,y+1,z] = highlight


def velvet_bow():
    v = {}
    for mirror in (False,True):
        def side(points):
            return [(15-x if mirror else x,y) for x,y in points]
        def piece(points,start,end,color):
            panel(v,side(points),start,end,color)
        piece([(7,10),(4,9),(3,6),(1,2),(3,3),(4,1),(5,4),(7,7)],13,15,BERRY)
        piece([(2,2),(2,3),(3,3)],13,15,BERRY)
        piece([(6,8),(4,6),(3,4),(4,5)],12,13,ROSE)
        piece([(1,13),(3,14),(7,11),(7,9),(4,8),(1,9)],12,15,JAM)
        piece([(1,12),(2,14),(4,13),(6,11),(4,11),(2,12)],11,13,ROSE)
        piece([(1,11),(2,12),(4,11),(6,10),(4,10),(2,10)],11,13,WINE)
        piece([(2,9),(5,9),(6,10),(3,10)],11,13,BERRY)
    box(v,6,9,10,10,12,16,ROSE)
    box(v,7,10,10,8,12,11,PETAL)
    v[9,9,10] = JAM
    return v


def pearl_swag():
    v = {}
    for x in (0,14):
        box(v,x,12,13,x+2,14,16,BRONZE)
        bead(v,x,12,12,GOLD,HONEY)
    # Two garlands share the brass hooks. Their different sags leave air between them.
    strand = [12,11,10,10,9,9,8,8,8,8,9,9,10,10,11,12]
    for x,y in enumerate(strand):
        if x:
            stroke(v,(x-1,strand[x-1],14),(x,y,14),GOLD)
        if x%2==0:
            v[x,y,13] = PEARL
            v[x,y+1,13] = GLEAM
    strand = [12,10,8,7,6,5,4,4,4,4,5,6,7,8,10,12]
    for x,y in enumerate(strand):
        if x:
            stroke(v,(x-1,strand[x-1],13),(x,y,13),GOLD)
    for x,y in [(1,9),(3,6),(5,4),(7,3),(9,3),(11,5),(13,7)]:
        bead(v,x,y,12)
    # The central bow suspends a nacre drop.
    panel(v,[(5,5),(6,5),(7,4),(8,4),(10,5),(10,4),(8,3),(7,3),(5,4)],10,12,ROSE)
    v[8,4,10]=BLUSH
    v[8,2,11]=GOLD
    bead(v,7,0,11,BLUSH,SHELL)
    # Small ribbon bows tie the ends over the exposed brass mounting pins.
    for x in (0,12):
        panel(v,[(x,13),(x+1,12),(x+2,12),(x+3,13),(x+3,12),(x+2,11),(x+1,11),(x,12)],12,14,ROSE)
        v[x+1,12,12]=BLUSH
    return v


def ballet_stocking():
    v = {}
    box(v,10,13,14,11,16,16,GOLD)
    box(v,9,13,14,10,14,16,GOLD)
    sock=[(7,12),(12,12),(11,7),(10,5),(10,3),(8,2),(5,1),(2,1),(1,2),(1,3),(3,4),(6,5),(7,7)]
    panel(v,sock,12,15,PETAL)
    panel(v,[(7,12),(8,11),(8,7),(7,5),(5,4),(3,3),(2,3),(2,2),(5,2),(8,4),(9,7),(9,12)],11,13,BLUSH)
    for a,b in [((7,11,11),(10,8,11)),((11,11,11),(8,8,11)),((8,8,11),(10,6,11)),((10,8,11),(8,6,11))]:
        stroke(v,a,b,ROSE)
    panel(v,[(2,4),(3,4),(4,2),(5,1),(3,1),(1,2),(1,3)],11,13,SHELL)
    panel(v,[(6,11),(7,12),(12,12),(13,11),(12,10),(7,10)],11,16,CREAM)
    stroke(v,(7,12,11),(12,12,11),PEARL)
    for x in (7,9,11): v[x,10,11]=GLEAM
    # Satin bow at the ankle with short free tails.
    panel(v,[(8,6),(10,5),(12,6),(12,5),(11,4),(12,3),(11,3),(10,4),(9,3),(9,4),(8,5)],10,12,BERRY)
    v[10,5,10]=HONEY
    return v


def bottlebrush_tree():
    v={}
    box(v,5,0,5,11,1,11,BRONZE)
    box(v,5,1,5,11,3,11,JAM)
    box(v,6,3,6,10,4,10,GOLD)
    box(v,7,4,7,9,6,9,BRONZE)
    for x in (5,7,9):
        v[x,2,5]=GOLD
        v[x,2,10]=GOLD
    # Dyed bottlebrush bristles lighten from cranberry shadows to pale silk and frost.
    for y,radius in [(4,4.55),(5,4.95),(6,4.05),(7,4.1),(8,3.35),(9,3.6),(10,2.65),(11,2.8),(12,1.95),(13,1.4)]:
        shadow,mid,light = ((BERRY,ROSE,PETAL) if y<7 else
                            (ROSE,PETAL,BLUSH) if y<10 else (PETAL,BLUSH,SHELL))
        for x,z in product(range(3,13),repeat=2):
            d=hypot(x-7.5,z-7.5)
            if d<=radius:
                pattern=(x*7+z*5+y*3)%13
                if d>radius-1 and pattern<3:
                    color = PEARL
                elif d>radius-1 and pattern<9:
                    color = light
                else:
                    color = shadow if y%2==0 and pattern<8 else mid
                v[x,y,z] = color
    for x,y,z in [(6,7,4),(10,5,4),(5,5,10),(10,9,7),(8,11,5),(9,8,10),(4,6,8)]:
        v[x,y,z]=GOLD if (x+y)%2 else SHELL
    box(v,7,13,7,9,15,9,GOLD)
    v[8,14,7]=HONEY
    return v


def lace_tree_skirt():
    v={}
    for x,z in product(range(16),repeat=2):
        dx,dz=x-7.5,z-7.5
        radius=hypot(dx,dz)
        angle=atan2(dz,dx)
        lobes=cos(12*angle)
        if radius<1.5 or radius>7.65+.40*lobes:
            continue
        # Embroidered scallops with pinhole cutwork, a split at the rear and two little clasps.
        if dx==.5 and dz>3:
            continue
        if radius>6.0 and lobes<-.35 and (x+z)%2==0:
            continue
        if radius>6.9+.45*lobes: color=PEARL
        elif radius>5.85+.40*lobes: color=CREAM if lobes>-.3 else BLUSH
        elif radius<2.5: color=GOLD
        elif cos(8*angle)>.92: color=PETAL
        else: color=ROSE if cos(8*angle)<-.8 else BERRY
        v[x,0,z]=color
    for z in (11,13): v[8,0,z]=HONEY
    return v


def rosebud_baubles():
    v={}
    box(v,7,14,7,9,16,9,BRONZE)
    for x,y,z,r in ((4,6,7,2.5),(8,3,9,2.9),(12,8,8,2.1)):
        stroke(v,(8,14,8),(x,13,z),GOLD)
        stroke(v,(x,13,z),(x,y+int(r)+1,z),HONEY)
        box(v,x-1,y+int(r),z-1,x+1,y+int(r)+1,z+1,GOLD)
        for i,j,k in product(range(-3,4),repeat=3):
            if i*i+(j/.96)**2+k*k<=r*r:
                color=JAM if j<0 else PETAL if j>0 else ROSE
                if j>=1 and i*k>0: color=SAGE
                v[x+i,y+j,z+k]=color
        outline=[(-1,1),(0,1),(1,1),(1,0),(1,-1),(0,-1),(-1,-1),(-1,0),(0,0)]
        for step,(dx,dy) in enumerate(outline):
            for sign in (-1,1):
                zs=[k for i,j,k in v if i==x+dx and j==y+dy and abs(k-z)<=r]
                if zs:
                    k=min(zs) if sign<0 else max(zs)
                    v[x+dx,y+dy,k]=[BLUSH,BLUSH,ROSE,BERRY,JAM,ROSE,PETAL,PETAL,WINE][step]
        v[x,y+int(r),z]=GOLD
    return v


def fairy_topper():
    v={}
    # Bell-shaped socket below the fairy fits a tree leader or rests flat on a mantel.
    box(v,6,0,6,10,1,10,GOLD)
    box(v,7,1,7,9,4,9,HONEY)
    for mir in (False,True):
        def wing(points,z0,z1,color):
            panel(v,[(15-x if mir else x,y) for x,y in points],z0,z1,color)
        wing([(1,13),(2,13),(4,12),(6,10),(7,8),(6,7),(3,8),(2,10)],9,10,CREAM)
        wing([(1,13),(2,12),(3,10),(6,8),(4,9),(3,11)],9,10,SHELL)
        wing([(1,7),(3,8),(6,8),(7,7),(5,5),(3,5)],9,10,PETAL)
    panel(v,[(7,6),(8,6),(9,5),(11,4),(11,3),(4,3),(4,4),(6,5)],6,10,BLUSH)
    box(v,6,5,6,10,8,9,BERRY)
    box(v,6,8,6,10,11,9,SHELL)
    box(v,6,10,6,10,12,9,GOLD)
    box(v,7,12,7,9,13,9,BRONZE)
    box(v,6,11,6,7,13,7,HONEY)
    v[7,9,6]=JAM
    v[9,9,6]=JAM
    for x,y in ((4,3),(6,4),(8,3),(10,4)): v[x,y,6]=PEARL
    stroke(v,(6,7,7),(4,6,6),SHELL)
    stroke(v,(9,7,7),(12,9,7),SHELL)
    stroke(v,(12,8,7),(13,12,7),GOLD)
    panel(v,[(12,13),(13,14),(14,13),(13,12)],7,8,HONEY)
    return v


def velvet_wreath():
    v={}
    for x,y in product(range(1,15),repeat=2):
        dx,dy=x-7.5,y-7.5
        d=hypot(dx,dy)
        if 3.65<=d<=6.8:
            angle=atan2(dy,dx)
            ridge=cos(7*angle+1.15*d)
            start=12 if 4.2<d<6.2 else 13
            for z in range(start,16):
                color=SPRUCE if d<4.35 else FIR if ridge<0 else SAGE
                if cos(4*angle+1.1*d)>.65: color=ROSE if ridge>.4 else JAM
                v[x,y,z]=color
    for x,y in [(3,7),(10,12),(12,6),(7,2)]:
        v[x,y,12]=PEARL
        v[x+1,y,12]=GOLD
    panel(v,[(4,14),(5,15),(7,14),(8,13),(10,15),(11,15),(12,14),(11,12),(9,12),(10,10),(8,11),(7,10),(7,12),(5,12)],10,13,BERRY)
    stroke(v,(5,14,10),(7,13,10),PETAL)
    stroke(v,(9,13,10),(11,14,10),PETAL)
    v[8,13,10]=HONEY
    return v


def heart_locket():
    v={}
    # Domed enamel on both faces of a gold frame. The gold loop suspends a short chain.
    box(v,7,14,7,9,16,9,GOLD)
    box(v,7,11,7,8,15,8,HONEY)
    panel(v,[(6,12),(7,13),(8,13),(9,12),(9,10),(8,10),(8,12),(7,12),(7,10),(6,10)],7,9,BRONZE)
    panel(v,[(2,9),(3,11),(5,11),(7,10),(8,10),(10,11),(12,11),(13,9),(13,7),(11,5),(8,2),(7,2),(4,5),(2,7)],6,10,GOLD)
    pts=[(3,9),(4,10),(5,10),(7,9),(8,9),(10,10),(12,9),(12,7),(8,3),(7,3),(3,7)]
    panel(v,pts,5,11,BERRY)
    for z in (5,10):
        stroke(v,(4,9,z),(5,9,z),BLUSH)
        stroke(v,(5,10,z),(6,9,z),PETAL)
        stroke(v,(10,5,z),(8,3,z),JAM)
        v[7,7,z]=GOLD
        v[8,7,z]=HONEY
        v[8,6,z]=GOLD
    return v


def mistletoe():
    v={}
    box(v,7,14,7,9,16,9,BRONZE)
    stroke(v,(8,14,8),(8,7,8),FIR)
    stroke(v,(8,11,8),(4,8,7),SAGE)
    stroke(v,(8,10,8),(12,7,9),SAGE)
    stroke(v,(8,9,8),(6,4,8),FIR)
    def leaf(points,z,vein,light):
        panel(v,points,z,z+2,FIR if light else SPRUCE)
        (x0,y0),(x1,y1)=vein
        stroke(v,(x0,y0,z),(x1,y1,z),TIP if light else SAGE)
    leaf([(5,9),(3,10),(1,10),(1,8),(2,7),(4,7)],7,((2,9),(4,8)),True)
    leaf([(4,8),(5,7),(5,5),(3,3),(2,4),(2,6)],6,((4,7),(3,5)),False)
    leaf([(6,5),(7,4),(7,2),(5,0),(4,1),(4,3)],8,((6,4),(5,2)),True)
    leaf([(8,8),(10,7),(11,5),(11,3),(9,3),(8,5)],7,((9,7),(10,4)),True)
    leaf([(11,8),(13,9),(14,9),(14,7),(13,6),(11,6)],9,((12,7),(14,8)),False)
    leaf([(12,7),(14,6),(15,5),(15,3),(13,3),(12,5)],9,((13,6),(14,4)),True)
    bead(v,5,7,5)
    bead(v,7,6,5,SHADE,PEARL)
    bead(v,10,8,7)
    panel(v,[(5,13),(6,13),(8,12),(10,13),(11,13),(11,12),(9,11),(10,10),(9,10),(8,11),(7,10),(6,9),(6,11),(5,12)],6,8,ROSE)
    v[8,12,6]=BLUSH
    return v


SCULPTS = {
    "velvet_tree_bow": velvet_bow,
    "pearl_swag": pearl_swag,
    "ballet_stocking": ballet_stocking,
    "bottlebrush_tree": bottlebrush_tree,
    "lace_tree_skirt": lace_tree_skirt,
    "rosebud_baubles": rosebud_baubles,
    "fairy_topper": fairy_topper,
    "velvet_wreath": velvet_wreath,
    "heart_locket": heart_locket,
    "mistletoe": mistletoe,
}

def solid_boxes(voxels, sweep):
    """Merge adjoining colored voxels into closed boxes. Color changes live in the UVs."""
    remaining=set(voxels)
    solids=[]
    for start in sorted(voxels,key=lambda p:tuple(p[a] for a in reversed(sweep))):
        if start not in remaining:
            continue
        end=[i+1 for i in start]
        for axis in sweep:
            while end[axis]<16:
                slices=[range(start[i],end[i]) for i in range(3)]
                slices[axis]=[end[axis]]
                if not all(p in remaining for p in product(*slices)):
                    break
                end[axis]+=1
        remaining.difference_update(product(*(range(a,b) for a,b in zip(start,end))))
        solids.append((start,tuple(end)))
    return solids


FACE_STEPS = {
    "north":(0,0,-1), "south":(0,0,1), "west":(-1,0,0),
    "east":(1,0,0), "up":(0,1,0), "down":(0,-1,0),
}


def face_pixels(face, start, end):
    x,y,z=(range(a,b) for a,b in zip(start,end))
    if face=="north": return [[(i,j,z[0]) for i in reversed(x)] for j in reversed(y)]
    if face=="south": return [[(i,j,z[-1]) for i in x] for j in reversed(y)]
    if face=="west": return [[(x[0],j,k) for k in z] for j in reversed(y)]
    if face=="east": return [[(x[-1],j,k) for k in reversed(z)] for j in reversed(y)]
    if face=="up": return [[(i,y[-1],k) for i in x] for k in z]
    return [[(i,y[0],k) for i in x] for k in reversed(z)]


def pack_swatches(tiles):
    """One texel per sculpted voxel with a one-texel extruded gutter around each face."""
    ordered=sorted(tiles,key=lambda tile:(-len(tile),-len(tile[0]),tile))
    for size in (32,64,128,256):
        left=top=row_height=0
        spots={}
        for tile in ordered:
            w,h=len(tile[0]),len(tile)
            if left+w+2>size:
                top+=row_height
                left=row_height=0
            if top+h+2>size:
                break
            spots[tile]=(left+1,top+1)
            left+=w+2
            row_height=max(row_height,h+2)
        else:
            break
    else:
        raise ValueError("A single decoration exceeds the texture atlas budget")
    image=Image.new("RGB",(size,size),ROSE)
    pixels=image.load()
    for tile,(left,top) in spots.items():
        h,w=len(tile),len(tile[0])
        for i,j in product(range(-1,w+1),range(-1,h+1)):
            color=tile[min(h-1,max(0,j))][min(w-1,max(0,i))]
            pixels[left+i,top+j]=ImageColor.getrgb(color)
    return image,spots


@lru_cache(maxsize=None)
def sculpted(name):
    voxels=SCULPTS[name]()
    assert all(all(0<=a<16 for a in p) for p in voxels),name
    axes=((0,1,2),(0,2,1),(1,2,0),(1,0,2),(2,1,0),(2,0,1))
    solids=min((solid_boxes(voxels,sweep) for sweep in axes),key=len)
    tiles=set()
    elements=[]
    for start,end in solids:
        faces={}
        for face,step in FACE_STEPS.items():
            rows=face_pixels(face,start,end)
            if all(tuple(p[i]+step[i] for i in range(3)) in voxels for row in rows for p in row):
                continue
            tile=tuple(tuple(voxels[p] for p in row) for row in rows)
            tiles.add(tile)
            faces[face]=tile
        # Keeping fully buried boxes in the union also documents why omitted faces are closed.
        yscale=.5 if name=="lace_tree_skirt" else 1
        elements.append({"from":[start[0],start[1]*yscale,start[2]],"to":[end[0],end[1]*yscale,end[2]],"faces":faces})
    image,spots=pack_swatches(tiles)
    unit=16/image.width
    for element in elements:
        for face,tile in element["faces"].items():
            x,y=spots[tile]
            w,h=len(tile[0]),len(tile)
            element["faces"][face]={"uv":[v*unit for v in (x,y,x+w,y+h)],"texture":"#art"}
    tex="jugcraft:block/coquette_"+name
    particle="spruce_leaves" if name in ("mistletoe","velvet_wreath") else "pink_wool"
    gui={"rotation":[10,162,0],"translation":[0,0,0],"scale":[.9,.9,.9]}
    if name in ("lace_tree_skirt","bottlebrush_tree"):
        gui={"rotation":[40 if name=="lace_tree_skirt" else 20,155,0],
             "translation":[0,3.5 if name=="lace_tree_skirt" else 0,0],"scale":[.9,.9,.9]}
    model={"parent":"minecraft:block/block","textures":{"art":tex,"particle":"minecraft:block/"+particle},
           "display":{"gui":gui},"elements":elements}
    return model,image


def models(write,assets):
    from copy import deepcopy
    for name in SCULPTS:
        write(assets/"models"/"block"/("coquette_"+name+".json"),deepcopy(sculpted(name)[0]))


def draw_all(save):
    for name in SCULPTS:
        save(sculpted(name)[1],"block","coquette_"+name)


if __name__=="__main__":
    from asset_png import save_rgba
    from model_writer import write
    assets=Path(__file__).resolve().parents[1]/"src/main/resources/assets/jugcraft"
    models(write,assets)
    draw_all(lambda image,group,name: save_rgba(image,assets/"textures"/group/(name+".png")))


