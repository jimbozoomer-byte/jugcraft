"""The Christmas counter in the owner's seventh November 22 reference."""
from math import cos, pi, sin
from PIL import Image
from asset_png import save_rgba
from christmas_toy_railway import ASSETS, DIRS, element, write
from model_writer import finish_elements

CLOTH = "yuletide_runner_weave"


def box(x, y, z, X, Y, Z, paint):
    part = element((x, y, z, X, Y, Z, "brass" if paint == "copper" else paint))
    if paint == "copper":
        for face in part["faces"].values():
            face.update(texture="#copper",uv=[3,3,9,9])
    return part


def turn(piece, axis, angle, centre):
    piece["rotation"] = {"axis": axis, "angle": angle, "origin": centre}
    return piece


def tabletop_fir():
    b = box
    pieces = [b(4.5, 0, 4.5, 11.5, 2.6, 11.5, "scarlet"),
              b(4.3, 1.65, 4.3, 11.7, 2.1, 11.7, "brass"),
              b(7, 2.6, 7, 9, 7, 9, "wood")]
    baubles = ("lemon", "berry", "blue", "icing")
    for tier, (height, radius) in enumerate(((3.2, 5.6), (5.5, 4.5), (7.8, 3.4), (10, 2.3))):
        # Boughs reach to eight compass points, with lighter new growth at their ends.
        pieces.append(b(8-radius*.5, height, 8-radius*.5, 8+radius*.5, height+2.4, 8+radius*.5, "pine"))
        for arm in range(4):
            angle = arm * pi / 2 + (tier % 2) * pi / 4
            dx, dz = cos(angle), sin(angle)
            for n in (1, 2):
                spread = radius * (.43 if n == 1 else .31)
                x, z = 8 + dx*radius*.36*n, 8 + dz*radius*.36*n
                y = height + (2-n)*.65
                pieces.append(b(x-spread,y,z-spread,x+spread,y+1.65,z+spread,"pine" if n == 1 else "needle"))
            x, z = x + (spread+.06)*dx, z + (spread+.06)*dz
            pieces.append(b(x-.55,y-.07,z-.55,x+.55,y+.95,z+.55,baubles[(arm+tier)%4]))
            pieces.append(b(x-.24,y+.95,z-.24,x+.24,y+1.19,z+.24,"brass"))
    pieces += [b(7.6,12.05,7.6,8.4,13.55,8.4,"brass"),
               b(7.12,13.25,7.12,8.88,14.62,8.88,"lemon"),
               b(7.55,14.62,7.55,8.45,15.45,8.45,"glass")]
    return pieces


def chamberstick(lit):
    b = box
    pcs = [b(4,0,4.6,11.3,.65,11.4,"copper"), b(4.6,.65,4.8,11,1,11.2,"brass"),
           b(5.1,1,5.3,10.5,1.45,10.7,"copper"),
           b(6.4,1.45,6.6,9.25,2.45,9.45,"copper"), b(6.95,2.45,7.1,8.75,8.9,8.95,"copper"),
           b(6.65,3.2,6.85,9.05,3.78,9.15,"brass"), b(6.35,8.8,6.55,9.35,9.4,9.55,"brass"),
           b(6.85,9.4,7.05,8.85,14.05,9.05,"icing"),
           b(6.75,12.35,7.22,7.1,13.86,7.78,"ivory"), b(7.58,13.95,7.72,8.02,14.57,8.16,"coal")]
    # A bent carrying ear is open through the middle.
    pcs += [b(10.55,1,7.6,12.05,1.55,8.4,"brass"), b(11.55,1.55,7.65,12.2,3.2,8.35,"brass"),
            b(10.55,3.15,7.6,11.9,3.65,8.4,"brass"), b(10.35,.8,7.65,10.95,3.42,8.35,"brass")]
    if lit:
        for flame in (b(7.25,14.38,7.45,8.45,15.32,8.65,"glass"),
                      b(7.72,15.30,7.85,8.29,15.98,8.45,"lemon")):
            flame["light_emission"] = 14
            pcs.append(flame)
    return pcs


def ribbon_parcels():
    pieces = []
    for x,z,w,h,d,paper,band in ((1,3,7.3,6.4,7.8,"berry","lemon"),(8.9,6.8,6,4.4,6.3,"ivory","scarlet"),
                                 (8.7,1.9,4.9,7.2,4.6,"green","brass")):
        pieces += [box(x,0,z,x+w,h,z+d,paper), box(x-.12,h-.83,z-.12,x+w+.12,h,z+d+.12,paper)]
        mx, mz = x+w/2, z+d/2
        pieces += [box(mx-.42,0,z-.25,mx+.42,h+.15,z+d+.25,band),
                   box(x-.25,0,mz-.44,x+w+.25,h+.28,mz+.44,band)]
        for side in (-1,1):
            centre = [mx+side*.87,h+.79,mz]
            pieces.append(turn(box(centre[0]-.90,h+.5,mz-.4,centre[0]+.90,h+1.08,mz+.4,band),
                               "z",side*22.5,centre))
        pieces.append(box(mx-.43,h+.28,mz-.45,mx+.43,h+.96,mz+.45,band))
    return pieces


