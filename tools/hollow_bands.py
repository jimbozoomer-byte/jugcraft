"""Woven field flags and trophy copies share the same four embroidery patterns."""
from functools import partial
from blush_art import bar as b, disk

# Saved crew ordinals match ElfCrew. Use broad marks that can be read above the trees.
CREWS={
    "runners":("Peppermint Runners","wine","bone","b53543","fff0d8","speed",
               ("..#..",".###.","..#..","..#..",".#.#.")),
    "tins":("Blue Tins","blue","ice","245993","9ee0ff","resistance",
            ("#####","#.#.#","#...#",".#.#.","..#..")),
    "choir":("Ember Choir","honey","coal","da8023","3c211d","healing",
             ("..#..",".#...","..#..",".###.",".###.")),
    "stars":("Plum Stars","violet","pink","784590","ff9bd5","extra hearts",
             ("#...#","..#..",".###.","..#..","#...#")),
}


def standard(key):
    _,cloth,thread,_,_,_,glyph=CREWS[key]
    parts=[*disk(8,0,8,4,.6,"ebony"),*disk(8,.6,8,3.8,.36,"brass"),*disk(8,.96,8,3,.5,"ebony"),
           b(8,1.46,8.8,1,13.12,1,"ebony"),b(8,13.5,8,14,.72,.9,"brass"),
           b(8,14.39,8.8,1.6,1.4,1.6,thread),b(8,5.1,7,10,8.4,.62,cloth),
           b(8,12.6,7,10,.42,.72,"brass"),b(8,5.2,7,10,.42,.72,"brass")]
    for s in (-1,1):
        parts.extend([b(8+s*6.8,13.26,8,1.1,1.22,1.22,thread),b(8+s*3.9,13.4,7.5,1,1,2,cloth),
                      b(8+s*4.8,5.15,7,.39,8.26,.74,"brass"),
                      b(8+s*3.4,3.6,7,3.2,1.5,.6,cloth),b(8+s*3.8,2.7,7,2.4,.9,.6,cloth),
                      b(8+s*4.5,2,7,.65,.7,.6,"brass")])
    # Merge each run of stitches into a single raised strip. Visible from either side.
    import re
    for y,row in enumerate(glyph):
        for m in re.finditer("#+",row):
            parts.append(b(8+(m.start()+m.end()-5)*.58,11.14-y*1.18,7,
                           (m.end()-m.start())*1.16,1.18,.84,thread))
    return parts


FLAGS={k+"_colors":(v[0]+" Standard",partial(standard,k)) for k,v in CREWS.items()}


def accessories(m):
    # Different hat silhouettes among the followers as well as the captain.
    for key in CREWS:
        m.joint(key,"head",(0,0,0))
    def hat(k,x,y,z,w,h,d,mat):
        m.cube(k,(x-w/2,y,z-d/2),(w,h,d),mat)
    for s in (-1,1):
        for i in range(3):
            hat("runners",s*(5+i),-13-i,-4,2,2,2,"sugar")
        hat("tins",s*5,-12,-4,2,5,3,"navy")
        hat("stars",s*6,-17,-3,2,6,2,"brass")
        hat("stars",s*6,-18,-3,3,2,3,"berry")
    hat("tins",0,-14,0,15,2,13,"navy")
    hat("tins",0,-17,-4,3,6,2,"brass")
    hat("choir",0,-16,-2,5,1,5,"brass")
    hat("choir",0,-20,-2,3,4,3,"sugar")
    hat("choir",0,-22,-2,2,2,2,"brass")
    hat("choir",.5,-23,-2,1,1,1,"berry")
    hat("stars",0,-15,-5,12,2,2,"brass")
    hat("stars",0,-16,-6,3,3,2,"berry")


def dress(model,atlas,key,thief):
    from christmas_guard_art import rgb
    _,_,_,coat,trim,_,glyph=CREWS[key]
    out=atlas.copy()
    def dye(mat,hexcode):
        # Preserve the highlight and seam shading baked into each uniform.
        color=bytes.fromhex(hexcode)
        base=rgb(mat)
        for factor in (1,.13,.17,.68):
            other=rgb(mat,2 if factor==.68 else 0)
            t=0 if factor==1 else factor
            old=tuple(round(x+(y-x)*t) for x,y in zip(base,other))
            new=tuple(min(255,round(x*(1+.23*t if factor==.68 else 1-.58*t))) for x in color)
            swap[old+(255,)]=new+(255,)
    swap={}
    dye("navy" if thief else "lacquer",coat)
    # The thief uses mint for both face and trim. Keep the face green on every crew.
    if not thief:dye("sugar",trim if key!="choir" else "fff0d8")
    out.putdata([swap.get(c,c) for c in atlas.getdata()])
    head=next(p for p in model["parts"] if p["name"]=="head")
    for cube in head["cubes"]:
        _,y,_,w,h,d=cube["box"]
        if y>=-10:
            x,v=cube["uv"]
            rect=(x,v,x+2*(w+d),v+h+d)
            out.paste(atlas.crop(rect),rect)
    if not thief:
        flag=next(p for p in model["parts"] if p["name"]=="standard")["cubes"][2]
        u,v=flag["uv"]
        for dx in (1,12):
            for y,row in enumerate(glyph):
                for x,c in enumerate(row):
                    if c=="#":out.putpixel((u+dx+2+x,v+2+y),tuple(bytes.fromhex(trim))+(255,))
    return out
