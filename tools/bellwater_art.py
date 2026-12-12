"""Bellmarket mussel beds and chowder. Original Minecraft pixel art by OpenAI Codex (GPT-6).

The owner library's hollow_pearl.png suggested the cool rim. baked_cod_stew.png
and corn_soup.png informed the warmer broth. The willow weave and crescent
inlay follow the existing Bellmarket wood and canal stone.
"""
from PIL import Image
from canal_art import box, icon, paint
from martian_art import colors, store
from milkglass_porch import BLUE, CORD, MILK, turn
from model_writer import finish_elements
from wayfarer import A, J, M, save


SHELL = colors("131829 24243e 39334d 514364 685681 827598 87a9b9 c3dddc")
PEARL = colors("353950 575773 7e7998 9a98af a8bfc2 bdd9d0 e4ded7 faf1d9")
MEAT = colors("613b49 8e5154 ad6a60 ce8166 de9b77 eebb83 f7d9a6 ffe8bf")
REED = colors("263044 344154 4a5866 617277 778b88 91a39c b0b8a7 d9cdb2")
LEAF = colors("233c44 345954 4a796e 6a9881 92b69a c2c8a0 d3d5aa e3e0b5")


def bitmap(name, rows, palette):
    im = Image.new("RGB", (16, 16), palette[0])
    paint(im, 0, 0, " ".join(rows), palette)
    store(name, im)
    return im


def surfaces():
    # Interlacing reeds alternate over and under, broad at the centre,
    # narrow and bound with cord at the turned lip.
    weave = Image.new("RGB", (16, 16), REED[1])
    for y in range(0, 16, 4):
        for x in range(0, 16, 4):
            vertical = (x + y) % 8 == 0
            marks = "3452 3552 3451 2321" if vertical else "2321 4553 3432 2221"
            paint(weave, x, y, marks, REED)
    store("bellwater_weave", weave)
    rim = Image.new("RGB", (16, 16), REED[2])
    for y in range(0, 16, 4):
        paint(rim, 0, y, "5344554345544345 3233343233432333 2122221222122222 1011110111011111", REED)
    for x in (2, 10):
        paint(rim, x, 0, ".45 452 52. 2..", CORD)
    store("bellwater_binding", rim)

    bitmap("bellwater_valve", [
        "0000011221000000","0000132332100000","0001233443210000","0002344554321000",
        "0013456554432100","0124556655443210","1234567665543210","1235676655443210",
        "2346766554432210","2356655443322110","2345554333222100","1234443332221000",
        "1233332222110000","0122222111000000","0011111000000000","0000000000000000",
    ], SHELL)
    # Iridescent lines are strongest along one lip and around the hinge.
    face = bitmap("bellwater_inner", [
        "0000123321000000","0001355543100000","0013567665310000","0014676655421000",
        "0125665444321000","1236654333342100","1346543222232100","2465432222233210",
        "2565432222233210","2566543222332210","1356654333332100","1245665443321000",
        "0124566543210000","0012345432100000","0001233210000000","0000111000000000",
    ], PEARL)
    paint(face, 3, 5, "...12.. ..2343. .456653 3456753 3455432 .23321. ..110..", MEAT)
    store("bellwater_inner", face)

    # The shell mosaic tessellates at block edges. Four cut pieces, blue
    # mortar and a pale crescent give it a motif visible across the quay.
    bitmap("bellwater_nacre_tile", [
        "1222233412222334","2655556316555563","2544457315444573","2543566215435662",
        "2545664215456642","2456643214566432","3366432323664323","4432223244322232",
        "1222233412222334","2655556316555563","2544457315444573","2543566215435662",
        "2545664215456642","2456643214566432","3366432323664323","4432223244322232",
    ], PEARL)
    glaze = Image.new("RGB", (16, 16), BLUE[3])
    for y in (0, 8):
        paint(glaze, 0, y, "5666566656665666 2123212321232123 4554455445544554 "
              "5345534553455345 3433343334333433 2232223222322232 1121112111211121 0101010101010101", BLUE)
        paint(glaze, 0, y, "4555455545554555", PEARL)
    store("bellwater_glaze", glaze)
    broth = bitmap("bellwater_broth", [
        "1223344544433211","2344556555554321","3456656665555432","4566556667655543",
        "4555555566656554","4556555555566554","3456655566555554","3455555567655543",
        "4565565556655433","4566666555555443","3455556556555543","3456655555655543",
        "2345566555555432","1234455555444321","1122334444433211","0111223333322110",
    ], MEAT)
    for x, y in ((3, 3), (7, 8), (10, 4)):
        paint(broth, x, y, "76 54", MILK)
    for x, y in ((3, 8), (10, 10), (6, 4)):
        paint(broth, x, y, ".4 32", LEAF)
    store("bellwater_broth", broth)

    icon("bellwater_mussel", [
        "................","...........23...",".........23563..","........245763..",
        "......234576631.",".....2345676531.","....23455665531.","...234565555321.",
        "..234565544321..",".234565443321...",".23565443321....",".2454443321.....",
        ".133333221......","..122211........","...110..........","................",
    ], {str(i): v for i,v in enumerate(SHELL)})
    icon("bellwater_nacre", [
        "................","...........12...",".........13561..","........146671..",
        "......12467752..",".....135675531..","...13567655531..","..146765445531..",
        ".1467654555431..",".256545555431...",".24545665431....",".1356665431.....",
        "..24555431......","...233321.......","....111.........","................",
    ], {str(i): v for i,v in enumerate(PEARL)})


