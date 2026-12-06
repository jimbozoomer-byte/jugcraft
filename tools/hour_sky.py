"""Paint the inverted city on a seamless band. Three different astrolabes hang in front of it.

All inputs are integers or deterministic math. The distant roofline repeats once per side,
with matching colours at the zenith and nadir. No animated texture uploads are needed.
"""
from math import atan2, cos, exp, hypot, pi, sin
from random import Random
from PIL import Image, ImageDraw
from asset_png import save_rgba
from hour_glass import PALETTES


def rgb(s):
    return tuple(bytes.fromhex(s))


def mix(a,b,t):
    t=min(1,max(0,t))
    return tuple(round(x+(y-x)*t) for x,y in zip(a,b))


def star(d,x,y,c,size=2):
    d.line((x-size,y,x+size,y),fill=c)
    d.line((x,y-size-1,x,y+size+1),fill=c)
    d.point((x,y),fill="#fff6cf")


def horizon():
    rng=Random(1307)
    im=Image.new("RGBA",(512,512))
    dark=rgb("09071d")
    for y in range(512):
        t=abs(y-254)/255
        for x in range(512):
            a=x*pi/256
            wave=sin(4*a+y*.041+1.5*sin(a*3-y*.018))
            fold=sin(y*.12+wave*3+sin(a*9))
            haze=exp(-((t-.17-.06*wave)*6)**2)
            dusk=exp(-((t-.02)*12)**2)
            c=mix(dark,rgb("5b2884"),haze*(.68+fold*.13))
            c=mix(c,rgb("e75888"),dusk*.72)
            c=mix(c,rgb("246ab3"),max(0,sin(a*2+wave+y*.03))*.48*haze)
            im.putpixel((x,y),mix(c,dark,max(0,(t-.75)*5)))
    d=ImageDraw.Draw(im)
    for i in range(830):
        x,y=rng.randrange(512),rng.randrange(12,500)
        color=rng.choice(["#947cbd","#dcb387","#7675bc","#fffddd"])
        if i%32==0:star(d,x,y,color,1)
        else:d.point((x,y),color)
    # Distant towers rise towards their own reflections. Thin gold slits imply hundreds of rooms.
    for layer,col in enumerate(["#692e67","#321b54","#160f34","#09071d"]):
        for i in range(44):
            x=rng.randrange(512)
            w=rng.randint(2,5+layer)
            roof=275+layer*39-rng.randrange(0,32+20*layer)
            for flip in (False,True):
                def rect(l,t,r,b,fill):
                    if flip:t,b=511-b,511-t
                    for k in (-512,0,512):d.rectangle((x+l+k,t,x+r+k,b),fill)
                top=roof+int(flip)*rng.randint(12,55)
                bottom=min(511,top+75)
                rect(-w,top,w,bottom,col)
                rect(-w-1,top+3,w+1,top+4,col)
                for j in range(w):rect(-j,top-2*(w-j),j,top,col)
                rect(0,top-2*w-6,0,top-2*w,col)
                if i%3==0:rect(0,top-2*w-7,0,top-2*w-7,"#ffbd78")
                for u in range(6,50,5):
                    for v in range(-w+1,w,3):
                        if rng.randrange(5)==0:rect(v,top+u,v,top+u+1,rng.choice(["#ffbc79","#a15981","#714489"]))
    # Fade the near towers back into the two dark poles.
    for y in [*range(105),*range(407,512)]:
        for x in range(512):im.putpixel((x,y),mix(im.getpixel((x,y))[:3],dark,1-min(y,511-y)/104))
    return im


def vault():
    im=Image.new("RGBA",(512,512),"#09071d")
    d=ImageDraw.Draw(im)
    rng=Random(13)
    for i in range(450):
        x,y=rng.randint(5,506),rng.randint(5,506)
        if i%25==0:star(d,x,y,"#9771ca")
        else:d.point((x,y),"#9075b5")
    for radius in (32,37,50,72,115,116,190,220):
        d.ellipse((256-radius,256-radius,256+radius,256+radius),outline="#392464")
    for i in range(13):
        a=i*2*pi/13
        for r in (65,112,215):
            x,y=256+int(cos(a)*r),256+int(sin(a)*r)
            star(d,x,y,"#e68d82",3)
            d.ellipse((x-7,y-7,x+7,y+7),outline="#673879")
    return im


