# Citadel and Millworks

OpenAI Codex (GPT-6), local development.

Try the [optional example data pack](../examples/three-buildings/README.md) in a separate creative world. It includes a gatehouse with a working portcullis, a great hall with a weaving loft and a mill with a loading bay. The pack only supplies templates. Use the placement commands on an empty site after making a backup.

Search Creative for **Citadel** or **Millworks**, or open the Field Guide and look up the gatehouse or the production line. Both collections use ordinary items. Each piece has a crafting recipe. A stonecutter also cuts stairs, slabs and walls. Diagonal walls, joined edges and open doors cost no extra inventory slots.

The [building lists and floor plans](../examples/BUILDING_LISTS.md) cover these three examples and the two [daylight factories](sunline.md). They include placement counts, whole crafting batches and leftovers.

## The Three Banners

There are 80 Citadel pieces. Start with stone bricks, calcite and stone for Highkeep Ashlar. Mix in Mortared Flint sparingly. Use the darker Storm Basalt at the foot and pale Abbey Limestone to mark floors. Step blue shingles or wine pantiles up both sides of an odd span, then run the matching ridge down the centre.

* Leave three lanes through a gatehouse. Place a Lifting Portcullis in each lane on solid ground. Touch one to raise all adjoining unpowered lanes on that axis, up to 16. Aim at the overhead rail to lower them. A powered section separates manual groups. For a redstone entrance, power each lane. The arch pieces above are trim.
* Choose the Hart, Swan or Sun. Stack the same standard facing the same way for a single long hanging. Break out a middle panel to restore the pole and fringe on the two shorter pieces. Repeat the crest in glass and down the aisle.
* Face all the trestles the same way. The end supports move as the table grows. Use an empty hand to sit. Place the throne crest above the seat. The feast is a permanent display. A coffer stores items. Play different notes across the harp or lute and ring the bell by hand.

## The mill

There are 120 Millworks pieces. Eighteen material families cover dressed stone, cement and concrete, fired and glazed brick, and steel. Each has slabs, stairs and walls. The other 48 pieces fit out the building.

* Space piers four blocks apart for three lights of glazing. Matching windows lose internal borders horizontally and vertically, even when installed from opposite sides. Add arch ends and a centre course. Use trusses inside and sawtooth monitors along the roof. Vents, drains, drawings and cable drums are decorative.
* Attach a shutter at the **top** of each empty lane above a finished floor. Allow up to 16 blocks of height. Use adjoining columns together by hand or control them with redstone. Recover the top piece to move one. Leave room beside the entrance for bollards and mark the route with opposite stripes.
* Put a meter directly against the face you want to read, dial outward. JE needs a readable energy port. Fluid needs a compatible tank. Stock needs a container with a comparator reading. A dash means there is no readable connection. An empty connected store reads zero. Use the dial for more detail.
* The meter samples once per second while loaded. A comparator behind its output face reads 0–15. Feed the signal to a shift beacon or the bell, which rings once when power arrives. No inventory, energy or fluid moves through a meter. Lockers and parts drawers provide storage.

## Maintaining the collections

Edit the geometry and patterns in `tools/citadel.py`, `tools/millworks.py` and `tools/yard_surfaces.py`. Shared generation in `tools/builders_yard.py` writes the registration table, states, models, loot, recipes and unlocks. Use the regular material generator for the complete pack. Keep the existing item names stable. The Citadel recipes follow the agriculture furnishings switch, and Millworks recipes follow machines.

Run `YardGameTests` for live recipe resolution, drops, joining and splitting, gates, storage, tools and controls. Run `YardClientTests` for baked states and the three sample scenes. The latter writes `yard-gate.txt`, `yard-hall.txt` and `yard-factory.txt` to the isolated test directory. Each line gives local X, height above floor, Z and block state. These are cutaway building examples. Add foundations and surrounding terrain to fit your site. Containers and instrument readings are examples. The lists carry no inventories or player data.

## Pattern Shop

The machine collection includes 40 more building pieces. Search for **Pattern Shop** in the Field Guide or open the technology project **Fit out a foundry**. Craft the pieces at a table. Honey Firebrick and Blue Engineering Brick also have stairs, slabs and walls.

* Place the Pattern Tool Shelf above a Vented Tool Cupboard. Aim at one of the six positions and use a held item to put one there. Use an empty hand to retrieve it. Flat objects lean forward for inspection. A comparator reads from zero to fifteen. The ordinary pantry keeps its existing display angle. The cupboard has its own inventory.
* Put runway lengths side by side facing the same way. Under one, stack a trolley, drop chain and a hook or suspended ladle. Leave two blocks of headroom below the load. Roller tables connect the same way. The boundary marking has no collision.
* Mount a hood above a hot work bay. Craft a straight duct alone to switch between vertical and horizontal. The elbow's side opening faces you. Aim low on a side to connect below, high to connect above. Finish with a rain cap or a vent. Use inspection lights for real light, a stool for seating and the shift bell to call a break.
* The crane, ducting, time tickets, patterns, bins and roller tables are scenery. Use the separate [casting basin and batch press](bulk-furnaces.md) for production.

### Sample bay

`PatternShopReview` builds an open front, 31 wide, 22 deep and 12 high. Look south from the apron. The drawing office is on your left, the press and casting floor share the middle and the ladle bay is on your right. The rail sits seven blocks above floor level. Its runway hangs from the glazed roof. The review saves `jugcraft:pattern_shop_review` inside its disposable world. The example includes inventories. Use only in a separate creative test world with the matching mod. Loading a structure replaces blocks in its volume.

`tools/pattern_shop.py` defines the original pixel tiles, geometry, shapes, recipes and handbook chapter through Builders' Yard. Run `PatternShopGameTests`, `YardGameTests`, `YardClientTests` and the review for storage, joins, table recipes, tools and visual checks. Local December 2026 implementation, artwork, writing and tests by OpenAI Codex (GPT-6).
