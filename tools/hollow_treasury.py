"""Collectible miniature scenes from the four houses. Units are sixteenths of a block."""
from blush_art import bar as b, disk, cut

COLORS={
    "pink":"be4474 dc6087 f484af fdaabb", "violet":"443060 634379 95609a be8fc1",
    "jade":"127055 218c68 36ba86 5cd4a1", "honey":"b86225 e38727 f2ad43 ffcb76",
    "cream":"e5bc7e f4d598 ffe7af fff3c9", "blue":"183350 264564 386383 537b94",
    "coal":"13121a 1b1925 292433 40394a", "steel":"556078 79819a a0a9bb c8ced3",
}


def base(r=5,mat="ebony"):
    return [*disk(8,0,8,r,.8,mat),*disk(8,.8,8,r*.95,.36,"brass"),*disk(8,1.16,8,r*.89,.44,mat)]


def flame(x,y,z,u=1):
    return [b(x,y,z,.36*u,.7*u,.36*u,"coal"),b(x,y+.65*u,z,1.1*u,1.5*u,1.1*u,"flame"),
            b(x+.22*u,y+2.1*u,z,.56*u,.84*u,.56*u,"flame")]


def rose(x,y,z,u=1):
    return [b(x,y,z,.48*u,3.4*u,.5*u,"jade"),b(x-.68*u,y+.8*u,z,1.2*u,.7*u,.6*u,"fir"),
            b(x+.7*u,y+1.45*u,z,1.2*u,.68*u,.6*u,"jade"),
            b(x,y+2.8*u,z,2.7*u,1.6*u,2.5*u,"wine"),b(x,y+3.9*u,z,2.2*u,1.4*u,2.2*u,"pink"),
            b(x+.53*u,y+4.8*u,z-.3*u,1.1*u,.9*u,1.1*u,"bone"),
            b(x-.6*u,y+3.48*u,z-1.2*u,1.5*u,1.25*u,.65*u,"wax")]


def cloche():
    parts=base(5.5)+rose(8,1.6,8,1.95)
    # Open spun-gold cage. Thin ribs leave the rose visible at all light levels.
    for s in (-1,1):
        parts += [b(8+s*4,1.6,8,.39,10,.42,"brass"),b(8+s*3,11.6,8,2.4,.42,.42,"brass"),
                  b(8+s*1.85,12,8,.45,1,.45,"brass")]
    return parts+[b(8,13,8,4.16,.4,.44,"brass"),b(8,13.4,8,1.35,1.6,1.35,"ice")]


def vanity():
    p=[b(8,4,8,14,1,8,"violet"),b(8,5,8,14,.45,8,"brass"),b(8,6,11,8,8,1,"brass"),
       b(8,6.4,10.45,7,7,.2,"ice"),b(8,14,11,5,1,1,"pink"),b(8,5.45,11,5,.55,1,"brass")]
    for s in (-1,1):
        for z in (5,11):p.append(b(8+s*6,0,z,1,4,1,"bronze"))
        p.append(b(8+s*4.6,6,11,1.3,7.5,1,"wine"))
        for y in (7,9.5,12):p.append(b(8+s*4.6,y,10.3,.92,.96,.56,"flame"))
    for x,h,mat in ((3,2,"plum"),(5.6,1.3,"pink"),(12,2.6,"violet")):
        p += [b(x,5.45,6,1.8,h,1.8,mat),b(x,5.45+h,6,.65,1,.65,"brass"),b(x,6.45+h,6,1.4,.51,1.4,"bone")]
    return p


def slippers():
    p=[*disk(8,0,8,7,.7,"wine"),*disk(8,.7,8,6.8,1.25,"pink")]
    for x,z in ((5,7),(11,9)):
        p += [b(x,1.95,z,3.4,.65,7.5,"violet"),b(x,2.6,z,3.4,.46,7.5,"ice"),
              b(x,3,z-2,3.4,1.8,3.5,"pink"),b(x,3,z+3,3.4,1.65,1.5,"pink"),
              b(x,4.7,z-1.8,1,1.1,1,"brass")]
        for s in (-1,1):
            p += [b(x+s*1.45,3,z+1,.48,1.3,3,"pink"),b(x+s*.9,4.8,z-1.8,1,1,.81,"bone")]
    return p


