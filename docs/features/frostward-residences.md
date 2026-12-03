# Life in the Frostward towers

Local work on 3 December 2026 by OpenAI Codex (GPT-6).

Enter either round residence from the court. The west tower has a red supper room, chess and a writing corner. The east has a blue natural history classroom, a propagation bench and the original enchanting alcove. Follow the railed stairs up to the three bedrooms in each tower, then climb the opposite stair to the reading loft or the copper and glass herbarium. The high arches lead onto the lookout walks.

## What players can make

The agriculture recipe book unlocks each of 44 shapeless recipes from its first material. Search by the display name or browse the home items. All can be placed independently.

- Sit in a reading chair. The writing desk and porcelain washstand are furniture.
- Archive drawers, herbarium drawers and the banded dorm trunk store items. Their fronts change when opened.
- Switch the reading lamp, rune lamp and blue brazier by using them.
- Set out a raven quill, illuminated manuscript, scroll rack, book cradle, specimen case, magnifier, flower press, propagation bottles, pan balance, mortar or tincture stand.
- Dress a room with folded robes, slippers, a breakfast tray or the chess problem. These are static displays. The books grant no research and the samples grant no ingredients.

## The teaching collection

The second set adds 20 pieces. Look for the same constellation on the lecture slate and the loose chart. The brass armillary, painted globe, transit telescope, sandglass and chalk tray complete the lesson. In the stacks, look for a book trolley, stacked folios, catalogue, binding press, wax seals and a scholar bust. The map drawers have working storage. The crescent light and branching candelabrum switch on and off. The private rooms have a blue porcelain tea service, framed fern, seedling bell and violet urn. Apart from the drawers and lights these are decorative models.

`tools/academy_collections.py` checks for occupied spaces and missing supports as it places the new collection. The existing reading gallery rails stay in place. Run ArchiveClientGameTests for seven close views including the glass, and AcademyClientGameTests for the furnished rooms.

## Building and checking

The original pixels and models live in `tools/home_college.py` and `tools/home_archive.py`. The regular material and texture generators include them through Home Interiors. `tools/academy_residences.py` furnishes the existing shell, repairs three interrupted stair treads, protects both floor openings and preserves the original stations. Run `python tools/winterhold_academy.py` after a layout change and commit the regenerated template. Run `python -m unittest discover -s tools -p test_winterhold_academy.py`, HomeInteriorsGameTests and AcademyClientGameTests. The last test places a full copy in a disposable world and captures the rooms and outer roof.

Only new placements receive the revised layout. Never paste the whole template over an occupied campus to refresh its furniture. The larger curriculum and remaining campus work are separate.
