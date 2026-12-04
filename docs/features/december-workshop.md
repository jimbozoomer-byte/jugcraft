# December workshop

Local development by OpenAI Codex (GPT-6), December 4, 2026. This batch needs matching client and server builds. No live deployment is part of this work.

## Player reports

* Ice and snow brick blocks, slabs, stairs and walls accept a pickaxe. Snow brickwork also accepts a shovel. The straight and diagonal wall states share the same tools.
* All eleven Crafted couch woods use the outside arms on a straight run. Left and right models and collision follow the same convention. Existing joins benefit without replacing the couch.
* Newly placed kitchen fronts face the builder, including when clicking the top or the side of another block. The Confection Oven takes horizontal furnace placement. Previously placed kitchen pieces keep their saved orientation. Re-place one if you want the new default.
* Aim at a Pantry Shelf position and use an item to display one. Use an empty hand to take one back. Six positions retain gaps, names and components when saved. Existing preserves keep their jar models. If the position is unavailable the shelf looks nearby. Full shelves and occupied containers still respect ordinary interaction and land rules.
* Both Christmas guards can engage hostile Hunter Wolves. Idle animals and tamed wolves stay safe. The posts still limit patrol range.
* See [surface balance](surface-encounters-and-december-repairs.md) for the gentler Overworld settings. A group walking together now shares the rare werewolf roll.

## Finding things

Open Creative inventory and choose Search. Use the category buttons beside the results. The search text stays in place when changing categories. All returns to the full permitted catalog. Categories can overlap. Search accepts words in either order and familiar alternatives, including `sofa cherry`, `girl christmas`, `light blue` and `ice skiff`. Standard tag and namespaced searches still work.

## Bluebell and the chocolate shop

The 16 Bluebell decorations include a miniature theater, ballerina, piano, carriage, porcelain fir, toy train, cocoa tray, macaron stand, seal pup, polar bear, bunny wreath, chalet clock, stockings, hanging bells, moon and snow mobile. The fir, train, bells and moon switch on and off. The wreath, clock and stockings mount on walls. The bells, mobile and moon hang underneath a block.

The matching 16 building pieces include bow wallpaper, quilt, lace, candy stripe, wainscot and snow star patterns. Boards and shingles each have stair and slab shapes. Porcelain also has a wall.

The chocolate shop adds 19 pieces. Milk, dark and white brick each have stairs, slabs and a wall. Finish a facade with checker, ganache, mint filling, Neapolitan layers, wafer, tablet or truffle tile. All four new wall families join diagonally. Hidden diagonal states do not count as extra craftable pieces.

Art and recipe sources live in `tools/bluebell_art.py`, `tools/winter_tiles.py` and `tools/bluebell_data.py`. The artwork is original to this set.

## Ice racing

Craft an oak boat between two iron ingots with dye above and packed ice below. Choose the allowed class before the race. Color, hull details, stripe count and permanent numbers on both sides and the stern identify each class. The server ties the speed ceiling to the actual boat. Renaming it cannot change the class. There is no automatic race disqualification.

| Class | Dye and shape | Straight ice maximum | Handling |
| --- | --- | ---: | --- |
| Lagoon 50 cc | Cyan, bow lamp and life ring | 12 blocks/s | Tight turns, quick recovery |
| Citrus 100 cc | Orange, windscreen and rally lights | 20 blocks/s | A longer slide |
| Comet 150 cc | Purple, twin fairings and rear wing | 28 blocks/s | Brake early for tight bends |

Place on a clear, solid surface and use an empty hand to board. Move forward to accelerate, steer left or right, hold back to slow and reverse, or hold Jump to brake into a corner. Release forward to coast. Sneak to dismount. Once stopped, the owner can sneak-use the empty boat with a free hand to pack it up. These single-seat boats can cross water and slow sharply off ice. Ordinary boats and sleds keep their own physics.


## Furnishing the shops

The toy boutique adds 12 matching pieces and the chocolatier adds 15. Each gets a counter, working chair and shopfront trim. The toy boutique includes a little lit dollhouse and snow globe. Look for a fountain, scales, boxed chocolates and a lighted till in the chocolatier. See `tools/winter_shops.py` for the models and recipes.

Together these collections add 78 craftable pieces. [Krampus Hollow](krampus-hollow.md) adds another 12 building blocks and 13 collectible decorations. The total of 103 counts placeable inventory items once each. Boat classes, technical wall forms and non-placeable rewards are separate.

## Optional Sugar Circuit exhibition

Run `python tools/export_sugar_circuit.py <output>/Sugar-Circuit.zip`. The archive contains a single structure and pack metadata. There are no load functions. Use a spare Creative Superflat world with commands, the matching mod and all features enabled.

1. Put the ZIP in that world's datapacks folder and run `/reload`.
2. Stand at the centre of clear, level land, with space for 127 blocks east to west, 91 north to south and 24 high including the floor. The command replaces blocks. Avoid existing builds.
3. Run `/place template sugar_circuit:exhibition ~-63 ~-1 ~-45`. Keep the centre loaded. If the outer chunks are unavailable, increase the local view distance and wait for the ground to load.
4. Walk west to the toy shop, east to the chocolatier or south to see the Hollow display. Bring your own boats to the starting line 33 blocks south of centre. Face east for the first bend.
5. Removing the pack leaves placed blocks in the world. Discard the spare test world when finished.

`python tools/test_sugar_circuit.py` checks the pack, model states, inventory coverage, aisles and ice lane. To regenerate the searchable offline guide run `python tools/sugar_circuit_guide.py <output.html> <screenshots-folder> ...` with the local review capture folders. Each piece uses a real Minecraft `piece_<block id>.png` photograph. The chapter captures are named in that script. Numeric test prefixes are ignored. Later folders take precedence. Rebuild after changing recipes, acquisition pages or the plot.

For the [Jug Nouveau lesson](jug-nouveau.md), open a blank book and select Guide. The optional exhibition is independent of ordinary play.
