# Christmas at West Gate Harbour

From the city gate, look between two tall peppermint hooks and down an open aisle to the water. A baker works across from the wrapping counter. The big fir stands to one side of the quay so players wrapping gifts can see the boats. A separate pair of furniture kits lets players furnish their own Icelandic hot spring.

## First local collection

| Piece | What a player can do |
| --- | --- |
| Main Square Christmas Fir | Find the 31-block tree on the original spawn-city market plinth after the Harvest Feast. Eight tiers of spruce carry red and gold ornaments beneath a lit star. Its eight gift piles hold sixteen public gifts in total. Crouch and use to give a stack, or use a pile empty-handed to collect. |
| Harbour Gift Fir | Place one tree item on a solid footing with a clear 3×3 footprint and five blocks of headroom. Crouch and use a stack on the skirt to wrap the entire stack. Empty-hand use collects a parcel. There are eight piles with two parcels each. Click a particular pile to choose it or use the trunk to distribute or collect automatically. The tree is a **public gift exchange**. Use an existing recipient-locked present if the contents are for one person. |
| Peppermint Lane Lamp and Boulevard Lamp | Set a 3-block lamp beside a stall or a 5-block lamp at an entrance. Turn the hook inwards to light the path. Both have an iron foot, a solid peppermint crook, a hanging lantern and a switchable light. Leave room at the side for the hook. |
| Wind-Carved Snowdrift and Shovelled Snow Pile | Craft two drifts from two snowballs, or two piles from three. Place a low tapered drift across the wind or tuck the taller shoveled heap against a kerb. The collision surface follows the visible snow. Both stay in place as decorations across seasons. |
| Eave Icicle Fringe | Ice and a snowball make four fringes. Hang them under a supporting beam. Five solid, offset ice teeth of different lengths join a common frozen lip. |
| Hot Spring Changing Kit | Open the kit for a slatted sitting bench, a wool-lined peg rail and a boot tray. A second bench beside the first extends the seating. |
| Hot Spring Pool Kit | Open for a gated stone overflow spout, a wooden dipper pail and a pool lantern. Put a water source immediately behind the spout, then use the gate to show the running stream. |

The **23×22** quay has three timber stalls and a five-block promenade between the peppermint lamps. Inga tends the green wrapping booth, Oskar serves the red bakehouse and Marta runs the blue toy stall. Each has a north-facing water view from the promenade, with wreaths, icicle eaves, string lights and different goods on display. Use a keeper or their counter. All three counters have survival recipes and work away from the quay.

Hold the stack you want to give, open the wrapping counter and pick someone from the address book. **Wrap & post** puts the whole stack in their private inbox. **Wrap & carry** gives you a labelled parcel for hand delivery or placement under either gift fir. Only the named recipient can open it. They can also collect at any wrapping counter if the parcel goes missing. Collecting by either route redeems it once. Player names enter the address book when they join and stay available while offline. Custom names, book pages and item components travel with the original stack.

Oskar sells three gingerbread cookies for 8 Jugs, two apple cider doughnuts for 10 Jugs or a mulled cider for 15 Jugs. Marta sells a spinning top for 35 Jugs, a turkey pull toy for 60 and a Mayflower model for 125. Gift wrapping and collection are free.

An operator can place the market once on a surveyed empty site with `/place template jugcraft:holiday/west_gate_winter_market ~ ~ ~`. The origin is the northwest deck corner at paving height with water to the north. Allow nine blocks vertically. Placement writes the authored blocks and spawns the three keepers. The live quay needs a site survey before installation.

### North mole market site

On the furnished November harbour copy, the candidate deck runs from **(1036, 64, 423)** to **(1058, 64, 444)**, north of the lighthouse walkway. From the quay at **(1056, 65, 448)**, walk north onto the timber landing, turn west, then head north between the peppermint lamps. Follow the market aisle north to the water. Inga's wrapping booth and Marta's toy stall are on the west side. Oskar's bakery is on the east.

An operator can use `/jugcraft town wintermarketsite` to survey the current world. Visit the waterfront so the lighthouse, three piers and quay are loaded. The survey checks the full deck and approach, underwater timber bearings, recorded claims, preserved decorations, fixtures and occupants. It also checks for existing winter counters in the working harbour, from X 1024 through 1087, Z 416 through 559 and Y 48 through 95. A counter elsewhere in town is outside that search. A refusal gives the position or the unavailable chunk. The command only inspects the site. The copy-world preview builds the landing and supports before placing the template. The ordinary template command places only the market deck and stalls.

