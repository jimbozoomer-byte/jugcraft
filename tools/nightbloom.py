"""Painted Nightbloom parlor. Run from the checkout root with Pillow."""
from itertools import product
from room_collection import Room
from christmas_fireside import move
from nightbloom_paint import styles,art
from math import sin,cos,pi

room=Room('nightbloom',styles,art())
b=room.b
light=[dict(lit=True),dict(lit=False)]
def card(x,y,z,w,h,m,turn=None,glow=0):
    b(x,y,z,w,h,.035,m,turn,only=('north','south'),glow=glow)
def cross(x,y,z,w,h,m,glow=0):
    for a in (-45,45):card(x-w/2,y,z,w,h,m,('y',a,x,y,z),glow)
def trim(x,y,z,w,h,mat='inlay'):
    b(x,y,z,w,.55,.26,mat);b(x,y+h-.55,z,w,.55,.26,mat)
    for u in (x,x+w-.55):b(u,y+.55,z,.55,h-1.1,.26,mat)
def post(x,y,z,h,mat='oak'):
    b(x+.32,y,z+.32,1.96,h,1.96,mat)
    for yy in (y+.3,y+h-2):b(x,yy,z,2.6,.78,2.6,mat)
    b(x+.05,y+h,z+.05,2.5,1.15,2.5,mat,('y',45,x+1.3,y+h,z+1.3))
def feet(w,d):
    for x in (1.3,w-3.7):
        for z in (1.3,d-3.7):
            b(x,0,z,2.4,3.4,2.4,'oak',('z',9 if x>w/2 else -9,x+1.2,2,z))
            b(x-.06,.3,z-.06,2.52,.56,2.52,'inlay')
def drape(right):
    b(.3,44.4,13.55,15.4,1.33,1.5,'oak')
    for x in (1.55,14.45):b(x-1,44.06,13.27,2,2,2,'inlay',('z',45,x,45,14))
    # Painted pleats determine the hem. A second fabric face gives the swag depth.
    b(.18,1.9,13.24,15.64,43,1.35,'right' if right else 'left',only=('north','south'))
    b(.25,32.33,12.12,15.5,12.65,1.1,'swag',only=('north','south'))
    b(.25,44.92,12.12,15.5,.21,2.48,'plum')
    # Fold the outer return back to the wall and bring the velvet lining forward.
    edge=.55 if right else 14.64
    b(edge,2.7,13.32,.81,41.6,2.41,'plum')
    b(edge,15.36,12.8,.81,17.22,.51,'plum')
    b(edge,3.5,12.78,.81,9.32,.54,'plum')
    x=3.1 if right else 12.9
    b(x-2.7,12.85,13.01,5.4,2.1,1.73,'gilt',('z',-8 if right else 8,x,14,14))
    b(x-.34,10.76,12.91,.68,2.46,.66,'gilt')
    b(x-.72,9.74,12.78,1.44,1.21,.91,'gilt')
def bed(left,right):
    # +X is right when standing at the foot and looking north.
    for z in (0,16):
        b(0,3,z,16,3,16,'oak')
        b(0,6,z,16,3,16,'plum')
        for x,joined in ((0,left),(13.4,right)):
            if not joined:post(x,0,0 if z==0 else 29.4,22 if z==0 else 13)
    b(0,8.98,2,16,.23,13.99,'satin')
    b(0,9,16,16,.96,15.89,'plum')
    b(0,9.96,16,16,.55,3.25,'satin')
    b(1.52,9.21,4,12,1.85,8,'silk',('x',-9,8,10,8),faces={'up':'tuft'})
    b(0,8.9,.24,16,9.55,1.6,'oak')
    b(.05,10.4,1.84,15.9,6.8,.28,'plum',faces={'south':'panel'})
    b(0,4,30.4,16,4.26,1.6,'oak')
    if left!=right:
        # The two halves meet at the crest. South UVs run in increasing X.
        motif='foot_half' if right else 'foot_reverse'
        b(0,7.25,31.12,16,6.2,.84,motif,only=('north','south'))
        # The reverse face reads left to right from the other side.
        e=room.paint.elements[-1]
        tex,uv=room.paint.uv('foot_reverse' if right else 'foot_half',16,6,0,False)
        e['faces']['north']=dict(texture='#'+tex,uv=uv)
        u=14.6 if right else 0
        b(u,11.52,31.01,1.4,1.38,1.03,'ebony')
    b(.02,4.51,31.96,15.96,3,.04,'plum')
    for x,joined in ((0,left),(16,right)):
        if joined:
            u=0 if x==0 else 10
            b(u,18.45,.28,6,2.42,1.51,'oak')
            b(u+.12,20.87,.17,5.76,.83,1.73,'inlay')
            b(.1 if x==0 else 14.1,17.88,1.81,1.8,1.8,.34,'inlay',('z',45,1 if x==0 else 15,18.78,2))
    if not left and not right:
        b(3,18.45,.28,10,2.42,1.51,'oak')
        b(3,20.87,.17,10,.83,1.73,'inlay')
    for x,joined in ((0,left),(15.62,right)):
        if not joined:b(x,5.4,16,.38,4.52,13.35,'silk')