def theatre():
    p=[b(8,0,8,15,1.4,8,"wine"),b(8,1.4,8,15,.42,8,"brass"),b(8,1.82,11,14,10,1,"violet"),
       b(8,12,8,15,1,8,"brass"),b(8,13,9,11,1.2,5,"plum"),b(8,14.2,9,5,1,4,"pink")]
    for s in (-1,1):
        for i in range(3):
            p.append(b(8+s*(6-i),1.82+i*2.7,5.2,1.5,10.18-i*2.7,2.2,"wine" if i%2==0 else "pink"))
        p += [b(8+s*5.5,5,5.2,3,.7,2.6,"brass"),b(8+s*3,9.3,10,1,1,1,"flame"),
              b(8+s*1.4,5.4,7,.8,1.8,.8,"bone")]
    return p+[b(8,1.82,7,.66,2.4,.7,"brass"),b(8,4.2,7,3.7,.8,2.8,"pink"),
              b(8,5,7,1.8,2,1,"plum"),b(8,7,7,2.3,2.1,2,"paper"),b(8,9.1,7,1.5,.9,1.5,"brass")]


def harp():
    p=base(6,"plum")
    p += [b(3,1.6,8,1.8,12,2,"brass"),b(3,13.6,8,2.6,1.4,2.6,"pink"),
          b(5,2,8,4,1.5,2.4,"bronze"),b(9,3,8,4,1.5,2.4,"bronze"),b(12,4,8,2,1.5,2.4,"bronze"),
          b(13,5,8,1.5,7,2,"brass"),b(13,12,8,2,2,2,"ice")]
    for i in range(7):
        y=12-(0,1,2,2,2,1,1)[i]
        bottom=3 if i<2 else 4 if i<5 else 5
        p += [b(4.7+i*1.2,y,8,1.45,1.5,1.8,"brass"),b(4.7+i*1.2,bottom,8,.24,y-bottom,.25,"paper")]
    return p


def cake():
    p=base(5,"bone")+[*disk(8,1.6,8,1.6,2.3,"brass"),*disk(8,3.9,8,6.6,.5,"bone")]
    for y,r in ((4.4,5.5),(7.4,3.8)):
        p += [*disk(8,y,8,r,2.4,"plum"),*disk(8,y+2.4,8,r+.15,.6,"pink")]
        for s in (-1,1):
            for z in (-1,1):p.append(b(8+s*r*.36,y+2,8+z*r,.95,.93,.5,"bone"))
    return p+rose(8,10.4,8,.89)


def dial(x,y,z,r):
    return [b(x,y-r,z,2*r,2*r,.8,"brass"),b(x,y-r+.5,z-.46,2*r-1,2*r-1,.22,"cream"),
            b(x,y,z-.65,.48,r*.75,.35,"coal"),b(x+r*.26,y,z-.65,r*.61,.45,.35,"coal"),
            b(x,y-.48,z-.9,.97,.97,.2,"wine")]


def clock():
    return [b(8,0,8,13,1,6,"blue"),b(8,1,8,11,.5,5,"brass"),b(8,1.5,8,9,10,4,"blue"),
            b(8,11.5,8,11,.7,5,"brass"),b(8,12.2,8,7,1.2,4,"wine"),b(8,13.4,8,2,2,2,"brass"),
            b(8,3,5.8,.4,4,.35,"brass"),b(8,2,5.7,2,2,.5,"brass"),*dial(8,8,5.8,3.4)]


