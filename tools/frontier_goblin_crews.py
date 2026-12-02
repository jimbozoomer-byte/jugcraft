"""Sculpt the three freight-yard workers and paint their native box-model UVs.

One model unit is a texel on the unwrap, painted at double resolution. Pivot
at the boot soles lets us size the crew to the existing species hitboxes.
"""
import json
from math import radians
from pathlib import Path

from PIL import Image, ImageDraw

from deepstead_dwarves import paint_face as dwarf_material


ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/jugcraft"
ATLAS = 192
ROLES = {
    "riveter": ("#394735 #526447 #738759 #94a66d #b5bd84", "#b68240"),
    "trader": ("#344d39 #4c7149 #719451 #97b963 #bdce85", "#cda24d"),
    "pilot": ("#30483e #47694e #648752 #88aa68 #adbd84", "#b88b50"),
}
FABRICS = {
    "shirt": ("#64584d", "#a19476", "#c9bc9b", "#e4d7b7"),
    "plum": ("#393047", "#4d405c", "#6b577b", "#8e728f"),
    "scarf": ("#5d292c", "#893d3c", "#b75348", "#d58165"),
    "teal": ("#213c44", "#315662", "#48727a", "#769697"),
    "ocher": ("#563628", "#785237", "#a47346", "#c69c61"),
}
SKIN = {"face", "jaw", "skin", "nose", "nose_tip", "brow", "ear", "ear_tip"}


class Rig:
    def __init__(self, role):
        self.role = role
        self.parts = []
        self.patches = {}
        self.u, self.v, self.row = 1, 1, 0
        self.motions = []

    def part(self, name, parent="$mesh", at=(0, 0, 0), rot=(0, 0, 0)):
        part = dict(name=name, parent=parent, pose=[*at, *(round(radians(a), 5) for a in rot)], cubes=[])
        self.parts.append(part)
        return part

    def box(self, part, surface, x, y, z, w, h, d, inflate=(0, 0, 0)):
        key = (surface, w, h, d)
        if key not in self.patches:
            span = 2 * (w + d)
            if self.u + span + 1 > ATLAS:
                self.u, self.v, self.row = 1, self.v + self.row + 1, 0
            if self.v + d + h > ATLAS:
                raise ValueError(f"{self.role} atlas overflow at {key}")
            self.patches[key] = [self.u, self.v]
            self.u += span + 1
            self.row = max(self.row, d + h)
        part["cubes"].append(dict(box=[x, y, z, w, h, d], uv=self.patches[key],
                                  inflate=list(inflate), mirror=False))

    def motion(self, bone, kind, clock, amount, speed, degree, phase=0, invert=False):
        self.motions.append(dict(bone=bone, kind=kind, clock=clock, amount=amount,
                                 speed=speed, degree=degree, phase=phase, invert=invert, bias=0))


def head(rig):
    p, b = rig.part, rig.box
    skull = p("head", "body", (0, .5, -1))
    b(skull, "face", -5, -8.8, -3.65, 10, 7, 7)
    b(skull, "skin", -4.55, -9.45, -3.14, 9, 2, 6)
    b(skull, "jaw", -4, -2.7, -3.42, 8, 3, 6)
    bridge = p("crooked_bridge", "head", (-.18, -5.25, -3.47), (-19, 0, -4))
    b(bridge, "nose", -1.31, -.18, -1.66, 3, 4, 2)
    tip = p("nose_tip", "crooked_bridge", (.12, 2.34, -1.12), (10, 0, 3))
    b(tip, "nose_tip", -1.56, -.85, -1.49, 3, 3, 3)
    b(tip, "nose_tip", -.89, 1.2, -1.23, 2, 2, 2)
    for sign in (-1, 1):
        side = "left" if sign == 1 else "right"
        brow = p(side + "_brow", "head", (sign * 2.55, -5.37, -3.67),
                 (0, -sign * 7, -sign * (10 if rig.role == "riveter" else 7)))
        b(brow, "brow", -1.88, -.68, -.91, 4, 1, 2)
        # Wide at the skull, then a stepped taper that sweeps behind and above the temple.
        ear = p(side + "_ear", "head", (sign * 4.65, -5.7, -.3), (0, -sign * 21, -sign * 13))
        b(ear, "ear", -.4 if sign > 0 else -3.6, -.94, -.94, 4, 3, 2)
        b(ear, "ear_tip", 2.6 if sign > 0 else -5.6, -1.11, -.72, 3, 2, 1)
        b(ear, "skin", 4.86 if sign > 0 else -6.86, -1.28, -.54, 2, 1, 1)
        if (rig.role == "trader" and sign == 1) or (rig.role == "pilot" and sign == -1):
            ring = p(side + "_ear_bangle", side + "_ear", (sign * 3.62, .25, .17))
            b(ring, "brass", -1.3, -.2, -.45, 1, 2, 1)
            b(ring, "brass", .55, -.25, -.31, 1, 2, 1)
            b(ring, "brass", -.85, 1.24, -.62, 2, 1, 1)
        rig.motion(side + "_ear", "flap", "age", 1, .06, .025, sign*.8, sign < 0)
    return skull


