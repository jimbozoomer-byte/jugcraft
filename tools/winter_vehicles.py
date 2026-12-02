"""Draw both winter vehicles in native GeckoLib coordinates (16px per block, nose -Z).

The two supplied photographs guide the olive fork-driven tracked motorcycle and the
red/graphite twin-ski snowmobile. Runtime models, kit illustrations and QA views all
come from this geometry, UV palette and the same idle/drive controller keyframes.
"""
import argparse
import json
import math
from pathlib import Path

from PIL import Image, ImageColor, ImageDraw, ImageFont
import geo_preview

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/jugcraft"
DRIVE = .36
MATERIALS = {
    "rubber": "#262b2c", "track": "#343a3b", "lug": "#626a66", "iron": "#465053",
    "steel": "#939c98", "bright": "#c0c6ba", "hub": "#666f70", "shaft": "#3c4346",
    "olive": "#84905e", "olive_shadow": "#586543", "tank": "#869365", "perforated": "#9ba17e",
    "leather": "#4d4544", "seat_seam": "#625752", "lens": "#dce7d6", "lamp_rim": "#343b3c",
    "black": "#2c3034", "graphite": "#3b4247", "red": "#e32e33", "red_shadow": "#ae2830",
    "red_edge": "#ec3740", "screen": "#353e46", "coil": "#3660a0", "amber": "#ed9a46",
    "brass": "#b6a273", "vent": "#252e34", "alloy": "#868e91", "tail": "#c94033",
}
TILE_W, TILE_H, ATLAS = 128, 48, 512
SLOTS = {name: (i % 4 * TILE_W, i // 4 * TILE_H) for i, name in enumerate(MATERIALS)}


def rounded(values):
    return [round(value, 4) for value in values]


def paint(used):
    sheet = Image.new("RGBA", (ATLAS*2, ATLAS*2))
    for i, (name, colour) in enumerate(MATERIALS.items()):
        if name not in used:
            continue
        u, v = SLOTS[name]
        base = ImageColor.getrgb(colour)
        for y in range(TILE_H*2):
            for x in range(TILE_W*2):
                h = (x * 739 + y * 313 + x * y * 19 + i * 83) % 53
                variation = (h % 7 - 3) * .014
                if name in {"steel", "bright", "hub", "shaft", "alloy"}:
                    variation += .06 if (2 * x + y) % 11 < 2 else -.012
                elif name in {"leather", "seat_seam", "black"}:
                    variation += .05 if (x * 2 + y) % 7 == 0 else -.02
                elif name == "perforated":
                    px, py = (x + 2 * ((y // 4) % 2)) % 4, y % 4
                    variation += -.77 if (px, py) in {(1, 1), (1, 2)} else .20 if (px, py) == (2, 2) else 0
                elif name in {"olive", "olive_shadow", "tank"}:
                    variation += .075 if (x // 4 + y // 3) % 5 == 1 else 0
                elif name == "lens":
                    variation += -.20 if x % 4 == 1 else .10 if y % 3 == 0 else 0
                elif name in {"track", "rubber", "lug"}:
                    variation += -.14 if (x + y // 3) % 6 == 0 else 0
                elif name == "vent":
                    variation += .37 if y % 3 == 0 else -.08
                elif name == "screen":
                    variation += .23 if (x + y) % 17 < 2 else 0
                sheet.putpixel((u*2+x, v*2+y), tuple(max(0, min(255, round(c*(1+variation)))) for c in base) + (255,))
    return sheet


class Vehicle:
    def __init__(self, name, title):
        self.name, self.title = name, title
        self.bones = {}
        self.used = set()
        self.idle, self.drive = {}, {}
        self.bone("root", None)
        self.bone("body", pivot=(0, 8, 2))

    def bone(self, name, parent="root", pivot=(0, 0, 0)):
        entry = {"name": name, "pivot": rounded(pivot)}
        if parent:
            entry["parent"] = parent
        self.bones[name] = entry
        return name

    def box(self, bone, mat, centre, size, rotation=(0, 0, 0)):
        cx, cy, cz = centre
        w, h, d = size
        self.used.add(mat)
        u, v = SLOTS[mat]
        # Texel-scale grain; UV boxes fit entirely within each material's atlas tile.
        assert 2*(int(w)+int(d))+2 < TILE_W and int(h)+int(d)+2 < TILE_H
        cubes = self.bones[bone].setdefault("cubes", [])
        u += (len(cubes)*7+int(cy)) % 8
        v += (len(cubes)*3+int(cz)) % 4
        cube = {"origin": rounded((cx-w/2, cy-h/2, cz-d/2)), "size": rounded(size), "uv": [u+1, v+1]}
        if any(rotation):
            cube.update(pivot=rounded(centre), rotation=rounded(rotation))
        cubes.append(cube)

    def rod(self, bone, mat, a, b, w, h=None):
        dx, dy, dz = (q-p for p, q in zip(a, b))
        length = math.dist(a, b)
        angle = math.degrees(math.asin(dy / length))
        # Both signs of a half-turn point the rod the same way. Tiny helix
        # rounding differences must not flip its serialized Euler angle.
        yaw = round(math.degrees(math.atan2(dx, dz)), 4)
        if yaw == -180:
            yaw = 180.0
        self.box(bone, mat, [(p+q)/2 for p,q in zip(a,b)], (w, h or w, length), (angle, yaw, 0))

    def wheel(self, parent, key, z, y, radius, width, spokes=6):
        # Fixed tire and rim around a rotating hub. Ring blocks follow the circumference.
        n = 10 if radius >= 2.5 else 8
        mid = radius * .81
        for i in range(n):
            angle = 2*math.pi*i/n
            self.box(parent, "rubber", (0, y+mid*math.cos(angle), z+mid*math.sin(angle)),
                     (width, radius*.40, 2*mid*math.tan(math.pi/n)+.06), (-math.degrees(angle),0,0))
        rotor = self.bone(key, parent, (0,y,z))
        for i in range(spokes):
            angle = 2*math.pi*i/spokes
            dy, dz = math.cos(angle)*radius*.80, math.sin(angle)*radius*.80
            self.rod(rotor, "hub", (0,y,z), (0,y+dy,z+dz), width*.82, max(.38,radius*.16))
        self.box(rotor, "steel", (0,y,z), (width+.22,radius*.62,radius*.62))
        self.drive[rotor] = {"rotation": {"0": [0,0,0], str(DRIVE): [360/spokes,0,0]}}

    def track(self, parent, key, wheels, width, pitch, vented=False):
        # Convex hull in the sagittal plane is a physical belt around the actual wheel radii.
        points = set()
        for z, y, radius in wheels:
            for i in range(20):
                a = 2*math.pi*i/20
                points.add((round(z+radius*math.cos(a),5), round(y+radius*math.sin(a),5)))
        def half(points):
            result = []
            for p in points:
                while len(result)>=2:
                    a, b = result[-2:]
                    if (b[0]-a[0])*(p[1]-a[1])-(b[1]-a[1])*(p[0]-a[0]) > 1e-5:
                        break
                    result.pop()
                result.append(p)
            return result
        pts = sorted(points)
        loop = half(pts)[:-1] + half(pts[::-1])[:-1]
        edges = [(a,b,math.dist(a,b)) for a,b in zip(loop,loop[1:]+loop[:1])]
        length = sum(edge[2] for edge in edges)
        number = round(length/pitch)
        pitch = length / number
        def at(distance):
            distance %= length
            # A shoe landing on the loop seam takes the first edge's tangent.
            # The computed circumference can put that point a few ULPs below
            # length on one platform and exactly at zero on another.
            if length - distance < 1e-7:
                distance = 0.0
            for (az,ay),(bz,by),span in edges:
                if distance <= span+1e-7:
                    f = distance/span
                    return az+(bz-az)*f, ay+(by-ay)*f, math.degrees(math.atan2(by-ay,bz-az))
                distance -= span
            raise ValueError(distance)
        # The continuous dark inner belt remains behind the separate travelling grousers.
        for (az,ay),(bz,by),span in edges:
            self.rod(parent, "track", (0,ay,az), (0,by,bz), width-.16, .40)
        for i in range(number):
            s = pitch*(i+.5)
            z,y,a = at(s)
            bone = self.bone(f"{key}_shoe_{i:02d}", parent, (0,y,z))
            off = math.radians(a)
            dy, dz = -.20*math.cos(off), .20*math.sin(off)
            self.box(bone, "lug" if vented else "rubber", (0,y+dy,z+dz), (width+.17,.34,pitch*.37), (a,0,0))
            move, turn = {}, {}
            for f in (0,.25,.5,.75,1):
                nz,ny,na = at(s+pitch*f)
                t = str(round(f*DRIVE,4))
                move[t] = rounded((0,ny-y,nz-z))
                turn[t] = rounded((math.remainder(na-a,360),0,0))
            self.drive[bone] = {"position":move,"rotation":turn}

    def files(self):
        geometry = {"format_version":"1.12.0","minecraft:geometry":[{"description":{
            "identifier":"geometry."+self.name,"texture_width":ATLAS,"texture_height":ATLAS,
            "visible_bounds_width":4,"visible_bounds_height":2.3,"visible_bounds_offset":[0,1,0]},
            "bones":list(self.bones.values())}]}
        # A separate forward-playing reverse clip keeps both loop directions seamless
        # even on an animation player that clamps backwards time at the start.
        reverse = {bone: {channel: {str(round(DRIVE-float(t),4)): value
                                    for t,value in reversed(list(keys.items()))}
                          for channel,keys in channels.items()}
                   for bone,channels in self.drive.items()}
        animations = {"format_version":"1.8.0","animations":{
            "idle":{"loop":True,"animation_length":1.2,"bones":self.idle},
            "drive":{"loop":True,"animation_length":DRIVE,"bones":self.drive},
            "reverse":{"loop":True,"animation_length":DRIVE,"bones":reverse}}}
        return geometry,animations


def spring(v, bone, a, b, radius, mat="steel"):
    # A square-section helical coil around its shock shaft.
    v.rod(bone,"shaft",a,b,.49)
    dx,dy,dz = (q-p for p,q in zip(a,b))
    norm = math.hypot(dy,dz)
    prev = None
    for i in range(21):
        f = i/20
        angle = f*math.tau*4
        radial = radius*math.sin(angle)
        p = (a[0]+dx*f+radius*math.cos(angle), a[1]+dy*f+radial*dz/norm, a[2]+dz*f-radial*dy/norm)
        if prev is not None: v.rod(bone, mat, prev, p, .25)
        prev=p


def handlebar(v,bone,z,y,width):
    v.box(bone,"shaft",(0,y-1.2,z),(.95,3.2,.9),(-14,0,0))
    for side in (-1,1):
        x=side*width
        v.rod(bone,"steel",(0,y,z),(x*.68,y+.45,z+.45),.53)
        v.rod(bone,"rubber",(x*.66,y+.45,z+.45),(x,y+.48,z+.83),.8)
        v.rod(bone,"alloy",(x*.67,y+.22,z+.42),(x*.93,y+.05,z-.23),.23)
    v.box(bone,"black",(width*.49,y+.40,z+.2),(1.0,.9,.85))


def instrument_pod(v,parent,pivot,bike):
    """Rigid bezels and brackets. Live dial graphics lie on their rider-facing plane."""
    x,y,z=pivot
    for side in (-1,1):
        v.rod(parent,"iron",(side*.70,y-2.6,z+.28),(side*1.05,y-.32,z),.44)
    panel=v.bone("instruments",parent,pivot)
    v.bones[panel]["rotation"]=[53 if bike else 56,0,0]
    # All panel coordinates below are in its local face plane (+Z toward driver's face).
    if bike:
        for i in range(-4,5):
            width=2*math.sqrt(2.33**2-(i*.51)**2)
            v.box(panel,"iron",(x,y+i*.51,z),(width,.51,.90))
            v.box(panel,"brass",(x,y+i*.51,z+.47),(width-.12,.51,.12))
    else:
        v.box(panel,"graphite",pivot,(6.76,3.98,.88))
        v.box(panel,"black",(x,y,z+.40),(6.47,3.77,.25))
        for side in (-1,1):
            v.box(panel,"steel",(x+side*3.04,y+1.65,z+.54),(.18,.18,.1))
            v.box(panel,"steel",(x+side*3.04,y-1.65,z+.54),(.18,.18,.1))


def stop_filaments(v,parent,centre,width):
    x,y,z=centre
    strip=v.bone("brake_filaments",parent,centre)
    for i in (-1,0,1):
        v.box(strip,"lens",(x+width*.32*i,y,z),(width*.275,.36,.09))


# Compact fixed glyphs keep the baked instrument art reproducible on every platform.
GAUGE_TYPE={
    '0':('111','101','101','101','111'),'1':('010','110','010','010','111'),
    '2':('111','001','111','100','111'),'3':('111','001','111','001','111'),
    '4':('101','101','111','001','001'),'5':('111','100','111','001','111'),
    '6':('111','100','111','101','111'),'7':('111','001','010','010','010'),
    '8':('111','101','111','101','111'),'9':('111','101','111','001','111'),
    'K':('101','110','100','110','101'),'M':('101','111','111','101','101'),
    '/':('001','001','010','100','100'),'H':('101','101','111','101','101'),
    'R':('110','101','110','101','101')
}


def gauge_type(draw,x,y,label,colour,scale=1):
    for letter in label:
        for dy,row in enumerate(GAUGE_TYPE[letter]):
            for dx,pixel in enumerate(row):
                if pixel=='1':
                    draw.rectangle((x+dx*scale,y+dy*scale,x+(dx+1)*scale-1,y+(dy+1)*scale-1),fill=colour)
        x+=4*scale


def instrument_atlas():
    """Two marked 0–60 km/h dial faces, LCD digits, an amber reverse lamp and a needle swatch."""
    atlas=Image.new("RGBA",(256,128)); draw=ImageDraw.Draw(atlas)
    for x,bike in ((0,True),(96,False)):
        cx,cy=x+48,48
        paper="#26312c" if bike else "#10252b"
        ink="#f6e6be" if bike else "#d3f5f1"
        draw.ellipse((x+1,1,x+94,94),fill="#171b1c",outline="#747270",width=2)
        draw.ellipse((x+5,5,x+90,90),fill=paper,outline="#777a6b" if bike else "#377780",width=2)
        for speed in range(0,61,2):
            a=math.radians(-130+260*speed/60)
            major=speed%10==0
            shade="#ffad64" if speed>=50 else ink
            def pt(radius): return (cx+round(radius*math.sin(a)),cy-round(radius*math.cos(a)))
            draw.line([pt(31 if major else 36),pt(40)],fill=shade,width=3 if major else 1)
            if major:
                xx,yy=pt(23); txt=str(speed)
                gauge_type(draw,xx-(len(txt)*4-1)//2,yy-2,txt,ink)
        gauge_type(draw,cx-7,cy+13,"KM/H",ink)
    for n in range(10):
        gauge_type(draw,2+n*10,105,str(n),"#d1ffcf",2)
    draw.rounded_rectangle((194,0,225,23),radius=3,fill="#271e15",outline="#6a5342")
    gauge_type(draw,206,5,"R","#887058",3)
    draw.rounded_rectangle((194,28,225,51),radius=3,fill="#ffb63d",outline="#fff0b1",width=2)
    gauge_type(draw,206,33,"R","#53321c",3)
    draw.rectangle((235,6,248,20),fill="#ffffff")
    return atlas


def motorbike():
    v=Vehicle("tracked_snowbike","Tracked Snowbike")
    b="body"
    # Rear and front each carry their own complete triangular articulated track.
    rear=v.bone("rear_suspension",b,(0,7,7))
    steering=v.bone("steering","body",(0,15.5,-6.6))
    fork=v.bone("front_suspension",steering,(0,8.5,-10))
    for parent,key,sgn in ((rear,"rear",1),(fork,"front",-1)):
        wheels=[(sgn*10.5,3.92,3.51),(sgn*16.1,1.95,1.54),(sgn*7.2,1.92,1.51)]
        v.track(parent,key,wheels,4.15,1.43,True)
        for i,(z,y,r) in enumerate(wheels):
            v.wheel(parent,f"{key}_axle_{i}",z,y,r-.23,3.6)
        for side in (-1,1):
            x=side*2.29
            v.rod(parent,"iron",(x,2,sgn*16),(x,3.9,sgn*10.5),.39,.50)
            v.rod(parent,"steel",(x,2,sgn*7.2),(x,3.9,sgn*10.5),.43,.59)
            for z,y,r in wheels: v.box(parent,"bright",(x,y,z),(.38,.58,.58))
    # Perforated tail subframe, petrol tank, projecting engine fins, skid plate.
    v.box(b,"iron",(0,5.15,1.0),(5.15,.54,11.2))
    v.box(b,"olive_shadow",(0,6.18,1.2),(4.8,1.55,7.4))
    v.box(b,"shaft",(0,8,-.8),(4.8,2.65,4.7),(-12,0,0))
    for i in range(5):
        v.box(b,"hub",(0,7.38+i*.46,-1.3),(5.42,.22,3.55),(-12,0,0))
    v.box(b,"iron",(0,6.78,2.4),(5.55,2.85,3.4))
    for side in (-1,1):
        x=side*2.54
        v.rod(b,"perforated",(x,6.85,6.9),(x,11.4,11.8),.64,1.43)
        v.rod(b,"olive_shadow",(x,7.0,6.95),(x,11.9,.0),.66,.9)
        v.rod(b,"perforated",(x,11.8,12.45),(x,12.25,6.5),.72,2.02)
        v.rod(b,"olive",(x,8.3,5.3),(x,10.3,-2.55),.65,1.93)
        v.rod(b,"iron",(x,4.15,10.5),(x,7.05,3.6),.52,.65)
        v.rod(b,"bright",(x,7.05,3.55),(x,6.22,1.4),.48)
        v.rod(b,"rubber",(x,6.15,1.25),(x+side*.90,6.15,1.25),.71)
        v.box(b,"steel",(x,7.0,2.55),(.67,1.64,1.94))
        v.rod(b,"shaft",(x*.84,8.4,-2.7),(x*1.1,5.25,-.4),.65)
        v.rod(b,"hub",(x*1.1,5.25,-.4),(x*1.06,9.0,7.9),.75)
    v.box(b,"perforated",(0,10.8,9.7),(4.8,2.2,5.25))
    for side in (-1,1):
        for row in range(2):
            for col in range(7):
                z=7.03+.74*col+.30*(row%2)
                y=11.43+.58*row
                v.box(b,"shaft",(side*2.93,y,z),(.09,.25,.31))
        # Rear drive sprocket cover and the lower run of the exposed final chain.
        v.rod(b,"olive_shadow",(side*2.83,7.09,6.3),(side*2.67,5.31,9.18),.46,1.08)
        v.rod(b,"shaft",(side*2.61,4.65,8.8),(side*2.71,5.62,3.3),.28,.26)
    v.box(b,"olive_shadow",(0,12.12,12.27),(3.8,1.25,3.15))
    # Faceted oval tank with narrower rounded shoulders on every side.
    for z, width, height, mid_y, depth in (
            (-5.46,3.38,2.75,13.54,1.32),(-4.46,4.62,4.04,13.9,1.48),
            (-3.14,5.34,4.68,14.09,1.44),(-1.77,5.44,4.56,14.09,1.46),
            (-.49,4.54,3.60,13.77,1.32),(.47,3.35,2.78,13.48,.89)):
        for offset, fraction, thickness in ((-.39,.56,.22),(-.22,.85,.30),(0,1,.28),
                                             (.19,.92,.20),(.34,.79,.14),(.45,.56,.12)):
            v.box(b,"tank",(0,mid_y+height*offset,z),(width*fraction,height*thickness,depth))
    v.box(b,"steel",(0,16.44,-2.75),(1.01,.24,1.22))
    for side in (-1,1):
        # Punched sheet, tapered by rows; open space between the tubes below it stays visible.
        for i,(z,d) in enumerate(((5.9,6.3),(6.85,5.55),(7.8,4.4),(8.6,3.5))):
            v.box(b,"perforated",(side*2.39,12-i*.58,z),(.46,.65,d))
        v.rod(b,"olive_shadow",(side*2.12,12.5,8.5),(side*2.05,9.2,6.4),.50)
        v.rod(b,"perforated",(side*2.59,10.3,10.1),(side*2.57,7.2,6.75),.41,1.50)
        for off in (-.67,.67):
            v.rod(b,"bright",(side*2.76,14.26,-2.6+off),(side*2.76,14.78,-2.6),.17,.16)
        v.rod(b,"brass",(side*2.78,14.13,-3.11),(side*2.78,14.13,-2.09),.16,.17)
        v.box(b,"shaft",(side*2.80,6.75,2.46),(.64,2.12,2.44))
        v.box(b,"hub",(side*3.09,6.83,2.12),(.47,1.79,1.92))
        for z in (1.52,2.70):
            v.box(b,"bright",(side*3.36,6.83,z),(.16,.20,.21))
    v.box(b,"olive_shadow",(0,12.15,13.05),(3.92,1.65,2.85))
    v.box(b,"olive",(0,13.08,13.05),(3.42,.26,2.65))
    tail=v.bone("taillight_glass",b,(0,12.38,14.55))
    v.box(tail,"tail",(0,12.38,14.55),(2.05,.53,.34))
    stop_filaments(v,b,(0,12.38,14.76),2.05)
    # Low saddle at z=+1 continues into the upswept brown rear cushion.
    v.box(b,"leather",(0,13.23,2.8),(4.40,1.52,4.3))
    v.box(b,"leather",(0,13.68,5.75),(4.78,1.48,3.2),(12,0,0))
    v.box(b,"leather",(0,14.12,8.12),(4.9,1.42,2.7))
    for side in (-1,1):
        v.rod(b,"seat_seam",(side*2.20,13.73,1.1),(side*2.35,14.47,8.8),.2)
    for side in (-1,1):
        x=side*2.35
        v.rod(steering,"olive_shadow",(x,16.1,-6.5),(x,10.9,-8.8),.86,1.08)
        spring(v,steering,(x,13.02,-7.85),(x,10.24,-9.0),.44,"iron")
        v.rod(fork,"steel",(x,10.9,-8.8),(x,3.92,-10.5),.57)
        v.rod(fork,"shaft",(x,6.7,-9.84),(x,3.92,-10.5),.83)
        v.rod(steering,"rubber",(x*.82,16.07,-7.0),(x*.75,9.3,-7.7),.21)
    lights=v.bone("headlight_glass",steering,(0,16.01,-8.92))
    for y in (14.90,17.12):
        v.box(steering,"lamp_rim",(0,y,-7.69),(3.48,1.86,2.24))
        v.box(lights,"lens",(0,y,-8.92),(2.96,1.45,.31))
        for side in (-1,1):v.box(steering,"iron",(side, y,-9.12),(.13,1.51,.15))
    v.box(steering,"olive",(0,13.1,-6.6),(4.7,.61,1.52))
    v.box(fork,"iron",(0,8.45,-12.2),(4.75,.45,5.30),(-6,0,0))
    handlebar(v,steering,-6.4,18.4,4.65)
    instrument_pod(v,steering,(0,19.80,-8.10),True)
    v.idle[b]={"position":{"0":[0,0,0],".6":[0,.055,0],"1.2":[0,0,0]}}
    return v


def snowmobile():
    v=Vehicle("twin_ski_snowmobile","Twin-Ski Snowmobile")
    b="body"
    rear=v.bone("track_suspension","root",(0,6.55,2))
    # One long tunnel track, with the idler at the very back and a raised front drive wheel.
    wheels=[(-4,4.88,3.10),(1.3,2.65,2.24),(7.7,2.65,2.24),(13.7,2.65,2.24),(18,3.38,2.60)]
    v.track(rear,"rear",wheels,6.8,1.49)
    for i,(z,y,r) in enumerate(wheels):
        v.wheel(rear,f"track_axle_{i}",z,y,r-.28,5.6)
    for side in (-1,1):
        x=side*3.6
        v.rod(rear,"hub",(x,2.64,1.1),(x,2.64,15.9),.42,.55)
        v.rod(rear,"shaft",(x,2.64,15.9),(x,3.4,18.1),.48)
        v.rod(rear,"shaft",(x,2.64,1.1),(x,5.71,-3.7),.48)
        v.rod(rear,"steel",(x,2.65,7.7),(x,6.6,2.55),.42)
        v.rod(rear,"graphite",(x,2.65,13.7),(x,7.85,7.05),.51)
        spring(v,b,(x*.8,6.05,8.1),(x*.8,8.15,4.5),.36,"coil")
    # Slim rear extension, aluminum tunnel, runner boards and mud flap leave the track in view.
    v.box(b,"black",(0,8.24,7.45),(8.85,.78,17.6),(4,0,0))
    v.box(b,"alloy",(0,9.06,14.88),(8.30,.47,10.4),(4,0,0))
    v.box(b,"black",(0,9.55,16.6),(7.72,.51,7.2),(4,0,0))
    flap=v.bone("snow_flap",b,(0,9.65,20.1))
    v.rod(flap,"rubber",(0,9.65,20.1),(0,5.6,21.0),7.40,.42)
    v.rod(b,"graphite",(-4.1,9.67,19.5),(4.1,9.67,19.5),.59)
    v.box(b,"graphite",(0,9.95,19.74),(5.52,1.14,.83))
    tail=v.bone("taillight_glass",b,(0,9.99,20.20))
    v.box(tail,"tail",(0,9.99,20.20),(4.82,.70,.25))
    stop_filaments(v,b,(0,9.99,20.36),4.82)
    for side in (-1,1):
        x=side*4.80
        v.rod(b,"black",(x,6.26,-3.8),(x,8.45,13.6),1.48,.63)
        for i in range(6):
            v.box(b,"alloy",(x,6.74+.22*i,-2.1+1.72*i),(1.51,.21,.36),(7,0,0))
    # The front cowl narrows in plan as its black top descends to a red-edged pointed nose.
    # Side skins enclose the tail beneath the two-height upholstered seat, above the alloy tunnel.
    for side in (-1,1):
        for za,zb,base,top_a,top_b in ((11.02,7.1,8.7,12.9,13.23),(7.1,4.9,8.3,13.23,11.83)):
            z=(za+zb)/2
            avg=(top_a+top_b)/2
            v.box(b,"graphite",(side*3.22,base+(avg-base)/2,z),(.70,avg-base,za-zb+.06))
            v.rod(b,"black",(side*3.25,top_a,za),(side*3.25,top_b,zb),.83,.32)
        v.rod(b,"graphite",(side*4.18,9.25,15.65),(side*4.26,7.12,3.7),.62,.93)
        v.rod(b,"alloy",(side*4.45,9.50,15.62),(side*4.57,7.43,4.12),.20,.17)
    body_slices=[(5.8,8.6,6.6,10.15),(3.3,9.5,6.15,11.15),(.7,10.2,5.65,12.10),
                 (-1.8,10.9,5.55,13.5),(-4.45,12.0,5.55,15.0),(-7.0,11.8,5.75,15.6),
                 (-9.55,10.8,6.25,14.75),(-11.95,8.7,6.9,13.1),
                 (-13.85,6.3,7.55,11.55),(-15.27,3.48,8.12,10.0)]
    # Cross-sections taper the bottom, crown and nose. Thin sloping plates join the
    # sections along the hood, instead of leaving square steps down the nose.
    for (za,wa,lo_a,hi_a),(zb,wb,lo_b,hi_b) in zip(body_slices,body_slices[1:]):
        n=3
        step=(za-zb)/n
        for j in range(n):
            t=(j+.5)/n
            z,w,low,top=[a+(b-a)*t for a,b in ((za,zb),(wa,wb),(lo_a,lo_b),(hi_a,hi_b))]
            h=top-low
            v.box(b,"black",(0,low+h*.13,z),(w*.75,h*.26,step+.03))
            v.box(b,"black",(0,low+h*.45,z),(w*.95,h*.45,step+.03))
            v.box(b,"graphite",(0,low+h*.73,z),(w,h*.23,step+.03))
            v.box(b,"graphite",(0,low+h*.88,z),(w*.87,h*.16,step+.03))
            v.box(b,"black",(0,low+h*.965,z),(w*.70,h*.09,step+.03))
        v.rod(b,"black",(0,hi_a+.01,za),(0,hi_b+.01,zb),min(wa,wb)*.68,.29)
        for side in (-1,1):
            v.rod(b,"graphite",(side*wa*.34,hi_a-.10,za),(side*wb*.34,hi_b-.10,zb),.71,.22)
    lights=v.bone("headlight_glass",b,(0,13.05,-12.29))
    for side in (-1,1):
        # A swept side fairing, thick towards the motor and narrow where it wraps over
        # the front shock. Each profile follows the red panel in the reference photo.
        profile=[(1.35,5.28,6.90,7.88),(-.25,5.55,6.13,9.03),(-2.50,6.02,6.05,12.31),
                 (-4.85,6.11,6.75,12.74),(-6.87,6.05,7.17,12.53),(-8.69,5.82,8.15,12.69),
                 (-10.17,5.27,9.78,12.10),(-11.52,4.66,9.04,11.28),(-12.50,4.07,10.17,10.83)]
        for (za,xa,la,ta),(zb,xb,lb,tb) in zip(profile,profile[1:]):
            for j in range(3):
                t=(j+.5)/3
                z,x,low,top=[a+(b-a)*t for a,b in ((za,zb),(xa,xb),(la,lb),(ta,tb))]
                v.box(b,"red",(side*x,(low+top)/2,z),(.70,top-low,(za-zb)/3+.03))
            v.rod(b,"red_shadow",(side*xa,la,za),(side*xb,lb,zb),.78,.25)
            v.rod(b,"red_edge",(side*xa,ta,za),(side*xb,tb,zb),.64,.23)
        # Swept charcoal accent panel with a silver keyline on the outer fairing.
        v.rod(b,"graphite",(side*6.48,8.35,-3.48),(side*6.45,10.34,-6.85),.28,.73)
        v.rod(b,"alloy",
              (side*6.60,8.39,-3.57),(side*6.55,10.32,-6.74),.13,.18)
        for j in range(3):
            v.rod(b,"red_edge",(side*6.68,8.44+.29*j,-5.22-.51*j),
                  (side*6.56,9.05+.29*j,-6.25-.51*j),.18,.26)
        v.rod(b,"red_edge",(side*5.25,14.77,-7.85),(side*4.13,13.21,-12.15),.49,.42)
        v.rod(b,"red",(side*4.13,13.21,-12.15),(side*1.40,10.34,-15.68),.45,.48)
        v.rod(b,"graphite",(side*6.00,11.4,-2.45),(side*5.95,13.10,-6.12),.65,1.13)
        v.rod(b,"black",(side*6.00,8.1,-2.12),(side*6.30,10.14,-6.14),.42,.48)
        for i in range(3):
            v.box(b,"vent",(side*6.47,9.24+i*.33,-5.2),(0.18,.18,1.48),(-14,0,0))
        v.rod(b,"steel",(side*5.15,14.41,-8.4),(side*3.5,13.5,-11.2),.34,.58)
        v.rod(b,"amber",(side*4.77,10.4,-11.05),(side*4.33,10.2,-12.36),.23,.70)
        # Slit headlights under the swept cowl brow.
        v.rod(lights,"lens",(side*4.16,13.38,-11.55),(side*1.22,12.72,-13.02),.56,.78)
    v.box(b,"vent",(0,10.14,-14.89),(3.65,.97,.62),(-13,0,0))
    v.rod(b,"black",(-2.8,8.22,-15.24),(2.8,8.22,-15.24),.48)
    for side in (-1,1):
        v.rod(b,"iron",(side*2.8,8.22,-15.24),(side*4.70,7.30,-11.51),.44)
    # Lower rider pocket at +3 px, broad pillion pad and a small upholstered red welt.
    v.box(b,"black",(0,11.05,3.12),(6.9,2.25,6.7))
    v.box(b,"black",(0,12.39,3.18),(6.1,1.22,5.0))
    v.box(b,"black",(0,13.08,6.55),(6.2,1.34,3.1),(20,0,0))
    v.box(b,"black",(0,13.48,9.08),(6.30,1.35,2.88),(1,0,0))
    for side in (-1,1):
        v.rod(b,"red_shadow",(side*3.17,13.17,10.37),(side*3.16,12.33,6.0),.29,.36)
        v.rod(b,"graphite",(side*3.1,11.93,5.8),(side*3.22,11.09,1.3),.26,.27)
    # Faceted short smoked windshield, black handlebar with thumb throttle and a dashboard pod.
    v.box(b,"black",(0,15.99,-6.48),(7.63,1.72,3.32),(22,0,0))
    v.box(b,"screen",(0,17.04,-5.85),(5.52,2.09,.53),(26,0,0))
    v.box(b,"screen",(0,18.16,-5.36),(4.38,.52,.54),(26,0,0))
    v.box(b,"graphite",(0,15.60,-3.64),(3.48,.7,1.65),(15,0,0))
    steering=v.bone("steering","body",(0,13.6,-2.4))
    handlebar(v,steering,-2.50,16.82,4.42)
    instrument_pod(v,b,(0,18.67,-4.72),False)
    for side,name in ((-1,"left"),(1,"right")):
        x=side*7.35
        ski=v.bone(name+"_ski_steer","root",(x,2.22,-10.75))
        # Twin curved front runners. The loop handle is open from tip back to its mounting tab.
        path=[(1.55,.72),(.1,.39),(-9.55,.30),(-16.05,.44),(-18.55,.94),(-20.65,2.00),(-21.58,3.0)]
        for (za,ya),(zb,yb) in zip(path,path[1:]):
            v.rod(ski,"black",(x,ya,za),(x,yb,zb),2.22,.55)
        v.rod(ski,"iron",(x,.55,-2.4),(x,.61,-15.03),.63,.54)
        v.rod(ski,"black",(x,.94,-15.43),(x,3.52,-18.63),.30,.36)
        v.rod(ski,"black",(x,3.52,-18.63),(x,3.57,-20.56),.30,.37)
        v.rod(ski,"black",(x,3.57,-20.56),(x,2.98,-21.47),.31,.32)
        v.rod(ski,"iron",(x,.82,-10.80),(x,3.26,-10.14),.70)
        v.box(ski,"steel",(x,1.08,-10.75),(1.0,.68,1.42))
        # Each vertical local Y axis runs along its link. The live renderer can
        # aim and telescope the assembly from the planted ski to the moving cowl.
        for link,tx,ty,tz in (("aft_arm",4.2,6.25,-8.27),("fore_arm",3.9,6.53,-12.5),
                               ("damper",5.50,8.03,-9.85)):
            bottom=(x,2.22,-10.75)
            dx,dy,dz=side*tx-x,ty-bottom[1],tz-bottom[2]
            length=math.sqrt(dx*dx+dy*dy+dz*dz)
            name_link=v.bone(name+"_"+link,"root",bottom)
            v.bones[name_link]["rotation"]=rounded((-math.degrees(math.asin(dz/length)),0,
                                                     math.degrees(math.atan2(dx,dy))))
            v.rod(name_link,"steel" if link=="damper" else "shaft",bottom,(x,2.22+length,-10.75),.55)
            if link=="damper":
                spring(v,name_link,(x,2.22+length*.31,-10.75),(x,2.22+length*.92,-10.75),.42,"coil")
    v.idle[b]={"position":{"0":[0,0,0],".6":[0,.04,0],"1.2":[0,0,0]}}
    return v


def write_json(path, value):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(value, separators=(",",":"))+"\n",encoding="utf-8")


def render_vehicle(vehicle, tex, yaw, pitch, size, phase=0):
    geo, anim=vehicle.files()
    scale=size[0]*.38
    oversize=(size[0]*2, size[1]*2)
    return geo_preview.render(geo, tex, geo_preview.pose(anim,["drive"],phase), yaw=yaw,pitch=pitch,
                              size=oversize,scale=scale,centre=(0,.54,0))


def view(vehicle, tex, yaw, pitch, size, phase=0):
    frame = render_vehicle(vehicle, tex, yaw, pitch, size, phase)
    frame=frame.crop(frame.getbbox())
    frame.thumbnail((size[0]-8,size[1]-10),Image.Resampling.LANCZOS)
    canvas=Image.new("RGBA",size)
    canvas.alpha_composite(frame,((size[0]-frame.width)//2,(size[1]-frame.height)//2))
    return canvas


# Shared palette for painted wood, vehicle enamel, steel and track rubber at hotbar scale.
ICON_TONES = tuple(bytes.fromhex(color) for color in (
    "1b2021", "2a2e30", "3e4444", "5d6667", "899293", "bdc4c2",
    "26392e", "394434", "48513e", "59634e", "738067", "9ca58a",
    "493237", "651e27", "8c2830", "b34138", "cf684d", "a05c4f",
    "513b31", "66452f", "805635", "a07044", "bc8d59", "d7ac74", "e9d6a8"))


def inventory_sprite(render):
    """Sample the original render with integer coverage and a fixed pixel-art palette."""
    image = render.crop(render.getbbox())
    width, height = image.size
    if width * 15 >= height * 16:
        w, h = 16, max(1, (height*16 + width//2)//width)
    else:
        w, h = max(1, (width*15 + height//2)//height), 15
    canvas = Image.new("RGBA", (16, 16))
    pixels = image.load()
    for y in range(h):
        y0, y1 = y*height//h, (y+1)*height//h
        for x in range(w):
            x0, x1 = x*width//w, (x+1)*width//w
            red = green = blue = alpha = 0
            for row in range(y0,y1):
                for col in range(x0,x1):
                    r,g,b,a = pixels[col,row]
                    red += r*a
                    green += g*a
                    blue += b*a
                    alpha += a
            if alpha < 80 * (x1-x0) * (y1-y0):
                continue
            rgb = (red//alpha, green//alpha, blue//alpha)
            tone = min(ICON_TONES, key=lambda c: sum((a-b)**2 for a,b in zip(c,rgb)))
            canvas.putpixel(((16-w)//2+x,(16-h)//2+y), (*tone,255))
    return canvas


def bake(vehicle, atlas):
    name=vehicle.name
    geo,anim=vehicle.files()
    write_json(ASSETS/f"geckolib/models/entity/{name}.geo.json", geo)
    write_json(ASSETS/f"geckolib/animations/entity/{name}.animation.json",anim)
    tex=ASSETS/f"textures/entity/{name}.png"
    tex.parent.mkdir(parents=True,exist_ok=True)
    atlas.save(tex,optimize=True)
    image=inventory_sprite(render_vehicle(vehicle,atlas,-58,12,(153,91)))
    path=ASSETS/f"textures/item/{name}_kit.png"
    path.parent.mkdir(parents=True,exist_ok=True)
    image.save(path,optimize=True)


def sheet(vehicle, tex, target):
    heading=ImageFont.truetype("C:/Windows/Fonts/segoeuib.ttf",28) if Path("C:/Windows/Fonts/segoeuib.ttf").exists() else ImageFont.load_default(28)
    sub=ImageFont.load_default(16)
    out=Image.new("RGB",(1120,670),"#e8e8e2")
    draw=ImageDraw.Draw(out)
    draw.text((28,14),vehicle.title,font=heading,fill="#243334")
    for label,x,y,angle,pitch,phase in (("Front three-quarter",0,54,-57,13,0),("Track side",560,54,-90,3,.10),
                                         ("Front suspension",0,352,-22,16,.18),("Rear three-quarter",560,352,134,11,.26)):
        frame=view(vehicle,tex,angle,pitch,(548,265),phase)
        out.paste(frame,(x+6,y+7),frame)
        draw.text((x+28,y+266),label,font=sub,fill="#435154")
    target.mkdir(parents=True,exist_ok=True)
    out.save(target/(vehicle.name+"-model-sheet.png"),optimize=True)


def main():
    args=argparse.ArgumentParser()
    args.add_argument("--sheets",type=Path,help="Write four-view inspection sheets to this directory.")
    opts=args.parse_args()
    for vehicle in (motorbike(),snowmobile()):
        atlas=paint(vehicle.used)
        bake(vehicle,atlas)
        if opts.sheets: sheet(vehicle,atlas,opts.sheets)
        print(vehicle.name,len(vehicle.bones),"bones,",sum(len(b.get("cubes",[])) for b in vehicle.bones.values()),"boxes")
    instrument_atlas().save(ASSETS/"textures/entity/winter_vehicle_instruments.png",optimize=True)


if __name__=="__main__":
    main()
