"""OpenAI Codex (GPT-6). Shaft-driven metal press, reusable tooling and batch jobs.

Run directly for the multi-cell artwork. Ordinary material generation writes the
receipts and handheld dies. All surfaces come from the Jugcraft hearth palette.
"""
import json
import bulk_furnaces as hearth
import steel_casting as cast

PRESS = 'batch_metal_press'
DIES = ('plate', 'rod', 'beam')
NAMES = {PRESS: 'Batch Metal Press'}
for style in DIES:
    NAMES[style+'_die'] = style.title()+' Die'
    NAMES['green_'+style+'_die'] = 'Unfired '+style.title()+' Die'
GATE = [{'condition':'jugcraft:feature_enabled','feature':'machines'}]
METALS = 'iron copper tin zinc lead nickel brass bronze steel aluminum aluminum_magnesium invar stainless_steel titanium tungsten thallite'.split()


def jobs(source):
    def row(station, parts, result, count, ticks, tool=None):
        data = dict(type='jugcraft:starter_working', station=station, heated=station==1, time=ticks,
                    ingredients=[dict(ingredient=i,count=n) for i,n in parts],
                    result=dict(id='jugcraft:'+result,count=count))
        data['fabric:load_conditions'] = GATE
        if tool:
            data['tool'] = dict(id='jugcraft:'+tool)
        return 'die_'+result, data

    for style in DIES:
        die = style+'_die'
        blank = 'green_'+die
        yield row(0,[('#c:plates/steel',2),('minecraft:clay_ball',4),('minecraft:sand',1)],blank,1,120,'workshop_hammer')
        yield row(1,[('jugcraft:'+blank,1)],die,1,400)
    for metal in METALS:
        ingot = ('minecraft:' if metal in ('iron','copper') else 'jugcraft:')+metal+'_ingot'
        plate = metal+'_plate'
        original = next(r for r in source['metal_press'] if r.get('input')==ingot and r['output']=='jugcraft:'+plate)
        assert original['count']==1 and original['features']==['machines']
        yield row(4,[(ingot,4)],plate,4,100,'plate_die')
    yield row(4,[('#c:ingots/steel',4)],'steel_shaft_blank',4,120,'rod_die')
    yield row(4,[('#c:ingots/steel',7)],'steel_i_beam',6,180,'beam_die')


def die_model(style,green):
    # Raised working lands in three profiles and an asymmetric brass locating key.
    b=cast.box
    body,edge,tip=('stone','clay','brick') if green else ('steel','iron','brass')
    parts=[b(3,4,3,13,6,13,body),b(2,6,3,14,7,13,edge),b(7,4,2,9,6,3,tip),
           b(3,7,4,13,7.6,12,body)]
    if style=='plate':
        parts.extend([b(4,7.6,5,12,9,11,edge),b(4,9,5,12,9.3,6,tip)])
    elif style=='rod':
        for x in (4,7,10):
            parts.extend([b(x,7.6,4,x+1.5,9,12,edge),b(x,9,4,x+1.5,9.4,12,tip)])
    else:
        parts.extend([b(4,7.6,4,12,9,6,tip),b(4,7.6,10,12,9,12,tip),b(7,7.6,6,9,9,10,edge)])
    return cast.model(parts,True)


def write_all(write,assets,data):
    for key in NAMES:
        if key!=PRESS:
            write(assets/'models/item'/(key+'.json'),die_model(key.split('_')[-2],key.startswith('green')))
        write(assets/'items'/(key+'.json'),dict(model=dict(type='minecraft:model',model='jugcraft:item/'+key)))
    ident='jugcraft:'+PRESS
    write(data/'recipe'/(PRESS+'.json'),{'type':'minecraft:crafting_shaped','category':'misc',
        'pattern':['GPG','S S','BIB'],'key':{'G':'jugcraft:steel_gear','P':'minecraft:piston',
        'S':'#c:plates/steel','B':'jugcraft:steel_block','I':'jugcraft:iron_shaft'},
        'result':{'id':ident,'count':1},'fabric:load_conditions':GATE})
    write(data/'advancement/recipes'/(PRESS+'.json'),dict(parent='minecraft:recipes/root',
        criteria=dict(unlocked=dict(trigger='minecraft:inventory_changed',conditions=dict(items=[dict(items='jugcraft:steel_plate')]))),
        requirements=[['unlocked']],rewards=dict(recipes=[ident]),**{'fabric:load_conditions':GATE}))
    write(data/'loot_table/blocks'/(PRESS+'.json'),dict(type='minecraft:block',pools=[dict(
        rolls=1,entries=[dict(type='minecraft:item',name=ident)],conditions=[dict(condition='minecraft:survives_explosion')])]))


