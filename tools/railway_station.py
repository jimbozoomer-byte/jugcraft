"""Original green enamel and brass railway kit. Models face north. Text is lettered on the pixel grid."""
from asset_png import save_rgba
import math
from PIL import Image,ImageDraw
from home_art import box, panel, paint, color, noise
from blush_art import bar as b,disk
from tideworks import beam,worn,studs

W,H,O,D,G,B,I,P,R,L,C="walnut honey oak ebony gilt bronze iron cream ruby linen coffee".split()
N,K,S,A,F,Y="tide_navy tide_ink tide_salt tide_aqua tide_coral tide_gold".split()
T,M,V="depot_green depot_mint depot_claret".split()
BLACK,GREEN,SEA,ICE,GOLD,RED,CREAM,BRASS,BROWN=[color(s) for s in
    "142124 174132 378278 a3d5c8 ffc957 ae3038 ffe4b2 b57232 62362c".split()]
FONT=dict(zip("ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-",[
    "25755","65656","74447","65556","74647","74644","74557","55755","72227","11152","55655","44447","57755",
    "57775","25552","65644","25573","65655","74317","72222","55557","55552","55775","55255","55222","71247",
    "75557","26227","71747","71717","55711","74717","74757","71111","75757","75717","00700"],strict=True))
SIGNS="1 2 3 4 5 6 EXIT MAIL EXPRESS TICKETS CAFE LOCAL".split()
POSTERS="alpine hollow harbor express".split()

def letters(d,x,y,text,t,scale=1):
    x-=((4*len(text)-1)*scale)//2
    for ch in text:
        for j,row in enumerate(FONT.get(ch,"00000")):
            for i in range(3):
                if int(row)&(4>>i):
                    a=x+i*scale; c=y+j*scale
                    d.rectangle((a,c,a+scale-1,c+scale-1),fill=t)
        x+=4*scale

def enamel(label,bg=GREEN):
    img=Image.new("RGB",(32,16),bg)
    d=ImageDraw.Draw(img)
    d.rectangle((0,0,31,15),outline=BLACK)
    d.rectangle((1,1,30,14),outline=CREAM)
    if len(label)==1:
        letters(d,16,3,label,CREAM,2)
        for x in (5,25):d.rectangle((x,7,x+1,8),fill=BRASS)
    else:letters(d,16,5,label,CREAM)
    return img

def face(q):
    img=Image.new("RGB",(32,32),GREEN)
    d=ImageDraw.Draw(img)
    for i,c in enumerate((BLACK,BRASS,GOLD,BLACK,CREAM)):d.ellipse((i,i,31-i,31-i),fill=c)
    def pt(a,r):
        a=2*math.pi*a
        return round(15.5+math.sin(a)*r),round(15.5-math.cos(a)*r)
    for i in range(12):d.line([pt(i/12,10),pt(i/12,8 if i%3==0 else 9)],fill=BLACK)
    d.line([(16,16),pt(q/48,6)],fill=BLACK,width=2)
    d.line([(16,16),pt(q/4,9)],fill=RED)
    d.rectangle((15,15,16,16),fill=BRASS)
    return img

