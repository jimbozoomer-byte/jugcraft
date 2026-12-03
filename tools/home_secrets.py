"""Illuminated manuscripts, carved seals and retracting library stacks."""
from home_art import model, panel, paint, palette, noise
from blush_art import bar as b, cut

W,D,G,P,S,L,V="walnut ebony gilt cream slate college_lapis college_velvet".split()
GLYPHS={
    "wing": ["......x","....xxx","..xxxx.",".xxx..x",".xxxxx.","xxx....","x......"],
    "bell": ["...x...","..xxx..",".x.xxx.",".x.xxx.",".xxxxx.","xxxxxxx","...x..."],
    "key":  [".xx....","x..x...","x..x...",".xxx...","....x.x",".....x.","....x.x"],
    "seed": ["....xxx",".xx.xx.","..xx...", "...x...", "..xxx..",".x.xxx.","..xxx.."],
    "wave": ["..xxx..",".x..xx.","x..xx..","..xx...","..xxx..","xx..xxx","..xx..."],
    "sun":  ["...x...",".x...x.","...x...","x.xxx.x","...x...",".x...x.","...x..."],
    "leaf": [".....xx","...xxxx","..xxx.x",".xxx.xx",".xx.xx.",".x.xx..","x......"],
    "moon": ["..xxx..",".xx....","xx.....","xx.....","xxx...x",".xxxxx.","..xxx.."],
}
SEEDS=dict(zip(GLYPHS,"feather bell tripwire_hook wheat_seeds prismarine_shard sunflower oak_leaves amethyst_shard".split()))
BOOKS={
    "flight":("The Last Courier","wing",L,"feather"),
    "vespers":("Vespers at Sea","bell","wine","bell"),
    "lock":("The Locksmith's Debt","key","pine","tripwire_hook"),
    "winter":("Five Fingers of Winter","moon",V,"snowball"),
}
DESIGNS=[("folio_"+k,title,"book gold_nugget ink_sac "+ingredient,"axe","facing")
         for k,(title,_,_,ingredient) in BOOKS.items()]
DESIGNS.extend(("seal_"+s,s.title()+" Seal","chiseled_stone_bricks glowstone_dust gold_nugget "+ingredient,
                "pickaxe","fire") for s,ingredient in SEEDS.items())
DESIGNS.append(("sliding_stack","Sliding Bookcase","bookshelf piston dark_oak_slab gold_nugget","axe","cabinet"))


for key,extra in (("thumb","flint"),("little","iron_nugget"),("finger","amethyst_shard"),("knuckle","quartz")):
    DESIGNS.append(("relic_"+key,"Carved Relic "+("Little Finger" if key=="little" else key.title()),
                    "polished_diorite chiseled_stone_bricks "+extra,"pickaxe","facing"))


def finger(key):
    # Old stone knuckles, gold rings and inset nail stones. The thumb bends out.
    if key=="knuckle":
        return model([b(8,0,8,12,1,12,S),b(8,1,8,9,15,9,"mc_polished_diorite"),
                      b(8,6,8,9.5,1,9.5,G),b(8,8,3.38,2,3,.24,V)],S)
    h={"little":10,"thumb":10,"finger":16}[key]
    x=4 if key=="thumb" else 8
    p=[b(8,0,8,12,1,12,S),b(8,1,8,10,3,10,"mc_polished_diorite"),
       b(8,4,8,10.6,.96,10.6,G)]
    if x!=8:p.append(b(6,4.96,8,11,1.4,9,"mc_polished_diorite"))
    low=6.36 if x!=8 else 4.96
    p.extend([b(x,low,8,8,h-1-low,8,"mc_polished_diorite"),
              b(x,h-1,8,6,1,6,"mc_diorite"),b(x,h-3.66,3.75,4,2.5,.5,V)])
    if h==16:p.append(b(x,9,8,8.5,.78,8.5,"bronze"))
    return model(p,S)


