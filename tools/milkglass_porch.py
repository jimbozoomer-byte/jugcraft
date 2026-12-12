"""Pearwood dairy porch, linen and breakfast. Original maps by OpenAI Codex (GPT-6)."""
from PIL import Image, ImageDraw
from canal_art import box,paint
from martian_art import colors,store
from menu_meal_models import plate
from wayfarer import A,save

# Bread and amber from the owner's cornbread.png and honey_cookie.png.
# Cream follows sweet_berry_cheesecake_inner.png. Blush, rind and nectar
# follow Jugcraft's moon_pear.png and silver_comb.png at the orchard.
LINEN=colors("282948 414066 606183 858a9f acaeb5 cbc8c3 e2dfcf f4ecd7")
BLUE=colors("182348 24446a 326587 448698 6eafad 99d2bc cbdfbc f2edce")
CORD=colors("45273b 734039 995432 bc7c46 dba54d f0c466 ffdf8a fff3bd")
MILK=colors("755565 947680 b9978b d7baa2 e4cfb1 ebdcc5 f6e8cb fdf4d8")
BREAD=colors("5d2c14 824a00 a25c00 ad6918 d47900 ec9718 ffca38 f8e265")
PEAR=colors("653753 986080 c97887 f19a89 ffb786 ffda9a fff1c6 fffff4")
HONEY=colors("833937 bc4e39 e87938 f49433 ffba48 ffdb70 fff5b6 fffff7")


def turn(part,axis,angle,pivot):
    part["rotation"]=dict(origin=pivot,axis=axis,angle=angle)
    return part


def model(name,parts,particle=None):
    used={f["texture"][1:] for b in parts for f in b["faces"].values()}
    aliases=dict(plate="meal_glazed_plate_top",plate_side="meal_glazed_side")
    textures={k:"jugcraft:block/"+aliases.get(k,"porch_"+k) for k in sorted(used)}
    textures["particle"]=textures[particle or ("plate" if "plate" in textures else "linen")]
    from model_writer import finish_elements
    finish_elements(parts)
    save(A/f"models/block/{name}.json",dict(parent="minecraft:block/block",textures=textures,elements=parts))


def brand():
    # Cobalt enamel in a timber frame. Two horns catch the same honey
    # yellow as the bell. The pale blaze breaks over one dark eye.
    tile=Image.new("RGB",(16,16),BLUE[1])
    paint(tile,0,0," ".join([
        "6666666666666665","6101111111111013","6171111111111713","6117111111117113",
        "6111111111111113","6111111111111113","6111111111111113","6111111111111113",
        "6111111111111113","6111111111111113","6111111111111113","6111111111111113",
        "6111111111111113","6171111111111713","6111111111111113","3333333333333332"]),BLUE)
    for x in (4,10):paint(tile,x,2,".6 .5 54",CORD)
    paint(tile,1,4,"....677776.... 66557777766566 45575677745654 .335456774455. ...707677407.. ...706677507.. ...677777776.. ....555555.... .....3333.....",LINEN)
    paint(tile,4,10,"45555554 43655634 .333333.",PEAR)
    paint(tile,6,13,".54. 4664",CORD)
    for x in (1,14):
        for y in (1,14):tile.putpixel((x,y),CORD[5])
    store("porch_calf",tile)
    save(A/"models/block/milkglass_calf_tile.json",
         dict(parent="minecraft:block/cube_column",textures=dict(side="jugcraft:block/porch_calf",
              end="jugcraft:block/porch_calf")))


