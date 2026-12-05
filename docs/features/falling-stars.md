# Falling Stars

Local development, December 4, 2026. OpenAI Codex (GPT-6) wrote the code, checks, models and original pixel scenes. This is the astronomy TODO's optional meteor project. The server needs Concordance enabled for observations.

## First night

Combine a cauldron, copper ingot, amethyst shard and spyglass in any order. Put the **Starfall Basin** outside in the Overworld with air and open sky above it. Use it empty-handed to read the eight-night forecast. Click a sample or use the arrow keys. Green marks are your own finds. The Public Forecast Board and Night Letters also name each shower.

Reopen the basin at night, look directly at it and select **Watch the fall**. Look up and to the right, then follow the trail back down to the bowl. Stay within nine blocks for five seconds. The window runs from 18:00 until the next dawn at 06:00. Start with time to spare. Snow and rain are fine.

The landing gives one placeable specimen, four star iron and four sky glass. On an Echo Comet night both material stacks double. The catch can drop at your feet if your inventory is full. Nothing damages the ground. Other people can see the streak, then take their own turn at the same bowl.

## Collection

| Moon | Find |
| --- | --- |
| Full | Sun Crown |
| Waning gibbous | Rose Flurry |
| Last quarter | Azure Sail |
| Waning crescent | Aurora Pines |
| New | Violet Eclipse |
| Waxing crescent | Ember Trail |
| First quarter | Silver Drift |
| Waxing gibbous | Twin Lanterns |

Each player can collect once per new world night across all basins. A catch marks your album even if you give the stone away. Only a personal catch adds a mark. Record all eight to receive the **Eight Nights Orrery** once. Use the orrery to play its chime sequence. Crouch and use it to read the album. A clock and eight different physical specimens make another orrery, so friends can pool their finds.

## Build a gallery

Search **starfall** in Creative or open **Falling Stars** in the Handbook. The collection has 77 placeable pieces, including the materials and specimens.

* Spare specimen plus paper makes its illustrated night print. Copy a print with paper. A specimen and calcite make eight phase mosaics instead. For more raw materials, combine a spare with an iron nugget or a glass block. These recipes consume the specimen.
* Sky glass, glass and dye make sixteen windows. Corners join into diamonds. Two matching windows make eight panes. Six colors have standing and pendant lanterns.
* Star iron with basalt, deepslate bricks, calcite or cyan terracotta makes a stack of sixteen matching building blocks. Each finish has stairs and slabs. Build taller rooms with the three column sections.
* Use specimen drawers for storage and sit on the plum stool. The lens, telescope and journal are display pieces. Set samples on plinths and hang the eight-color chandelier above them.
* Use the **Shower Signal Dial** to advance the chosen night, or crouch and use it to go back. Its face displays the phase. It emits strength 15 during that shower, even indoors. Run a lamp to your study as a reminder.

## Save and verification notes

The album is a versioned, death-persistent player attachment. It records the latest paid day and an eight-bit mask in moon phase order. Turning time backward cannot replay a paid date. The server checks the actual basin, sight and reach on start, then the player, current world, range, sky and date through landing. A disconnect, removal, dawn or restart cancels the short watch without charging a catch. The event creates no persistent entities, terrain edits or chunk tickets. Existing worlds need no regeneration.

The source is in `concordance/sky/FallingStars`, `agriculture/StarfallFurnishings`, `client/StarfallScreen` and `tools/starfall.py`. The material generator writes the catalog, pictures, models, drops and recipes. Run StarfallGameTests with NightLetterGameTests and the StarfallClientTests journey. The latter checks all registered states, opens the real forecast, watches all eight nights and counts the trophy. For human review, check trail visibility under different particle settings and whether the eight-night pace feels right on a populated server.

## Roof changes

OpenAI Codex (GPT-6) updated the server check to use the loaded chunk's direct skylight boundary. A stone roof stops a watch immediately, even while lighting catches up. A glass skylight higher up works. Keep the block immediately above the bowl empty. StarfallGameTests checks all four changes on one tick.
