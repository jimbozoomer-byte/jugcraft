"""Apprentice cloth, the missing glassworker's bench and four tuned bells."""
from home_art import model, paint, palette, panel, noise
from blush_art import bar as b, cut, disk

W,D,H,G,P,S,L,V,R,J="walnut ebony honey gilt cream slate college_lapis college_velvet ruby jade".split()
NOTES={
    "tide":(L,"lapis_lazuli",[".xx..","x.xx.","..x..",".xx.x","x..x."]),
    "pine":("pine","spruce_sapling",["..x..",".xxx.","..x..","xxxxx","..x.."]),
    "ember":(R,"blaze_powder",["..x..","..xx.",".xxx.","xx.xx",".xxx."]),
    "snow":(V,"snowball",["x.x.x",".xxx.","xxxxx",".xxx.","x.x.x"]),
}
DESIGNS=[
    ("draught","Draught Candle","candle feather gold_nugget brick","axe","facing"),
    ("curtain_sky","Star Curtain · Sky","purple_wool gold_nugget stick blue_dye","axe","facing"),
    ("curtain_hem","Star Curtain · Hem","purple_wool gold_nugget string blue_dye","axe","facing"),
    ("diary","Apprentice's Stitched Journal","writable_book string purple_dye feather","axe","facing"),
    ("moth","Framed Lantern Moth","glass_pane honeycomb feather dark_oak_slab","axe","facing"),
    ("sewing","Ribbon and Bobbins","string pink_wool purple_wool stick spruce_slab","axe","facing"),
    ("vacant","Glassworker's Empty Desk","dark_oak_planks paper copper_ingot feather","axe","facing"),
    ("spectacles","Folded Reading Glasses","gold_nugget glass_pane glass_pane leather","axe","facing"),
    ("satchel","Surveyor's Satchel","leather paper tripwire_hook brown_dye","axe","facing"),
    ("notes","Water-Spotted Field Notes","book prismarine_crystals ink_sac paper","axe","facing"),
    ("prism","Split-Light Prism","amethyst_shard light_blue_stained_glass copper_ingot smooth_stone_slab","pickaxe","facing"),
    ("samples","Crystal Sample Tray","amethyst_shard quartz prismarine_crystals spruce_slab","axe","facing"),
    ("glassworks","Glassblower's Cooling Rack","glass_bottle copper_ingot glass_pane spruce_planks","axe","facing"),
    ("score","Echo Cylinder","note_block gold_ingot paper copper_ingot","axe","facing"),
]
DESIGNS.extend(("seal_"+key,key.title()+" Chime","note_block copper_ingot gold_nugget "+ingredient,"axe","fire")
               for key,(_,ingredient,_) in NOTES.items())


def paintings():
    def cloth(x,y):
        u=min(x,15-x)
        if u==1 or (u==0 and y%4==1):return palette(G)[2]
        if (x,y) in ((4,4),(12,3),(5,11),(10,13),(3,8),(12,9)):return palette(P)[2]
        return palette("wine" if u in (0,3,6) else "iron")[1+(noise(x,y)>130)]
    def letter(x,y):
        if x in (1,14) or y in (1,14):return palette("bronze")[2]
        if x<6 and y<7:return palette(R)[2] if x in (3,5) or y==3 else palette(G)[2]
        if 2<x<13-y%2 and y%2==1 and (x+y)%5:return palette("coffee")[1]
        return palette(P)[1+(noise(x,y)>150)]
    return {"college_velour":paint(16,cloth),"college_letter":paint(16,letter)}


def symbol(rows,x,top,z,u,mat):
    return cut([r.replace("x","a") for r in rows],x,top,z,u,.25,a=mat)


