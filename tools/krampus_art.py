"""Plum, charcoal, gilt and candlelight. Small original pixel motifs for the winter court."""
import random
import hollow_insignia as insignia
from PIL import Image, ImageDraw

GOLD="#efac43"
GLOW="#fff0a0"
INK="#23192d"
RED="#a52643"
BERRY="#fa5066"
ICE="#9beaea"
CREAM="#ffebcd"
BRASS="#9d5626"


def symbol(d,key):
    if key in ("bell","crossing_bell"):
        d.rectangle((6,1,9,4),GOLD)
        d.rectangle((7,2,8,3),INK)
        d.polygon([(2,11),(4,9),(5,5),(6,4),(9,4),(10,5),(11,9),(13,11),(13,12),(2,12)],GOLD)
        d.line([(6,5),(6,7),(5,9)],GLOW)
        d.line([(9,5),(10,9),(11,10)],BRASS)
        d.line([(3,11),(12,11)],GLOW)
        d.rectangle((7,13,8,14),BERRY)
        if key=="crossing_bell":
            for x in (2,10):d.rectangle((x,2,x+3,4),RED)
            d.rectangle((6,3,9,4),BERRY)
    elif key=="hoof":
        for x in (3,9):
            d.polygon([(x,10),(x+2,4),(x+3,5),(x+3,12),(x,11)],CREAM)
            d.point((x+1,13),GOLD)
    elif key=="letter":
        d.rectangle((2,4,13,11),CREAM)
        d.line([(2,4),(7,8),(8,8),(13,4)],BRASS)
        d.rectangle((7,8,8,10),RED)
    elif key=="midnight_star":
        d.polygon([(8,0),(10,5),(14,2),(11,7),(15,8),(10,10),(12,14),(8,11),
                   (4,14),(5,10),(0,8),(5,6),(2,2),(6,5)],GOLD)
        d.polygon([(8,2),(9,7),(13,8),(9,9),(8,13),(7,9),(3,8),(7,7)],GLOW)
        d.rectangle((7,7,9,9),"#91569d")
        d.point((8,7),ICE)
    elif key=="rimeheart":
        d.polygon([(1,6),(3,3),(6,3),(8,5),(10,3),(12,3),(14,6),(13,9),(8,14),(2,9)],"#54bacc")
        d.polygon([(8,6),(13,6),(12,9),(8,13)],"#534385")
        d.polygon([(3,7),(5,4),(7,6),(6,10)],ICE)
        d.line([(4,6),(5,5)],CREAM)
        d.line([(1,4),(0,1),(2,3)],GOLD)
        d.line([(13,3),(15,1),(14,5)],GOLD)
    elif key=="winter_seal":
        d.polygon([(4,7),(8,8),(11,7),(13,15),(9,12),(8,14),(6,12),(3,15)],RED)
        d.ellipse((2,0,13,11),GOLD)
        d.ellipse((3,1,12,10),RED)
        d.line([(5,4),(7,7),(8,7),(10,4)],GOLD)
        d.rectangle((7,3,8,5),GLOW)
    elif key=="stolen_ribbon":
        d.polygon([(2,15),(4,6),(12,6),(14,15),(10,12),(9,14),(8,8),(6,14),(5,12)],RED)
        for x in (1,9):
            d.rectangle((x,2,x+5,8),BERRY)
            d.rectangle((x+1,4,x+4,7),RED)
            d.line([(x+1,5),(x+4,6)],INK)
        d.rectangle((6,5,9,8),GOLD)
        d.rectangle((7,5,8,6),GLOW)


def icon(key):
    im=Image.new("RGBA",(16,16))
    if key in insignia.BADGES: insignia.draw_badge(ImageDraw.Draw(im),key,insignia.BADGES[key])
    else: symbol(ImageDraw.Draw(im),key)
    out=im.copy()
    for x in range(16):
        for y in range(16):
            if im.getpixel((x,y))[3]:continue
            if any(im.getpixel((u,v))[3] for u,v in ((x-1,y),(x+1,y),(x,y-1),(x,y+1)) if 0<=u<16 and 0<=v<16):
                out.putpixel((x,y),(35,22,41,255))
    return out


def tile(key):
    if key in insignia.MASKS or key in insignia.PAIRS:return insignia.tile(key)
    im=Image.new("RGB",(16,16),INK)
    d=ImageDraw.Draw(im)
    if key in ("wine_ribbon","ash_mint"):
        colors=("#722039",RED,"#c22f4d","#8a1e39",GOLD,"#73243c",RED,"#bd3148") if key=="wine_ribbon" else (
            "#b9a6af",CREAM,"#f7d4c6","#eadad5","#87768b","#d5c3c7",CREAM,"#f9e0cb")
        for y in range(16):
            for x in range(16):d.point((x,y),colors[(x+y)%8])
    elif key in ("black_parcel","plum_parcel"):
        d.rectangle((1,1,14,14),("#43334b" if key=="black_parcel" else "#803b70"))
        d.rectangle((2,2,13,13),outline="#583653")
        ribbon=RED if key=="black_parcel" else BRASS
        edge=BERRY if key=="black_parcel" else GOLD
        d.rectangle((6,0,9,15),ribbon)
        d.rectangle((0,6,15,9),ribbon)
        d.line([(6,0),(6,15)],edge)
        d.line([(0,6),(15,6)],edge)
        d.rectangle((6,6,9,9),GOLD)
        d.rectangle((7,7,8,8),INK)
    elif key in ("ember_glass","ghostlight"):
        warm=key=="ember_glass"
        for x in (2,9):
            for y in (2,9):
                d.rectangle((x,y,x+4,y+4), "#ef6638" if warm else "#566ad2")
                d.rectangle((x+1,y+1,x+3,y+4),GOLD if warm else ICE)
                d.rectangle((x+2,y+2,x+3,y+3),GLOW if warm else "#ecfcff")
        d.rectangle((0,0,15,15),outline="#69464b")
    elif key in ("mourning_planks","black_icing","bellstone"):
        wood=key=="mourning_planks"
        colors=("#693342","#793d49","#532e39") if wood else (("#332135","#422941","#512f49") if key=="black_icing"
            else ("#48435c","#50475f","#41374e"))
        for row in range(4):
            for x in range(16):
                i=(x+row*5)%(16 if wood else 8)
                if i==0:continue
                y=row*4
                d.line([(x,y+1),(x,y+3)],colors[(row+(x+row*5)//(16 if wood else 8))%3])
                d.point((x,y+1),"#835164" if wood else "#574561")
                if wood and i in (2,14):d.point((x,y+2),INK)
        if key=="black_icing":
            for x in range(16):d.line([(x,0),(x,1+[0,0,1,3,2,1,0,0][x%8])],"#bb4169")
    else:
        d.rectangle((0,0,15,15),outline=BRASS if key=="gilt_bellstone" else "#59445d")
        for x in (1,14):
            for y in (1,14):d.point((x,y),GOLD)
        symbol(d,{"gilt_bellstone":"bell","cloven_tiles":"hoof","winter_ledger":"letter"}[key])
    rng=random.Random(key)
    for y in range(16):
        for x in range(16):
            k=rng.choice([-6,-3,0,0,0,3,6])
            im.putpixel((x,y),tuple(max(0,min(255,v+k)) for v in im.getpixel((x,y))))
    return im