def bed_parts(es,choice):
    halves=[[],[]]
    for e in es:
        n=int(e['from'][2]>=16)
        assert n or e['to'][2]<=16
        halves[n].extend(move([e],0,0,-16*n))
    return [(dict(part=k),half) for k,half in zip(('head','foot'),halves)]
def rug(north,east,south,west):
    mask=sum(1<<i for i,joined in enumerate((north,east,south,west)) if not joined)
    b(0,0,0,16,1,16,'ebony',faces={'up':'rug'+str(mask)})
def loveseat():
    feet(32,16)
    b(.65,3,1,30.7,2,14,'ebony')
    for x in (3,16):
        b(x,5,1.18,12.98,3,10.7,'silk',faces={'up':'tuft'})
        card(x+3,2.1,.94,7,2.7,'scroll')
    tilt=('x',9,16,8,12)
    b(.92,4.9,11.77,30.16,13.45,2.33,'oak',tilt)
    for x in (2,16):
        b(x,7.83,11.01,13.98,9.46,1.02,'plum',tilt,faces={'north':'panel'})
    b(2,18.35,11.75,28,.68,2.37,'inlay',tilt)
    for x in (.62,28.78):
        b(x,5,1.34,2.6,5,10.98,'plum')
        b(x-.6,9.72,1,3.8,2.3,11.6,'silk')
        b(x-.03,9.48,.89,2.66,2.66,.32,'plum',('z',45,x+1.3,10.81,1))
        b(x+.86,10.36,.65,.88,.88,.25,'inlay')
def ottoman():
    feet(16,16)
    b(1,2.23,1,14,2,14,'oak')
    b(.8,4.23,.8,14.4,2.77,14.4,'silk',faces={'up':'tuft'})
    for z in (.96,15.01):card(4,1.3,z,8,2.9,'scroll')
    for x in (.96,15.01):card(x-4,1.3,8,8,2.9,'scroll',('y',90,x,1,8))
def sideboard(open):
    feet(48,16)
    b(0,3,1,48,1.16,14,'ebony');b(0,14.5,.76,48,1.5,14.48,'oak')
    for x in (0,16,32):
        b(x,4.16,2.8,16,10.34,12.2,'ebony')
        z=.08 if open else 1.26
        b(x+.42,4.53,z,15.16,9.54,3,'plum',faces={'north':'drawer'})
        b(x+6.52,8.91,z-.24,2.96,.79,.35,'ebony')
def table(tray,lit):
    for x in (4,10):
        for z in (4,10):b(x,.06,z,2,7.65,2,'oak',('z',23 if x>8 else -23,x+1,6,z))
    b(.44,6.7,.44,15.12,1,15.12,'ebony')
    b(0,7.7,0,16,1.3,16,'oak',faces={'up':'marquetry'})
    if tray:
        start=len(room.paint.elements)
        candle_tray(lit)
        room.paint.elements[start:]=list(move(room.paint.elements[start:],0,9,0))
def throne():
    for x in (.55,13.25):
        for z in (1,12.4):b(x,0,z,2.2,7,2.2,'gilt')
        b(x,6,1,2.2,6,2.2,'gilt')
        b(x,11.85,2,2.2,1.45,10.5,'gilt')
        card(x-.35,10,.92,3,3.6,'curl')
    b(.7,4,1,14.6,1.6,13.6,'gilt')
    b(1.36,5.6,1.16,13.28,2.4,11.6,'silk',faces={'up':'tuft'})
    b(.7,5,12.1,14.6,22.1,2.56,'gilt')
    for y in (8,17.15):
        b(2,y,11.76,12,9.1,.36,'plum',faces={'north':'panel'})
        b(2.17,y,14.65,11.66,9.1,.09,'plum',faces={'south':'panel'})
    trim(2,7.74,14.74,12,18.7,'gilt')
    for x in (1,13.6):b(x,12,11.54,1.4,14.99,.57,'gilt')
    card(.5,26,12.27,15,5.93,'crown')
    for x in (3,7,11):card(x,2.39,.94,2.4,2.4,'curl')
