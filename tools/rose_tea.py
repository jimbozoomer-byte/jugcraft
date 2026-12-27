"""Rose tea service. The serving dishes own the changing portions. The original
foods keep their normal set-down models and nutrition everywhere else."""
from PIL import Image,ImageDraw
from furniture_paint import ramp,sprite
from room_collection import Room
from menu_meal_models import drop_buried
from model_writer import finish_closed

# Owner farming and food drawings (orchard crates, apple_pie_slice,
# sweet_berry_cookie and mooncakes). Keep the bakery's pastry, ganache, rose,
# currant and icing ramps from table_bakery.py. Porcelain and wrappers are new.
inks=dict(
    crust='a45124 d58936 f0ae51 ffd781',cake='ad753a deaa61 f1c577 ffe5ac',
    cream='b69680 cebbab e9d6c1 fff0de',berry='721331 a51736 dc2743 fc6963',
    jam='701221 95152c b61c39 e84148',blue='312055 4a398b 6152b5 9692e1',
    cocoa='441e19 592722 7d3927 9e5242',milk='844734 a96650 c98869 e3ab81',
    icing='c86284 e998b3 ffbed4 ffe4e6',glaze='bb5578 e881a5 f6aec3 ffdde1',
    china='ab718d c498a5 e1c9c7 f1e4d7',leaf='26432a 436827 80a535 b9d74e',
    lilac='60357a 9846aa c461cf f397e5',aqua='145164 23899e 4ec2ca a4e5db',
    rose='872243 b93367 e95688 ff95b0',butter='da9722 f3c34d fadd85 ffeeae',
    crystal='9e6b8d b68ca9 dfbdce f5e3e4',straw='8b1024 b71e2e e63143 ff695d')
def tile(s,m):return sprite(s.split(),ramp(inks[m]))
def art():
    out={}
    for m in inks:
        out[m]=tile('333222 322222 222221 222221 221111 111110',m)
        out[m+'top']=tile('333332 322322 322222 322222 222221 222211',m)
    for m in ('rose','aqua','lilac'):
        out[m+'paper']=tile('333333 232132 121021 121021 121021 010010',m)
    out['jamcut']=sprite('333233 222222 111111 454445 444544 111111 222122 111111'.split(),
        ramp(inks['cake']+' '+inks['jam']))
    out['bluecut']=sprite('333233 222222 111111 464454 445644 222122 222222 111111'.split(),
        ramp(inks['cake']+' '+inks['blue']))
    out['waffle']=tile('313313 121121 312213 312213 121121 212212','crust')
    out['toast']=tile('112211 122321 223322 232222 122221 011110','cake')
    out['fold']=tile('332332 323223 212212 121221 211111 110001','cream')
    out['glints']=tile('332222 3....1 2.3..1 2....1 23...1 211110','crystal')
    out['heart']=tile('.32.32. 3332222 3222221 .22221. ..221.. ...1...','rose')
    out['milkline']=tile('3333333223 3223322222 2222222222 2212221221 1222222221 2112222111 1111111110','milk')
    out['cocoafoam']=tile('22333222 23322132 32011112 32000012 21000012 21000112 22111122 12222221','milk')
    out['buttertop']=tile('33232 32232 32221 22121 21110','butter')
    out['golden']=tile('33332333 22333222 11212211 10111101','cake')
    out['piped']=tile('23332232 33223333 22332223 12223322 21122211 11111110','cream')
    out['frost']=tile('33332233 23223222 22222222 11222112 11121111','icing')
    out['cherry']=tile('2322 3321 2211 1110','berry')
    out['shine']=tile('3333332222 23.......1 2.3......1 2.3......1 2........1 2........1 2......3.1 2......3.1 2.......31 2222111110','crystal')
    return out
room=Room('sugartea',motifs=art())
def b(x,y,z,w,h,d,m,turn=None,**faces):
    if m in inks:faces.setdefault('up',m+'top')
    ink={'cream':'piped','cake':'golden','icing':'frost','berry':'cherry','milk':'milkline'}.get(m)
    if ink:
        for f in ('east','west','north','south'):faces.setdefault(f,ink)
    room.b(x,y,z,w,h,d,m,turn,faces=faces)
def disc(x,y,z,r,h,m,**faces):
    # Three pieces give the silhouette clipped corners. Keep the top continuous.
    k=r*.52
    b(x-r,y,z-k,2*r,h,2*k,m,**faces)
    for a in (-r,k):b(x-k,y,z+a,2*k,h,r-k,m,**faces)
def plate(y=0,large=False):
    w=15 if large else 12
    a=8-w/2
    b(a+1,y,a+1,w-2,.5,w-2,'glaze')
    b(a,y+.5,a,w,1,w,'china')
    for z in (a,16-a-.85):b(a,y+1.5,z,w,.65,.85,'glaze')
    for x in (a,16-a-.85):b(x,y+1.5,a+.85,.85,.65,w-1.7,'glaze')
