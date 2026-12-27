"""Milkglass aging bays. Original art by OpenAI Codex (GPT-6).

The top rail carries a three-light enamel strip. The color identifies the batch.
One light means started, two means halfway and three means ready to collect.
"""
from PIL import Image, ImageDraw
from lunaryan import A, J, M, save, box, model, store

KEY = "lunar_aging_rack"
WOOD = ["#331f25","#523135","#734438","#945940","#ad754c","#c88e59","#e4b779","#f2d89b"]
BLUE = ["#111928","#182536","#1d3447","#25475a","#316071","#498599","#7db5b6","#c1eece"]
GOLD = ["#422630","#673731","#8c4a27","#b46c28","#e6a337","#ffce55","#ffed97","#fffde0"]
MILK = ["#664444","#986452","#b9845d","#cb995d","#e3ba71","#f2d587","#ffedaf","#fffadb"]
VEIN = ["#18313a","#23525a","#497674","#79937e","#acb99b","#ddd3a2","#f2e5bd","#fff4c9"]


def paint(name, palette, rows):
    assert len(rows)==16 and all(len(row)==16 for row in rows)
    im = Image.new("RGB",(16,16))
    draw = ImageDraw.Draw(im)
    for y,row in enumerate(rows):
        for x,k in enumerate(row):
            draw.point((x,y),palette[int(k)])
    store(name,im)
    return im


def surfaces():
    # Long cuts of pearwood. The two lips line up across block boundaries.
    beam = paint("affine_beam",WOOD,[
        "6666556667665556","4444555444445544","2212222333222222","5555444445555555",
        "3433444333334443","3332233334433333","2222222222221222","6665556666665566",
        "4444444555544444","3323444444332233","2222221122222222","5555665555555665",
        "4444443433344444","3332233334444333","5555566555555555","2222222233322222"])
    cap=beam.rotate(90)
    d=ImageDraw.Draw(cap)
    for x in (0,14):
        d.rectangle((x,2,x+1,3),fill=WOOD[1])
        d.point((x,2),GOLD[5])
        d.rectangle((x,10,x+1,11),fill=WOOD[2])
        d.line((x,10,x+1,10),GOLD[4])
    store("affine_post",cap)
    paint("affine_back",BLUE,[
        "0000000000000000","1111111111111111","1111111111111111","2121221212212121",
        "2321232123212321","2431243124312431","2431243124312431","2431243124312431",
        "2331243123312431","2431233124312431","2431243124312331","2321232123212321",
        "1211121112111211","1111111111111111","1111111111111111","0000000000000000"])
    for stage in range(10):
        kind=(stage-1)//3
        n=(stage-1)%3+1 if stage else 0
        lamp=[MILK,BLUE,GOLD][kind]
        im=beam.copy()
        d=ImageDraw.Draw(im)
        d.rectangle((3,0,12,2),fill=BLUE[0])
        for j in range(3):
            x=4+3*j
            d.line((x,0,x+1,0),BLUE[3])
            d.point((x,1),lamp[7] if j<n else BLUE[2])
            d.point((x+1,1),lamp[5] if j<n else BLUE[3])
            d.line((x,2,x+1,2),GOLD[3] if n==3 else WOOD[1])
        for x in (2,13):
            d.point((x,1),GOLD[5])
        store("affine_lights_"+str(stage),im)
        if not stage:
            continue
        rind = MILK if n==1 or kind==0 else VEIN if kind==1 else GOLD
        # Compress the shading into the five pixels actually sampled by the wall.
        band=Image.new("RGB",(16,16),rind[3])
        d=ImageDraw.Draw(band)
        for y,k in enumerate([6,5,4,4,2],8):
            d.line((0,y,15,y),rind[k])
        for x in (3,7,12):
            d.line((x,9,x+1,9),rind[6])
        if n>1 and kind==0:
            for x,y in [(3,10),(6,9),(10,10),(12,9)]:
                d.point((x,y),rind[1])
                d.point((x,y+1),rind[6])
        elif n>1 and kind==1:
            for x in (3,8,12):
                d.line([(x,8),(x+1,10),(x,11)],VEIN[1])
                d.point((x+2,10),VEIN[3])
        elif n>1:
            d.line((0,10,15,10),GOLD[2])
            for x in range(1,16,4):
                d.point((x,10),GOLD[6])
        store("affine_rind_"+str(stage),band)


def frame(left, joined):
    wood="affine_post"
    if joined:
        # One slender hanger per seam leaves room to see across the row.
        if not left:
            return [box((0,3,13),(1,13,14),wood)]
        return [box((15,3,13),(16,13,14),wood),box((15,11,1),(16,13,3),wood)]
    x=14 if left else 0
    return [box((x,3,z),(x+2,13,z+2),wood) for z in (1,12)] + [
        box((x,4,3),(x+2,5,12),"affine_beam"),
        box((x,11,3),(x+2,12,12),"affine_beam")]


def bay(stage):
    wood="affine_beam"
    top="milkglass_pear_planks"
    parts=[box((0,0,0),(16,3,16),wood,top=top,bottom=top),
           box((0,13,0),(16,16,16),wood,top=top,bottom=top,
               sides={"north":"affine_lights_"+str(stage)}),
           box((0,3,14),(16,13,15),"affine_back")]
    if stage:
        lid=["moon_top_0","moon_top_1","crater_swiss_top","crater_swiss_top",
             "moon_top_1","eclipse_blue_top","eclipse_blue_top","moon_top_1","moon_top_3","moon_top_3"][stage]
        for x,z,u,v in [(3,4,13,12),(5,2,11,4),(5,12,11,14)]:
            parts.append(box((x,3,z),(u,8,v),"affine_rind_"+str(stage),top=lid,glow=2 if stage in (5,6) else 0))
    if stage and stage%3==0:
        parts.append(box((7,11,1),(9,13,3),"ice",glow=12))
    return parts


def generate():
    surfaces()
    states=[]
    def piece(name,parts,conditions):
        model(name,parts,"affine_beam")
        for j,face in enumerate(("north","east","south","west")):
            states.append(dict(when=dict(facing=face,**conditions),apply=dict(model=J+"block/"+name,y=90*j)))
    for stage in range(10):
        piece(KEY+"_"+str(stage),bay(stage),dict(batch=str(stage)))
    for side in ("left","right"):
        for join in (False,True):
            piece(KEY+"_"+side+("_joint" if join else "_end"),frame(side=="left",join),
                  {"join_"+side:str(join).lower()})
    model(KEY+"_inventory",bay(0)+frame(True,False)+frame(False,False),"affine_beam")
    save(A/"blockstates"/(KEY+".json"),dict(multipart=states))
    save(A/"items"/(KEY+".json"),dict(model=dict(type=M+"model",model=J+"block/"+KEY+"_inventory")))


if __name__=="__main__":
    generate()