def drum():
    p=[*disk(8,0,8,6,1.2,"brass"),*disk(8,1.2,8,5.7,6.7,"wine"),
       *disk(8,7.9,8,6,1.3,"brass"),*disk(8,9.2,8,5.6,.4,"bone")]
    for s in (-1,1):
        for i in range(6):
            p.append(b(8+s*(i*.64),1.5+i,2.25 if i<5 else 3,.68,1,.36,"cream"))
        p += [b(8+s*2,9.6,8,.5,.5,11,"bronze"),b(8+s*2,10,3,1.9,1.5,2,"blue")]
    return p


def crank():
    p=base(5,"blue")+[b(8,1.6,8,1.45,10,1.45,"brass"),b(8,4,8,4,1,1.5,"brass"),
                      b(8,6,8,2.7,.9,2,"bronze"),b(8,10,8,11,1,1.6,"brass"),b(8,14,8,11,1,1.6,"brass")]
    for x in (3,8,13):p.append(b(x,11,8,1,3,1.6,"brass"))
    return p


def train():
    p=[b(8,2,8,15,1.4,5,"coal"),b(9.8,3.4,8,8,3.8,4,"wine"),b(4,3.4,8,5,3,5,"blue"),
       b(4,6.4,8,5,3.4,4.7,"flame"),b(4,9.8,8,6.5,1,6,"blue"),
       b(12,7.2,8,1.8,2,2,"coal"),b(12,9.2,8,3,.8,3,"brass"),b(8,7.2,8,2,1.4,2,"brass"),
       b(14,4,8,.81,2,2,"flame")]
    for s in (-1,1):
        for x in (3,5):p.append(b(x,6.4,8+s*2.4,.41,3.4,.24,"brass"))
        for x in (3,7.5,12):
            p += [b(x,0,8+s*2.5,3.5,3.5,1,"coal"),b(x,1,8+s*3,1.5,1.5,.45,"brass")]
        p.append(b(7.5,1.55,8+s*3.34,9,.36,.21,"steel"))
    return p


def fort():
    p=[b(8,0,8,15,1,10,"blue"),b(8,1,8,10,6,7,"wine"),b(8,2,4.4,3,4,.3,"flame"),
       b(8,7,8,10,1,7,"brass"),*dial(8,9,7,1.9),b(8,8,9,4,3,3,"blue")]
    for x in (3,13):
        p += [b(x,1,8,4,8,8,"blue"),b(x,9,8,4.5,1,8.5,"brass"),b(x,10,8,3.4,2,5,"wine"),
              b(x,12,8,1.8,2,2,"wine"),b(x,14,8,.6,1.7,.6,"brass"),b(x,5,3.9,1,2,.4,"flame")]
    return p


def horses():
    p=[b(8,0,8,14,1.3,4,"blue"),b(8,5,8,9,3.5,3,"bone"),b(11,8,8,3,4,3,"bone"),
       b(12,11,8,5,2.8,3,"bone"),b(10,10,8,1,4,3.6,"wine"),b(7,8.5,8,4,.8,4,"wine"),
       b(3,7,8,2,1.4,2,"wine"),b(2,4,8,1.4,4,1.5,"wine")]
    for x in (4.7,10):p.append(b(x,1.3,8,1.6,3.7,2.3,"bone"))
    for s in (-1,1):
        p.append(b(11.5,12,8+s*1.5,.7,.7,.24,"coal"))
        for x in (3,13):p.append(b(x,1.3,8+s*2,3,1,1,"brass"))
    return p


def pillar(x,y,z,r,h,mat):
    p=[*disk(x,y,z,r,h,mat),*disk(x,y+h,z,r*.86,.35,"cream"),*flame(x,y+h+.35,z,.86)]
    for u,v,f in ((-.36,-1,.39),(.24,-1,.7),(1,.15,.33),(-1,-.2,.5)):
        p.append(b(x+r*u,y+h*(1-f),z+r*v,.5,h*f,.5,"cream"))
    return p


def vigil():
    return base(6,"fir")+pillar(8,1.6,10,2.5,10,"honey")+pillar(4,1.6,6,1.72,6,"wine")+pillar(11,1.6,5,2,4,"jade")