def body(rig):
    p, b = rig.part, rig.box
    p("root", at=(0, 24, 0))
    chest = p("body", "root", (0, -18.35, .25))
    shirt = {"riveter":"shirt", "trader":"shirt", "pilot":"teal"}[rig.role]
    b(chest, shirt, -3.55, -.02, -2.35, 7, 7, 5)
    b(chest, "trousers", -3.0, 6.53, -1.94, 6, 3, 4)
    b(chest, "belt", -3.56, 6.37, -2.52, 7, 2, 5, (.2, 0, .36))
    b(chest, "buckle", -.94, 6.18, -3.22, 2, 2, 1)
    for sign in (-1, 1):
        side = "left" if sign == 1 else "right"
        leg = p(side + "_leg", "root", (sign*1.96, -9.08, .56), (0, sign*4, -sign*3))
        b(leg, "plum" if rig.role == "trader" else "trousers", -1.51, 0, -1.92, 3, 6, 4)
        b(leg, "boot", -1.98, 4.32, -2.03, 4, 4, 4)
        b(leg, "binding", -2.05, 4.1, -2.45, 4, 1, 5, (.23, 0, 0))
        b(leg, "boot", -1.92, 7.05, -3.33, 4, 2, 5, (.22, 0, 0))
        if rig.role == "riveter":
            b(leg, "iron", -1.94, 6.89, -3.61, 4, 2, 2, (.42, 0, 0))
        arm = p(side + "_arm", "body", (sign*4.52, .88, .10),
                (-6 if rig.role != "trader" else -10, 0, -sign*7))
        b(arm, shirt, -1.52, -.52, -1.85, 3, 3, 4, (.22, 0, 0))
        b(arm, "skin", -1.46, 2.16, -1.53, 3, 4, 3)
        b(arm, "bracer" if rig.role == "riveter" else "binding", -1.87, 5.0, -1.97, 4, 2, 4)
        b(arm, "skin", -1.52, 6.54, -1.6, 3, 2, 3)
        b(arm, "skin", -.66 if sign == 1 else -.36, 7.76, -1.51, 1, 1, 2)
        rig.motion(side + "_leg", "walk", "walk", "move", .9, .53, invert=sign < 0)
        rig.motion(side + "_arm", "walk", "walk", "move", .9, .27, invert=sign > 0)
    rig.motion("body", "bob", "age", 1, .085, .085)
    return chest


def riveter(rig):
    p, b = rig.part, rig.box
    gear = p("forgemaster", "body")
    b(gear, "apron", -3.0, 1.55, -2.85, 6, 5, 1)
    b(gear, "apron", -2.48, 8.11, -2.45, 5, 4, 1)
    strap = p("crossbelt", "body", (0, 2.76, -2.55), (0, 0, 37))
    b(strap, "leather", -.86, -4.58, -.91, 2, 9, 1)
    b(strap, "clasp", -.99, -.62, -1.12, 2, 2, 1)
    shoulder = p("hammer_shoulder", "right_arm", (0, .16, 0), (0, 0, -8))
    b(shoulder, "iron", -2.42, -.88, -2.22, 5, 2, 5)
    b(shoulder, "steel", -2.64, .87, -1.81, 5, 1, 4)
    shield = p("forehead_shield", "head", (0, -7.9, .2), (0, 0, 3))
    b(shield, "binding", -5.1, -1.07, -4.11, 10, 2, 8)
    b(shield, "helm_plate", -3.1, -1.25, -4.56, 6, 2, 1)
    b(shield, "brass", -1.0, -1.39, -4.77, 2, 1, 1)
    hammer = p("rivet_peen", "right_arm", (-.64, 7.16, -.64), (47, 0, -23))
    b(hammer, "haft", -.52, -4.61, -.55, 1, 7, 1)
    b(hammer, "iron", -2.33, -5.68, -1.42, 5, 2, 3)
    b(hammer, "steel", -3.03, -6.12, -1.57, 1, 3, 3)
    b(hammer, "steel", 2.41, -5.43, -.85, 2, 1, 2)
    rig.motion("right_arm", "walk", "age", 1, .063, .065)


