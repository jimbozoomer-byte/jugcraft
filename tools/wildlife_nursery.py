"""Complete the 46 missing juvenile pairings on the recovered, unmodified UV layouts.

The import catalog stays an exact record of supplied data. These additions live in
a separate texture directory. No adult, supplied infant or recovered mesh is edited.
"""
import json
from pathlib import Path
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]
ASSETS=ROOT/'src/main/resources/assets/jugcraft'
BINDINGS=ASSETS/'wildlife_models/bindings.json'
RECOVERY=ROOT/'art/owner-library/catalog/naturalist-models-2026-10-19/recovery.json'
FOLDER='entity/nursery/'

# Crown, cheek, bib, flight feathers, wing tip, crest shape. The little birds
# tuck their legs under the down. Dyed bands sit on their folded wing tips.
BIRDS={
 'american_robin':('493937','857165','ca7138','685955','bba98b',''),
 'blue_jay':('497ad0','dce4ef','e3e7ea','375999','171e34','swept'),
 'carolina_chickadee':('26222a','eddfbf','c6a57f','747886','bba98b',''),
 'northern_cardinal':('d53428','732320','ee5338','aa2116','e83b20','point'),
 'red_winged_blackbird':('272335','413845','302a33','211c2a','ee5022',''),
 'stellers_jay':('252236','293052','335da5','264b9e','589cda','point'),
 'tufted_titmouse':('667e9a','d4e4f1','fff0da','718298','edb581','swept'),
 'white_throated_sparrow':('663e2e','b59a7e','f7eee1','805b44','c3a07b',''),
}
DYES=dict(s.split('=') for s in """
black=302c36 blue=4058b4 brown=855433 cyan=199698 gray=555961 green=65832b
light_blue=54b9eb light_gray=afb0a4 lime=93c936 magenta=c64ab5 orange=ed872b
pink=f68aaa purple=904ac5 red=c83532 white=e7e5dc yellow=f5ca31
""".split())


def rgb(c,light=0):
    return tuple(max(0,min(255,n+light)) for n in bytes.fromhex(c))+(255,)


def stamp(img,x,y,rows,ink):
    for j,row in enumerate(rows):
        for i,key in enumerate(row):
            if key!='.':img.putpixel((x+i,y+j),ink[key])


def chick(name):
    crown,cheek,bib,wing,tip,crest=BIRDS[name]
    im=Image.new('RGBA',(32,16))
    ink=dict(c=rgb(crown),h=rgb(crown,23),e=rgb('100e18'),f=rgb(cheek),b=rgb(bib),
             d=rgb(bib,-18),w=rgb(wing),s=rgb(wing,-18),t=rgb(tip),g=rgb('f3ae43'),o=rgb('d37631'))
    if name=='northern_cardinal':ink['g'],ink['o']=rgb('ffac40'),rgb('ef6123')
    # The inflated down cube encloses the two alternative mouth boxes.
    # Its front occupies 7..9 by 13..15. Leave the inner overlapping boxes clear.
    stamp(im,7,10,['chc','hcc','cch'],ink)
    stamp(im,10,10,['sds','ddb','dbd'],ink)
    stamp(im,4,13,['chc'+'ccc'+'cch'+'hcc','wef'+'efe'+'few'+'wcw','sfb'+'bdb'+'bfs'+'sws'],ink)
    if name=='white_throated_sparrow':stamp(im,7,10,['cfc']*3,ink)
    if name=='carolina_chickadee':stamp(im,7,15,['bcb'],ink)
    if name=='blue_jay':stamp(im,7,15,['cbc'],ink)
    # UV for the single pixel bill and the two mirrored, flat wings.
    stamp(im,11,0,['go'],ink)
    stamp(im,10,1,['oggo'],ink)
    stamp(im,1,0,['wt','ts'],ink)
    if crest:
        rows=['...h','..hc','.hcc','cccc'] if crest=='point' else ['....','...h','..hc','cccc']
        # Both sides of the zero-width crest sample opposite halves.
        stamp(im,0,6,rows,ink)
        stamp(im,4,6,[r[::-1] for r in rows],ink)
    return im


def trim(kind,dye):
    c=DYES[dye]
    ink=dict(d=rgb(c,-26),b=rgb(c),l=rgb(c,24),g=rgb('e9b115'),h=rgb('fffde0'),y=rgb('fad64a'))
    if kind=='bird':
        im=Image.new('RGBA',(32,16))
        stamp(im,1,0,['bl','lb'],ink)
        stamp(im,4,15,['bb.......bb.'],ink)
    elif kind=='capybara':
        # Follow the small six-column collar and its offset gold tag on the
        # supplied juvenile model. Leave fur and the centre transparent.
        im=Image.new('RGBA',(48,48))
        stamp(im,9,6,['.bddb.','bl..lb','b....b','b....b','b....b','bl..lb','.bgyb.','..hy..'],ink)
    else:
        # Cub has no separate collar mesh. Wrap a stripe across the shoulders
        # and down the chest (body front 10..18,10..17) below the muzzle.
        im=Image.new('RGBA',(64,64))
        stamp(im,10,0,['bbbbbbbbb','lllllllll'],ink)
        stamp(im,8,10,['bl']*5,ink)
        stamp(im,19,10,['lb']*5,ink)
        stamp(im,10,10,['b.......b','b.......b','lb.....bl','blb...blb','.blbbblb.',
                        '..blglb..','...ghy...','....g....'],ink)
    return im


def apply(bindings,missing):
    for species,variant,_ in missing:
        kind=species.removeprefix('wildlife_')
        pair=bindings[species]['variants'][variant]['baby']
        dye=variant.removeprefix('dye_') if variant.startswith('dye_') else None
        if kind=='bird':
            pair['model']='birdbaby'
            bird='american_robin' if dye else variant
            pair['skin']=FOLDER+bird
            save(pair['skin'],chick(bird))
            pair['dye']=''
        if dye:
            pair['dye']=FOLDER+kind+'_'+dye
            save(pair['dye'],trim(kind,dye))


def save(key,image):
    path=ASSETS/'textures'/(key+'.png')
    path.parent.mkdir(exist_ok=True,parents=True)
    image.save(path)


if __name__=='__main__':
    data=json.loads(BINDINGS.read_bytes())
    apply(data,json.loads(RECOVERY.read_bytes())['unavailableTexturePairings'])
    BINDINGS.write_text(json.dumps(data,indent=2)+'\n',encoding='utf8',newline='\n')