def leaf(symbol,ink,illustrated):
    # Each illuminated page has ruling, a painted margin and a chapter initial.
    def art(x,y):
        if x in (1,14) and y in (1,22,8,15):return palette(G)[3]
        if x in (1,14) or y in (1,22):return palette("bronze" if ink in (L,V) else ink)[2]
        if illustrated and 3<=y<=13:
            if 4<=x<=10 and 5<=y<=11 and GLYPHS[symbol][y-5][x-4]=="x":
                return palette("butter")[3]
            if 3<=x<=12:return palette("iron")[2]
        elif 4<=y<=20 and 3<=x<=12:
            if not illustrated and x<=6 and y<=7:
                return palette("ruby" if x in (3,6) or y in (4,7) else G)[2]
            if y%2==0 and (x+3*y)%7 and x<13-y%3:return palette("coffee")[1]
        return palette(P)[1+(noise(x,y)>164)]
    # Retain a square texture for standard baked models.
    return paint(32,lambda x,y:art(x//2,y*24//32))


def paintings():
    return {"college_page_"+key+str(side):leaf(sym,ink,side)
            for key,(_,sym,ink,_) in BOOKS.items() for side in (0,1)}


def folio(key,ink):
    p=[b(8,0,8,13.7,.48,11.4,ink),b(8,0,8,.94,1.1,11.8,G)]
    for side,x in enumerate((4.6,11.4)):
        p.extend([b(x,.48,8,6.3,.83,10.8,"linen"),
                  b(x,1.31,8,6.06,.26,10.55,panel(P,"up","college_page_"+key+str(side)))])
        for z in (2.54,13.46):p.append(b(x+(2.87 if side else -2.87),.44,z,.94,.41,.81,G))
    p.extend([b(9.4,1.57,12.8,.72,.1,3.6,ink),b(9.4,1.56,14.56,.86,.13,.42,G)])
    return p


def seal(symbol,on):
    rim,metal,field=("gilt","chalk",L) if on else ("bronze","gilt","iron")
    p=[b(8,0,9,16,16,14,S),b(8,.45,1.58,15.1,15.1,.84,rim),
       b(8,1,1,14,14,.32,field)]
    for x in (1,15):
        p.extend([b(x,0,1.12,2,16,1.76,S),b(x,1,0.13,.77,.8,.26,metal),
                  b(x,14.2,.13,.77,.8,.26,metal)])
    for y in (0,14):p.append(b(8,y,1,12,2,2,S))
    for x in (2.55,13.45):
        for y in (2.2,13.1):p.append(b(x,y,.57,.7,.7,.54,rim))
    p+=cut(
        [row.replace("x","a") for row in GLYPHS[symbol]],8,12.9,.49,1.4,.7,a=metal)
    return p


def stack(opened):
    p=[b(x,0,8.25,1,16,15.5,W) for x in (.5,15.5)]+[b(x,0,.25,.38,16,.5,G) for x in (.5,15.5)]
    if opened:return p
    p.append(b(8,0,10,14,16,12,D))
    for y,h in ((0,1),(7.5,1),(15,.99)):p.append(b(8,y,2.25,14,h,3.5,W))
    colors=[L,"wine","jade","mahogany",V,"pine","linen","ruby","coffee",L]
    for row,y in enumerate((1,8.5)):
        for i in range(10):
            x=1.71+i*1.397
            h=4.55+(i*7+row*13)%17*.105
            z=1+(i*3+row)%4*.19
            p.append(b(x,y,(z+4)/2,1.32,h,4-z,colors[(i+row*4)%10]))
            for dy in (.65,h-.98):p.append(b(x,y+dy,z-.045,1.24,.18,.09,G if i%3 else P))
    return p


def models():
    out={"folio_"+k:model(folio(k,ink),W,gui=1.2) for k,(_,_,ink,_) in BOOKS.items()}
    for k in ("thumb","little","finger","knuckle"):out["relic_"+k]=finger(k)
    for symbol in GLYPHS:
        for lit in (False,True):
            out["seal_"+symbol+("_lit" if lit else "")]=model(seal(symbol,lit),S)
    for opened in (False,True):
        out["sliding_stack"+("_open" if opened else "")]=model(stack(opened),W)
    return {"college_"+k:m for k,m in out.items()}
