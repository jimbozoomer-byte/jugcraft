"""Milkglass fair. Fit the original rind and cut drawings to small servings.
OpenAI Codex (GPT-6)."""
from lunaryan import A,D,J,M,P,SIDES,read,save,tag,recipe,discovery,loot,box,model,tile,store,bevel

BOARD="four_moons_board"
CASE="milkglass_prize_cabinet"
MEDAL="four_moons_rosette"
DESK="milkglass_tasting_desk"
NAMES={BOARD:"Four Moons Tasting Board",CASE:"Milkglass Prize Cabinet",
       MEDAL:"Four Moons Rosette",DESK:"Milkglass Tasting Desk"}
CHEESES=[
 ("crescent_cream","moon_rind_0","moon_top_0","moon_cut_cream"),
 ("crater_swiss","crater_swiss_rind","crater_swiss_top","crater_swiss_cut"),
 ("eclipse_blue","eclipse_blue_rind","eclipse_blue_top","eclipse_blue_cut"),
 ("sunward_gold","moon_rind_3","moon_top_3","moon_cut_milk")]
TEXT={
 "plain":"Keep this customized item. Use a plain serving for the display or fair.",
 "occupied":"Take the wheel out with an empty hand first.",
 "cabinet":"Use a whole lunar wheel to display it. Use an empty hand to take it back.",
 "one_each":"There is already a wedge of this variety on the board.",
 "board":"This corner holds %s. Use a wedge anywhere on the board to add it.",
 "fair_location":"The judges accept entries at the original desk in the north hall of Milkglass Terraces."
}
MESSAGES={
 "fair_missing":"Milkglass tasting   %1$s / 4   •   Bring one of each missing wedge and use it on this desk. Still needed   %2$s",
 "fair_complete":"All four cheeses entered here. Visit another Milkglass fair to earn another rosette.",
 "fair_offer":"Today’s special is %s. Enter one for a prize cabinet, even if you already have that stamp.",
 "fair_tomorrow":"You earned today’s cabinet for %s. The next special arrives at Overworld dawn.",
 "fair_bonus":"The judges have set aside a prize cabinet for your wheel.",
 "fair_won":"Four Moons! You won this town’s rosette. Put it on top of your favorite cabinet."
}
TEXT["judged"]="That cheese is already entered here. Read the desk with an empty hand for today's special."

