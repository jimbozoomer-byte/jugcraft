"""Hand-painted wicker, orchid sprays, honeyglass, nectar bells and a directional cloud sea. OpenAI Codex (GPT-6)."""
from PIL import Image, ImageDraw
from bellwater_art import part, model
from canal_art import icon
from martian_art import colors, store
from wayfarer import A
import math

BARK=colors("302833 493542 65474b 805951 a2705c bb896d d8a781 eec49c")
REED=colors("3a2e38 57404a 785452 996c58 b88768 d4a77d e9c993 f7dfa9")
LEAF=colors("1e303b 29434c 365e62 487c74 659680 8fb191 bbd4a3 dcedb6")
GOLD=colors("5c334c 824052 a4524d cc6c3f e88b43 f7af53 ffce73 ffe7a1")
ROSE=colors("38283f 553448 734258 99516a bc6681 d78291 eda3a7 f8c7ba")
GLASS=colors("25323a 374a53 4a6269 668582 84a8a1 a8c8b9 c5dfc9 e6f0d7")
STONE=colors("29232d 38303c 48414d 5b5260 70636b 8b757c a18b8c b7a2a2")
LIGHT=colors("472d44 703c4b 985251 bf714d df9358 f1bb73 ffdea1 fff5cd")


def tile(name,mapper):
    im=Image.new("RGB",(16,16))
    for y in range(16):
        for x in range(16):
            im.putpixel((x,y),mapper(x,y))
    store(name,im)
    return im


