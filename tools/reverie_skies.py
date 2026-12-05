"""Ten original miniature landscapes. Paint the same composition at lantern and theatre scales.
Transparent foreground, moving middle distance and fixed sky are separate scenery flats.
"""
from math import sin, cos, pi
from random import Random
from PIL import Image, ImageDraw

# Zenith, horizon, disk, distant ridge, middle, close, highlight.
SKIES={
    "first_light":"4c4376 f9a477 fff1ae a56686 65456c 322745 ffcc91",
    "open_meadow":"368bd6 b7f3df fff7c8 6da7a0 408567 164645 f7c046",
    "high_dunes":"428da7 ffe0a1 fff0c0 e59550 b25438 602f39 ffbb64",
    "salt_coast":"2958a7 96ede4 fffac7 548da0 267996 152f57 b1f5df",
    "snow_peaks":"5c83bb fde5ca fff9d5 a5bada 647da6 263651 e0faff",
    "amber_evening":"a23463 ff993e ffea85 bc4740 743046 351b40 fca136",
    "star_field":"17163a 7259b4 ffedc0 503c85 29274e 13142b b2acff",
    "polar_veil":"0a1d49 3184a7 c5fff0 396b97 1f365d 101930 66ffc5",
    "rain_garden":"273952 90bdac cfe0bf 567980 285967 102e48 8bf6b9",
    "storm_front":"281832 9b6db9 fff5cd 655485 423055 211d37 e1c3ff",
}


def mix(a,b,f):
    return tuple(round(s+(t-s)*max(0,min(1,f))) for s,t in zip(a,b))


def layers(name,w=160,h=96):
    k=list(SKIES).index(name)
    rng=Random(807+k)
    top,low,sun,far,mid,dark,glint=[tuple(bytes.fromhex(c)) for c in SKIES[name].split()]
    back=Image.new("RGBA",(w,h))
    hill=Image.new("RGBA",(w,h))
    near=Image.new("RGBA",(w,h))
    sky,land,front=map(ImageDraw.Draw,(back,hill,near))
    for y in range(h):
        sky.line((0,y,w,y),mix(top,low,round(18*y/(h*.65))/18))
    if k in (6,7):
        for i in range(w):
            x=rng.randrange(w);y=rng.randrange(max(1,int(h*.56)))
            sky.point((x,y),sun if i%4==0 else glint)
            if i%21==0 and w>40:
                sky.line((x,y-2,x,y+2),glint)
                sky.line((x-1,y,x+1,y),glint)
        if k==7:
            for x in range(w):
                a=x*2*pi/w
                y=int(h*(.27+.09*sin(a*1.5)+.04*sin(3*a)))
                for j in range(max(1,h//4)):
                    sky.point((x,y-j),mix(top,glint,(1-j/(h*.25))*(.73+.19*cos(a*17))))
    sx,sy=int(w*(.33 if k%2 else .62)),int(h*(.45 if k in (0,5) else .29))
    r=max(2,int(h*(.2 if k in (0,5) else .105)))
    if k<8:
        sky.ellipse((sx-r,sy-r,sx+r,sy+r),sun)
        if k==6:sky.ellipse((sx-r+max(1,r//2),sy-r-1,sx+r+1,sy+r-2),mix(top,low,.32))
    if k in (0,1,2,3,4,5,8,9):
        for i in range(17 if k<8 else 58):
            x=rng.randrange(w);y=rng.randrange(max(1,int(h*(.42 if k<8 else .36))))
            a=max(1,rng.randrange(max(2,w//5)));b=max(1,a//5)
            col=mix(low,sun,.21) if k<8 else mix(top,mid,rng.random())
            sky.rectangle((x-a,y,x+a,y+b//2),col)
            sky.rectangle((x-a//2,y-b,x+a//3,y),col)
    if k==9:
        pts=[(int(w*x),int(h*y)) for x,y in ((.61,.14),(.48,.37),(.57,.37),(.42,.65))]
        sky.line(pts,glint,max(1,w//34))
        sky.line(pts,sun,max(1,w//75))
    for layer,d in enumerate((sky,land,front)):
        col=(far,mid,dark)[layer]
        for x in range(w):
            a=x*2*pi/w
            ripple=.08*sin(a*(1.8+layer*.2)+k+layer*3)+.03*cos(a*4.1+layer)
            if k in (4,7) and layer<2:ripple=.16-abs(((a*.51+layer*.5)%1)-.5)*.69
            if k==3 and layer==1:ripple=.005*sin(a*2)
            if k!=2:ripple+=rng.random()*.02
            y=int(h*(.545+.145*layer+ripple))
            if layer==2:y+=int((.5-abs(x/w-.5))*.23*h)
            d.line((x,y,x,h),col)
            if k in (4,7) and layer<2 and y<h*(.52+.14*layer):
                d.line((x,y,x,y+int(h*.05*rng.random())),sun if k==4 else glint)
            if k==2:
                d.line((x,y,x,y+max(1,int(h*.05*(1+sin(a))))),mix(col,glint,.6))
            if k==3 and layer==1:
                for j in range(max(1,h//16)):
                    row=rng.randrange(max(0,y),h)
                    if abs(x-sx)<(row-y)*.8 or rng.random()<.08:d.line((x,row,x+w//45,row),glint)
            if layer==2 and k in (0,1,8) and rng.random()<.6:
                d.line((x,y,x,y-rng.randrange(max(1,h//9))),col)
                if x%3==0:d.rectangle((x,y-2,x+w//80,y),glint if x%2 else sun)
            if k in (0,1,4,5,6,7,8,9) and layer>0 and x%max(2,w//29)==0 and (layer==1 or abs(x-w/2)>w*.26):
                length=rng.randint(max(2,h//15),max(3,h//3))
                d.line((x,y-length,x,y+1),col,max(1,w//100))
                for j in (2,4,6):
                    b=max(1,length*j//20)
                    yy=y-length+length*j//9
                    d.polygon([(x,yy-length//3),(x-b,yy),(x+b,yy)],col)
    if k==3:
        x=w//4;y=int(h*.58);b=max(1,w//38)
        land.rectangle((x-b,y-h//5,x+b,y+h//7),sun)
        land.rectangle((x-b,y-h//8,x+b,y-h//15),"#c85346")
        land.rectangle((x-b-1,y-h//5,x+b+1,y-h//5+1),dark)
        land.rectangle((x,y-h//5+2,x+1,y-h//5+3),glint)
    if k==2:
        for x in [w//6,w//5,4*w//5]:
            y=h*9//10;b=max(1,w//60)
            front.line((x,y,x,y-h//4),dark,2*b)
            front.line([(x,y-h//8),(x+2*b,y-h//8),(x+2*b,y-h//5)],dark,b)
            front.line([(x,y-h//10),(x-3*b,y-h//10),(x-3*b,y-h//6)],dark,b)
    if k in (8,9):
        for i in range(w//2):
            x=rng.randrange(w);y=rng.randrange(h)
            front.line((x,y,x-1,y+h//18),mix(glint,mid,.58))
    return back,hill,near


def miniature(name):
    back,hill,near=layers(name,32,32)
    return Image.alpha_composite(Image.alpha_composite(back,hill),near)