def part(lo, hi, side, u=0, v=0, top=None):
    return box(list(lo), list(hi), (side, u, v), top)


def model(name, parts, particle):
    finish_elements(parts)
    textures = {face["texture"][1:]: J+"block/"+face["texture"][1:]
                for piece in parts for face in piece["faces"].values()}
    textures["particle"] = J+"block/"+particle
    save(A/f"models/block/{name}.json",
         dict(parent=M+"block/block", textures=textures, elements=parts))


def valve(x, y, z, w, length, texture, angle=0, raised=False):
    # Split the outline at the pointed hinge and broad shoulder. Each strip
    # samples its own slice of one painted shell, preserving the growth lines.
    pivot = [x, y, z]
    out = []
    for left, right, start, end, h in [(-.25,.25,0,.22,.53),(-.45,.45,.22,.48,.78),
                                       (-.5,.5,.48,.78,.9),(-.35,.35,.78,1,.62)]:
        lo = [x+w*left, y, z+length*start]
        hi = [x+w*right, y+h, z+length*end]
        e = part(lo, hi, "bellwater_valve", 4, 8)
        e["faces"]["up"] = dict(texture="#"+texture, uv=[2+(left+.5)*10,1+start*13,
                                                          2+(right+.5)*10,1+end*13])
        if raised:
            turn(e, "x", -45, pivot)
        elif angle:
            turn(e, "y", angle, pivot)
        out.append(e)
    return out


def basket(age):
    mat, edge = "bellwater_weave", "bellwater_binding"
    parts = [part([2,0,2],[14,1.25,14],mat,1,1)]
    for x in (1,14):
        parts.append(part([x,.65,1],[x+1,3.5,15],edge,0,0))
        for z in (4,10):
            parts.append(part([x,3.5,z],[x+1,4.75,z+1],edge,2,0))
        parts.append(part([x,4.75,4],[x+1,5.5,11],edge,0,0))
    for z in (1,14):
        parts.append(part([2,.65,z],[14,3.5,z+1],edge))
    if age:
        parts += valve(4.5,1.25,3.7,2.9,4,"bellwater_valve",-22.5)
        parts += valve(10,1.25,5,2.6,3.5,"bellwater_valve",22.5)
    if age >= 2:
        parts += valve(8.5,1.25,8.5,3.7,4.4,"bellwater_valve",-15)
        parts += valve(4.3,1.25,8.4,3.1,4.5,"bellwater_valve",15)
    if age == 3:
        parts += valve(10.7,1.5,4.5,3.5,4.5,"bellwater_inner",-22.5)
        parts += valve(10.7,1.65,4.5,3.4,4.1,"bellwater_inner",raised=True)
    # The tray stands just below the waterline. Its four tied willow feet
    # keep silt off the brood and make a portable basket legible on dry land.
    for piece in parts:
        for point in ("from","to"):
            piece[point][1] += 10
        if "rotation" in piece:
            # Each group shares a hinge. Replace the list before translating.
            pivot = piece["rotation"]["origin"]
            piece["rotation"]["origin"] = [pivot[0],pivot[1]+10,pivot[2]]
    for x in (2,12.5):
        for z in (2,12.5):
            parts.append(part([x,0,z],[x+1.5,10,z+1.5],edge,4,0))
    model("canal_mussel_basket_"+str(age), parts, mat)