def cherry(x,y,z,leaf=False):
    b(x-.85,y,z-.85,1.7,1.55,1.7,'berry')
    b(x-.23,y+1.45,z-.18,.42,1.55,.4,'cocoa',('z',-18,x,y+1.45,z))
    if leaf:b(x+.08,y+1.35,z-.4,1.9,.54,.92,'leaf',('z',27,x,y+1.45,z))
def cream(x,y,z):
    disc(x,y,z,1.8,.8,'cream')
    b(x-1.05,y+.8,z-1,2.35,.78,2.1,'cream',up='fold')
    b(x-.75,y+1.58,z-.37,1.26,.74,1.12,'cream',('z',15,x,y+1.58,z))
def cupcake(x=8,y=0,z=8,m='rose'):
    side={f:m+'paper' for f in ('north','south','west','east')}
    b(x-1.85,y,z-1.85,3.7,2.65,3.7,m,**side)
    b(x-2.15,y+2.65,z-2.15,4.3,.68,4.3,'cake')
    disc(x,y+3.33,z,2.45,1.35,'cream')
    b(x-1.66,y+4.68,z-1.7,3.32,.9,3.4,'cream',up='fold')
    b(x-.91,y+5.58,z-.96,2,.6,1.92,'cream')
    cherry(x+.21,y+6.18,z-.12)
def pancakes():
    for i,(x,z) in enumerate([(8,8),(7.77,8.2),(8.15,7.95),(8,8.08)]):
        disc(x,1.5+1.12*i,z,4.15,1.12,'cake',up='toast')
    disc(8,5.98,8,3.6,.43,'icing')
    for x,y,z,w,d in [(7,4.1,3.76,.95,.85),(9,5.15,3.8,.7,.95),(11.52,4.7,7,.82,1.35)]:
        b(x,y,z,w,6.2-y,d,'icing')
    for x,z,k in [(6.2,7,12),(8.1,7.6,-18)]:
        b(x,6.41,z,1.8,.72,1.8,'butter',('y',k,x+.9,6.41,z+.9),up='buttertop')
def sundae():
    disc(8,1.5,8,2.45,.55,'glaze');disc(8,2.05,8,3.3,1.2,'china')
    disc(8,3.25,8,4.1,1,'glaze')
    for x,z,y in [(6.25,7.25,4.25),(9.55,8.1,4.25),(7.6,9,5.72)]:
        disc(x,y,z,2,1.92,'icing')
        b(x-1.33,y+1.92,z-1.29,2.66,.85,2.58,'icing')
    for x,y,z in [(6,7.02,7),(9.55,7.02,8),(7.32,8.49,9)]:
        b(x-.5,y,z-1,.9,.32,2,'cocoa');b(x-.5,y-1,z-1.38,.9,1.27,.41,'cocoa')
    cherry(8,8.49,9.38)
    turn=('z',-33,10,5,8)
    for i,w in enumerate((1,2,3,3.4)):
        b(10-w/2,5+i*1.24,8-w/2,w,1.24,w,'crust',turn,north='waffle',east='waffle',up='waffle')
def slice_():
    for z,w in [(4,2),(6,4),(8,5),(10,6)]:
        b(8-w/2,1.5,z,w,3.6,2,'cake',north='bluecut',east='bluecut',west='bluecut',south='bluecut')
        b(8-w/2,5.1,z,w,.54,2,'cream')
    for i in range(4):
        b(7.45+(i%2)*.32,5.64,5.45+i*1.4,1.1,.92,1.12,'blue' if i%3 else 'jam')
def small(contents):
    for i in range(1+min(contents,3) if contents<4 else 1):plate(2.15*i)
    if contents>=4:(lambda:cupcake(y=1.5),pancakes,sundae,slice_)[contents-4]()
