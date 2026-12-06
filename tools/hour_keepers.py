"""The Thirteenth Hour. Model pixels count down from each hinge, looking towards -Z.

The jewellery and teeth read from the arrival bridge. Inside each mask the pupils
and lids can move separately. Six wrists share a slow mechanical escapement.
"""
from math import pi
from christmas_guard_art import Figurine, PALETTE, pack, rgb

COURTS = {
    "vesper": ("Vesper, Mother of Bells", "wine", "coral"),
    "looking_glass": ("The Looking Glass", "ocean", "ice"),
    "unwound": ("The Unwound King", "iris", "sun"),
}

PIGMENTS = {
    "ink": ("090717", "15102a", "261e42"),
    "metal": ("60323a", "c47736", "ffdc88"),
    "enamel": ("af8490", "f2dbb8", "fffcee"),
    "wine": ("390f31", "91264a", "e0555d"),
    "coral": ("de2a55", "ff6577", "ffcec0"),
    "ocean": ("10243c", "115069", "15b2af"),
    "ice": ("17b6ce", "56ffed", "e2fffa"),
    "iris": ("221249", "64349a", "c473ed"),
    "sun": ("f38628", "ffdf67", "ffffeb"),
}


def figure(role):
    _, cloth, gem = COURTS[role]
    # Use a private prefix so the shared figurine atlas can render other sets in the same process.
    PALETTE.update({"hour_"+k:v for k,v in PIGMENTS.items()})
    m = Figurine()
    joint = m.joint
    joint("body", "$mesh", (0,-18,0))

    def b(x,y,z,w,h,d,mat,part="body",paint=None):
        m.cube(part,(x-w/2,y,z-d/2),(w,h,d),"hour_"+mat,(paint,0,0) if paint else None)

    def col(k,v=1):
        return rgb("hour_"+k,v)

    def woven(x,y):
        # Long stepped brocade with paired chevrons and a single inlaid diamond.
        a=abs(4-x)
        if a==4 or y in (28,30): return col("metal",2 if y==30 else 1)
        if abs(15-y)+a in (2,5): return col(gem if a<2 else "metal")
        if (y-a)%9==1: return col(cloth,2)
        return col(cloth,0 if a==3 else 1)

    def filigree(x,y):
        if y==0 or x==0: return col("metal",2)
        if y==3 or x%8==4: return col("metal",0)
        return col("metal")

    b(0,-27,0,7,11,7,"ink")
    for y in (-26,-22,-18): b(0,y,0,9,1,9,"metal")
    b(0,-20,0,31,5,11,cloth)
    b(0,-16,3,5,17,4,"metal")
    b(0,-16,-2,2,1,10,"metal")
    for y in (-14,-9,-4):
        b(0,y,2,7,2,3,"ink")
        b(0,y,0,3,2,2,gem)
    for s in (-1,1):
        b(7*s,-16,2,11,1,3,"metal")
        b(10*s,-19,-6,6,1,1,"metal")
        b(10*s,-18,-6,2,2,1,gem)
    b(0,1,0,17,6,12,cloth)
    b(0,0,0,19,3,13,"metal",paint=filigree)
    b(0,6,2,14,24,9,"ink")
    b(0,4,-7,9,32,2,cloth,paint=woven)
    b(0,36,-7,3,3,2,"metal")
    b(0,40,-7,1,2,1,gem)
    joint("pendulum","body",(0,-17,-6))
    b(0,0,0,1,10,1,"metal","pendulum")
    b(0,8,0,5,5,2,"metal","pendulum")
    b(0,9,-1,3,3,1,gem,"pendulum")
    b(0,10,-2,1,1,1,"ink","pendulum")
    joint("head","body",(0,-24,0))
    def h(x,y,z,w,l,d,mat,paint=None): b(x,y,z,w,l,d,mat,"head",paint)

    # A hollow black smile separates the ivory cheek plates from the floating jaw.
    h(0,-22,0,22,19,16,"ink")
    h(0,-21,7,24,19,5,cloth)
    h(0,-24,0,18,3,16,"metal")
    h(0,-20,-9,2,12,2,"metal")
    h(0,-11,-11,2,4,4,"enamel")
    h(0,-8,-12,2,2,3,"metal")
    joint("jaw","head",(0,-3,-8))
    b(0,0,0,12,3,4,"enamel","jaw")
    b(0,3,0,6,1,4,"metal","jaw")
    for i in range(-5,6,2):
        b(i,-7,-9,1,2 if abs(i)==5 else 1,1,"enamel","head")
        b(i,-1,-1,1,1,1,"metal","jaw")
    for s,side in ((-1,"left"),(1,"right")):
        # Leaf ears with copper edges, a notched tip and unequal drops.
        joint(side+"ear","head",(s*10,-12,0),s*-.42)
        ear=side+"ear"
        b(s*4,-3,0,9,8,4,"metal",ear)
        b(s*11,-3,0,6,5,3,"metal",ear)
        b(s*16,-4,0,5,3,2,"metal",ear)
        b(s*6,-2,-2,10,3,1,cloth,ear)
        b(s*3,1,-2,5,2,1,cloth,ear)
        b(s*15,-3,-1,5,1,1,"enamel",ear)
        h(s*16,-11,0,1,8 if s<0 else 11,1,"metal")
        h(s*16,-3 if s<0 else 0,0,2,3,2,gem)
        h(s*9,-23,-7,4,20,5,"enamel")
        h(s*4,-22,-8,6,6,3,"enamel")
        h(s*7,-10,-8,8,3,3,"enamel")
        h(s*8,-7,-8,4,3,3,"metal")
        h(s*5,-8,-10,2,1,1,"ink")
        h(s*3,-9,-10,1,1,1,"metal")
        h(s*10,-15,-10,1,9,1,cloth)
        h(s*8,-10,-10,1,4,1,"ink")
        h(s*8,-6,-10,1,1,1,gem)
        joint(side+"brow","head",(s*5,-16,-10),s*-.22)
        b(0,-1,0,9,2,1,"enamel",side+"brow")
        joint(side+"eye","head",(s*4.5,-13,-9))
        b(0,-1.5,0,3,3,1,gem,side+"eye")
        b(0,-1,-1,1,2,1,"ink",side+"eye")
        b(-1,-1,-1,1,1,1,"enamel",side+"eye")
        h(s*11,-18,3,4,23,6,cloth)
        h(s*11,5,3,4,2,6,"metal")
        h(s*11,7,3,2,5,3,gem)
        # Open ribs backed only by the spine. Gaps show the dial through the chest.
        for i in range(3):
            joint(side+"rib"+str(i),"body",(s*(10-i),-15+i*5,0),s*.23)
            rib=side+"rib"+str(i)
            b(0,0,0,2,2,12,"metal",rib)
            b(-s*2,0,-5,5,2,2,"metal",rib)
            b(-s*4,0,-6,1,1,1,gem,rib)
        for i in range(2):
            panel=side+"hem"+str(i)
            joint(panel,"body",(s*(7+5*i),4,i*4-3),-s*(.12+.17*i))
            b(0,0,0,9,31,3,cloth,panel,woven)
            b(0,31,0,5,3,3,"metal",panel)
            b(0,34,0,1,3,1,gem,panel)
        arm=side+"arm"
        joint(arm,"body",(s*17,-18,0),-s*.30)
        b(0,-4,0,11,7,12,cloth,arm)
        b(0,-4,0,12,2,13,"metal",arm,filigree)
        b(0,-3,-7,4,4,2,gem,arm)
        b(0,3,0,5,5,6,"metal",arm)
        for a in (-1,1): b(a*1.5,8,0,1,12,2,"enamel",arm)
        fore=side+"fore"
        joint(fore,arm,(0,20,0))
        b(0,-2,0,5,5,5,"metal",fore)
        b(0,3,0,3,12,3,"ink",fore)
        for y in (4,8,13): b(0,y,0,5,2,5,"metal",fore)
        hand=side+"palm"
        joint(hand,fore,(0,16,0))
        b(0,0,0,8,7,3,"enamel",hand)
        b(0,2,-2,4,4,1,cloth,hand)
        b(0,3,-3,2,2,1,gem,hand)
        b(-s*5,2,0,2,4,2,"metal",hand)
        b(-s*6,6,-1,1,4,2,"enamel",hand)
        for i in range(4):
            finger=side+str(i)
            joint(finger,hand,(s*(2*i-3),7,0),s*(1.5-i)*.09)
            b(0,0,0,1,4,2,"metal",finger)
            b(0,4,-.5,1,1,2,gem,finger)
            b(0,5,-1,1,5-abs(i-1),1,"enamel",finger)

    joint("wheel","body",(0,-36,13))
    for i in range(12):
        name="spoke"+str(i)
        joint(name,"wheel",(0,0,0),i*pi/6)
        b(0,-23,0,12,1,2,"metal",name)
        b(0,-26,0,2,5,2,"metal",name)
        b(0,-27,0,2,2,2,gem,name)
        if i%3==0: b(0,-21,0,1,9,1,"metal",name)
    if role=="vesper":
        h(0,-24,-8,24,3,5,cloth)
        h(0,-29,1,16,6,12,cloth)
        h(0,-32,1,8,3,8,"metal")
        for i in range(-2,3):
            h(i*4,-22,-11,1,5-abs(i),1,"metal")
            h(i*4,-17-abs(i),-11,2,2,2,gem)
        # Two great bell earrings, each with a free clapper.
        for s in (-1,1):
            part="bell"+str(s)
            joint(part,"head",(s*19,-15,0))
            b(0,0,0,1,11,1,"metal",part)
            b(0,11,0,5,5,5,"metal",part)
            b(0,15,0,7,2,7,"metal",part)
            b(0,17,0,2,2,2,gem,part)
    elif role=="looking_glass":
        # A second face, inverted above the seam of a silver mirror.
        h(0,-26,0,20,3,16,gem)
        h(0,-35,0,17,9,13,"ink")
        h(0,-39,0,11,5,13,"enamel")
        h(0,-35,-7,2,5,2,"metal")
        for s in (-1,1):
            h(s*8,-35,-6,3,10,3,"enamel")
            h(s*4,-32,-7,3,3,1,gem)
            h(s*4,-31,-8,1,2,1,"ink")
            h(s*4,-28,-8,7,1,1,"enamel")
            joint("mirror"+str(s),"head",(s*8,-32,0),s*.4)
            b(s*6,-2,0,12,3,2,"enamel","mirror"+str(s))
            b(s*12,1,0,1,3,1,gem,"mirror"+str(s))
        h(0,-40,0,7,1,9,"metal")
    else:
        h(0,-25,0,26,3,18,"metal")
        for i in range(-3,4):
            height=(16,9,13,7)[abs(i)]
            h(i*4,-25-height,0,2,height,2,"metal")
            h(i*4,-27-height,0,2,2,2,gem)
        h(0,-25,-10,9,9,2,"ink")
        h(0,-22,-12,7,3,2,gem)
        h(0,-23,-12,3,5,2,gem)
        h(0,-22,-13,1,3,1,"ink")
        for i in range(-2,3):
            h(i*2,-27,-10,1,2,1,"metal")
    data,atlas,_=pack(m,(512,512))
    gild(m,atlas)
    return data,atlas


