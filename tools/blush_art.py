"""Solid pixel models for the pink Christmas collection. North is the front."""
from math import cos, sin, tau
from home_art import box, color, model, noise, paint, stamp

DYES = {
    "sprig": "9f285e c94277 e46798 fa96b8 ffbdd2",
    "flock": "c24f81 e875a0 f994ba ffbdd1 ffe1eb",
    "frost": "f6b4d1 ffcbdd ffdfeb fff1f6 fffafc",
    "satin": "ce4e7e e775a2 f993b6 ffb5cc ffd4df",
    "berry": "881742 a61f52 c42b62 dc3a71 fa6391",
    "pearl": "e0bcc8 f4d7df fde8ee fff6f5 ffffff",
    "ice": "82a8cb a6c8e1 bde2f3 ddf6ff f6ffff",
    "lilac": "9768ab b384c1 cda2de dfbdec f6dafe",
    "lamp": "ff992d ffc357 ffe288 fff5b4 fffff0",
}


def textures(assets):
    from asset_png import save_rgba
    for name, ramp in DYES.items():
        colors = [color(v) for v in ramp.split()]
        def shade(x, y):
            if name in ("sprig", "flock", "frost"):
                # Four fans of downward needles. The dark split runs along
                # the branch, with a pale fleck of snow at the outer tip.
                v = y % 8
                u = (x + 4*(y//8)) % 8
                gap = abs(2*u-7)//2
                t = (v-gap) % 4
                tone = (3, 2, 1, 0)[t] + (gap==0) + (v<2)
                if noise(x,y)<13:
                    tone += 1
                return colors[min(4,tone)]
            return colors[min(4, (noise(x//2,y//3) + noise(x,y) + 17)//49)]
        save_rgba(paint(16, shade), assets / "textures/block" / f"coquette_{name}.png")


def mesh(parts, gui=1):
    out = model(parts, "cream", gui=gui)
    for key in DYES.keys() & out["textures"].keys():
        out["textures"][key] = "jugcraft:block/coquette_" + key
    return out


def bar(x, y, z, w, h, d, mat, **kw):
    """Centered horizontally, bottom at y."""
    return box(x-w/2,y,z-d/2,x+w/2,y+h,z+d/2,mat,**kw)


def disk(x,y,z,r,h,mat):
    a = r*.56
    return [bar(x,y,z,2*r,h,2*a,mat)] + [
        bar(x,y,z+s*(r+a)/2,2*a,h,r-a,mat) for s in (-1,1)]


def cut(rows,x,top,z,u,depth,**ink):
    return list(stamp(rows,x+len(rows[0])*u/2,top,z-depth/2,u,depth,ink))


def bow(x,y,z,u=1,cloth="berry",tails=True):
    out = [bar(x,y-u*.65,z-.4*u,1.35*u,1.35*u,1.35*u,cloth),
           bar(x,y-u*.32,z-1.15*u,.68*u,.68*u,.25*u,"butter")]
    for s in (-1,1):
        out += [bar(x+s*1.18*u,y-.48*u,z,1.1*u,1.17*u,u,cloth),
                bar(x+s*2.19*u,y-.79*u,z,1.15*u,2.14*u,1.23*u,cloth),
                bar(x+s*2.13*u,y+.72*u,z-.65*u,.94*u,.29*u,.13*u,"satin" if cloth=="berry" else "pearl")]
        if tails:
            out += [bar(x+s*.95*u,y-1.77*u,z+.31*u,.91*u,1.4*u,.52*u,cloth),
                    bar(x+s*1.44*u,y-2.88*u,z+.31*u,1.05*u,1.18*u,.55*u,cloth)]
    return out


STAR = ["....a....","....a....","...aba...","aaabbbaaa",
        ".abbbbba.","..abbba..","..ababa..",".aba.aba.",".a.....a."]
HEART = [".aa.aa.","aaaaaaa","aaaaaaa",".aaaaa.","..aaa..","...a..."]


def parcel(x,y,z,w,h,d,wrap,ribbon):
    out = [bar(x,y,z,w,h,d,wrap),bar(x,y+h*.74,z,w*1.06,h*.26,d*1.06,wrap),
           bar(x,y+.01,z,w*.23,h+.05,d*1.09,ribbon),bar(x,y+.02,z,w*1.09,h+.09,d*.21,ribbon)]
    return out + bow(x,y+h+w*.12,z,w*.13,ribbon,False)


def ring(n,r,phase=0):
    for i in range(n):
        a = tau*(i+phase)/n
        yield r*sin(a), -r*cos(a)


def horse(x,y,z,u,coat):
    # Carved profile, high saddle blanket, gold bridle and flowing mane.
    rows = ["..gg.......","..cccw.....","ccccww.....","ccgcsw.....","...csscccww",
            "..cccggcc.w","..ccccccc.w","..c....c...","..g....g..."]
    return cut(rows,x,y+9*u,z,u,2*u,c=coat,g="gilt",w="honey",s="berry") + [
        bar(x+2.95*u,y+6.55*u,z,.4*u,.44*u,2.1*u,"ebony")]


def carousel():
    p = disk(8,0,8,6,.8,"berry")+disk(8,.8,8,6.25,.48,"gilt")+disk(8,1.28,8,5.9,.62,"satin")
    p += [bar(8,1.9,8,1.45,8.4,1.45,"gilt")]
    for i,(x,z) in enumerate(ring(4,3.85,.5)):
        p += [bar(8+x,1.9,8+z,.27,8.2,.27,"butter")]
        p += horse(8+x,3+(i%2)*1.3,8+z,.455,["pearl","lilac","chalk","jade"][i])
    p += disk(8,10,8,6.6,.55,"gilt")+disk(8,10.55,8,6.4,.78,"berry")
    for i in range(4):
        r = 6.15-i*1.5
        p += disk(8,11.33+i*.76,8,r,.76,"satin")
        for s in (-1,1):
            p += [bar(8+s*r*.88,11.36+i*.76,8,.28*r,.79,2*r*.35,"pearl"),
                  bar(8,11.36+i*.76,8+s*r*.88,2*r*.35,.79,.28*r,"pearl")]
    for x,z in ring(12,6.2):
        p += [bar(8+x,9.81,8+z,.64,.94,.64,"butter")]
    return p+[bar(8,14.37,8,1.15,1.29,1.15,"gilt")]


def friends():
    p = horse(8,2,8,1.16,"pearl")
    for z in (6,10):
        p += [bar(8,0,z,9,.95,.77,"gilt"),bar(8,.95,z,10,.95,.79,"satin")]
        for s in (-1,1):
            p += [bar(8+s*5.7,1,z,1.4,1,.76,"gilt"),bar(8+s*6.8,2,z,.85,1,.74,"gilt")]
    p += [bar(8,1.6,8,9,.4,4.5,"berry")]
    yield "rocking_horse", p
    p = [bar(8,3.3,8,6,4,3.7,"cream"),bar(10,6.9,8,2.5,2,2.7,"cream"),
         bar(10,8.5,8,4.1,3.7,3.6,"cream"),bar(10,8.35,5.7,2.5,1.67,1.69,"pearl"),
         bar(10,9.37,4.76,.88,.57,.48,"ebony"),bar(4.52,6,8,1.24,1.62,1.33,"pearl"),
         bar(10,7.72,8,3,.62,3.13,"pine")]
    for s in (-1,1):
        p += [bar(10+s*1.19,10.28,6.12,.52,.74,.3,"ebony"),
              bar(10+s*2.21,11.56,8,1.51,1.43,.86,"satin"),
              bar(10+s*.97,12.18,8,.47,2.66,.61,"gilt"),
              bar(10+s*1.58,13.35,8,.86,.43,.5,"gilt")]
        for x in (5.94,10.06):
            p += [bar(x,.58,8+s*1.23,.98,2.72,1,"cream"),bar(x,0,8+s*1.23,1.05,.58,1.06,"gilt")]
    yield "porcelain_fawn",p+bow(10,7.56,6.11,.54)
    p = [bar(8,.4,8,6,6,4.6,"honey"),bar(8,6.41,8,6.9,5.4,5.4,"honey"),
         bar(8,6.36,8,6.2,.24,4.7,"berry"),bar(8,7,5,3.3,2,1.25,"cream"),
         bar(8,8.3,4.28,1,.62,.56,"coffee"),bar(8,1.1,5.65,3.4,3.85,.28,"cream")]
    for s in (-1,1):
        p += [bar(8+s*2.8,11,8,2.42,2.24,2,"honey"),bar(8+s*2.8,11.7,6.93,1.41,.95,.22,"satin"),
              bar(8+s*1.69,9.19,5.26,.61,.75,.24,"ebony"),bar(8+s*3.8,2.14,8,1.75,3.76,3,"honey"),
              bar(8+s*2.3,0,5.9,2.9,2.83,3.4,"honey"),bar(8+s*2.3,.49,4.12,1.67,1.64,.23,"satin")]
    yield "ribbon_teddy",p+bow(8,6,5,.92)
    p = disk(8,0,8,4,.55,"gilt")+disk(8,.55,8,3.7,.47,"pearl")
    p += [bar(8,1,8,.83,5,.9,"pearl"),bar(8,1,8,1.12,1.46,1.1,"satin"),
          bar(6.94,4,8,1.34,.85,.81,"pearl"),bar(6.1,4,8,.84,2,.85,"pearl"),
          bar(8,6,8,2.6,3.2,2,"berry"),bar(8,9.2,8,1,.58,1,"honey"),
          bar(8,9.78,8,3.45,3,3,"honey"),bar(8,12.44,8,3.82,1.32,3.3,"coffee"),
          bar(8,13.76,8.5,2,1.6,2,"coffee")]
    for i in range(3):
        p += disk(8,5.3+i*.53,8,4.8-i*1.13,.53,["pearl","satin","flock"][i])
    for s in (-1,1):
        p += [bar(8+s*.84,11,6.47,.44,.42,.17,"ebony"),bar(8+s*2,8.45,8,1.7,.72,.79,"honey"),
              bar(8+s*3,8.55,8,.78,2,.8,"honey"),bar(8+s*3.41,10.53,8,.76,1.4,.82,"honey")]
    yield "sugarplum_dancer",p+bow(8,13.78,6.85,.57, "satin",False)

def mantel():
    yield from friends()
    yield "winter_carousel", carousel()
    p = disk(8,0,8,3.1,.45,"gilt")+disk(8,.45,8,3.25,3.45,"pearl")+disk(8,3.9,8,3.6,.5,"gilt")
    p += [bar(8,4.4,8,.75,5,.75,"pine")]
    for i,(x,z) in enumerate(ring(8,3.6)):
        p += [bar(8+x*.58,5,8+z*.58,3.2,1,3.2,"pine"),bar(8+x*1.3,5.52,8+z*1.3,2.2,.9,2.2,"jade"),
              bar(8+x*.59,7.86,8+z*.59,3.2,1.13,3.2,"berry"),
              bar(8+x*1.18,8.35,8+z*1.18,2.43,1.15,2.43,"satin"),
              bar(8+x*1.49,8.67,8+z*1.49,1.25,1.17,1.25,"flock")]
    p += disk(8,8.98,8,1.83,1.16,"satin")
    p += [bar(8+x,10.14,8+z,.7,.77,.7,"butter") for x,z in ring(5,.81)]
    yield "pink_poinsettia",p+bow(8,3.9,4.4,.94)
    p = disk(8,0,8,4,.62,"berry")+disk(8,.62,8,1.54,1.8,"gilt")+disk(8,2.42,8,6,.47,"pearl")
    for j,n in enumerate((8,6,4,1)):
        for i,(x,z) in enumerate(ring(n,(4.22,3,1.98,0)[j],j*.4)):
            shade = ["satin","jade","lilac","berry"][(i+j)%4]
            for k,mat in enumerate((shade,"pearl",shade)):
                p += disk(8+x,2.89+j*1.86+k*.62,8+z,1.44 if k!=1 else 1.32,.62,mat)
    yield "macaron_tree",p+bow(8,11.17,8,1,"satin")
    p = disk(8,0,8,6.4,.55,"gilt")
    for y,h,r,m in ((.55,1.44,5,"honey"),(1.99,.72,5,"berry"),(2.71,.57,5,"pearl"),
                    (3.28,1.44,5,"honey"),(4.72,.92,5.16,"pearl")):
        p += disk(8,y,8,r,h,m)
    for i,(x,z) in enumerate(ring(10,4.47)):
        p += [bar(8+x,4.29,8+z,1.44,1.51,1.44,"pearl"),
              bar(8+x*.86,5.64,8+z*.86,1.56,1.17,1.56,"ruby" if i%2 else "pearl"),
              bar(8+x*.86,6.81,8+z*.86,.77,.45,.79,"pine" if i%2 else "pearl")]
    yield "strawberry_showcake",p+cut(HEART,8,9,8,.58,.72,a="satin")+[bar(8,5.64,8,.3,.67,.32,"gilt")]
    p = [bar(8,2,8,12,1,6.5,"berry")]
    for s in (-1,1):
        z = 8+s*3
        p += [bar(8,0,z,13,.51,.5,"gilt"),bar(1.57,.45,z,.54,1.55,.51,"gilt"),
              bar(.98,1.68,z,.91,.72,.54,"butter"),bar(8,3,z,12,1.7,.74,"satin"),
              bar(8,4.7,z,12,.38,.77,"gilt"),bar(12,5.08,z,4,1.41,.76,"satin"),
              bar(13.1,6.49,z,1.86,.46,.78,"gilt")]
        p += [bar(x,.51,z,.64,1.49,.52,"gilt") for x in (4,12)]
    p += [bar(13.61,3,8,.78,3.49,5.28,"satin")]
    p += parcel(10.55,3,8,4.63,5.07,4.86,"pearl","berry")+parcel(5.46,3,8,4,3.49,4.34,"jade","gilt")
    yield "gift_sleigh",p+bow(8,5,4.51,.82,"berry")


def walls():
    rows = ["..aaa...aaa..",".aaaaa.aaaaa.","aaa..aaa..aaa","aa....a....aa","aa.........aa",
            ".aa.......aa.",".aaa.....aaa.","..aaa...aaa..","...aaa.aaa...","....aaaaa....",".....aaa.....","......a......"]
    p = cut(rows,8,15,14.97,1,2.06,a="flock")
    for x,y in [(3,12),(5,14),(11,14),(13,12),(3,9),(13,9),(5,6),(11,6),(8,4)]:
        p += [bar(x,y,13.8,.95,.94,.64,"berry"),bar(x+.41,y-.35,13.63,.55,.57,.51,"butter")]
    yield "heart_wreath",p+bow(8,5,13,1.34)
    p = []
    for i in range(16):
        y = 7.7+4.7*(abs(i-7.5)/7.5)**2
        p += [bar(i+.5,y,15,1,2.45,2,"flock"),bar(i+.5,y+.23,13.93,1,.4,.24,"gilt"),
              bar(i+.5,y-.68,14.74,.87,.71,.83,"pearl")]
    yield "ribbon_festoon",p+bow(8,9.32,13.72,1.6)
    p = cut(["...aaaaaa...","..abbbbbba..",".abbbbbbbba.","abbbccbbbbba","abbccbbbbbba",
             "abccbbbbbbba","abcbbbbbcbba","abbbbbbccbba","abbbbbccbbba",".abbbbcbbba.",
             "..abbbbbba..","...aaaaaa..."],8,13,15,1,2,a="gilt",b="ice",c="pearl")
    yield "bow_mirror",p+bow(8,13.5,13.72,1.25,"satin")
    for skate in (False,True):
        p = [bar(8,14,15.54,1,1,.92,"gilt")]
        for s in (-1,1):
            x,y = 8+3.26*s,7.6+s
            p += [bar(x,y,14.8,.27,13-y,1,"gilt"),bar(8+s*1.7,12.86,14.8,3.45,.31,1,"gilt"),
                  bar(x,y,14.6,4.4,1.49,2.8,"pearl"),bar(x,y-4,14.7,3.79,4,2.6,"satin")]
            if skate:
                p += [bar(x+s*1.03,y-4.32,14.66,5.94,1.95,2.67,"satin"),
                      bar(x+s*1.02,y-5.42,14.65,6.42,.38,.41,"ice")]
                for k in (-1,1):
                    p += [bar(x+s*1.03+k*1.6,y-5.04,14.65,.44,.72,.4,"gilt")]
                p += [bar(x+s*1.13,y-.55-k*.72,13.34,1.45,.27,.25,"pearl") for k in range(3)]
            else:
                p += [bar(x,y-4.75,14.7,2.74,.76,2.43,"satin"),bar(x-s*2,y-2.41,14.7,1.52,1.8,2,"berry")]
                p += cut(HEART,x,y-.8,13.32,.32,.21,a="pearl")
        yield ("ribbon_skates" if skate else "heart_mittens"),p+bow(8,14.16,14.2,1.09)


def hanging():
    stem = [bar(8,11.5,8,.41,4.5,.42,"gilt")]
    yield "gilt_star",stem+cut(STAR,8,12,8,1.14,1.35,a="gilt",b="butter")+bow(8,12,7,.87)
    p = stem+bow(8,11.72,8,1.33)
    for s in (-1,1):
        x,y = 8+s*2.61,4.15+s*.73
        p += [bar(x,y+4.9,8,.49,11.73-y-4.9,.55,"gilt"),bar(8+s*1.3,11.45,8,2.65,.28,.45,"gilt"),
              bar(x,y-.76,8,1,.8,1,"bronze")]
        for h,r,t,m in ((0,2.54,.69,"butter"),(.69,2,.78,"bronze"),(1.47,1.8,2.86,"gilt"),(4.33,1.03,.61,"butter")):
            p += disk(x,y+h,8,r,t,m)
    yield "sleigh_bells",p
    p = disk(8,13.7,8,4,.61,"gilt")+[bar(8,14.31,8,.66,1.69,.66,"gilt")]
    for x,z,h in [(0,0,12),(-3,0,8),(3,0,6),(0,-3,5),(0,3,8)]:
        p += [bar(8+x,11.71,8+z,.27,1.99,.27,"gilt")]
        for i,w in enumerate((.68,1.58,1.12,.72,.37)):
            p += [bar(8+x,11.71-(i+1)*h/5,8+z,w,h/5,w,["pearl","ice","frost","ice","pearl"][i])]
    yield "crystal_icicles",p+bow(8,14,4.34,1,"satin")


def lamps():
    p = disk(8,0,8,6,.87,"frost")+[bar(8,.87,8,8,5.13,7,"satin"),bar(8,.88,4.37,1.84,3.77,.35,"berry"),
                                   bar(8.48,2.38,4.13,.27,.27,.17,"gilt"),bar(10.72,7,9,1.36,3.6,1.37,"berry"),
                                   bar(10.72,10.6,9,1.71,.45,1.72,"pearl")]
    for i in range(5):
        w = 9.92-2*i
        p += [bar(8,6+i,8,w,.44,8.39,"berry"),bar(8,6.44+i,8,w,.56,8.61,"pearl")]
    lights = [bar(x,2.72,8,1.38,1.88,7.16,"lamp") for x in (5.62,10.38)]
    lights += [bar(8,3,8,8.1,1.85,2,"lamp"),bar(8,7,8,1.45,1.51,8.7,"lamp")]
    for x in (5.62,10.38):
        p += [bar(x,3.56,8,1.41,.17,7.21,"gilt"),bar(x,2.71,8,.17,1.91,7.22,"gilt")]
    yield "snow_cottage",p+bow(8,5.76,4.16,.55),lights
    p = disk(8,0,8,4,1,"berry")+disk(8,1,8,3.83,.51,"gilt")+disk(8,8,8,4,.55,"gilt")
    for x in (5,11):
        for z in (5,11):
            p += [bar(x,1.51+i*1.082,z,.81,1.082,.81,"pearl" if i%2 else "berry") for i in range(6)]
    p += disk(8,8.55,8,3.65,.9,"satin")+disk(8,9.45,8,2.69,1,"berry")+disk(8,10.45,8,1.21,.6,"gilt")
    p += cut(["aaaaa","a...a","a...a","a...a","aaaaa"],8,14.43,8,.7,.7,a="gilt")
    yield "peppermint_lantern",p+bow(8,9.51,5.37,1,"satin"),[bar(8,1.51,8,4.94,6.49,4.94,"lamp")]
    p = [bar(8,6,8,.54,10,.54,"gilt")]+disk(8,5,8,2,1,"satin")+bow(8,10,7.52,1.04,"satin")
    lights = []
    for i,(x,z) in enumerate(ring(8,5.45)):
        p += [bar(8+x*.5,5.56,8+z*.5,abs(x)+.39,.44,abs(z)+.39,"gilt")] if i%2==0 else []
        if i%2:
            for k in range(5):
                p += [bar(8+x*(k+1)/5,5.56,8+z*(k+1)/5,.87,.44,.87,"gilt")]
        p += disk(8+x,5.62,8+z,1.15,.53,"satin")
        p += [bar(8+x,6.15,8+z,.83,1.64,.83,"pearl"),bar(8+x,3.73,8+z,.27,1.9,.27,"gilt"),
              bar(8+x,2.97,8+z,.83,.83,.83,"pearl")]
        lights += [bar(8+x,7.79,8+z,.64,1.21,.64,"lamp")]
    p += [bar(8,2,8,.41,3,.41,"gilt"),bar(8,1,8,1.1,1,1.1,"pearl")]
    yield "pearl_chandelier",p,lights