The gangway meets the open quay east of the lighthouse parapet. On the copied harbour the timber plan uses 259 blocks. Its eleven piles end on sand and gravel between Y 47 and Y 55. The northern crossbeam sits one block back from a shallow sandbar. The north beach path and all three boat piers stay open.

Keep the harbour fir accessible when the season ends. At this site the survey reports how many parcels the fir still holds. The manually placed harbour market stays in place across the calendar change, so a returning player can collect later. Keep the wrapping counter available for addressed deliveries. The automatic January changeover belongs to the separate city-square fir.

In Survival, the player walked from the quay to all three counters, opened each menu and returned with auto-jump disabled. The survey detected a barrel placed in the aisle and a winter counter elsewhere on the quay. After reopening the save, all seven cookies were collected from the parcel left under the fir.

To repeat the preview, set `JUGCRAFT_NORTH_MOLE_SAVE` to a closed, furnished November harbour with the coastal walks and run the registered `NorthMoleMarketWalkthrough` client test. OpenAI Codex (GPT-6) used the existing market template and built its timber approach for this site. [North mole and market in Minecraft](../images/yuletide-market/north-mole-market.png)

### November 28 live harbour survey

The Modrinth Overworld save contains a working market beside the lighthouse. Its wrapping counter stands at **1036, 65, 430**, the bakery at **1046, 65, 436**, the toy counter at **1036, 65, 440**, and the public fir at **1045, 65, 426**. Keep this market and its approach open.

The read-only survey covered all 36 harbour chunks (X 64–67, Z 26–34). The proposed deck overlaps 662 occupied cells, including the public fir, both vanilla and cider barrels, and a smoker. A villager was saved in the proposed work area. The saved land registry and operator records contained zero overlapping claims or cuboids there. Ownership of individual placed blocks cannot be inferred from a region file. The fir inventory and addressed post queue were both empty in this snapshot. Contents can change while the server is running, so recheck parcels before any future work.

## Christmas build list

### November 22 winter windows

Craft Frosted Glass with glass and a snowball. Add an oak trapdoor to the same recipe for a Frosted Oak Window with a four-light wooden frame. For Frosted Abbey Glass, combine a piece of Jugcraft Abbey Glass with a snowball. Its rose and amber lights keep their original lead pattern.

Six matching blocks in two rows make sixteen thin panes. The panes connect to neighbouring panes and wall blocks and can be placed in water. Recover the glass or the panes with Silk Touch. All three designs use permanent decorative frost.

The Minecraft 26.3 survival tests crafted all six items, placed panes in water, joined them to ordinary panes and walls, detached a neighbour and checked breakage with and without Silk Touch. The gallery shows the clear, oak and Abbey designs from left to right. [Winter collection in Minecraft](../images/winter-collection-nov22.jpg)

OpenAI Codex (GPT-6) painted the corner crystals and oak frame in `tools/frosted_windows.py`. The abbey design uses Jugcraft's existing `textures/block/abbey_glass.png` under the frost. Textures use the vanilla translucent glass and pane models. Regenerate the artwork, recipes, unlocks and models with `python tools/frosted_windows.py`.

### Christmas decoration batches

Each row is a separate art batch. Review a dressed corner at player height before moving on. Items in this table are proposed work beyond the first collection.