def trader(rig):
    p, b = rig.part, rig.box
    cap = p("slouch_cap", "head", (-.2, -8.45, .22), (-4, 0, -7))
    b(cap, "ocher", -5.46, -.8, -4.53, 11, 2, 9)
    b(cap, "ocher", -4.58, -2.16, -3.54, 9, 2, 7)
    b(cap, "leather", -5.02, -.66, -4.03, 10, 1, 8)
    b(cap, "ocher", -4.4, .36, -6.13, 9, 1, 3)
    b(cap, "brass", 3.24, -.45, -4.33, 1, 1, 1)
    bib = p("dyed_waistcoat", "body")
    for x in (-3.63, 1.53):
        b(bib, "plum", x, .52, -2.67, 2, 6, 1)
    band = p("bag_sling", "body", (.18, 2.84, -2.68), (0, 0, -35))
    b(band, "leather", -.85, -4.9, -.73, 2, 10, 1)
    bag = p("change_satchel", "body", (-3.62, 7.47, .67), (-6, 0, -5))
    b(bag, "leather", -1.88, -.9, -1.15, 3, 4, 3)
    b(bag, "pocket", -2.12, -1.09, -1.5, 3, 2, 3)
    b(bag, "brass", -1.4, .35, -1.82, 1, 1, 1)
    ledger = p("salvage_ledger", "left_arm", (.02, 6.72, -.4), (12, 8, -9))
    b(ledger, "plum", -.23, -1.48, -1.94, 1, 5, 4)
    b(ledger, "paper", .39, -1.27, -1.72, 1, 4, 3)
    b(ledger, "ocher", .8, -1.44, -1.96, 1, 5, 4)
    rig.motion("head", "swing", "age", 1, .055, .046)


def pilot(rig):
    p, b = rig.part, rig.box
    hat = p("flying_helmet", "head")
    b(hat, "leather", -5.03, -9.57, -3.98, 10, 3, 8)
    b(hat, "leather", -4.56, -9.98, -3.49, 9, 2, 7)
    for x in (-4.83, 3.72):
        b(hat, "leather", x, -7.46, 1.32, 2, 4, 3)
    b(hat, "binding", -4.94, -8.36, -4.10, 10, 1, 8, (.23, 0, 0))
    for x in (-3.88, .74):
        b(hat, "brass", x, -8.97, -4.67, 3, 3, 1)
        b(hat, "goggle", x+.35, -8.60, -4.92, 2, 2, 1)
    b(hat, "clasp", -.88, -8.03, -4.39, 2, 1, 1)
    collar = p("wind_scarf", "body")
    b(collar, "scarf", -3.24, .03, -2.69, 6, 2, 5)
    b(collar, "scarf", 1.62, 1.17, -2.94, 2, 2, 2)
    tail = p("scarf_tail", "body", (2.35, .9, 2.35), (17, 5, -12))
    b(tail, "scarf", -.91, -.06, -.55, 2, 5, 1)
    b(tail, "scarf", -.68, 4.33, -.36, 1, 2, 1)
    rig.motion("scarf_tail", "flap", "age", 1, .12, .07)
    vest = p("flying_coat", "body")
    for x in (-3.51, .49):
        b(vest, "leather", x, 2.0, -2.62, 3, 4, 1)
        b(vest, "pocket", x+.14, 3.9, -2.82, 2, 2, 1)
    tube = p("chart_tube", "body", (0, 4.18, 2.7), (0, 0, 30))
    b(tube, "ocher", -1.13, -4.19, -.67, 2, 8, 2)
    for y in (-4.31, 2.95):
        b(tube, "brass", -1.57, y, -.97, 3, 1, 3)
    rig.motion("left_arm", "walk", "age", 1, .055, .045)


