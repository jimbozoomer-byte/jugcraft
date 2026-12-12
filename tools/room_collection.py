"""Shared export for painted room sets. Coordinates face north. State choices
are baked once and reused for the four horizontal placements."""
import json
from christmas_fireside import A,D,N,R,save,move,furnishing_recipe
from furniture_paint import Paint,partition

DIRECTIONS=('north','east','south','west')
def read(p):return json.loads(p.read_text(encoding='utf8'))
def tag(path,values):
    obj=read(path) if path.exists() else dict(replace=False,values=[])
    known={v if isinstance(v,str) else v['id'] for v in obj['values']}
    obj['values'].extend(sorted(set(values)-known))
    save(path,obj)
def state_value(v):return str(v).lower()

class Room:
    def __init__(self,folder,styles=None,motifs=None):
        self.folder=folder
        self.paint=Paint(styles,motifs)
        self.b=self.paint.add
        self.lang={}
        self.tags={}
        self.ids=[]
    def model(self,name,es,icon=False):
        assert es,name
        mats=sorted({f['texture'][1:] for e in es for f in e['faces'].values()})
        tex={m:N+'block/'+self.folder+'/'+m for m in mats}
        tex['particle']=N+'block/'+self.folder+'/chip'
        data=dict(parent='minecraft:block/block',textures=tex,elements=es)
        if icon:
            lo=[min(e['from'][i] for e in es) for i in range(3)]
            hi=[max(e['to'][i] for e in es) for i in range(3)]
            scale=min(2,15/max(b-a for a,b in zip(lo,hi)))
            data['elements']=list(move(es,*[8-(a+b)*scale/2 for a,b in zip(lo,hi)],scale))
            data['display']=dict(gui=dict(rotation=[24,151,0],translation=[0,0,0],scale=[.9]*3))
        path=('item/' if icon else 'block/'+self.folder+'/')+name
        save(A/'models'/(path+'.json'),data,True)
        return N+path

    def piece(self,name,title,draw,pattern,ingredients,*,dims=None,states=None,orient=True,
              tool='axe',tags=(),hint=None,master=None,count=1,icon=0,reverse=False,split=None,extra=None,whole=None):
        assert name not in self.ids
        self.ids.append(name)
        item=N+name
        self.lang['block.jugcraft.'+name]=title
        if hint:self.lang['hint.jugcraft.'+name]=hint
        for kind in ([f'mineable/{tool}'] if tool else [])+list(tags):
            self.tags.setdefault(kind,[]).append(item)
        entries=[]
        for i,choice in enumerate(states or [{}]):
            self.paint.elements.clear()
            draw(**choice)
            es=list(self.paint.elements)
            if i==icon:
                if whole:
                    self.paint.elements.clear()
                    whole()
                if extra:extra()  # Moving parts are baked only into the inventory view.
                path=self.model(name,list(self.paint.elements),True)
                save(A/'items'/(name+'.json'),dict(model=dict(type='minecraft:model',model=path)))
            if split:parts=split(es,choice)
            elif dims:
                chunks=partition(es,*dims)
                assert all(chunks),name
                if reverse:chunks.reverse()
                parts=[(dict(part=n),chunk) for n,chunk in enumerate(chunks)]
            else:parts=[({},es)]
            for part_state,sub in parts:
                state={k:state_value(v) for k,v in {**choice,**part_state}.items()}
                suffix=''.join('_'+v for v in state.values())
                path=self.model(name+suffix,sub)
                if orient:
                    for j,f in enumerate(DIRECTIONS):
                        entries.append(dict(when=dict(facing=f,**state),apply=dict(model=path,y=90*j)))
                else:entries.append(dict(when=state,apply=dict(model=path)) if state else dict(apply=dict(model=path)))
        save(A/'blockstates'/(name+'.json'),dict(multipart=entries))
        conditions=[dict(type='minecraft:survives_explosion')]
        if dims or master:
            conditions.append(dict(type='minecraft:match_block',blocks=item,state=master or dict(part='0')))
        save(D/'loot_table/blocks'/(name+'.json'),dict(type='minecraft:block',pools=[
            dict(rolls=1,entries=[dict(type='minecraft:item',name=item)],condition=conditions[0] if len(conditions)==1 else dict(type='minecraft:all_of',terms=conditions))]))
        if pattern:self.recipe(name,item,pattern,ingredients,count)

    def recipe(self,name,item,pattern,ingredients,count=1):
        key={k:v if ':' in v else 'minecraft:'+v for k,v in ingredients.items()}
        assert set(key)==set(pattern)-set('/ '),name
        furnishing_recipe(name,dict(type='minecraft:crafting_shaped',category='building',
            pattern=pattern.split('/'),key=key,result=dict(id=item,count=count)))
        save(D/'advancement/recipes/building_blocks'/(name+'.json'),dict(parent='minecraft:recipes/root',
             criteria=dict(material=dict(trigger='minecraft:inventory_changed',
                conditions=dict(items=[dict(items=next(iter(key.values())))]))),rewards=dict(recipes=[N+name])))

    def finish(self):
        from furniture_paint import swatch,ramp
        folder=A/'textures/block'/self.folder
        self.paint.save(folder)
        style,colors=self.paint.styles['oak']
        swatch(style,ramp(colors),16,16,2).save(folder/'chip.png')
        en=A/'lang/en_us.json'
        data=read(en);data.update(self.lang);save(en,data)
        for kind,items in self.tags.items():tag(R/'data/minecraft/tags/block'/(kind+'.json'),items)