def reliquary():
    p=base(5,"bronze")+[*disk(8,1.6,8,2,2.2,"brass"),*disk(8,3.8,8,4.5,.8,"brass"),
        b(8,4.6,8,3,5,3,"flame"),*disk(8,10,8,4.5,1,"brass"),*disk(8,11,8,3,1.2,"fir"),
        b(8,12.2,8,2,2,2,"brass"),b(8,14.2,8,1,1,1,"flame")]
    for x in (5.6,10.4):
        for z in (5.6,10.4):p.append(b(x,4.6,z,.6,5.4,.6,"bronze"))
    return p


def dipper():
    p=[b(8,0,8,14,1,7,"bronze"),b(8,13,8,14,1,1,"bronze"),
       b(8,1,8,10,2,5,"ebony"),b(8,3,8,9,.2,4,"honey")]
    for x in (1.6,14.4):p.append(b(x,1,8,1,12,1,"bronze"))
    for x,h,mat in ((4,6,"cream"),(6.6,5,"wine"),(9.4,7,"honey"),(12,4,"fir")):
        p += [b(x,4.5+h,8,.32,8.5-h,.32,"paper"),b(x,4.5,8,1.7,h,1.7,mat),
              b(x,4,8,.68,.5,.68,mat)]
    return p


def organ():
    p=[b(8,0,8,15,1,8,"bronze"),b(8,1,8,14,5,7,"fir"),b(8,6,6,14,.5,4,"brass"),
       b(8,6.5,6,12,.35,2.7,"bone")]
    for i in range(9):
        h=5+abs(i-4)
        p += [b(2.4+i*1.4,6,10,1.22,h,2,"brass"),b(2.4+i*1.4,5+h,8.96,.7,.5,.1,"coal")]
        if i%3:p.append(b(3+i,6.85,6.45,.55,.35,1.7,"coal"))
    return p


def abbey():
    p=[b(8,0,8,14,1,10,"slate"),b(8,1,8,12,5,8,"fir"),b(8,1,3.8,3,4,.45,"flame")]
    for i in range(4):p.append(b(8,6+i,8,14-i*3,1,9,"ebony"))
    for x,h in ((3,12),(12,9)):
        p += [b(x,1,8,3,h-1,4,"fir"),b(x,h-3,5.9,1,2,.24,"flame"),
              b(x,h,8,3.5,.55,5,"brass"),*flame(x,h+.55,8)]
    return p


def skull():
    p=base(5)+[b(8,1.6,8,6,2,6,"paper"),b(8,3.6,8,9,6,7,"bone")]
    for x in (5.5,10.5):p.append(b(x,5.6,4.4,2,2.5,.32,"coal"))
    for x in (6,8,10):p.append(b(x,2,4.9,.45,1.5,.36,"ebony"))
    return p+[b(8,4.15,4.4,1,.95,.32,"coal"),*pillar(9,9.6,8,2.1,3,"honey")]


def gift(x,y,z,w,h,mat,ribbon):
    return [b(x,y,z,w,h,w,mat),b(x,y+h*.7,z,w+.25,h*.3,w+.25,mat),b(x,y+.02,z,w+.32,h+.08,w*.2,ribbon),
            b(x,y+.02,z,w*.2,h+.1,w+.32,ribbon),b(x,y+h+.1,z,w*.3,.8,w*.3,ribbon),
            b(x,y+h+.8,z,w*.62,.8,w*.21,ribbon)]


def trap():
    p=gift(8,0,8,9,5,"fir","brass")+[b(8,5,8,9,3,9,"coal"),b(8,8,8,10,2.4,10,"wine"),
       b(8,8,8,2,2.5,10.2,"brass"),b(8,10.4,8,4,2,1.6,"brass")]
    for x in (4.6,6.9,9.1,11.4):
        p += [b(x,5,3.5,1.2,1.3,.6,"bone"),b(x,6.9,3.5,.9,1.1,.6,"bone")]
    for x in (5.5,10.5):p.append(b(x,11,8,2.5,2,2.7,"brass"))
    return p