def body(active):
    s=hearth.Solid((48,48,32),active)
    b=s.box
    # A shallow bed with twin cast feet, through-feed throat and transverse die rails.
    for x in (2,34):
        b(x,0,3,x+12,2,29,'black')
        b(x+1,2,4,x+11,5,28,'iron')
        for z in (4,26):
            b(x,1,z,x+2,3,z+2,'rivet')
            b(x+10,1,z,x+12,3,z+2,'rivet')
    b(2,4,4,46,10,28,'paint')
    b(1,9,3,47,11,29,'steel')
    b(14,11,5,34,12,27,'iron')
    b(17,12,9,31,13,23,'black')
    for x in (16,31):
        b(x,11,7,x+1,13,25,'brass')
    for z in (3,28):
        b(14,6,z,34,10,z+1,'black')
        for x in range(15,32,5):
            for i in range(3):
                b(x+i,6+i,z,x+i+2,7+i,z+1,'brass')
    # Rolled shoulders, broad flanges and two exposed vertical guide rods.
    for x in (4,34):
        b(x,11,6,x+10,33,26,'paint')
        b(x-1,11,5,x+11,14,27,'jade')
        b(x-1,28,5,x+11,33,27,'jade')
        b(x+2,14,6,x+8,28,7,'steel')
        b(x+4,14,5,x+6,28,7,'iron')
        for y in (14,26):
            b(x+3,y,4,x+7,y+2,7,'copper')
        b(x+2,15,25,x+8,26,27,'vents')
        for y in (12,29):
            for u in (x+1,x+8):
                b(u,y,4,u+1,y+1,5,'rivet')
                b(u,y,27,u+1,y+1,28,'rivet')
    b(3,31,6,45,40,26,'paint')
    b(4,39,7,44,42,25,'jade')
    b(5,42,8,43,43,24,'steel')
    b(16,30,8,32,37,24,'iron')
    b(18,29,9,30,31,23,'copper')
    b(18,34,5,30,40,6,'hatch')
    for x in (19,27):
        b(x,36,4,x+2,38,5,'brass')
    b(21,35,4,27,39,5,'vents')
    # Lubricator, pressure dial, banded return pipe and access cover on the reverse.
    s.drum(24,16,43,45,6,'iron')
    s.drum(24,16,45,47,4,'copper')
    b(22,47,14,26,48,18,'brass')
    b(34,32,4,42,40,6,'dial')
    b(41,16,25,43,40,29,'copper')
    b(24,38,26,43,40,29,'copper')
    b(24,38,25,26,40,27,'copper')
    b(41,15,25,43,18,28,'copper')
    for y in (19,30,37):
        b(40,y,26,44,y+1,30,'iron')
    b(9,32,26,20,39,27,'panel')
    b(10,33,27,19,38,28,'vents')
    # Left bottom shaft socket is on the controller cell. Bearing behind the rotating rim.
    b(1,4,4,5,13,13,'iron')
    b(0,5,5,2,11,11,'brass')
    b(0,6,6,1,10,10,'black')
    b(0,7,7,1,9,9,'steel')
    b(5,28,5,13,36,7,'black')
    b(7,30,3,11,34,5,'steel')
    b(4,5,2,13,10,4,'steel')
    b(5,6,1,8,9,2,'jade' if active else 'red')
    b(9,6,1,12,9,2,'brass' if active else 'dull')
    hearth.check_connected(s.grid)
    return s