def candle(x,y,z,lit):
    b(x-1,y,z-1,2,4.21,2,'ivory')
    b(x-.16,y+4.21,z-.16,.32,.7,.32,'ebony')
    if lit:cross(x,y+4.44,z,1.85,2.58,'flame',14)
def piano(lit):
    b(0,0,8,32,22,8,'ebony')
    for x in (.67,29.33):
        b(x,0,2,2,11,6,'oak')
        b(x-.32,0,1.63,2.64,1.21,6.37,'gilt')
        trim(x-.1,1.25,1.87,2.2,8.7,'gilt')
    b(0,10.5,1,32,2,7,'ebony')
    b(0,10.58,.92,32,.45,.09,'gilt')
    for x in (.24,30):b(x,12.5,1,1.76,1.83,7,'oak')
    for i in range(14):
        x=30-2*(i+1)
        b(x+.05,12.5,1.08,1.9,.54,6.78,'ivory')
        if i%7 not in (2,6):b(x-.54,13.04,4.3,1.08,.65,3.58,'ebony')
    for x in (13,15.6,18.2):b(x,.58,6,.76,.47,2,'gilt')
    b(0,22,7.68,32,1,8.32,'oak')
    for i in range(4):b(4+6*i,23,7.7,6,.34,8.28,'plum',faces={'up':'panel'})
    b(4,20.4,7.57,24,2.61,.43,'plum')
    b(8.9,14,6.2,14.2,.69,1.8,'oak')
    turn=('x',9,16,14.69,6)
    b(9,14.69,6,14,8.77,.58,'cedar',turn)
    for i in (0,1):b(9.27+6.73*i,14.9,5.83,6.73,8.3,.17,'paper',turn,faces={'north':'score'+str(i)})
    b(1,23,9,3,.43,3,'gilt')
    candle(2.5,23.43,10.5,lit)
def chandelier(lit):
    b(6,30.85,6,4,1.15,4,'oak')
    for side in (-1,1):
        for axis in ('x','z'):
            turn=(axis,side*20,8,30.91,8)
            for j in range(3):
                y=25.48-5.27*j
                card(6.69,y,8,2.62,5.37,'chain',turn)
                # Narrow bronze spine keeps the chains visible end-on.
                b(7.83,y,7.84,.34,5.4,.32,'gilt',turn)
        x=7.27+side*6.22
        b(x,14.6,.98,1.46,1.7,14.04,'oak')
        b(2,14.6,x,12,1.7,1.46,'oak')
    b(1.4,15.16,7.55,13.2,.58,.9,'ebony')
    b(7.55,15.16,1.4,.9,.58,13.2,'ebony')
    b(6.2,13.87,6.2,3.6,1.98,3.6,'violet',glow=14 if lit else 0)
    # A real open frame with suspended, faceted pendants of different lengths.
    for i in range(7):
        for side in range(4):
            x,z=[(2+2*i,2),(14,2+2*i),(14-2*i,14),(2,14-2*i)][side]
            if i==6:continue
            length=(8,5,10,7,9,6)[i]
            b(x-.13,14.6-length*.47,z-.13,.26,length*.47,.26,'ebony')
            cross(x,14.6-length,z,1.25,length*.56,'gem',10 if lit else 0)
    for x,z in ((8,8),(6.7,8),(9.3,8),(8,6.7),(8,9.3)):
        length=12 if x==z else 9.8
        cross(x,14-length,z,1.7,length,'gem',12 if lit else 0)
def lamp(lit):
    b(5,0,5,6,1,6,'oak');b(5.7,1,5.7,4.6,.65,4.6,'gilt')
    for x in (6,8):
        b(x,1.4,7,2,6.6,2,'ivory',('z',14 if x<8 else -14,x+1,2,8))
    b(6,7.49,6,4,1.5,4,'gilt')
    b(3.33,8.99,3.33,9.34,6.61,9.34,'plum',
      faces={k:'shade' for k in ('north','south','east','west')},glow=5 if lit else 0)
    for y in (9,15.52):b(3.24,y,3.24,9.52,.44,9.52,'gilt',glow=10 if lit else 0)
    for z in (3.2,12.79):card(3.24,7.51,z,9.52,1.49,'fringe',glow=10 if lit else 0)
    for x in (3.2,12.79):card(x-4.76,7.51,8,9.52,1.49,'fringe',('y',90,x,8,8),10 if lit else 0)
