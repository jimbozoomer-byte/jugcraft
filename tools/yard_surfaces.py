"""Cut stone, shingles and structural finishes. Tile courses wrap across all four edges."""
from PIL import Image, ImageDraw, ImageColor
from random import Random

def rgb(s):
    return ImageColor.getrgb("#"+s)

def tint(c,v):
    return tuple(max(0,min(255,t+v)) for t in c)

def masonry(key,base,style):
    # A periodic 32px field keeps the mortar continuous around stairs and wall arms.
    rng=Random(key)
    c=rgb(base)
    mortar=tint(c,-46)
    if style in ("brick","flint"):
        mortar=tint(c,25) if style=="brick" else (131,122,111)
    img=Image.new("RGB",(32,32),mortar)
    def at(x,y,col):
        img.putpixel((x%32,y%32),col)
    if style in ("slate","tile"):
        for j in range(4):
            for i in range(4):
                left=i*8+4*(j%2)
                t=tint(c,rng.choice([-12,0,0,6,12]))
                for v in range(8):
                    for u in range(8):
                        dy=(1 if u in (1,6) else 2 if u in (0,7) else 0) if style=="slate" else 0
                        shade=(-47 if v==7 or u==7 else 22 if v==6 else -25 if v<2
                               else 12 if u==0 else -9 if u in (4,5) and v<5 else 0)
                        at(left+u,j*8+v-dy,tint(t,shade))
        return img
    rows={"ashlar":[[18,14],[12,20],[16,16],[21,11]],"brick":[[11,11,10],[10,11,11]]*4,
          "flint":[[7,10,8,7],[12,7,13],[9,14,9],[8,9,8,7],[12,10,10],[8,14,10]],
          "block":[[16,16]]*2,"stone":[[21,11],[14,18],[11,13,8],[18,14]],
          "paver":[[16,16],[16,16]]}[style]
    y=0
    for j,row in enumerate(rows):
        x=(0 if style=="paver" else (0,6,2,9)[j%4])
        h=(32*(j+1))//len(rows)-y
        for w in row:
            t=tint(c,rng.choice([-12,-5,0,0,5,11]))
            chip=rng.randrange(w-2)
            for v in range(h-1):
                for u in range(w-1):
                    corner=min(u,w-2-u)+min(v,h-2-v)
                    if corner<(1 if style=="flint" else 0):continue
                    a=(19 if v==0 or u==0 else -19 if v==h-2 or u==w-2 else 0)
                    if style=="flint" and corner==1:a=24 if v<2 else -23
                    if u in (chip,chip+1) and v==h-2:a=-32
                    if v==1 and u in range(2,w//2):a+=7
                    if v==h-3 and u in range(chip,min(chip+4,w-2)):a-=10
                    at(x+u,y+v,tint(t,a))
            x+=w
        y+=h
    return img

def flat(hexcode,cloth=False):
    c=rgb(hexcode)
    im=Image.new("RGB",(16,16),c)
    d=ImageDraw.Draw(im)
    for x,y,w in [(0,3,4),(7,1,2),(10,9,5),(5,12,3),(0,15,1),(9,5,1)]:
        d.line((x,y,x+w,y),fill=tint(c,8 if y%2 else -10))
    if cloth:
        for x in (2,7,12):
            d.line((x,0,x,15),fill=tint(c,-12))
            d.line((x+1,0,x+1,15),fill=tint(c,6))
    return im