def sorter():
    p=[b(8,0,8,15,1,8,"bronze"),b(8,1,8,14,10,7,"fir"),b(8,11,8,15,1,8,"brass")]
    for x in (3.5,8,12.5):
        for y in (1.6,4.8,8):
            p += [b(x,y,4.46,3.9,2.6,.16,"coal"),b(x,y+.25,4.2,3.3,1.3,.5,"paper"),
                  b(x,y+.55,3.87,.7,.7,.22,"wax" if x!=8 else "jade")]
    return p


def chimney():
    p=[b(8,0,8,11,6,9,"wine"),b(8,6,8,12,1,10,"bone"),b(8,7,8,9,.2,7,"coal")]
    for s in (-1,1):
        x=8+s*2.25
        p += [b(x,7.2,8,3,4,3,"wax"),b(x,10.5,8,3.6,1,3.6,"bone"),
              b(x,11.5,8,3,3,3,"coal"),b(x+s*1.5,13,8,3,1.5,3,"coal"),b(x,12,6.45,1,1,.22,"brass")]
    for y,x in ((1,4),(3,9),(4,12)):p.append(b(x,y,3.44,2.8,1,.14,"wax"))
    return p


def deer():
    p=[b(8,3,8,8,4,4,"bronze"),b(11,6,8,4,5,4,"bronze"),b(13,7,8,3,2.4,3,"paper"),
       b(14.7,8,8,1.5,1.5,1.5,"flame"),b(11,6,8,4.2,1,4.2,"wine"),b(3,6,8,2,2,1.5,"bone")]
    for s in (-1,1):
        z=8+s*1.65
        for x in (5.3,10.3):p.append(b(x,0,z,1.4,3,1.4,"ebony"))
        p += [b(11.6,9,z+s*.42,.72,.92,.31,"coal"),b(10,10,z,1,4,1,"brass"),
              b(9,12,z,3,.7,.72,"brass"),b(8,12,z,.7,3,.7,"brass")]
    return p


def depot():
    p=[b(8,0,8,15,1,10,"bone"),b(8,1,8,13,5,8,"fir"),b(8,1,3.9,6,4,.3,"flame"),
       b(12,6,9,2,6,2,"wine"),b(12,12,9,2.5,1,2.5,"bone")]
    for i in range(5):
        p += [b(8,6+i*.8,8,15-i*3,.8,10,"wine"),b(8,6.8+i*.8,8,15-i*3,.2,10,"bone")]
    return p+gift(5,1,2,2.8,2.3,"plum","brass")


def stampdesk():
    return [b(8,0,8,14,.86,10,"bronze"),b(6,.86,7,8,.4,6,"paper"),b(6,1.26,7,7,.15,5,"cream"),
            b(5,1.41,6,2,.16,2,"wax"),b(11,.86,10,4,.8,4,"brass"),b(11,1.66,10,2,3,2,"wine"),
            b(11,4.66,10,3,1.5,3,"brass"),b(12,.86,5,3,1,3,"ebony"),b(12,1.86,5,2.5,.1,2.5,"wine")]