def bat_lamp(lit):
    b(5,0,5,6,1.8,6,'oak')
    b(3.5,2,3.5,9,8.6,9,'violet',faces={k:'glass_panel' for k in ('north','south','east','west')},glow=13 if lit else 0)
    for y in (1.56,10.48):b(3.19,y,3.19,9.62,.65,9.62,'oak')
    for x in (3.26,12.1):
        for z in (3.26,12.1):b(x,2,z,.64,8.63,.64,'ebony')
    b(7.34,11.12,7.34,1.32,2,1.32,'oak')
    b(7,12,7,2,2.33,2,'ebony')
    for x in (6.93,8.43):b(x,14.3,7.31,.64,1.16,.92,'oak')
    for z in (7.6,8.34):card(2.1,12.01,z,11.8,3.91,'bat')
def candle_tray(lit):
    b(3,0,3,10,1.77,10,'oak')
    b(3.45,1.77,3.45,9.1,.24,9.1,'scarlet')
    for x in (3,12.26):
        b(x,1.77,3,.74,1.08,10,'ebony')
        for z in (4.42,7.6,10.78):b(x-.07,1.14,z,.88,.6,.63,'gilt')
    for z in (3,12.26):
        b(3.74,1.77,z,8.52,1.08,.74,'ebony')
        for x in (4.42,7.6,10.78):b(x,1.14,z-.07,.6,.63,.88,'gilt')
    candle(8,2.01,8,lit)
def perfume():
    for x,z,k,m in ((5.5,7.5,1,'blush'),(11,6,.72,'violet')):
        b(x-2.42*k,0,z-2.42*k,4.84*k,5*k,4.84*k,m,faces={'north':'flacon'} if k==1 else None)
        b(x-k,5*k,z-k,2*k,2*k,2*k,m)
        b(x-1.22*k,6*k,z-1.22*k,2.44*k,.62*k,2.44*k,'gilt')
        b(x-1.26*k,7*k,z-1.26*k,2.52*k,2.52*k,2.52*k,'oak',('y',45,x,8*k,z))
def jar():
    b(5,0,5,6,4,6,'blush');b(4.85,4,4.85,6.3,.56,6.3,'gilt')
    b(5,4.56,5,6,1.19,6,'oak',faces={'up':'marquetry'})
def bouquet():
    b(5.3,0,5.3,5.4,1,5.4,'purple');b(5.76,1,5.76,4.48,4.8,4.48,'violet')
    b(5.34,5.8,5.34,5.32,.85,5.32,'purple')
    for i,(dx,dz,h) in enumerate([(-4,-1,11),(3,-2,10),(-2,2,13),(2,2,12),(0,-.5,14),(4,1,13),(-3,-3,9)]):
        from math import atan,degrees,hypot
        angle=-degrees(atan(dx/(h-6)))
        b(7.77,6,7.8+dz*.56,.46,hypot(dx,h-6),.4,'leaf',('z',angle,8,6,8))
        cross(8+dx*.62,7.3,8+dz*.6,4.6,4,'leaf')
        cross(8+dx,h-1.4,8+dz,4.1,3.4,'petal' if i%2 else 'orchid')
        b(7.59+dx,h-.42,7.59+dz,.82,.84,.82,'yellow')
def pedestal():
    b(2,0,2,12,1.34,12,'oak',faces={'up':'marquetry'})
    b(4,1.34,4,8,1.1,8,'plum')
    b(4.72,2.44,4.72,6.56,1.48,6.56,'inlay')
    b(5.43,3.92,5.43,5.14,9.41,5.14,'ebony')
    b(4.38,13.33,4.38,7.24,1,7.24,'inlay')
    b(1,14.33,1,14,1.67,14,'oak',faces={'up':'marquetry'})
def pumpkins(lit):
    for i,m in enumerate(('pumpkin','squash','yellow')):
        w=14-i*2;x=8-w/2;y=i*10
        turn=('y',(0,-11,8)[i],8,y,8)
        b(x,y,x,w,10,w,m,turn)
        card(x,y,x-.03,w,10,m+str(lit),turn,8 if lit else 0)
    b(7,29.81,7,2,2.07,2,'leaf',('z',-12,8,30,8))

