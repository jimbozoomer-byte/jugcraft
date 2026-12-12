"""A canal lighter riding on four glazed lift shoes."""
from lunar_residents import Atlas,P,bitmap
from canal_art import icon
from martian_art import BROWN,GOLD,CREAM
from red_archive import INK,RED
import lunar_groves as kit

P["cedar"]=["#351e2c","#512633","#763337","#a04b30","#bf6e37","#e69549","#ffcd73"]
P["canvas"]=["#49304a","#704453","#a76854","#c99461","#e2b674","#f9d899","#fff6c9"]


def generate():
    # Cabinet sides, handwoven blanket and cargo rope share the same
    # pixel scale. Reserve the bright pass for the ceramic lift bands.
    from tide_court import ink,braid,enamel
    a=Atlas(256)
    def boards(d,f,w,h):
        for y in range(h):
            for x in range(w):
                k=1 if y%4==3 else 4 if y%4==0 else 3
                if (x*7+y//2)%17 in (0,1,7):k+=1
                if x in (1,w-2):k=5 if y%4==1 else 2
                d.point((x,y),P["cedar"][k])
    def chest(d,f,w,h):
        boards(d,f,w,h)
        for x in (1,w-3):
            for y in range(h):
                d.point((x,y),ink["B"])
                d.point((x+1,y),ink["F" if y%4==0 else "D"])
        if f in ("front","back"):
            bitmap(d,["EDDE","DkkD","BEEB"],ink,w//2-2,1)
    def cushion(d,f,w,h):
        for y in range(h):
            for x in range(w):
                k="sstuuvuut"[x%9]
                if (x+y)%7==0:k="v"
                if x in (0,w-1) or y in (0,h-1):k="s"
                if y==1:k="E"
                if y==h-2:k="B"
                d.point((x,y),ink[k])
    def parcel(d,f,w,h):
        for x in range(w):
            for y in range(h):
                k=4+(x%5==1)-(y==h-1)-(x in (0,w-1))
                if x in (w//2-1,w//2) or y==h//2:k=1+(x+y)%2
                d.point((x,y),P["canvas"][k])
    def light(d,f,w,h):
        for x in range(w):
            for y in range(h):d.point((x,y),ink["565344"[(x+y)%6]])
    a.bone("hull")
    a.part((-10,-5,-13),(20,3,26),"cedar",boards)
    a.part((-8,-4,-15),(16,2,2),"orichalc",enamel)
    a.part((-7,-5,13),(14,3,2),"cedar",boards)
    # The pilot sits ahead of the cargo. A low padded back keeps the
    # parcel clear of their head in both the full and empty model.
    a.part((-5,-8,-10),(10,3,10),"carmine",cushion)
    a.bone("back","hull",(0,-7,0),(-10,0,0))
    a.part((-5,-7,0),(10,8,2),"carmine",cushion)
    a.bone("bench","hull")
    a.part((-9,-12,3),(18,7,10),"cedar",chest)
    a.part((-9,-14,3),(18,2,10),"cedar",chest)
    a.part((-6,-8,-13),(12,3,2),"abyss",enamel)
    for sign in (-1,1):
        a.part((sign*9-1,-7,-11),(2,2,22),"orichalc",level=4)
        for z in (-9,9):
            a.part((sign*10-3,-4,z-4),(6,4,8),"abyss",enamel)
            a.part((sign*10-2,0,z-3),(4,1,6),"orichalc",level=2)
        a.bone("rail"+str(sign),"hull",(sign*9,-6,-12),(28,0,-sign*12))
        a.part((-1,-5,-1),(2,5,2),"orichalc")
        a.part((-2,-6,-1),(4,2,2),"cedar")
        a.bone("trim"+str(sign),"hull")
    a.bone("load","hull")
    a.part((-8,-20,4),(9,6,8),"canvas",parcel)
    a.part((1,-18,5),(6,4,7),"carmine",braid)
    a.bone("lift")
    for x in (-10,10):
        for z in (-9,9):a.part((x-3,-.2,z-4),(6,1,8),"abyss",light)
    a.finish("hover_freight_cart")
    kit.item("hover_freight_cart",flat=True,standalone=True)
    icon("hover_freight_cart",[
        "................",".........kkkk...",".......kkwgggkk.","......kwggwggdk.",
        "......kdkkdkkdk.","...kkkkdggdggdk.","..krrrkkddkddkk.",".kkrmrkkggggkkk.",
        "kgkmmkgdkddkbbk.","kdgggddkbbbbtak.","kbdddkkbtakkkk..",".kbbkbkkk.......",
        "..katk..........","...kk...........","................","................"
    ],dict(k=INK[0],w=CREAM[6],g=GOLD[4],d=BROWN[2],r=RED[5],m=RED[2],b=INK[2],t=INK[5],a=INK[7]))
    return {
        "entity.jugcraft.hover_freight_cart":"Hover Freight Cart",
        "mars.jugcraft.cart_other":"Only the pilot who placed this cart can board, pack or open it.",
        "mars.jugcraft.cart_full":"Unload the hold before packing the cart.",
        "mars.jugcraft.cart_clear":"Allow three clear blocks across and overhead on a level landing.",
        "mars.jugcraft.cart_drive":"Forward and back to travel. Steer left or right. Jump brakes. Sneak to get off.",
        "mars.jugcraft.cart_park":"Use to board. Sneak to open the hold. Sneak with shears to pack an empty cart."
    }
