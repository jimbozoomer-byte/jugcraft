# Life in the Frostward towers

Local work on 3 December 2026 by OpenAI Codex (GPT-6).

Enter either round residence from the court. The west tower has a red supper room, chess and a writing corner. The east has a blue natural history classroom, a propagation bench and the original enchanting alcove. Follow the railed stairs up to the three bedrooms in each tower, then climb the opposite stair to the reading loft or the copper and glass herbarium. The high arches lead onto the lookout walks.

## What players can make

The agriculture recipe book unlocks each of 68 shapeless recipes from its first material. Search by the display name or browse the home items. All can be placed independently.

- Sit in a reading chair. The writing desk and porcelain washstand are furniture.
- Archive drawers, herbarium drawers and the banded dorm trunk store items. Their fronts change when opened.
- Switch the reading lamp, rune lamp and blue brazier by using them.
- Set out a raven quill, illuminated manuscript, scroll rack, book cradle, specimen case, magnifier, flower press, propagation bottles, pan balance, mortar or tincture stand.
- Dress a room with folded robes, slippers, a breakfast tray or the chess problem. These are static displays. The books grant no research and the samples grant no ingredients.

## The teaching collection

The second set adds 20 pieces. Look for the same constellation on the lecture slate and the loose chart. The brass armillary, painted globe, transit telescope, sandglass and chalk tray complete the lesson. In the stacks, look for a book trolley, stacked folios, catalogue, binding press, wax seals and a scholar bust. The map drawers have working storage. The crescent light and branching candelabrum switch on and off. The private rooms have a blue porcelain tea service, framed fern, seedling bell and violet urn. Apart from the drawers and lights these are decorative models.

`tools/academy_collections.py` checks for occupied spaces and missing supports as it places the new collection. The existing reading gallery rails stay in place. Run ArchiveClientGameTests for seven close views including the glass, and AcademyClientGameTests for the furnished rooms.

## Below the residences

Follow the two lamps and the little sign on the south side of either common room. A two-wide stair turns back on itself underneath the floor. The west bakehouse has two usable smokers, a furnace, a crafting table, a filled cauldron and a long pastry island. The eastern bathhouse has a shallow 7 by 5 pool, privacy screens and a dressing area. The pool is ordinary water. Neither room changes research or supplies free inventory.

This third set adds 24 pieces. Pantry cupboards and linen lockers store items. Both lanterns switch on and off. The bath stool seats one visitor. Stack reed panels for a taller screen. The remaining kitchen and bath objects, including the little loaves in their basket, are decorative. Use the existing tabletop food system for individual servings.

`tools/academy_services.py` checks the foundation before carving. The stair test covers both flights, the turn, exits, signs, sealed pool and ovens. The floor plan keeps the tower outlines and the older station positions.

## Building and checking

The original pixels and models live in `tools/home_college.py` alongside `tools/home_archive.py` and `tools/home_services.py`. The regular material and texture generators include them through Home Interiors. `tools/academy_residences.py` furnishes the existing shell, repairs three interrupted stair treads, protects both floor openings and preserves the original stations. Run `python tools/winterhold_academy.py` after a layout change and commit the regenerated template. Run `python -m unittest discover -s tools -p test_winterhold_academy.py`, HomeInteriorsGameTests and AcademyClientGameTests. The last test places a full copy in a disposable world and captures the rooms and outer roof.

Only new placements receive the revised layout. Never paste the whole template over an occupied campus to refresh its furniture. The larger curriculum and remaining campus work are separate.

## Terraces and stair rails

The December pass adds two craftable, connecting fence styles and a brass star lantern. The current authored campus uses 583 dark posts around the terrace, 201 pale ones on upper floors and 63 post lights. A stone ledge extends each exposed stair to carry its rail. The bridge mouth stays open where the terrain generator takes over.

The template generator follows walking cells from the court, includes steps and hand-openable passages and checks for gaps of at least four blocks. The regression test also checks neighboring post connections. Roof coping, sloping roof slabs and two study roof caps remain climbable. This is a route check on a template. Jumping, actual Survival collision and the join to generated terrain still merit a human walk. Only new placements change.

The iron and ivory rails also use the shared diagonal connection system. Their diagonal arms come from the same side geometry as the straight runs. The Survival collision fixture in AcademyWalkTests starts at the outermost authored bridge block, skirts the central ward on opposite sides on the inward and outward walks, visits the lecture desk and separately walks both ways on the four stair flights. It moves a standing test player in short steps. It does not test keyboard controls, all doorways or the transition to natural terrain. Terrain-aware placement is still future work.
