"""Lacquered uniform for vanilla Iron Golem pivots. See snowbound_harbour.soldier."""
from festival_mesh import ASSETS, Mesh, rgb

PAINT = {
    "scarlet":"f64638 c52130 8d1729", "wine":"a91d29 821427 5a1122",
    "brass":"fff18d eeb447 b87620", "braid":"ffcd54 b87923 753d18",
    "black":"343345 201f30 121323", "boot":"45313b 281e27 140f18",
    "white":"fff9e1 eee5c9 b9b1ad", "skin":"ffd194 f1b077 c9794b",
    "blush":"ff9772 e66454 be4140", "walnut":"945531 6a3625 432023",
    "holly":"41a884 136657 0c3739", "eye":"6da8c4 214359 102736",
    "navy":"405482 263354 17213b",
}


def teeth(face,x,y,w,h):
    return rgb("9f8063" if face=="front" and x%2 else "fff4d3")


def head(m):
    b=m.add
    m.part("head",(0,-7,-2))
    b("skin",-6,-13,-6.4,12,13,10)
    b("white",-6,-12,3.61,12,13,2)
    b("walnut",-1,-6,-8.6,2,4,3)
    # Recessed black mouth stays in shadow as the separate paddle drops.
    b("black",-3,-2.6,-7.64,6,4,2)
    b(teeth,-3,-2.42,-7.72,6,1,1)
    for side in (-1,1):
        x=3*side
        b("white",x-1,-9,-6.54,2,3,1)
        b("eye",x-(1 if side>0 else 0),-9,-6.65,1,3,1)
        b("blush",side*4-1,-5.8,-6.62,2,2,1)
        b("white",side*6.3-1,-11,-2,2,11,6)
        b("white",side*6.3-1,-1,-1.9,2,3,5)
        b("brass",side*6.3-.5,-5,-3,1,2,1)
    # Shako, brass piping, black visor, cockade and swept plume.
    b("black",-7,-24,-7,14,12,13)
    b("brass",-7.5,-24,-7.5,15,1,14)
    b("brass",-7.5,-14,-7.5,15,1,14)
    b("boot",-7,-13,-10,14,1,4)
    b("braid",-2,-20,-7.18,4,5,1)
    b("brass",-1.5,-19.5,-7.37,3,4,1)
    b("holly",-.5,-18.5,-7.53,1,2,1)
    b("brass",-.5,-26,-6,1,2,1)
    b("scarlet",-1.5,-30,-6.5,3,4,2)
    b("scarlet",-.5,-32,-5.5,3,3,3)
    for side in (-1,1):
        b("braid",side*4-1,-16,-7.09,2,1,1)
        b("braid",side*6-1,-17,-7.09,2,1,1)
    for sign,label in [(-1,"right"),(1,"left")]:
        m.part(label+"_brow",(sign*3,-10.2,-6.8),(0,0,-sign*.21),"head")
        b("walnut",-2,-.5,0,4,1,1)
        m.part(label+"_curl",(sign*1.1,-3.2,-7.9),(0,0,-sign*.13),"head")
        b("black",0 if sign>0 else -4,-.8,-.15,4,2,1)
        b("black",4 if sign>0 else -5,-1.8,-.14,1,2,1)
    m.part("jaw",(0,-1.42,-7.8),parent="head")
    b(teeth,-3,0,0,6,1,1)
    b("skin",-3,1,.03,6,1,2)
    b("white",-2.5,2,.15,5,2,2)
    b("white",-1.5,4,.25,3,2,2)


def uniform(m):
    b=m.add
    m.part("body",(0,-7,0))
    b("scarlet",-9.5,-2.3,-6.5,19,13,12)
    b("wine",-5.5,10.7,-4,11,5,8)
    b("boot",-9.5,8,-6.62,19,3,13)
    b("brass",-2,8,-6.83,4,3,1)
    b("boot",-1,9,-6.92,2,1,1)
    b("holly",-5,-3.1,-5.9,10,1,11)
    for y in (0,3,6):
        b("white",-5,y,-6.6,10,1,1)
        for side in (-1,1):
            b("brass",side*5-1,y-.5,-6.8,2,2,1)
    for side in (-1,1):
        b("braid",side*3-.5,-1,4.56,1,9,1)
        b("brass",side*3-.5,6,5.62,1,1,1)
    # The wooden handle pivots out as the jaw opens.
    m.part("lever",(0,-1,5.7),parent="body")
    b("walnut",-1,0,0,2,14,2)
    b("brass",-1.5,-.5,-.1,3,2,2)
    b("walnut",-1.5,12,.1,3,3,2)
    for sign,label in [(-1,"right"),(1,"left")]:
        x=sign*11
        m.part(label+"_arm",(0,-7,0))
        b("scarlet",x-2.5,-3,-3.5,5,21,7)
        b("brass",x-3.5,-4,-4.5,7,3,9)
        b("braid",x-3.5,-1,-4.5,7,2,9)
        for dz in (-3,-1,1,3):
            b("brass",x+sign*3.3-.5,-1,dz-.5,1,3,1)
        b("black",x-3,16,-4,6,5,8)
        for y in (16,20):
            b("brass",x-3.05,y,-4.1,6,1,8)
        b("white",x-2.5,21,-3.5,5,7,7)
        b("white",x-1.5,22,-4.25,3,3,1)
        # These asymmetric vanilla leg pivots put each boot half a pixel off centre.
        m.part(label+"_leg",(-4 if sign<0 else 5,11,0))
        b("navy",-4,-3.2,-3.5,7,9,6)
        b("boot",-4,4.04,-3.5,7,9,6)
        b("brass",-4.5,3,-4,8,1,7)
        b("boot",-4,10.04,-5.5,7,3,2)
        b("braid",-4,11,-5.6,7,1,1)
        b("brass",sign*3.2-1,5,-.5,1,1,1)


def damage(m,stage):
    # Nested paint chips and exposed wooden splits on the same UV islands.
    # The golem's vanilla crack state selects the atlas, including after ingot repairs.
    im=m.atlas.copy()
    scars=[
        ("scarlet",19,13,12,"front",14,0,1),
        ("black",14,12,13,"front",2,1,2),
        ("scarlet",5,21,7,"front",2,7,2),
        ("scarlet",19,13,12,"back",5,1,1),
        ("navy",7,9,6,"front",1,0,3),
        ("skin",12,13,10,"front",9,0,3),
        ("scarlet",19,13,12,"front",2,3,3),
        ("scarlet",5,21,7,"side",2,3,2),
    ]
    for mat,w,h,d,face,x,y,start in scars:
        if stage<start: continue
        u,v=m.uv[mat,w,h,d]
        u+=dict(front=d,back=2*d+w,side=0)[face]
        v+=d
        for i,dx in enumerate([0,0,1,1,0,-1,-1,0,1,1,2,2][:4*(stage-start+1)]):
            if y+i>=h: break
            im.putpixel((u+x+dx,v+y+i),rgb("421d23")+(255,))
            if i%3:
                im.putpixel((u+x+dx+1,v+y+i),rgb("e6a058")+(255,))
            if stage==3 and i in (3,4,7):
                im.putpixel((u+x+dx+2,v+y+i),rgb("633126")+(255,))
    height=1 << (m.y+m.row-1).bit_length()
    im.crop((0,0,im.width,height)).save(ASSETS/"textures/entity"/("nutcracker_golem_"+str(stage)+".png"))


if __name__=="__main__":
    m=Mesh(PAINT)
    head(m)
    uniform(m)
    m.save("nutcracker_golem")
    for stage in (1,2,3): damage(m,stage)
