"""Six miniature clockwork tableaux. The same carved figure supplies all three positions."""
from PIL import Image,ImageDraw
from asset_png import save_rgba
from home_art import box,model,stamp
from blush_art import disk
from reverie_theatre import star

SONGS=("wren","ferry","carousel","snowdrop","orchard","orrery")
TITLES=("The Brass Wren","Last Ferry","Painted Carousel","Snowdrop Waltz","Orchard Dance","Little Orrery")
LABELS={"duet_stand":"Mirror Duet Stand",**{k+"_music_box":v+" Music Box" for k,v in zip(SONGS,TITLES)}}
RECIPES={"duet_stand":([" G ","PNP","S S"],dict(G="gold_nugget",P="paper",N="note_block",S="spruce_planks"))}
MESSAGES=dict(unlearned="Play to learn this score",tab_5="Duets",duet_stand="Open with an empty hand and a Dream Folio. Lead with Dream Sight, join someone else or print a learned tune.",
    music_box="Use to play or stop. A rising redstone signal plays the tune once. Each figure moves in time.",
    songs_help="Use a Mirror Duet Stand with this book. Start with Dream Sight or join a waiting player. Follow the numbers. Return with a canvas to print a learned box.",
    songs_play="Use the box to play or stop. Redstone also starts a tune. A held signal plays once.")
MESSAGES.update({"duet_"+k:v for k,v in zip(SONGS,TITLES)})
MESSAGES.update({"duet_"+k:v for k,v in dict(title="Mirror duets",count="%s of 6 learned",book="Choose a tune",
    solo="Solo echo",offer="Invite here",print="Print music box",join="Join the reply   /   %s",
    again="Saved in your folio. Bring one canvas to print a box, or play the score again.",
    start="Lead with Dream Sight. Play with an echo partner or invite a friend here.",
    pair="To join a friend, carry a folio and open the same stand while their invitation is up.",
    leave="End duet",back="Tunes",waiting="Waiting for a reply",invite="Ask a friend to open this stand with a Dream Folio and choose Join. Stay here. This invitation lasts two minutes.",
    learned="Tune learned",with_echo="Play the call. Your echo answers.",you_call="You play the call",you_reply="You play the reply",
    call="Call",reply="Reply",saved="Saved in your Dream Folio",copy="One canvas prints a music box. You can also return with the same book to print it later.",
    retry="Same beat. Try key %s.",play="Your turn   /   Play %s",listen="Your echo is answering",partner="Your partner's turn",
    untimed="Click or type 1 to 5. No timer.",
    notice_2="Lead with Dream Sight.",notice_3="Bring a study canvas.",notice_4="Make room for the box.",notice_5="Music box printed."
    ).items()})
W,G,I,D="walnut","gilt","cream","ebony"
PAINT={"g":G,"w":I,"b":"slate","r":"ruby","p":"pine","j":"jade","d":D,"o":"clay","l":"leaf"}
# Top to bottom. The axle meets the underside of the carving in every pose.
FIGURES=[
 ["    ggg     ","   ooood    ","  oodooo    "," ggwoooo   o","   wowoooooo","   wwooggoo ","    wwoooo  ","     g g    ","   ppgpgpp  ","      g     "],
 ["      g     ","      grrrr ","     wg     ","    wwg w   ","   wwwg ww  ","  wwwwg www ","      g     "," ooooogooooo","  rrrrrrrr  ","   gggggg   "," jjjjgjjjjj "],
 ["      g     ","  w w g     ","  wwwrg     "," wdwwrg     ","wwwwwrg  rr ","w  wwwgwwwr ","   wwrrwww r","  ww ww ww  ","  g   g  w  ","      g  g  "],
 ["     pp     ","    p  p    ","   www  p   ","  wwwww p   ","  wgwgw p   ","    g   p   ","        p l ","   j    pl  ","    jp pp   ","     jpp    ","      p     "],
 ["     ll     ","   llpplll  ","  lrplplrll ","  lrplrplll ","  plllrpprp ","   ppppplrp ","    o o pp  ","     oo     ","      o     ","   jllollj  "],
 ["      g     ","    gg gg   ","   g    r   ","  j   w  g  ","  g  www g  ","  ggggwggg  ","   g    j   ","    gg gg   ","      g     ","     ggg    "]]
ENAMEL=("wine","slate","ruby","jade","pine","ebony")

