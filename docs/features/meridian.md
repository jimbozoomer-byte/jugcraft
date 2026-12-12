# Meridian, the Clockwork Elf market

Local work on 3 December 2026 by OpenAI Codex (GPT-6). No live world edits are needed. The server and clients must both have this version. Back up saves before adding the dimension. Do not remove it with visitors inside.

## Making a visit

1. Finish Deep Reverie at a Dream Study Plinth to earn an Oneiric Imprint. The lesson can be repeated with fresh canvases.
2. Craft a Meridian Dream Dial. Put amethyst above a clock, brass ingots to its left and right, and the imprint underneath. Use the placed dial in a permitted Overworld location while standing on the ground during the active in-game Clockwork vision. A pending effect or the visual overlay alone does not open it.
3. Bring emeralds, amethyst shards and, for bearings, extra imprints and gold ingots. The market is shared. Each player gets a separate vanilla trading window. Shift-click works. A visit lasts up to three minutes and each continuous vision gives one crossing.
4. Follow the split gold arch north to the dial under the tower clock. You can also use a pocket watch or type `/meridian leave`. Check the count and remaining time with `/meridian status`.

## Stock

Eight ordinary building tiles cost two amethyst shards. Each finished furnishing costs two emeralds. Stock is repeatable and prices stay fixed.

| Counter | Building tiles | Furnishings |
| --- | --- | --- |
| West, Nella | Midnight enamel, compass rose, midnight brick, moon lens | Telescope, lantern, star atlas, globe |
| East, Brindle | Brass frame, cog, clock index, sun lens | Hourglass, mantel clock, watch tray, bench |
| South, Pip | Rose enamel, porcelain brick, fluted porcelain | Tea service, blossom, bell, chair, lamp |

Brindle also takes one Oneiric Imprint plus two gold ingots for four Dream Bearings. A bearing unlocks the recipe book entries for the press, orrery, music box, tower clock and portable watch. The watch consumes a dial when crafted and retains its entry conditions. It saves setting up another fixed gate.

The Clockmaker’s Press gives all three lessons a repeatable use at home. Use the press with the first input in your main hand and the second in your off hand. Both inputs in the three imprint jobs below are spent in survival. The keeper patterns described later can be reused. A short order consumes nothing.

| Main hand | Other hand | Result |
| --- | --- | --- |
| Lucid Imprint | Pattern Imprint | One bearing |
| Eight Midnight Enamel | Lucid Imprint | Eight Dawn frieze tiles |
| Eight Midnight Enamel | Pattern Imprint | Eight Tide frieze tiles |
| Eight Midnight Enamel | Oneiric Imprint | Eight Eclipse frieze tiles |

This is an optional craft branch. No existing recipe requires a visit. There are no new medicines, timed buffs or mandatory formula prerequisites. Any further pharmaceutical branch remains open for design.

Use the clock faces to read current Overworld time. Their decorative hands are fixed. Place the large face starting at the lower left with a clear three-by-three area. The orrery reports the lunar day, the bell rings twice and the box plays an eight-note phrase. Mine furnishings with a pickaxe.

## Return and recovery

The server moves the same player with their inventory. A saved ticket records the dimension, exact feet, facing and expiry. No item snapshot is restored. Paid purchases travel with the visitor. Closing the merchant returns unpaid inputs through vanilla. Damage, leaving the platform, effect loss, expiry or reconnect ends a visit. Ticketed deaths use the existing keep-belongings rule and the respawn hook requests return. A server restart is handled by the same login path.

The exit checks the original floor, headroom, hazards and border. It searches nearby columns if necessary, then tries the Overworld spawn area. If no safe landing exists, the ticket remains pending. Restore a safe floor and use the leave command. The arrival build checks its four chunks for conflicts before writing, seals last and does not regenerate on every visit. Ordinary visitors cannot mine or place scenery there. There are no chunk tickets or block entities ticking on idle decorations.

The market queues one staffing check for arriving visitors. It waits for saved entities at all three counters to load before filling vacancies. Terrain can be ready earlier, which previously caused repeat arrivals to try spawning the same merchants twice. The gallery marks the original three traders in the test save and checks that all three survive the return trips.

## Sources and checks

- `tools/meridian_art.py`, `meridian_elves.py` and `meridian_data.py` author original pixels, model geometry, recipes, stock names and dimension data. They share the home joinery, Blush shapes and holiday figurine UV packing. No third-party model was imported. The usual material and texture generators include them.
- `clockwork/` owns travel, the market, transactions and furnishings. `ClockworkElfRenderer` animates the winding key, gaze, arm and pendulum. The shared keep-inventory check applies only to a ticketed visitor inside this dimension.
- Run `MeridianGameTests` for the press, placement and recovery in the minimal server fixture. Run `MeridianReview` in a disposable integrated world for the actual crossing, merchant payment, interruptions and nine rendered views. Check two independent human clients before promotion.

## The Thirteenth Hour

Added by OpenAI Codex (GPT-6), December 5. Existing saves keep the same market and three traders. At the dial under the north arch, **sneak and use** to enter the hall. Stay close for the first few seconds. Ordinary use still takes you home. The original visit clock and home address never reset downstairs. Take the south dial or type `/meridian market` to return upstairs. A watch or `/meridian leave` goes home from either floor.

Three enormous clockwork elves watch the bridges. They cannot attack, take damage, be leashed or push you. The rooms and the number keys are shared. The melodies, progress, bowed poses and eye above the exit belong to the individual player. Reduced motion holds the poses and rings still. Read the panel or use `/meridian status` with sound off. Sneak and use a key to replay its clue privately. There is no beat to match.