def generate():
    def add(key,title,*args,**kw):room.piece('nightbloom_'+key,'Nightbloom '+title,*args,**kw)
    W='dark_oak_planks';V='purple_wool';G='gold_nugget';P='pink_dye';T='torch'
    for side in ('left','right'):
        add(side+'_drape',side.title()+' Velvet Curtain',lambda:drape(side=='right'),
            ('SSS/VV /GV ' if side=='left' else 'SSS/ VV/ GV'),dict(S='stick',V=V,G=G),dims=(1,3,1),
            hint='Place the hem against a wall. The rod needs support behind it or above it, two blocks up.')
    add('bed','Carved Bed',bed,' W /VBP/WWW',dict(B='purple_bed',V=V,W=W,P='pink_wool'),
        states=[dict(left=a,right=b) for a,b in product((False,True),repeat=2)],split=bed_parts,
        master=dict(part='head'),tags=['beds'],hint='Place two facing the same way, side by side, for a double bed with two sleeping places.')
    add('damask','Damask Rug',rug,'VVV/PKP',dict(V=V,P=P,K='black_dye'),count=6,orient=False,tool=None,
        states=[dict(zip(('north','east','south','west'),s)) for s in product((False,True),repeat=4)])
    add('loveseat','Tufted Loveseat',loveseat,'VVV/WPW/S S',dict(V=V,W=W,P='pink_wool',S='stick'),dims=(2,2,1))
    add('ottoman','Tufted Footstool',ottoman,' VP/S S',dict(V=V,P=P,S='stick'))
    add('sideboard','Three-Drawer Sideboard',sideboard,'WWW/CCC/SVS',dict(W=W,C='chest',V=V,S='stick'),
        dims=(3,1,1),states=[dict(open=False),dict(open=True)],hint='Each drawer stores its own items. Leave three blocks across.')
    add('table','Inlaid Parlor Table',table,'WDW/ S /S S',dict(W=W,D='purple_dye',S='stick'),
        states=[dict(tray=a,lit=b) for a,b in product((False,True),repeat=2)],
        hint='Set a Nightbloom Candle Tray on top. Use empty-handed to toggle it. Sneak and use to pick it up.')
    add('throne','Gilt Throne',throne,'GCG/GVG/GWG',dict(G='gold_ingot',C='amethyst_shard',V=V,W=W),dims=(1,2,1))
    add('piano','Upright Piano',piano,'VCB/QKQ/WGW',dict(V=V,C='candle',B='book',Q='quartz',K='note_block',W=W,G=G),
        dims=(2,2,1),states=light,hint='Play the front and back keys with an empty hand. Sneak and use to blow out or light the candle.')
    add('chandelier','Crystal Chandelier',chandelier,' G /GCG/AAA',dict(G='gold_ingot',C='lantern',A='amethyst_shard'),
        dims=(1,2,1),reverse=True,states=light,tool='pickaxe',hint='Hang under a beam with two clear blocks below. Use either half to switch the light.')
    add('lamp','Fringed Table Lamp',lamp,'VGV/ L / W ',dict(V=V,G=G,L='lantern',W=W),states=light)
    add('bat_lantern','Bat Lantern',bat_lamp,' B /PLP/ W ',dict(B='black_wool',P='pink_stained_glass',L='lantern',W=W),states=light)
    add('candle','Studded Candle Tray',candle_tray,' C /GRG/WWW',dict(C='candle',G=G,R='red_dye',W=W),states=light)
    add('perfume','Perfume Bottles',perfume,' G /PAP/B B',dict(G=G,P=P,A='amethyst_shard',B='glass_bottle'),tool='pickaxe')
    add('vanity_jar','Vanity Jar',jar,' W / G / P ',dict(W=W,G=G,P='pink_stained_glass'),tool='pickaxe')
    add('bouquet','Orchid Bouquet',bouquet,'APA/ V ',dict(A='allium',P='pink_tulip',V='purple_stained_glass'),tool='pickaxe')
    add('pedestal','Carved Pedestal',pedestal,'WWW/ V / S ',dict(W=W,V='purple_dye',S='dark_oak_slab'))
    add('pumpkin_stack','Carved Pumpkin Stack',pumpkins,'YP/GP/PT',dict(Y='yellow_dye',G='green_dye',P='carved_pumpkin',T=T),
        dims=(1,2,1),states=light)
    room.finish()
if __name__=='__main__':generate()