def paint_skin(tile, material, side, colors, iris, role):
    d = ImageDraw.Draw(tile)
    w, h = tile.size
    dark, shadow, mid, light, glint = colors
    d.polygon([(0,0),(w-2,0),(w//2,h//2),(0,h//2+1)], fill=light)
    d.line((w-1,h//2,w-1,h-1), fill=shadow)
    if side == "down":
        d.rectangle((0,0,w-1,h-1), fill=shadow)
    if material == "face" and side == "front":
        # Leave space beneath both lids: the gaze stays visible below the sculpted brow.
        for x in (1, 12):
            d.rectangle((x,7,x+5,10), fill=shadow)
            d.line((x+1,7,x+4,7),fill=dark)
            d.rectangle((x+1,8,x+4,10),fill="#f1e8c6")
            pupil = x+(3 if x<8 else 2)
            d.rectangle((pupil,8,pupil+1,10),fill=iris)
            d.line((pupil,8,pupil,9),fill="#302f2b")
            d.point((pupil-1,8),fill="#fff3cf")
            d.line((x+1,11,x+4,11),fill=dark)
            d.line((x+2,12,x+4,12),fill=light)
        d.line([(6,2),(9,1),(13,2)],fill=light)
        if role == "riveter":
            d.line([(2,2),(4,4),(4,5)],fill=shadow)
            d.point((3,2),fill=glint)
        elif role == "trader":
            for pos in ((2,12),(4,13),(15,13),(17,12)):
                d.point(pos,fill=shadow)
    elif material == "jaw" and side == "front":
        d.line([(1,2),(3,3),(10,3),(13,2)],fill=dark)
        d.line((5,4,10,4),fill=light)
        if role != "pilot":
            d.line((2,1,2,3),fill="#f0ddb4")
            d.point((3,3),fill="#b8a689")
    elif material in ("ear","ear_tip") and side == "front":
        d.polygon([(0,h//2),(w//2,1),(w-1,1),(w-2,h-2),(1,h-1)],fill=shadow)
        d.line((1,1,w-2,0),fill=light)
    elif material == "nose_tip" and side == "front":
        d.line((1,1,w-2,1),fill=glint)
        if w>4:
            d.point((0,h-2),fill=dark)
            d.point((w-1,h-2),fill=dark)
    elif material == "brow":
        d.line((0,h-1,w-1,h-1),fill=dark)


def paint(rig):
    image = Image.new("RGBA",(ATLAS*2,ATLAS*2))
    skin, iris = ROLES[rig.role]
    skin = skin.split()
    look = dict(skin=skin, eye=iris)
    for (mat,w,h,d),(u,v) in rig.patches.items():
        faces=(("up",d,0,w,d),("down",d+w,0,w,d),("right",0,d,d,h),
               ("front",d,d,w,h),("left",d+w,d,d,h),("back",d+w+d,d,w,h))
        for side,dx,dy,fw,fh in faces:
            if mat not in SKIN and mat not in FABRICS and mat != "goggle":
                dwarf_material(image,mat,(u+dx,v+dy),(fw,fh),side,look)
                continue
            tile=Image.new("RGB",(2*fw,2*fh),skin[2] if mat in SKIN else "#31474e")
            tw,th=tile.size
            if mat in SKIN:
                paint_skin(tile,mat,side,skin,iris,rig.role)
            elif mat == "goggle":
                draw=ImageDraw.Draw(tile)
                draw.line((0,th-2,tw-1,1),fill="#82bab6",width=2)
                draw.point((1,0),fill="#d5e7c6")
            else:
                dark,shadow,mid,light=FABRICS[mat]
                draw=ImageDraw.Draw(tile)
                draw.rectangle((0,0,tw-1,th-1),fill=mid if side!="down" else shadow)
                draw.line((0,0,tw-1,0),fill=light)
                draw.line((tw-1,th//2,tw-1,th-1),fill=shadow)
                if tw>5 and th>4:
                    draw.line([(1,th-1),(3,th-3),(4,th//2)],fill=shadow)
                    draw.line((0,th-1,tw-1,th-1),fill=dark)
                if mat=="scarf" and th>3:
                    draw.line((0,th-2,tw-1,th-2),fill=light)
            image.paste(tile,((u+dx)*2,(v+dy)*2))
    return image


def generate():
    for role, outfit in (("riveter",riveter),("trader",trader),("pilot",pilot)):
        rig=Rig(role)
        body(rig)
        head(rig)
        outfit(rig)
        model=ASSETS/"recovered_creatures"/f"freight_{role}.json"
        texture=ASSETS/"textures/entity/frontier"/f"{role}.png"
        model.parent.mkdir(parents=True,exist_ok=True)
        texture.parent.mkdir(parents=True,exist_ok=True)
        scale=.675 if role=="riveter" else .625
        result=dict(textureSize=[ATLAS,ATLAS],animationRoot="root",headLook="head",parts=rig.parts,
                    actions={},motions=rig.motions,expressions=[
                        dict(bone="root",target=axis+"Scale",op="=",value=scale)
                        for axis in "xyz"])
        model.write_text(json.dumps(result,separators=(",",":"))+"\n",encoding="utf8")
        paint(rig).save(texture,optimize=True)


if __name__=="__main__":
    generate()