def chowder():
    wall, soup = "bellwater_glaze", "bellwater_broth"
    parts = [part([5,0,5],[11,1,11],wall), part([4,1,4],[12,2,12],wall,0,4)]
    # A chamfered soup surface rests inside the enamel lip, with the same
    # texel positions across its three strips.
    for x,z,u,v in ((3,4,13,12),(4,3,12,4),(4,12,12,13)):
        parts.append(part([x,2,z],[u,4.2,v],wall,0,2,(soup,x,z)))
    for x,z,u,v in ((2,4,3,12),(13,4,14,12),(4,2,12,3),(4,13,12,14),
                    (3,3,4,4),(12,3,13,4),(3,12,4,13),(12,12,13,13)):
        parts.append(part([x,2,z],[u,4.7,v],wall,1,0))
    parts += valve(5.85,4.14,5.0,2.7,3.9,"bellwater_inner",-22.5)
    parts += valve(5.85,4.23,5.0,2.4,3.5,"bellwater_inner",raised=True)
    parts += valve(9.25,4.15,8.1,2.8,3.6,"bellwater_valve",22.5)
    model("bellmarket_chowder",parts,wall)


def market_skiff():
    # Paint the 128px native cargo-boat atlas at block texel scale. The
    # willow strakes follow each board; an inlaid crescent faces each bank.
    hull = colors("182330 243644 34495b 486477 64879a 86abb6 abc8c6 d9e4cf")
    rope = colors("3b302e 564138 74594a 96765b b7946a d1b585 e7d1a6 f7e6c2")
    im = Image.new("RGBA",(128,128))
    def panel(u,v,w,h,material,axis=False):
        for y in range(h):
            for x in range(w):
                a,b=(y,x) if axis else (x,y)
                k=2+(b%4!=3)+(a//5+b//4+u)%3
                if b%4==3:k=1+(a//8+b)%2
                if a in (0,(h if axis else w)-1):k=max(1,k-1)
                im.putpixel((u+x,v+y),material[k]+(255,))
    def cuboid(u,v,w,h,z,material):
        for x,y,a,b in [(z,0,w,z),(z+w,0,w,z),(0,z,z,h),(z,z,w,h),
                         (z+w,z,z,h),(2*z+w,z,w,h)]:
            panel(u+x,v+y,a,b,material)
    cuboid(0,0,28,16,3,hull)
    for v,w in [(19,18),(27,16),(35,28),(43,28)]:
        cuboid(0,v,w,6,2,hull)
        for u in (2,w+4):
            for x in range(w):
                im.putpixel((u+x,v+2),PEARL[4+(x//6)%3]+(255,))
                im.putpixel((u+x,v+6),hull[1]+(255,))
            for x in (2,w-3):
                paint(im,u+x-1,v+2,"25 34 23 13 12 12",rope)
            if w==28:
                paint(im,u+11,v+3,"..76. .65.. .676. ..567",PEARL)
    for v in (0,20):
        panel(62,v,42,20,hull)
        for x in range(63,85,4):
            paint(im,x,v+4,"43 54 43 32",rope)
    # A lidded fishing creel with split willow over-and-under, rope rails
    # and a nacre latch. Give the lid a different weave from the sides.
    for base,high in ((59,4),(76,8)):
        cuboid(0,base,12,high,12,REED)
        for u in (12,24):
            for y in range(12):
                for x in range(12):
                    k=(4 if (x//2+y//2)%2 else 2)+int((x+y)%3==0)
                    if min(x,y,11-x,11-y)==0:k=2+(x+y)%2
                    im.putpixel((u+x,base+y),REED[k]+(255,))
        for u in (0,12,24,36):
            for y in range(high):
                for x in range(12):
                    k=(3 if y%3 else 1)+int((x//3+y//2)%2!=0)
                    if x in (1,10):k=4+(y%2)
                    if y==0:k=6-(x%4==0)
                    im.putpixel((u+x,base+12+y),rope[k]+(255,))
        for x in (14,21):
            for y in range(1,11):im.putpixel((x,base+y),rope[4+y%2]+(255,))
    cuboid(0,59,2,4,1,PEARL)
    im.save(A/"textures/entity/bell_willow_market_skiff.png")
    icon("bell_willow_market_skiff",[
        "................","................","..........21....",".........451....",
        "...3222.351.....","..56665151......","..4343421....76.","..544432..77665.",
        ".75443327665541.",".67667766545421.","..454544332321..","...3433222211...",
        "....1221111.....","................","................","................",
    ],{str(i):c for i,c in enumerate(hull[:3]+rope[3:6]+PEARL[5:7])})


def generate():
    surfaces()
    for age in range(4):
        basket(age)
    chowder()
    market_skiff()
