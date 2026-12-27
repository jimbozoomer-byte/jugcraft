"""Hand-painted glasshouse hares and their woven goods. OpenAI Codex (GPT-6)."""
import json
from pathlib import Path

from PIL import Image
from canal_art import icon
from lunar_residents import Atlas, P, bitmap
from martian_art import colors, store
from wayfarer import A, J, M, discovery, read, recipe, save


# Warm roan guard hair, a cold mask, light mineral flecks and apricot inner ears.
PAL = {
    "hare": "27202e 4a3040 714043 984d3a c77448 e9a860 f7d392",
    "bib": "42303f 664653 9c7170 c5967e e7b389 f6d6a0 fff2ce",
    "rock": "181a2b 292638 413949 5a5060 766a74 9d9497 c4c3bb",
    "blush": "461f34 723442 ae4953 d77063 f38a72 ffb38c ffd6a2",
    "rim": "193343 225464 267984 3ca29d 70c9ba b2dfc9 e5f3cf",
}
P.update({"belt_" + name: ["#" + s for s in v.split()] for name, v in PAL.items()})
INK = dict(zip("0123456abcdefgABCDEFGmnopqrsuvwxyzZ",
               sum((P["belt_" + key] for key in PAL), [])))
INK.update({"!": "#090e1b", "*": "#fffdea", "+": "#fac570"})


def coat():
    rig = Atlas(128)

    def face(d, side, w, h):
        if side == "front":
            bitmap(d, ["23455432",
                       "12366321",
                       "A!2442!A",
                       "*!C55C!*",
                       "1AfeefA1",
                       "4efggfe4"], INK)
        elif side in ("left", "right"):
            img = ["234433", "123432", "A!1443", "!A2445", "3e5543", "ffe433"]
            bitmap(d, [s[::-1] for s in img] if side == "right" else img, INK)
        elif side == "top":
            bitmap(d, ["44455444", "34466443", "23355332", "23344332", "12344321", "12333321"], INK)

    def muzzle(d, side, w, h):
        if side == "front":
            bitmap(d, ["gqqg", "fbbf"], INK)
        elif side in ("right", "left"):
            bitmap(d, ["fe", "ef"], INK)

    def ear(d, side, w, h):
        if side == "front":
            bitmap(d, ["BBB", "CEC", "2o3", "2p4", "3q4", "4r5", "5o5", "443"], INK)
        elif side == "back":
            bitmap(d, ["BBB", "CCC", "132", "243", "345", "355", "465", "454"], INK)
        elif side == "top":
            bitmap(d, ["CED"], INK)
        else:
            d.line((0, 0, 0, min(1, h-1)), fill=INK["C"])

    def body(d, side, w, h):
        if side in ("left", "right"):
            # A pair of crescent marks sits behind the shoulder. The white
            # belly tapers away at the outside of the haunch.
            rows = ["323333221", "434663323", "e44544354", "fe4e54454", "gffede455", "egggfffed"]
            bitmap(d, rows if side == "left" else [s[::-1] for s in rows], INK)
        elif side == "top":
            bitmap(d, ["3432343", "3421234", "4321234", "4422244", "3332333",
                       "3543453", "3443443", "4343434", "3223223"], INK)
        elif side == "front":
            bitmap(d, ["4344434", "45eee54", "4efgfe4", "5egfgd5", "3efffe3", "3ddedd3"], INK)
        elif side == "bottom":
            d.rectangle((0, 0, w-1, h-1), fill=INK["e"])

    def pads(d, side, w, h):
        if side == "front":
            bitmap(d, ["EEF", "ABA"], INK)
        elif side == "bottom":
            bitmap(d, ["BEB", "CAC", "ABA", "DED", "BAB"], INK)
        elif side in ("right", "left"):
            bitmap(d, ["DDCCD", "ABBBA"], INK)

    def hip(d, side, w, h):
        if side in ("right", "left"):
            rows = ["23432", "34554", "43544", "4e543", "ed432"]
            bitmap(d, rows if side == "left" else [s[::-1] for s in rows], INK)

    def fluff(d, side, w, h):
        if side in ("left", "right"):
            bitmap(d, ["gfefgf", "efgfed", "cefeec"], INK)
        elif side == "back":
            bitmap(d, ["efgfgfe", "gfefefg", "dfegefd"], INK)

    # Body pivot behind the shoulders lets it stand up at a climbing face.
    rig.bone("rump", pos=(0,19,1)).part((-3.5,-4,-5),(7,6,9),"belt_hare",body)
    rig.bone("loose","rump",(0,-3,1)).part((-3.5,-2,-3),(7,3,6),"belt_bib",fluff,level=5)
    rig.bone("tail","rump",(0,-1,4),(-18,0,0)).part((-1.5,-1.5,-.5),(3,3,3),"belt_bib",level=5)
    rig.bone("head","rump",(0,-2,-4)).part((-4,-3,-4),(8,6,6),"belt_hare",face)
    rig.part((-2,1,-5.3),(4,2,2),"belt_bib",muzzle,level=5)
    for i, sign in enumerate((-1,1)):
        rig.bone("ear"+str(i),"head",(sign*2,-2,-1),(-23-i*9,sign*12,sign*12))
        rig.part((-1.5,-8,-.5),(3,8,1),"belt_hare",ear,level=4)
        rig.bone("front"+str(i),"rump",(sign*2,-.5,-3),(-6,0,0))
        rig.part((-1,0,-1),(2,4,2),"belt_bib",level=4)
        rig.part((-1.5,3.5,-2.5),(3,2,3),"belt_rock",pads)
        rig.bone("thigh"+str(i),"rump",(sign*3,-1,2),(-7,0,0))
        rig.part((-1.5,-1.5,-2.5),(3,5,5),"belt_hare",hip)
        rig.bone("heel"+str(i),"thigh"+str(i),(0,4,.5),(7,0,0))
        rig.part((-1.5,0,-4),(3,2,5),"belt_rock",pads)
    rig.finish("grip_hare")

