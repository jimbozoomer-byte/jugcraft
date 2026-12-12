"""Shipwrights' sailcloth, working fittings and two vessel liveries. OpenAI Codex (GPT-6)."""
from PIL import Image, ImageDraw
from bellwater_art import model, part
from drift_art import GREEN, GLOW, ICE, IRON, ROCK, ROOT, SHELL
from martian_art import store
from wayfarer import A, J, M, save


def livery(name, primary, second, stripe):
    panel=Image.new("RGB",(16,16),primary[3])
    draw=ImageDraw.Draw(panel)
    draw.rectangle((0,0,15,15),outline=primary[1])
    draw.line((1,1,14,1),fill=primary[5])
    draw.line((1,2,1,13),fill=primary[4])
    for x,y,w in [(2,4,3),(9,3,3),(12,11,2),(3,12,3),(6,14,2)]:
        draw.line((x,y,x+w-1,y),fill=primary[2])
        draw.point((x+w,y-1),fill=primary[4])
    # A hull's stripe joins across plates. Each ship has its own maker's mark.
    for x in range(16):
        y=stripe[x]
        draw.line((x,y,x,y+2),fill=second[4])
        draw.point((x,y),fill=second[6])
        draw.point((x,y+3),fill=primary[1])
    for x,y in [(2,2),(13,2),(2,13),(13,13)]:
        draw.point((x,y+1),fill=primary[1]);draw.point((x,y),fill=SHELL[5])
    store(name,panel)
    cap=panel.copy();draw=ImageDraw.Draw(cap)
    draw.rectangle((3,3,12,12),fill=primary[3],outline=primary[2])
    for y in (5,8,11):draw.line((5,y,10,y),fill=primary[4])
    store(name+"_cap",cap)
    save(A/f"models/block/{name}.json",dict(parent=M+"block/cube_bottom_top",
         textures=dict(side=J+"block/"+name,top=J+"block/"+name+"_cap",bottom=J+"block/"+name+"_cap")))


def materials():
    livery("crab_cutter_hull",GREEN,SHELL,(6,6,6,7,8,8,8,7,6,5,5,5,6,6,6,6))
    livery("ice_hauler_hull",ICE,ROOT,(6,6,6,6,6,5,4,3,3,4,5,6,6,6,6,6))
    canvas=Image.new("RGB",(16,16),GREEN[4]);draw=ImageDraw.Draw(canvas)
    for y in range(16):
        for x in range(16):
            # Closely woven vertical threads with a backed seam and a cream selvedge.
            pal=SHELL if x<3 or x==12 else GREEN
            col=3+(x%4 in (1,2))+(x%4==1 and y%4!=0)-(y%5==2 and x%3!=1)
            draw.point((x,y),fill=pal[col])
    for y in (2,7,12):
        draw.line((14,y,15,y+1),fill=SHELL[6]);draw.point((13,y),fill=GREEN[1])
    store("harbor_sail_weave",canvas)
    cord=Image.new("RGB",(16,16),SHELL[2]);draw=ImageDraw.Draw(cord)
    for y in range(16):
        for x in range(16):
            k=(x-y//2)%5
            draw.point((x,y),fill=SHELL[(1,3,5,5,3)[k]] if (x+y//4)%9 else IRON[3])
    store("drift_line_braid",cord)
    wood=Image.new("RGB",(16,16),SHELL[3]);draw=ImageDraw.Draw(wood)
    for y in (0,7,14):
        draw.line((0,y,15,y),fill=SHELL[1]);draw.line((1,y+1,13,y+1),fill=SHELL[5])
    for x,y in ((1,3),(7,4),(3,9),(10,12)):
        draw.line([(x,y),(x+3,y),(min(15,x+5),y-1)],fill=SHELL[4])
    store("drift_laminated_shell",wood)
    panel=Image.open(A/"textures/block/ice_hauler_hull.png").convert("RGB");draw=ImageDraw.Draw(panel)
    draw.rectangle((2,3,13,12),fill=SHELL[3],outline=SHELL[6])
    draw.line([(4,8),(6,6),(8,8),(10,5),(12,7)],fill=ICE[7],width=2)
    draw.line((4,10,10,10),fill=SHELL[1]);draw.point((12,10),fill=SHELL[7])
    store("hauler_builders_plate",panel)
    save(A/"models/block/hauler_builders_plate.json",dict(parent=M+"block/cube_bottom_top",
         textures=dict(side=J+"block/hauler_builders_plate",top=J+"block/ice_hauler_hull_cap",bottom=J+"block/ice_hauler_hull_cap")))


def fittings():
    rope="drift_line_braid";wood="drift_laminated_shell";iron="salvager_walkplate"
    model("braided_towline",[part([6.5,0,6.5],[9.5,16,9.5],rope)],rope)
    model("harbor_sailcloth",[part([0,13,0],[16,15,16],"harbor_sail_weave"),
                              part([0,12,0],[2,14,16],"harbor_sail_weave")],"harbor_sail_weave")
    parts=[part([1,0,2],[15,2,14],wood),part([1,2,5],[4,10,11],iron),part([12,2,5],[15,10,11],iron),
           part([4,5,4],[12,11,12],rope),part([4,4,6],[12,12,10],rope)]
    for x in (3,11):
        parts+= [part([x,4,3],[x+2,12,13],wood),part([x,3,5],[x+2,13,11],wood)]
    parts += [part([13,8,7],[15,10,15],iron),part([12,7,13],[16,10,15],wood)]
    model("tether_windlass",parts,wood)
    parts=[]
    for x in (1.5,12.5):
        for z in (2,10):parts.append(part([x,0,z],[x+2,10,z+2],wood))
        parts.append(part([x,2.5,2],[x+2,4,12],wood))
    parts+= [part([0,9,0],[16,11,14],wood),part([1,11,1],[8,12,12],"crab_cutter_hull"),
             part([1,12,1],[2,14,12],wood),part([7,12,1],[8,14,12],wood),
             part([2,12,1],[7,14,2],wood),part([2,12,11],[7,14,12],wood),
             part([2.5,12,3],[5.5,14,6],"harbor_shell_shingles"),part([4,12,7],[7,13.5,10],"harbor_shell_shingles"),
             part([10,11,2],[14,12,9],"drift_pastry"),part([11,12,3],[15,12.5,8],"ice_hauler_hull_cap")]
    model("shell_sorting_table",parts,wood)
    for name,pal in (("crab_cutter_pattern",GREEN),("ice_hauler_pattern",ICE)):
        im=Image.new("RGBA",(16,16));d=ImageDraw.Draw(im)
        d.polygon([(2,3),(10,1),(13,3),(13,8),(15,10),(14,13),(5,15),(3,12)],fill=SHELL[5],outline=SHELL[1])
        d.line([(3,4),(10,2),(12,3)],fill=SHELL[7])
        d.polygon([(4,7),(10,5),(12,7),(9,10),(5,10)],fill=pal[3])
        d.line([(5,8),(8,6),(10,7)],fill=pal[6])
        d.polygon([(4,12),(13,10),(15,11),(14,13),(6,15),(4,14)],fill=SHELL[3],outline=SHELL[1])
        d.line([(6,13),(13,11)],fill=SHELL[6])
        store(name,im,"item")


def generate():
    materials()
    fittings()
