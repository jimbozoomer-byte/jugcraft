# Railway stations

Local development on December 4, 2026. OpenAI Codex (GPT-6) wrote the implementation, tests, original pixel art and models. Use the Railway Stations chapter in the Engineer's Handbook for recipes. Search **depot** in the creative catalog.

## Try a first service

1. Put a **Railway Station Bed** under a level section of ordinary rail. If retrofitting, lift that rail, change the support and relay it. Allow room for the whole train. The engine stops with its center over the bed.
2. Put a **Departures Board** two blocks to the side at rail height. Use it empty-handed. You can also use the side of the bed or a signal. Name the stop and save. Builders need permission at both ends. Everyone can read the timetable. Changes apply to new arrivals.
3. Leave boarding at ten seconds and service on demand. Run a fueled Jugcraft locomotive toward it. The train brakes in either direction, waits without burning fuel, then resumes its throttle setting. The brake returns the throttle to idle. A parked train needs a driver to set it again.
4. Try five seconds of boarding and service every two hours anchored at 06:15. An engine arriving just before 08:15 may miss that slot while boarding and wait for 10:15. The three times in the window follow the world clock. The signal description is sampled when you open the window. The physical lamps refresh every second. The station clock advances every quarter hour. Use it for the exact minute.
5. Power the bed to hold trains. Clear power to release a train once boarding and the scheduled time have passed. Use **Signal only** for a through line. On servers with frozen daylight, use **On demand**. Boarding uses server ticks, while a timetable needs advancing world time.

A signal or board links along one cardinal direction, one to four blocks across, either level with the rail or one block higher. A tie goes dark. The nearest bed wins even if it lacks a rail. Dark means disconnected or missing rail, green means clear, amber means a stationary locomotive over the bed and red means hold. These signals describe one local stop. They do not reserve track or dispatch trains across switches. Keep enough braking distance and let the existing train collision checks handle obstructions. Vanilla minecarts ignore stops.

## A goods platform

Park a coupled train first and mark the rail under each **wagon center**. A loader faces that rail from two blocks to the side at rail height or one higher. Its gold arrow points out. Put a barrel against the back. A red unloader points its arrow back toward receiving storage. Crouch and use either machine item on the wagon itself to toggle permission. Existing and new wagons start opted out. Permission travels with the wagon and applies at other compatible stations.

Use a sample item on the machine to filter by type. Crouch and use it empty-handed to clear. A normal empty-hand click reports status. Supply redstone to pause. The transfer uses sided storage and transactions, up to sixteen items per second while aligned and stationary. Only the amount that fits leaves the source. Stack components travel with the goods. Keep both endpoints within compatible property boundaries. Budget enough boarding time and avoid placing opposite machines that would continually recirculate the same goods.

## Furnishing a stop

The 47 pieces include numbered hanging signs, exit, mail, express, local, ticket and café signs, four illustrated posters, matchboard, slate paving, a directional yellow edge, a clock, joined seats, stamped parcels, a luggage trolley, bags, news rack, counter and brass grille. Put columns below trusses, span them with mint roofing and hang lamps from the underside. The parcels, postbox, and ticket tools are display props. Use the counter bell to ring for service. The two platform lamps emit light.

## Implementation and checks

Existing train IDs and track geometry are unchanged. The server follows connected rail ends at their actual elevation over the short braking distance. A saved call remembers the bed, dwell deadline, departure clock and release state. Removing the bed releases the call. An unloaded railway still needs loaded chunks to run. The station stores its plan locally. Saving checks reach, sight, permissions, dimension, current link, previous plan and rate limit. A stale editor must reopen the board.

Source lives under `train`, `agriculture/RailwayFurnishings` and `client/StationBoardScreen`. Regenerate assets through `tools/generate_material_data.py`, which uses `railway_station.py` and `transport_sets.py`. Exercise `RailwayGameTests`, `TrainGameTests` and `RailwayClientTests` on matched builds. Review a busy multiplayer junction and claim edges before publishing.


## Broad curves

OpenAI Codex (GPT-6), December 4 local work. With machines enabled, pick up an ordinary rail to learn the Rail Bender recipe. In the crafting grid put copper at top middle and middle left, iron at top right and center, and a stick at bottom right.

Use the bender on top of the first support. The survey always puts north up. Choose the initial travel direction, which way to turn, and either a 5×5 footprint (nine ordinary rails) or a 9×9 footprint (seventeen). Only the highlighted cells need a track bed. The gold outline stays on the clicked start. Leave space beside the line for car overhang. Continue straight from each end and use straight approaches to stations.

A red cell blocks the entire placement. Point at it for the reason and coordinates. The server rechecks the player's aim, tool, inventory, loaded ground, world border and build permissions. It leaves existing blocks alone. Breaking a segment returns one ordinary rail. To repair, aim at the first piece or its support with the original settings. Matching segments stay and only gaps cost rails. A different bend requires clearing the old pieces by hand.

The bender targets flat, dry ground. Jugcraft cars follow a circular path with radii of 4.5 and 8.5 blocks. Each piece keeps the ordinary rail direction for connectivity. Vanilla carts can follow the underlying directions in short straight steps. Place junctions and powered rails outside the bend. No changes to old straight tracks or corners are needed.

The two-layer artwork and survey icon are original pixel models from `tools/sweeping_rail.py`. The server and generator split the same quarter circle at cell boundaries. The station scanner, wheel path and survey use the same distances. Run `SweepingRailGameTests`, `TrainGameTests`, `RailwayGameTests` and `RailBenderClientTests` after changing that geometry. Run `python scripts/tests/test_sweeping_rail.py` to reassemble both curves from the shipped textures and check for gaps and duplicate pixels across the joins.
