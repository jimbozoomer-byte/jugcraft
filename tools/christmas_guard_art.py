"""Holiday sentries, sculpted in half-model pixels. Geometry, texture and inventory portrait share one pattern.

Biscuit and royal icing draw on the owner's jims caves/textures/entity/gingerbread_man/
gingerbread_man_{0,holiday}.png and the spice cookie in cookie_plate_art.py.
The soldier uses cherry lacquer, indigo, ivory and aged brass from the Christmas cottage.
"""
from functools import lru_cache
from math import cos, radians, sin
from pathlib import Path

from PIL import Image, ImageDraw
from asset_png import save_rgba
from model_writer import write as write_model

ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/jugcraft"
COOKIE = "gingerbread_man_guard"
SOLDIER = "toy_soldier_guard"
# Shadow, middle, lit. Each box is unwrapped at one texel per half-model pixel.
PALETTE = {
    "crumb": ("8d4324", "b46936", "d58e50"), "edge": ("783c25", "9b542c", "bc763d"),
    "sugar": ("d6c9bb", "fff0d8", "fffbed"), "cocoa": ("422b28", "58312a", "784238"),
    "berry": ("90263e", "c43e50", "f07979"), "mint": ("245450", "4a9e8a", "a2d1b8"),
    "lacquer": ("7a2534", "b53543", "de5357"), "brass": ("99632e", "d39c48", "ffda85"),
    "navy": ("202435", "354058", "535b75"), "boot": ("29232c", "493941", "69515a"),
    "wood": ("a46c52", "dfab83", "f7d0a7"), "hair": ("473135", "6c4942", "926046"),
}


def rgb(material, tone=1):
    return tuple(bytes.fromhex(PALETTE[material][tone]))


def blend(color, target, amount):
    return tuple(round(a + (b-a)*amount) for a,b in zip(color,target))


class Figurine:
    def __init__(self):
        self.parts = {}
        self.paint = []

    def joint(self, name, parent, xyz, roll=0):
        self.parts[name] = {"name": name, "parent": parent, "pose": [*xyz, 0, 0, roll], "cubes": []}

    def cube(self, parent, at, size, material, panel=None):
        cube = {"box": [*at, *size], "inflate": [0, 0, 0], "mirror": False}
        self.parts[parent]["cubes"].append(cube)
        self.paint.append((cube, material, panel))


def cookie_face(x, y):
    # Y increases down the face. Little piped brows, chocolate-chip eyes and an asymmetric smile.
    if (x,y) in ((3,4),(4,3),(5,3),(13,3),(14,3),(15,4)):
        return rgb("sugar")
    if (x in (4,5,13,14) and y in (6,7,8)):
        return rgb("sugar",2) if (x,y) in ((4,6),(13,6)) else rgb("cocoa",0)
    if (x in (2,3,15,16) and y in (9,10)):
        return rgb("berry",2)
    if (x,y) in ((5,10),(6,11),(7,12),(8,12),(9,12),(10,12),(11,12),(12,11),(13,10),(13,9)):
        return rgb("sugar",2)
    if (x,y) in ((8,9),(9,9)):
        return rgb("edge",1)


def soldier_face(x, y):
    if ((2 <= x <= 4 or 7 <= x <= 9) and y == 3):
        return rgb("hair",0)
    if (x in (3,8) and y in (5,6)):
        return rgb("navy",0)
    if (x in (2,9) and y == 5):
        return rgb("sugar")
    if (x in (1,2,9,10) and y in (7,8)):
        return rgb("berry",2)
    if y == 10 and 4 <= x <= 7:
        return rgb("hair",1)


def icing_cuff(x,y):
    if y == (1,1,2,3,2,1)[x % 6]:
        return rgb("sugar",2)


def tunic(x,y):
    if x == y-1 or x == y:
        return rgb("sugar")
    if x in (3,8) and y in (4,7,10):
        return rgb("brass",2)
    if 3 <= x <= 8 and y in (5,8):
        return rgb("brass",1)