def curtain(top):
    p=[b(8,0 if top else 1,14.8,16,15 if top else 15,.7,panel(V,"north","college_velour"))]
    if top:
        p.extend([b(8,15,14.7,16,1,1.6,W),b(8,14,14.15,16,.34,.45,G)])
        p+=symbol(["...xxx.","..xx...","..x....","..x....","..xx..x","...xxx."],7.5,11.5,14.2,1,G)
    else:
        for x in range(1,16,2):p.append(b(x,0,14.8,.72,1,.54,G))
        p+=symbol(["...x...","..xxx..","xxxxxxx","..xxx..","...x..."],8,12,14.2,1,P)
        p.append(b(8,2,14.18,16,.39,.44,G))
    return p


def candle():
    p=disk(8,0,8,5,.93,"bronze")+disk(8,.93,8,2,.77,G)
    p+=disk(8,1.7,8,1,.95,"bronze")+disk(8,2.65,8,2,.72,G)
    p+=[b(8,3.37,8,3.4,7.43,3.4,P),b(8,10.8,8,.33,.83,.33,D),
        b(8,11.63,8,1.07,1.57,1.07,"butter"),b(8.16,13.2,8,.49,.8,.49,G)]
    for x,h in ((7.1,2),(8.65,3.5)):p.append(b(x,10.8-h,6.2,.52,h,.25,"chalk"))
    return p


def diary():
    p=[b(8,0,8,10,.46,13,V),b(8,.46,8,9.63,1,12.53,"linen"),b(8,1.46,8,10,.46,13,V),
       b(11,1.92,8,.35,.1,13,G),b(8,1.92,8,4,.12,3,P),b(8,2.04,8,2.5,.09,.38,D),
       b(5,1.92,8,.65,.16,13,"rose"),b(5,1.25,1.06,.65,.15,1,"rose")]
    for z in range(3,14,2):p.append(b(12.72,1.92,z,.54,.13,.32,"linen"))
    return p


def moth():
    p=[b(8,0,8,14,1.2,5,W),b(8,1.2,8,14,12,1.1,G),b(8,1.75,7.37,13,10.9,.22,L)]
    p+=cut(
        ["aa...aa","agv.vga",".agdga.","..ada..",".vgdgv.",".a...a."],8,11.7,6.96,1.46,.55,a=P,g=G,v=J,d=D)
    return p


def tray():
    return [b(8,0,8,14,1,10,W)]+[b(x,1,8,.6,1.5,10,H) for x in (1.3,14.7)]+[
        b(8,1,z,12.8,1, .6,H) for z in (3.3,12.7)]


def sewing():
    p=tray()
    for x,z,h,c in ((4,8,5,V),(8,9,6,J),(12,8,4,"rose"),(8,5.6,3,G)):
        p+=disk(x,1,z,1.63,.5,H)+disk(x,1.5,z,1.25,h,c)+disk(x,1.5+h,z,1.63,.5,H)
        p.append(b(x,2+h,z,.45,.31,.45,W))
    return p


def desk():
    p=[b(8,13.7,8,16,2.1,15,W),b(8,11,13,14,2.7,1.7,D),
       b(8,11.2,2.7,11,2.5,1.25,"mahogany"),b(8,12,1.82,2,.5,.63,G),
       b(6,14.8,8,7.8,.12,9,panel(P,"up","college_letter")),
       b(13,14.8,12,2.1,1.16,2.1,D)]
    for x in (1.5,14.5):
        for z in (2.5,13.5):
            p.extend([b(x,0,z,1.84,13.7,1.84,W),b(x,.65,z,2,.55,2,"bronze")])
    return p


def glasses():
    p=[b(8,0,9,14,.74,9,"wine"),b(8,1.81,7,1.5,.28,.28,G)]
    for x in (4.74,11.26):
        p.extend([b(x,.85,7,4.43,2,.21,J),b(x,1.1,10.4,.23,.23,6.5,G)])
        for y in (.74,2.85):p.append(b(x,y,7,4.76,.27,.4,G))
        for dx in (-2.4,2.4):p.append(b(x+dx,1,7,.27,1.85,.4,G))
    return p


