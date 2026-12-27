# Tracked Snowbike and Twin-Ski Snowmobile

The olive Tracked Snowbike and red Twin-Ski Snowmobile each carry one rider. Find both kits in the Tools & Utilities creative tab, or craft a kit at a crafting table. Acquiring a furnace minecart unlocks both recipes in the recipe book.

## Crafting and controls

Read the ingredients below left to right across the three crafting rows.

| Kit | Top row | Middle row | Bottom row |
| --- | --- | --- | --- |
| Tracked Snowbike | Empty, iron bars, saddle | Iron ingot, furnace minecart, green dye | Leather, iron ingot, leather |
| Twin-Ski Snowmobile | Red dye, iron bars, saddle | Iron ingot, furnace minecart, iron ingot | Spruce slab, leather, spruce slab |

Use a kit on a clear, dry surface, then board with an empty hand. Forward applies throttle. Back brakes a forward roll, then engages reverse. Left and Right turn the bars. Hold Jump to brake without selecting reverse, or tap it as you steer into a corner to let the rear track slide. Release it and straighten the bars to regain grip. All five inputs use the player's configured bindings. Sneak dismounts. Sneak and use a parked machine with an empty hand to pack it. Only the owner can pack it, and it stays parked if their inventory is full.

| On packed snow | Tracked Snowbike | Twin-Ski Snowmobile |
| --- | --- | --- |
| Forward speed on level ground at 20 ticks per second | 10.4 blocks/s | 13.2 blocks/s |
| Cornering | Reaches speed sooner and takes tighter lines. Leans into a turn. | Needs more room at speed. The rear slides wider under braking while the chassis rolls outward over the skis. |
| Rider fit | Hips over the brown saddle, torso forward, boots close to the frame on the pegs. | Hips on the front tier of the seat, torso more upright, feet spread onto the running boards. |

The driver's body, head and horizontal look follow the vehicle's heading. Vertical look stays free. For both machines, powder trims top speed, ice prolongs a slide, and ordinary ground limits forward speed to 45% of packed-snow speed. Both climb a one-block step and descend the far side. The server checks the rotating footprint, swept path, border, loaded chunks and land permissions.

## Night riding

Boarding powers the lights and cockpit. The bike's two stacked lamps turn with the fork. Its lower lamp fills the near trail and its upper lamp reaches farther ahead. The sled has a wider, fixed beam. Both lights follow chassis pitch and brighten the ground and walls they can reach, preserving the block textures. A red running light marks the rear. Holding the brake, or applying opposite throttle to slow the machine, lights the brake filaments. Releasing the throttle to coast leaves just the running light.

Look down between the grips to see ground speed in km/h. The bike has a brass analog gauge with a lightly vibrating needle. The sled pairs its analog speedometer with a digital readout and an amber reverse indicator. Both measure distance traveled across the ground, including sideways slip.

## Momentum and braking

Steering builds a turning rate over time. When the rider straightens or countersteers, the chassis takes a moment to follow, especially on ice. The rear track carries sideways momentum until terrain friction and braking scrub it off. The bike changes direction sooner. The heavier sled rewards turning in early and braking before a tight bend.

The following stopping distances were measured on a flat Minecraft 26.3 test course. Each run started at the indicated speed and continued until the machine came to rest. Distances are in blocks.

| Starting condition | Bike coast | Bike brake | Sled coast | Sled brake |
| --- | ---: | ---: | ---: | ---: |
| Packed snow, each at its own top speed | 13.50 | 6.75 | 24.32 | 11.66 |
| Packed snow, both at 8.4 blocks/s | 9.19 | 4.48 | 11.29 | 5.01 |
| Packed ice, both at 8.4 blocks/s | 25.62 | 11.84 | 30.42 | 12.93 |
| Powder snow, both at 8.4 blocks/s | 3.48 | 2.52 | 4.36 | 3.00 |
| Dirt, both at 8.4 blocks/s | 2.74 | 2.12 | 3.45 | 2.56 |

## Implementation

The winter vehicles use ordinary mounted-player input, the Jugcraft SmoothFlight interpolation helper, vanilla entity and passenger saves, and the shared land authority. The two kits deploy through the same code used by normal item interaction. The server shares steering, signed speed, weight transfer and suspension compression with tracking clients. The rider and machine use the same chassis and handlebar transforms. Elbows and knees flex to reach the grips and footrests, including on slim skins and armor. An occupied hand yields to its item animation, and two-handed actions take priority over both grips. OpenAI Codex (GPT-6) implemented gameplay, registered the two kits and entities, wired the renderer, and wrote the headless GameTests. See [the vehicle model record](winter-vehicle-models.md) for the reference and artwork.

## Verification