def linen():
    # Draw long folds into one draped sheet. Double woven stripes run
    # across the creases, with a single bright broken thread on the hem.
    cloth=Image.new("RGB",(16,16))
    for y in range(16):
        for x in range(16):
            u=x+int((y-7)*(x-6)/51)
            n=[5,6,5,3,4,6,5,4,2,4,6,5,3,4,5,4][u%16]
            if y<2:n-=2
            if y==2:n+=1
            dye=BLUE if y in (10,12,13) else LINEN
            cloth.putpixel((x,y),dye[max(0,min(7,n))])
    paint(cloth,0,14,"5654565645455654 3233323332332332",LINEN)
    store("porch_linen",cloth)
    tie=Image.new("RGB",(16,16))
    for y in range(16):
        for x in range(16):
            tie.putpixel((x,y),CORD[[5,6,3,4,2][(x+y*2)%5] if y<3 else 2])
    store("porch_twine",tie)
    for stage in range(1,4):
        # Blue whey retreats up from the bottom of the cloth. When the
        # curd sets, the dairy's gold double hem shows on every side.
        face=Image.new("RGB",(16,16),LINEN[3])
        rows=["1234532342","2345643452","2456744563","3566765563","4655766553",
              "5656676543","5656656543","4545555442","3434434332","2323323221"]
        for y,row in enumerate(rows):
            for x,v in enumerate(row):
                wet=y>=[0,4,7,12][stage]+[0,1,1,0,-1,0,1,0,0,-1][x]
                n=int(v)
                dye=BLUE if wet else LINEN
                if wet:n=max(1,n-2)
                if y in (5,7):
                    dye=CORD if stage==3 else BLUE
                    n=min(7,n+1) if stage==3 else max(1,n-2)
                face.putpixel((x,y),dye[n])
        if stage<3:paint(face,2,7,"6....5 .5..6. ....7.",BLUE)
        else:paint(face,3,1,".66. 6776 .66.",CORD)
        store(f"porch_fold_{stage}",face)
    edge=("linen",0,0)
    rope=("twine",0,0)
    loop=[box([6,15,7],[10,16,9],rope),box([7,12,7],[9,15,9],rope)]
    drape=[box([2,1,7],[14,13,9],("linen",0,4),edge),box([1,13,7],[15,14,9],rope)]
    for x,angle in [(3,-22.5),(13,22.5)]:
        drape.append(turn(box([x-1,1,6.5],[x+1,13,8.5],("linen",4,4),edge),"y",angle,[x,7,8]))
    drape.append(box([6,12,6.5],[10,14,9.5],edge))
    model("milkglass_cheesecloth_0",loop+drape)
    for stage in range(1,4):
        k=f"fold_{stage}"
        # Crop one continuous piece of linen for the central belly and
        # the two narrow returns. Keep both stripes as the bundle shrinks.
        h=1+(stage-1)*.5
        def patch(lo,hi,u,v,w,d):
            part=box(lo,hi,edge)
            for f in ("north","south","east","west"):
                part["faces"][f]=dict(texture="#"+k,uv=[u,v,u+w,v+d])
            return part
        bag=[box([6.5,9,6.5],[9.5,12.5,9.5],("linen",1,1)),
             box([5.8,10.1,5.8],[10.2,12,10.2],rope),
             turn(box([9,9,7],[12,11,8],rope),"z",-22.5,[9,10,7]),
             patch([5,h,5],[11,h+1,11],2,9,6,1),
             patch([4,h+1,4],[12,7.5,12],1,3,8,6)]
        for start in (3,12):
            bag.extend([patch([start,h+1.4,5],[start+1,7,11],2,3,6,6),
                        patch([5,h+1.4,start],[11,7,start+1],2,3,6,6)])
        bag.append(patch([5,7.5,5],[11,9,11],2,1,6,2))
        for sign in (-1,1):
            cx=8+sign
            bag.append(turn(patch([cx-1.15,7.3,6],[cx+1.15,10.6,10],4+sign*2,0,3,3),
                            "z",sign*22.5,[cx,10,8]))
        model("milkglass_cheesecloth_"+str(stage),loop+bag)


