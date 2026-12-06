"""The red needle follows the vanilla lodestone angle. Frame 16 points straight ahead."""
from asset_png import save_rgba
from math import sin,cos,tau
from PIL import Image,ImageDraw


def dial(index):
    im=Image.new("RGBA",(16,16))
    d=ImageDraw.Draw(im)
    d.rectangle((6,0,9,3),fill="#392038")
    d.line((7,0,8,0),fill="#ffdc81")
    d.line((6,1,6,2),fill="#d29a48")
    d.line((9,1,9,2),fill="#d29a48")
    for r,color in ((7,"#21132a"),(6,"#edb652"),(5,"#20263e")):
        d.ellipse((7-r,8-r,8+r,9+r),fill=color)
    for x,y in ((7,3),(8,3),(13,8),(13,9),(7,14),(8,14),(2,8),(2,9)):
        d.point((x,y),fill="#fff0b7")
    if index is None:
        # Forked trail until there is a destination.
        d.line((5,7,7,9,10,6),fill="#79ffe5",width=2)
        d.line((7,9,7,12),fill="#ffdf8b",width=2)
    else:
        a=tau*(index-16)/32
        def point(x,y):
            return round(7.5+cos(a)*x+sin(a)*y),round(8.5+sin(a)*x-cos(a)*y)
        for sign,color in ((1,"#ff3041"),(-1,"#5be5db")):
            d.polygon([point(-1,0),point(0,5*sign),point(1,0)],fill=color)
            d.line((point(0,sign),point(0,5*sign)),fill=color)
            d.point(point(0,2*sign),fill="#ff9585" if sign==1 else "#ddffff")
        d.rectangle((7,8,8,9),fill="#ffe073")
    return im


def generate(write,assets,key):
    def frame(i):
        name=key if i is None else key+"_"+str(i).zfill(2)
        save_rgba(dial(i), assets/f"textures/item/{name}.png")
        model="jugcraft:item/"+name
        write(assets/f"models/item/{name}.json",{"parent":"minecraft:item/generated","textures":{"layer0":model}})
        return {"type":"minecraft:model","model":model}
    empty=frame(None)
    frames=[frame(i) for i in range(32)]
    dispatch={"type":"minecraft:range_dispatch","property":"minecraft:compass","target":"lodestone","wobble":True,
              # A lodestone angle of zero means straight ahead. Wrap the last half-step.
              "fallback":frames[16],"entries":[{"threshold":max(0,(i-.5)/32),"model":frames[(i+16)%32]}
                                                for i in range(33)]}
    write(assets/f"items/{key}.json",{"model":{"type":"minecraft:condition","property":"minecraft:has_component",
          "component":"minecraft:lodestone_tracker","on_true":dispatch,"on_false":empty}})
