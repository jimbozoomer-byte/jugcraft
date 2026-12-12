"""Build the Jugcraft reindeer mesh and its four 128px coats from the owner's deer artwork.

Run `python tools/reindeer_art.py` in the checkout. Python 3 and Pillow are required.
The original 10 x 10 x 18 body and its UV island stay registered to the owner's coat.
"""
import io
import json
import math
import subprocess
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/jugcraft"
DONOR = "art/owner-library/originals/Edited-2026-10-18/jimbos_heavily modified naturalist animals/textures/entity/deer"
PARTS = []


def bone(name, parent, pivot, cubes=(), turns=(0, 0, 0)):
    PARTS.append(dict(name=name, parent=parent, pose=[*pivot, *turns], cubes=list(cubes)))


def box(uv, position, size):
    return dict(uv=list(uv), box=[*position, *size], inflate=[0, 0, 0], mirror=False)


def antler_segment(side, index, start, end, width):
    # Build along local +Y; rotate that vector onto the branch in skull coordinates.
    dx, dy, dz = (b - a for a, b in zip(start, end))
    length = math.sqrt(dx * dx + dy * dy + dz * dz)
    yaw = math.atan2(side * dx, dz)
    pitch = math.atan2(math.hypot(dx, dz), dy)
    start = [side * start[0], start[1], start[2]]
    solid = box((106, 32), (-width / 2, -0.14, -width / 2), (width, length + 0.26, width))
    bone(f"branch_{side}_{index}", f"rack_{side}", start, [solid], (pitch, yaw, 0))


def add_rack(side):
    # Swept main beam, forward brow shovel, bay tine and forked upper palm.
    bone(f"rack_{side}", "head", (0, 0, 0))
    a = (2.0, -2.8, 1.1)
    b = (3.05, -5.8, 2.2)
    c = (4.9, -8.2, 4.6)
    d = (6.45, -10.6, 6.1)
    e = (7.45, -13.2, 6.05)
    f = (8.15, -15.1, 4.4)
    brow = (3.85, -6.4, -1.25)
    palm = (4.0, -7.45, -3.65)
    bayspur = (6.25, -10.25, 2.5)
    inventory = [
        (a,b,1.72), (b,c,1.54), (c,d,1.42), (d,e,1.35), (e,f,1.15),
        (f,(8.45, -17.0 + 0.50 * side, 3.55),0.81),
        (b,brow,1.19), (brow,palm,1.12), (palm,(4.25,-9.5,-4.25),0.78),
        (palm,(4.65,-8.0,-5.45),0.78),
        (c,bayspur,1.08), (bayspur,(6.7,-12.45,1.65),0.82),
        (d,(7.1,-12.2,8.30),1.0), ((7.1,-12.2,8.30),(7.2,-14.25,8.85),0.78),
        (e,(8.20,-15.0,7.15),1.05), ((8.20,-15.0,7.15),(8.8,-16.65,7.1),0.76),
    ]
    for index, (start, end, width) in enumerate(inventory):
        antler_segment(side, index, start, end, width)