def food():
    # Keep each topping on its own UV island. A shared projected texture
    # would stamp the pear skin onto the cheese underneath it.
    side=Image.new("RGB",(16,16),MILK[2])
    for y,(palette,row) in enumerate([
        (MILK,"6756564556544765"),(MILK,"4435443324433434"),
        (MILK,"3233322323322322"),(BREAD,"5454654545654455"),
        (BREAD,"3221322121322212"),(PEAR,"5556555655565556"),
        (PEAR,"2332233223322332"),(HONEY,"4655446544654465"),
        (HONEY,"3432234322332233"),(CORD,"6775667566756675"),
        (CORD,"2433243324332433")]):
        paint(side,0,y,row,palette)
    store("porch_breakfast_side",side)
    for toast in (False,True):
        name="honey_pear_toast" if toast else "milkglass_cloud_cheese"
        im=Image.new("RGB",(16,16),MILK[2])
        parts=plate()
        def piece(lo,hi,uv,row,depth=1,angle=0,axis="y"):
            part=box(lo,hi,("breakfast_side",0,row))
            for f in ("up","down"):part["faces"][f]=dict(texture="#"+name,uv=uv)
            for f in ("east","west","north","south"):part["faces"][f]["uv"][3]=row+depth
            if angle:turn(part,axis,angle,[(l+h)/2 for l,h in zip(lo,hi)])
            parts.append(part)
        if toast:
            # A single thick, toasted heel with two rounded shoulders.
            # Leave crust visible all around the irregular spread.
            paint(im,0,0,"234544432 455554654 556454545 465555654 453565554 455445645 355565543 232443232",BREAD)
            paint(im,0,9,"4565564 5675655 6567656 5656654 4566543 3444433",MILK)
            # Three slices share a narrow blush rind and a brighter cut.
            paint(im,10,0,"356654 456665 234432",PEAR)
            paint(im,10,3,"455654 566565 123332",PEAR)
            paint(im,10,7,"4556 5674 3443",HONEY)
            paint(im,10,11,"2353 4565",BLUE)
            piece([4,1.5,4],[12,3.35,12],[0,0,9,8],3,2)
            piece([3.5,1.5,4.6],[4,3.35,7.2],[0,1,1,4],3,2)
            piece([12,1.5,4.6],[12.5,3.35,7.2],[8,1,9,4],3,2)
            piece([4.7,3.35,5],[11.3,3.95,11],[0,9,7,15],0,2)
            piece([4.15,3.35,6],[4.7,3.8,8.5],[0,10,1,13],0)
            for i,(x,z,angle) in enumerate([(7.5,6,-22.5),(8.45,7.85,0),(8.05,9.55,22.5)]):
                y=3.86+i*.13
                v=(i%2)*3
                piece([x-2.85,y,z-.98],[x+2.85,y+.83,z+.98],[10,v,16,v+3],5,2,angle)
            # A bent ribbon of honey crosses the fruit and pools at the crust.
            glaze=[10,7,14,10]
            for lo,hi,angle in [([7.8,4.7,5.4],[8.55,5,7.6],-22.5),
                                ([7.25,4.8,7.2],[8.3,5.1,8.9],22.5),
                                ([7.9,4.93,8.4],[8.6,5.25,10.5],-22.5),
                                ([8.25,3.95,10.28],[8.95,5.1,10.85],0),
                                ([8.2,3.34,10.8],[9.15,4.18,12.1],0),
                                ([8.4,2.4,12],[9,3.6,12.24],0)]:
                piece(lo,hi,glaze,7,2,angle)
        else:
            # A fresh round turned out of linen. Paint a spiral of soft
            # peaks and a darker scooped hollow facing the little spoon.
            paint(im,0,0,"34555543 45677654 56744565 57467575 56456454 56554324 45554213 34443223",MILK)
            paint(im,9,0,"45554 56765 57554 45433",MILK)
            paint(im,9,5,"455 676 543",MILK)
            paint(im,0,10,"455555543 565444563 344333332",CORD)
            paint(im,0,13,"643323 532123 433223",MILK)
            piece([4,1.5,5],[9.3,4.3,11],[1,1,7,7],0,3)
            piece([4.8,1.5,4.25],[8.5,4.16,5],[1,0,7,1],0,3)
            piece([4.8,1.5,11],[8.5,3.9,11.75],[1,7,7,8],0,3)
            piece([3.35,1.5,5.75],[4,4.1,10.25],[0,1,1,7],0,3)
            piece([9.3,1.5,5.75],[9.95,3.96,8.4],[7,1,8,4],0,3)
            piece([9.3,1.5,8.4],[9.95,2.4,10.25],[0,13,6,16],1,2)
            piece([4.83,4.28,5.55],[8.55,4.98,9.3],[9,0,14,4],0,2,-15)
            piece([5.65,4.93,6.15],[7.66,5.48,7.94],[9,5,12,8],0,1,22.5)
            # Spoon bowl touches the plate. The stem rises toward the rim.
            piece([10.1,1.5,8.45],[12.05,2.05,10.7],[0,10,4,13],9,2)
            piece([10.39,2,8.8],[11.76,2.98,10.42],[9,5,12,8],0,2)
            piece([10.76,2.12,3],[11.39,2.74,8.93],[3,10,9,12],9,2,15,"x")
        store("porch_"+name,im)
        model(name,parts)


def generate():
    brand()
    linen()
    food()
