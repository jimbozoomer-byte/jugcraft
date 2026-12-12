"""A glassworker's lunch on a woven solar disc. OpenAI Codex (GPT-6)."""
from PIL import Image
import lunar_groves as kit
from wayfarer import D, J, M, save, discovery
from canal_art import box, paint, icon
from martian_art import colors, store
from mirror_beetle import model

MAT="glazier_date_mat"
SLICE="glazier_date_square"
RUSH=colors("212134 153e48 216467 309182 8cc7a3 dd9847 f5cc73 fff0bb")
BAKE=colors("391934 672437 9d3830 b05625 ce792c e89e3a f8c362 fff3ad")


def generate():
    # The same four rays appear on the crusts and in the work uncovered
    # under them. A dark thread binds the folded ends of the reed mat.
    cloth=Image.new("RGBA",(16,16))
    half=["65566577655665","51322355322315","53145533554135","62362444426326",
          "62524566542526","53346377364335","75346755764357"]
    paint(cloth,0,0," ".join(half+half[::-1]+["15232155512351","01212133312120"]),RUSH)
    store(MAT,cloth)
    cake=Image.new("RGBA",(16,16))
    # The center pixel is in shadow beneath the date. Break up the cut
    # with sticky purple pockets, two glints of syrup and toasted crumbs.
    paint(cake,0,0,"66564 64235 52124 53234 45443 65546 01201 34353",BAKE)
    paint(cake,6,0,"46565 53234 42125 53234 44354 65465 10120 43453",BAKE)
    paint(cake,0,9,"43434 34343 43434 34343 43434",BAKE)
    paint(cake,7,9,"726 212 615 152 201 111",BAKE)
    # A half-pixel lip of upper crust shadows a deeper, slightly inset
    # fruit layer. Keep the original serving footprint and height.
    paint(cake,0,14,"10201 01210",BAKE)
    paint(cake,6,14,"20101 10210",BAKE)
    store(SLICE,cake)
    parts=[box((1,0,1),(15,1,15),("r",0,14),("r",0,0))]
    variants={}
    shaded=cloth.copy()
    for i,(x,z) in enumerate([(2,2),(8,8),(2,8),(8,2)],1):
        u=(i%2)*6
        parts.extend([
            box((x,1,z),(x+5,1.8,z+5),("b",u,7),("b",0,9)),
            box((x+.1,1.8,z+.1),(x+4.9,3.1,z+4.9),("b",u,14),("b",u,0)),
            box((x,3.1,z),(x+5,4,z+5),("b",u,5),("b",u,0))])
        # Cast a short warm contact shadow only under portions still on
        # the mat. The uncovered woven sun stays bright as people serve.
        for j in range(z-1,z+5):
            for k in range(x-1,x+5):
                if j==z+4 or k==x+4:
                    rr,gg,bb,_=shaded.getpixel((k,j))
                    shaded.putpixel((k,j),(int(rr*.53),int(gg*.44),int(bb*.52),255))
        # A split, sticky date and two toasted kernels catch the light.
        parts.append(box((x+1,4,z+1),(x+4,5,z+4),("b",7,12),("b",7,9)))
        name=MAT if i==4 else MAT+"_"+str(i)
        store(name+"_weave",shaded)
        parts[0]["faces"]["up"]["texture"]="#weave"
        model(name,dict(r=MAT,b=SLICE,weave=name+"_weave"),parts,1.0)
        variants["squares="+str(i)]=kit.ref(name)
    kit.state(MAT,variants)
    kit.item(MAT)
    kit.item(SLICE,flat=True,standalone=True)
    icon(SLICE,[
        "................",".......00.......",".....006500.....","...0065776500...",
        ".00576012057640.",".45670176210750.",".36501711260760.",".12570126107520.",
        ".01357600576110.",".10013657520120.",".03100154010230.",".0435200113530.",
        "...002343300...",".....00200.....",".......0........","................"],
        dict(zip("01234567",BAKE)))
    def count(n):
        return dict(type=M+"set_count",count=n)
    kit.loot(MAT,*[kit.drop(SLICE,dict(type=M+"match_block",blocks=J+MAT,state=dict(squares=str(n))),count(n))
                   for n in range(1,5)])
    for name,ingredients in [(MAT,["wind_date","wind_date","reed_grain","helix_fig"]),(MAT+"_refill",[SLICE]*4)]:
        save(D/f"recipe/{name}.json",dict(type=M+"crafting_shapeless",category="misc",
             ingredients=[J+k for k in ingredients],result=dict(id=J+MAT,count=1)))
    discovery("wind_date",MAT)
    save(D/f"advancement/recipes/wayfarer/{SLICE}.json",dict(parent=M+"recipes/root",
         criteria=dict(sample=dict(trigger=M+"inventory_changed",conditions=dict(items=[dict(items=J+SLICE)]))),
         rewards=dict(recipes=[J+MAT+"_refill"])))
    return {"block.jugcraft."+MAT:"Glazier's Date Mat","item.jugcraft."+SLICE:"Glazier's Date Square"}