The Java 25 compile covered both vehicle classes, their GeckoLib renderer, Jugcraft's common and client registration hooks, and the server GameTests. On Minecraft 26.3 the isolated headless suite passed all six vehicle tests plus the vanilla control. The suite crafted both kits through the real recipe lookup, deployed and mounted both machines, and drove them over snow steps, down the far side and into reverse. It compared snow and dirt speeds, drove on powder snow, rejected foreign claims and unauthorized use, and checked that packing with a full inventory preserves the vehicle. Logout wrote the snowmobile to the player's saved root-vehicle data. The vanilla rejoin hook restored exactly one machine under the same rider. The merged production build also passed all 13 server tests with the Christmas railway and frost content running in the same world.

On November 23 the dedicated-server fixture passed nine snow-vehicle tests and the vanilla control. The new cases compare the two chassis, braking and surface grip, and exercise seat position and forward-facing look across the yaw seam and dismount. Three offline model tests also passed. Visual checks are documented in the [vehicle model record](winter-vehicle-models.md).

The momentum and instruments update passed all 11 vehicle cases and the vanilla control in the dedicated-server fixture. These exercise chassis rotation as the handlebars center, braking input, lateral ground speed, skid recovery and the coast and brake runs above. OpenAI Codex (GPT-6) implemented and tested this update.

## Original wishlist and delivery status

1. **Ski and tread marks.** Leave two fine ski cuts and a broad rear belt print behind the sled. Give the bike two narrower tread prints on the same line. Fresh snowfall gradually fills both.
2. **Directional powder spray.** Throw a low wake from the rear contact patch. Widen it on a slide and let the plume settle when traction returns.
3. **Engine sound under load.** Give the bike a low mechanical clatter and the sled a higher whine. Change the note with throttle, grade and track grip so the rider can hear a climb.
4. **Ice-edge sound.** Blend a quiet hiss into a scraping sound as the sled starts slipping across ice. Let the sound fade as the skis catch.
5. **Implemented.** Working headlights, running lights and brake lights. See Night riding above.
6. **Implemented.** In-world speedometers and a sled reverse indicator. See Night riding above.
7. **Slalom gates and split times.** Place poles to mark a course. Show a split at each gate so riders can tell which turn gained or lost time.
8. **Personal-best ghosts.** Replay a translucent, non-colliding version of the rider’s best run. Keep separate records for each machine.
9. **Banked snow berms.** Let trail builders shape a banked corner with a smooth entry. It would give the bike a tight inside line and the sled a faster outside one.
10. **Winter Market courier runs.** Carry parcels between the market, western district and lodge. Give riders a choice between a short technical trail and a longer lake crossing.
11. **A tow-behind cargo pulk.** Hitch a small freight sled to the snowmobile. A heavy load should widen its turns and lengthen its braking distance.
12. **A trailhead shelter.** Display nearby routes, their lengths and the last rider’s time on a map beside a lit parking bay.
13. **Swappable traction setups.** Offer ice studs and deep-powder paddles with visible hardware and distinct tradeoffs. Preview each setup on a short workshop test strip.
14. **Race liveries and number plates.** Let riders choose stripe colors and a racing number. Preserve the paint and number when packing the machine back into its kit.
15. **Parked winter details.** Retract the bike’s parking stand on mount. After a cold ride, let the exhaust steam for a moment and leave a little snow on the running boards.

## Passenger snowcats

The **Crew Snowcat** has four seats, an orange cab, a sloped windshield, a beacon and an open deck. Pick it for narrow trails. The **Expedition Snowcoach** carries eight under a luggage rack. Give it room to turn and brake early. Its plow is cosmetic and leaves the terrain intact. Both counts include the driver.

| Kit | Top row | Middle row | Bottom row |
| --- | --- | --- | --- |
| Crew | Glass, lantern, glass | Red wool, orange dye, red wool | Iron block, Twin-Ski Snowmobile kit, iron block |
| Expedition | Glass, iron bars, glass | Cyan wool, yellow dye, cyan wool | Iron block, Twin-Ski Snowmobile kit, iron block |

Use the kit on open ground. Allow roughly 4 × 6 blocks for the crew cab or 4 × 8 for the coach, four blocks of height and extra clearance to turn. Board empty-handed. The owner has the driver’s seat, even if friends board first. A passenger leaving frees that seat without moving anyone else. Use the same movement keys as the snowmobile, hold Jump to brake and sneak to dismount. Leave the sides clear for exits. The owner can sneak and use the stopped, empty vehicle with an empty hand to pack it.

Both have independent moving tracks, warm cabin lights, upholstered seats and blankets. Look around from a passenger seat on a night trip. The [original exterior references](../plans/passenger-snowcats-dec06/README.md) show the two silhouettes.

OpenAI Codex (GPT-6) added the passenger models in `tools/passenger_snowcats.py`. Run `SnowcatGameTests`, `SnowVehicleGameTests` and `SnowcatReview` for handling, seat assignment, packing, exits and camera views. Two clients also drove together in a disposable world with stand-ins filling the remaining seats. A trip with eight human players is still worth trying.