def gingerbread():
    m=Figurine()
    m.joint("body","$mesh",(0,24-19,0))
    # A flattened cookie silhouette with a browned edge around its softly stepped outline.
    m.cube("body",(-5,-13,-3),(10,2,6),"crumb")
    m.cube("body",(-7,-11,-3),(14,5,6),"crumb")
    m.cube("body",(-6,-6,-3),(12,4,6),"crumb")
    m.cube("body",(-7,-2,-3),(14,4,6),"crumb")
    m.joint("head","body",(0,-12,0))
    for left,y,width,height in ((5,-17,8,1),(3,-16,12,2),(1,-14,16,2),(0,-12,18,8),
                                (1,-4,16,2),(3,-2,12,2),(5,0,8,1)):
        m.cube("head",(left-9,y,-4),(width,height,8),"crumb",(cookie_face,left,y+17))
    # Side-to-side piped sugar motif on the reverse, as on the cuff trim.
    m.cube("body",(-4,-10,3),(8,2,1),"sugar")
    m.cube("body",(-3,-2,3),(6,2,1),"sugar")
    # A bow with two knotted loops and three raised candy coat buttons.
    for side in (-1,1):
        m.cube("body",(side*3-2,-13,-5),(4,3,2),"berry")
    m.cube("body",(-1,-12,-6),(2,2,3),"berry")
    for y,material in ((-8,"mint"),(-4,"berry"),(0,"mint")):
        m.cube("body",(-1,y,-4),(3,2,1),material)
    for side,limb in ((-1,"right"),(1,"left")):
        joint=limb+"_arm"
        m.joint(joint,"body",(side*6,-10,0),-side*.25)
        m.cube(joint,(-2,-1,-2),(5,5,5),"crumb")
        m.joint(limb+"_forearm",joint,(0,4,0))
        fore=limb+"_forearm"
        m.cube(fore,(-2,0,-2),(5,5,5),"crumb",(icing_cuff,0,0))
        m.cube(fore,(-1,5,-2),(4,2,5),"crumb")
        leg=limb+"_leg"
        m.joint(leg,"body",(side*3.8,1,0))
        m.cube(leg,(-3,0,-2.5),(6,7,5),"crumb")
        m.joint(limb+"_shin",leg,(0,7,0))
        shin=limb+"_shin"
        m.cube(shin,(-3,0,-2.5),(6,6,5),"crumb",(icing_cuff,0,0))
        m.cube(shin,(-3,6,-3.5),(6,4,6),"crumb")
        m.cube(shin,(-2,10,-3.5),(5,1,6),"edge")
    # Candy buckler fixed to the outside of the left wrist. Candy stripes spiral into its boss.
    def spiral(x,y):
        import math
        dx,dy=x-4,y-4
        turn=(math.atan2(dy,dx)*3.0/math.pi+.34*math.hypot(dx,dy))%1
        return rgb("berry",1 if x>=2 else 2) if turn<.43 else rgb("sugar")
    for off,y,w,h in ((2,-1,5,1),(1,0,7,1),(0,1,9,5),(1,6,7,1),(2,7,5,1)):
        m.cube("left_forearm",(off-3,y,-4),(w,h,2),"sugar",(spiral,off,y+1))
    m.cube("left_forearm",(.3,2,-5),(2,2,1),"brass")
    return m