def paint():
    g=P["gold"];n=P["night"];c=P["ice"];v=P["ivory"];oak=P["oak"]
    im,d=tile("oiled","oak",3)
    for y in range(16):
        for x in range(16):
            k=2+(x//5+y//2)%2+(y in (1,8))-(y in (0,7,15))+(x in (1,14))
            if (x*3+y*17)%23==0:k+=1
            d.point((x,y),oak[k])
    store("fair_walnut",im)
    im,d=tile("liner","night",2)
    bevel(d,0,0,15,15,"oak",3)
    for i,col in enumerate([v[5],g[4],c[4],g[2]]):
        x,z=1+i%2*7,1+i//2*7
        d.rectangle((x,z,x+6,z+6),outline=n[1],fill=oak[3])
        d.line((x+1,z+1,x+4,z+1),oak[4])
        d.line((x+1,z+5,x+5,z+5),oak[2])
        for dx,dz in [(0,0),(-1,0),(1,0),(0,1),(0,-1)]:d.point((x+3+dx,z+3+dz),col)
    store("fair_board_top",im)
    im,d=tile("case","night",1)
    for x in [0,1,14,15]:
        d.line((x,0,x,15),oak[4 if x in (1,15) else 2])
    for y in (0,1,12,13,14,15):
        d.line((0,y,15,y),oak[{0:4,1:2,12:4,13:3,14:2,15:1}[y]])
    for x in [1,14]:
        for y in [1,11,13]:d.point((x,y),g[5])
    d.rectangle((3,13,12,14),fill=n[1]);d.line((4,13,11,13),c[2])
    store("fair_cabinet",im)
    im,d=tile("medal","blue",2)
    for x in range(16):
        for y in range(16):
            dx,dy=abs(x-7.5),abs(y-7.5)
            r=max(dx,dy)+(min(dx,dy)//2)
            tone=4+(x<8)-(y>9)
            if r>=6.5:d.point((x,y),c[1+(x+y)%3])
            elif r>=5.5:d.point((x,y),g[tone])
            elif r>=4.5:d.point((x,y),g[2])
            else:d.point((x,y),n[1])
    for x,y,col in [(5,6,v),(9,6,g),(5,9,c),(9,9,g)]:
        d.rectangle((x,y,x+1,y+1),col[4]);d.point((x,y),col[6])
    store("fair_rosette",im)
    im,d=tile("entry","blue",2)
    bevel(d,0,0,15,15,"gold",3)
    # A wedge under four tasting stars.
    for x in (3,6,9,12):d.point((x,3),v[6])
    d.polygon([(3,9),(10,5),(12,7),(12,11),(3,11)],fill=g[3])
    d.polygon([(3,9),(10,5),(12,7),(10,9)],fill=g[5])
    for x,y in [(6,10),(9,7),(10,9)]:d.point((x,y),g[2])
    d.line((3,13,12,13),c[3])
    store("fair_sign",im)

def wedge(i):
    _,rind,top,cut=CHEESES[i]
    x=2+7*(i%2);z=2+7*(i//2)
    parts=[]
    for row,w in enumerate([5,5,4,3,1]):
        # Face the cut edge inward on each half of the board.
        u=x if i%2==0 else x+5-w
        v=z+(4-row if i//2 else row)
        sides={("south" if i//2 else "north"):rind} if row==0 else {}
        e=box((u,2,v),(u+w,5,v+1),cut,top=top,sides=sides,glow=2 if i==2 else 0)
        e["faces"]["up"]["uv"]=[4,4+row,4+w,5+row]
        for face in SIDES:
            f=e["faces"][face]
            span=w if face in ("north","south") else 1
            f["uv"]=[4+row,6,4+row+span,9]
        if row:e["faces"].pop("south" if i//2 else "north")
        if row<1:e["faces"].pop("north" if i//2 else "south")
        parts.append(e)
    # A crumb and two crossed chives on the free corner.
    u=x+(4 if i%2==0 else 0);v=z+(4 if i//2==0 else 0)
    parts.extend([box((u,2,v),(u+1,3,v+1),cut),box((u-.5,2,v-1),(u+1.5,2.5,v),"herb")])
    return parts

def wheel(i):
    _,rind,top,_=CHEESES[i]
    parts=[]
    for x,z,w,l in [(4,3,8,1),(3,4,10,8),(4,12,8,1)]:
        parts.append(box((x,4,z),(x+w,9,z+l),rind,top=top,glow=3 if i==2 else 1))
    return parts

def models():
    wood="fair_walnut"
    model(BOARD,[box((0,0,0),(16,2,16),wood,top="fair_board_top")],wood)
    for i in range(4):model(BOARD+"_"+str(i),wedge(i),wood)
    case=[box((0,0,0),(16,4,16),"fair_cabinet",top=wood),
          box((0,14,0),(16,16,16),"fair_cabinet",top=wood),
          box((1,4,14),(15,14,16),"night"),box((6,1,-.45),(10,2,0),"gold",full=("north","south","east","west","up","down"))]
    for x in (0,14):case.append(box((x,4,0),(x+2,14,16),"fair_cabinet"))
    for i in range(5):model(CASE+"_"+str(i),case+(wheel(i-1) if i else []),wood)
    model(MEDAL,[box((2,0,3),(14,2,13),wood,top="gold"),box((7,2,8),(9,12,10),"gold"),
                 box((4,2,6),(7,9,7),"blue"),box((9,3,6),(12,9,7),"ice"),
                 box((3,5,5),(13,15,8),"fair_rosette",full=SIDES,glow=5)],"fair_rosette")
    model(DESK,[box((0,0,0),(16,16,16),"fair_sign",top=wood,bottom=wood,glow=4)],"fair_sign")

def resources():
    def ref(n):return dict(model=J+"block/"+n)
    def rotated(n):return {"facing="+f:dict(**ref(n),y=i*90) for i,f in enumerate(("north","east","south","west"))}
    def with_bit(i):return "|".join(str(v) for v in range(16) if v&(1<<i))
    save(A/"blockstates"/(BOARD+".json"),dict(multipart=[{"apply":ref(BOARD)}]+[
        {"when":{"samples":with_bit(i)},"apply":ref(BOARD+"_"+str(i))} for i in range(4)]))
    save(A/"blockstates"/(CASE+".json"),dict(variants={k+",display="+str(i):v for i in range(5)
                                                        for k,v in rotated(CASE+"_"+str(i)).items()}))
    save(A/"blockstates"/(MEDAL+".json"),dict(variants=rotated(MEDAL)))
    save(A/"blockstates"/(DESK+".json"),dict(variants={"":ref(DESK)}))
    for k in NAMES:
        save(A/"items"/(k+".json"),dict(model=dict(type=M+"model",**ref(k+"_0" if k==CASE else k))))
        loot(k)
    # Drop exactly the displayed food even if the supporting table disappears.
    for key in (BOARD,CASE):
        path=D/"loot_table/blocks"/(key+".json");data=read(path)
        for i,(name,*_) in enumerate(CHEESES):
            food=name+("_wheel" if key==CASE else "_wedge")
            states=[i+1] if key==CASE else [v for v in range(16) if v&(1<<i)]
            tests=[dict(type=M+"match_block",blocks=J+key,state={("display" if key==CASE else "samples"):str(v)}) for v in states]
            data["pools"].append(dict(rolls=1,entries=[dict(type=M+"item",name=J+food,
                condition=tests[0] if len(tests)==1 else dict(type=M+"any_of",terms=tests))],condition=dict(type=M+"survives_explosion")))
        save(path,data)
    path=A/"lang/en_us.json";strings=read(path)
    for prefix,table in [("block",NAMES),("district",MESSAGES),("dairy",TEXT)]:
        strings.update({prefix+".jugcraft."+k:v for k,v in table.items()})
    save(path,dict(sorted(strings.items())))
    tag("minecraft/tags/block/mineable/axe",list(NAMES))
    recipe(BOARD,[" S ","PPP"],dict(S="lunar_selenite",P="#minecraft:spruce_slab"))
    discovery("crescent_cream_wedge",BOARD)

if __name__=="__main__":
    paint();models();resources()
