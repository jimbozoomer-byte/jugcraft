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