def bag():
    p=[b(8,0,8,13,9,8,W),b(8,5,3.5,13,4.25,1,"mahogany"),b(8,9,8.4,13,.65,7.8,"mahogany"),
       b(8,10.95,8,5,.65,.84,D),b(4,9,10,2,3,1,P)]
    for x in (5.7,10.3):p.append(b(x,9.65,8,.46,1.3,.84,D))
    for x in (4.5,11.5):
        p.extend([b(x,1,2.74,1.2,8.12,.52,D),b(x,3.78,2.37,1.6,1.52,.26,G)])
    return p


def notes():
    return [b(8,0,8,14,.49,10,L),b(8,.49,8,13.5,.46,9.6,"linen"),
            b(8,.95,8,13,.15,9.3,panel(P,"up","college_letter")),b(3.2,1.1,8,.49,.18,11,J),
            b(11,1.1,6,2,.9,2,D),b(11,2,6,1.5,.44,1.5,G)]


def prism():
    p=disk(8,0,8,6,1,S)+disk(8,1,8,4,1,"bronze")
    for i,(c,w) in enumerate(((L,7),(J,6),("chalk",5),("rose",4),(V,3),(L,2))):
        p.append(b(8,2+i*1.7,8,w,1.7,w,c))
    for x in (3,13):p.extend([b(x,1,8,.76,6,.76,G),b(x,7,8,2,.64,.8,G)])
    return p


def samples():
    p=tray()
    for x,z,h,c in ((4,8,4,J),(7,9,6,V),(11,9,3,P),(10,6,4,L)):
        p.extend([b(x,1,z,2,h,2,c),b(x,1+h,z,1,.75,1,c)])
    return p


def rack():
    p=[b(8,0,8,14,1,10,W),b(8,9,9,13,.74,2,G)]
    for x in (2,14):p.append(b(x,1,9,1,10,1,"bronze"))
    for x,c in ((4,J),(8,L),(12,"jade")):
        p+=disk(x,2,9,1.78,3,c)
        p.extend([b(x,5,9,1,5,1,c),b(x,10,9,1.62,.6,1.62,P)])
    return p


def score():
    p=[b(8,0,8,14,2,12,W),b(8,2,9,10,6,5,"bronze"),b(8,3,9,10,4,7,G),
       b(8,8,9,10,.6,3,G),b(8,3,9,12,.37,.37,D)]
    for x in (2,14):p.append(b(x,2,9,1,6,1,W))
    for i,x in enumerate((4,6,8,10,12)):
        p.extend([b(x,2,4,1,2.7,.85,P),b(x,4.7,4,1,1,.85,(V,"pine",L,R,"pine")[i]),
                  b(x,6+i%2,6.46,.43,.45,.41,D)])
    return p


def bell(i,key,on):
    c,_,rows=NOTES[key]
    metal="butter" if on else "bronze"
    p=[b(8,0,8,14,1,12,W),b(8,14.6,8,14,1.4,3,W),
       b(8,12.9,8,.75,1.7,.75,G),b(8,5+i,8,1,2,1,G)]
    for x in (1.75,14.25):
        p.extend([b(x,1,8,1.5,13.6,2,W),b(x,12,6.74,1,.95,.52,G)])
    p+=disk(8,7+i,8,4.6-i*.34,1,metal)+disk(8,8+i,8,3.63-i*.34,4.9-i,metal)
    p.extend([b(8,1,2.62,7,5,.98,c),b(8,1,4.5,1,2,3,W)])
    p+=symbol(rows,8,5.62,1.95,.85,"chalk" if on else G)
    return p


def models():
    parts={"draught":candle(),"curtain_sky":curtain(True),"curtain_hem":curtain(False),"diary":diary(),
           "moth":moth(),"sewing":sewing(),"vacant":desk(),"spectacles":glasses(),"satchel":bag(),"notes":notes(),
           "prism":prism(),"samples":samples(),"glassworks":rack(),"score":score()}
    for i,key in enumerate(NOTES):
        for on in (False,True):parts["seal_"+key+("_lit" if on else "")]=bell(i,key,on)
    return {"college_"+k:model(p,W,gui=1.04) for k,p in parts.items()}
