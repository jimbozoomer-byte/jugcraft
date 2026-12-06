"""Tiny heraldry for four hostile households. Keep masks legible from across the arena."""
from PIL import Image, ImageDraw
from home_art import noise

COLORS = dict(zip("dkbgywiprtfsan",(
    "181424","392035","96582e","eda943","fff390","fff3de","98fbfa","f798b3","bc2945",
    "9c4c9e","237364","364264","eb7624","8d86aa")))
MASKS = {
"rose_mask": [
    ".....y.....",".g..gig..g.",".ggggggggg.",".ttnnnnntt.",".tdiddiddt.",
    ".tnnnnnnnt.",".gnnrrrnng.",".p.tnnnt.p.",".i..ppp..i.","...tpppt...","..pttittp.."],
"clockwork_mask": [
    "..ggggggg..","..ssgygss..",".ggggrgggg.",".wddggdddw.",
    ".wdygbgydw.",".wbbrrrbbw.",".wdddrdddw.",".wbdddddbw.",".wbwdwdwbw.",
    "..bbbbbbb..","...gsssg..."],
"wax_mask": [
    ".....y.....","..a.ywy.a..",".ayaawaaya.",".gggwawggg.",".fgggggggf.",
    ".fgdddddgf.",".fdydddydf.",".fdydddydf.",".gfdddddfg.",".y.ffdff.y.","....ggg...."],
"coal_mask": [
    "....rrr....","..rrrrrr...",".wrrrrrrr..","..wwwwwww..","f.fddfddf.f",
    ".ffyfrfyff.","..ffrrrff..","..wdwwwdw..","..wwdddww..","...wwwww...",".....ww...."],
}
BADGES={
"aurora_bridle":[
    ".i.........i.",".ii.i...i.ii.","..fii...iif..","...fs...sf...",
    "....sgggs....","...gbryrbg...","..gb..i..bg..","..bg.....gb..",
    "..gb.....bg..","...bgggggb...","....bryrb....",".....gyg.....",
    "......g......"],
"black_mark":["..gggggg..",".gbddddbg.","gbddyyddbg","gddgyygddg","gdggddggdg","gddgyygddg","gbddyyddbg",".gbddddbg.","..gggggg.."],
"glass_rose":[".pp..pp..pp.",".pippwwppit.",".tppttppppr.",".rtpiitpptr.","..rppttptr..","...rrttr....",".....g...ff.","..ff.g.ff...","...ffgf.....",".....g......",".....b......"],
"brass_key":["......gggg..",".....gybbgg.",".....gg..bg.",".....gg..bg.","....ggggggy.","...gybbbbb..","..gyb.......",".gybgg......","gyb.bg......","gbgg........","..bg........"],
"living_wick":["......a....",".....ya....","...a.yya...","..ayyywya..","..aywwwya..","...ayyya...",".....d.....","...ggggg...","...gwyyg...","...gaaya...","...gaaaa...","...bbbbg..."],
"false_stamp":["....gggg....","...gyyygg...","...grrrrg...","....grrg....",".....gg.....","....gbbg....","..gggggggg..",".gyyyyyyyyg.",".bbbbbbbbbb.","..rrrrrrrr..","...r....r..."],
"royal_seal":[".r........r.",".prr....rrp.","..trrggrrf..","...ggyygg...","..gyggggyg..","..ggdiidgg..","..ggiyyigg..","..ggdiidgg..","..gyggggyg..","...ggyygg...","..rrg..gff..",".rr......ff."],
"glass_slippers":["....p.....p..","...pwp...pwp.","...tpt...tpt.","....p.....p..","...pip...pip.","..pwwp..pwwp.",".piiip.piiip.","piiip.piiip..","tttp..tttp..."],
"regent_watch":["....ggg....","....g.g....","..gggyggg..",".gywwwwwyg.","ggwwwdwwwgg","gbwwwdwwwbg","gbwwwdddwbg","gbwwwwwwwbg","ggwwwwwwwgg",".gbwwwwwbg.","..ggbbbgg..","....ggg...."],
"kindly_wick":[".....gg.....","....g..g....","....g..g....","..gggggggg..",".gyyyyyyyyg.","..gfddydfg..","..gfdyyadfg..","..gfaywyafg.","..gfayyafg..","..gggggggg..",".gbbbbbbbbg."],
"bottomless_hamper":["....gggg....","...gb..bg...","..gg....gg..","..g.ffay.g..",".rrrgyya.ff.",".rprgwyarrf.","gggggggggggg","brrrrwwrrrrb",".gbbbggbbbg.",".gbggbbggbg.",".bbbbbbbbbb."],
}
PAIRS = {
    "plum_velvet":("421839","712559","983876","db649d"),"rose_marble":("b4708c","e9aaba","f6ccd2","fff4dc"),
    "sugar_lattice":("392137","753264","ffba63","fff6bd"),"tin_livery":("581731","932039","ce3542","eda648"),
    "regiment_check":("192036","34405a","d6bb90","ffebc6"),"clockwork_brass":("4a3234","99522e","c98536","ffd068"),
    "honey_wax":("a6512e","d6752c","f3a83b","ffe088"),"votive_tile":("122934","174c53","378b74","ecb54d"),
    "smoked_amber":("432533","ba4d21","ff9c1d","ffe885"),"pine_livery":("10262b","184537","25745a","e6ab48"),
    "coal_checker":("161529","342a41","78243b","d24a50"),"midnight_post":("133238","19634f","e4bc78","fff4d2"),
}