def drives():
    from machine_rotors import disc, prism, turned
    def tex(key):
        return 'block/hearth/'+key
    def bar(x,y,z,X,Y,Z,key):
        return prism('z',z,Z,[(x,y),(X,y),(X,Y),(x,Y)],tex(key),tex(key))
    # Mesh and rotor axes have opposite X. Front left is positive X in model space.
    center=(7,32,3)
    # A ring with a real open web. Rotate a shallow trapezoid around the hub.
    rim=prism('z',1.5,4.7,[(5.91,37.5),(8.09,37.5),(8.49,39.5),(5.51,39.5)],tex('steel'),tex('red'))
    spoke=bar(6.35,33,2,7.65,38,4,'iron')
    wheel=[]
    for i in range(16):
        wheel+=turned(rim,'z',22.5*i,center)
    for i in range(6):
        wheel+=turned(spoke,'z',60*i,center)
    wheel+=disc('z',.6,4.8,7,32,2.3,tex('steel'),tex('brass'),12)
    wheel+=disc('z',.1,.6,7,32,1.1,tex('iron'),tex('rivet'),8)
    wheel+=bar(6.4,38,1.25,7.6,39,1.5,'brass')
    ram=bar(-11,24,12,-5,39,20,'iron')
    ram+=bar(-12,24,11,-4,26,21,'brass')
    ram+=bar(-15,22,9,-1,24,23,'red')
    ram+=bar(-14,21,10,-2,22,22,'steel')
    for x in (-14,-4):
        ram+=bar(x,22.4,8.8,x+1.6,23.6,9,'rivet')
    def drive(origin,quads,**extra):
        return dict(block=PRESS,axis='z',center=list(origin),property='lit',speed=12,ease=5,
                    always=True,when={},quads=quads,**extra)
    return {'batch_flywheel':drive(center,wheel),'batch_ram':drive((-8,23,16),ram,stroke=8)}


def generate():
    import numpy as np
    hearth.np=np
    idle=body(False)
    floor=hearth.mesh(idle)
    active=hearth.mesh(body(True))
    assert len(floor)==18 and list(floor)[0]==(0,0,0)
    # Portable model carries the parked drive. In the world only the moving renderer draws it.
    b=idle.box
    b(21,24,12,27,33,20,'iron')
    b(20,24,11,28,26,21,'brass')
    b(17,22,9,31,24,23,'red')
    b(18,21,10,30,22,22,'steel')
    for x in range(2,16):
        for y in range(25,39):
            r=(x-8.5)**2+(y-31.5)**2
            if 30<=r<=55:b(x,y,1,x+1,y+1,5,'red')
            elif r<30 and (x in (8,9) or y in (31,32)):b(x,y,2,x+1,y+1,4,'iron')
            if r<6:b(x,y,0,x+1,y+1,5,'brass')
    miniature=hearth.mesh(idle,miniature=True)
    variants={}
    cells=[]
    small=[]
    out=hearth.formatted
    a=hearth.A
    for i,(offset,(elements,boxes)) in enumerate(floor.items()):
        other,working=active[offset]
        assert other==elements or i==0
        assert working==boxes
        # Reserve the visible wheel and upper ram, including the swept area.
        extra=[]
        if offset in [(0,1,0),(0,2,0)]:
            extra.append([0,8 if offset[1]==1 else 0,0,15,16 if offset[1]==1 else 8,5])
        if offset[0]==-1 and offset[1]==1:
            extra.append([1,0,9 if offset[2]==0 else 0,15,16,16 if offset[2]==0 else 7])
        cells.append(dict(at=offset,boxes=boxes+extra))
        for lit,els in ((False,elements),(True,other)):
            key='hearth/'+PRESS+'/'+str(i)+('_on' if lit and i==0 else '')
            if not lit or i==0:out(a/'models/block'/(key+'.json'),hearth.model(els))
            for turn,side in enumerate(('north','east','south','west')):
                variants[f'facing={side},lit={str(lit).lower()},part={i}']=dict(model='jugcraft:block/'+key,y=turn*90)
        dx,dy,dz=offset
        center=[dx*16+8,dy*16-24,dz*16-16]
        for e in miniature[offset][0]:
            coords={k:[round(8+(u+v)*15/48,5) for u,v in zip(e[k],center)] for k in ('from','to')}
            small.append({**e,**coords})
    out(a/'blockstates'/(PRESS+'.json'),dict(variants=variants))
    out(a/'models/item'/(PRESS+'.json'),hearth.model(small))
    out(hearth.RES/'jugcraft/hearth'/(PRESS+'.json'),cells)
    motion=a/'machine_rotor_quads.json'
    old=json.loads(motion.read_text())
    combined={**hearth.drives(),**drives()}
    out(motion,{**combined,**{k:v for k,v in old.items() if k not in combined}})


if __name__=='__main__':
    generate()
