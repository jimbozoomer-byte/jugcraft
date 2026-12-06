"""Use matching poses from the archived curves without changing the source inventory."""
from pathlib import Path
import json

ROOT=Path(__file__).resolve().parents[1]
MODELS=ROOT/'src/main/resources/assets/jugcraft/wildlife_models'
ARCHIVE=ROOT/'art/owner-library/catalog/naturalist-models-2026-10-19/animations.json'

# Match only clips referenced by the source layer. Adult and young rigs often
# have the same semantic pose but different part names, pivots and keyframes.
WANTED={
    'bear':'sleep sniff eat','blackbear':'sleep sniff eat',
    'capybara':'sleep sleep2','lion':'sleep sleep2','tiger':'sleep sleep2',
    'hippo':'sleep','rat':'sleep standing','snake':'sleep tongue rattle',
    'hedgehog':'hide unhide idle_event','crab':'hide hide_loop hide_peek unhide',
    'snail':'hide_start hide_end','giantisopod':'hide_start hide_end',
    'tortoise':'hide dig','deer':'eat','turkey':'picking_on_ground','rhino':'foot',
    'clam':'idle_open idle_closed close open',
    'duck':'flap','ostrich':'flap bury_head','komododragon':'bask',
    'mole':'dig_down dig_up','anglerfish':'swim_fast','greatwhiteshark':'swim_fast',
    'jellyfish':'land','ray':'swim_idle_event',
}

def selected(name,model,archive):
    extra={}
    for action in WANTED.get(name.removesuffix('baby'),'').split():
        matches=[ref for ref in model['availableClips'] if ref.endswith('_'+action.upper())
                 and not (action=='open' and ref.endswith('_IDLE_OPEN'))]
        if len(matches)>1:raise ValueError((name,action,matches))
        if matches:extra[action]=archive[matches[0]]
    return extra

def apply():
    archive=json.loads(ARCHIVE.read_bytes())
    count=0
    for file in sorted(MODELS.glob('*.json')):
        if file.stem.removesuffix('baby') not in WANTED:continue
        model=json.loads(file.read_bytes())
        extra=selected(file.stem,model,archive)
        if not extra:continue
        count+=len(extra)
        model['actions'].update(extra)
        file.write_text(json.dumps(model,indent=2)+'\n',encoding='utf8',newline='\n')
    print(f'Linked {count} additional rig and animation pairs.')

if __name__=='__main__':apply()
