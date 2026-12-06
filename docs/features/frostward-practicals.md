# Eight practical classes at Frostward

Bring a torch, coal, packed ice and a water bucket. Find a colored floor seal, stand on it and read the open manual at the right end of the bench. Use the large instrument in the middle. You keep everything you show it. Crouch to place a block against the display.

The College journal counts your own eight marks and points to a remaining class. Any order works. Friends can share the benches. These exercises add no research costs, prerequisites or shortcuts. Completing all eight reveals a message from the first class.

## A quick tour

| Where | School | Try this |
| --- | --- | --- |
| Upper teaching gallery, west | Radiance | Compare a torch with a dimmer block. The meter checks the light emitted in the default state. Aim for 12 or higher. |
| Upper teaching gallery, east | Echo | Play the carillon. Repeat middle, low, high, middle on the three small bells within a minute. The colors, base marks and text work with sound off. Use the carillon again to reset. |
| Undercroft, northwest | Ember | Compare sticks and coal in the calorimeter. Look for enough burn time for eight standard furnace operations. |
| Undercroft, northeast | Rime | Watch the ice cabinet thaw. Show packed or blue ice. |
| Undercroft, southwest | Strata | Inspect the arch between the springing stones. At home, place all three facing the student with the left stone on the student's left. |
| Undercroft, southeast | Hollow | Project a shadow, then show a filled water bucket while the drop is visible. Use the lantern again if it goes dark. |
| West cloister roof | Tempest | Take a reading under open sky. It reads world weather, so the College's local snowfall can look different. |
| East cloister roof | Verdance | Use the lens beside mature wheat. If someone harvested it, replant and let it ripen. The lens works with other mature crops at home too. |

## Build a classroom anywhere

Each school has ten craftable pieces. Its bench, floor seal, instrument and manual go with six small exhibits. Stack the specimens on shelves or use the pieces separately. The instruments work away from the College. Keep the three bells within four blocks of the carillon and facing the same direction. Only temporary light and music use scheduled ticks.

Fresh College placements include the displays. Existing builds stay intact. Players there can craft the same stations. Do not overwrite an occupied campus to install the furniture.

## Maintenance

OpenAI Codex (GPT-6), December 3 local work. Edit the art in `tools/home_practical.py`, routes and staging in `tools/academy_practicals.py`, and interactions in `AcademyPracticals.java`. Preserve the order of the eight school IDs in Java because saves store a bit per school. Keep timed rehearsal state separate from saved marks. Run the home, Academy data and College template generators after applicable changes. The template tests check access to every counter position. Academy game tests exercise the stations and the client walkthrough visits all eight in a real placement.