def dial(index):
    colors=list(map(rgb,PALETTES[index]))
    im=Image.new("RGBA",(256,256))
    for y in range(256):
        for x in range(256):
            u,v=x-127.5,y-127.5
            r=hypot(u,v)
            if r>126:continue
            a=atan2(u,-v)
            k=(7,8,13)[index]
            lobe=abs(cos(a*k*.5))
            ray=sin(a*36+sin(r*.045)*2)
            f=r-64-18*lobe
            t=.28*exp(-(f/12)**2)+.36*exp(-((r-50)/14)**2)+.06*ray
            c=mix(rgb("0b0822"),colors[2],t)
            if abs(f)<.7 or abs(f-6)<.5:c=mix(c,colors[2],.75)
            if 29<r<60 and abs(sin(a*k*2))<.06:c=colors[1]
            if int(r) in (89,94,112,120):c=colors[2 if r<100 else 1]
            if 114<=r<=118 and abs(sin(a*60))<.26:c=colors[3]
            if r<38:c=rgb("0b0920")
            if 37<r<39:c=colors[4]
            if 40<r<43:c=colors[2]
            if r>121 and abs(sin(a*12))<.13:c=colors[4]
            im.putpixel((x,y),c)
    d=ImageDraw.Draw(im)
    for i in range(12):
        a=i*pi/6
        x,y=round(127.5+103*sin(a)),round(127.5-103*cos(a))
        # Twelve small tally cartouches. The thirteenth mark sits in the chest of the observer.
        d.polygon([(x,y-8),(x+8,y),(x,y+8),(x-8,y)],"#130c22",outline=colors[3])
        n=i%3+1
        for j in range(n):
            u=x+2*j-n+1
            d.line((u,y-2,u,y+2),"#ffd98d")
    return im


def filigree():
    im=Image.new("RGBA",(256,256))
    d=ImageDraw.Draw(im)
    for j in range(12):
        for r in (76,83):
            d.arc((128-r,128-r,128+r,128+r),j*30+3,j*30+26,"#c58358")
        for r in (75,85,123):
            a=j*pi/6
            star(d,128+round(r*cos(a)),128+round(r*sin(a)),"#ffd694",2 if r<100 else 3)
    return im


def witness(mask):
    """The dial over the return arch opens separately for each visitor."""
    im=Image.new("RGBA",(256,256))
    d=ImageDraw.Draw(im)
    gold="#db9148"
    for i in range(256):
        for j in range(256):
            x,y=i-128,j-128
            a=atan2(y,x)
            r=hypot(x,y)
            if r>124:continue
            c="#100d26"
            if 94<r<123 and abs(cos(13*a))>.94:c="#8b5339"
            if int(r) in (122,119,103,98,83,77):c=gold
            if int(r) in (78,120):c="#ffedaf"
            if 33<r<74 and abs(cos(19*a))>.97:c="#573052"
            arc=34*(1-(x/71)**2)
            if abs(x)<73 and abs(y-arc*.72)<2:c="#fff4c8"
            if mask==7 and abs(y)<arc*.72:
                c="#fff0b4"
                if r<23:c="#170d2d"
                if r<21:c="#55f5ea" if cos(a*19)>.1 else "#1eacb2"
                if r<13:c=gold
                if abs(x)+abs(y)*.34<8:c="#0a0820"
                if hypot(x+8,y+6)<3:c="#ffffff"
            if mask==7 and abs(x)<71 and abs(y+arc*.72)<2:c=gold
            im.putpixel((i,j),rgb(c[1:])+(255,))
    for i,a in enumerate((0,pi,-pi/2)):
        x=128+round(cos(a)*99)
        y=128+round(sin(a)*99)
        lit=mask & (1<<i)
        color="#"+PALETTES[i][3]
        d.ellipse((x-16,y-16,x+16,y+16),"#110d2a",outline=gold,width=2)
        d.polygon([(x,y-12),(x+10,y),(x,y+12),(x-10,y)],color if lit else "#28183b",outline=color)
        if lit:star(d,x,y,"#fffdd7",4)
    return im


def generate(root):
    for mask in range(8):save_rgba(witness(mask),root/f"witness_{mask}.png")
    for name,im in [("horizon",horizon()),("vault",vault()),("hands",filigree())]:
        save_rgba(im,root/(name+".png"))
    for i in range(3):save_rgba(dial(i),root/f"dial_{i}.png")