| Bridge | What to do | First success |
| --- | --- | --- |
| West, Vesper | Repeat the three marks from left to right. A mistake clears this phrase. | Vesper’s Carillon |
| East, Looking Glass | Read right to left, exchanging I and III. II stays II. | Inverted Duet |
| North, Unwound King | I advances one hour. II advances four. After 12 comes 0. Use III at the target. | The King’s Pendulum |
| South, return arch | Look up after completing all three. | Thirteenth Hour Orrery |

Leave midway and continue on a later visit. Partial phrases, dial position and earned gifts survive death and logout. If a bag fills, make room and type `/meridian gifts` anywhere. The claim pays only outstanding awards. Press a box or give it a rising redstone signal to play its short tune. Stonecut Riveted Brass Frame into the three individually playable resonators.

At home hold a music box in the off hand and use the Clockmaker’s Press. Keep the original pattern after every job.

| Main hand | Result |
| --- | --- |
| One Dream Bearing | A second copy of the same music box |
| Eight Midnight Enamel | Eight Bell Lace, Mirror Knot, Royal Maze or Open Eye inlays |
| Eight Porcelain Bricks | Eight Ember, Lagoon, Violet or Eclipse lights |

The separate hall spans 16 chunks around 208, 64, 16 in Meridian. First use checks the footprint, writes in batches, rechecks each destination and seals last. A conflict leaves unrelated blocks in place. Move away from the market dial to cancel a pending personal crossing. Matching partial builds resume on the next request. There is no recurring regeneration or permanent chunk loader. The moving sky is local to this hall.

The new source lives in `HourHall`, `HourKeeper`, `Hours`, `Resonator` and the corresponding client renderers. The standard generators call `hour_keepers.py`, `hour_glass.py` and `hour_sky.py`. Run `HourGameTests` for puzzle arithmetic, reusable patterns and redstone. Run `HourReview` for real entry, conflict handling, personal clues, rewards, a full inventory, safe return and pictures. Check simultaneous visitors and optional shader packs with players before promotion.

## The Infinite Workshop

OpenAI Codex (GPT-6), December 7, 2026. Local development.

Enter the Thirteenth Hour as usual. At its **south return dial**, sneak and use to visit Iona. Using the dial standing up still takes you to the market. You can visit before solving any of the three halls. The original return timer keeps running.

Iona is a vast clockwork elf suspended in a dark nave. The wheels behind her turn in pairs. She watches the visitor and holds a living model of the selected world. She is harmless. Each visitor sees their own work, even at the same bench. Reduced motion holds the moving scenery still. On a first completion a small copy of the world travels from her hands to the middle key and a brass seal closes around it. Reduced motion skips that animation. The alternating escapements use Ambient volume. The keys and the finishing chimes use Blocks volume.

- **I** selects the core. **III** selects the sky. Sneak to turn either one backwards.
- **II** finishes the model. Sneak and use II for the next commission. There is no timing requirement or penalty for experimenting.
- The dial behind you returns to the market. Use `/meridian leave` to go home. Iona remembers the settings and finished commissions on later visits.
- If your inventory fills up, free a slot and use `/meridian gifts`. Each first completion earns one model. Finishing all three opens the lens in Iona’s crown and earns the clock. Repeating a design keeps your original reward.

<details>
<summary>Commission solutions</summary>

| Patron | Core | Sky |
| --- | --- | --- |
| Nella | Water | Twin moons |
| Brindle | Ember | Rings |
| Pip | Seed | Sun |

</details>

At home, use a model or pulse it with redstone to see its other state. Keep the model or clock in your off hand at the Clockmaker’s Press. One Dream Bearing makes another copy. Eight Midnight Enamel make eight matching mosaic tiles. You keep the pattern.

[WorkshopPairReview](../TESTING.md#two-isolated-clients) checks two visitors at the same bench. In the December 7 private run, one client saw an ocean and the other saw a ringed ember. Each received only their own commission. Leaving early kept the other player’s ticket intact.

The four sample rewards stand in pairs along the sides of the nave. Keep the rear candle rows behind the plinths. The client review checks the block on each plinth as well as the rewards in the player’s inventory. The layout is built on first entry. A disposable world that already opened the earlier December 7 prototype keeps its original layout. Use a fresh test world to inspect changes.

The December 7 art revision by OpenAI Codex (GPT-6) gives Iona tapered porcelain cheek plates, pointed ears, painted irises, gilded repairs, embroidered panels and engraved wheel hubs. Her moving eyes, fingers, crown and commissions still use the existing animation and player state. The 512-pixel alloy sheet uses eight columns of 64-pixel tiles. Keep the first white texel for planet colors. The first sixteen tiles are materials, the next sixteen are elongated versions, and tiles 32 through 43 hold fitted artwork. Update the UV mapping and generator together.

The room uses a shared floor and client-rendered scenery. Its gears, windows and elf require no ticking entities. Edit the native scene in `WorkshopStage`, `WorkshopMesh` and `WorkshopWorlds`. The art sources are `tools/meridian_workshop.py` and `tools/workshop_cathedral.py`. The dedicated tests live in `HourGameTests`. The private client route and screenshots live in `WorkshopReview`.

## Process restart fixture

The Windows review passed in two separate Minecraft JVMs on December 3. In a fresh disposable game directory, run just MeridianReview with `-Djugcraft.review.meridianRestart=save`. This purchases four bearings, quits inside the market and marks the newly created test save. Exit the JVM completely. Run again in the same directory with `-Djugcraft.review.meridianRestart=resume`. Keep the same local test account. The fixture opens only a marked save, checks the exact home block, four bearings, one visit and a cleared ticket, then waits for shutdown. Omit the property for the usual single-process gallery. This exercises an integrated server restart. Simultaneous human shoppers on a dedicated host remain a separate check.