| Batch | Pieces | How the set fits together |
| --- | --- | --- |
| **1. Market traders** | Hot-cider urn with a brass tap, spice-bun display, gingerbread bakery sign, wool-canopied toy stall, hinged gift counter hatch, striped wrapping-paper rack, twine dispenser | Give each booth one silhouette visible from across the lane. Place working props within reach of a customer and leave vendor access at the side. |
| **2. Gift exchange** | Addressable gift label, wrapping station for signed books, staffed collection counter, two-deck parcel handcart, numbered parcel cubbies, handbell for collecting a delivery | Use the public tree for gifts anyone can open. Build private delivery around the existing recipient-locked presents. A sender needs to know exactly when the recipient can collect. |
| **3. Evergreens** | Broad noble fir in a town-square planter, narrow apartment tree in a stoneware pot, tabletop carved tree, trestle tree-sale rack, wicker tree collar, cranberry-bead chain, glass harbour-boat ornament | Give each tree a different profile. Reuse the existing stackable sections, coloured baubles and tree lights wherever they fit. Leave player room beneath outdoor branches. |
| **4. Light at the water** | Bell-and-star entrance arch, heavy timber messenger posts for sagging light strings, gabled lantern shelter, coloured-glass window star, floating mooring lantern, hanging brass carillon | Use existing Holidayworks bulbs and garlands. See a lantern through the arch and open water between the posts. Keep the wrapping counter brighter than the far pier. |
| **5. Dining room and hearth** | Carved spruce settle with a quilt, red table runner with drooping ends, tiled stove surround, mantel with stocking pegs, three-tier candle pyramid, mulled-drink tray, carved toy chest, sleigh bed with a patchwork quilt | Mix furniture a player can sit on or use with pieces small enough to put on existing tables. Give runners an end section so a long table reads as one piece. |
| **6. Big street pieces** | Passenger sleigh with a folded lap blanket, reindeer harness stand, carved carousel stag, clockwork nutcracker at the gate, walk-through gingerbread arch, postbox shaped like a snowbound cottage | Group by use. Keep a clear boarding side for the sleigh and an actual passage under the arch. Check outlines against buildings in silhouette. |
| **7. Snowbound harbour** | Snow-capped bollard sleeve, snow ridge for a gable, frozen gutter elbow, plough blade leaning on a shed, boot tracks at a shop threshold, net basket with a dusting of snow | Preserve places to fish, moor boats and see across the quay. The shallow drift, taller pile and solid icicle fringe already cover the first three snow silhouettes. |

## November 28 street and counter collection

The owner's six [street, tree and tabletop references](../TODO.md#november-22--christmas-decorations-and-frosted-windows) became fourteen placeable decorations. Each has a year-round crafting-table recipe and an inventory entry under Functional Blocks. Collect the first ingredient below to learn its recipe.

| Piece | Recipe unlock | In the world |
| --- | --- | --- |
| Garland Boulevard Lamp | Lantern | A five-block post with an evergreen spiral and a red bow below the lantern. Use any section empty-handed to switch it. Leave the two upper cells under the crook clear for placement. |
| Candy-Cane Postbox | Red wool | A decorative red enamel box on a striped post. The wrapping counter still handles addressed parcels. |
| Lit Evergreen Garland | Spruce leaves | Hang on the solid side of a counter or wall. Adjacent sections facing the same way join, so bows frame the ends of a run. One craft makes three swags. |
| Starlight Parcel Fir | Spruce leaves | A street tree with a gold star, glass ornaments and ribboned parcels. Plant the trunk at the center of a three-by-three space with five blocks of headroom. Pick up and replant a previously placed two-block fir to use the larger design. |
| Gingerbread Bench | Spruce planks | Place with two clear ground cells. Use an empty hand to sit next to the iced gingerbread figure. Dismount normally. |
| Top-Hat Snowman | Snow block | A two-block snow sculpture with a banded top hat, carrot nose and red scarf. |
| Candy-Cane Hedgerow and Lantern Hedge Post | Spruce leaves and lantern respectively | Line up hedges behind the bench, then cap each end with a low lantern. Each hedge recipe yields two sections. |
| Ribboned Table Fir | Spruce sapling | A little potted evergreen with a gold topper and ornaments, sized for a single table cell. |
| Copper Chamberstick | White candle | A handled copper taper holder. Light the wick with flint and steel or a fire charge. Snuff it with an empty hand. |
| Iced Gingerbread Plate | Jugcraft gingerbread cookie | Two iced biscuit figures on green-edged dishware. Oskar and the existing gingerbread recipe supply the cookies. |
| Red-Bow Evergreen Wreath | Spruce leaves | A dimensional evergreen ring with berry clusters and a folded red bow. Hang it on a solid panel. |
| Woven Yuletide Runner | Red carpet | Three thin red-and-gold runner lengths per craft. Align successive pieces to continue the woven border. |
| Ribboned Parcel Stack | Paper | Three individually wrapped display boxes for a shelf or the floor beneath a tree. |

OpenAI Codex (GPT-6) authored the models using the owner's November 22 reference images. Run `tools/festive_street.py`, `tools/festive_square.py`, `tools/yuletide_table.py` and `tools/christmas_furnishing_data.py` with Python to rebuild them. The street atlas samples Jugcraft's Deepstead hammered brass. The tabletop pieces reuse the toy railway enamel palette, vanilla copper and an original woven runner texture.

