"""Pixel borders for the Field Guide. OpenAI Codex (GPT-6).
Run from any directory. These are drawn at book resolution, without text.
"""
from math import cos, sin, pi
from pathlib import Path
from random import Random
from PIL import Image, ImageDraw

OUT = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/jugcraft/textures/gui/encyclopedia'
W, H = 224, 48
PALETTES = {
    'workshop': '53485d b16960 e7a054 f5c876 ffe5a0 c57951 945458 693c43 392c38 201d2b',
    'magic': '191b41 30305f 64528c c77da1 fde8ac 815597 564879 29315a 172242 10172e',
    'hollow': '13253e 204668 468695 a1cbc1 fdeac3 638798 425373 312f51 221a36 141629',
}


def draw(kind):
    ink = ['#'+c for c in PALETTES[kind].split()]
    rng = Random(78)
    img = Image.new('RGB', (W, H))
    pen = ImageDraw.Draw(img)

    def box(x, y, w, h, c):
        pen.rectangle((x, y, x+w-1, y+h-1), ink[c])

    def poly(points, c):
        pen.polygon(points, fill=ink[c])

    def disk(x, y, r, c):
        pen.ellipse((x-r, y-r, x+r, y+r), fill=ink[c])

    def star(x, y, c):
        box(x-1, y, 3, 1, c)
        box(x, y-2, 1, 5, c)

    def pine(x, y, h, c, snow=False):
        box(x, y-h, 1, h, c)
        for n in range(1, 5):
            base = y-h+n*h//5
            w = max(1, n*h//24)
            poly([(x, base-h//3), (x-w, base), (x, base-1), (x+w, base)], c)
            if snow:
                pen.line((x-w, base, x, base-h//3), ink[3 if n < 3 else 5])

    def house(x, y, w, h, roof, c, snow=False):
        box(x, y, w, h, c)
        poly([(x-2,y),(x+w//2,y-roof),(x+w+1,y)], c)
        if snow:
            pen.line([(x-2,y-1),(x+w//2,y-roof-1),(x+w+1,y-1)], ink[3], 2)
        for a in range(x+2, x+w-2, 4):
            for b in range(y+2, y+h-2, 5):
                if rng.random() < .6:
                    box(a,b,2,3,rng.choice([3,4,5]))

    for y in range(H):
        box(0,y,W,1,min(3,y//10))
        if y % 10 < 3 and 0 < y < 40:
            for _ in range(18):
                box(rng.randrange(W), y, rng.randrange(1,9), 1, y//10-1)
    if kind != 'workshop':
        for _ in range(95):
            box(rng.randrange(W),rng.randrange(30),1,1,rng.choice([4,3,5]))
        for x,y in [(33,10),(133,12),(192,8),(104,19)]:
            star(x,y,4)
    disk(82,19,11,4)
    if kind == 'magic':
        disk(87,15,10,1)
    for level in range(2):
        for x in range(-15,W,11):
            y=rng.randrange(8,24)+level*7+int(7*cos((x-80)/18))
            poly([(x-22,H),(x,y),(x+30,H)],5+level)
            if kind=='hollow':
                poly([(x-6,y+11),(x,y),(x+9,y+10),(x+2,y+6),(x,y+8)],3)
    for x in range(0,W,3):
        pine(x,40,rng.randrange(4,14),7)
    box(0,39,W,9,7)
    for _ in range(74):
        box(rng.randrange(44,151),rng.randrange(39,H),rng.randrange(1,9),1,rng.choice([5,6,8]))
    for _ in range(18):
        box(rng.randrange(69,91),rng.randrange(39,H),rng.randrange(1,8),1,3)
    if kind=='workshop':
        for x,h in [(124,21),(132,30),(173,24),(198,17)]:
            box(x,39-h,5,h,8)
            box(x-1,39-h,7,2,9)
            box(x+1,43-h,1,h-5,6)
            for n in range(8):
                disk(x+2+n*n//4,36-h-n,1+n//3,0)
        for x in [114,130,146,189]:
            house(x,29,16,12,7,9)
        house(155,23,26,20,5,8)
        for x in range(157,179,4):
            box(x,26,3,7,4)
            box(x,29,3,1,7)
        box(0,31,106,3,9)
        for x in range(3,108,16):
            box(x,33,2,12,9)
            pen.line([(x,40),(x+7,33),(x+14,40)],ink[9])
        for x in range(12,57,12):
            box(x,26,10,5,8)
            box(x+2,27,6,1,4)
        box(57,25,14,6,9)
        box(58,21,6,5,9)
        box(60,22,2,2,4)
        box(68,22,2,4,9)
        for x,y in [(17,43),(204,41)]:
            for a in range(12):
                dx,dy=cos(a*pi/6),sin(a*pi/6)
                pen.line((x,y,x+round(dx*14),y+round(dy*14)),ink[9],4)
            disk(x,y,12,9)
            disk(x,y,7,6)
            disk(x,y,4,9)
    elif kind=='magic':
        for x,y,w,height in [(119,29,12,14),(135,19,15,22),(151,26,11,16),(165,33,14,8)]:
            house(x,y,w,height,max(8,36-y),8)
            star(x+w//2, y-max(8,36-y)-1,4)
        disk(142,19,4,9)
        disk(142,19,2,4)
        for x,y in [(16,35),(37,38),(197,33),(213,32)]:
            box(x-2, y-18, 5, 29,9)
            for _ in range(13):
                a=x+rng.randrange(-14,15)
                b=y-rng.randrange(12,31)
                disk(a,b,rng.randrange(4,10),8)
                box(a,b,1,rng.randrange(2,14),8)
                if rng.random()<.5:box(a,b+6,1,2,4)
        for x in [50,59,182,190]:
            poly([(x-4,46),(x,29+x%7),(x+3,46)],5)
            box(x,35+x%7,1,8,3)
    else:
        for x,y,w,h in [(114,29,12,12),(127,22,13,18),(142,18,15,24),(158,27,10,14),(170,30,14,13)]:
            house(x,y,w,h,8 if w<14 else 13,8,True)
            box(x+w//2,y-11 if w<14 else y-17,1,5,8)
        disk(149,21,4,9)
        star(149,21,4)
        for x in [5,18,27,38,55,185,196,211,221]:
            pine(x,49,rng.randrange(18,43),9,True)
        for _ in range(47):
            box(rng.randrange(W),rng.randrange(26,47),1,1,4)
    for x in range(W):
        h=max(0,int(7-7*sin(x*pi/W))+rng.randrange(-2,3))
        if h:box(x,H-h,1,h,9)
    pen.rectangle((0,0,W-1,H-1),outline=ink[9])
    for x in [4,W-5]:
        for y in [4,H-5]:star(x,y,4)
    return img


if __name__=='__main__':
    OUT.mkdir(parents=True,exist_ok=True)
    for kind in PALETTES:
        draw(kind).save(OUT/f'quest_{kind}.png')