def soldier():
    m=Figurine()
    m.joint("body","$mesh",(0,24-21,0))
    m.cube("body",(-6,-12,-3.5),(12,13,7),"lacquer",(tunic,0,0))
    m.cube("body",(-5,-14,-3),(10,2,6),"navy")
    m.cube("body",(-6,1,-3.5),(12,2,7),"boot")
    m.cube("body",(-2,1,-4.5),(4,2,1),"brass")
    m.cube("body",(-6,3,-3.5),(12,2,7),"lacquer")
    # Small clockwork key on the back, including two genuine open loops.
    m.cube("body",(-1,-8,3.5),(2,2,3),"brass")
    m.cube("body",(-4,-7,6.5),(8,1,1),"brass")
    for x in (-4,0):
        m.cube("body",(x,-10,6.5),(4,1,1),"brass")
        m.cube("body",(x,-9,6.5),(1,2,1),"brass")
        m.cube("body",(x+3,-9,6.5),(1,2,1),"brass")
    m.joint("head","body",(0,-14,0))
    m.cube("head",(-6,-11,-4.5),(12,11,9),"wood",(soldier_face,0,0))
    for x in (-6,5):
        m.cube("head",(x + (-.2 if x<0 else .2),-11,-2.5),(1,6,7),"hair")
        m.cube("head",(x + (-.2 if x<0 else .2),-5,0),(1,2,4),"hair")
    m.cube("head",(-5,-10,4.5),(10,6,1),"hair")
    m.cube("head",(-1,-5,-5.5),(2,2,1),"wood")
    # Turned-up moustache, tall shako, raised hat badge and feather plume.
    for x,y,w in ((-4,-3,2),(-3,-4,3),(0,-4,3),(2,-3,2)):
        m.cube("head",(x,y,-5.5),(w,1,1),"hair")
    m.cube("head",(-7,-13,-6.5),(14,2,12),"navy")
    m.cube("head",(-6,-20,-4.5),(12,6,9),"navy")
    m.cube("head",(-6,-14,-4.5),(12,1,9),"brass")
    m.cube("head",(-6,-21,-4.5),(12,1,9),"brass")
    m.cube("head",(-2,-18,-5.5),(4,3,1),"brass")
    m.cube("head",(-1,-19,-5.5),(2,1,1),"brass")
    m.cube("head",(-1,-24,-2),(2,3,2),"berry")
    m.cube("head",(0,-27,-1),(3,4,2),"lacquer")
    for side,limb in ((-1,"right"),(1,"left")):
        arm=limb+"_arm"
        m.joint(arm,"body",(side*7.65,-10.8,0),-side*.055)
        m.cube(arm,(-2,-2,-3),(4,2,6),"brass")
        m.cube(arm,(-2,0,-2.5),(4,5,5),"lacquer")
        fore=limb+"_forearm"
        m.joint(fore,arm,(0,5,0))
        m.cube(fore,(-1.5,0,-1.5),(3,2,3),"wood")
        m.cube(fore,(-2,1.5,-2),(4,4,4),"lacquer")
        m.cube(fore,(-2,5.5,-2),(4,1,4),"brass")
        m.cube(fore,(-2,6.5,-2),(4,3,4),"sugar")
        leg=limb+"_leg"
        m.joint(leg,"body",(side*3.1,4.7,0))
        m.cube(leg,(-2.5,0,-2.5),(5,7,5),"navy")
        m.cube(leg,(side*2.5-.45,0,-.5),(1,6,1),"brass")
        shin=limb+"_shin"
        m.joint(shin,leg,(0,7,0))
        m.cube(shin,(-2,-.4,-2),(4,2,4),"wood")
        m.cube(shin,(-2.5,2,-2.5),(5,4,5),"boot")
        m.cube(shin,(-2.5,1,-2.5),(5,1,5),"brass")
        m.cube(shin,(-2.5,6,-4),(5,3,7),"boot")
    # Blunt lacquered parade baton with two ferrules.
    fore="right_forearm"
    m.cube(fore,(-.5,7,-8),(2,2,12),"navy")
    m.cube(fore,(-1,6.5,-10),(3,3,3),"brass")
    m.cube(fore,(-1,6.5,3),(3,3,2),"brass")
    return m


FACES=("top","bottom","left","front","right","back")


@lru_cache(maxsize=2)
def build(name):
    m=gingerbread() if name==COOKIE else soldier()
    return pack(m)


def pack(m, size=(256,128)):
    atlas=Image.new("RGBA",size,(0,0,0,0))
    images={}
    cursor=1
    top=1
    row=0
    # Pack complete UV islands in rows. Each face gets grain, edge rolloff and directional polish.
    for index,(cube,mat,panel) in enumerate(m.paint):
        w,h,d=(int(k) for k in cube["box"][3:])
        uw,uh=2*(w+d),d+h
        if cursor+uw+1>atlas.width:
            cursor=1
            top+=row+1
            row=0
        if top+uh>atlas.height:
            raise ValueError("Figurine texture atlas overflow")
        cube["uv"]=[cursor,top]
        sides=((d,0,w,d),(d+w,0,w,d),(0,d,d,h),(d,d,w,h),(d+w,d,d,h),(d+w+d,d,w,h))
        face_images={}
        for face,(u,v,fw,fh) in zip(FACES,sides):
            surf=Image.new("RGB",(fw,fh))
            for y in range(fh):
                for x in range(fw):
                    grain=((x*17+y*7+index*5)%19)
                    color=rgb(mat)
                    if mat in ("crumb","wood","edge"):
                        color=blend(color,rgb(mat,0),.19 if grain<4 else .03)
                        if grain==11 or (mat=="wood" and x%7==1):color=blend(color,rgb(mat,2),.35)
                    elif grain==2 and mat in ("lacquer","boot","navy"): color=blend(color,rgb(mat,0),.17)
                    if y==0 and mat in ("brass","sugar","mint","berry"): color=blend(color,rgb(mat,2),.68)
                    if face in ("left","right") and mat=="crumb": color=blend(color,rgb("edge"),.45)
                    if face=="back": color=blend(color,rgb(mat,0),.13)
                    if panel and face=="front":
                        func,dx,dy=panel
                        color=func(x+dx,y+dy) or color
                    surf.putpixel((x,y),color)
            face_images[face]=surf
            atlas.paste(surf,(cursor+u,top+v))
        cursor+=uw+1
        row=max(row,uh)
        images[tuple(cube["uv"])]=face_images
    model={"textureSize":list(atlas.size),"parts":list(m.parts.values()),"actions":{}}
    return model,atlas,images