Seven dedicated Minecraft 26.3 tests exercised crafting and recovering all fourteen pieces in survival, seating a player beside the figure, switching the boulevard lamp, lighting and snuffing the taper, joining garlands and breaking either half of the snowman. The fir test also replanted an older tree, checked obstructions in the canopy and at ground level, placed the tree in four orientations and recovered one item when the trunk lost its footing. A local graphical client placed the collection from inventory and captured the outdoor scene and counter. The four generators reproduced all 155 checked resources byte-for-byte.

**Scale in the street scene.** The Starlight Parcel Fir measures 4.85 blocks from its skirt to its star and 2.91 blocks across its outer ornaments. The Ribboned Table Fir fits on a single counter block. For future outdoor pieces, place the prop beside a standing player, the two-block-wide bench and the five-block boulevard lamp before judging its size. Keep the camera back far enough to see the ground and the top of the prop in the same frame.

[Winter square](../images/yuletide-market/winter-square.png) · [Street fir beside a player-sized mannequin](../images/yuletide-market/parcel-fir-scale.png) · [Gingerbread bench](../images/yuletide-market/gingerbread-bench.png) · [Tabletop display](../images/yuletide-market/christmas-counter.png) · [Boulevard lamp at night](../images/yuletide-market/garland-lamp.png)

## Snowbound harbour crafts

These five pieces can be crafted throughout the year. All appear in Functional Blocks.

| Piece | Recipe unlock | Placement and use |
| --- | --- | --- |
| Cranberry Bead Chain | Sweet berries | Hang a row on a solid wall. Spruce tips, red berries and pale wooden beads follow the drooping cord. Brass hooks and red tails finish each exposed end. Each craft makes three. |
| Harbour Window Star | Gold nugget | Hang the eight-point mariner’s star beside a window or on its frame. Amber and blue panes give off light level 8. |
| Hearth Candle Pyramid | White candle | Set the carved wooden pyramid on a table or mantel. Flint and steel or a fire charge lights its four tapers. An empty hand snuffs them. |
| Gatehouse Nutcracker | Spruce planks | Leave two blocks of headroom on a solid floor. Use either half empty-handed to open the painted soldier’s jaw. It clicks shut after twelve game ticks. |
| Snow-Capped Bollard | Snowball | Stand the short rope-wrapped timber posts along a quay. Each craft makes two. |

OpenAI Codex (GPT-6) authored the geometry with Jugcraft’s toy-railway enamel atlas. Run `python tools/snowbound_harbour.py` and `python tools/christmas_furnishing_data.py` to rebuild the assets.

The existing Holidayworks strings use three shapes and seven colourways. Each of the 21 block IDs has four wall orientations and two twinkle states. In the Minecraft review, all 21 placed from inventory and changed state with an empty hand. The nine strings in the market template now follow the rear stall walls. The template uses the same clockwise facing value that the item saves on placement. The read-only north mole survey checks the current world before installation. An occupied cell, including a previously placed string of bulbs, prevents placement in that footprint.

Dedicated Minecraft 26.3 tests crafted all five pieces and checked the nutcracker's timed jaw and single survival drop from either half. The client test placed each decoration, lit and snuffed the candle pyramid, and removed the center of a bead chain to check the new ends. [Harbour crafts in Minecraft](../images/yuletide-market/snowbound-quay.png) · [All Holidayworks bulbs in both states](../images/yuletide-market/holidayworks-bulbs.png)

## Christmas toy railway and candy house

The owner's [toy train display](../images/christmas-decor-2026-11-22/01-toy-train.png) is available as two placeable decorations. Craft the Christmas Toy Railway with two gold nuggets, a copper ingot, two rails, a minecart and three red wool. A rail unlocks the recipe. Set it on six clear floor or tabletop cells in a three-by-two rectangle. One item places the patterned mat, sleepers and twin pale rails in the direction you are facing.

The green-and-gold locomotive pulls its tender, a cream coach, a miniature tree wagon, a coal wagon and two red coaches around the oval. One lap takes sixteen seconds. Use the display with an empty hand to pause or resume at the same point. Breaking any part in survival returns the complete railway.

The separate Snow-Roofed Candy House fits on a shelf. Its gingerbread walls have gumdrop windows, peppermint corner posts, a small chimney and a white icing roof. Craft it from a cookie, two sugar, a snowball and a spruce slab. A cookie unlocks the recipe.

OpenAI Codex built the geometry against the owner's original screenshot. Run `python tools/christmas_toy_railway.py` to regenerate the models and textures. The enamel atlas samples Jugcraft's hammered brass for the metal fittings. Minecraft bakes the six different car models through Fabric's model-loading API. A single clockwork block entity saves the clock and paused position for the whole display.