def quarter(i):
    # Four separate cuts read as a single lattice bake until the first piece goes.
    x=2.4+(i%2)*5.65;z=2.4+(i//2)*5.65
    b(x,1.5,z,5.55,2.42,5.55,'crust',**{f:'jamcut' for f in ('north','south','east','west')})
    b(x,3.92,z,5.55,.42,5.55,'jam')
    for t in (.1,2.41,4.72):
        b(x+t,4.34,z,.73,.38,5.55,'crust')
        b(x,4.69,z+t,5.55,.28,.73,'crust')
    if i==0:cherry(x+2.8,4.97,z+2.8,True)
def wedge(i,chocolate):
    x=(5.05,10.8,5.2,10.95)[i];z=(4.88,5.05,10.78,10.8)[i]
    turn=('y',(12,-14,-13,14)[i],x,1.5,z)
    for j,w in enumerate((1.4,2.9,4.22)):
        dz=z-2.4+j*1.6
        b(x-w/2,1.5,dz,w,.56,1.6,'crust',turn)
        b(x-w/2,2.06,dz,w,1.28,1.6,'cocoa' if chocolate else 'jam',turn)
        b(x-w/2,3.34,dz,w,.68,1.6,'milk' if chocolate else 'icing',turn)
    b(x-.54,4.02,z+.45,1.14,.77,1.12,'berry' if chocolate else 'cream',turn)
def large(contents):
    plate(large=True)
    if contents<5:
        for i in range(contents):cupcake((5,11,5.2,10.8)[i],1.5,(5,5.3,10.8,11)[i],('rose','aqua','lilac','rose')[i])
    elif contents<9:
        for i in range(contents-4):quarter(i)
    else:
        stack=contents-7
        for i,v in enumerate(bin(stack)[3:]):wedge(i,v=='1')

def vessel(w,h):
    a=8-w/2
    b(a,0,a,w,.56,w,'crystal')
    # Open glass wall highlights let the actual fill level show through the cutouts.
    glass='shine' if w>5 else 'glints'
    for k in (a,16-a-.18):
        b(a,.56,k,w,h-.56,.18,glass)
        b(k,.56,a+.18,.18,h-.56,w-.36,glass)
def jar(contents):
    vessel(10,10)
    if contents:b(3.32,.56,3.32,9.36,contents*2.26,9.36,'milk',up='cocoafoam')
    b(2.65,10,2.65,10.7,1.17,10.7,'rose')
    b(3.3,11.17,3.3,9.4,.47,9.4,'icing')
    b(7.43,11.63,7.43,1.14,.85,1.14,'rose')
    for k in (-1,1):
        b(7.2,12.07,7.3,1.6,2.7,1.4,'rose',('z',k*41,8,12.07,8))
        b(7.2+k*1.26,14,7.3,1.6,.6,1.4,'icing')
    b(7.18,1.67,1.42,1.64,1.28,1.65,'china');b(7.47,1,.93,1.06,1.97,1.12,'crystal')
    b(6.78,2.97,.99,2.44,.54,1,'rose')
def tumbler(contents):
    vessel(4.6,5)
    if contents:b(6,.56,6,4,3.68,4,'milk',up='cocoafoam')
def shake(contents):
    vessel(6.5,8)
    for y in (1.6,6.1):b(11.25,y,7.24,2.9,.86,1.44,'crystal')
    b(13.35,2.46,7.24,.8,3.64,1.44,'crystal')
    if contents:
        b(5.04,.56,5.04,5.92,7.32,5.92,'rose',up='icing')
        disc(8,7.88,8,3,.84,'icing');cream(8.35,8.72,8)
        turn=('z',22,6.9,8,8)
        for i in range(4):b(6.46,8+i*1.49,7.56,.88,1.49,.88,'straw' if i%2==0 else 'cream',turn)
def closed(fn):
    def draw(**kw):
        fn(**kw)
        drop_buried(room.paint.elements)
        finish_closed(room.paint.elements)
    return draw
def piece(name,title,fn,n,pattern,key,hint):
    room.piece('sugartea_'+name,title,closed(fn),pattern,key,states=[dict(contents=i) for i in range(n)] or None,tool=None,hint=hint)
piece('cupcake','Cherry Cream Cupcake',cupcake,0,' B /MSP/ W ',dict(B='sweet_berries',M='milk_bucket',S='sugar',P='paper',W='wheat'),
      'Eat it, place it, or add it to a blush plate or platter.')
piece('plate','Blush Dessert Plate',small,8,'D D/QQQ',dict(D='pink_dye',Q='quartz'),
      'Stack four empty plates or add a cherry cupcake, pancakes, sundae or blueberry tart slice. Empty hand takes one.')
piece('platter','Blush Serving Platter',large,39,'D D/QPQ',dict(D='pink_dye',Q='quartz',P='jugcraft:sugartea_plate'),
      'Serve four cherry cupcakes, four strawberry pie slices, or mix chocolate pie and strawberry tart slices. Empty hand takes one.')
piece('jar','Heart Tap Dispenser',jar,5,' P /GLG/GIG',dict(P='pink_dye',G='glass',L='glass_pane',I='iron_nugget'),
      'Add up to four chocolate milkshakes. An empty hand fills a placed tumbler in front or takes one shake back.')
piece('glass','Blush Tumbler',tumbler,2,'G G/ G / D ',dict(G='glass_pane',D='pink_dye'),
      'Place in front of the heart tap or add a chocolate milkshake yourself. Empty hand retrieves the drink.')
piece('mug','Blush Shake Mug',shake,2,'G G/GGI/ D ',dict(G='glass_pane',D='pink_dye',I='iron_nugget'),
      'Add a strawberry milkshake. Empty hand retrieves the drink.')
room.finish()
