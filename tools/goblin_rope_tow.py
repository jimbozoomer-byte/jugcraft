"""Goblin rope tow. Reuses the Scrapwater rope, brass and tracked-crawler iron in the Jugcraft art library."""
from pathlib import Path
from math import atan2, cos, hypot, pi, sin
import json
from model_writer import finish_elements
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1] / 'src/main/resources'
ASSETS = ROOT / 'assets/jugcraft'
DATA = ROOT / 'data/jugcraft'
TEXTURES = ASSETS / 'textures/block/goblin_tow'
DIRECTIONS = ('north', 'east', 'south', 'west')
BLOCKS = {
    'tow_drive_wheel': 'Goblin Tow Drive Wheel',
    'tow_stop_lever': 'Emergency Tow Lever',
    'tow_handle': 'Numbered Tow Handle',
    'tow_summit_handle': 'Summit Tow Handle',
}
NAMES = {f'block.jugcraft.{key}': title for key, title in BLOCKS.items()}
NAMES.update({'hint.jugcraft.tow.' + key: text for key, text in {
    'attached': 'On the tow. Press %s to let go.',
    'release': 'Grip released.',
    'summit': 'Top landing. Grip released.',
    'driver': 'Sit in the driver’s seat of a hill sled to take a grip.',
    'nearer': 'Bring the sled under the brass grip.',
    'stopped': 'Rope tow stopped. Grips released.',
    'started': 'Rope tow running.',
    'spacing': 'Wait for the sled ahead to clear the landing.',
    'broken': 'Tow line disconnected. Check the hangers and drive wheel.',
    'blocked': 'Tow path blocked. Grip released.',
    'link': 'Mount this lever beside a single drive wheel.',
}.items()})
TONES = {
    'tar': 'scrapwater_cargo/tar', 'rope': 'scrapwater_cargo/rope', 'brass': 'scrapwater_cargo/brass',
    'oak': 'scrapwater_cargo/oak', 'iron': 'goblin_ironworks/iron', 'tread': 'goblin_ironworks/track',
    'red': 'goblin_ironworks/kiln_red_corrugated_sheet_patched', 'green': 'goblin_ironworks/aged_green_corrugated_sheet_patched',
    'lamp': 'goblin_ironworks/lamp', 'dim': 'goblin_ironworks/lamp_off',
}
DIGITS = ('111101101101111', '010110010010111', '111001111100111', '111001111001111',
          '101101111001001', '111100111001111', '111100111101111', '111001010010010',
          '111101111101111', '111101111001111')


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, separators=(',', ':'), ensure_ascii=False) + '\n', encoding='utf8')


def artwork():
    TEXTURES.mkdir(parents=True, exist_ok=True)
    frames = Image.new('RGB', (32, 32 * 8))
    for phase in range(8):
        panel = Image.new('RGB', (32, 32))
        for y in range(32):
            for x in range(32):
                dx, dy = x - 15.5, y - 15.5
                r = hypot(dx, dy)
                a = atan2(dy, dx) - phase * pi / 12
                grain = ((3*x + 5*y) % 7) - 3
                if r > 15 or 12 < r < 13:
                    color = (35, 33, 29)
                elif r > 13:
                    color = (108, 103, 80) if cos(24*a) > .4 else (68, 66, 56)
                elif r < 2:
                    color = (200, 155, 71)
                elif r < 3.4:
                    color = (81, 67, 44)
                elif abs(sin(3*a)) < .39 or 10.4 < r:
                    color = (132, 99, 64)
                else:
                    color = (48, 51, 47)
                panel.putpixel((x, y), tuple(max(0,min(255,c+grain)) for c in color))
        frames.paste(panel, (0, 32*phase))
        if phase == 0:
            panel.save(TEXTURES / 'sprocket_still.png')
    frames.save(TEXTURES / 'sprocket.png')
    write(TEXTURES / 'sprocket.png.mcmeta', {'animation': {'frametime': 3}})
    for number in range(1,13):
        plate = Image.new('RGB', (16,16), '#365451')
        pen = ImageDraw.Draw(plate)
        pen.rectangle((0,0,15,15), outline='#b28d4a', width=2)
        digits = str(number)
        x0 = (16-(len(digits)*4-1)*2)//2
        for i,letter in enumerate(digits):
            columns = DIGITS[int(letter)]
            for index,pixel in enumerate(columns):
                if pixel == '1':
                    x, y = x0 + 8*i + index%3*2, 3 + index//3*2
                    pen.rectangle((x,y,x+1,y+1), fill='#fff0b4')
        plate.save(TEXTURES / f'grip_{number}.png')


def cube(low, high, texture, faces=None, rotation=None):
    result = {'from': low, 'to': high, 'faces': {
        f: {'texture': '#'+(faces or {}).get(f, texture)} for f in ('down','up','north','south','west','east')}}
    for face in (faces or {}):
        result['faces'][face]['uv'] = [0,0,16,16]
    if rotation:
        result['rotation'] = rotation
    return result


def model(name, elements, overrides=None):
    finish_elements(elements)
    palette = {'particle': 'jugcraft:block/' + TONES['iron']}
    palette.update({k: 'jugcraft:block/'+v for k,v in TONES.items()})
    palette.update({k: 'jugcraft:block/goblin_tow/'+v for k,v in (overrides or {}).items()})
    write(ASSETS/'models/block'/f'{name}.json', {
        'parent':'minecraft:block/block', 'textures':palette, 'elements':elements})


