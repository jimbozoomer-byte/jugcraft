"""Bake the tablet's brass instrument panel at native GUI pixel resolution."""
from math import cos, sin, pi
from pathlib import Path
from random import Random

from PIL import Image, ImageDraw

OUT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/jugcraft/textures/gui/alchemy/tablet.png"
im = Image.new("RGBA", (318, 236))
pen = ImageDraw.Draw(im)
rng = Random(7)


def plate(x, y, w, h, cut, color):
    r, b = x + w - 1, y + h - 1
    pen.polygon([(x+cut,y),(r-cut,y),(r,y+cut),(r,b-cut),(r-cut,b),(x+cut,b),(x,b-cut),(x,y+cut)],fill=color)


def gem(x, y, r, rim, face):
    pen.polygon([(x,y-r),(x+r,y),(x,y+r),(x-r,y)],fill=face,outline=rim)
    if r >= 4:
        pen.polygon([(x,y-r+1),(x,y),(x-r+1,y)],fill="#fff1bc")
        pen.polygon([(x+1,y+1),(x+r-1,y),(x,y+r-1)],fill="#36283c")
        pen.point((x,y),"white")


def dial(x, y, radius, ink, light):
    def at(i, r):
        t = i * pi / 36
        return x + round(cos(t)*r), y + round(sin(t)*r)
    for r, color in [(radius,ink),(radius-3,light),(radius-7,ink)]:
        pen.ellipse((x-r,y-r,x+r,y+r),outline=color)
    for i in range(0,72,1 if radius > 30 else 3):
        pen.line([at(i,radius-1),at(i,radius-(5 if i%3==0 else 2))],fill=light)
    for i in range(0,72,12):
        pen.line([at(i,radius-6),at(i+24,radius-6)],fill=ink)
        gem(*at(i+6,radius//2),2,light,ink)


def socket(x,y,rim):
    pen.rectangle((x-1,y-1,x+16,y+16),fill="#0e1422",outline=rim)
    pen.line((x,y,x+15,y),fill="#080b14")
    pen.line((x,y+15,x+15,y+15),fill="#263043")


for pad,color in enumerate(["#080a14","#c99d58","#63462d","#1a1a2c","#272a41"]):
    plate(pad,pad,318-2*pad,236-2*pad,max(1,7-pad),color)
plate(5,5,308,19,3,"#161829")
for x in (6,311):
    for y in (6,229):
        gem(x,y,3,"#825936","#f5ce7b")
gem(17,14,7,"#dcaf65","#a77ae5")
gem(17,14,3,"#704798","#ede1ff")
for x,y,w,h,accent,bg in [(6,26,172,86,"#64547c","#211c34"),(6,114,172,116,"#4d5061","#191c2c"),
                           (181,26,131,204,"#366262","#12252e")]:
    plate(x,y,w,h,4,accent)
    plate(x+1,y+1,w-2,h-2,3,bg)
    pen.line((x+6,y,x+19,y),fill="#dab573")
    pen.line((x+w-20,y,x+w-7,y),fill="#dab573")
for x,y,w,h,color in [(9,40,55,38,"#49405b"),(186,48,122,104,"#335160")]:
    for _ in range(95):
        pen.point((rng.randrange(x,x+w),rng.randrange(y,y+h)),color)
dial(37,59,19,"#604b7d","#af8cce")
dial(247,100,49,"#446266","#ac9461")
dial(247,100,27,"#366462","#97bda5")
for x,y,rim,face in [(37,59,"#c29cee","#854fc9"),(247,100,"#e5c37a","#2ab7ab")]:
    plate(x-12,y-12,25,25,4,rim)
    plate(x-11,y-11,23,23,3,"#191729")
    socket(x-8,y-8,rim)
    for dx in (-11,11):
        gem(x+dx,y,2,rim,face)
for i in range(12):
    x=239+round(42*cos(i*pi/6))
    y=92+round(42*sin(i*pi/6))
    plate(x-2,y-2,20,20,3,"#0c1822")
    socket(x,y,"#60938c")
    pen.rectangle((x+7,y+7,x+8,y+8),fill="#354951")
for row,y in enumerate((132,150,168,190)):
    for x in range(12,158,18):
        socket(x,y,"#806f54" if row==3 else "#454857")
pen.line((188,164,304,164),fill="#385459")
pen.line((65,58,169,58),fill="#493d61")
im.save(OUT)