def draw_badge(d,key,rows,dx=0,dy=0):
    x0=(16-max(map(len,rows)))//2+dx
    y0=(16-len(rows))//2+dy
    for y,row in enumerate(rows):
        for x,c in enumerate(row):
            if c!=".": d.point((x0+x,y0+y),"#"+COLORS[c])


def motif(k,x,y):
    u,v=abs(x*2-15)//2,abs(y*2-15)//2
    d=u+v
    if k=="plum_velvet": return 3 if d in (0,14) else 0 if d in (6,7) else 2 if d in (5,8) else 1
    if k=="rose_marble": return 0 if (x+2*y+(y//3))%16==0 else 3 if (x+2*y)%16<3 else 1+(noise(x//4,y//3)>65)
    if k=="sugar_lattice": return 3 if d<2 or d>12 else 2 if d==7 else 1 if d in (6,8) else 0
    if k in ("tin_livery","pine_livery"):
        return 3 if (u==5 and v==5) or (k=="tin_livery" and y in (3,12) and u<5) else 0 if max(u,v)==7 else 2 if max(u,v)==6 else 1
    if k in ("coal_checker","regiment_check"):
        return 2*((x//8+y//8)%2)+int(x%8 not in (0,7) and y%8 not in (0,7))
    if k=="clockwork_brass":
        return 3 if d<=1 or max(u,v)==6 and min(u,v)<2 else 0 if d<=3 or d>=13 else 2 if 17<=u*u+v*v<=36 else 1
    if k=="honey_wax":
        depth=[4,4,9,10,8,3,2,2,5,6,4,3,12,11,5,4][x]
        return 3 if y in (0,depth-1) else 0 if y==depth+1 else 2 if y<=depth else 1
    if k=="votive_tile": return 3 if d<2 or u==v==5 else 0 if max(u,v)==7 or d==6 else 2 if d in (4,7,8) else 1
    if k=="smoked_amber": return 0 if max(u,v)==7 or d==7 else 3 if d<4 else 2 if d<10 else 1
    if k=="midnight_post": return 3 if (x+y)%8==0 else 2 if (x+y)%8==1 or (x-y)%8==0 else 1 if u<6 else 0
    raise KeyError(k)


def tile(k):
    im=Image.new("RGB",(16,16))
    if k in MASKS:
        d=ImageDraw.Draw(im)
        for i,c in enumerate(("k","g","d")):d.rectangle((i,i,15-i,15-i),"#"+COLORS[c])
        draw_badge(d,k,MASKS[k])
        return im
    ramp=[bytes.fromhex(c) for c in PAIRS[k]]
    for y in range(16):
        for x in range(16):
            n=(noise(x,y)+noise(x//2,y//3))//20-13
            im.putpixel((x,y),tuple(max(0,min(255,c+n)) for c in ramp[motif(k,x,y)]))
    return im