def doll(who):
    coat,skin,trim={"diva":("violet","steel","pink"),"regent":("wine","paper","blue"),
                    "miser":("fir","coal","honey"),"claus":("wine","jade","bone")}[who]
    p=base(5)+[b(8,4,8,6,4,4,coat),b(8,8,8,6,4,5,skin),b(8,5,5.96,6,.6,.2,"brass")]
    for s in (-1,1):
        p += [b(8+s*1.6,1.6,8,1.5,2.4,2,"coal"),b(8+s*3.65,4,8,1.4,4,2,coat),
              b(8+s*3.65,4,8,1.6,.8,2.2,trim),b(8+s*1.5,9.5,5.45,1,1,.24,"flame" if who=="miser" else "ebony")]
    if who=="diva":
        p += [*disk(8,3.8,8,4.6,1,"pink"),b(8,12,8,6,1,5,"brass"),b(8,13,6,1.5,2,1.5,"ice")]
        for s in (-1,1):
            p += [b(8+s*4,7,10,2,4,1,"pink"),b(8+s*6,9,10,2,5,1,"ice"),b(8+s*3,8,8,1,4,4,"wine")]
    elif who=="regent":
        p += [b(8,12,8,7,3,5,"blue"),b(8,12,8,7.1,.5,5.1,"brass"),b(8,14,5.45,1.5,2,.3,"wax"),
              b(8,8.5,5.42,4,.8,.42,"coal"),b(8,9,5.1,1,1,1,"wax")]
    elif who=="miser":
        p += [b(8,11,8,7,1,6,"honey"),b(8,12,8,3,1,3,"cream"),*flame(8,13,8,.95)]
        for x in (4,12):p += [b(x,7,9,1,3,1,"brass"),*flame(x,10,9,.8)]
    else:
        p += [b(8,7,5.52,5,2,1,"bone"),b(9,5,5.52,2,2,1,"bone"),b(8,11,8,7,1,6,"bone"),
              b(8,12,8,6,2,5,"wax"),b(6,14,8,4,1,3,"wine"),b(4,13,8,2,2,2,"bone"),b(8,9,5.1,1,1,1,"wax")]
    return p



def diadem():
    # Open inside so the same goldwork can be worn as a real head item.
    p=[]
    for s in (-1,1):
        p += [b(8,0,8+s*5.7,12,2,.6,"brass"),b(8+s*5.7,0,8,.6,2,10.8,"brass"),
              b(8+s*4,2,2.3,1.2,2.5,.6,"brass"),b(8+s*4,4.5,2.3,1,1,1,"ice"),
              b(8+s*5.7,2,8,1,2.5,2,"brass"),b(8+s*5.7,4.5,8,1,1,1,"pink"),
              b(8+s*5.7,2,13.7,1,2,1,"brass")]
    return p+[b(8,2,2.3,3,3,.6,"brass"),b(8,5,2.3,1.2,2,.6,"brass"),
              b(8,2.2,1.88,2,2,.4,"wine"),b(8,2.8,1.61,1,1,.16,"wax"),b(8,7,2.3,1,1,1,"flame")]


def throne():
    p=[b(8,0,8,14,1,12,"ebony"),b(8,1,8,12,1,10,"brass"),b(8,2,8,10,3,8,"coal"),
       b(8,5,7,8,1,6,"wine"),b(8,4,12,10,9,2,"ebony"),b(8,6,10.9,7,7,.4,"wine"),
       b(8,13,12,6,1,2,"brass"),b(8,14,12,2,2,2,"flame")]
    for s in (-1,1):
        p += [b(8+s*5,5,8,2,2,8,"ebony"),b(8+s*5,7,8,2,.6,8,"brass"),
              b(8+s*5,7.6,12,1,6,1,"brass"),b(8+s*6,13,12,2,1,1,"paper"),b(8+s*6.5,14,12,1,2,1,"bone"),
              b(8+s*2,10,10.5,1.5,1.5,.5,"brass")]
    return p+[b(8,8,10.48,2,3,.5,"brass"),b(8,9,10.14,1,1,.2,"flame")]


def purse():
    p=[*disk(7,0,9,4.4,4.3,"wine"),*disk(7,4.3,9,3,1.8,"wine"),*disk(7,6.1,9,2,.8,"brass"),
       b(7,6.9,9,5,2,4,"wine")]
    for x,z,n in ((4,3,2),(8,4,1),(13,7,4),(13,11,2)):
        for i in range(n):p.append(b(x,i*.56,z,2.8,.54,2.8,"brass" if i%2==0 else "bronze"))
        p.append(b(x,n*.56,z,1,.13,1,"ebony"))
    return p


