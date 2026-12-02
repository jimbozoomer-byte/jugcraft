# Lantern Hill

The sledwright’s workshop and twin starting gates share the upper western terrace. Downhill, the numbered flags split into a tight outside hairpin and a longer lantern tunnel. Both lines cross the timber trestle, pass a common pair of flags and finish at a bell beside the mime park. The uphill rope runs beneath part of the racecourse and turns east across the top landing.

![The course, summit launch, lantern tunnel and lower tow station in Minecraft](../images/lantern-hill/course.jpg)

## At the workshop

Craft a sled, use the kit on the flat snow at the launch and board empty-handed. The first rider drives. A friend can board the toboggan behind the driver or sit in the kicksled’s front chair. Sneak to dismount. The owner can crouch and use an empty parked sled to pack it. The three spruce shelves beside the crafting bench accept the kits and show them upright. They are shared display racks. In Creative, search for “Red Runner Sled”, “Wooden Toboggan” or “Standing Kicksled” in Tools & Utilities.

| Sled | Recipe, top row to bottom | On the snow |
| --- | --- | --- |
| Red Runner Sled | Red dye · empty · string / three spruce slabs / iron ingot · empty · iron ingot | The low solo runner responds quickly to left/right input and scrubs speed quickly under braking. A good fit for the hairpin. |
| Wooden Toboggan | String · empty · leather / red wool · empty · red wool / three spruce slabs | The long two-seat hull carries speed into and out of turns. Start the lean early and use the wider tunnel line when carrying a passenger. |
| Standing Kicksled | Stick · empty · stick / two spruce slabs · stick / iron ingot · empty · iron ingot | Tap and release Forward for each kick. The driver stands behind the chair and coasts between strokes. |

Forward pushes the runner and toboggan away from a standstill. Gravity accelerates all three downhill. Left and Right steer, and Back or Jump brakes during free riding. If your runners stop against a snowbank, hold a steering key to shuffle the nose clear, then push off. Ice loosens the runners’ grip. Packed snow and the groomed half-slabs share a consistent surface across the terraces.

![The three sledwright designs](../images/lantern-hill/sleds.jpg)

## Race and return

Ride downhill through either start lane. The gates lift as you approach and the clock starts as your runners pass the line. Follow the red markers around the hairpin or the blue markers through the tunnel. The yellow markers lead both routes back to the finish. The board at the workshop keeps six records, one for each combination of sled and route. Use it to read the rider and time. Skipping a flag, dismounting, changing sleds or taking the tow invalidates the run. Finished records are saved with the world.

Brake after the bell and follow the groomed turnaround to the lower station. Use a numbered brass handle with an empty hand while seated. The drive wheel pulls the **whole sled**, including its passenger, up the slope and around the summit sheave. Press Jump for an early release or stay aboard through the automatic release at the top. A full pull climbs 24 blocks in about 22 seconds. The red emergency lever stops the wheel and releases attached grips. Riders can reattach after restarting it. Wheels and handles can also be crafted for player-built tows.

[In-game course record board](../images/lantern-hill/records.jpg)

## Installing the western terrace course

This is an optional, independently reversible fitting for a furnished western city. On the reference city, the record board is at **1167, 91, 480**, the launch pad is at **1162, 91, 481**, the finish is near **1150, 73, 536**, and the lower grip is near **1144, 68, 537**. Other city anchors translate these locations together.

1. With the western streets installed, run `/jugcraft town expansion lanternhill` to survey the before-image and clearance cells.
2. Run `/jugcraft town expansion lanternhill apply` to install the surveyed course. If a cell is occupied or differs from the expected terrain, the survey reports it before placement.
3. To restore the site, empty the workshop shelves, move vehicles clear and run `/jugcraft town expansion lanternhill rollback`. The installer checks the contents of the native fixtures, including shelves, before clearing them.

## Local playtest

On the furnished city copy, the Minecraft 26.3 client surveyed, installed, rolled back and reinstalled the course. A Survival player stored and retrieved each kit from the workshop rack, placed a red runner and a toboggan at the launch, and registered a finish on each branch. The six-cell board showed both times before closing the world, and both records survived reopening it. A mounted kicksled traveled from the park to the upper landing under cable power.

The dedicated server tests exercise steering at the same entry speed, braking, kick strokes, passenger seats, snowbank recovery, gate order, and all three sleds on the installed tow. They also exercise the lower lever with multiple attached sleds, manual release at a middle grip and automatic release at the summit.

The course geometry, return lane, workshop and fixtures are authored in `tools/western_lantern_hill.py`. The same authoring file emits the gate coordinates used by the clock. `tools/lantern_hill_sleds.py` builds the three original sled models and textures, `tools/lantern_hill_timing.py` and `tools/lantern_hill_flags.py` build the timing fittings, flags and cable, and `tools/goblin_rope_tow.py` builds the drive and grips using Scrapwater’s existing iron, rope and brass materials. Implemented with OpenAI Codex (GPT-6) on Jugcraft’s pinned Minecraft and Fabric runtime.

