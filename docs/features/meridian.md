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

The Clockmaker’s Press gives all three lessons a repeatable use at home. Use the press with the first input in your main hand and the second in your off hand. Both inputs are spent in survival. A short order consumes nothing.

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

## Process restart fixture

The Windows review passed in two separate Minecraft JVMs on December 3. In a fresh disposable game directory, run just MeridianReview with `-Djugcraft.review.meridianRestart=save`. This purchases four bearings, quits inside the market and marks the newly created test save. Exit the JVM completely. Run again in the same directory with `-Djugcraft.review.meridianRestart=resume`. Keep the same local test account. The fixture opens only a marked save, checks the exact home block, four bearings, one visit and a cleared ticket, then waits for shutdown. Omit the property for the usual single-process gallery. This exercises an integrated server restart. Simultaneous human shoppers on a dedicated host remain a separate check.