def standard():
    p=base(3,"bronze")+[b(4,0,8,3,1,3,"bronze"),b(4,1,8,.9,13,.9,"bronze"),b(4,14,8,1.6,1.6,1.6,"brass"),
                        b(8.5,7,8,8,6,.6,"wine"),b(13.3,11,8,1.6,2,.6,"wax"),b(13.3,7,8,1.6,2,.6,"wax")]
    for s in (-1,1):p += [b(8,8,8+s*.34,1,4,.15,"brass"),b(8,9,8+s*.35,3,2,.16,"brass")]
    return p


def pack():
    p=[b(8,0,8,9,9,6,"bronze"),b(8,7,8,9.5,3,6.5,"fir"),b(8,10,8,11,3,3,"wine")]
    for s in (-1,1):
        p += [b(8+s*2.6,1,4.6,.84,9,.4,"ebony"),b(8+s*2.6,5,4.3,1.5,1.5,.3,"brass"),
              b(8+s*5.2,2,8,1.5,4,3,"paper")]
    return p


def fire():
    p=base(5,"slate")+[*disk(8,1.6,8,2.7,3,"ebony"),*disk(8,4.6,8,5.4,2,"bronze"),
                       *disk(8,6.6,8,5.5,.55,"brass"),*disk(8,7.15,8,5,.55,"coal")]
    for x,z,u in ((5,8,1.3),(10,10,1.5),(8,7,2.6),(11,6,1.2)):p+=flame(x,7.7,z,u)
    return p


def scales():
    p=base(4,"bronze")+[b(8,1.6,8,1.1,11,1,"brass"),b(8,12.6,8,13,.8,.8,"brass"),b(8,13.4,8,2,1.5,2,"flame")]
    for x in (3,13):
        p += [*disk(x,5,8,2.4,.65,"brass"),b(x,5.7,8,2,.7,2,"ebony")]
        for z in (6.2,9.8):p.append(b(x,5.65,z,.25,6.95,.25,"bronze"))
        p.append(b(x,12.55,8,.5,.55,4,"brass"))
    return p


def soup():
    p=[*disk(8,0,8,4.8,1.5,"ebony"),*disk(8,1.5,8,6,5,"slate"),*disk(8,6.5,8,6.4,.5,"ebony"),
       *disk(8,7,8,5.7,.18,"wine"),b(11,7.18,9,.72,5,.72,"bronze"),b(11,12.18,9,1.3,.5,1.3,"bronze")]
    for s in (-1,1):p += [b(8+s*7,4,8,1.7,1,3,"brass"),b(8+s*2,7.18,7,1.5,.4,1.6,"honey"),
                          b(8+s,7.18,10,.95,.25,1.1,"jade")]
    return p


def bedroll():
    return [b(8,0,8,11,.6,15,"bronze"),b(8,.6,9,10,1.2,12,"fir"),b(8,1.8,4,10,.8,2,"paper"),
            b(8,.6,2,10,1.9,3,"cream"),b(8,1.8,12,10,.32,1,"wine"),b(8,1.8,14,10,.32,1,"wine")]


def sled():
    p=[b(8,2,8,12,1,7,"bronze"),*gift(6,3,8,5,4,"fir","brass"),*gift(11,3,8,3.7,3,"wine","paper")]
    for z in (5,11):p += [b(8,0,z,14,.65,.8,"steel"),b(14.5,.65,z,1,1.8,.8,"steel"),
                          b(4,.65,z,1,1.35,.8,"ebony"),b(11,.65,z,1,1.35,.8,"ebony")]
    return p


def post():
    p=[b(8,0,8,13,1,7,"bronze"),b(8,1,8,10,7,6,"fir"),b(8,8,8,12,1,7,"wine"),
       b(8,5,4.96,7,1,.25,"coal"),b(8,4.6,4.45,4,.6,2,"paper")]
    return p+[b(8,9,8,1,5,1,"brass"),b(10.5,11,8,4,2.9,.52,"wax")]


