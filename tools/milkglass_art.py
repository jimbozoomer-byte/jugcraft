"""Painted cheese, brass, blue enamel, chalk and folded cloth. OpenAI Codex (GPT-6)."""
from PIL import Image, ImageDraw
from lunaryan import A,J,M,P,box,model,tile,store,plate,wheel_models,save
from lunar_residents import bitmap
from guild_decor import cube

def cheese():
    gold=P["gold"];blue=P["blue"];ice=P["ice"];milk=P["cream"]
    for key in ("crater_swiss","eclipse_blue"):
        swiss=key=="crater_swiss"
        top=key+"_top";rind=key+"_rind";cut=key+"_cut"
        for face in (top,rind,cut):
            is_cut=face==cut
            mat=("cream" if is_cut else "gold") if swiss else ("ivory" if is_cut else "blue")
            im,d=tile(face,mat,4 if is_cut or swiss else 2)
            if swiss:
                # A dark upper lip and a pale lower lip make the holes read as craters.
                for x,y,size in [(2,2,2),(7,3,1),(10,4,3),(4,6,3),(9,8,2),(2,11,1),(6,10,2),
                                  (11,11,2),(8,13,1),(4,14,2),(14,9,1),(0,7,2)]:
                    d.rectangle((x,y+1,x+size-1,y+size),milk[5])
                    d.rectangle((x,y,x+size-1,y+size-1),gold[2])
                    if size>1:d.point((x+size-1,y+size-1),gold[3])
                    if size==3:d.point((x+1,y+1),gold[1])
                if face==rind:
                    d.line((0,10,15,10),gold[5]);d.line((0,13,15,13),gold[2])
            else:
                for points in [[(1,4),(3,5),(5,9),(4,11),(8,15)],[(4,10),(9,8),(10,4),(14,1)],
                               [(9,8),(12,10),(15,10)],[(10,9),(9,12)],[(2,15),(3,13)],[(3,1),(5,3)]]:
                    d.line(points,blue[2],width=2);d.line(points,ice[3 if is_cut else 4])
                for x,y in [(3,5),(5,9),(4,11),(9,8),(12,10),(10,4),(8,13),(13,7)]:
                    d.point((x,y),ice[5]);d.point((x+1,y-1),ice[3])
                if face==rind:d.line((0,10,15,10),blue[4])
            if face==top:
                d.line((3,3,10,3),milk[5] if swiss else ice[4])
                d.line((3,4,3,9),milk[5] if swiss else ice[4])
                d.line((6,13,10,13),gold[2] if swiss else blue[1])
            store(face,im)
        wheel_models(key+"_wheel_",rind,top,cut)
        parts=plate()
        # Keep the outer heel intact and carry the same top drawing to the tip.
        for i,width in enumerate([8,8,7,6,5,4,3,2]):
            parts.append(box((4,1.5,4+i),(4+width,5.5,5+i),cut,
                    sides={"north":rind} if i==0 else None,top=top,glow=0 if swiss else 3))
        # Parsley and a pair of crumbs on the plate.
        parts.extend([box((8,1.5,10),(11,2,11),"herb"),box((9,1.5,9),(10,2.5,12),"herb"),
                      box((11,1.5,8),(12,2.5,9),cut),box((8,1.5,12),(9,2,13),cut)])
        model(key+"_wedge",parts,cut)

