# Sunline Works

Local Jugcraft building set, 5 December. Original models, palette tiles, handbook and example by OpenAI Codex (GPT-6). The example also uses existing Meridian, Millworks and Pattern Shop blocks.

Start with **one aluminum plate and smooth stone** for four satin skins. Dye groups of four white, cyan or black. Each finish has stairs and slabs. The 44 pieces include those twelve building blocks. Search *Sunline Works* in the handbook for illustrated groups, or look up a piece in Find items for its ingredients.

* Set piers six blocks apart. Run trusses between them using aluminum magnesium plate and iron bars. Reverse a knee brace by facing the other way. Tie beams run across the other axis.
* Stack picture windows or reeded windows. Matching panes remove inside trim in both directions. Stand outside facing the front to turn the left corner with return glass. Place the right corner facing out of the right side instead. Rounded stripes and lit canopy ends follow the same rule. Rotate the full run for another frontage.
* Skylights join horizontally and can be walked on. Use wired glass over work areas. Transoms slide into their headers by hand or on a redstone edge. Pair glass doors normally. Louvers and fins are fixed.
* Use an empty hand on a bay number. Crouch to count backwards. A comparator reads 1–12. A separate powered lane signal changes from a stop bar to a lit arrow. Wire it to the actual control if it should show door status.
* Sit in the waiting chairs, use file drawers for storage and check the shift clock for world time. Its hands are painted. The timetable, plants and counter are scenery. Stack wall tubes for tall illuminated stripes.

## Reproduce the examples

The [optional creative pack](../examples/daylight-factories/README.md) already includes both finished examples. Use the [building lists](../examples/BUILDING_LISTS.md) for survival costs and floor plans. The pack uses the `jugcraft_examples` namespace. The following instructions are for regenerating the raw templates in a test instance.

Run the isolated client reviews in [Testing](../TESTING.md). SunlineReview writes `sunline_dispatch.nbt` (47 × 21 × 34). PatternShopReview writes `pattern_shop_review.nbt` (31 × 12 × 22). Both go under the test save's `generated/jugcraft/structure/`. Each review reopens the file and checks the restored blocks in another part of the same world. The shop check also verifies the two fitted stations. Street extensions and distant trees in the exterior photos are outside the saved plot.

To try one in a disposable creative world with matching Jugcraft, close that world, copy its example into the same relative folder, reopen and use `/place template jugcraft:sunline_dispatch ~ ~ ~` or `/place template jugcraft:pattern_shop_review ~ ~ ~`. Stand at the northwest base corner with ample clear space east, up and south. Approach from the north. Use default rotation. The volume includes air and can replace builds. The shop includes sample stock and equipment. Keep it out of survival saves.

The standard materials generator calls `tools/sunline.py` through `builders_yard.py`. Regenerate the handbook and field sources after edits. YardGameTests checks the actual crafting results and tool tags. SunlineGameTests checks joins, transom clearance, selector and door. YardClientTests bakes all states.