## The tree in the main square

With the default US calendar, the cornucopia stays up throughout Thanksgiving weekend. In 2026 the city fir takes its place on November 30 and accepts gifts through January 6. Town decorators make the change in existing cities as well as new ones when the square is loaded. The harbour tree is still craftable year-round.

At season’s end the city tree accepts collections only. Once all gifts have been taken, the next seasonal pass restores the square. A player build in the canopy’s path also holds up installation, and clearing that space lets the town try again.

### Repairing the spawn Christmas tree

The December 3 source adds a one-time repair for the main square. The original Christmas release `20261202.1` predates these commands. Check command availability before using them. Keep the square loaded and make a world backup before overwriting edits.

1. During the Christmas season, run `/jugcraft town fir preview` as an operator. It reports the number of changes, saved decoration protections and example coordinates. A refusal identifies the chunks to load or obstructions to address. Preview leaves the square unchanged.
2. Review the affected positions. From the server console or an owner-level account, run `/jugcraft town fir apply`. This can replace ordinary player blocks where the fir goes. It removes surviving pieces of the former display and leaves unrelated builds in the gaps. Storage, overlapping protected sites and players in the way can prevent placement.
3. Look for the verified completion message, then preview again. Expect zero changes and zero saved protections to clear. Save the world. If a write was interrupted, resolve the reported obstruction and repeat the repair.

Use the same apply command to return a manually placed matching fir to the seasonal calendar, even when the preview reports zero changes. The command verifies the tree and gift inventory before recording ownership. Existing parcels remain collectible. Only the repaired display loses its saved decoration overrides. The harbour fir, other town decorations and future automatic placement checks keep their usual protections.

On December 3, 2026, Jugcraft Summer received the tree by console on release `20261202.1`. All 1,393 positions matched, including the gift base at `1400 115 504` and the tip of the star at `1400 145 504`. The world was saved and the temporary pack disabled. Run the adoption step above when the command reaches the server. Other worlds use their own town origin.

OpenAI Codex (GPT-6) implemented the command and tested it on a dedicated server. `CityChristmasTreeGameTests` covers refusal with stored items, replacement of an ordinary edit, adoption without rewriting an existing tree, preservation of parcels and nearby builds, and seasonal cleanup after the last collection.

## Art and town placement

Follow [the pack art guide](../ART_DIRECTION.md). Broad warm-cream bands and different lantern fittings distinguish the two lamps. Give the fir a stepped canopy, an open skirt, a visible trunk and a topper readable from the entrance. The dark basalt, weathered timber and folded blue wool belong together at the hot spring. Check visible backs, undersides, real placement footprints and scale against a one-block table.

Codex implemented the local collection. Claude supplied a pre-build art review for the market. It called for a clear view to the water, warm pools of light separated by darker pavement, an off-axis fir and staggered rooflines. Before seasonal installation, survey the real quay, preserve player blocks and claims, and designate a safe way to keep unclaimed gifts when seasonal scenery is removed.

## Local verification

The city fir passed the packaged-blueprint clearance check and all three existing harvest-scene checks. Three dedicated Fabric server tests exercised the calendar over ten holiday seasons, resolved every authored block state, and exchanged a seven-cookie gift between two survival players across season close. The rendered client test migrated the actual square from the cornucopia to the fir and back to winter, including an occupied canopy, outstanding gifts, and a city still under construction. The local JAR was built from the checked resources.

[City fir by day](../images/city-christmas-fir-square.png) · [Street view at dusk](../images/city-christmas-fir-lights.png) · [Public gift piles](../images/city-christmas-gift-piles.png)

On November 18, all 12 focused Fabric server GameTests passed together on Minecraft 26.3. Five exercise the tree, including two-player exchange, full capacity, inventory persistence, protection and recovery of gifts on breakage. Two cover the peppermint lamps, three cover the bathhouse and two cover the snow and icicles. The filtered client test loaded the actual market template, deposited twelve parcels and rendered eight views. In the second review, the tree was visible from the entrance and the demo spring had a contained feed. The local JAR build passed.

![The gift fir with twelve visible parcels on the quay](../images/harbour-gift-fir.png)

[Market entrance at dusk](../images/harbour-winter-market.png) · [Snow and icicles under a stall eave](../images/harbour-winter-eaves.png)