def loom():
    p=[b(8,0,8,14,1,6,"bronze"),b(8,11,8,13,1,2,"bronze"),b(8,3,8,10,5,1,"wine")]
    for x in (2,14):p.append(b(x,1,8,1.2,10,1.2,"bronze"))
    for x in range(4,13):
        p.append(b(x,1,8,.26,10,.26,"paper"))
        if x%3==0:p.append(b(x,3,7.46,.51,5,.2,"brass"))
    return p


def bells():
    p=[b(8,0,8,14,1,5,"slate"),b(8,13,8,14,1,2,"bronze")]
    for x in (2,14):p.append(b(x,1,8,1,12,1,"bronze"))
    for x,y in ((4.5,10),(8,7),(11.5,9)):
        p += [b(x,y,8,.41,13-y,.41,"wine"),b(x,y-2,8,2,2,2,"brass"),
              b(x,y-3,8,3,1,3,"brass"),b(x,y-4,8,.72,1,.72,"coal")]
    return p


SETS={
    "sugarplum_theatre":{"rose_cloche":("Caged Sugar Rose",cloche),"vanity":("Diva’s Dressing Mirror",vanity),
        "slippers":("Satin Shoes on a Cushion",slippers),"toy_stage":("Last Waltz Puppet Theatre",theatre),
        "harp":("Spun Sugar Harp",harp),"opera_cake":("Sugar Rose Celebration Cake",cake)},
    "clockwork_fort":{"parade_clock":("Parade Mantel Clock",clock),"drum":("Regimental Drum",drum),
        "turnkey":("Gilded Key on a Stand",crank),"toy_train":("Midnight Clockwork Engine",train),
        "toy_fort":("Clockwork Fort Lantern",fort),"rocker":("Regent’s Rocking Horse",horses)},
    "hollow_waxworks":{"vigil":("Choir Vigil Candles",vigil),"lantern":("Miser’s Reliquary",reliquary),
        "dipper":("Candle Dipping Frame",dipper),"organ":("Wax Choir Pipe Organ",organ),
        "toy_abbey":("Waxworks Night Light",abbey),"skull":("Last Watch Skull Candle",skull)},
    "crooked_depot":{"trap":("Biting Gift Box",trap),"sorter":("False Address Pigeonholes",sorter),
        "chimney":("Claus Stuck in a Chimney",chimney),"deer":("Coalwood Reindeer Lamp",deer),
        "toy_depot":("Crooked Depot Lantern",depot),"stampdesk":("Counterfeit Stamp Pad",stampdesk)},
}
EFFIGIES={"diva_figure":("Sugarplum Diva Figurine",lambda:doll("diva")),
          "regent_figure":("Tin Regent Figurine",lambda:doll("regent")),
          "miser_figure":("Candle Miser Figurine",lambda:doll("miser")),
          "claus_figure":("Counterfeit Claus Figurine",lambda:doll("claus")),
          "throne":("Throne of the Long Night",throne)}
# Different second ingredients let the recipe book offer deliberate choices at the same price.
CAMP={"purse":("Paymaster’s Black Mark Purse",purse,"leather"),"standard":("Cinder Patrol Pennant",standard,"red_wool"),
      "pack":("Bell Thief’s Traveling Pack",pack,"string"),"fire":("Cinder Camp Brazier",fire,"coal"),
      "scales":("Elf Counting Scales",scales,"gold_ingot"),"soup":("Patrol Stew Pot",soup,"bowl"),
      "bedroll":("Cinder Scout’s Bedroll",bedroll,"green_wool"),"sled":("Contraband Sledge",sled,"spruce_planks"),
      "post_slot":("Misfit Sorting Box",post,"paper"),"loom":("Ribbon Mill Hand Loom",loom,"loom"),
      "bell_rack":("Belfry Chime Rack",bells,"bell")}
ALL={k:v for group in SETS.values() for k,v in group.items()} | EFFIGIES | {k:v[:2] for k,v in CAMP.items()}
LIGHTS={"vanity","toy_stage","toy_train","toy_fort","vigil","lantern","toy_abbey","skull","deer","toy_depot",
        "miser_figure","throne","fire","scales"}
