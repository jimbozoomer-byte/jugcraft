"""The Bluebell winter ballet. North-facing models in sixteenths of a block."""
from math import cos, sin, tau
from asset_png import save_rgba
from home_art import color, noise, paint
from blush_art import bar as b, bow, cut, disk, mesh, HEART, STAR

DYES = {
    "blue": "5682bb 659bd3 80b9ec a2d2fa c8e8ff",
    "silk": "91acda aac7ee c6def7 dcecff f1f8ff",
    "night": "273461 364882 42579a 5169b1 768aca",
    "mint": "58afaa 7bcac0 9fded1 c4efe2 e0fff1",
    "blush": "de82a6 f19cbc f6b4cd ffcede ffeaf1",
    "violet": "8366ab a98dce bea8e5 d7c4f2 e9defa",
    "silver": "74819c 98a5be c2d4e7 eff6ff ffffff",
    "sugar": "d3d8f1 e4e9fc f3f6ff fffaff ffffff",
    "glow": "ffb84d ffce73 ffe59d fff3c9 fffff1",
    "peach": "bc7656 d08967 eaa680 fbc19b ffd9b5",
}


def textures(assets):
    for key, ramp in DYES.items():
        tones = list(map(color, ramp.split()))

        def shade(x, y):
            t = (noise(x//2,y//3) + noise(x,y) + 20)//48
            if key == "silver":
                t = (1,2,3,4,2,1,0,1)[(x+y//2)%8]
            return tones[min(t,4)]
        save_rgba(paint(16,shade), assets / f"textures/block/bluebell/{key}.png")


def bake(parts, lit=True, gui=1):
    out = mesh(parts,gui)
    for key in DYES.keys() & out["textures"].keys():
        out["textures"][key] = "jugcraft:block/bluebell/" + ("silk" if key=="glow" and not lit else key)
    out["textures"]["particle"] = "jugcraft:block/bluebell/blue"
    if lit:
        for p in parts:
            if any(f["texture"]=="#glow" for f in p["faces"].values()):
                p["light_emission"] = 14
    return out


def star(x,y,z,u=.4,mat="butter"):
    return cut(STAR,x,y+4.5*u,z,u,u,a=mat,b=mat)


def heart(x,y,z,u=.4,mat="blush"):
    return cut(HEART,x,y+3*u,z,u,u,a=mat)


def bead(x,y,z,d,mat):
    return b(x,y-d/2,z,d,d,d,mat)


def dancer(x,y,z,u):
    # En pointe, one knee bent, arms reaching to a crown above a chestnut bun.
    rows = ["......g......",".....ghg.....","....hhhhh....","....hppph....","....pnpnp....",
            "..p..ppp..p..","..pp..p..pp..","...ppbbbpp...",".....bbb.....",".....bgb.....",
            "...wwbbbow...","..wwwooooww..","...pwwwwwp...","....p.p......",".....pp......",
            "......p......","......o......"]
    return cut(rows,x,y+17*u,z,u,2.4*u,g="butter",h="coffee",p="peach",n="night",b="blue",w="sugar",o="blush") + [
        b(x,y+14*u,z+u,4*u,2*u,2*u,"coffee"),
        *disk(x,y+5*u,z,4*u,u,"frost"),*disk(x,y+6*u,z,3*u,u,"blush")]


def theatre():
    out = [b(8,0,8,15,1,7,"night"), b(8,1,8,15,.45,7,"gilt"),
           b(8,1.45,8,14,.55,6.8,"silk"), b(8,2,11,14,10.6,.65,"night"),
           b(8,12,8,15,1,7,"blue"), b(8,13,8,15,.32,7,"butter")]
    for s in (-1,1):
        for i,h in enumerate((10,9,4,2)):
            x = 8+s*(6.45-i*.98)
            out.append(b(x,12-h,5.6+(i%2)*.38,1.05,h,1.8,("blue","silk")[i%2]))
            out.append(b(x,11.8-h,5.6+(i%2)*.38,1.05,.25,1.83,"gilt"))
        out += [b(8+s*6,5.4,5.7,2.1,.55,2.35,"butter"),
                b(8+s*6.7,13.3,5,1,1,1,"gilt")]
        for i in range(3):
            out.append(bead(8+s*(2+i),10-i*2,10.58,.52,"sugar"))
    return out + dancer(8,2,7.9,.53) + star(8,13.7,5,.49)


def figurine():
    return [*disk(8,0,8,4.4,.7,"blue"),*disk(8,.7,8,4.1,.35,"gilt"),
            *disk(8,1.05,8,3.75,.7,"silk"),*dancer(8,1.75,8,.8),*bow(8,1.55,4,.43,"blush",False)]


def carriage():
    out = [b(8,2.9,8,13,.7,6,"gilt"), *disk(8,3.6,8,5,2.2,"blue"),
           b(8,5.8,8,9.9,.35,5.6,"butter"),b(8,6.15,9.6,7.2,2.8,1.4,"blush"),
           *disk(8,10,8,5,.55,"gilt"),*disk(8,10.55,8,4.8,1,"silk"),
           *disk(8,11.55,8,3.6,1,"blue"),*disk(8,12.55,8,2.1,.55,"silk"),
           *star(8,14,8,.35),*heart(8,4.7,2.93,.34,"sugar")]
    for s in (-1,1):
        out.append(b(8+s*4.3,6,8,.7,4,4,"silk"))
        for t in (-1,1):
            out.append(b(8+s*2.8,6,8+t*3,.38,4,.38,"gilt"))
            x,z = 8+s*4.8,8+t*4.7
            out += cut([".ggg.","g.w.g","gwgwg","g.w.g",".ggg."],x,4.4,z,.88,.85,g="gilt",w="sugar")
            out += [b(x,1.88,8+t*3,.64,.64,3.2,"bronze"),bead(x,2.2,z+t*.48,.76,"blue")]
    return out


def face(x,y,z,w,nose):
    out = [b(x,y-1,z-.38,2,.95,.8,"sugar"),bead(x,y-.2,z-.93,.66,nose)]
    for s in (-1,1):
        out += [bead(x+s*w,y+.5,z,.69,"coal"),bead(x+s*(w+.36),y-.28,z,.47,"blush")]
    return out


def bear():
    out = [*disk(8,0,8.6,4.1,5.5,"pearl"),b(8,5.5,8.2,7.8,.85,7,"blue"),
           b(8,6.35,8,7.8,5.4,6.4,"sugar"),*face(8,9,4.8,2,"ebony"),
           b(6.3,2.7,4.94,1.5,3.6,.64,"blue"),b(6.3,3,4.56,1.51,.42,.21,"silk"),
           *disk(8,11.75,8,2.8,.65,"silk"),*disk(8,12.4,8,2.2,1.25,"blue"),
           bead(7,14.23,8,1.5,"sugar")]
    for s in (-1,1):
        x = 8+s*3.25
        out += [b(x,10.75,8,2,2.3,2,"sugar"),bead(x,11.99,7,.98,"blush"),
                b(x,0,5.35,2.9,2.5,3,"sugar"),bead(x,1.1,3.85,1.25,"frost"),
                b(8+s*4.22,2,7.2,1.74,3.4,2.4,"sugar")]
    return out + heart(9,4,4.45,.42,"blush")


def seal():
    out = [*disk(8,0,9.3,4,3.6,"silk"),b(8,1.1,12.5,4,1.8,2,"silk"),
           b(8,3.2,6.3,7.4,1.2,6.2,"violet"), b(8,4.4,6.3,7.7,4.65,6.1,"sugar"),
           *face(8,6.6,3.25,2,"night"),*bow(8,4.1,3.03,.78,"violet"),
           *disk(8,9.05,6.3,2.85,.65,"blue"),*disk(8,9.7,6.3,2.08,.74,"silk"),
           bead(8,10.75,6.3,.9,"gilt")]
    for s in (-1,1):
        out += [b(8+s*4.7,.05,7.5,3,.98,2.2,"silk",turn=("y",s*22.5,[8+s*4.7,.5,7.5])),
                b(8+s*1.6,2,14,2.6,1.1,2.2,"silk"),
                b(8+s*1.6,6,2.9,1.3,.17,.18,"silver")]
    return out


def piano():
    out = [b(8,5,9,13,1.3,6,"blue"),b(8,6.3,10,13,4,4,"silk"),
           b(8,10.3,10,13.4,.38,4.4,"gilt"),b(8,10.68,10,13.6,.42,4.5,"blue"),
           b(8,6,5.6,13,.4,2.5,"gilt"),b(8,6.4,5.6,11,.32,2.45,"night"),
           b(8,6.8,7.9,5,3,.27,"cream"), b(8,7,7.72,.13,2.65,.12,"linen"),
           *bow(8,11.9,10,.93,"blush")]
    for s in (-1,1):
        for z in (5.5,11):
            out += [b(8+s*5.8,0,z,.9,5,1,"blue"),b(8+s*5.8,.45,z,1.04,.48,1.14,"gilt")]
        for i in range(3):
            out.append(b(8+s*1.3,7.5+.5*i,7.71,1.55,.14,.13,"coffee"))
        out.append(b(8+s*.5,.3,8,.48,.32,2,"gilt"))
    out.append(b(8,0,9,.7,5,1,"blue"))
    for i in range(14):
        out.append(b(8+(i-6.5)*.77,6.72,5.6,.71,.27,2.4,"sugar"))
        if i%7 in (0,1,3,4,5):
            out.append(b(8+(i-6)*.77,7,6,.36,.28,1.56,"coal"))
    return out


def macaron(x,y,z,r,flavor):
    return [*disk(x,y,z,r*.87,.41,flavor),*disk(x,y+.41,z,r,.25,flavor),
            *disk(x,y+.66,z,r*.88,.3,"cream"),*disk(x,y+.96,z,r,.22,flavor),
            *disk(x,y+1.18,z,r*.87,.42,flavor)]


def stand():
    out = [*disk(8,0,8,3,.7,"silk"), b(8,.7,8,.65,11,.65,"gilt"),*star(8,12.35,8,.37)]
    for i,(r,n) in enumerate(((6,6),(4.35,4),(2.7,1))):
        y=2+3.6*i
        out += disk(8,y,8,r,.22,"gilt")+disk(8,y+.22,8,r-.09,.3,"sugar")
        for j in range(n):
            angle=tau*(j+.3)/n
            d=0 if n==1 else r-1.81
            out += macaron(8+d*cos(angle),y+.52,8+d*sin(angle),1.42,("blue","blush","mint","violet")[(i+j)%4])
    return out + bow(8,11.55,6.1,.46,"blush",False)


def cocoa():
    out = [*disk(8,0,8,7,.45,"blue"),*disk(8,.45,8,6.65,.22,"butter"),
           *disk(8,.67,8,6.52,.15,"silk")]
    for x,z,c,s in [(5.5,7,"blue",-1),(10.15,9.65,"blush",1)]:
        out += [*disk(x,.82,z,1.7,.36,"gilt"),*disk(x,1.18,z,2,3.4,c),
                *disk(x,4.58,z,2,.24,"sugar"),*disk(x,4.82,z,1.7,.08,"coffee"),
                b(x+s*2.85,2,z,.47,2,.58,c),*heart(x,3,z-2,.31,"sugar")]
        for h in (2,3.65):
            out.append(b(x+s*2.3,h,z,1,.39,.58,c))
        for i in range(3):
            out.append(bead(x-.8+i*.75,5,z+(.37 if i==1 else -.4),.69,"pearl"))
        for i in range(6):
            out.append(b(x+.82,4.88+i*.38,z+.82,.39,.38,.39,("berry","sugar")[i%2]))
        out.append(b(x+1.29,6.78,z+.82,.55,.38,.39,"berry"))
        out.append(bead(x+1.57,6.61,z+.82,.38,"sugar"))
    return out + macaron(9.2,.82,4.2,1.13,"violet") + macaron(6,.82,10.9,1.18,"mint")


def fir():
    out = [*disk(8,0,8,3.35,.45,"gilt"),*disk(8,.45,8,3,1.2,"silk"),
           b(8,1.65,8,1.65,1,1.65,"gilt")]
    for i,r in enumerate((5.25,4.45,3.65,2.75,1.85)):
        y=2.35+2.02*i
        out += disk(8,y,8,r,.35,"sugar")+disk(8,y+.35,8,r-.13,.96,"blue")+disk(8,y+1.31,8,r-.66,.78,"silk")
        for s in (-1,1):
            for t in (-1,1):
                for x,z in ((.32,1),(1,.32)):
                    out.append(bead(8+s*x*r,y+.77,8+t*z*r,.59,
                                    "glow" if (s*t>0)==(i%2==0) else ("blush","mint")[x==1]))
    return out + [b(8,12.4,8,.5,.96,.5,"gilt"),*star(8,13.87,8,.44,"glow"),*bow(8,2.1,4.9,.65,"blush",False)]


def moon():
    rows=["....aaaa....","..aabbb.....",".abbba......",".abba.......","abba........","abba........",
          "abba........","abbba......a",".abbba....aa",".abbbbaaaab.","..aabbbbba..","....aaaa...."]
    out = [b(8,15.45,8,2,.55,2,"gilt"),b(8,12.73,8,.26,2.75,.26,"silver"),
           *cut(rows,8,13,8,.91,1.55,a="butter",b="glow"),
           *bow(8,13.25,7,.83,"blue",False),b(5.9,9.1,8,.19,3.5,.19,"gilt"),
           *star(5.9,8.18,8,.42,"sugar")]
    for i,x in enumerate((5.7,8,10.3)):
        y=1.1 if i!=1 else .45
        out += [b(x,y+.35,8,.17,2.8-y,.17,"silver"),bead(x,y,8,.83,"blush" if i==1 else "silk")]
    return out


FLAKE=["...p...","..pwp..","p..w..p",".wwpww.","p..w..p","..pwp..","...p..."]


def mobile():
    out = [b(8,15.6,8,2,.4,2,"silver"), b(8,12.6,8,.29,3,.29,"silver"),
           b(8,12.3,8,11,.33,.4,"gilt"),b(8,12.3,8,.4,.33,9,"gilt"),
           *bow(8,13.25,7,.84,"blue",False)]
    for i,(x,z,y) in enumerate(((2.6,8,6),(13.4,8,8),(8,4,3),(8,12,7),(8,8,9.5))):
        out += [b(x,y+1.6,z,.16,10.76-y,.16,"silver"),
                bead(x,(y+14)/2,z,.53,"blush"),
                *cut(FLAKE,x,y+1.82,z,.52,.48,p="sugar",w=("blue","violet","mint")[i%3]),
                bead(x,y-2.03,z,.56,"silver")]
    return out


def bells():
    out = [*disk(8,15.5,8,2,.5,"gilt"),b(8,13,8,.55,2.5,.55,"silver"),
           b(8,12.85,8,9,.4,.6,"gilt"),*bow(8,13.5,7,1.15,"blue")]
    for x,y,mat in [(3.6,6,"silk"),(12.4,5,"violet"),(8,1.65,"blush")]:
        out += [b(x,y+4,8,.27,9-y,.27,"gilt"),
                *disk(x,y+3.6,8,1,.56,"gilt"),*disk(x,y+1.4,8,1.49,2.2,mat),
                *disk(x,y+.6,8,1.83,.8,mat),*disk(x,y+.3,8,2.02,.3,"gilt"),
                *disk(x,y,8,1.82,.3,"glow"),bead(x,y-.35,8,.94,"glow"),
                *heart(x,y+2.36,6.49,.25,"sugar")]
    return out


def stockings():
    out = [b(8,14.6,15.5,13,.69,1,"silver")]
    for x,y,mat,s in [(11,2.4,"blue",1),(5,.6,"violet",-1)]:
        out += [b(x,y+10,14.9,.35,4.95-y,.55,"gilt"),bead(x,14.95,14.83,.95,"butter"),
                b(x,y+1,14.83,3.6,8.2,2.28,mat),b(x+s*.97,y,14.83,5.55,3,2.28,mat),
                b(x+s*3,y,14.83,1.56,3,2.36,"sugar"),b(x-s*1.04,y,14.83,1.53,1.6,2.37,"sugar"),
                b(x,y+8.8,14.56,4.62,1.85,2.88,"pearl"),
                *bow(x,y+9.3,12.88,.68,"blush"),*cut(FLAKE,x,y+6.61,13.63,.38,.19,p="sugar",w="silk")]
    return out


def wreath():
    out=[]
    for i in range(24):
        a=tau*i/24
        x,y=8+5.7*cos(a),7.8+5.7*sin(a)
        out += [b(x,y-1.17,14.9,2.4,2.34,2.2,("blue","silk","mint")[i%3]),
                bead(x,y,13.62,.85,"sugar" if i%2 else "blush")]
        if i%4==0:
            out.append(bead(x+.56,y+.41,13.38,.57,"butter"))
    # Little white rabbit peering through the wreath.
    return out + [*cut([".pp...pp.",".pb...bp.",".pb...bp.","..ppppp..",".ppppppp.",".pnpppnp.",
                         ".pbpbpbp.","..ppppp..","...ppp...","..ppppp..","..ppppp.."],
                        8,11,14,.75,1.5,p="sugar",b="blush",n="night"),
                  *bow(8,4.6,12.45,1.42,"blue")]


def chalet():
    out = [b(8,5,14.4,8,6.6,3.2,"blue"),b(8,4.65,14,9.3,.45,4,"gilt"),
           b(8,1.8,14,.25,2.85,.26,"gilt"),*heart(8,1.72,14,.45,"butter"),
           b(8,5.55,12.78,4.4,4.4,.33,"gilt"),b(8,5.8,12.51,3.9,3.9,.31,"sugar"),
           b(8,7.7,12.28,.21,1.39,.23,"night"),b(8,7.7,12.28,1.18,.22,.23,"night"),
           b(8,10.05,12.66,2.5,2.35,.35,"night"),bead(8,10.98,12.17,1.17,"blush"),
           bead(8,10.87,11.5,.39,"butter"),*bow(8,5.08,11.73,.53,"violet",False)]
    for i in range(5):
        w=10.5-i*2
        out += [b(8,10.72+i,14,w,.56,4,"blue"),b(8,11.28+i,14,w+.18,.46,4,"sugar")]
    for s in (-1,1):
        out += [b(8+s*3,2.81,14,.17,1.84,.17,"silver"), b(8+s*3,1.51,14,.55,1.3,.55,"gilt"),
                bead(8+s*3,7.8,12.78,.6,"pearl")]
    return out


def train():
    out = [b(8,1.85,8,13,.76,4.7,"gilt"), b(4.85,2.61,8,5.55,5.8,4.6,"blue"),
           b(4.85,8.41,8,6.45,.48,5.5,"night"),b(4.85,8.89,8,6.1,.35,5.3,"sugar"),
           b(10.8,2.61,8,6.35,3.18,4.1,"silk"), b(13,5.79,8,1.65,2.52,1.65,"night"),
           b(13,8.31,8,2.41,.59,2.41,"gilt"),bead(13,9.54,8,.8,"pearl"),
           bead(12.35,10.7,8,1.18,"sugar"),bead(11.22,12.11,8,1.8,"silk"),
           *star(9.1,6.69,8,.32),*bow(10.4,4.14,5.64,.77,"blush",False)]
    for s in (-1,1):
        out.append(b(4.85,5.22,8+s*2.31,3.1,2.4,.15,"night"))
        out.append(b(4.85,5.47,8+s*2.4,2.64,1.94,.12,"glow"))
        for x in (3.8,8,12.2):
            out += cut([".nnn.","nsssn","nsgsn","nsssn",".nnn."],x,3.3,8+s*2.42,.66,.69,n="night",s="silver",g="gilt")
    return out + [bead(14.17,4.28,8,1.49,"glow")]


MODELS = dict(theatre=theatre, ballerina=figurine, carriage=carriage, polar_bear=bear, seal_pup=seal,
              piano=piano, macaron_stand=stand, cocoa_tray=cocoa, porcelain_fir=fir, moon=moon,
              snow_mobile=mobile, bells=bells, stockings=stockings, bunny_wreath=wreath,
              cuckoo_chalet=chalet, toy_train=train)
