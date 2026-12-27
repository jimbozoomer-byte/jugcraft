# Seven Sails

Follow a Bellmarket chart on the Moon. At a newly generated teal court, walk **32 blocks east and 16 south** from its centre. Two ivory beacons mark the lift. Empty both hands and use the star on the ground. The same star on the open deck takes you down. Keep your suit on, even in the cabins. The ship has no powered atmosphere.

Use `/flightguide relief` for directions in game. The pilot can give you a progress report. There's no need to open the archive or complete a music challenge.

## Meet the crew

The Pleiadians are friendly visitors. As you come in from the landing star, the infirmary is on your left, the flight deck is straight ahead and the nursery is on your right.

| Visit | What to bring | What happens |
| --- | --- | --- |
| Split hatch on the right as you enter | 4 Lunar Basalt in your main hand | Seal a section of the damaged pipe. Sparks and a closing sound mark the repair. The next visitor can seal a different section. |
| Medic and sheltered calf | 2 Silver Clover | Give the medic the clover. The calf eats and recovers. |
| Gardener | 1 Dawn Drop | Pick a ripe tree with an empty hand for three drops. Trade one for a rooted Pendant Orchard. Leave an inventory slot open. |
| Pilot Eira | All three jobs, in any order | Collect a Seven Sails nightlight. Place it and use it to dim or brighten the sails. |

First aid is free. Speak to the medic if you're hurt or running low on air. The medic can restore up to three hearts and supply up to two minutes of air to a sealed suit when a minute or less remains. The three-minute recovery period is personal. A second visitor can get treatment straight away.

The crew remember your work separately at each ship. A full pack leaves a reward with the crew. Free a slot and speak to them again. The flight deck also connects to [the two dairy shuttles](lunar-convoy.md).

## Grow a cutting at home

Set the pot on a sturdy surface. Keep light at nine or better above the canopy. Watch for three golden drops. Picking them leaves the roots to produce another crop. You can eat a drop or use it to make pearl, blue tile, canvas, glass and lamp finishes. The tablet accepts samples of all eight building pieces, including slabs and stairs. Collect the fruit, garden and pilot's lamp through play.

## New terrain and testing

[World Designer](world-designer.md) controls the visit with the Moon district setting `relief`. The lift uses the existing surface below the hull. It skips an occupied or unsuitable patch of ground. Generation only touches the decorating chunk. Visiting existing terrain does not rebuild a ship. A blocked landing cancels a trip without excavating blocks.

`ReliefPlanGameTests` checks the walkable layout, real Moon generation, obstruction and opt-out. `ReliefCrewGameTests` checks the duty stations and separate patient records. `ReliefGameTests` covers the three jobs, shared harvesting, ownership, the nightlight and the lift. The isolated `ReliefReview` client used the actual stops in a normal seed 42 world with a staged camera.

OpenAI Codex (GPT-6) made the original hull, crew, textures and tests. The rig and palettes are in `tools/pleiadian.py`. The building set and orchard are in `tools/relief_ship.py`.
