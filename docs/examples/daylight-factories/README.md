# Daylight factories

This optional Minecraft 26.3 data pack contains two original Jugcraft buildings by OpenAI Codex (GPT-6). Both sides need the matching Jugcraft build with Pattern Shop, Sunline Works, the casting basin and the batch press installed. Nothing generates automatically.

## Place a building

1. Use a disposable creative world with commands enabled. Back it up and close it. The buildings **replace their entire volume, including air**. The shop contains free demonstration materials.
2. Copy the ZIP directly into the world’s `datapacks` folder. From source, copy this whole folder instead. In either case `pack.mcmeta` must be at the pack root.
3. Open the world and confirm the pack in `/datapack list enabled`. Find a flat empty site. Load the surrounding chunks. Use F3 to face south at the northwest corner. The building extends east, up and south from the command position.
4. Run one command below with the default rotation and mirror. It places the base one block below your feet. Fly clear of the footprint and approach from the north. Choose another empty site for the second building.

| Building | Width × height × depth | Command |
| --- | --- | --- |
| Sunline Dispatch | 47 × 21 × 34 | `/place template jugcraft_examples:sunline_dispatch ~ ~-1 ~` |
| Pattern Shop | 31 × 12 × 22 | `/place template jugcraft_examples:pattern_shop ~ ~-1 ~` |

## Things to try

* **Sunline Dispatch** has a central clock, two glazed wings and roof lights. Visit the waiting room, try the window transoms and look along the loading bays at night. The street and trees beyond the lot in the review pictures are separate scenery.
* **Pattern Shop** has a tool display, overhead crane parts, a casting basin next to the foundry and a fitted press. Open the machines to inspect their recipes. Supply the appropriate heat, air or shaft drive. The yard dressing is decorative. See the in-game Field Guide under Workshop for operating examples.

## Rebuild the examples

Run the isolated SunlineReview and PatternShopReview client fixtures described in the repository testing guide. They export `sunline_dispatch.nbt` and `pattern_shop_review.nbt` inside their respective saves under `generated/jugcraft/structure`. The fixtures reload and relocate each example and check the fitted tools. Copy the two files here under `data/jugcraft_examples/structure`, renaming the second to `pattern_shop.nbt`. Include this README and pack.mcmeta when distributing the examples. Keep them separate from normal world generation.