def cookie_plate():
    b = box
    pieces = [b(3,.0,4,13,.50,12,"green"), b(2,.50,3,14,1.05,13,"ivory")]
    # Raised porcelain lip with chamfered corners leaves the biscuits visible from the front.
    for x,z,X,Z in ((2.8,2,13.2,3.25),(2.8,12.75,13.2,14),(1,3.25,2.35,12.75),(13.65,3.25,15,12.75)):
        pieces.append(b(x,.6,z,X,1.55,Z,"ivory"))
        if X-x > Z-z:
            pieces.append(b(x+.3,1.55,z+.5,X-.3,1.72,Z-.45,"green"))
    # Two cut-out gingerbread people laid head-to-toe on the platter.
    for x,z,sign in ((5.25,5.45,1),(10.55,10.55,-1)):
        for dx,dz,w,d in ((0,0,2.8,2.25),(0,1.97,2.3,2.35),(-1.5,1.65,1.25,1),
                           (1.5,1.65,1.25,1),(-.86,3.72,1.28,1.58),(.86,3.72,1.28,1.58)):
            cx,cz=x+dx,z+sign*dz
            pieces.append(b(cx-w/2,1.03,cz-d/2,cx+w/2,1.70,cz+d/2,"ginger"))
        for dx in (-.53,.53):
            pieces.append(b(x+dx-.15,1.70,z-.17,x+dx+.15,1.87,z+.17,"chocolate"))
        for dz,mat in ((1.58,"icing"),(2.48,"berry")):
            cz=z+sign*dz
            pieces.append(b(x-.24,1.70,cz-.24,x+.24,1.93,cz+.24,mat))
    return pieces


def panel_wreath():
    pieces = []
    for i in range(16):
        angle = i*pi/8
        x,y = 8+4.92*cos(angle), 8.8+4.92*sin(angle)
        pieces.append(box(x-1.41,y-1.38,13.25,x+1.41,y+1.38,15.97,"pine"))
        x,y = x+.43*sin(angle),y-.43*cos(angle)
        pieces.append(turn(box(x-.64,y-1.12,12.55,x+.64,y+1.12,13.95,"needle"),"z",22.5 if i%2 else -22.5,[x,y,13.2]))
        if i % 3 == 1:
            pieces.append(box(x-.40,y-.31,12.08,x+.4,y+.49,12.88,"berry"))
    for x,s in ((6.55,1),(9.45,-1)):
        pieces.append(turn(box(x-1.4,3.55,11.9,x+1.4,5.35,12.76,"scarlet"),"z",s*22.5,[x,4.45,12.3]))
        pieces.append(turn(box(x-.48,1.0,12.18,x+.48,4.18,12.88,"berry"),"z",-s*22.5,[x,2.59,12.5]))
    pieces.append(box(7.3,3.72,11.46,8.7,5.03,12.72,"ribbon"))
    return pieces


def runner():
    image = Image.new("RGB",(16,16))
    for z in range(16):
        for x in range(16):
            hem = z in (1,14)
            motif = abs((x % 8)-4) + abs(z-8)
            colour = ((205,157,80) if hem or motif == 2 else (106,35,46) if z in (0,2,13,15)
                      else (169,44,52))
            weave = ((x+z)%2)*5 - (x%3)*2
            image.putpixel((x,z),tuple(c+weave for c in colour))
    save_rgba(image,ASSETS/f"textures/block/{CLOTH}.png")
    return [{"from":[0,0,3],"to":[16,.35,13],"faces":{f:{"texture":"#cloth","uv":[0,0,16,16]} for f in DIRS}}]


def generate():
    models = {"ribboned_table_fir": tabletop_fir(), "copper_chamberstick":chamberstick(False),
              "copper_chamberstick_lit":chamberstick(True), "iced_gingerbread_plate":cookie_plate(),
              "red_bow_panel_wreath":panel_wreath(), "woven_yuletide_runner":runner(),
              "ribboned_parcel_stack":ribbon_parcels()}
    for name, parts in models.items():
        finish_elements(parts)
        textures = {"enamel":"jugcraft:block/christmas_railway_enamel","particle":"jugcraft:block/christmas_railway_enamel"}
        if name.startswith("copper_chamberstick"):
            textures["copper"] = "minecraft:block/copper_block"
        if name == "woven_yuletide_runner":
            textures.update(cloth="jugcraft:block/"+CLOTH,particle="jugcraft:block/"+CLOTH)
        model = {"parent":"minecraft:block/block","textures":textures,"elements":parts}
        write(ASSETS/f"models/block/{name}.json",model)
        if name.endswith("_lit"):
            continue
        variants = {}
        for i,direction in enumerate(("north","east","south","west")):
            key = "facing="+direction
            base = {"model":"jugcraft:block/"+name,"y":i*90}
            if name == "copper_chamberstick":
                variants[key+",lit=false"] = base
                variants[key+",lit=true"] = {**base,"model":base["model"]+"_lit"}
            else:
                variants[key] = base
        write(ASSETS/f"blockstates/{name}.json",{"variants":variants})
        write(ASSETS/f"items/{name}.json",{"model":{"type":"minecraft:model","model":"jugcraft:block/"+name}})


if __name__ == "__main__":
    generate()