def goods():
    inks = {c:tuple(bytes.fromhex(rgb[1:])) for c, rgb in INK.items()}
    def item(key, pixels):
        assert len(pixels)==16 and all(len(row)==16 for row in pixels), key
        icon(key,pixels,inks)
        save(A/f"models/item/{key}.json",dict(parent=M+"item/generated",textures=dict(layer0=J+"item/"+key)))
        save(A/f"items/{key}.json",dict(model=dict(type=M+"model",model=J+"item/"+key)))

    item("grip_down",[
        "................",
        "...........a....",
        ".......a..aga...",
        "......aga.afga..",
        ".....agfgaeffa..",
        "...aaeffffegea..",
        "..agfggeffedda..",
        ".agffegeeeeddba.",
        ".aeffeeeddcdbba.",
        "..aeeedccdbbaa..",
        "..abddccbcba....",
        "...abcbbbaa.....",
        "...aabaa........",
        "..aa............",
        "................",
        "................"])
    item("grip_hare_spawn_egg",[
        "................",
        "......1111......",
        ".....166541.....",
        "....15gf4331....",
        "...146fe43221...",
        "...156654B321...",
        "..146544BBA221..",
        "..155345432221..",
        "..14B244343211..",
        "..1BBA33433211..",
        "..12f43232d211..",
        "...1gfdfedcb1...",
        "...1feeedbba1...",
        "....11ccbb11....",
        "......1111......",
        "................"])
    item("grip_nest",[
        "................",
        "......1111......",
        ".....16fe31.....",
        "....16511431....",
        "....131..121....",
        "...1aa1111aa1...",
        "..1fgga22agfe1..",
        ".16efgfeefged31.",
        ".164eegffeed541.",
        ".15544eddd54321.",
        "..146534554321..",
        "..125543344321..",
        "..1wxwyZZyxvu1..",
        "...1wuwwuvuu1...",
        "....11111111....",
        "................"])


def straps():
    from bellwater_art import model, part
    # Two runs of a double braid, alternating heel pads and overlap stitches.
    name = "gripfelt_ladder"
    tex = Image.new("RGB",(16,16), INK["2"])
    braid = ["ed","gf","ef","cd","b5","54","45","ed"]
    for y in range(16):
        for x in range(16):
            col = braid[(y+4*(x//2)) % 8][x%2]
            if x < 4 and y%4==0: col="24"[x%2]
            if x >= 4:
                if y%4 == 0: col="67656554"[x%8].replace("7","f")
                if y%4 == 1: col="35444343"[x%8]
                if y%4 == 2: col="22122322"[x%8]
                if y%4 == 3: col="11111112"[x%8]
            if x in (12,13,14,15): col=("vvuw","yxzy","wvxw","uuuv")[y%4][x-12]
            tex.putpixel((x,y), tuple(bytes.fromhex(INK[col][1:])))
    store(name,tex)
    parts=[]
    for i,x in enumerate((2,12)):
        parts.append(part((x,0,14),(x+2,16,16),name,2*i,0))
    for i,y in enumerate((1,5,9,13)):
        parts.append(part((4,y,14),(12,y+2,16),name,4,i*4,(name,4,i*4+1)))
        for x in (2,12):
            parts.append(part((x,y,13.4),(x+2,y+2,14),name,12+2*(i%2),i*4+1))
    model(name,parts,name)
    save(A/f"blockstates/{name}.json",dict(variants={"facing="+f:dict(model=J+"block/"+name,y=i*90)
                                                   for i,f in enumerate(("north","east","south","west"))}))
    save(A/f"items/{name}.json",dict(model=dict(type=M+"model",model=J+"block/"+name)))
    from lunaryan import loot
    loot(name)
    recipe(name,["D D","TTT","D D"],dict(D="grip_down",T="tether_root"),8)
    recipe("grip_nest",[" T ","TDT","TTT"],dict(T="tether_root",D="grip_down"))
    discovery("grip_down",name,"grip_nest")


if __name__=="__main__":
    coat()
    goods()
    straps()
