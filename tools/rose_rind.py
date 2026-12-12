"""Rose Rind. Original pixel work by OpenAI Codex (GPT-6).
Cream follows the owner's sweet_berry_cheesecake_inner.png. The pink crystals
use the Water Stair palette. A cream crescent rises over a stepped salt pan.
"""
from copy import deepcopy
from PIL import Image
from canal_art import box,paint
from martian_art import colors,store
from milkglass_porch import BLUE,CORD,MILK,model,turn
from menu_meal_models import plate
from river_work_art import PINK


def maps():
    # Read the brass stamp as one picture across the four portions. The
    # pattern in the dish below is a second moon, visible after serving.
    stamp=[
        "....344543....",
        "..4546656654..",
        ".545533344554.",
        ".453222222354.",
        "45322776222354",
        "45227622225254",
        "35227622222253",
        "45227662226254",
        "45322777762254",
        "54322255522345",
        ".453266662354.",
        ".545422224554.",
        "..4566556645..",
        "....345543....",
    ]
    top=Image.new("RGB",(16,16),PINK[2])
    paint(top,1,1," ".join(stamp),PINK)
    # Pressed wax, salt facets, and the fine dark edge below the cap.
    side=Image.new("RGB",(16,16),PINK[2])
    paint(side,0,0," ".join([
        "5654445445654445","4343334333433443","3232223322323322",
        "2232232223222232","2122122221222122","1111101111101111",
    ]),PINK)
    for x,y in [(2,2),(7,1),(10,3),(14,2)]:
        paint(side,x,y,"6. 45",PINK)
    # Broken curd and tiny ochre pockets. The newly exposed cut has a thin
    # coral seam under the rind and a warmer shadow against the board.
    cut=Image.new("RGB",(16,16),MILK[5])
    paint(cut,0,0,"4344554434435543",PINK)
    paint(cut,0,1," ".join([
        "5676765656676655","6246562754267256","6757665675776756",
        "5642563263654276","3447547547347543",
    ]),MILK)
    paint(cut,0,6,"2223232223222232",PINK)
    board=Image.new("RGB",(16,16),BLUE[1])
    paint(board,0,0," ".join([
        "..456655556654..",".53222222222235.","4325665665665234","5252233333322525",
        "6262344444432626","5253445555443525","5263456622543625","6253456222543526",
        "5253456226543525","5263455665543625","5253445555443525","6262344444432626",
        "5252233333322525","4325665665665234",".53222222222235.","..456655556654..",
    ]),BLUE)
    for x,z in [(3,3),(11,3),(3,11),(11,11)]:
        paint(board,x,z,"45 63",CORD)
    paint(side,0,8,"5456645545466455 2132321221323212",CORD)
    for name,im in [("stamp",top),("rind",side),("curd",cut),("dish",board)]:
        store("porch_rose_"+name,im)


def board():
    # A shallow enamel board with clipped corners and a rolled brass edge.
    return [box([x,0,z],[u,1,v],("rose_rind",0,8),("rose_dish",x,z))
            for x,z,u,v in [(0,2,16,14),(2,0,14,2),(2,14,14,16)]]


def quarter(n):
    # Each quarter has a wide middle and a stepped shoulder. Sample the
    # same continuous cap across the cuts. Only the radial faces show curd.
    sx,sz=[(-1,-1),(1,-1),(1,1),(-1,1)][n]
    out=[]
    for a,b,c,d in [(0,0,6,3),(0,3,5,5),(0,5,3,6)]:
        x,u=sorted([8+sx*a,8+sx*c])
        z,v=sorted([8+sz*b,8+sz*d])
        e=box([x,1,z],[u,7,v],("rose_rind",0,0),("rose_stamp",x,z))
        for face,offset,width,radial in [
            ("west",z,v-z,x==8),("east",16-v,v-z,u==8),
            ("north",16-u,u-x,z==8),("south",x,u-x,v==8),
        ]:
            e["faces"][face]=dict(texture="#rose_curd" if radial else "#rose_rind",
                                  uv=[offset,0,offset+width,7 if radial else 6])
        out.append(e)
    return out


def generate():
    maps()
    parts=board()
    for n in range(4):
        parts.extend(quarter(n))
        # Keep the original faces intact when finishing each serving state.
        model("rose_rind_wheel_"+str(n+1),deepcopy(parts),"rose_rind")

    # Turn a cut quarter on its plate. Two crumbles rest against the tip.
    parts=plate()
    for e in quarter(2):
        for key in ("from","to"):
            x,y,z=e[key]
            e[key]=[x-2.55,1.5+(y-1)*.82,z-2.6]
        parts.append(turn(e,"y",-22.5,[8,0,8]))
    parts.append(turn(box([4.8,1.5,8.2],[5.9,2.45,9.4],("rose_curd",3,2)), "y",15,[5.35,2,8.8]))
    parts.append(box([5.8,1.5,9.8],[6.45,2.1,10.4],("rose_curd",5,1)))
    model("rose_rind_wedge",parts)