def make_geometry():
    PARTS.clear()
    bone("body", "$mesh", (0, 9, 1), [box((0, 0), (-5,-5,-9), (10,10,18))])
    bone("tail", "body", (0,-3.7,8.7), [box((55,0),(-1.5,-0.5,-0.3),(3,4,3))], (0.32,0,0))
    bone("neck", "body", (0,-0.6,-6.9), [box((60,10),(-3.5,-10,-3),(7,12,6))], (0.39,0,0))
    bone("ruff", "neck", (0,-0.4,0), [box((60,30),(-3,-4,-3.30),(6,6,4)),
                                         box((81,30),(-2,1.8,-3.15),(4,2,3))], (-0.16,0,0))
    bone("head","neck",(0,-9.0,-0.35),[box((60,45),(-3,-3.5,-3.6),(6,6,7)),
                                          box((89,46),(-2,-0.9,-6.0),(4,3,5)),
                                          box((109,47),(-2,-1.0,-8.0),(4,2,2)),
                                          box((90,59),(-1.5,1,-7.9),(3,1,2))],(-0.39,0,0))
    for side in (-1,1):
        ear_start = -4.25 if side < 0 else 0
        bone(f"ear_{side}","head",(side*2.65,-2.1,1.45),[
            box((65,62),(ear_start,-1.15,-0.9),(4,2,2)),
            box((81,62),(side*3.7 + (-1 if side<0 else 0),-0.75,-0.6),(1,1,1))
        ],(0,-side*0.24,-side*0.26))
        add_rack(side)
        for hind, z in ((False,-5.3),(True,7.9)):
            name=("hind_" if hind else "fore_")+str(side)
            # Heel of the hock sits behind the hoof. Hooves end at Y=24 on both pairs.
            bone(name,"$mesh",(side*3.1,10.6,z),[
                box((1,72) if hind else (23,72),(-2,-0.8,-2),(4,7,4))])
            lower_z=1.1 if hind else 0
            bone(name+"_shin", name,(0,6.0,lower_z),[
                box((44,73),(-1,-0.5,-1.5),(2,7,3)),
                box((61,72),(-1.5,5.4,-2.3-lower_z*0.35),(3,2,4))
            ])
    mesh_path = ASSETS / "wildlife_models/reindeer.json"
    mesh_path.parent.mkdir(parents=True,exist_ok=True)
    mesh_path.write_text(json.dumps(dict(textureSize=[128,128],parts=PARTS,actions={}),separators=(",",":"))+"\n")


def source(name):
    path = f"{DONOR}/{name}.png"
    content = (ROOT/path).read_bytes() if (ROOT/path).exists() else subprocess.check_output(
        ["git","show",f"HEAD:{path}"],cwd=ROOT)
    return Image.open(io.BytesIO(content)).convert("RGBA")


def mix_color(a,b,t):
    return tuple(round(a[i]*(1-t)+b[i]*t) for i in range(3))