def surfaces():
    g=P["gold"];n=P["night"];c=P["cream"];p=P["blue"];w=P["ivory"]
    im,d=tile("tile","ivory",5)
    for i,col in enumerate((p[1],p[3],w[6])):d.rectangle((i,i,15-i,15-i),outline=col)
    for x,y in [(7,4),(4,7),(10,7),(7,10)]:
        d.rectangle((x-1,y-1,x+1,y+1),p[3]);d.point((x,y-1),P["ice"][4])
    d.rectangle((7,7,8,8),g[4])
    store("milkglass_tile",im);cube("milkglass_tile")
    for name,mat in [("dairy_beam","oak"),("dairy_brass","gold"),("dairy_tin","blue")]:
        im,d=tile(name,mat,3);r=P[mat]
        if mat=="oak":
            for x,y,h in [(1,0,7),(3,5,8),(4,8,7),(8,1,9),(9,10,4),(13,0,4),(14,6,9)]:
                d.line((x,y,x,min(15,y+h)),r[2]);d.line((x+1,y,x+1,y+h//2),r[4])
            d.line((0,0,0,15),r[5]);d.line((15,0,15,15),r[1])
        else:
            for x in range(16):
                tone=[1,2,3,4,5,4,3,3,2,2,2,1,2,3,4,2][x]
                d.line((x,0,x,15),r[tone]);d.point((x,4+x//3),r[min(6,tone+1)])
            for y,k in [(0,4),(1,2),(14,1),(15,3)]:d.line((0,y,15,y),r[k])
        store(name,im)
    # Real openings in the glass let the vat's contents and clover stages show.
    im=Image.new("RGBA",(16,16));d=ImageDraw.Draw(im)
    d.rectangle((0,0,15,15),outline=p[4]);d.line((1,1,14,1),P["ice"][5])
    for x,y in [(2,5),(3,4),(4,3),(3,7),(4,6),(11,12),(12,11),(13,10)]:d.point((x,y),P["ice"][5])
    store("dairy_glass",im)
    im,d=tile("culture","cream",4)
    for x,y in [(4,4),(9,7),(7,3),(11,11),(5,10)]:
        d.rectangle((x,y,x+1,y+1),p[4]);d.point((x,y),w[6])
    store("dairy_culture",im)
    im,d=tile("cloth","ivory",4)
    for x in (2,5,11,13):d.line((x,3,8,9),w[2]);d.point((x+1,4),w[6])
    for y in (8,11):d.line((0,y,15,y),p[3])
    store("dairy_cloth",im)
    im,d=tile("can","blue",2)
    for x in range(16):d.line((x,0,x,15),p[[1,2,2,3,4,3,3,2,2,2,1,1,1,2,3,2][x]])
    for y,t in [(5,4),(6,2),(13,3),(14,1)]:d.line((0,y,15,y),g[t])
    d.polygon([(7,7),(10,11),(9,12),(6,12),(5,11)],w[5]);d.point((6,11),p[4])
    store("dairy_can",im)

def can(full):
    parts=[box((4,0,4),(12,9,12),"dairy_can"),box((5,9,5),(11,12,11),"dairy_tin"),
           box((4,12,4),(12,13,12),"dairy_brass",top="dairy_tin"),
           box((5,12.5,5),(11,13.1,11),"cream" if full else "night")]
    for x in (2,12):
        parts.extend([box((x,6,7),(x+2,7,9),"dairy_brass"),box((x,10,7),(x+2,11,9),"dairy_brass"),
                      box((x if x==2 else x+1,7,7),(x+1 if x==2 else x+2,10,9),"dairy_brass")])
    if full:
        # A wax seal and ribbon distinguish full cans even when seen side-on.
        parts.extend([box((7,7,3),(9,12,4),"iris"),box((7,11,3),(9,12,7),"iris"),
                      box((7,8,2.75),(9,10,3),"gold")])
    return parts

def parcel():
    return [box((2,0,3),(14,1,13),"oak"),box((3,1,4),(13,6,12),"dairy_cloth"),
            box((4,6,5),(12,7,11),"dairy_cloth"),box((7,7,7),(9,8,9),"dairy_brass"),
            box((5,8,7),(8,9,9),"ivory"),box((9,8,7),(11,10,9),"ivory")]

def jars():
    for key,full in [("moon_milk_can",False),("filled_moon_milk_can",True)]:
        model(key,can(full),"dairy_can")
    model("milkglass_culture",[box((4,0,4),(12,1,12),"dairy_tin"),
        box((4,1,4),(12,8,12),"dairy_glass",full=("north","east","south","west","up")),
        box((4.5,1,4.5),(11.5,6,11.5),"dairy_culture"),box((5,8,5),(11,9,11),"dairy_brass"),
        box((5,9,5),(11,10,11),"oak")],"dairy_culture")
    model("drained_moon_curds",parcel(),"dairy_cloth")

def clover():
    p=P["herb"];w=P["ivory"];ice=P["ice"]
    for age in range(4):
        im=Image.new("RGBA",(16,16));d=ImageDraw.Draw(im)
        for x,y in [(4,9),(8,6),(11,10)]:
            y=min(14,y+6-age*2)
            d.line((8,15,x,y),p[2]);d.line((8,15,x+1,y),p[4])
            for u,v in [(x-2,y),(x+1,y),(x,y-2)]:
                d.rectangle((u,v,u+1,v+1),p[3]);d.point((u,v),ice[4]);d.point((u+1,v),p[5])
            if age==3:
                d.rectangle((x-1,y-3,x+1,y-1),w[5]);d.point((x,y-2),P["gold"][4]);d.point((x+1,y-1),ice[3])
        leaf="clover_spray_"+str(age);store(leaf,im)
        parts=[box((0,0,0),(16,4,16),"milkglass_tile",top="oak"),box((0,4,0),(16,5,16),"dairy_brass",top="oak"),
               box((1,5,1),(15,15,15),"dairy_glass",full=("north","east","south","west","up"))]
        for z in (4,8,12):
            # Thin, two-sided cutouts. Texture carries stems and flowers.
            parts.append(box((1.5,5,z),(14.5,14,z+.02),leaf,full=("north","south"),skip=("up","down","east","west")))
        for x in (4,11):
            parts.append(box((x,5,2),(x+.02,14,14),leaf,full=("east","west"),skip=("up","down","north","south")))
        model("silver_clover_bed_"+str(age),parts,"milkglass_tile")
    im.save(A/"textures/item/silver_clover.png")

def machines():
    wood="dairy_beam";g="dairy_brass";tin="dairy_tin"
    for i in range(6):
        parts=[box((0,0,0),(16,3,16),"milkglass_tile"),box((1,3,1),(15,4,15),g),
               box((1,4,1),(15,13,15),"dairy_glass",full=("north","east","south","west")),
               box((1,13,1),(15,14,15),g,top=wood),box((6,14,7),(10,15,9),tin),
               box((7,2,0),(9,5,2),tin),box((6,4,0),(10,5,1),g)]
        for x in (1,14):
            for z in (1,14):parts.append(box((x,4,z),(x+1,13,z+1),tin))
        if i:
            mat=["","dairy_culture","cream","dairy_culture","moon_cut_cream","dairy_cloth"][i]
            parts.append(box((1.8,4,1.8),(14.2,[4,6,11,11,9,8][i],14.2),mat))
            if i in (3,4):
                for x,z,h in [(4,7,1),(9,4,2),(10,9,1),(6,11,1)]:
                    y=11 if i==3 else 9
                    parts.append(box((x,y,z),(x+2,y+h,z+2),"cream"))
        model("milkglass_vat_"+str(i),parts,"milkglass_tile")

    for i in range(4):
        y=[10,10,7,10][i]
        parts=[box((0,0,0),(16,3,16),wood),box((1,3,2),(15,4,14),"oak"),
            box((1,12,5),(15,14,11),wood),box((7,y+1,7),(9,15,9),tin),
            box((4,15,7),(12,16,9),g),box((3,y,3),(13,y+1,13),wood)]
        for x in (1,13):
            parts.extend([box((x,4,6),(x+2,12,10),wood),box((x,11,5),(x+2,12,11),g)])
        if i:parts.append(box((4,4,4),(12,8 if i==1 else 7,12),"dairy_cloth" if i<3 else "moon_rind_0",top="dairy_cloth" if i<3 else "moon_top_0"))
        model("lunar_cheese_press_"+str(i),parts,wood)



def plush():
    w=P["ivory"];n=P["night"];b=P["blue"];g=P["gold"]
    im=Image.new("RGB",(16,16),w[4]);d=ImageDraw.Draw(im)
    bitmap(d,["443554455443","344554455443","334445544433","432344443234","4W14444441W4",
              "4B14444441B4","4PP344443PP4","444445544444","344444444443","233444444332"],
           {str(i):v for i,v in enumerate(w)}|{"1":n[0],"W":w[6],"B":b[4],"P":"#dd908c"},2,3)
    store("calf_face",im)
    im,d=tile("plush","ivory",4)
    for x in range(1,16,3):d.line((x,8,x+1,8),w[2]);d.point((x,9),w[6])
    store("calf_stitch",im)
    im,d=tile("nose","milk",3)
    d.rectangle((6,8,9,10),"#d58c89")
    for x in (6,9):d.point((x,9),n[1])
    store("calf_nose",im)
    head=box((3,4,2),(13,12,9),"calf_stitch",sides={"north":"calf_face"})
    head["faces"]["north"]["uv"]=[2,3,14,13]
    nose=box((6,5,.5),(10,8,2),"calf_nose")
    nose["faces"]["north"]["uv"]=[6,8,10,11]
    parts=[head,nose,box((4,2,7),(12,9,15),"calf_stitch"),box((4,2,6),(12,5,9),"blue"),
           box((7,2,5),(9,4,6),"gold")]
    for x in (3,10):
        for z in (4,8,12):
            parts.append(box((x,0,z),(x+3,3,z+3),"night",top="ivory"))
    for x in (1,13):parts.append(box((x,8,4),(x+2,10,6),"milk"))
    for x in (4,11):parts.append(box((x,12,4),(x+1,13,5),"gold"))
    model("moon_calf_plush",parts,"calf_stitch")
    icon=Image.new("RGBA",(16,16));d=ImageDraw.Draw(icon)
    bitmap(d,["...GG......GG...","..GWWWWWWWWWWG..","PPWWWWWWWWWWWWPP",".PWWNWFFFFWNWWP.",
              "...WBNWWWWNBW...","...WWWPWWPWWW...","...WWPNPPNPWW...","HHHHHHHHHHHHHHHH",
              "HOOOHOOOOOOHOOOH","HOOOHOOYYOOHOOOH","HOOOHOOOOOOHOOOH",".HHHHHHHHHHHHHH.",
              "..HOHOOOOOOHOH..","..HHHHHHHHHHHH.."],
           dict(G=g[4],W=w[5],P="#d58c89",N=n[0],B=b[4],F=w[4],H=P["oak"][1],O=P["oak"][4],Y=g[5]),0,1)
    icon.save(A/"textures/item/moon_calf_carrier.png")
    egg=Image.new("RGBA",(16,16));d=ImageDraw.Draw(egg)
    d.polygon([(6,1),(9,1),(13,7),(13,12),(11,14),(4,14),(2,12),(2,7)],w[4],n[1])
    for x,y in [(5,5),(9,3),(10,8),(4,11),(8,12)]:
        d.rectangle((x,y,x+1,y+1),b[3]);d.point((x,y),b[4])
    d.line((3,7,6,9,9,9,12,7),P["ice"][2]);d.rectangle((7,9,8,10),g[4])
    egg.save(A/"textures/item/moon_cow_spawn_egg.png")

def generate():
    surfaces();cheese();jars();clover();machines();plush()