def portrait(name):
    # Rasterize the actual little figure with its wrapped surfaces. A quarter view keeps the
    # buckler, hat peak, shako plume and boot toes recognizable in an inventory slot.
    model,_,faces=build(name)
    up=Image.new("RGBA",(128,156))
    draw=ImageDraw.Draw(up)
    transforms={}
    packets=[]
    def world(bone,x,y,z):
        px,py,pz,rot=transforms[bone]
        return (px+cos(rot)*x-sin(rot)*y,py+sin(rot)*x+cos(rot)*y,pz+z)
    yaw,pitch=radians(-17),radians(8)
    def project(point):
        x,y,z=point
        horizontal=x*cos(yaw)+z*sin(yaw)
        depth=z*cos(yaw)-x*sin(yaw)
        return horizontal,y*cos(pitch)-depth*sin(pitch),depth*cos(pitch)+y*sin(pitch)
    for part in model["parts"]:
        x,y,z,_,_,rot=part["pose"]
        parent=part["parent"]
        if parent!="$mesh":
            x,y,z=world(parent,x,y,z)
            rot+=transforms[parent][3]
        transforms[part["name"]]=(x,y,z,rot)
        for cube in part["cubes"]:
            x,y,z,w,h,d=cube["box"]
            sides=(("front",(x,y,z),(1,0,0),(0,1,0)),("left",(x,y,z+d),(0,0,-1),(0,1,0)),
                   ("top",(x,y,z+d),(1,0,0),(0,0,-1)))
            for side,start,dx,dy in sides:
                tile=faces[tuple(cube["uv"])][side]
                for v in range(tile.height):
                    for u in range(tile.width):
                        corners=[]
                        for a,b in ((u,v),(u+1,v),(u+1,v+1),(u,v+1)):
                            xyz=tuple(start[i]+dx[i]*a+dy[i]*b for i in range(3))
                            corners.append(project(world(part["name"],*xyz)))
                        color=tile.getpixel((u,v))
                        light={"front":1,"left":.78,"top":1.07}[side]
                        packets.append((sum(p[2] for p in corners)/4,corners,tuple(min(255,round(c*light)) for c in color)))
    bounds=[(p[0],p[1]) for _,corners,_ in packets for p in corners]
    x0,x1=min(p[0] for p in bounds),max(p[0] for p in bounds)
    y0,y1=min(p[1] for p in bounds),max(p[1] for p in bounds)
    size=2.15
    for _,corners,color in sorted(packets,key=lambda p:-p[0]):
        draw.polygon([(round((x-(x0+x1)/2)*size+64),round((y-(y0+y1)/2)*size+78)) for x,y,_ in corners],fill=color)
    crop=up.crop(up.getbbox())
    target=Image.new("RGBA",(16,16))
    crop.thumbnail((15,16),Image.Resampling.NEAREST)
    target.paste(crop,((16-crop.width)//2,16-crop.height))
    return target


def models(write, assets):
    for name in (COOKIE,SOLDIER):
        write(assets / f"wildlife_models/{name}.json",build(name)[0])
        write(assets / f"items/{name}.json",{"model":{"type":"minecraft:model","model":"jugcraft:item/"+name}})
        write(assets / f"models/item/{name}.json",{"parent":"minecraft:item/generated","textures":{"layer0":"jugcraft:item/"+name}})


def textures(assets):
    for name in (COOKIE,SOLDIER):
        save_rgba(build(name)[1],assets / f"textures/entity/{name}.png")
        save_rgba(portrait(name),assets / f"textures/item/{name}.png")


if __name__=="__main__":
    models(write_model,ASSETS)
    textures(ASSETS)