def painted_box(im, uv, size, paint):
    # Minecraft cube unfolding, including both caps.
    u,v=uv
    w,h,d=size
    faces=[("top",u+d,v,w,d),("bottom",u+d+w,v,w,d),("left",u,v+d,d,h),
           ("front",u+d,v+d,w,h),("right",u+d+w,v+d,d,h),("back",u+2*d+w,v+d,w,h)]
    for face,x0,y0,sw,sh in faces:
        for y in range(sh):
            for x in range(sw):
                color=paint(face,x,y,sw,sh)
                # Coherent 2px tufts with occasional one-pixel tips.
                n=((x//2*17+y//2*23+x//3*11)%11)-5
                im.putpixel((x0+x,y0+y),tuple(max(0,min(255,c+n)) for c in color[:3])+(color[3] if len(color)==4 else 255,))


def make_atlas(red, russet):
    name="reindeer_red_nose" if red else "reindeer"
    im=source(name)
    dark=(57,40,34); coat=(87,64,52); saddle=(105,80,64)
    cream=(212,199,180); shade=(178,161,146); pearl=(230,217,197)
    # The pale field follows the shoulder high on the flank and breaks into tufts above
    # the dark legs. Leave the original woodland back, belly and both end caps intact.
    flank = [
        "..ss..............",
        "ssccss............",
        "scccccss.....s....",
        "ccccccccss..scs...",
        "ccccccccccssccss..",
        "scccsscccccccss...",
        "sscs..ssccccs.....",
        "..s.....sscs......",
        "..........s.......",
    ]
    for row, marks in enumerate(flank):
        for col, mark in enumerate(marks):
            if mark==".":
                continue
            for px in (17-col,28+col):
                orig=im.getpixel((px,18+row))[:3]
                fill=mix_color(shade,cream,0.47+0.2*((row+col//3)%3))
                im.putpixel((px,18+row),mix_color(orig,fill,0.55 if mark=="s" else 0.92)+(255,))
    def head(face,x,y,w,h):
        if face in ("left","right"):
            xf=x if face=="right" else w-1-x
            if (xf,y)==(1,2):return (137,117,92)
            if (xf,y) in ((2,2),(1,3),(2,3)): return (26,22,22)
            if (xf,y)==(1,1):return (183,163,138)
            if (xf,y)==(3,3):return (126,100,76)
            if y>=4 and xf<3:return shade
        if face=="front" and y in (2,3) and x in (0,w-1):return (42,32,29)
        if face=="bottom":return shade
        return dark if face=="top" else (saddle if y<2 else coat)
    def neck(face,x,y,w,h):
        if face=="back":return mix_color(saddle,cream,max(0,(y-5)/12))
        if face in ("left","right"):
            tip=x if face=="left" else w-1-x
            return shade if y<2 and tip<3 else (mix_color(cream,saddle,0.58) if tip==0 else cream)
        return mix_color(pearl,shade,0.26 if (x+y//3)%4==0 else 0.04) if face=="front" else cream
    def muzzle(face,x,y,w,h):
        if face=="bottom" or y==h-1 and face!="top":return cream
        return coat if face=="top" else saddle
    def ear(face,x,y,w,h):
        if face=="front":return shade if y==0 else cream
        return dark if face in ("top","back") else saddle
    def shin(face,x,y,w,h):
        if y>=4 and face not in ("top","bottom"):return shade if y==4 else pearl
        return mix_color(dark,coat,0.3 if face=="front" else 0.7)
    painted_box(im,(55,0),(3,4,3),lambda f,x,y,w,h: pearl if f=="bottom" or y>1 else saddle)
    painted_box(im,(60,10),(7,12,6),neck)
    painted_box(im,(60,30),(6,6,4),lambda f,x,y,w,h: mix_color(cream,shade,0.4 if f!="front" else 0.0))
    painted_box(im,(81,30),(4,2,3),lambda *a:shade)
    painted_box(im,(60,45),(6,6,7),head)
    painted_box(im,(89,46),(4,3,5),muzzle)
    painted_box(im,(90,59),(3,1,2),lambda *a:cream)
    # Original red-nose artwork supplies the seasonal swatch.
    red_pixels=sorted((tuple(c[:3]) for c in (im.getpixel((x,y)) for x in range(im.width) for y in range(im.height)) if c[3] and c[0]>95 and c[0]>c[1]*1.7 and c[0]>c[2]*1.4),key=sum)
    nose=mix_color(red_pixels[len(red_pixels)//2], (153,63,65), 0.67) if red_pixels and red else (48,42,40)
    painted_box(im,(109,47),(4,2,2),lambda f,x,y,w,h:mix_color(nose,(236,199,181),0.13) if f=="top" else nose)
    painted_box(im,(65,62),(4,2,2),ear)
    painted_box(im,(81,62),(1,1,1),lambda *a:coat)
    for uv in ((1,72),(23,72)):
        painted_box(im,uv,(4,7,4),lambda f,x,y,w,h: mix_color(saddle,dark,y/10) if f!="top" else saddle)
    painted_box(im,(44,73),(2,7,3),shin)
    painted_box(im,(61,72),(3,2,4),lambda f,x,y,w,h:(43,36,33) if y==0 else (50,44,40))
    for y in range(31,44):
        for x in range(105,122):
            n=(x*11+y//2*5)%14
            im.putpixel((x,y),(92+n,69+n,49+n,255))
    if russet:
        for y in range(im.height):
            for x in range(im.width):
                r,g,b,a=im.getpixel((x,y))
                if a and 35<r<165 and r>g>b and not (105<=x<122 and 31<=y<44) and not (109<=x<=121 and 47<=y<=51):
                    im.putpixel((x,y),(min(255,r+20),g+5,max(0,b-3),a))
    target=ASSETS/"textures/entity/reindeer"
    target.mkdir(parents=True,exist_ok=True)
    suffix="_red_nose" if red else ""
    im.save(target/(("russet" if russet else "woodland")+suffix+".png"),optimize=True)


if __name__=="__main__":
    make_geometry()
    for red in (False,True):
        for russet in (False,True):
            make_atlas(red,russet)