def textures(block,stage):
    for n,k in enumerate(SONGS):
        im=Image.new("RGBA",(64,64),("#502639","#203a56","#792540","#285568","#1b473b","#28203f")[n])
        d=ImageDraw.Draw(im)
        d.rectangle((2,2,61,61),outline="#eeaf4e")
        d.arc((6,6,57,60),180,359,"#ffdc88",2)
        for x,y in [(11,31),(17,19),(46,19),(52,31),(12,46),(50,46),(32,13)]:
            star(d,x,y,3,"#ffe6ac")
        if k=="ferry":
            for y in (41,47,53):d.line((6,y,58,y),"#499ead")
        if k=="carousel":
            for x in range(9,56,9):d.polygon([(x,7),(x+7,7),(x+4,13)],"#ffd27c")
        if k=="snowdrop":
            for x in range(10,56,6):star(d,x,27+(x*17)%29,1,"#fffabe")
        if k=="orrery":
            d.ellipse((12,24,52,41),outline="#e8804f")
            d.ellipse((17,10,46,54),outline="#69c1ba")
        if k in ("wren","orchard"):
            for x in range(6,59,5):d.line((x,56,x+2,40+x%12),"#6d9850",2)
        save_rgba(im,block/f"lid_{k}.png")
    score=Image.new("RGBA",(64,32),"#ffe2a1")
    d=ImageDraw.Draw(score)
    for left,color in [(4,"#963941"),(35,"#25617a")]:
        for y in (6,9,12,18,21,24):d.line((left,y,left+24,y),"#b28960")
        for j in range(10):
            x=left+2+(j%5)*5;y=8+12*(j//5)+(j*7)%6
            d.rectangle((x,y,x+2,y+1),color);d.line((x+2,y,x+2,y-5),color)
    d.line((31,0,31,31),"#965331",2)
    save_rgba(score.resize((64,64),Image.Resampling.NEAREST),block/"score.png")

def stand():
    p=[box(1,0,3,15,1,13,W),box(2,1,4,14,1.5,12,G),box(2,8,3,14,9,13,W),
       box(1,9,2,15,9.6,14,G),box(1,9.6,2,15,10.2,14,D),box(2,10.2,9,14,15.6,10,{"*":W,"north":"rv_score!"}),
       box(1.8,10.2,8.6,14.2,10.6,9,G)]
    for x in (3,13):
        p.extend([box(x-.95,1.5,5,x+.95,8,11,W),box(x-1,2.1,4.9,x+1,2.6,11.1,"wine"),
                  box(x-1,7.2,4.9,x+1,7.7,11.1,G),box(x-.65,10.2,11,x+.65,12.2,12,G)])
    for i in range(5):
        x=3+2.5*i
        p.extend([box(x-1.15,10.2,2.3,x+1.15,10.85,7.8,I),box(x-.5,10.85,6.9,x+.5,11,7.6,"rose" if i%2==0 else "jade")])
        if i in (0,1,3):p.append(box(x+.75,10.86,5,x+1.75,11.45,7.8,D))
    return p

def music(n,pose):
    k=SONGS[n];color=ENAMEL[n]
    p=[box(2,1,3,14,1.6,13,G),box(2.2,1.6,3.2,13.8,4.2,12.8,color),box(2,4.2,3,14,4.7,13,G),
       box(2.3,4.7,3.3,13.7,5,12.7,D),box(2,4.7,11.8,14,15.2,13,W),
       box(2.5,5,11.65,13.5,14.7,11.8,{"*":G,"north":"rv_lid_"+k+"!"},glow=6 if pose else 0),
       box(2,15.2,11.8,14,15.55,13,G),box(7,2.25,3,9,3.7,3.2,G),box(7.7,2.55,2.91,8.3,3.4,3,D),
       box(13.8,2.7,7.8,15.4,3.2,8.3,G),box(15.1,3,7,15.6,3.5,9,G),
       box(15.1,3.5,7,15.6,4.2,7.5,G),box(15.1,3.5,8.5,15.6,4.2,9,G),box(15.1,4.2,7,15.6,4.7,9,G)]
    for x in (2.6,12.5):
        for z in (3.6,11.5):p.append(box(x,0,z,x+.9,1,z+.9,W))
    p+=disk(8,5,7.5,3.1,.45,color)+disk(8,5.45,7.5,2.6,.35,G)
    h=6.2+abs(pose)*.68
    x=8+.48*pose
    p.append(box(x-.35,5.8,7.25,x+.35,h+.08,7.85,G))
    rows=FIGURES[n]
    p.extend(stamp(rows,x+4.2,h+.7*len(rows),7,.7,1.1,PAINT))
    for i in range(5):
        x=5+i*1.5
        p.append(box(x,5,3.7,x+.86,5.25,4.2,G if abs(pose) else "bronze",glow=12 if pose else 0))
    return model(p,W,gui=1.05)

def models():
    yield "duet_stand",model(stand(),W)
    for i,k in enumerate(SONGS):yield k+"_music_box",music(i,0)
