"""A six-legged shaggy Moon cow. OpenAI Codex (GPT-6)."""
from lunar_residents import Atlas, bitmap, P, A, save

P["pearl"]=["#524158","#806980","#aa92a1","#c7b7b5","#e7d9c6","#fff0d4","#fff9e8"]
P["basalt"]=["#171525","#212136","#32314d","#484765","#606482","#9695ae","#d4c8c6"]

def draw(dark):
    a=Atlas(256)
    fur=P["basalt" if dark else "pearl"];cream=P["pearl"];gold=P["gold"];night=P["night"]
    eyes=P["gold" if dark else "ice"]
    def coat(d,f,w,h):
        if f in ("top","bottom"):return
        for x in range(w):
            # Broad locks taper into alternating low lights. A single sweep
            # of pale colour wraps the shoulder like the limb of a moon.
            q=(x//3*5+int(f=="right")*2)%7
            for y in range(h):
                band=(y+(x%3==1)*2+q)//4
                value=3+((x//3+band)%3==0)-(x%3==0 and y%4!=0)-(y>h-4)+(y<2)
                pigment=fur
                if w>15:
                    i=x if f=="left" else w-x-1
                    if i<=4 or (i<11 and abs(y-7+(i-5)//2)<2):
                        pigment=cream;value+=1
                d.point((x,y),pigment[max(1,min(6,value))])
        if w>15:
            for x,y in [(12,5),(14,7),(15,4),(18,6),(17,8),(12,9)]:
                i=x if f=="left" else w-1-x
                d.point((i,y),eyes[5]);d.point((i,y+1),eyes[3])
            for x in ([2,3] if f=="left" else [w-4,w-3]):
                d.line((x,0,x,h-1),P["teal"][2+x%2])
                for y in (2,6,10):d.point((x,y),gold[4])

    def ruff(d,f,w,h):
        if f in ("top","bottom"):return
        # Long scalloped tufts on the white mantle. Leave the blue strap visible.
        for x in range(w):
            lock=[0,2,3,1,0,1,2][x%7]
            for y in range(h):
                tone=4+(y<2)-(y>=h-4+lock)+(x%4==1 and y>1)-(x%7==4)
                d.point((x,y),cream[max(1,min(6,tone))])
        if f in ("left","right"):
            for x in [2,3]:
                i=x if f=="left" else w-1-x
                d.line((i,0,i,h-1),P["teal"][2+x%2])
                for y in (2,7):d.point((i,y),gold[4])

    def face(d,f,w,h):
        coat(d,f,w,h)
        if f=="front":
            rows=["445544455443","345544455433","235445544532","222344443222",
                  "2Wb234432bW2","2eb244442be2","3**345543**3","4*45455454*4",
                  "344555555443","233444444332"]
            bitmap(d,rows,{str(i):c for i,c in enumerate(fur)}|dict(W=eyes[6],b=night[0],e=eyes[4]),0,0)
            for x,y in [(2,6),(1,7),(3,6),(9,6),(10,7),(8,6)]:d.point((x,y),cream[6])
            for x,y in [(5,1),(6,1),(4,2),(5,3),(6,3),(7,3)]:d.point((x,y),gold[5])
        if f in ("left","right"):
            for x,y in [(1,5),(2,6),(3,5)]:d.point((x if f=="left" else w-1-x,y),eyes[4])

    def snout(d,f,w,h):
        if f=="front":
            bitmap(d,["344443","311113","232232","122221"],{str(i):v for i,v in enumerate(P["berry"])})
            d.point((2,1),P["berry"][4]);d.point((3,1),P["berry"][4])
        if f=="top":d.line((0,0,w-1,0),P["berry"][5])
    def ear(d,f,w,h):
        if f=="front":
            d.rectangle((0,1,w-1,2),P["berry"][3]);d.line((1,2,3,2),P["berry"][5])
    def boot(d,f,w,h):
        if f in ("top","bottom"):return
        for x in range(w):
            y=2+(x in (1,2))
            d.line((x,0,x,y),fur[3+(x%2)])
            d.line((x,y+1,x,5),cream[4+(x%2)])
            d.line((x,6,x,7),night[1+(x==1)])
    def horn(d,f,w,h):
        if f not in ("top","bottom"):
            d.line((0,h-1,w-1,h-1),P["oak"][2]);d.point((0,0),gold[5])
    def bell(d,f,w,h):
        if f not in ("top","bottom"):
            d.line((0,h-1,w-1,h-1),gold[2]);d.point((1,1),gold[6])

    wool="basalt" if dark else "pearl"
    a.bone("body").part((-7,4,-10),(14,13,20),wool,coat,4)
    a.part((-7.5,3,-11),(15,12,6),"pearl",ruff,4)
    a.part((-6.5,6,-12),(13,10,2),"pearl",ruff,4)
    a.bone("bell",pos=(0,13,-12)).part((-1.5,0,-1),(3,3,2),"gold",bell)
    a.part((-.5,3,-.5),(1,1,1),"oak")
    a.bone("head",pos=(0,7,-11)).part((-6,-7,-7),(12,10,8),wool,face,4)
    a.part((-3,-1,-10),(6,4,3),"berry",snout,4)
    a.part((-4,-8,-6),(8,1,5),wool,level=5)
    for sign,name in [(1,"left"),(-1,"right")]:
        a.bone(name+"Ear","head",(sign*5,-2,-3),(0,-sign*16,sign*13))
        a.part((0 if sign>0 else -5,-2,-1),(5,4,2),wool,ear,4)
        a.bone(name+"Horn","head",(sign*4,-6,-2),(-12,0,sign*42))
        a.part((-1.5,-2,-1.5),(3,3,3),"oak",horn,level=3)
        a.part((-1,-5,-1),(2,3,2),"gold",horn,level=4)
        a.bone(name+"Tip",name+"Horn",(0,-4.5,0),(0,0,-sign*62)).part((-.5,-3.5,-.5),(1,4,1),"gold",horn,5)
    a.bone("tail",pos=(0,7,10)).part((-1,0,0),(2,7,2),wool,level=4)
    a.part((-1.5,6,-.5),(3,3,3),"pearl",level=5)
    for i in range(6):
        a.bone("foot"+str(i),pos=(-4 if i%2==0 else 4,16,-7+7*(i//2)))
        a.part((-2,0,-2),(4,8,4),wool,boot)
    if dark:a.im.save(A/"textures/entity/moon_cow_basalt.png")
    else:a.finish("moon_cow")

if __name__=="__main__":
    draw(False);draw(True)