def gild(m,atlas):
    """Paint bevels on the actual UV islands. Long brass castings have two specular
    bands. Narrow porcelain has hairline cracks and a warm shadow at the joint."""
    from christmas_guard_art import blend
    for n,(cube,material,panel) in enumerate(m.paint):
        key=material.removeprefix("hour_")
        u,v=cube["uv"]
        w,h,d=map(int,cube["box"][3:])
        faces=((d,0,w,d),(d+w,0,w,d),(0,d,d,h),(d,d,w,h),(d+w,d,d,h),(d+w+d,d,w,h))
        lo,mid,hi=[rgb(material,i) for i in range(3)]
        for face,(a,b,fw,fh) in enumerate(faces):
            if face==3 and panel:continue
            for y in range(fh):
                for x in range(fw):
                    r=(x*37+y*13+n*7+x*y)%29
                    c=blend(mid,lo,[0,.45,.28,0,.16,.31][face])
                    if y==0 or x==0:c=blend(c,hi,.53)
                    if (x==fw-1 and fw>2) or (y==fh-1 and fh>2):c=blend(c,lo,.68)
                    if key=="metal":
                        if (x+y//2)%8 in (2,3):c=blend(c,hi,.76)
                        if (x+y//2)%8==6:c=blend(c,lo,.56)
                        if fw>=5 and fh>=4 and x in (1,fw-2) and y in (1,fh-2):c=hi
                    elif key=="enamel":
                        if r<4:c=blend(c,lo,.22)
                        if fw>=4 and fh>=8:
                            if x==fw-2 and y%6 in (1,2):c=blend(lo,rgb("hour_metal"),.55)
                            if y==2 and x==1:c=hi
                    elif key in ("ocean","wine","iris"):
                        if min(x,y,fw-1-x,fh-1-y)==1 and min(fw,fh)>4:c=lo
                        if fw>=7 and fh>=3 and (x-2)%6==0 and y==2:c=rgb("hour_metal",2)
                        if r==11:c=blend(c,hi,.38)
                    elif key=="ink":
                        c=blend(c,(3,2,11),.6)
                    else:
                        if face==3 and (fw<4 or fh<4):c=hi if (x+y)%3==0 else mid
                    atlas.putpixel((u+a+x,v+b+y),c+(255,))