def surfaces():
    def grain(x,y):
        row=y//5
        line=(x//(3 if row==1 else 5)+row)%3
        if y in (0,5,10) or (x+7*row)%16==0:return BARK[1]
        return BARK[3+(y%5==1)+(line==1 and y%5 in (1,2))-(line==0 and y%5==4)]
    tile("cloudwillow_deck",grain)

    def braid(x,y):
        vertical=((x//4+y//4)%2==0)
        u,v=(x%4,y%4) if vertical else (y%4,x%4)
        return REED[([2,5,4,2] if vertical else [1,4,3,2])[u]+int(v in (1,2))-(v==3)]
    tile("cloudwillow_wicker",braid)
    for name,pal in (("marigold_lift_silk",GOLD),("plum_lift_silk",ROSE)):
        def silk(x,y):
            fold=(x+(y//5))%16
            value=2 if fold in (1,2) else 4 if fold in (4,5,6) else 3
            if y==15:value=2+(x%4==0)
            if (x+y*3)%13==0:value+=1
            return pal[value]
        tile(name,silk)

    def rock(x,y):
        ledge=(y+(x//4)%3+((x+2)//7))%8
        return STONE[(1,2,3,3,3,4,3,2)[ledge]+int((x//3+y//3)%9==2)]
    im=tile("venus_scoria",rock)
    pen=ImageDraw.Draw(im)
    for x,y in [(2,6),(11,2),(7,12),(14,10)]:
        pen.rectangle((x,y,x+1,y+1),fill=STONE[1]);pen.point((x+1,y+2),fill=STONE[4])
    store("venus_scoria",im)

    glass=Image.new("RGBA",(16,16),(140,192,173,28));pen=ImageDraw.Draw(glass)
    pen.rectangle((0,0,15,15),outline=GLASS[2]+(250,));pen.rectangle((1,1,14,14),outline=GLASS[4]+(165,))
    for x,y in [(2,2),(13,2),(2,13),(13,13)]:
        pen.point((x,y),fill=GOLD[5]+(255,))
    for x,y in [(4,8),(5,7),(6,6),(8,5),(9,4),(10,11),(11,10)]:
        pen.point((x,y),fill=GLASS[7]+(90,))
    store("orchid_greenhouse_glass",glass)
    tile("orchid_pane_edge",lambda x,y:GLASS[1+(x%4==1)*2+((y//3+x)%5==0)])
    lamp=Image.new("RGB",(16,16),REED[1]);pen=ImageDraw.Draw(lamp)
    pen.rounded_rectangle((1,1,14,14),radius=4,fill=LIGHT[4],outline=REED[5])
    for off in (0,4,8):
        pen.polygon([(3+off,4),(5+off,3),(4+off,10),(2+off,12)],fill=LIGHT[5])
    pen.polygon([(4,8),(7,3),(11,8),(8,13)],fill=LIGHT[6])
    pen.line([(6,9),(8,6),(9,7)],fill=LIGHT[7])
    for x in (3,12):pen.line((x,0,x,15),fill=REED[2])
    store("nectar_harbor_light",lamp)
    tile("orchid_potting_fiber",lambda x,y:BARK[1+((x//2*3+y//2*5)%7==0)+(x+3*y)%11//10])


def spray(name,palette,stage):
    im=Image.new("RGBA",(16,16));p=ImageDraw.Draw(im)
    leaves=[[(7,15),(4,13),(1,7),(5,9),(7,12)],[(8,15),(9,10),(14,7),(12,12)],
            [(6,15),(2,14),(0,11),(4,12)],[(9,15),(12,13),(15,12),(14,15)]]
    for j,leaf in enumerate(leaves):
        p.polygon(leaf,fill=LEAF[2+j%2]);p.line([leaf[0],leaf[2]],fill=LEAF[4+j%2])
    if stage:
        p.line([(6,15),(6,9),(3,6),(2,4)],fill=LEAF[3])
        p.line([(8,15),(9,8),(11,5),(13,3)],fill=LEAF[4])
        p.line([(8,12),(8,7),(7,4)],fill=LEAF[3])
        for x,y in [(3,5),(7,4),(12,3),(10,8)]:
            if stage==3:
                p.polygon([(x-2,y),(x+1,y-1),(x+2,y+1),(x+1,y+4),(x,y+5),(x-2,y+2)],fill=palette[3])
                p.line([(x-1,y+1),(x,y+3)],fill=palette[6]);p.point((x,y+4),fill=LIGHT[7])
                p.line([(x-1,y),(x+1,y-1)],fill=LEAF[4])
            else:
                p.polygon([(x-2,y-2),(x,y-1),(x+2,y-2),(x+3,y),(x+1,y+1),(x,y+3),(x-2,y+1)],fill=palette[3])
                p.line([(x-2,y-2),(x-1,y)],fill=palette[6]);p.point((x+1,y-1),fill=palette[5])
                p.point((x,y+1),fill=LIGHT[7] if stage==2 else palette[1])
    store(name,im)


def baskets():
    for shade,palette in (("gold",GOLD),("rose",ROSE)):
        for stage in range(4):
            name=f"orchid_spray_{shade}_{stage}"
            spray(name,palette,stage)
            parts=[part([3,0,3],[13,4,13],"cloudwillow_wicker"),
                   part([2,3,2],[14,5,14],"cloudwillow_wicker",1,3),
                   part([3,5,3],[13,5.5,13],"orchid_potting_fiber")]
            for lo,hi in [([2,5,2],[14,6,3]),([2,5,13],[14,6,14]),([2,5,3],[3,6,13]),([13,5,3],[14,6,13])]:
                parts.append(part(lo,hi,"cloudwillow_deck"))
            h=10 if stage==0 else 16
            for direction in (45,-45):
                face={"texture":"#"+name,"uv":[0,0,16,16]}
                parts.append({"from":[1,5.5,8],"to":[15,h,8],"rotation":{"origin":[8,6,8],"axis":"y","angle":direction},
                              "faces":{"north":dict(face),"south":dict(face)}})
            model(f"perfume_orchid_basket_{shade}_{stage}",parts,"cloudwillow_wicker")


def icons():
    pal=dict(zip("01234567",GOLD))|dict(zip("abcdefgh",LEAF))|dict(zip("ijklmnoq",ROSE))
    icon("orchid_nectar",[
        ".........ce.....","........cef.....",".....bcdf.......","...bdeegedb.....","..cfggfegefd....",
        "...bcedddc......","....1234551.....","...134655551....","...246765541....","...245665431....",
        "....34455431....","....2344431.....",".....23441......","......232.......",".......1........","................"],pal)
    icon("lantern_pollen",[
        "................","..........6.....",".......7.....5..",".....5.....6....","........6.......",
        "......3444......",".....465533.....","....14576751....","...1346555421...","..124454343321..",
        "..123343234421..","...jjkkmmljj....","....iknnmkj.....",".....ijjji......","................","................"],pal)
    for name,palette in (("balloon_sheep_spawn_egg",GLASS),("lantern_moth_spawn_egg",GOLD),("orchid_apothecary_spawn_egg",ROSE)):
        p=dict(zip("01234567",palette))|dict(zip("abcdefgh",LEAF))
        icon(name,["................",".......23.......",".....244532.....","....34566532....","....45cde543....",
                   "...245dbd6542...","...345cde5543...","..234555465432..","..34455443c542..","..2345544bdc42..",
                   "..2344433cdc32..","...1234433331...","....12233221....",".....011110.....","................","................"],p)


def sky():
    import numpy as np
    from wayfarer_sky import noise,terrain,layer,clip,unit
    n=384
    u,v=np.meshgrid((np.arange(n)+.5)*2/n-1,(np.arange(n)+.5)*2/n-1)
    one=np.ones_like(u)
    atlas=Image.new("RGB",(n*3,n*2))
    for i,axes in enumerate([(u,-one,v),(u,-v,-one),(u,v,one),(u,one,-v),(one,u,v),(-one,-u,v)]):
        ray=np.stack(axes,axis=-1);ray/=np.linalg.norm(ray,axis=2)[...,None]
        x,y,z=np.moveaxis(ray,-1,0)
        glow=clip(.5+.5*(ray@unit([.26,.18,-.94])))
        base=layer(np.zeros_like(ray)+[248,191,127],[86,95,132],clip(y)**.63)
        base=layer(base,[255,221,152],glow**9*.62)
        # A distant upper layer and a lower broken sea. Sample directions continuously across all six faces.
        for scale,alt,opacity in [(1.9,.35,.60),(3.4,.15,.92)]:
            t=1/np.maximum(.055,alt-y)
            px=x*t*scale;py=z*t*scale
            field=terrain(px+21,py-17)+.28*noise(px*.6,py*.6)
            bank=clip((field+.38)*1.2)*clip((alt-y)*12)
            band=np.floor(clip((field+.6)/1.65)*6)/6
            billow=layer(np.zeros_like(ray)+[135,100,118],[255,216,153],band)
            base=layer(base,billow,bank*opacity)
        radius=ray@unit([.26,.18,-.94])
        base=layer(base,[255,239,182],clip((radius-.9980)*10000)*.96)
        atlas.paste(Image.fromarray(np.uint8(np.clip(base,0,255))),(i%3*n,i//3*n))
    atlas.save(A/"textures/environment/wayfarer_venus.png")
    card=Image.new("RGB",(108,33),(47,37,52));p=ImageDraw.Draw(card)
    for y in range(33):
        color=tuple(round(v*(1-y/40)+w*y/40) for v,w in zip((87,77,106),(195,129,94)))
        p.line((0,y,38,y),fill=color)
    p.ellipse((6,2,29,26),fill=GOLD[4])
    p.polygon([(6,15),(12,10),(18,12),(23,8),(29,9),(21,16),(14,14),(7,19)],fill=LIGHT[6])
    p.polygon([(0,24),(7,21),(13,23),(20,20),(28,23),(33,20),(37,23),(37,32),(0,32)],fill=STONE[3])
    p.line([(39,0),(39,32)],fill=ROSE[2]);card.save(A/"textures/gui/wayfarer_venus.png")