def poster(k):
    img=Image.new("RGB",(32,48),CREAM)
    d=ImageDraw.Draw(img)
    bg,mid,far,name={
        "alpine":(ICE,GREEN,SEA,"MERIDIAN"),
        "hollow":((65,35,65),(28,23,41),(134,56,73),"HOLLOW"),
        "harbor":((241,167,81),(28,80,90),SEA,"HARBOR"),
        "express":((187,65,44),GREEN,BROWN,"EXPRESS")
    }[k]
    d.rectangle((1,1,30,46),fill=bg)
    d.ellipse((15,5,26,16),fill=GOLD if k!="hollow" else CREAM)
    if k=="harbor":
        d.rectangle((1,23,30,36),fill=far)
        d.polygon([(3,28),(28,28),(23,33),(8,33)],fill=BROWN)
        d.line((15,8,15,28),fill=BLACK)
        d.polygon([(16,9),(16,26),(27,26)],fill=CREAM)
        d.polygon([(14,14),(5,26),(14,26)],fill=RED)
        for x,y in ((3,34),(20,35),(24,25),(7,32)):d.line((x,y,x+4,y),fill=ICE)
    else:
        d.polygon([(1,18),(9,7),(23,26),(30,15),(30,37),(1,37)],fill=far)
        d.polygon([(4,15),(9,7),(15,15),(11,13),(9,16),(7,13)],fill=CREAM)
        for x,y in [(3,22),(7,18),(12,24),(22,25),(27,20)]:
            d.rectangle((x,y+4,x,35),fill=mid)
            for h in (2,5,8):d.polygon([(x,y+h-3),(x-h//2,y+h+1),(x+h//2,y+h+1)],fill=mid)
        d.polygon([(1,29),(30,33),(30,39),(1,39)],fill=mid)
        if k=="hollow":
            d.rectangle((11,22,20,32),fill=BLACK)
            d.polygon([(8,24),(15,14),(23,24)],fill=BLACK)
            for x in (12,17):d.rectangle((x,25,x+1,27),fill=GOLD)
            d.rectangle((15,29,16,32),fill=RED)
        if k=="express":
            d.rectangle((4,20,22,29),fill=BLACK)
            d.rectangle((4,16,12,24),fill=BLACK)
            d.rectangle((6,18,10,21),fill=GOLD)
            d.rectangle((18,14,20,21),fill=BLACK)
            d.line((4,26,24,26),fill=RED,width=2)
            for x in (5,12,19):d.ellipse((x,28,x+4,32),fill=BLACK,outline=GOLD)
            for x,y in ((17,10),(12,7),(6,4)):d.ellipse((x,y,x+4,y+2),fill=CREAM)
    d.rectangle((1,37,30,46),fill=CREAM if len(name)==8 else BLACK)
    letters(d,16,40,name,BLACK if len(name)==8 else CREAM)
    return img

def timetable():
    img=Image.new("RGB",(48,32),BLACK)
    d=ImageDraw.Draw(img)
    letters(d,24,2,"DEPARTURES",GOLD)
    for j,label in enumerate(("LOCAL","EXPRESS","MAIL")):
        y=10+7*j
        d.line((1,y-2,46,y-2),fill=GREEN)
        letters(d,5,y,str(j+1),GOLD)
        letters(d,11+(len(label)*4-1)//2,y,label,CREAM)
        d.rectangle((42,y+1,44,y+3),fill=ICE)
    return img

def texture_panel(k):
    horizontal=k=="edge"
    def pixel(x,y):
        if horizontal:
            v=(x//8+y//8)%2
            if y<3:return worn(GOLD,x,y,0 if (x+y)%6<4 else -25)
            if y==3 or y==11 or (x+4*v)%8==0:return BLACK
            return worn((126,119,105),x,y)
        bg={"green":GREEN,"cream":CREAM,"red":RED,"slate":(58,71,81)}[k]
        v=-34 if x in (0,8) else 17 if x in (1,9) else 0
        if k=="slate":v=-32 if y%8==0 or (x+(y//8)*4)%8==0 else 12 if y%8==1 else 0
        return worn(bg,x,y,v)
    return paint(16,pixel)

def arrow(load):
    img=Image.new("RGB",(16,16),GREEN if load else BROWN)
    d=ImageDraw.Draw(img)
    d.rectangle((0,0,15,15),outline=BRASS)
    d.polygon([(7,2),(13,9),(9,9),(9,13),(6,13),(6,9),(2,9)],fill=GOLD if load else ICE)
    return img if load else img.transpose(Image.Transpose.ROTATE_180)

def textures():
    out={}
    for k,rgb in [(T,GREEN),(M,ICE),(V,(131,34,42))]:out[k]=paint(16,lambda x,y:worn(rgb,x,y,(noise(x//3,y//3)-50)//4))
    for label in SIGNS:out["depot_sign_"+label.lower()]=enamel(label,RED if label in ("EXIT","MAIL") else GREEN)
    for q in range(48):out["depot_time_"+str(q)]=face(q)
    for k in POSTERS:out["depot_poster_"+k]=poster(k)
    for k in ("edge","green","cream","red","slate"):out["depot_tile_"+k]=texture_panel(k)
    out["depot_departures"]=timetable()
    out["depot_load"]=arrow(True)
    out["depot_unload"]=arrow(False)
    out["depot_stop"]=enamel("STOP",RED)
    return out

def signface(x,y,z,w,h,art):
    return b(x,y,z,w,h,.21,panel(T,"north","depot_"+art))

def stop():
    # Inset enamel panels are textured directly on the cube so adjacent rails never clip them.
    return [box(0,0,0,16,16,16,{"*":"depot_stop!","up":"depot_tile_slate!","down":I},cull=True)]

def chute(load):
    tint=T if load else V
    p=[b(8,0,8,15.8,1.6,15.8,K),b(8,1.6,8,14.91,10.8,14.9,tint),
       b(8,12.4,8,15.76,1.14,15.76,I),b(8,13.54,8,11.9,.16,11.9,panel(K,"up","depot_"+("load" if load else "unload"))),
       b(8,3.19,.48,12.3,7.81,.4,K),b(8,3.76,.24,10.51,1.06,.19,B),b(8,6.23,.23,6.61,4.21,.17,H)]
    for x in (2.68,13.32):
        p+=[b(x,1.6,.32,.99,10.8,.48,G),b(x,13.54,8,.59,1.12,13,I)]
    for z in (3,7,11,14):p.append(b(8,2,z,15.06,.79,.83,B))
    p+=studs(8,6.9,.17,5.24,3.4)
    return p

def signal(aspect):
    p=[b(8,0,8,6.8,.77,5.8,I),b(8,.77,8,3,2,3,K),b(8,2.77,8,1.27,5,1.27,L),
       b(8,4.4,8,1.35,1.4,1.35,V),b(8,6.3,8,4.9,9.42,2.3,K)]
    for v,t in ((1,"leaf"),(2,Y),(3,F)):
        y=5.03+v*3
        p+=[b(8,y-1,6.81,2.42,2.22,.43,I),b(8,y-.8,6.47,1.97,1.85,.29,t if v==aspect else D,glow=14 if v==aspect else 0),
            b(8,y+1.14,5.63,3.19,.31,2.76,K)]
    return p

def board(aspect):
    t=[K,"leaf",Y,F][aspect]
    p=[b(8,6.1,8,15.94,9.44,1.76,T),b(8,15.54,8,16,.42,2.31,G),
       signface(8,6.74,7.05,14.89,8.46,"departures"),b(8,5.2,7.38,2.02,1.07,.8,t,glow=13 if aspect else 0)]
    for x in (1.62,14.38):
        p+=[b(x,0,8,2.86,.69,3.52,K),b(x,.69,8,.94,5.41,1.2,T),b(x,5.36,8,1.27,.71,1.44,G)]
    return p

def bench(cw,ccw):
    p=[b(8,5.83,8,16,1.45,11,W),b(8,7.28,7.58,16,.72,10.14,V),
       b(8,8,13,16,7.58,1.44,T),b(8,10,12.21,16,.32,.19,G),b(8,15.58,13,16,.42,1.75,H)]
    for x in (2,14):
        for z in (3.7,12.35):p+=[b(x,0,z,.98,5.83,1.04,K),b(x,0,z,1.41,.59,1.49,B)]
        p.append(b(x,12.74,12.19,.49,.49,.33,G))
    for x,join in ((15.31,cw),(.69,ccw)):
        if not join:p+=[b(x,8,4,.68,3.06,.68,K),b(x,11,8.25,1.21,.67,9.28,H)]
    return p

def clock(q):
    return [b(8,1,13.67,14,14,2.8,T),b(8,.58,13.67,14.82,.51,3.24,G),
            b(8,15,13.67,14.82,.51,3.24,G),signface(8,1.23,12.2,13.54,13.54,"time_"+str(q))]

def sign(label):
    pic="depot_sign_"+label.lower()+"!"
    return [b(8,5.02,13,15.94,6.92,.8,{"*":T,"north":pic,"south":pic}),
            b(2,11.94,13,.38,4.06,.38,B),b(14,11.94,13,.38,4.06,.38,B)]

def framed(k):
    return [b(8,.37,14.92,10.84,15.26,1.62,W),b(8,.82,14.04,9.98,14.37,.21,G),
            signface(8,1.09,13.87,9.46,13.82,"poster_"+k)]

def suitcase(x,y,z,w,h,d,t):
    p=[b(x,y,z,w,h,d,t),b(x,y+h*.49,z,w+.06,.28,d+.07,C)]
    for s in (-1,1):
        a=x+s*w*.31
        p+=[b(a,y+.04,z,.72,h+.04,d+.19,H),b(a,y+h*.43,z-d/2-.11,.84,1,.21,G),
            b(x+s*1.33,y+h,z,.39,.98,.42,B)]
        for v in (y+.12,y+h-.86):
            p.append(b(x+s*(w/2-.49),v,z-d/2,.89,.72,.14,B))
    return p+[b(x,y+h+.98,z,3.05,.42,.53,W),b(x+1,y+h*.59,z-d/2-.06,1.41,.86,.12,P)]

def cases():
    return suitcase(8,0,8,14,5,9,T)+suitcase(7.6,5,7.5,10,4.3,7,V)+hatbox(8,9.3,7,3.39)

def hatbox(x,y,z,r):
    return (disk(x,y,z,r-.25,3.22,M)+disk(x,y+3.22,z,r,.38,G)+disk(x,y+3.6,z,r,.78,T)
            +[b(x,y+1.64,z-r+.23,1.36,1.69,.21,B),b(x,y+4.38,z,1.08,.09,2.72,H)])

def trolley():
    p=[b(8,2.54,8,15.47,.96,10.8,W),b(8,2.42,8,15.68,.33,11.02,G)]
    for z in (3.21,12.79):
        p+=[b(14.92,3.5,z,.8,9.36,.8,B),b(14.92,12.86,z,.88,.8,.88,G)]
        for x in (3,13):
            p+=[b(x,0,z,2.12,2.8,1,K),b(x,.61,z,2.84,1.58,1.02,K),b(x,.94,z,.81,.93,1.15,G)]
    return p+[b(14.92,12.86,8,.75,.8,8.74,H)]+suitcase(7.19,3.5,8,12.4,4.2,8.81,V)+suitcase(8,7.7,8,9,3.77,6.63,T)

def parcel(x,y,z,w,h,d,t,r):
    return [b(x,y,z,w,h,d,t),b(x,y+.08,z,.55,h+.01,d+.08,r),b(x,y+.12,z,w+.08,h+.04,.54,r),
            beam(x-.6,y+h+.46,z,1.29,.39,.47,r,"z",-22.5),beam(x+.6,y+h+.46,z,1.29,.39,.47,r,"z",22.5),
            b(x+1.42,y+h+.06,z+1.21,1.58,.13,1.11,L)]

def parcels():
    return parcel(8,0,8,13,4,10,H,V)+parcel(5.15,4,9,6.99,5,6,P,T)+parcel(12,4,7.6,5.02,3,7,V,P)

def cap():
    return (disk(8,0,8,4.82,1.47,K)+disk(8,1.47,8,4.91,.49,G)+disk(8,1.96,8.31,5.45,1.71,T)
            +[b(8,.22,3,6.61,.51,4.33,D),b(8,.74,1.19,5.2,.21,.59,K),
              b(8,2.1,2.77,1.21,1.47,.22,G),b(8,2.51,2.61,2.54,.54,.16,G)])

def tickets():
    p=[b(6,0,9,6.5,1.2,6,B),b(6,1.2,9,5,4.78,5,L),b(6,1.67,9,5.64,3.86,5.05,L),
       b(6,2.92,9,1.22,1.42,5.32,W),b(6,0,4,4.94,.16,5.41,P)]
    for z in (2,4.35,6.41):
        p+=[b(6,.16,z,4.47,.11,.23,V),b(5,.16,z+.61,1.39,.11,.28,K)]
    return p+[b(11,0,8,2.1,.35,5.82,I),b(11,1.18,8,1.64,.52,5.26,T),b(11,.35,10.22,1.4,.83,.7,G)]

def booth(grille):
    p=[b(8,0,8,16,1.06,15.81,K),b(8,1.06,8.4,16,12.18,14.79,T),
       b(8,13.24,8,16,.58,16,B),b(8,13.82,8,16,2.18,16,W),
       b(8,2,.96,12.63,9.48,.34,G),b(8,2.29,.73,12.03,8.9,.17,T)]
    if grille:
        p=[b(8,14.91,8,16,1.09,2.02,W),b(8,12.03,8,8.55,2.88,.62,panel(T,"north","depot_sign_tickets")),
           b(8,11.42,8,15.89,.59,.55,G)]
        for x in (1,3,5,7,9,11,13,15):
            h=0 if x<5 or x>11 else 5.5
            p.append(b(x,h,8,.43,14.91-h,.43,B))
        p.append(b(8,5.5,8,10.11,.39,.58,B))
    return p

def scale():
    return (disk(8,0,8,5.61,1,T)+disk(8,1,8,3.28,4.5,V)+disk(8,5.5,8,1.56,.89,B)
            +[b(8,6.39,8,12.06,.52,9.15,G),signface(8,1.19,4.51,4.07,4.07,"time_29")]
            +parcel(8,6.91,8,7.2,3.51,5.94,H,P))

def news():
    p=[b(8,0,8,14,1,8,W),b(8,1,11.5,13.6,14,.8,T)]
    for j in range(3):
        z=4.8+2.1*j
        y=1+j*4
        p.append(b(8,1,z,13.1,y,.71,W))
        for n,k in enumerate(POSTERS):
            x=3.5+n*3
            p+=[b(x,y,z+.77,2.83,4.48,.66,P),signface(x,y+.8,z+.4,2.62,3.41,"poster_"+POSTERS[(n+j)%4])]
        p.append(b(8,y+.71,z,13.17,.31,.75,G))
    return p

def pillar(top):
    p=[b(8,0,8,2.38,16,2.38,T)]
    if top:
        p.append(b(8,14.72,8,16,1.28,3,T))
        for s in (-1,1):
            p+=[beam(8+s*4.24,11.44,8,9,.94,1.24,T,"z",45*s),
                b(8+s*2.31,12.62,8,.75,2.1,.98,G),
                b(8+s*4.52,14.32,8,.91,.4,1.42,B)]
        for y in (4.71,14.08):p.append(b(8,y,8,3.13,.56,3.13,G))
    else:
        p+=[b(8,0,8,5.86,.67,5.86,K),b(8,.67,8,4.64,5.11,4.64,T),
            b(8,5.78,8,5.16,.55,5.16,B),b(8,6.33,8,3.42,.88,3.42,T),
            b(8,7.21,8,3.14,.38,3.14,G)]
    return p

def awning():
    p=[b(8,0,8,16,.84,16,T),b(8,.84,8,16,.49,16,B),b(8,1.33,8,16,.48,16,M)]
    for x in (2,6,10,14):p.append(b(x,1.81,8,.41,.46,16,T))
    return p

def lamp(hanging):
    p=[b(8,4.46,8,5.72,.58,5.72,T),b(8,5.04,8,4.76,5,4.76,Y,glow=15),
       b(8,10.04,8,6.68,.53,6.68,G),b(8,10.57,8,5.48,.52,5.48,T),b(8,11.09,8,3.99,.76,3.99,T)]
    for x in (5.55,10.45):
        for z in (5.55,10.45):p.append(b(x,5.04,z,.46,5,.46,K))
    if hanging:return p+[b(8,11.85,8,.77,4.15,.77,B),b(8,15.41,8,3,.59,3,T),b(8,3.53,8,.89,.93,.89,G)]
    return p+[b(8,0,8,4.62,.68,4.62,K),b(8,.68,8,1.36,3.78,1.36,T),
              b(8,2.83,8,1.98,.43,1.98,G),b(8,11.85,8,1.26,1.17,1.26,G)]

def mailbag(x,z,h,t):
    return (disk(x,0,z,3.28,h*.67,t)+disk(x,h*.67,z,2.76,h*.11,t)
            +disk(x,h*.78,z,1.31,h*.1,W)+disk(x,h*.88,z,2.13,h*.12,t)
            +[b(x,h*.36,z-3.32,2.93,1.71,.23,P),b(x,h*.44,z-3.47,2,.28,.12,V)])

def bell():
    return (disk(8,0,8,3.66,.62,W)+disk(8,.62,8,3.17,.32,B)+disk(8,.94,8,2.86,1.41,G)
            +disk(8,2.35,8,2.36,.75,G)+disk(8,3.1,8,1.51,.47,G)
            +[b(8,3.57,8,.47,.82,.47,I),b(8,4.39,8,1.24,.46,1.24,I)])

def mail_slot():
    return (disk(8,0,8,5.26,1,K)+disk(8,1,8,4.43,12,V)+disk(8,13,8,5.36,.45,G)
            +disk(8,13.45,8,5.42,1.15,V)+disk(8,14.6,8,4.41,.82,V)+disk(8,15.42,8,2.86,.52,V)
            +[signface(8,6.37,3.48,4.89,2.28,"sign_mail"),b(8,10.08,3.46,4.32,.74,.24,D),
              b(8,10.82,3.03,4.53,.29,1.28,G),b(8,3.11,3.48,2.65,1.77,.23,L)])

def tile(k):
    tex="depot_tile_"+k+"!"
    if k=="edge":tex={"*":"depot_tile_slate!","up":tex}
    return [box(0,0,0,16,16,16,tex,cull=True)]

LIST=[
 ("station_bed","Railway Station Bed","rail stone_bricks redstone clock","station",stop),
 ("signal","Platform Signal","redstone_torch iron_bars green_dye rail","indicator",lambda:signal(0)),
 ("board","Departures Board","oak_sign clock green_dye rail","indicator",lambda:board(0)),
 ("loader","Wagon Loader","hopper iron_ingot green_dye rail","loader",lambda:chute(True)),
 ("unloader","Wagon Unloader","hopper iron_ingot red_dye rail","unloader",lambda:chute(False)),
 ("bench","Connecting Station Bench","spruce_stairs red_wool green_dye rail","bench",lambda:bench(False,False)),
 ("clock","Brass Station Clock","clock gold_nugget green_dye rail","clock",lambda:clock(24)),
 ("cases","Stacked Travel Cases","leather chest red_dye rail","prop",cases),
 ("suitcase","Leather Suitcase","leather chest brown_dye rail","prop",lambda:suitcase(8,0,8,13,7,8,H)),
 ("hatbox","Mint Hatbox","leather paper cyan_dye rail","prop",lambda:hatbox(8,0,8,4.96)),
 ("trolley","Porter's Luggage Trolley","@railway_cases iron_nugget spruce_slab","prop",trolley),
 ("parcels","Express Parcels","paper string chest rail","prop",parcels),
 ("cap","Stationmaster's Cap","green_wool black_wool gold_nugget rail","prop",cap),
 ("tickets","Ticket Roll and Punch","paper iron_nugget red_dye rail","prop",tickets),
 ("counter","Ticket Counter","spruce_planks green_dye gold_nugget rail","prop",lambda:booth(False)),
 ("grille","Brass Ticket Grille","iron_bars gold_nugget paper rail","prop",lambda:booth(True)),
 ("scale","Parcel Scale","@railway_parcels iron_ingot gold_nugget","prop",scale),
 ("news","Station News Rack","bookshelf paper green_dye rail","prop",news),
 ("sacks","Railway Mail Sacks","string paper brown_wool rail","prop",lambda:mailbag(4,8,12,H)+mailbag(11.6,7,8,L)),
 ("postbox","Scarlet Platform Postbox","iron_ingot paper red_dye rail","iron",mail_slot),
 ("desk_bell","Railway Ticket Bell","gold_nugget spruce_slab iron_nugget rail","counter_bell",bell),
 ("column","Platform Canopy Column","iron_ingot green_dye stone_slab rail","iron",lambda:pillar(False)),
 ("truss","Platform Canopy Truss","iron_ingot green_dye iron_bars rail","iron",lambda:pillar(True)),
 ("roof","Mint Standing Seam Canopy","copper_ingot cyan_dye iron_nugget rail","iron",awning),
 ("lamp","Platform Post Lamp","lantern green_dye iron_nugget rail","light",lambda:lamp(False)),
 ("pendant","Hanging Platform Lamp","lantern green_dye gold_nugget rail","light",lambda:lamp(True)),
 ("edge","Yellow Line Platform Edge","stone_bricks yellow_dye rail","paving",lambda:tile("edge")),
 ("slate","Platform Slate Setts","stone_bricks gray_dye rail","paving",lambda:tile("slate")),
]
for k,name,dye in [("cream","Clotted Cream","white"),("green","Station Green","green"),("red","Carriage Red","red")]:
    LIST.append((k,name+" Matchboard","spruce_planks "+dye+"_dye rail","tile",lambda k=k:tile(k)))
for i,label in enumerate(SIGNS):
    title="Platform "+label if label.isdigit() else label.title()
    dye=("white orange magenta light_blue yellow lime red purple blue green pink gray".split())[i]
    LIST.append(("sign_"+label.lower(),title+" Enamel Sign","oak_hanging_sign "+dye+"_dye rail","sign",lambda l=label:sign(l)))
for k,name,dye in zip(POSTERS,["Meridian Peaks","The Hollow","Harbor Crossing","Winter Express"],["cyan","purple","orange","red"],strict=True):
    LIST.append(("poster_"+k,name+" Travel Poster","painting "+dye+"_dye rail","sign",lambda k=k:framed(k)))

def names():
    return {"railway_"+v[0] for v in LIST}

def variants(key,kind,states,facing,base,save):
    if kind in ("tile","station"):
        states[""]={"model":base}
    elif kind=="clock":
        for n in range(48):facing(",quarter="+str(n),base if n==24 else save("_"+str(n),clock(n)))
    elif kind=="indicator":
        for n in range(4):facing(",aspect="+str(n),base if not n else save("_"+str(n),(board if key=="board" else signal)(n)))
    elif kind=="bench":
        for a in (False,True):
            for c in (False,True):
                part=save("_"+str(int(a))+str(int(c)),bench(a,c)) if a or c else base
                facing(f",clockwise={str(a).lower()},counterclockwise={str(c).lower()}",part)
    else:facing("",base)

def generate(write,assets,data):
    art=assets/"textures/block/home"
    art.mkdir(parents=True,exist_ok=True)
    for name,img in textures().items():
        if img.width!=img.height:img=img.resize((64,64),Image.Resampling.NEAREST)
        save_rgba(img, art/(name+".png"))
    import transport_sets
    transport_sets.generate(write,assets,data,LIST,"railway_","railway",variants)

def chapter():
    def page(title,key,*text):
        return dict(title=title,icon="jugcraft:railway_"+key,text=list(text))
    pages=[
        page("Make a stop","station_bed",
             "Put a Railway Station Bed directly under a level rail. Use its side with an empty hand to name the stop and set boarding time. A moving locomotive stops here from either direction. Give it a straight approach.",
             "The default is ten seconds, then automatic departure. A parked engine still needs a driver. Set boarding to signal only for a through line. Power the bed to hold traffic."),
        page("Set departures","board",
             "Choose a service interval and the first departure by quarter hour. Trains wait for boarding to finish and the next matching world time. With a frozen sky, use on demand.",
             "Put a board or signal one to four blocks directly north, east, south or west of the bed, at rail height or one block higher. Keep the nearest stop unambiguous. Use either to read or edit the schedule."),
        page("Read the platform","signal",
             "Dark means there is no usable connection. Green means clear, amber means boarding and red means hold. These show the local stop only. Leave room between trains.",
             "The wall clock follows world time in quarter hours. Use it for the exact railway time. Set a matching clock over each platform."),
        page("Move goods","loader",
             "Crouch and use either freight machine on a cargo wagon to allow automatic transfers. Repeat to turn them off. Align the stopped wagon two blocks in front of the machine. Place the machine at rail height or one higher.",
             "Put storage against the back. Green loads the wagon. Red unloads it. Allow a second per sixteen items and extra time for mixed goods. Power pauses the machine."),
        page("Sort deliveries","unloader",
             "Use an item on the machine to filter by item type. Crouch with an empty hand to clear. Check the setting with an empty hand. Leave room in the destination.",
             "Position each machine for the wagon when the engine sits over the bed. Test with a few items before setting a timetable."),
        page("Furnish a station","bench",
             "Join benches facing the same way. Raise green columns under trusses and mint roofing. Mark the boarding side with yellow edging. Hang numbered signs and a pair of lamps above each exit.",
             "Make a ticket window with a counter and grille. Give the parcels office a trolley, scales and mail sacks. Tickets, mail, luggage and posters are scenery."),
    ]
    for page_,entries in zip(pages[-2:],(LIST[5:26],LIST[26:]),strict=True):
        page_["steps"]=[dict(item="jugcraft:railway_"+k,label=title) for k,title,*_ in entries]
    pages.append(dict(title="Lay a broad curve",icon="jugcraft:rail_bender",text=[
        "Use a Rail Bender on the first support. North is up on the survey. Change the heading, turn and size until the gold start and both exits line up. A 5 by 5 bend uses nine ordinary rails. A 9 by 9 bend uses seventeen.",
        "Provide solid support under the highlighted cells and leave them empty. Connect straight track at both ends. Leave clearance for the car bodies. Put stops on straight track.",
        "Breaking a piece returns one rail. Repair from the original start with the same heading, size and turn. The bender fills only gaps. Jugcraft trains follow the smooth curve. Ordinary carts use the underlying rail directions."]))
    return dict(title="Railway Stations",icon="jugcraft:railway_station_bed",pages=pages)
