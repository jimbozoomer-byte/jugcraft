# Building lists and creative examples

Use the [daylight factories](daylight-factories/README.md) for the casting shop and dispatch hall. The [three earlier buildings](three-buildings/README.md) contain the gatehouse, hall and mill. Each pack is optional. Install matching Jugcraft builds on the client and server.

**Try the commands only in a backed-up creative test world.** Both packs can overwrite blocks. The daylight templates place air throughout their rectangular volume. The earlier templates skip unlisted spaces. Trees, walls and other obstructions there can remain inside the building. Neither pack adds automatic world generation.

## Make a shopping list

From the checkout root run `python tools/building_examples.py --out <output-directory>` with a new output directory outside the checkout. Omit the option to check the sources without writing anything. The export contains two ready-to-copy ZIPs, a spreadsheet-readable `building-lists.csv` and a `buildings.json` file for planning tools.

Filter the CSV by building and list. **Use Gather as your shopping list.** Adding every column or section together will count materials more than once.

| List | What the quantity means |
| --- | --- |
| placed | Finished items to bring if you already have them made |
| gather | Ingredients to collect if making the four architectural sets from scratch |
| crafts | Number of crafting-table operations, in dependency order |
| spare | Finished pieces left after those batches |
| sample_inventory | Optional demonstration contents saved inside the shop |
| bucket_fills | Water cells in the moat. Refill the same bucket |

Gather expands Citadel, Millworks, Pattern Shop and Sunline Works. It follows the main shipped crafting-table recipe. Other items, including machines, stop at their item IDs. Use **B → Find items** or the workshop pages in game to go further. Stonecutting, machine alternatives, local pack overrides and stock you own can change costs. Each building is calculated separately.

A six-slab batch uses three bricks. A four-stair batch uses six more. If you also want two loose Honey Firebricks, you need eleven total. Three four-brick crafts cover the lot with one spare brick. The planner combines all demand for a piece before rounding.

## Read a floor plan

The JSON has a shared recipe catalogue and five plans. Each plan includes the placement item counts, optional inventory, dimensions, palette and layers. Coordinates start at the lowest northwest corner. Read `layers[y][z * w + x]` with X increasing east and Z increasing south. A value of `-1` means untouched. Otherwise look up the index in `palette`, including its facing and connection properties. Explicit air clears the cell.

| Example | Entrance | Placement items | Notes |
| --- | --- | ---: | --- |
| Pattern Shop | North | 1,890 | Place a single item for the whole foundry and one for the press. Leave room in front of the shaft connections. |
| Sunline Dispatch | North | 3,488 | The large clock occupies nine cells. The two upper door cells come with the lower halves. |
| Three Banners | South | 2,524 | Includes one refillable water bucket for 80 cells. The lowest layer is below the road. |
| Hart Hall | South | 1,571 | Leave the ladder to the weaving loft clear. |
| North Mill | South | 2,593 | Place shutters at the top. The diagonal clinker walls use ordinary wall items. |

To update an example, edit its source template and review its instructions. Run `python tools/test_building_examples.py` to check dimensions, costs, ordered recipes, shared batches, special placements and ZIP contents. Recheck actual placement in an isolated world after any block or template change.

OpenAI Codex (GPT-6) authored this export and guide.
