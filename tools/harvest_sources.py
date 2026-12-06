"""Overworld growing notes for the Field Guide. OpenAI Codex (GPT-6).

Read the actual registration calls and block loot, without changing generation order.
Stop on unfamiliar selectors so a new planting rule gets reviewed before publication.
"""
import json
from pathlib import Path
import re

AGRICULTURE = Path(__file__).resolve().parents[1] / 'src/main/java/io/github/jimbozoomer/jugcraft/agriculture/JugcraftAgriculture.java'


def harvest(rows, data, add, drops, pretty):
    java = AGRICULTURE.read_text(encoding='utf8')
    seeds = dict(re.findall(r'\bseeds\("([^"]+)",\s*"([^"]+)"', java))
    climbers = set(re.findall(r'\btrellisSeeds\("([^"]+)"', java))
    seeds.update(tomato_seeds='tomato_crop', cucumber_seeds='cucumber_crop')
    labels = json.loads((data.parents[1]/'assets/jugcraft/lang/en_us.json').read_bytes())

    def label(item):
        key = item.replace(':', '.')
        return labels.get('item.'+key) or labels.get('block.'+key) or pretty(item)

    def loot(block):
        return set(drops(json.loads((data/'loot_table/blocks'/f'{block}.json').read_bytes())))

    for args in re.findall(r'^\s*wildPatch\(([^;]+)\);', java, re.M):
        key, *tags = (s.strip() for s in args.split(','))
        if not re.fullmatch('"[a-z_]+"',key) or not tags or any(not re.fullmatch(r'ConventionalBiomeTags\.IS_[A-Z_]+', t) for t in tags):
            raise ValueError('Check wild patch entry '+args)
        name = key[1:-1]
        locations = ' or '.join(t.split('.IS_')[1].lower().replace('_',' ') for t in tags)
        where = f'Look in Overworld {locations} biomes. '
        if name in ('apple_tree','peach_tree'):
            where += 'Skip the Steppe. '
        if name.endswith('_tree'):
            tree = name[:-5]
            leaves = tree+'_leaves'
            items = loot(leaves)-{'minecraft:stick'}
            if tree=='cinnamon':
                items.update(('jugcraft:cinnamon','jugcraft:cinnamon_log','jugcraft:stripped_cinnamon_log'))
                text = 'Use an axe on a cinnamon log to strip the bark. Keep a sapling from the leaves to grow another tree.'
                icon = 'jugcraft:cinnamon'
            else:
                icon = ('minecraft:' if tree=='apple' else 'jugcraft:')+tree
                seed, = items-{icon,'jugcraft:'+leaves}
                text = f'Use ripe leaves to pick fruit. Leave the canopy in place for another harvest. Craft the fruit into {label(seed)} to start a tree at home.'
                if tree in ('pear','peach'):
                    text += ' Also check the Orchard.'
                if tree in ('lemon','orange'):
                    text += ' Also check Mediterranean Forest and the Subtropics.'
            add(rows,'Orchard',pretty(name),where+text,items,icon)
            continue
        wild = 'jugcraft:'+name
        items = loot(name)
        planting, = items-{wild,'jugcraft:ornamental_corn_kernels'}
        seed = planting.split(':')[1]
        if seed in seeds:
            items.update(loot(seeds[seed])-{'jugcraft:trellis'})
        if seed in climbers:
            grow = 'Plant on a trellis and stack more trellis above for climbing room.'
        elif seed=='rice':
            grow = 'Search the shallows. Plant in one still water block over bog soil with air above. Harvest the panicles.'
        else:
            grow = 'Plant on farmland and let the crop mature.'
        if seed=='beetroot_seeds':
            items.add('minecraft:beetroot')
        if seed=='coffee_seeds':
            items.add('jugcraft:coffee_beans')
            grow += ' Roast the harvested coffee cherries for beans.'
        if seed=='corn_kernels':
            grow += ' Ornamental kernels are a separate possible find.'
        text = f'Break the wild plant without shears for {label(planting)}. {grow}'
        add(rows,'Foraging',label(wild),where+text,items,planting)