def wheel(on):
    parts = [cube([0,0,0],[16,2,16],'oak'), cube([.5,2,3],[3,8,13],'iron'),
             cube([13,2,3],[15.5,8,13],'green'), cube([.4,7,5],[3.1,11,11],'red'),
             cube([1,8,7],[15,10,9],'brass'), cube([12.6,9,6],[15.7,12,10],'iron'),
             cube([14,3,5],[16,5,11],'lamp' if on else 'dim')]
    # Octagonal tired crawler wheel around a narrower cable sheave.
    for low, high, z0, z1 in [(2,4,5,11),(4,6,2,14),(6,12,1,15),(12,14,2,14),(14,16,5,11)]:
        for left,right in [(3.2,5.9),(10.1,12.8)]:
            parts.append(cube([left,low,z0],[right,high,z1],'tread'))
        parts.append(cube([5.9,low+.45,z0+.6],[10.1,high-.45,z1-.6],'rope'))
    for left,right,f in [(3.06,3.2,'west'),(12.8,12.94,'east')]:
        parts.append(cube([left,3.1,2.1],[right,14.9,13.9],'iron',{f:'sprocket'}))
    name = 'tow_drive_wheel' if on else 'tow_drive_wheel_off'
    model(name,parts,{'sprocket': 'sprocket' if on else 'sprocket_still'})
    return name


def stop():
    parts = [cube([2,0,3],[14,2,14],'iron'),cube([4,2,4],[12,6,13],'red'),
             cube([3,4,7],[13,6,9],'brass')]
    pivot = {'origin':[8,5,8],'axis':'x','angle':-22.5}
    parts += [cube([7,5,7],[9,14,9],'brass',rotation=pivot),
              cube([3,12.5,6],[13,15.5,10],'red',rotation=pivot),
              cube([3,12.7,5.9],[4,15.3,6],'brass',rotation=pivot)]
    model('tow_stop_lever',parts)


def grip(number, summit):
    parts = [cube([7.1,10,7.1],[8.9,16,8.9],'rope'),cube([6,9.2,6],[10,11.3,10],'iron'),
             cube([3,5,7.2],[4.6,10,8.8],'brass'),cube([11.4,5,7.2],[13,10,8.8],'brass'),
             cube([3,9,7.25],[13,10,8.75],'brass'),cube([2,3.2,6.7],[14,5.4,9.3],'brass'),
             cube([4.5,3,6.5],[11.5,5.6,9.5],'green' if summit else 'tar'),
             cube([5.3,7.5,6.4],[10.7,12.9,7.2],'brass',{'north':'number'}),
             cube([5.3,7.5,8.8],[10.7,12.9,9.6],'brass',{'south':'number'})]
    if summit:
        parts.extend([cube([11.8,6,7],[13.1,14.7,8.8],'brass'),cube([13.1,11.1,7.8],[15.8,14.7,8.3],'green')])
    model(('tow_summit_handle' if summit else 'tow_handle')+f'_{number}',parts,{'number':f'grip_{number}'})


def publish(block, variants, item_model, pattern, ingredients, count, unlock):
    write(ASSETS/'blockstates'/f'{block}.json',{'variants':variants})
    write(ASSETS/'items'/f'{block}.json', {'model':{'type':'minecraft:model','model':'jugcraft:block/'+item_model}})
    ident = 'jugcraft:'+block
    write(DATA/'recipe'/f'{block}.json',{'type':'minecraft:crafting_shaped','category':'misc','pattern':pattern,
                                       'key':ingredients,'result':{'id':ident,'count':count}})
    write(DATA/'advancement/recipes/misc'/f'{block}.json',{'parent':'minecraft:recipes/root','criteria':{'stock':{
        'trigger':'minecraft:inventory_changed','conditions':{'items':[{'items':unlock}]}}},'rewards':{'recipes':[ident]}})
    write(DATA/'loot_table/blocks'/f'{block}.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[
        {'type':'minecraft:item','name':ident}],'condition':{'type':'minecraft:survives_explosion'}}]})


def turns(name, state=''):
    return {'facing='+face+state:{'model':'jugcraft:block/'+name, 'y':angle*90} for angle,face in enumerate(DIRECTIONS)}


def generate():
    artwork()
    on,off = wheel(True),wheel(False)
    publish('tow_drive_wheel',turns(on,',powered=true')|turns(off,',powered=false'),on,
            ['ICI','RMR','PPP'],{'I':'minecraft:iron_ingot','C':'minecraft:iron_chain','R':'minecraft:redstone',
                                'M':'minecraft:minecart','P':'#minecraft:planks'},1,'minecraft:minecart')
    stop()
    publish('tow_stop_lever',turns('tow_stop_lever'),'tow_stop_lever',
            [' D ',' L ','III'],{'D':'minecraft:red_dye','L':'minecraft:lever','I':'minecraft:iron_nugget'},1,'minecraft:lever')
    for is_summit in (False,True):
        name = 'tow_summit_handle' if is_summit else 'tow_handle'
        variants = {}
        for number in range(1,13):
            grip(number,is_summit)
            variants.update(turns(f'{name}_{number}',f',number={number}'))
        if is_summit:
            publish(name,variants,name+'_1',['DG',' H'],{'D':'minecraft:lime_dye','G':'minecraft:gold_nugget',
                    'H':'jugcraft:tow_handle'},1,'jugcraft:tow_handle')
        else:
            publish(name,variants,name+'_1',[' S ','I I',' G '],{'S':'minecraft:string','I':'minecraft:iron_nugget',
                    'G':'minecraft:gold_nugget'},4,'minecraft:string')


if __name__ == '__main__':
    generate()

